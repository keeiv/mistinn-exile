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

	/**
	 * Whether a mote comes loose from a seed head on this call: about one in two after dark, one in twenty by day. A block near
	 * the hunter is called about once every fifty ticks, so after dark each reed lets one go every few seconds.
	 */
	public static boolean drifts(final long clock, final RandomSource random) {
		return random.nextInt(dark(clock) ? 2 : 20) == 0;
	}

	/** After dusk and before dawn by the world's clock (the client's own sky darkness is not kept). */
	public static boolean dark(final long clock) {
		long time = Math.floorMod(clock, 24000L);
		return time > 13000L && time < 23000L;
	}

	@Override
	public void animateTick(final BlockState state, final Level level, final BlockPos pos, final RandomSource random) {
		if (state.getValue(HALF) != DoubleBlockHalf.UPPER || !drifts(level.getOverworldClockTime(), random)) {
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
