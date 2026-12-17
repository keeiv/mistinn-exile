package life.shizune.mistinn.client.duel;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * What an opening throws into the air beside its puffs of smoke: a burst from one place, and a ring running out across
 * the floor. Either is made of a particle named by its id, or of the pieces of a block named by its id (the floor a
 * beast lands on, the pillar it goes through). Only seen: nothing here touches the world.
 */
final class DuelFx {
	private DuelFx() {
	}

	/** A burst thrown up and out from one place: {@code amount} of it (1 is a dozen pieces), {@code spread} blocks wide. */
	static void burst(final ClientLevel level, final Vec3 at, final String what, final float amount, final float spread) {
		ParticleOptions made = of(what);
		int count = Math.round(12.0F * amount);
		for (int i = 0; i < count; i++) {
			// spread by the golden angle, so no two runs of it line up
			double a = i * 2.399963;
			double r = spread * Math.sqrt((i + 0.5) / count);
			double out = 0.04 + 0.1 * r / Math.max(0.5, spread);
			level.addAlwaysVisibleParticle(made, true, at.x + Math.cos(a) * r, at.y + (i % 5) * 0.12, at.z + Math.sin(a) * r,
				Math.cos(a) * out, 0.12 + (i % 7) * 0.035, Math.sin(a) * out);
		}
	}

	/** A ring on the floor {@code radius} blocks out from one place, its pieces thrown outward at {@code speed}. */
	static void ring(final ClientLevel level, final Vec3 at, final String what, final float radius, final float speed) {
		ParticleOptions made = of(what);
		int count = Math.max(12, Math.round(radius * 8.0F));
		for (int i = 0; i < count; i++) {
			double a = i * Math.PI * 2.0 / count;
			level.addAlwaysVisibleParticle(made, true, at.x + Math.cos(a) * radius, at.y + 0.1 + (i % 3) * 0.1, at.z + Math.sin(a) * radius,
				Math.cos(a) * speed, 0.05 + (i % 4) * 0.03, Math.sin(a) * speed);
		}
	}

	/** A particle by its id, or the pieces of the block of that id; a puff when it is neither. */
	private static ParticleOptions of(final String what) {
		Identifier id = Identifier.tryParse(what);
		if (id != null) {
			ParticleType<?> type = BuiltInRegistries.PARTICLE_TYPE.getValue(id);
			if (type instanceof ParticleOptions simple) {
				return simple;
			}
			Block block = BuiltInRegistries.BLOCK.getValue(id);
			if (block != Blocks.AIR) {
				return new BlockParticleOption(ParticleTypes.BLOCK, block.defaultBlockState());
			}
		}
		return ParticleTypes.POOF;
	}
}
