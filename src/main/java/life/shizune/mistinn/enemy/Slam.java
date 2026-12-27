package life.shizune.mistinn.enemy;

import java.util.Iterator;
import java.util.Map;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Ravager;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** 撞牆: a heavy beast whose charge misses runs on, and if a wall is in the way it runs its head into it. */
public final class Slam {
	/** How long one stands there dazed, in ticks. */
	public static final int DAZED = 70;
	/** How long after the miss it is still running on, and how much faster than its lunge. */
	private static final int RUNS_ON = 9;
	private static final double WEIGHT = 0.65;

	/** A body on its way: until when, and which way (flat, of length one). */
	private record Flight(long until, Vec3 way) {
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
		FLYING.put(mob, new Flight(mob.level().getGameTime() + RUNS_ON, way));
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
			} else if (mob.horizontalCollision) {
				BlockHitResult wall = wall(level, mob, flight.way());
				if (wall != null) {
					it.remove();
					daze(level, mob, flight.way(), wall);
				}
			}
		}
	}

	/** What it ran into: a wall in its way at the height of its middle, not a step or a fence it brushed past. */
	private static @Nullable BlockHitResult wall(final ServerLevel level, final Mob mob, final Vec3 way) {
		Vec3 middle = mob.position().add(0.0, Math.min(1.2, mob.getBbHeight() * 0.6), 0.0);
		BlockHitResult hit = level.clip(new ClipContext(middle, middle.add(way.scale(mob.getBbWidth() * 0.71 + 0.4)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mob));
		return hit.getType() == HitResult.Type.MISS ? null : hit;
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
	}
}
