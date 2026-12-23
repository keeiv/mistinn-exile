package life.shizune.mistinn.test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.registry.HuntItems;
import life.shizune.mistinn.registry.MistinnBlocks;
import life.shizune.mistinn.registry.MistinnEntities;
import life.shizune.mistinn.registry.MistinnItems;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.piglin.PiglinAi;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** The mod's own wood and plants are wood and plants to the game: stripped, burned in a furnace, composted. */
public final class MistinnPlainUsesTest {
	private static final BlockPos AT = new BlockPos(1, 2, 1);

	@GameTest
	public void everyBlockThatFacesAWayTurnsWithItsHouse(final GameTestHelper helper) {
		List<String> stuck = new ArrayList<>();
		BuiltInRegistries.BLOCK.entrySet().stream().filter(entry -> entry.getKey().identifier().getNamespace().equals(Mistinn.MOD_ID)).forEach(entry -> {
			BlockState state = entry.getValue().defaultBlockState();
			if (!state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
				return;
			}
			BlockState north = state.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH);
			if (north.rotate(Rotation.CLOCKWISE_90).getValue(BlockStateProperties.HORIZONTAL_FACING) != Direction.EAST
				|| north.mirror(Mirror.LEFT_RIGHT).getValue(BlockStateProperties.HORIZONTAL_FACING) != Direction.SOUTH) {
				stuck.add(entry.getKey().identifier().getPath());
			}
		});
		helper.assertTrue(stuck.isEmpty(), "every block turns: " + stuck);
		helper.succeed();
	}

	@GameTest
	public void anAxeStripsBothKindsOfLog(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		hunter.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_AXE));
		strips(helper, hunter, MistinnBlocks.MIST_PINE_LOG, MistinnBlocks.STRIPPED_MIST_PINE_LOG);
		strips(helper, hunter, Blocks.OAK_LOG, Blocks.STRIPPED_OAK_LOG);
		helper.succeed();
	}

	private static void strips(final GameTestHelper helper, final ServerPlayer hunter, final Block log, final Block stripped) {
		helper.setBlock(AT, log.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
		use(helper, hunter);
		helper.assertTrue(helper.getBlockState(AT).is(stripped), log + " is stripped: " + helper.getBlockState(AT));
		helper.assertTrue(helper.getBlockState(AT).getValue(RotatedPillarBlock.AXIS) == Direction.Axis.X, "and lies as it lay");
	}

	@GameTest(maxTicks = 40)
	public void pinePlanksLightAFurnace(final GameTestHelper helper) {
		helper.setBlock(AT, Blocks.FURNACE);
		AbstractFurnaceBlockEntity furnace = helper.getBlockEntity(AT, AbstractFurnaceBlockEntity.class);
		furnace.setItem(0, new ItemStack(Items.RAW_IRON));
		furnace.setItem(1, new ItemStack(MistinnItems.MIST_PINE_PLANKS));
		helper.succeedWhen(() -> helper.assertTrue(helper.getBlockState(AT).getValue(AbstractFurnaceBlock.LIT), "the furnace burns"));
	}

	@GameTest
	public void highCarbonGoldIsGoldToPiglins(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		helper.assertTrue(!PiglinAi.isWearingSafeArmor(hunter), "a bare hunter wears no gold");
		for (Item piece : List.of(HuntItems.CARBON_GOLD_ARMOR.getFirst(), HuntItems.LIBERATED_ARMOR.getFirst())) {
			hunter.setItemSlot(EquipmentSlot.HEAD, new ItemStack(piece));
			helper.assertTrue(PiglinAi.isWearingSafeArmor(hunter), piece + " is gold");
		}
		hunter.setItemSlot(EquipmentSlot.HEAD, new ItemStack(HuntItems.CARBON_SILVER_ARMOR.getFirst()));
		helper.assertTrue(!PiglinAi.isWearingSafeArmor(hunter), "silver is not");
		helper.succeed();
	}

	@GameTest(maxTicks = 20)
	public void aDispenserLoosesAnArrow(final GameTestHelper helper) {
		dispenses(helper, new ItemStack(MistinnItems.FROST_ARROW), MistinnEntities.FROST_ARROW);
	}

	@GameTest(maxTicks = 20)
	public void aDispenserThrowsASaltBomb(final GameTestHelper helper) {
		dispenses(helper, new ItemStack(MistinnItems.SALT_BOMB), MistinnEntities.THROWN_TOOL);
	}

	@GameTest(maxTicks = 20)
	public void aDispenserSetsABoatAfloat(final GameTestHelper helper) {
		helper.setBlock(AT.above(), Blocks.WATER);
		dispenses(helper, new ItemStack(MistinnItems.MIST_PINE_BOAT), MistinnEntities.MIST_PINE_BOAT);
	}

	/** What a dispenser facing up sends out of itself. */
	private static void dispenses(final GameTestHelper helper, final ItemStack what, final EntityType<?> sent) {
		helper.setBlock(AT, Blocks.DISPENSER.defaultBlockState().setValue(DispenserBlock.FACING, Direction.UP));
		helper.getBlockEntity(AT, DispenserBlockEntity.class).setItem(4, what.copy());
		helper.setBlock(AT.east(), Blocks.REDSTONE_BLOCK);
		boolean[] seen = {false};
		helper.onEachTick(() -> seen[0] |= !helper.getLevel().getEntities(sent, new AABB(helper.absolutePos(AT)).inflate(1.5, 24.0, 1.5), Entity::isAlive).isEmpty());
		helper.succeedWhen(() -> helper.assertTrue(seen[0], what + " leaves it as " + sent));
	}

	@GameTest(maxTicks = 60)
	public void waterRunsOverThePlants(final GameTestHelper helper) {
		Block[] plants = {MistinnBlocks.JADE_GRASS, MistinnBlocks.JADE_FERN, MistinnBlocks.CRYSTAL_SPROUT, MistinnBlocks.BLOOD_THORN, MistinnBlocks.CRIMSON_MOSS_CARPET};
		// a walled ditch, so the water has nowhere to go but along it
		for (int z = 0; z < 7; z++) {
			helper.setBlock(new BlockPos(0, 2, z), Blocks.STONE);
			helper.setBlock(new BlockPos(1, 1, z), MistinnBlocks.JADE_TURF);
			helper.setBlock(new BlockPos(2, 2, z), Blocks.STONE);
			helper.setBlock(new BlockPos(1, 2, z), z == 0 ? Blocks.WATER : z == 6 ? Blocks.STONE : plants[z - 1]);
		}
		helper.succeedWhen(() -> {
			for (int z = 1; z < 6; z++) {
				helper.assertTrue(helper.getBlockState(new BlockPos(1, 2, z)).is(Blocks.WATER), plants[z - 1] + " does not dam the water");
			}
		});
	}

	@GameTest
	public void creaturesWalkRoundTheThorns(final GameTestHelper helper) {
		for (int x = 0; x < 7; x++) {
			for (int z = 0; z < 7; z++) {
				helper.setBlock(new BlockPos(x, 0, z), MistinnBlocks.RIFT_TURF);
			}
			if (x > 0) {
				helper.setBlock(new BlockPos(x, 1, 3), MistinnBlocks.BLOOD_THORN);
			}
		}
		helper.assertTrue(!crosses(helper, helper.spawn(EntityTypes.HUSK, new BlockPos(4, 1, 1))), "a husk goes round the thorns");
		helper.assertTrue(crosses(helper, helper.spawn(MistinnEntities.RIFT_WALKER, new BlockPos(4, 1, 1))), "a rift walker goes through them");
		helper.succeed();
	}

	/** Whether the way this one would take to the far side runs through a thorn; it must get there. */
	private static boolean crosses(final GameTestHelper helper, final Mob walker) {
		BlockPos far = helper.absolutePos(new BlockPos(4, 1, 5));
		walker.setOnGround(true);
		Path way = walker.getNavigation().createPath(far, 0);
		helper.assertTrue(way != null && way.canReach(), walker.getType() + " finds a way");
		boolean through = false;
		for (int i = 0; i < way.getNodeCount(); i++) {
			through |= helper.getLevel().getBlockState(way.getNodePos(i)).is(MistinnBlocks.BLOOD_THORN);
		}
		walker.discard();
		return through;
	}

	@GameTest
	public void jadeTurfIsTilled(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		for (Block ground : new Block[] {MistinnBlocks.JADE_TURF, MistinnBlocks.VEIN_SOIL, MistinnBlocks.FEN_PEAT}) {
			helper.setBlock(AT, ground);
			hunter.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_HOE));
			use(helper, hunter);
			helper.assertTrue(helper.getBlockState(AT).is(Blocks.FARMLAND), ground + " is tilled: " + helper.getBlockState(AT));
			helper.setBlock(AT, ground);
			hunter.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SHOVEL));
			use(helper, hunter);
			helper.assertTrue(helper.getBlockState(AT).is(Blocks.DIRT_PATH), ground + " is trodden to a path: " + helper.getBlockState(AT));
		}
		helper.succeed();
	}

	private static void use(final GameTestHelper helper, final ServerPlayer hunter) {
		BlockPos at = helper.absolutePos(AT);
		hunter.getMainHandItem().useOn(new UseOnContext(hunter, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false)));
	}

	@GameTest
	public void nothingOfWoodIsForgotten(final GameTestHelper helper) {
		Set<Item> green = Set.of(MistinnItems.MIST_PINE_LEAVES);
		for (Item item : BuiltInRegistries.ITEM) {
			String id = BuiltInRegistries.ITEM.getKey(item).toString();
			if (id.startsWith("mistinn:wooden_") || id.startsWith("mistinn:") && id.contains("mist_pine") && !green.contains(item)) {
				helper.assertTrue(new ItemStack(item).has(DataComponents.COOKING_FUEL), id + " burns");
			}
		}
		for (Item item : new Item[] {MistinnItems.MIST_PINE_LEAVES, MistinnItems.JADE_GRASS, MistinnItems.JADE_FERN, MistinnItems.MIST_REED}) {
			helper.assertTrue(new ItemStack(item).has(DataComponents.COMPOSTABLE), item + " goes into a composter");
		}
		helper.succeed();
	}
}
