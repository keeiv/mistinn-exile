package life.shizune.mistinn.cunning;

import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.enemy.StaggerService;
import life.shizune.mistinn.enemy.WindupService;
import life.shizune.mistinn.weapon.WeaponItem;
import life.shizune.mistinn.weapon.flow.FlowService;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 翻滾與蓄力: from the twentieth day the walking dead have watched hunters long enough to do as they do. They roll aside
 * from a heavy blow drawn back at them, an arrow coming at them or the blow after one that hurt; and now and then they
 * draw a blow of their own back for a charged strike.
 *
 * <p>Both are fair to the hunter. A roll shows itself in a crouch before it goes, comes on no more than a third of the
 * time even at the height of the creature's cunning, leaves it open for a moment after, and is not used again for
 * seconds. A charged blow takes more than twice its windup, throws sparks off the hand and growls as it is drawn back;
 * it hits harder and further, but one solid blow while it is drawn back breaks it off and rocks the creature back.
 */
public final class Moves {
	/** Ticks the roll itself takes, after its crouch; and of those, how many no blow or arrow touches it in. */
	public static final int ROLL = 10;
	public static final int UNTOUCHED = 6;
	/** Ticks after a roll before it may strike. */
	public static final int OPEN = 6;
	/** Ticks between two rolls, while it is still learning and at the height of its cunning. */
	public static final int SLOW_COOL = 100;
	public static final int QUICK_COOL = 60;
	/** How fast it goes into a roll, in blocks a tick. */
	public static final double ROLL_SPEED = 0.55;
	/** The chance it rolls from something it sees coming, at the start of the days that teach it and at their height. */
	public static final float ROLL_LEAST = 0.15F;
	public static final float ROLL_MOST = 0.35F;
	/** How near a heavy blow drawn back, or an arrow, must be before it rolls from it. */
	public static final double HEAVY_NEAR = 4.5;
	public static final double ARROW_NEAR = 5.0;
	/** How near something thrown must come before it rolls clear. */
	public static final double THROWN_NEAR = 4.0;
	/** The chance a blow is drawn back for a charge, early on and at the height. */
	public static final float CHARGE_LEAST = 0.1F;
	public static final float CHARGE_MOST = 0.3F;
	/** Ticks a charge adds to the windup past doubling it. */
	public static final int CHARGE_EXTRA = 10;
	/** How much harder a charged blow lands, and how much further it throws: never enough for an iron sword to fell an armoured hunter. */
	public static final double CHARGE_BLOW = 0.4;
	public static final double CHARGE_THROW = 1.0;
	/** The least of a blow that breaks a charge being drawn back. */
	public static final float BREAKS = 2.0F;

	private static final Identifier CHARGED_BLOW = Mistinn.id("cunning_charged_blow");
	private static final Identifier CHARGED_THROW = Mistinn.id("cunning_charged_throw");
	/** The game time each creature may roll again, and may strike again after one. */
	private static final Map<Mob, Long> COOL = new WeakHashMap<>();
	private static final Map<Mob, Long> OPEN_UNTIL = new WeakHashMap<>();
	/** What each creature last thought of rolling from, so it decides once for each thing it sees. */
	private static final Map<Mob, Long> WEIGHED = new WeakHashMap<>();
	private static final Set<Mob> CHARGING = Collections.newSetFromMap(new WeakHashMap<>());
	private static @Nullable Boolean forcedRoll;
	private static @Nullable Boolean forcedCharge;

	private Moves() {
	}

	public static void register() {
		ServerTickEvents.END_LEVEL_TICK.register(Moves::tick);
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> !(entity instanceof Mob mob && untouched(mob, source)));
		ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, base, taken, blocked) -> {
			if (entity instanceof Mob mob && taken >= BREAKS) {
				breakCharge(mob, source);
			}
		});
	}

	/** Test hooks: every chance to roll or charge is taken (true), never taken (false), or rolled (null). */
	public static void forceRoll(final @Nullable Boolean always) {
		forcedRoll = always;
	}

	public static void forceCharge(final @Nullable Boolean always) {
		forcedCharge = always;
	}

	/** Whether the creature knows the hunters' moves. */
	public static boolean knows(final Mob mob) {
		return Cunning.walkingDead(mob) && Cunning.reached(mob.level(), Cunning.MOVES);
	}

	private static boolean chance(final Mob mob, final @Nullable Boolean forced, final float least, final float most) {
		if (forced != null) {
			return forced;
		}
		return mob.getRandom().nextFloat() < Mth.lerp(Cunning.level(mob), least, most);
	}

	// ── The roll ──────────────────────────────────────────────────

	/** Whether the creature is in a roll (crouch and all). */
	public static boolean rolling(final Mob mob) {
		return Tell.of(mob, Tell.ROLL) != null;
	}

	/** Whether the creature may not strike now: rolling, just out of a roll, or raising a rod for a cast. */
	public static boolean holding(final Mob mob) {
		return rolling(mob) || Rod.raising(mob) || mob.level().getGameTime() < OPEN_UNTIL.getOrDefault(mob, Long.MIN_VALUE);
	}

	/** Whether a blow or an arrow passes through the creature now: in the first ticks of the roll proper. */
	static boolean untouched(final Mob mob, final DamageSource source) {
		Tell tell = Tell.of(mob, Tell.ROLL);
		if (tell == null || !(source.getEntity() instanceof ServerPlayer)) {
			return false;
		}
		long into = mob.level().getGameTime() - tell.start() - Tell.CROUCH;
		return into >= 0 && into < UNTOUCHED;
	}

	/** Starts a roll aside from the hunter, to whichever side is clear; returns whether it rolled. */
	public static boolean roll(final Mob mob, final ServerPlayer hunter) {
		long now = mob.level().getGameTime();
		if (rolling(mob) || now < COOL.getOrDefault(mob, Long.MIN_VALUE) || !mob.onGround() || WindupService.winding(mob)
			|| StaggerService.staggered(mob)) {
			return false;
		}
		Vec3 toward = hunter.position().subtract(mob.position()).multiply(1.0, 0.0, 1.0);
		if (toward.lengthSqr() < 1.0E-6) {
			return false;
		}
		Vec3 right = new Vec3(-toward.z, 0.0, toward.x).normalize();
		float side = mob.getRandom().nextBoolean() ? 1.0F : -1.0F;
		if (!clear(mob, right.scale(side))) {
			side = -side;
			if (!clear(mob, right.scale(side))) {
				// hemmed in both ways: it stands and takes it
				return false;
			}
		}
		mob.getNavigation().stop();
		Tell.show(mob, Tell.ROLL, Tell.CROUCH + ROLL, side);
		COOL.put(mob, now + Math.round(Mth.lerp(Cunning.level(mob), SLOW_COOL, QUICK_COOL)));
		mob.level().playSound(null, mob.getX(), mob.getY(), mob.getZ(), SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.HOSTILE, 0.8F, 0.7F);
		return true;
	}

	/** Whether two blocks that way are open, with ground under them. */
	private static boolean clear(final Mob mob, final Vec3 way) {
		AABB box = mob.getBoundingBox().move(way.scale(2.0));
		return mob.level().noCollision(mob, box) && !mob.level().noCollision(mob, box.move(0.0, -1.0, 0.0));
	}

	/** Runs after the creature's own AI each tick: a crouch holds it, the roll carries it aside. */
	public static void holdStance(final Mob mob) {
		Tell tell = mob.getAttached(Tell.TELL);
		if (tell == null || tell.kind() != Tell.ROLL) {
			return;
		}
		long into = mob.level().getGameTime() - tell.start();
		if (into > tell.length()) {
			// the roll is over: it gets up, and is open for a moment before it may strike
			Tell.clear(mob, Tell.ROLL);
			OPEN_UNTIL.put(mob, mob.level().getGameTime() + OPEN);
			return;
		}
		mob.getNavigation().stop();
		mob.setZza(0.0F);
		mob.setXxa(0.0F);
		if (into < Tell.CROUCH) {
			mob.setDeltaMovement(mob.getDeltaMovement().multiply(0.2, 1.0, 0.2));
			return;
		}
		float yaw = mob.getYRot() * Mth.DEG_TO_RAD;
		// the creature's right, as it faces: yaw 0 faces south, and its right is to the west
		Vec3 right = new Vec3(-Mth.cos(yaw), 0.0, -Mth.sin(yaw));
		double speed = ROLL_SPEED * (1.0 - (into - Tell.CROUCH) / (double) ROLL) + 0.1;
		Vec3 carry = right.scale(tell.side() * speed);
		mob.setDeltaMovement(carry.x, mob.getDeltaMovement().y, carry.z);
		mob.syncVelocity = true;
	}

	/** Watches what the hunters near the walking dead are doing, and rolls them out of its way. */
	private static void tick(final ServerLevel level) {
		long now = level.getGameTime();
		for (ServerPlayer hunter : level.players()) {
			if (!BodyService.applies(hunter) || !hunter.isAlive() || Cunning.level(hunter) <= 0.0F && forcedRoll == null) {
				continue;
			}
			for (Mob mob : level.getEntitiesOfClass(Mob.class, hunter.getBoundingBox().inflate(8.0), m -> m.getTarget() == hunter && knows(m) && m.isAlive())) {
				Long threat = threat(mob, hunter, now);
				if (threat != null && !threat.equals(WEIGHED.get(mob))) {
					WEIGHED.put(mob, threat);
					if (chance(mob, forcedRoll, ROLL_LEAST, ROLL_MOST)) {
						roll(mob, hunter);
					}
				}
			}
		}
		for (Mob mob : CHARGING) {
			if (mob.level() == level && WindupService.winding(mob) && now % 3 == 0) {
				level.sendParticles(ParticleTypes.CRIT, mob.getX(), mob.getY() + mob.getBbHeight() * 0.75, mob.getZ(), 2, 0.3, 0.2, 0.3, 0.05);
			}
		}
	}

	/**
	 * Something the creature would roll from, named so it is weighed once: a heavy blow drawn back at it (by when it
	 * began), an arrow or something thrown coming at it (by the arrow or the throw), or the blow that just hurt it (by
	 * when). Null when there is none, or the creature has not had time to take it in.
	 */
	private static @Nullable Long threat(final Mob mob, final ServerPlayer hunter, final long now) {
		int reaction = Cunning.reaction(Cunning.level(mob));
		if (hunter.isUsingItem() && hunter.getUseItem().getItem() instanceof WeaponItem && hunter.getTicksUsingItem() >= reaction
			&& mob.distanceTo(hunter) <= HEAVY_NEAR && Wits.aimedAt(hunter, mob)) {
			return now - hunter.getTicksUsingItem();
		}
		Long looms = FlowService.looms(hunter);
		if (looms != null && now - looms >= reaction && mob.distanceTo(hunter) <= HEAVY_NEAR && Wits.aimedAt(hunter, mob)) {
			return looms;
		}
		for (AbstractArrow arrow : mob.level().getEntitiesOfClass(AbstractArrow.class, mob.getBoundingBox().inflate(ARROW_NEAR),
			a -> a.getOwner() == hunter && a.getDeltaMovement().lengthSqr() > 0.25)) {
			Vec3 to = mob.getBoundingBox().getCenter().subtract(arrow.position()).normalize();
			if (arrow.getDeltaMovement().normalize().dot(to) > 0.9) {
				return -1L - arrow.getId();
			}
		}
		// something thrown by the hunter coming down near it: it rolls clear of where it will land
		for (life.shizune.mistinn.tool.ThrownTool thrown : mob.level().getEntitiesOfClass(life.shizune.mistinn.tool.ThrownTool.class,
			mob.getBoundingBox().inflate(THROWN_NEAR), t -> t.getOwner() == hunter)) {
			Vec3 to = mob.position().subtract(thrown.position()).multiply(1.0, 0.0, 1.0);
			Vec3 going = thrown.getDeltaMovement().multiply(1.0, 0.0, 1.0);
			if (going.lengthSqr() > 1.0E-4 && to.lengthSqr() > 1.0E-4 && going.normalize().dot(to.normalize()) > 0.7) {
				return -1L - thrown.getId();
			}
		}
		if (mob.hurtTime == 10 - reaction / 2 && mob.getLastHurtByMob() == hunter) {
			return now - mob.hurtTime;
		}
		return null;
	}

	// ── The charged blow ──────────────────────────────────────────

	/** A blow about to be wound up: drawn back for a charge now and then, returning the windup it then takes. */
	public static int charge(final Mob mob, final ServerPlayer hunter, final int length) {
		if (!knows(mob) || !chance(mob, forcedCharge, CHARGE_LEAST, CHARGE_MOST) || !Budget.take(hunter, 0)) {
			return length;
		}
		int charged = length * 2 + CHARGE_EXTRA;
		CHARGING.add(mob);
		Tell.show(mob, Tell.CHARGE, charged, 0.0F);
		mob.level().playSound(null, mob.getX(), mob.getY(), mob.getZ(), SoundEvents.ZOMBIE_AMBIENT, SoundSource.HOSTILE, 1.3F, 0.55F);
		return charged;
	}

	/** Whether the creature's blow being wound up is a charged one. */
	public static boolean charging(final Mob mob) {
		return CHARGING.contains(mob);
	}

	/** Lands a released blow: a charged one harder and further, as a hunter's charged blow lands. */
	public static boolean strike(final ServerLevel level, final Mob mob, final Entity target) {
		if (!CHARGING.remove(mob)) {
			return WindupService.land(level, mob, target);
		}
		Tell.clear(mob, Tell.CHARGE);
		AttributeInstance damage = mob.getAttribute(Attributes.ATTACK_DAMAGE);
		AttributeInstance knockback = mob.getAttribute(Attributes.ATTACK_KNOCKBACK);
		if (damage != null) {
			damage.addOrUpdateTransientModifier(new AttributeModifier(CHARGED_BLOW, CHARGE_BLOW, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
		}
		if (knockback != null) {
			knockback.addOrUpdateTransientModifier(new AttributeModifier(CHARGED_THROW, CHARGE_THROW, AttributeModifier.Operation.ADD_VALUE));
		}
		try {
			level.playSound(null, mob.getX(), mob.getY(), mob.getZ(), SoundEvents.PLAYER_ATTACK_STRONG, SoundSource.HOSTILE, 1.0F, 0.7F);
			return WindupService.land(level, mob, target);
		} finally {
			if (damage != null) {
				damage.removeModifier(CHARGED_BLOW);
			}
			if (knockback != null) {
				knockback.removeModifier(CHARGED_THROW);
			}
		}
	}

	/** Forgets a charge whose blow never came (the windup was let go of or cut short). */
	public static void forgetCharge(final Mob mob) {
		if (CHARGING.remove(mob)) {
			Tell.clear(mob, Tell.CHARGE);
		}
	}

	/** One solid blow while a charge is drawn back breaks it off and rocks the creature back. */
	private static void breakCharge(final Mob mob, final DamageSource source) {
		if (!CHARGING.contains(mob) || !WindupService.winding(mob)) {
			return;
		}
		WindupService.interrupt(mob);
		Vec3 from = source.getSourcePosition();
		Vec3 blow = from == null ? Vec3.ZERO : mob.position().subtract(from).multiply(1.0, 0.0, 1.0);
		StaggerService.stagger(mob, StaggerService.TICKS, blow.lengthSqr() < 1.0E-6 ? Vec3.ZERO : blow.normalize());
		mob.level().playSound(null, mob.getX(), mob.getY(), mob.getZ(), SoundEvents.ZOMBIE_HURT, SoundSource.HOSTILE, 1.0F, 0.6F);
	}

	/** Test hook. */
	public static void forgetAll() {
		COOL.clear();
		OPEN_UNTIL.clear();
		WEIGHED.clear();
		CHARGING.clear();
	}
}
