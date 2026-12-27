package life.shizune.mistinn.sound;

import it.unimi.dsi.fastutil.objects.Reference2FloatOpenHashMap;
import life.shizune.mistinn.field.SandbagsBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * What a block does to sound. Off its face some of it comes back: nearly all off stone, glass and metal, about half off
 * wood and earth, little off wool, snow and moss. Through its depth some of it is swallowed: a whole solid block takes
 * one measure, wool nearly two, sandbags one and a half, glass under half, a closed door most of one, leaves and water a little; a fence or a
 * plant hardly any. Blocks are told apart by the sound they make underfoot, which already sorts them by what they are
 * made of.
 */
public final class Surfaces {
	/** How much a whole solid block swallows on the way through; the yardstick for the rest. */
	public static final float SOLID = 1.0F;
	private static final float WOOL = 1.8F;
	private static final float DOOR = 0.8F;
	private static final float LAVA = 0.6F;
	private static final float GLASS = 0.45F;
	private static final float PARTIAL = 0.35F;
	private static final float CARPET = 0.3F;
	private static final float WATER = 0.25F;
	private static final float LEAVES = 0.15F;
	private static final float OPEN_DOOR = 0.05F;
	private static final float THIN = 0.03F;

	/** What comes back off a face nobody has named. */
	private static final float PLAIN = 0.55F;
	private static final Reference2FloatOpenHashMap<SoundType> REFLECT = new Reference2FloatOpenHashMap<>();

	static {
		REFLECT.defaultReturnValue(PLAIN);
		give(0.93F, SoundType.STONE, SoundType.DEEPSLATE, SoundType.DEEPSLATE_BRICKS, SoundType.DEEPSLATE_TILES, SoundType.POLISHED_DEEPSLATE,
			SoundType.TUFF, SoundType.TUFF_BRICKS, SoundType.POLISHED_TUFF, SoundType.CALCITE, SoundType.BASALT, SoundType.NETHER_BRICKS,
			SoundType.DRIPSTONE_BLOCK, SoundType.MUD_BRICKS, SoundType.RESIN_BRICKS, SoundType.BONE_BLOCK, SoundType.LODESTONE,
			SoundType.GILDED_BLACKSTONE, SoundType.NETHER_ORE, SoundType.NETHER_GOLD_ORE, SoundType.CINNABAR);
		give(0.95F, SoundType.METAL, SoundType.IRON, SoundType.COPPER, SoundType.COPPER_BULB, SoundType.ANVIL, SoundType.NETHERITE_BLOCK,
			SoundType.ANCIENT_DEBRIS, SoundType.HEAVY_CORE, SoundType.VAULT, SoundType.TRIAL_SPAWNER, SoundType.SPAWNER, SoundType.GLASS,
			SoundType.AMETHYST, SoundType.CORAL_BLOCK);
		give(0.7F, SoundType.NETHERRACK, SoundType.PACKED_MUD, SoundType.DECORATED_POT, SoundType.FROGLIGHT, SoundType.SHROOMLIGHT);
		give(0.62F, SoundType.WOOD, SoundType.BAMBOO_WOOD, SoundType.CHERRY_WOOD, SoundType.NETHER_WOOD, SoundType.LADDER,
			SoundType.CHISELED_BOOKSHELF, SoundType.SHELF, SoundType.SCAFFOLDING);
		give(0.42F, SoundType.GRAVEL, SoundType.SAND, SoundType.SUSPICIOUS_SAND, SoundType.SUSPICIOUS_GRAVEL, SoundType.ROOTED_DIRT,
			SoundType.MUD, SoundType.SOUL_SAND, SoundType.SOUL_SOIL, SoundType.NYLIUM, SoundType.WART_BLOCK, SoundType.GRASS);
		give(0.12F, SoundType.WOOL, SoundType.SNOW, SoundType.POWDER_SNOW, SoundType.MOSS, SoundType.MOSS_CARPET, SoundType.SCULK,
			SoundType.SCULK_CATALYST, SoundType.HONEY_BLOCK, SoundType.SLIME_BLOCK, SoundType.SPONGE, SoundType.WET_SPONGE, SoundType.STRAW_BED,
			SoundType.AZALEA_LEAVES, SoundType.CHERRY_LEAVES, SoundType.POPLAR_LEAVES);
	}

	private Surfaces() {
	}

	private static void give(final float back, final SoundType... types) {
		for (SoundType type : types) {
			REFLECT.put(type, back);
		}
	}

	/** How much of a sound comes back off this block's face, from none to all of it. */
	public static float reflect(final BlockState state) {
		return REFLECT.getFloat(state.getSoundType());
	}

	/** Whether a sound meets this block as a face to come back off, rather than passing through or round it. */
	public static boolean face(final BlockState state, final BlockGetter level, final BlockPos pos) {
		return !state.isAir() && (state.isCollisionShapeFullBlock(level, pos) || closedDoor(state));
	}

	/** How much this block swallows of a sound passing through it, in whole solid blocks. */
	public static float damping(final BlockState state, final BlockGetter level, final BlockPos pos) {
		if (state.isAir()) {
			return 0.0F;
		}
		if (state.is(BlockTags.LEAVES)) {
			return LEAVES;
		}
		if (state.is(BlockTags.WOOL)) {
			return WOOL;
		}
		if (state.is(BlockTags.WOOL_CARPETS)) {
			return CARPET;
		}
		if (state.is(BlockTags.DOORS) || state.is(BlockTags.TRAPDOORS)) {
			return closedDoor(state) ? DOOR : OPEN_DOOR;
		}
		if (state.getBlock() instanceof SandbagsBlock) {
			return SandbagsBlock.swallows(state);
		}
		if (state.isCollisionShapeFullBlock(level, pos)) {
			return state.getSoundType() == SoundType.GLASS ? GLASS : SOLID;
		}
		if (!state.getFluidState().isEmpty()) {
			return state.getFluidState().is(FluidTags.LAVA) ? LAVA : WATER;
		}
		return state.getCollisionShape(level, pos).isEmpty() ? THIN : PARTIAL;
	}

	private static boolean closedDoor(final BlockState state) {
		return (state.is(BlockTags.DOORS) || state.is(BlockTags.TRAPDOORS)) && state.hasProperty(BlockStateProperties.OPEN)
			&& !state.getValue(BlockStateProperties.OPEN);
	}
}
