package life.shizune.mistinn.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CarpetBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 燈苔, the lantern moss: a thin moss over the fen's peat, pricked with cold light. After dark a point of it now and then
 * lifts off the moss and hangs a moment just above it.
 */
public class LanternMossBlock extends CarpetBlock {
	public LanternMossBlock(final Properties properties) {
		super(properties);
	}

	/** Whether a point of light lifts off the moss on this call: only after dark, about one in eight. */
	public static boolean lifts(final long clock, final RandomSource random) {
		return LanternReedBlock.dark(clock) && random.nextInt(8) == 0;
	}

	@Override
	public void animateTick(final BlockState state, final Level level, final BlockPos pos, final RandomSource random) {
		if (!lifts(level.getOverworldClockTime(), random)) {
			return;
		}
		level.addParticle(ParticleTypes.GLOW, pos.getX() + random.nextDouble(), pos.getY() + 0.12, pos.getZ() + random.nextDouble(),
			0.0, 0.004 + random.nextDouble() * 0.004, 0.0);
	}
}
