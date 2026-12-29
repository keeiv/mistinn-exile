package life.shizune.mistinn.hunt;

import life.shizune.mistinn.living.LivingBeast;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.Vec3;

/** A great beast brought down mid-stride by something strung across its way. */
public final class BeastTrips {
	/** Ticks a beast with no stagger of its own stays slowed after it trips. */
	public static final int SLOWED_TICKS = 60;

	private BeastTrips() {
	}

	/**
	 * Trips {@code beast}: it staggers, dazed and open to blows, as it does when it charges into a wall; one with no such
	 * stagger of its own stumbles and is slowed for a while.
	 */
	public static void trip(final GreatBeast beast, final ServerLevel level) {
		switch (beast) {
			case HuntBeast hunted -> hunted.stun(level);
			case Cinderback brute -> daze(brute, level, Cinderback.STUNNED, Cinderback.STUN);
			case Grindmaw roller -> daze(roller, level, Grindmaw.STUNNED, Grindmaw.STUN);
			case LivingBeast living -> living.reel();
			default -> {
				beast.setDeltaMovement(Vec3.ZERO);
				beast.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, SLOWED_TICKS, 3));
				level.sendParticles(ParticleTypes.CRIT, beast.getX(), beast.getY() + 0.5, beast.getZ(), 12, 0.6, 0.2, 0.6, 0.1);
			}
		}
	}

	/** Down in a heap: the rush stopped dead and the daze it has after a wall. */
	private static void daze(final GreatBeast beast, final ServerLevel level, final int stunned, final int time) {
		beast.setDeltaMovement(Vec3.ZERO);
		beast.begin(stunned, time);
		beast.playSound(SoundEvents.ANVIL_LAND, 2.5F, 0.45F);
		level.sendParticles(ParticleTypes.CRIT, beast.getX(), beast.getY() + 0.5, beast.getZ(), 16, 0.8, 0.2, 0.8, 0.1);
	}

	/** The move it rears and roars with. */
	static int roar(final GreatBeast beast) {
		return switch (beast) {
			case Cinderback brute -> Cinderback.ROAR;
			case Grindmaw roller -> Grindmaw.ROAR;
			default -> HuntBeast.ROAR;
		};
	}

	/** The move it is dazed in. */
	static int dazed(final GreatBeast beast) {
		return switch (beast) {
			case Cinderback brute -> Cinderback.STUNNED;
			case Grindmaw roller -> Grindmaw.STUNNED;
			default -> HuntBeast.STUNNED;
		};
	}

	/** Whether this move is lying dazed. */
	static boolean down(final GreatBeast beast, final int move) {
		return move == dazed(beast);
	}

	/** Whether this move is a blow of its own, not standing, roaring or down. */
	public static boolean blow(final GreatBeast beast, final int move) {
		return switch (beast) {
			case HuntBeast hunted -> move >= HuntBeast.FIRST;
			case Cinderback brute -> move != Cinderback.NONE && move != Cinderback.STUNNED && move != Cinderback.ROAR;
			case Grindmaw roller -> move != Grindmaw.NONE && move != Grindmaw.STUNNED && move != Grindmaw.ROAR;
			default -> false;
		};
	}

	/** Whether it is down from a trip or a wall now: dazed, or slowed. */
	public static boolean tripped(final GreatBeast beast) {
		return switch (beast) {
			case HuntBeast hunted -> hunted.move() == HuntBeast.STUNNED;
			case Cinderback brute -> brute.move() == Cinderback.STUNNED;
			case Grindmaw roller -> roller.move() == Grindmaw.STUNNED;
			case LivingBeast living -> living.reeling();
			default -> beast.hasEffect(MobEffects.SLOWNESS);
		};
	}
}
