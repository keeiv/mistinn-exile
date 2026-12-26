package life.shizune.mistinn.trial;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import life.shizune.mistinn.body.Blows;
import life.shizune.mistinn.fix.Fleeting;
import life.shizune.mistinn.stamina.RollService;
import life.shizune.mistinn.weapon.ParryService;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The challenges asked of the feet and the guard ({@link Trial.Road#FEET}): what is slipped, turned aside and struck out of
 * the air, each in a row that any harm breaks off, and the walk across the Nether.
 */
public final class TrialFeet {
	/** Blows of one foe closer together than this are one blow slipped, in ticks. */
	private static final int SAME = 10;
	/** Kinds of foe whose blows go past in one roll. */
	private static final int KINDS = 4;
	/** Blows on a great foe with nothing underfoot. */
	private static final int IN_THE_AIR = 5;
	/** How much of a swing must be behind a blow for it to be one. */
	private static final float FULL = 0.9F;
	/** The Nether's roof is a floor nothing lives on: no walk over it is one. */
	private static final double ROOF = 122.0;
	/** Further than this between two ticks is not walked. */
	private static final double STRIDE = 8.0;

	/** What a hunter is in the middle of. */
	private static final class Now {
		/** When each foe's blow last went past them. */
		private final Map<UUID, Integer> slipped = new HashMap<>();
		private final Set<EntityType<?>> inOneRoll = new HashSet<>();
		/** Blows struck since they left the ground, and when the last was. */
		private int aloft;
		private int struck;
		/** When they last swung with less than all of it. */
		private int weak = -1;
		private Vec3 setOut;
		private Vec3 last;
	}

	private static final Map<UUID, Now> NOW = Fleeting.byHunter();

	private TrialFeet() {
	}

	static void register() {
		AttackEntityCallback.EVENT.register((player, level, hand, target, hit) -> {
			if (player instanceof ServerPlayer hunter && hunter.getAttackStrengthScale(0.5F) <= FULL) {
				now(hunter).weak = tick(hunter);
			}
			return InteractionResult.PASS;
		});
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
			if (amount > 0.0F && source.getEntity() instanceof ServerPlayer hunter && ParryService.great(entity) && Blows.byHand(source)) {
				struck(hunter);
			}
			return true;
		});
		ServerTickEvents.END_SERVER_TICK.register(server -> server.getPlayerList().getPlayers().forEach(TrialFeet::tickOne));
	}

	private static Now now(final ServerPlayer hunter) {
		return NOW.computeIfAbsent(hunter.getUUID(), id -> new Now());
	}

	private static int tick(final ServerPlayer hunter) {
		return hunter.level().getServer().getTickCount();
	}

	// ── Slipped and turned aside ──────────────────────────────────

	/** A blow has gone past the hunter in a roll, or in a move of their sword. */
	public static void slipped(final ServerPlayer hunter, final DamageSource source) {
		if (!(source.getEntity() instanceof LivingEntity foe) || foe == hunter) {
			return;
		}
		Now now = now(hunter);
		int tick = tick(hunter);
		Integer last = now.slipped.put(foe.getUUID(), tick);
		if (last != null && tick - last < SAME) {
			return;
		}
		BoonBlows.slipped(hunter, foe);
		if (ParryService.great(foe)) {
			Bouts.slipped(hunter, foe);
			if (Trials.fights(hunter) && Bouts.fair(hunter)) {
				Tally.add(hunter, Trial.FIFTY_SLIPS, 1);
			}
		}
		if (foe instanceof Enemy && RollService.rolling(hunter) && now.inOneRoll.add(foe.getType()) && now.inOneRoll.size() >= KINDS
			&& Trials.fights(hunter) && Bouts.fair(hunter)) {
			Trials.met(hunter, Trial.FOUR_IN_A_ROLL);
		}
	}

	/** A blow met the hunter's guard: turned aside as well as it can be, or only blocked. */
	public static void guarded(final ServerPlayer hunter, final LivingEntity foe, final boolean perfect) {
		if (perfect) {
			BoonBlows.slipped(hunter, foe);
		}
		if (!ParryService.great(foe)) {
			return;
		}
		if (!perfect) {
			Tally.lose(hunter, Trial.TWENTY_PARRIES);
			return;
		}
		Bouts.turned(hunter, foe);
		if (Trials.fights(hunter) && Bouts.fair(hunter)) {
			Tally.add(hunter, Trial.TWENTY_PARRIES, 1);
		}
	}

	/** An arrow was knocked aside. */
	public static void knocked(final ServerPlayer hunter, final AbstractArrow arrow) {
		BoonBlows.returned(hunter, arrow);
		if (arrow.getOwner() instanceof Enemy && Trials.fights(hunter) && Bouts.fair(hunter)) {
			Tally.add(hunter, Trial.RETURN_SENDER, 1);
		}
	}

	/** Something hurt them: whatever is counted in a row begins again. */
	static void harmed(final ServerPlayer hunter) {
		Tally.lose(hunter, Trial.FIFTY_SLIPS);
		Tally.lose(hunter, Trial.TWENTY_PARRIES);
		Tally.lose(hunter, Trial.RETURN_SENDER);
		stop(hunter);
	}

	// ── In the air ────────────────────────────────────────────────

	private static void struck(final ServerPlayer hunter) {
		Now now = now(hunter);
		int tick = tick(hunter);
		if (now.weak == tick || now.aloft > 0 && now.struck == tick || !aloft(hunter)) {
			return;
		}
		now.struck = tick;
		if (++now.aloft >= IN_THE_AIR && Trials.fights(hunter) && Bouts.fair(hunter)) {
			Trials.met(hunter, Trial.NEVER_LAND);
		}
	}

	/** Off the ground by their own doing, and on the way down again. */
	private static boolean aloft(final ServerPlayer hunter) {
		return !hunter.onGround() && !hunter.isInWater() && !hunter.isInLava() && !hunter.onClimbable() && !hunter.isPassenger() && !hunter.isFallFlying()
			&& !hunter.getAbilities().flying && !hunter.hasEffect(MobEffects.LEVITATION) && !hunter.hasEffect(MobEffects.SLOW_FALLING);
	}

	// ── The walk ──────────────────────────────────────────────────

	private static void tickOne(final ServerPlayer hunter) {
		Now now = NOW.get(hunter.getUUID());
		if (now != null) {
			if (!RollService.rolling(hunter)) {
				now.inOneRoll.clear();
			}
			if (now.aloft > 0 && !aloft(hunter)) {
				now.aloft = 0;
			}
		}
		if (hunter.level().dimension() != Level.NETHER) {
			if (now != null && now.setOut != null) {
				stop(hunter);
			}
			return;
		}
		walk(hunter, now(hunter));
	}

	private static void walk(final ServerPlayer hunter, final Now now) {
		Vec3 here = hunter.position();
		boolean walked = now.last == null || now.last.distanceTo(here) <= STRIDE;
		now.last = here;
		if (!walked || !hunter.isAlive() || hunter.isPassenger() || hunter.isFallFlying() || hunter.getAbilities().flying || here.y > ROOF
			|| Trials.has(hunter, Trial.NETHER_WALK) || !Trials.afield(hunter)) {
			stop(hunter);
			return;
		}
		if (now.setOut == null) {
			now.setOut = here;
		} else if (tick(hunter) % 20 == 0) {
			int away = (int) here.subtract(now.setOut).horizontalDistance();
			if (away < Trial.NETHER_WALK.goal || Bouts.fair(hunter)) {
				Tally.set(hunter, Trial.NETHER_WALK, away);
			}
		}
	}

	private static void stop(final ServerPlayer hunter) {
		Now now = NOW.get(hunter.getUUID());
		if (now != null) {
			now.setOut = null;
		}
		Tally.lose(hunter, Trial.NETHER_WALK);
	}
}
