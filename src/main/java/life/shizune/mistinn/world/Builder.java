package life.shizune.mistinn.world;

import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.registry.MistinnBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.entity.BrushableBlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.entity.SignTextSlot;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * Places a structure's blocks around an origin (the centre of its floor). Coordinates are
 * relative: x east, y up, z south. Used by world generation and by the spawn station alike.
 *
 * <p>A builder can be {@linkplain #rotated turned} a quarter at a time: coordinates and every
 * block's facing turn with it, so one plan stands in four orientations.
 */
public final class Builder {
	/**
	 * Every block goes in without the shape updates a placement sends its neighbours, and with drops off. Left on, setting
	 * a block (or clearing one) next to a grass tuft, a flower, a crop or a lantern asked it whether it still had its
	 * support, and every one that did not popped off as an item: seeds all round a new building, lanterns from a build
	 * only partway done. Fences, walls, panes and stairs are joined once at the end by {@link #settle} instead.
	 */
	private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;
	/** How far {@link #surface} looks down through plants and leaves for the ground. */
	private static final int SURFACE_SEARCH = 24;

	private final WorldGenLevel level;
	private final BlockPos origin;
	private final RandomSource random;
	private final Rotation rotation;
	/** Fences, bars, walls and stairs placed so far: {@link #settle} joins them to their neighbours. */
	private final List<BlockPos> joints;

	public Builder(final WorldGenLevel level, final BlockPos origin, final RandomSource random) {
		this(level, origin, random, Rotation.NONE, new ArrayList<>());
	}

	private Builder(final WorldGenLevel level, final BlockPos origin, final RandomSource random, final Rotation rotation, final List<BlockPos> joints) {
		this.level = level;
		this.origin = origin;
		this.random = random;
		this.rotation = rotation;
		this.joints = joints;
	}

	/** The bell a hunter rests at in the world this goes up in. */
	public Block bell() {
		return MistinnBlocks.GOLDEN_BELL;
	}

	/** The same structure turned by {@code turn} (on top of any turn this builder already has). */
	public Builder rotated(final Rotation turn) {
		return new Builder(this.level, this.origin, this.random, this.rotation.getRotated(turn), this.joints);
	}

	/** A random quarter turn of this builder. */
	public Builder anyTurn() {
		return this.rotated(Rotation.values()[this.random.nextInt(4)]);
	}

	public RandomSource random() {
		return this.random;
	}

	/** True with the given chance. */
	public boolean chance(final float chance) {
		return this.random.nextFloat() < chance;
	}

	/** One of the options, picked at random. */
	@SafeVarargs
	public final <T> T pick(final T... options) {
		return options[this.random.nextInt(options.length)];
	}

	/** Adds an entity at a relative block position (centred on the block), facing {@code yaw}. */
	public void spawn(final net.minecraft.world.entity.EntityType<?> type, final int x, final int y, final int z, final float yaw) {
		this.spawn(type, x, y, z, yaw, entity -> { });
	}

	/**
	 * Spawns a creature, set up by {@code before} first: in world generation it is written down
	 * the moment it is added, so anything after that would be lost.
	 */
	public <T extends net.minecraft.world.entity.Entity> void spawn(final net.minecraft.world.entity.EntityType<T> type, final int x, final int y, final int z,
		final float yaw, final java.util.function.Consumer<T> before) {
		T entity = type.create(this.level.getLevel(), net.minecraft.world.entity.EntitySpawnReason.STRUCTURE);
		if (entity == null) {
			return;
		}
		BlockPos pos = this.at(x, y, z);
		entity.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, yaw, 0.0F);
		before.accept(entity);
		this.level.addFreshEntityWithPassengers(entity);
	}

	/** The level being built in. */
	public WorldGenLevel level() {
		return this.level;
	}

	public BlockPos at(final int x, final int y, final int z) {
		return switch (this.rotation) {
			case NONE -> this.origin.offset(x, y, z);
			case CLOCKWISE_90 -> this.origin.offset(-z, y, x);
			case CLOCKWISE_180 -> this.origin.offset(-x, y, -z);
			case COUNTERCLOCKWISE_90 -> this.origin.offset(z, y, -x);
		};
	}

	public BlockState get(final int x, final int y, final int z) {
		return this.level.getBlockState(this.at(x, y, z));
	}

	public void set(final int x, final int y, final int z, final BlockState state) {
		BlockState turned = state.rotate(this.rotation);
		BlockPos pos = this.at(x, y, z);
		this.level.setBlock(pos, turned, FLAGS);
		this.sweepLoose(pos.above());
		Block block = turned.getBlock();
		if (block instanceof CrossCollisionBlock || block instanceof WallBlock || block instanceof StairBlock) {
			this.joints.add(pos);
		}
	}

	/**
	 * Takes away a plant standing at {@code pos} that has just lost its ground (a tuft of grass on what is now stone, the
	 * top half of a tall plant whose bottom half is gone), quietly, so it neither hangs in the air nor drops.
	 */
	private void sweepLoose(final BlockPos pos) {
		BlockState state = this.level.getBlockState(pos);
		if (state.getBlock() instanceof VegetationBlock && !state.canSurvive(this.level, pos)) {
			this.level.setBlock(pos, Blocks.AIR.defaultBlockState(), FLAGS);
		}
	}

	public void set(final int x, final int y, final int z, final Block block) {
		this.set(x, y, z, block.defaultBlockState());
	}

	/** Sets the block with the given chance; otherwise leaves what is there. */
	public void maybe(final float chance, final int x, final int y, final int z, final Block block) {
		if (this.random.nextFloat() < chance) {
			this.set(x, y, z, block);
		}
	}

	public void fill(final int x0, final int y0, final int z0, final int x1, final int y1, final int z1, final Block block) {
		for (int y = Math.min(y0, y1); y <= Math.max(y0, y1); y++) {
			for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) {
				for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) {
					this.set(x, y, z, block);
				}
			}
		}
	}

	/** Empties the space, so nothing grows or stands inside the structure. */
	public void clear(final int x0, final int y0, final int z0, final int x1, final int y1, final int z1) {
		this.fill(x0, y0, z0, x1, y1, z1, Blocks.AIR);
	}

	/** Props a floor block up with a column down to the ground, so it never floats. */
	public void footing(final int x, final int z, final Block block, final int maxDepth) {
		this.footing(x, 0, z, block, maxDepth);
	}

	/** Props the block at height {@code y} up with a column down to the ground. */
	public void footing(final int x, final int y, final int z, final Block block, final int maxDepth) {
		for (int d = y - 1; d >= y - maxDepth; d--) {
			BlockPos pos = this.at(x, d, z);
			BlockState there = this.level.getBlockState(pos);
			if (!there.isAir() && !there.canBeReplaced() && there.getFluidState().isEmpty()) {
				return;
			}
			this.level.setBlock(pos, block.defaultBlockState(), FLAGS);
			this.sweepLoose(pos.above());
		}
	}

	public void facing(final int x, final int y, final int z, final Block block, final Direction direction) {
		BlockState state = block.defaultBlockState();
		if (state.hasProperty(HorizontalDirectionalBlock.FACING)) {
			state = state.setValue(HorizontalDirectionalBlock.FACING, direction);
		} else if (state.hasProperty(BlockStateProperties.FACING)) {
			state = state.setValue(BlockStateProperties.FACING, direction);
		}
		this.set(x, y, z, state);
	}

	/**
	 * A wall sign facing {@code facing}, its front written and waxed so no one can change it. The
	 * words go in only where the sign's block entity exists at once, in a loaded level; in world
	 * generation the sign stays blank.
	 */
	public void sign(final int x, final int y, final int z, final Block wallSign, final Direction facing, final SignText text) {
		this.facing(x, y, z, wallSign, facing);
		BlockPos pos = this.at(x, y, z);
		if (this.level.getBlockEntity(pos) instanceof SignBlockEntity sign) {
			sign.setText(text, SignTextSlot.FRONT);
			sign.setWaxed(true);
			sign.setChanged();
			if (this.level instanceof net.minecraft.server.level.ServerLevel server) {
				BlockState state = server.getBlockState(pos);
				server.sendBlockUpdated(pos, state, state, Block.UPDATE_CLIENTS);
			}
		}
	}

	// ── Shaped blocks ─────────────────────────────────────────────

	/** A stair whose tall back faces {@code facing}; {@code top} hangs it upside down. */
	public void stairs(final int x, final int y, final int z, final Block block, final Direction facing, final boolean top) {
		this.set(x, y, z, block.defaultBlockState()
			.setValue(BlockStateProperties.HORIZONTAL_FACING, facing)
			.setValue(BlockStateProperties.HALF, top ? Half.TOP : Half.BOTTOM));
	}

	/** A slab in the lower half of the block, or the upper one. */
	public void slab(final int x, final int y, final int z, final Block block, final boolean top) {
		this.set(x, y, z, block.defaultBlockState().setValue(BlockStateProperties.SLAB_TYPE, top ? SlabType.TOP : SlabType.BOTTOM));
	}

	/** A log, chain or pillar lying along {@code axis}. */
	public void axis(final int x, final int y, final int z, final Block block, final Direction.Axis axis) {
		this.set(x, y, z, block.defaultBlockState().setValue(BlockStateProperties.AXIS, axis));
	}

	/** A lantern hanging from the block above. */
	public void hanging(final int x, final int y, final int z, final Block lantern) {
		this.set(x, y, z, lantern.defaultBlockState().setValue(BlockStateProperties.HANGING, true));
	}

	/** One to four candles, burnt out unless {@code lit}. */
	public void candles(final int x, final int y, final int z, final Block candle, final int count, final boolean lit) {
		this.set(x, y, z, candle.defaultBlockState()
			.setValue(BlockStateProperties.CANDLES, Math.max(1, Math.min(4, count)))
			.setValue(BlockStateProperties.LIT, lit));
	}

	/**
	 * A three-wide walk from a threshold to the local ground. Cut into a bank or prop up a drop,
	 * leaving a level step at each end. Descending stairs belong on the higher of the two squares.
	 */
	public void approach(final int x, final int z, final Direction out, final int length, final Block paving, final Block stairs) {
		int dx = out.getStepX();
		int dz = out.getStepZ();
		int rise = Math.clamp(this.surface(x + dx * length, z + dz * length), 2 - length, length - 2);
		for (int i = 0; i <= length; i++) {
			int y = Integer.signum(rise) * Math.min(Math.abs(rise), Math.max(0, i - 1));
			boolean slope = rise > 0 ? i >= 2 && i <= rise + 1 : i >= 1 && i <= -rise;
			for (int side = -1; side <= 1; side++) {
				int sx = x + i * dx + side * dz;
				int sz = z + i * dz - side * dx;
				this.footing(sx, y, sz, Blocks.COBBLESTONE, 12);
				this.clear(sx, y + 1, sz, sx, y + 3, sz);
				if (slope) {
					this.stairs(sx, y, sz, stairs, rise > 0 ? out : out.getOpposite(), false);
				} else {
					this.set(sx, y, sz, paving);
				}
			}
		}
	}

	/**
	 * Square winding stair inside a finished shaft. The start is one square past the middle of a side.
	 * Turn on level blocks, rise on straight runs only, and cut the upper floor wherever a head would hit it.
	 */
	public void windingStair(final int radius, final int floor, final int deck, final Direction start, final Block step, final Block stone) {
		if (radius < 2 || !start.getAxis().isHorizontal()) {
			throw new IllegalArgumentException("A horizontal side and radius of at least two are required");
		}
		int x = start.getStepX() * radius;
		int z = start.getStepZ() * radius;
		Direction up = start.getCounterClockWise();
		int y = floor;
		while (y < deck) {
			x += up.getStepX();
			z += up.getStepZ();
			if (Math.abs(x) == radius && Math.abs(z) == radius) {
				this.set(x, y, z, stone);
				up = up.getCounterClockWise();
			} else {
				y++;
				this.stairs(x, y, z, step, up, false);
				if (y > floor + 1) {
					this.set(x, y - 1, z, stone);
				}
				if (y >= floor + 6 && (y - floor) % 6 == 0) {
					this.hanging(x, y - 2, z, Blocks.LANTERN);
				}
			}
			this.clear(x, y + 1, z, x, y + 3, z);
		}
	}

	/** Both halves of a door in the doorway at {@code y}, {@code y + 1}. */
	public void door(final int x, final int y, final int z, final Block door, final Direction facing, final boolean open) {
		BlockState lower = door.defaultBlockState()
			.setValue(BlockStateProperties.HORIZONTAL_FACING, facing)
			.setValue(BlockStateProperties.OPEN, open)
			.setValue(BlockStateProperties.DOOR_HINGE, DoorHingeSide.LEFT);
		this.set(x, y, z, lower.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.LOWER));
		this.set(x, y + 1, z, lower.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER));
	}

	/** A bed with its head at the position and its foot one block away from {@code facing}. */
	public void bed(final int x, final int y, final int z, final Block bed, final Direction facing) {
		BlockState state = bed.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, facing);
		this.set(x, y, z, state.setValue(BlockStateProperties.BED_PART, BedPart.HEAD));
		this.set(x - facing.getStepX(), y, z - facing.getStepZ(), state.setValue(BlockStateProperties.BED_PART, BedPart.FOOT));
	}

	/** A barrel or chest that fills itself from a loot table the first time it is opened. */
	public void container(final int x, final int y, final int z, final Block block, final Direction direction, final String lootTable) {
		this.facing(x, y, z, block, direction);
		ResourceKey<LootTable> key = ResourceKey.create(Registries.LOOT_TABLE, Mistinn.id(lootTable));
		RandomizableContainer.setBlockEntityLootTable(this.level, this.random, this.at(x, y, z), key);
	}

	/**
	 * Hides things in the open ground round the structure, for whoever comes with a brush: up to {@code count} of them, between
	 * {@code near} and {@code far} blocks out, wherever the dry ground is earth, sand, gravel or salt and nothing stands on it.
	 */
	public void bury(final int count, final int near, final int far, final String lootTable) {
		ResourceKey<LootTable> key = ResourceKey.create(Registries.LOOT_TABLE, Mistinn.id(lootTable));
		int hidden = 0;
		for (int i = 0; i < count * 12 && hidden < count; i++) {
			double angle = this.random.nextDouble() * Math.PI * 2.0;
			double out = near + this.random.nextDouble() * (far - near);
			int x = (int) Math.round(Math.cos(angle) * out);
			int z = (int) Math.round(Math.sin(angle) * out);
			int y = this.surface(x, z);
			BlockState ground = this.get(x, y, z);
			boolean sand = ground.is(BlockTags.SAND);
			if (Math.abs(y) > 3 || this.wet(x, z) || !this.get(x, y + 1, z).canBeReplaced() || !this.get(x, y - 1, z).isCollisionShapeFullBlock(this.level, this.at(x, y - 1, z))
				|| !sand && !ground.is(BlockTags.SUBSTRATE_OVERWORLD) && !ground.is(Blocks.GRAVEL) && !ground.is(Blocks.CALCITE)) {
				continue;
			}
			this.set(x, y, z, sand ? Blocks.SUSPICIOUS_SAND : Blocks.SUSPICIOUS_GRAVEL);
			if (this.level.getBlockEntity(this.at(x, y, z)) instanceof BrushableBlockEntity brushed) {
				brushed.setLootTable(key, this.random.nextLong());
			}
			hidden++;
		}
	}

	// ── The ground ────────────────────────────────────────────────

	/**
	 * Height of the ground's top block at a relative column. While the world is being made the surface is read as world
	 * generation keeps it; once it is made (a station built when a server starts, a city built as it is walked to) that
	 * map is gone, so the finished world's own is read instead.
	 */
	public int groundY(final int x, final int z) {
		BlockPos pos = this.at(x, 0, z);
		Heightmap.Types surface = this.level instanceof net.minecraft.server.level.WorldGenRegion ? Heightmap.Types.WORLD_SURFACE_WG : Heightmap.Types.WORLD_SURFACE;
		return this.level.getHeight(surface, pos.getX(), pos.getZ()) - 1;
	}

	/**
	 * Height of the ground at a relative column, relative to the origin: the top solid block,
	 * looking past grass, flowers, leaves and logs. Water counts as ground (see {@link #wet}).
	 */
	public int surface(final int x, final int z) {
		BlockPos column = this.at(x, 0, z);
		int y = this.groundY(x, z);
		for (int i = 0; i < SURFACE_SEARCH; i++) {
			BlockPos pos = new BlockPos(column.getX(), y, column.getZ());
			BlockState state = this.level.getBlockState(pos);
			if (!state.getFluidState().isEmpty()) {
				break;
			}
			if (state.isFaceSturdy(this.level, pos, Direction.UP) && !(state.getBlock() instanceof LeavesBlock) && !state.is(BlockTags.LOGS)) {
				break;
			}
			y--;
		}
		return y - this.origin.getY();
	}

	/** Whether the ground at a relative column is under water. */
	public boolean wet(final int x, final int z) {
		return !this.get(x, this.surface(x, z), z).getFluidState().isEmpty();
	}

	/**
	 * Swaps the ground's top block at a column for {@code block}, if the ground there is dry and
	 * within {@code reach} of the origin's height. Returns the ground's height, or
	 * {@link Integer#MIN_VALUE} if it was left alone.
	 */
	public int cover(final int x, final int z, final Block block, final int reach) {
		int y = this.surface(x, z);
		if (Math.abs(y) > reach || this.wet(x, z)) {
			return Integer.MIN_VALUE;
		}
		this.set(x, y, z, block);
		return y;
	}

	/**
	 * Stands a block on the dry ground at a column, if the ground is within {@code reach} of the
	 * origin's height and the spot is free. Returns the height it was placed at, or
	 * {@link Integer#MIN_VALUE}.
	 */
	public int onGround(final int x, final int z, final BlockState state, final int reach) {
		int y = this.surface(x, z);
		if (Math.abs(y) > reach || this.wet(x, z)) {
			return Integer.MIN_VALUE;
		}
		BlockState there = this.get(x, y + 1, z);
		if (!there.isAir() && !there.canBeReplaced()) {
			return Integer.MIN_VALUE;
		}
		this.set(x, y + 1, z, state);
		return y + 1;
	}

	/**
	 * Joins every fence, bar, wall and stair placed so far to its neighbours, as if each had been
	 * set down by hand. World generation does not do this by itself.
	 */
	public void settle() {
		// twice: a wall's post depends on the walls beside and above it, which the first pass may not have reached yet
		for (int pass = 0; pass < 2; pass++) {
			for (BlockPos pos : this.joints) {
				BlockState state = this.level.getBlockState(pos);
				BlockState joined = Block.updateFromNeighbourShapes(state, this.level, pos);
				if (joined != state && !joined.isAir()) {
					this.level.setBlock(pos, joined, FLAGS);
				}
			}
		}
		this.joints.clear();
	}
}
