package life.shizune.mistinn.awakening;

import java.util.Map;
import java.util.UUID;
import life.shizune.mistinn.fix.Fleeting;
import life.shizune.mistinn.hunt.GreatBeast;
import life.shizune.mistinn.weapon.ParryService;
import life.shizune.mistinn.weapon.WeaponItem;
import life.shizune.mistinn.weapon.bow.BowDraw;
import life.shizune.mistinn.weapon.bow.BowStep;
import life.shizune.mistinn.weapon.flow.Flow;
import life.shizune.mistinn.weapon.flow.FlowService;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** What the traits make of a hunter's guard and footwork against a great beast. */
public final class TraitSteps {
	/** 截鋒 and 掠影: how long the moment after a parry or a slipped blow lasts, in ticks. */
	public static final int MOMENT = 40;
	/** 掠影: how far the light blow after a slipped one carries the hunter, and the speed that takes a block of it on the ground. */
	public static final double LUNGE = 3.0;
	private static final double SPEED = 0.45;
	/** 借勢: how much of a charge a parry gives. */
	public static final float BORROWED = 0.5F;
	/** How much of the way to the beast is left before it, so the hunter does not run into it. */
	private static final double SHORT = 0.6;
	/** 沉樁: how long a hunter stands still before the charge that is rooted, and how hard a shove it still withstands. */
	public static final int STANDS = 10;
	public static final double SHOVE = 1.6;

	/** Where a hunter stands, and for how long they have. */
	private record Stand(Vec3 at, int ticks) {
	}

	private static final Map<UUID, Stand> STANDS_AT = Fleeting.byHunter();
	/** 沉樁: hunters whose charge is rooted, and those a blow has just shoved. */
	private static final Map<UUID, Boolean> ROOTED = Fleeting.byHunter();

	private TraitSteps() {
	}

	public static void register() {
		HeadStart.register();
		EasedRoll.register();
		ServerTickEvents.END_SERVER_TICK.register(TraitSteps::tick);
		ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, base, taken, blocked) -> {
			if (entity instanceof ServerPlayer hunter && source.getEntity() instanceof GreatBeast) {
				TraitTurns.hurt(hunter);
				TraitCrowns.hurt(hunter);
				ROOTED.computeIfPresent(hunter.getUUID(), (id, shoved) -> true);
			}
		});
	}

	/** The hunter has turned aside a great beast's blow at the last moment. */
	public static void parried(final ServerPlayer hunter) {
		turned(hunter, ParryService.REFUND);
	}

	/** The same, however they did it: {@code back} is the breath it has already given them. */
	private static void turned(final ServerPlayer hunter, final float back) {
		TraitMoments.open(hunter, Trait.EDGE_TURNER, MOMENT);
		TraitTurns.parried(hunter, back);
		TraitCrowns.parried(hunter);
		if (Awakening.works(hunter, Trait.BORROWED_FORCE)) {
			HeadStart.give(hunter, Trait.BORROWED_FORCE, BORROWED, MOMENT);
		}
	}

	/** A blow has passed through the hunter in a roll. */
	public static void slipped(final ServerPlayer hunter, final DamageSource source) {
		if (source.getEntity() instanceof GreatBeast) {
			TraitMoments.open(hunter, Trait.AFTERSTEP, MOMENT);
			if (BowStep.slipped(hunter)) {
				// a bow parries nothing: out of the way with the string in hand is as near as it comes
				turned(hunter, 0.0F);
			}
		}
	}

	/** An arrow leaves the hunter's bow: 掠影 throws them back from it, out of reach. */
	public static void loosed(final ServerPlayer hunter) {
		if (TraitMoments.take(hunter, Trait.AFTERSTEP)) {
			Vec3 look = hunter.getLookAngle().multiply(1.0, 0.0, 1.0);
			push(hunter, look.normalize().scale(-LUNGE));
		}
	}

	/** The hunter swings a light blow: 掠影 carries them forward with it, stopping short of a beast in the way. */
	public static void swung(final ServerPlayer hunter) {
		if (!TraitMoments.take(hunter, Trait.AFTERSTEP)) {
			return;
		}
		Vec3 look = hunter.getLookAngle().multiply(1.0, 0.0, 1.0);
		if (look.lengthSqr() < 1.0E-4) {
			return;
		}
		Vec3 way = look.normalize();
		double far = LUNGE;
		AABB ahead = hunter.getBoundingBox().expandTowards(way.scale(LUNGE + SHORT));
		for (GreatBeast beast : hunter.level().getEntitiesOfClass(GreatBeast.class, ahead)) {
			far = Math.min(far, Math.sqrt(beast.getBoundingBox().distanceToSqr(hunter.position())) - SHORT);
		}
		if (far > 0.0) {
			push(hunter, way.scale(far));
		}
	}

	/** Carries the hunter along the ground about this far. */
	static void push(final ServerPlayer hunter, final Vec3 along) {
		if (hunter.isPassenger()) {
			return;
		}
		Vec3 now = hunter.getDeltaMovement();
		hunter.setDeltaMovement(along.x * SPEED, now.y, along.z * SPEED);
		hunter.syncVelocity = true;
		hunter.level().sendParticles(ParticleTypes.CLOUD, hunter.getX(), hunter.getY() + 0.1, hunter.getZ(), 6, 0.2, 0.05, 0.2, 0.02);
	}

	/** The hunter begins to charge a heavy blow: 沉樁 roots them if they have stood still for it. */
	public static void charging(final ServerPlayer hunter) {
		Stand stand = STANDS_AT.get(hunter.getUUID());
		if (stand != null && stand.ticks() >= STANDS && Awakening.works(hunter, Trait.ROOTED)) {
			ROOTED.put(hunter.getUUID(), false);
		} else {
			ROOTED.remove(hunter.getUUID());
		}
	}

	/** Whether the hunter's charge would hold against a shove. */
	public static boolean rooted(final ServerPlayer hunter) {
		return ROOTED.containsKey(hunter.getUUID());
	}

	private static void tick(final MinecraftServer server) {
		for (ServerPlayer hunter : server.getPlayerList().getPlayers()) {
			UUID id = hunter.getUUID();
			TraitTurns.tick(hunter);
			Stand stand = STANDS_AT.get(id);
			boolean still = stand != null && stand.at().distanceToSqr(hunter.position()) < 1.0E-4;
			STANDS_AT.put(id, new Stand(hunter.position(), still ? stand.ticks() + 1 : 0));
			Boolean shoved = ROOTED.get(id);
			if (shoved == null) {
				continue;
			}
			Flow flow = FlowService.of(hunter);
			if ((flow == null || !flow.move.sheathes()) && !BowDraw.drawing(hunter) && (!hunter.isUsingItem() || !(hunter.getUseItem().getItem() instanceof WeaponItem))) {
				ROOTED.remove(id);
			} else if (shoved) {
				hold(hunter);
			}
		}
	}

	/** 沉樁: a shove that is not too hard goes into the ground, once a charge. */
	private static void hold(final ServerPlayer hunter) {
		ROOTED.remove(hunter.getUUID());
		if (hunter.getDeltaMovement().length() > SHOVE) {
			return;
		}
		hunter.setDeltaMovement(Vec3.ZERO);
		hunter.syncVelocity = true;
		hunter.level().playSound(null, hunter.blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.4F, 0.6F);
		hunter.level().sendParticles(ParticleTypes.CRIT, hunter.getX(), hunter.getY() + 0.1, hunter.getZ(), 10, 0.4, 0.05, 0.4, 0.1);
	}
}
