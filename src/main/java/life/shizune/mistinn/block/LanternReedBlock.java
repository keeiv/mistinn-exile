package life.shizune.mistinn.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/**
 * 燈蘆, the lantern reed of the fens: a tall reed whose seed heads glow like paper lanterns. Now and then a mote of the
 * light comes loose from a head and drifts up and away over the water, more often after dark.
 */
public class LanternReedBlock extends DoublePlantBlock {
	public LanternReedBlock(final Properties properties) {
		super(properties);
	}

	@Override
	public void animateTick(final BlockState state, final Level level, final BlockPos pos, final RandomSource random) {
		if (state.getValue(HALF) != DoubleBlockHalf.UPPER || random.nextInt(level.isDarkOutside() ? 5 : 40) != 0) {
			return;
		}
		// from the seed head, wandering a little as it rises
		double x = pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.5;
		double y = pos.getY() + 0.55 + random.nextDouble() * 0.35;
		double z = pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.5;
		level.addParticle(ParticleTypes.GLOW, x, y, z, (random.nextDouble() - 0.5) * 0.02, 0.012 + random.nextDouble() * 0.01,
			(random.nextDouble() - 0.5) * 0.02);
	}
}
