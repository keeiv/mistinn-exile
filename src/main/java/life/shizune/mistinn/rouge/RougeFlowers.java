package life.shizune.mistinn.rouge;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import life.shizune.mistinn.registry.RougeSounds;
import life.shizune.mistinn.wits.Lie;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The flowers it has come up where it means them to: first a ring of petals on the ground, that says where and does not move
 * again; and then, a good while later, all of it at once.
 */
final class RougeFlowers {
	/** How far about it a flower is felt, and how high. */
	static final double WIDE = 2.7;
	private static final double HIGH = 4.5;
	/** How far under the feet of somebody in the water. */
	private static final double SINKS = 0.5;
	static final DustParticleOptions RED = new DustParticleOptions(0xD8342C, 1.5F);
	static final DustParticleOptions PALE = new DustParticleOptions(0xF6E3D6, 1.1F);

	/** One of them: where, when it was set, when it comes up, and how hard. */
	private record Flower(Vec3 at, int set, int comes, float harm) {
	}

	private final Rougeveil rouge;
	private final Lie lie;
	private final List<Flower> out = new ArrayList<>();

	RougeFlowers(final Rougeveil rouge, final Lie lie) {
		this.rouge = rouge;
		this.lie = lie;
	}

	/** Sets one on the ground here, to come up so many ticks from now, or in the water for somebody who is down in that; whether there is anything for it to come up out of. */
	boolean sets(final Vec3 at, final int soon, final float harm) {
		float top = this.lie.top(at.x, at.z, at.y);
		boolean under = this.rouge.level().getFluidState(BlockPos.containing(at.x, at.y + 1.0, at.z)).is(FluidTags.WATER);
		if (!under && (Float.isNaN(top) || Math.abs(top - at.y) > 5.0F)) {
			return false;
		}
		this.out.add(new Flower(new Vec3(at.x, under ? at.y - SINKS : top, at.z), this.rouge.tickCount, this.rouge.tickCount + soon, harm));
		return true;
	}

	/** Whether any is still to come. */
	boolean out() {
		return !this.out.isEmpty();
	}

	/** Whether somebody here would be in one of them as it comes up. */
	boolean in(final Vec3 at) {
		return this.out.stream().anyMatch(each -> each.at.subtract(at).horizontalDistance() < WIDE + 0.4);
	}

	void tick(final ServerLevel level) {
		int now = this.rouge.tickCount;
		for (Iterator<Flower> each = this.out.iterator(); each.hasNext();) {
			Flower flower = each.next();
			if (now >= flower.comes) {
				each.remove();
				this.comes(level, flower);
			} else if ((now - flower.set) % 2 == 0) {
				shows(level, flower, (now - flower.set) / (double) (flower.comes - flower.set));
			}
		}
	}

	/** A ring of petals where it will be, drawing together as the time comes. */
	private static void shows(final ServerLevel level, final Flower flower, final double gone) {
		for (int i = 0; i < 14; i++) {
			double turn = i * Math.PI / 7.0 + gone * 2.4;
			level.sendParticles(RED, flower.at.x + Math.cos(turn) * WIDE, flower.at.y + 0.15, flower.at.z + Math.sin(turn) * WIDE, 1, 0.05, 0.02, 0.05, 0.0);
			if (i % 2 == 0) {
				double in = WIDE * (1.0 - gone);
				level.sendParticles(PALE, flower.at.x + Math.cos(turn) * in, flower.at.y + 0.2, flower.at.z + Math.sin(turn) * in, 1, 0.03, 0.02, 0.03, 0.0);
			}
		}
	}

	private void comes(final ServerLevel level, final Flower flower) {
		Vec3 at = flower.at;
		level.sendParticles(RED, at.x, at.y + 1.6, at.z, 70, 0.9, 1.5, 0.9, 0.02);
		level.sendParticles(PALE, at.x, at.y + 2.4, at.z, 24, 0.6, 1.4, 0.6, 0.02);
		level.sendParticles(ParticleTypes.CHERRY_LEAVES, at.x, at.y + 3.4, at.z, 26, 1.4, 0.8, 1.4, 0.0);
		level.playSound(null, at.x, at.y, at.z, RougeSounds.FLARES, SoundSource.HOSTILE, 1.0F, 1.0F);
		for (LivingEntity each : level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(WIDE + 1.0, HIGH, WIDE + 1.0), RougeBlows::hurts)) {
			double far = Math.max(0.0, each.position().subtract(at).horizontalDistance() - each.getBbWidth() * 0.5);
			if (far < WIDE && each.getY() > at.y - 1.0 && each.getY() < at.y + HIGH && this.rouge.strikes(level, each, flower.harm, at, false)) {
				each.push(0.0, 0.42, 0.0);
				each.syncVelocity = true;
				this.rouge.harmed(each);
			}
		}
	}

	void wither() {
		this.out.clear();
	}
}
