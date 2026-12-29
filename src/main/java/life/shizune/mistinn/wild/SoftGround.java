package life.shizune.mistinn.wild;

import life.shizune.mistinn.Mistinn;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Ground that takes a print: snow, sand and mud from any foot, and turf and earth too from a great beast's. */
public final class SoftGround {
	/** What takes a print from whatever walks there. */
	public static final TagKey<Block> ANY = TagKey.create(Registries.BLOCK, Mistinn.id("takes_prints"));
	/** What takes one from something with a great beast's weight. */
	public static final TagKey<Block> HEAVY = TagKey.create(Registries.BLOCK, Mistinn.id("takes_heavy_prints"));

	private SoftGround() {
	}

	/** How high the soft ground lies where a foot comes down, as it is seen and not as it is stood on; not a number where it is hard. */
	public static double top(final Level level, final double x, final double y, final double z, final TagKey<Block> soft) {
		BlockPos feet = BlockPos.containing(x, y + 0.01, z);
		BlockState here = level.getBlockState(feet);
		if (here.is(soft)) {
			return feet.getY() + here.getShape(level, feet).max(Direction.Axis.Y);
		}
		BlockPos under = feet.below();
		BlockState below = level.getBlockState(under);
		if (!below.is(soft) || !here.getFluidState().isEmpty() || !here.getCollisionShape(level, feet).isEmpty()) {
			return Double.NaN;
		}
		return under.getY() + below.getShape(level, under).max(Direction.Axis.Y);
	}

	/** As {@link #top}, but only where it is level under the whole of a print that reaches this far from its middle. */
	public static double level(final Level level, final Vec3 foot, final Vec3 ahead, final double reach, final TagKey<Block> soft) {
		double top = top(level, foot.x, foot.y, foot.z, soft);
		for (int corner = 0; corner < 4 && !Double.isNaN(top); corner++) {
			double along = (corner & 1) == 0 ? reach : -reach;
			double over = (corner & 2) == 0 ? reach : -reach;
			if (!(Math.abs(top(level, foot.x + ahead.x * along - ahead.z * over, top, foot.z + ahead.z * along + ahead.x * over, soft) - top) < 0.02)) {
				return Double.NaN;
			}
		}
		return top;
	}

	/** Whether the ground a print is in is still there, at the height it was; dug up or built over, it is not. */
	public static boolean lies(final Level level, final Vec3 at, final TagKey<Block> soft) {
		return Math.abs(top(level, at.x, at.y, at.z, soft) - at.y) < 0.02;
	}

	/** Whether rain or snow is coming down on a print. */
	public static boolean wet(final Level level, final Vec3 at) {
		BlockPos above = BlockPos.containing(at.x, at.y + 0.5, at.z);
		return level.getRainLevel(1.0F) > 0.2F && level.canSeeSky(above) && level.getBiome(above).value().getPrecipitationAt(above, level.getSeaLevel()) != Biome.Precipitation.NONE;
	}
}
