package life.shizune.mistinn.enemy;

import java.util.Comparator;
import java.util.Iterator;
import java.util.Map;
import java.util.WeakHashMap;
import life.shizune.mistinn.field.BarricadeBlock;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Ravager;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 撞牆: a heavy beast whose charge misses runs on, and if a wall is in the way it runs its head into it. Whatever a
 * hunter's full heavy blow throws is hurt again by the wall it is thrown against, the more the harder it flies.
 */
public final class Slam {
	/** How long one stands there dazed, in ticks. */
	public static final int DAZED = 70;
	/** How long after the miss it is still running on, and how much faster than its lunge. */
	private static final int RUNS_ON = 9;
	private static final double WEIGHT = 0.65;

	/** How long after the blow a body is still flying, and how fast it has to be for the wall to hurt, in blocks a tick. */
	private static final int FLIES = 14;
	private static final double HURTS = 0.22;
	/** Hurt for each block a tick, and the least and the most of it. */
	private static final float HURT = 9.0F;
	private static final float LEAST = 2.0F;
	private static final float MOST = 8.0F;
	/** Ticks one thrown against a wall takes to get off it. */
	private static final int WINDED = 30;

	/** A body on its way: until when, which way (flat, of length one), who threw it, if anyone, and how fast it last went. */
	private record Flight(long until, Vec3 way, @Nullable ServerPlayer thrower, double speed) {
	}

	private static final Map<Mob, Flight> FLYING = new WeakHashMap<>();

	private Slam() {
	}

	public static void init() {
		ServerTickEvents.END_LEVEL_TICK.register(Slam::tick);
	}

	/** A heavy beast's blow went past its hunter: its own weight carries it on. */
	static void charged(final Mob mob, final Vec3 way) {
		EnemyRig rig = EnemyRig.of(mob.getType());
		if (rig != EnemyRig.RAVAGER && rig != EnemyRig.HOGLIN || mob.isBaby() || !StaggerService.staggers(mob)) {
			return;
		}
		mob.setDeltaMovement(mob.getDeltaMovement().add(way.scale(WEIGHT)));
		mob.needsSync = true;
		FLYING.put(mob, new Flight(mob.level().getGameTime() + RUNS_ON, way, null, 0.0));
	}

	/** A hunter's blow has just thrown it: what it flies with now is what it meets a wall with. */
	public static void hurled(final Mob mob, final ServerPlayer thrower) {
		Vec3 flies = mob.getDeltaMovement().multiply(1.0, 0.0, 1.0);
		if (flies.length() > HURTS && !mob.isPassenger()) {
			FLYING.put(mob, new Flight(mob.level().getGameTime() + FLIES, flies.normalize(), thrower, flies.length()));
		}
	}

	private static void tick(final ServerLevel level) {
		for (Iterator<Map.Entry<Mob, Flight>> it = FLYING.entrySet().iterator(); it.hasNext();) {
			Map.Entry<Mob, Flight> entry = it.next();
			Mob mob = entry.getKey();
			if (mob.level() != level) {
				continue;
			}
			Flight flight = entry.getValue();
			if (!mob.isAlive() || level.getGameTime() > flight.until()) {
				it.remove();
				continue;
			}
			BlockHitResult points = points(level, mob, flight.way());
			if (points != null || mob.horizontalCollision) {
				BlockHitResult wall = points != null ? points : wall(level, mob, flight.way());
				if (wall != null) {
					it.remove();
					if (flight.thrower() == null) {
						daze(level, mob, flight.way(), wall);
					} else if (flight.speed() > HURTS) {
						against(level, mob, flight, flight.thrower(), wall);
					}
				}
			} else if (flight.thrower() != null) {
				entry.setValue(new Flight(flight.until(), flight.way(), flight.thrower(), mob.getDeltaMovement().horizontalDistance()));
			}
		}
	}

	/** What it ran into: a wall in its way at the height of its middle, not a step or a fence it brushed past. */
	private static @Nullable BlockHitResult wall(final ServerLevel level, final Mob mob, final Vec3 way) {
		Vec3 middle = mob.position().add(0.0, Math.min(1.2, mob.getBbHeight() * 0.6), 0.0);
		BlockHitResult hit = level.clip(new ClipContext(middle, middle.add(way.scale(mob.getBbWidth() * 0.71 + 0.4)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mob));
		return hit.getType() == HitResult.Type.MISS ? null : hit;
	}

	/** The barricade it is running onto, if there is one: the points stop a body before it has come up against anything hard. */
	private static @Nullable BlockHitResult points(final ServerLevel level, final Mob mob, final Vec3 way) {
		Vec3 ahead = mob.position().add(way.scale(mob.getBbWidth() * 0.5));
		return BlockPos.betweenClosedStream(mob.getBoundingBox().expandTowards(way.scale(0.35))).map(BlockPos::immutable)
			.filter(pos -> level.getBlockState(pos).getBlock() instanceof BarricadeBlock)
			.filter(pos -> Vec3.atCenterOf(pos).subtract(mob.position()).dot(way) > 0.0)
			.min(Comparator.comparingDouble(pos -> pos.distToCenterSqr(ahead)))
			.map(pos -> new BlockHitResult(Vec3.atCenterOf(pos), Direction.getApproximateNearest(way.reverse()), pos, false)).orElse(null);
	}

	private static void against(final ServerLevel level, final Mob mob, final Flight flight, final ServerPlayer thrower, final BlockHitResult wall) {
		mob.damageCooldownTime = 0;
		mob.hurtServer(level, new DamageSource(level.registryAccess().getOrThrow(DamageTypes.FLY_INTO_WALL), thrower), Mth.clamp((float) flight.speed() * HURT, LEAST, MOST));
		BarricadeBlock.impale(level, wall.getBlockPos(), mob, thrower, false);
		mob.setDeltaMovement(flight.way().scale(-0.12));
		mob.needsSync = true;
		if (mob.isAlive()) {
			StaggerService.stagger(mob, WINDED, flight.way());
		}
		Vec3 at = wall.getLocation();
		level.playSound(null, at.x, at.y, at.z, SoundEvents.HOSTILE_BIG_FALL, SoundSource.HOSTILE, 1.2F, 0.75F);
		level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(wall.getBlockPos())), at.x, at.y, at.z, 18, 0.2, 0.4, 0.2, 0.08);
	}

	private static void daze(final ServerLevel level, final Mob mob, final Vec3 way, final BlockHitResult wall) {
		mob.setDeltaMovement(way.scale(-0.25));
		mob.needsSync = true;
		StaggerService.stagger(mob, DAZED, way.scale(-1.0), StaggerService.Way.DAZED);
		Vec3 at = wall.getLocation();
		level.playSound(null, at.x, at.y, at.z, SoundEvents.MACE_SMASH_GROUND, SoundSource.HOSTILE, 1.2F, 0.7F);
		level.playSound(null, mob.getX(), mob.getY(), mob.getZ(), mob instanceof Ravager ? SoundEvents.RAVAGER_STUNNED : SoundEvents.HOGLIN_HURT, SoundSource.HOSTILE, 1.2F, 0.8F);
		level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(wall.getBlockPos())), at.x, at.y, at.z, 40, 0.4, 0.5, 0.4, 0.1);
		level.sendParticles(ParticleTypes.POOF, at.x, at.y, at.z, 10, 0.3, 0.4, 0.3, 0.03);
		BarricadeBlock.impale(level, wall.getBlockPos(), mob, null, true);
	}
}
