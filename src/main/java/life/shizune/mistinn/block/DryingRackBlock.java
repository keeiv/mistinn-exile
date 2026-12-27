package life.shizune.mistinn.block;

import java.util.List;
import java.util.function.Predicate;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.food.StationFood;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.salt.SaltService;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * 晾架: raw meat hangs on it, rubbed with a little of the hunter's own salt, and dries by itself: a few minutes in the open air,
 * half that in the smoke of a campfire under it, and not at all in the rain. A saltback has salt enough of its own. What is dry
 * keeps, and is eaten on the move.
 */
public class DryingRackBlock extends Block {
	/** What will dry on it: raw meat, and the scraps that still have meat on them. */
	public static final TagKey<Item> MEAT = TagKey.create(Registries.ITEM, Mistinn.id("dries_on_rack"));
	/** 鹽: what one piece is rubbed with. */
	public static final int SALT = 2;
	/** How many strips one piece makes. */
	public static final int STRIPS = 2;
	/** One in this many random ticks sees a strip dry; in smoke, one in half as many. */
	private static final int DRYING = 4;

	/** One place on a pole. */
	public enum Strip implements StringRepresentable {
		NONE("none"), FRESH("fresh"), DRIED("dried"), FISH("fish"), DRIED_FISH("dried_fish");

		private final String id;

		Strip(final String id) {
			this.id = id;
		}

		@Override
		public String getSerializedName() {
			return this.id;
		}

		/** Whether it still hangs there wet. */
		public boolean wet() {
			return this == FRESH || this == FISH;
		}

		public boolean dry() {
			return this == DRIED || this == DRIED_FISH;
		}

		/** What it is once dry. */
		public Strip dried() {
			return this == FISH ? DRIED_FISH : DRIED;
		}
	}

	public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
	public static final List<EnumProperty<Strip>> PLACES = List.of(EnumProperty.create("strip_1", Strip.class), EnumProperty.create("strip_2", Strip.class),
		EnumProperty.create("strip_3", Strip.class), EnumProperty.create("strip_4", Strip.class));
	/** The poles run along its axis. */
	private static final VoxelShape ALONG_X = Block.box(0.0, 0.0, 3.0, 16.0, 16.0, 13.0);
	private static final VoxelShape ALONG_Z = Block.box(3.0, 0.0, 0.0, 13.0, 16.0, 16.0);

	public DryingRackBlock(final Properties properties) {
		super(properties);
		BlockState bare = this.stateDefinition.any().setValue(AXIS, Direction.Axis.X);
		for (EnumProperty<Strip> place : PLACES) {
			bare = bare.setValue(place, Strip.NONE);
		}
		this.registerDefaultState(bare);
	}

	@Override
	protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(AXIS);
		PLACES.forEach(builder::add);
	}

	@Override
	public BlockState getStateForPlacement(final BlockPlaceContext context) {
		return this.defaultBlockState().setValue(AXIS, context.getHorizontalDirection().getClockWise().getAxis());
	}

	@Override
	protected BlockState rotate(final BlockState state, final Rotation rotation) {
		return rotation == Rotation.CLOCKWISE_90 || rotation == Rotation.COUNTERCLOCKWISE_90
			? state.setValue(AXIS, state.getValue(AXIS) == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X) : state;
	}

	@Override
	protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context) {
		return state.getValue(AXIS) == Direction.Axis.X ? ALONG_X : ALONG_Z;
	}

	/** The first place with one of this kind in it, or null. */
	private static @org.jspecify.annotations.Nullable EnumProperty<Strip> first(final BlockState state, final Predicate<Strip> kind) {
		return PLACES.stream().filter(place -> kind.test(state.getValue(place))).findFirst().orElse(null);
	}

	@Override
	protected InteractionResult useItemOn(final ItemStack held, final BlockState state, final Level level, final BlockPos pos, final Player player, final InteractionHand hand,
		final BlockHitResult hit) {
		if (!held.is(MEAT)) {
			return InteractionResult.TRY_WITH_EMPTY_HAND;
		}
		EnumProperty<Strip> free = first(state, strip -> strip == Strip.NONE);
		if (free == null) {
			return InteractionResult.TRY_WITH_EMPTY_HAND;
		}
		if (!(player instanceof ServerPlayer hunter)) {
			return InteractionResult.SUCCESS;
		}
		boolean fish = held.is(MistinnItems.FOODS.get(StationFood.SALTBACK));
		if (!fish && !hunter.hasInfiniteMaterials()) {
			if (SaltService.get(hunter) < SALT) {
				hunter.sendOverlayMessage(Component.translatable("message.mistinn.drying_rack.salt", SALT));
				return InteractionResult.FAIL;
			}
			SaltService.set(hunter, SaltService.get(hunter) - SALT);
		}
		held.consume(1, hunter);
		level.setBlockAndUpdate(pos, state.setValue(free, fish ? Strip.FISH : Strip.FRESH));
		level.playSound(null, pos, SoundEvents.SLIME_BLOCK_PLACE, SoundSource.BLOCKS, 0.5F, 1.3F);
		return InteractionResult.SUCCESS_SERVER;
	}

	@Override
	protected InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult hit) {
		EnumProperty<Strip> dry = first(state, Strip::dry);
		if (dry == null) {
			boolean waiting = first(state, Strip::wet) != null;
			if (waiting && player instanceof ServerPlayer hunter) {
				hunter.sendOverlayMessage(Component.translatable(level.isRainingAt(pos.above()) ? "message.mistinn.drying_rack.rain" : "message.mistinn.drying_rack.wait"));
			}
			return waiting ? InteractionResult.SUCCESS : InteractionResult.PASS;
		}
		if (player instanceof ServerPlayer hunter) {
			ItemStack strips = state.getValue(dry) == Strip.DRIED_FISH ? new ItemStack(MistinnItems.FOODS.get(StationFood.DRIED_SALTBACK))
				: new ItemStack(MistinnItems.FOODS.get(StationFood.SALTED_STRIPS), STRIPS);
			level.setBlockAndUpdate(pos, state.setValue(dry, Strip.NONE));
			level.playSound(null, pos, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS, 0.7F, 0.9F);
			if (hunter.getMainHandItem().isEmpty()) {
				hunter.setItemInHand(InteractionHand.MAIN_HAND, strips);
			} else {
				popResource(level, pos, strips);
			}
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	protected boolean isRandomlyTicking(final BlockState state) {
		return first(state, Strip::wet) != null;
	}

	@Override
	protected void randomTick(final BlockState state, final ServerLevel level, final BlockPos pos, final RandomSource random) {
		if (level.isRainingAt(pos.above())) {
			return;
		}
		int within = CampfireBlock.isSmokeyPos(level, pos) ? DRYING / 2 : DRYING;
		BlockState drier = state;
		for (EnumProperty<Strip> place : PLACES) {
			if (drier.getValue(place).wet() && random.nextInt(within) == 0) {
				drier = drier.setValue(place, drier.getValue(place).dried());
			}
		}
		if (drier != state) {
			level.setBlockAndUpdate(pos, drier);
		}
	}

	/** A drop now and then off what is still wet. */
	@Override
	public void animateTick(final BlockState state, final Level level, final BlockPos pos, final RandomSource random) {
		if (random.nextInt(14) == 0 && first(state, Strip::wet) != null) {
			level.addParticle(ParticleTypes.FALLING_WATER, pos.getX() + 0.25 + random.nextDouble() * 0.5, pos.getY() + 0.25, pos.getZ() + 0.25 + random.nextDouble() * 0.5, 0.0, 0.0, 0.0);
		}
	}
}
