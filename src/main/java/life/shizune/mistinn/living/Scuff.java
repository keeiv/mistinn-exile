package life.shizune.mistinn.living;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** What the ground is made of, thrown up by whatever has come down on it. */
final class Scuff {
	private Scuff() {
	}

	static void up(final Level level, final RandomSource random, final double x, final double y, final double z, final int much, final double wide, final double hard) {
		BlockState under = level.getBlockState(BlockPos.containing(x, y - 0.3, z));
		if (under.isAir()) {
			return;
		}
		BlockParticleOption dust = new BlockParticleOption(ParticleTypes.BLOCK, under);
		if (level instanceof ServerLevel here) {
			here.sendParticles(dust, x, y + 0.15, z, much, wide, 0.1, wide, hard);
			return;
		}
		for (int i = 0; i < much; i++) {
			double turn = random.nextDouble() * Math.PI * 2.0;
			double out = Math.sqrt(random.nextDouble()) * wide;
			level.addParticle(dust, x + Math.cos(turn) * out, y + 0.15, z + Math.sin(turn) * out, Math.cos(turn) * hard, hard * 1.4, Math.sin(turn) * hard);
		}
	}
}
