package life.shizune.mistinn.test;

import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import life.shizune.mistinn.block.DryingRackBlock;
import life.shizune.mistinn.gear.StandGear;
import life.shizune.mistinn.registry.HomeBlocks;
import life.shizune.mistinn.registry.MistinnItems;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ShelfBlock;
import net.minecraft.world.level.block.entity.ShelfBlockEntity;

/** The things for a house, set down in a small room at night and by day, to be looked at. */
public final class MistinnHomeLookTest implements FabricClientGameTest {
	private static final int Y = 200;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("gamemode spectator @a");
			world.getServer().runCommand("gamerule spawn_mobs false");
			world.getServer().runCommand("gamerule advance_time false");
			world.getServer().runCommand("time set 18000");
			world.getServer().runOnServer(MistinnHomeLookTest::lamps);
			// the words on the screen fade first
			context.waitTicks(220);
			picture(context, "lamps-night");
			world.getServer().runCommand("time set 5000");
			world.getServer().runOnServer(MistinnHomeLookTest::corner);
			context.waitTicks(20);
			picture(context, "pine-and-pots");
			world.getServer().runOnServer(MistinnHomeLookTest::stands);
			context.waitTicks(20);
			picture(context, "stands");
			dress(context, world);
			world.getServer().runOnServer(MistinnHomeLookTest::racks);
			context.waitTicks(20);
			picture(context, "racks");
			world.getServer().runOnServer(MistinnHomeLookTest::drying);
			context.waitTicks(20);
			picture(context, "drying");
			world.getServer().runOnServer(MistinnHomeLookTest::rugs);
			context.waitTicks(20);
			picture(context, "rugs");
			world.getServer().runOnServer(MistinnHomeLookTest::posts);
			context.waitTicks(20);
			world.getServer().runOnServer(server -> strike(server, 30.0F));
			context.waitTicks(1);
			picture(context, "post-over");
			context.waitTicks(4);
			picture(context, "post-back");
			context.waitTicks(20);
			world.getServer().runOnServer(server -> strike(server, 12.5F));
			context.waitTicks(20);
			world.getServer().runOnServer(server -> strike(server, 12.5F));
			context.waitTicks(80);
			picture(context, "post-round");
		}
	}

	private static void picture(final ClientGameTestContext context, final String name) {
		context.takeScreenshot(TestScreenshotOptions.of(name).disableCounterPrefix().withDestinationDir(Path.of("home")));
	}

	/** Each lamp lit and hushed, side by side against a stone wall. */
	private static void lamps(final MinecraftServer server) {
		ServerLevel level = server.overworld();
		BlockPos p = floor(server);
		List<Block> lamps = List.of(HomeBlocks.CRYSTAL_LAMP, HomeBlocks.RIFT_LAMP, HomeBlocks.MOSS_LAMP);
		for (int i = 0; i < lamps.size(); i++) {
			BlockPos at = p.offset(5 - i * 5, 0, 5);
			level.setBlock(at, lamps.get(i).defaultBlockState(), Block.UPDATE_ALL);
			level.setBlock(at.offset(-2, -1, 0), Blocks.REDSTONE_BLOCK.defaultBlockState(), Block.UPDATE_ALL);
			level.setBlock(at.offset(-2, 0, 0), lamps.get(i).defaultBlockState().setValue(life.shizune.mistinn.block.QuietLampBlock.LIT, false), Block.UPDATE_ALL);
		}
		look(server, p, 1.0, -0.5, 14.0F);
	}

	/** Mist pine wood, a shelf with things on it, a sapling in the ground and every pot in a row. */
	private static void corner(final MinecraftServer server) {
		ServerLevel level = server.overworld();
		BlockPos p = floor(server);
		for (int y = 0; y < 3; y++) {
			level.setBlock(p.offset(5, y, 6), HomeBlocks.MIST_PINE_WOOD.defaultBlockState(), Block.UPDATE_ALL);
			level.setBlock(p.offset(4, y, 6), HomeBlocks.STRIPPED_MIST_PINE_WOOD.defaultBlockState(), Block.UPDATE_ALL);
		}
		for (int x = 0; x < 3; x++) {
			BlockPos shelf = p.offset(2 - x, 1, 7);
			level.setBlock(shelf, HomeBlocks.MIST_PINE_SHELF.defaultBlockState().setValue(ShelfBlock.FACING, Direction.NORTH), Block.UPDATE_ALL);
			if (level.getBlockEntity(shelf) instanceof ShelfBlockEntity things) {
				things.setItem(x, new ItemStack(Items.CLOCK));
				things.setItem((x + 1) % 3, new ItemStack(Items.BOOK));
			}
		}
		level.setBlock(p.offset(-4, -1, 5), Blocks.GRASS_BLOCK.defaultBlockState(), Block.UPDATE_ALL);
		level.setBlock(p.offset(-4, 0, 5), HomeBlocks.MIST_PINE_SAPLING.defaultBlockState(), Block.UPDATE_ALL);
		int at = 3;
		for (Block pot : HomeBlocks.potted()) {
			level.setBlock(p.offset(at--, 0, 4), pot.defaultBlockState(), Block.UPDATE_ALL);
		}
		look(server, p, 0.6, 0.0, 14.0F);
	}

	/** Armour stands with the kit of four tiers on them, seen from in front and from behind. */
	private static void stands(final MinecraftServer server) {
		BlockPos p = floor(server);
		for (int i = 0; i < 6; i++) {
			ArmorStand stand = EntityTypes.ARMOR_STAND.create(server.overworld(), EntitySpawnReason.COMMAND);
			stand.snapTo(p.getX() + 4.5 - i * 1.6, Y, p.getZ() + 4.5, i % 3 == 2 ? 20.0F : 200.0F, 0.0F);
			stand.setYRot(i % 3 == 2 ? 20.0F : 200.0F);
			if (i > 0) {
				stand.setItemSlot(EquipmentSlot.CHEST, new ItemStack(MistinnItems.ARMORS.get(i)));
				stand.setItemSlot(EquipmentSlot.HEAD, new ItemStack(MistinnItems.HELMETS.get(i)));
			}
			ItemStack mouth = i % 2 == 1 ? new ItemStack(MistinnItems.MOUTH_PLATE) : ItemStack.EMPTY;
			ItemStack mask = new ItemStack(i % 2 == 1 ? MistinnItems.NIGHT_VISION : MistinnItems.MASKS.get(i));
			StandGear.wear(stand, new StandGear(mask, mouth, new ItemStack(MistinnItems.RIGS.get(i + 1)), new ItemStack(MistinnItems.BACKPACKS.get(i + 1))));
			server.overworld().addFreshEntity(stand);
		}
		look(server, p, 0.4, 0.4, 8.0F);
	}

	/** Every branch of weapon in racks, with the game's own arms and tools at the end. */
	private static void racks(final MinecraftServer server) {
		ServerLevel level = server.overworld();
		BlockPos p = floor(server);
		server.getPlayerList().getPlayers().getFirst().setGameMode(net.minecraft.world.level.GameType.SPECTATOR);
		level.getEntitiesOfClass(ArmorStand.class, new net.minecraft.world.phys.AABB(p).inflate(12.0)).forEach(net.minecraft.world.entity.Entity::discard);
		List<String> arms = List.of("mistinn:iron_blade", "mistinn:bell_greatsword", "mistinn:mist_spear", "mistinn:salt_fang", "mistinn:iron_hammer", "mistinn:diamond_scythe",
			"mistinn:iron_longsword", "mistinn:iron_greatsword", "mistinn:flintlock", "minecraft:iron_sword", "minecraft:diamond_axe", "minecraft:bow",
			"minecraft:trident", "minecraft:mace", "minecraft:iron_pickaxe");
		for (int i = 0; i < arms.size(); i++) {
			BlockPos at = p.offset(4 - i / 3 * 2, 0, 4);
			if (i % 3 == 0) {
				level.setBlock(at, HomeBlocks.WEAPON_RACK.defaultBlockState().setValue(life.shizune.mistinn.forge.FacingBlock.FACING, Direction.NORTH), Block.UPDATE_ALL);
			}
			((life.shizune.mistinn.block.WeaponRackBlockEntity) level.getBlockEntity(at)).setItem(i % 3,
				new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.parse(arms.get(i)))));
		}
		look(server, p, 0.2, 0.6, 10.0F);
	}

	/** A drying rack bare, with wet meat, half dry and dry, along both axes. */
	private static void drying(final MinecraftServer server) {
		ServerLevel level = server.overworld();
		BlockPos p = floor(server);
		for (int i = 0; i < 5; i++) {
			net.minecraft.world.level.block.state.BlockState rack = HomeBlocks.DRYING_RACK.defaultBlockState()
				.setValue(DryingRackBlock.AXIS, i == 4 ? Direction.Axis.Z : Direction.Axis.X);
			for (int s = 0; s < 4; s++) {
				rack = rack.setValue(DryingRackBlock.PLACES.get(s), i == 0 ? DryingRackBlock.Strip.NONE
					: i == 1 || i == 2 && s % 2 == 0 ? DryingRackBlock.Strip.FRESH : DryingRackBlock.Strip.DRIED);
			}
			level.setBlock(p.offset(3 - i * 3 / 2, 0, 3), rack, Block.UPDATE_ALL);
		}
		look(server, p, 0.2, 0.2, 10.0F);
	}

	/** The six rugs side by side, their items in frames on the wall behind. */
	private static void rugs(final MinecraftServer server) {
		ServerLevel level = server.overworld();
		BlockPos p = floor(server);
		for (BlockPos at : BlockPos.betweenClosed(p.offset(-6, 0, 1), p.offset(6, 1, 6))) {
			level.setBlock(at, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
		}
		level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(p).inflate(12.0)).forEach(net.minecraft.world.entity.Entity::discard);
		List<Block> rugs = HomeBlocks.rugs();
		for (int i = 0; i < rugs.size(); i++) {
			net.minecraft.world.level.block.state.BlockState rug = rugs.get(i).defaultBlockState().setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, Direction.SOUTH);
			level.setBlock(p.offset(3 - i, 0, 2), rug, Block.UPDATE_CLIENTS);
			level.setBlock(p.offset(3 - i, 0, 3), rug.setValue(life.shizune.mistinn.block.HideRugBlock.PART, net.minecraft.world.level.block.state.properties.BedPart.HEAD), Block.UPDATE_CLIENTS);
			level.addFreshEntity(new net.minecraft.world.entity.item.ItemEntity(level, p.getX() + 3.5 - i, p.getY() + 1.0, p.getZ() + 4.6, new ItemStack(rugs.get(i)), 0.0, 0.0, 0.0));
			server.getPlayerList().getPlayers().getFirst().getInventory().setItem(i, new ItemStack(rugs.get(i)));
		}
		look(server, p, 0.5, -0.6, 32.0F);
		server.getPlayerList().getPlayers().getFirst().setGameMode(net.minecraft.world.level.GameType.CREATIVE);
	}

	/** Three posts: one facing the hunter, one turned an eighth, one with its back to them; each about to be struck from the hunter's left. */
	private static void posts(final MinecraftServer server) {
		ServerLevel level = server.overworld();
		BlockPos p = floor(server);
		for (int i = 0; i < 3; i++) {
			life.shizune.mistinn.home.PracticePost post = life.shizune.mistinn.registry.HomeEntities.PRACTICE_POST.create(level, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
			post.snapTo(p.getX() + 2.5 - i * 1.8, p.getY(), p.getZ() + 2.8, i == 0 ? 180.0F : i == 1 ? 225.0F : 0.0F, 0.0F);
			post.setYBodyRot(post.getYRot());
			post.setYHeadRot(post.getYRot());
			level.addFreshEntity(post);
		}
		look(server, p, 0.2, 0.0, 8.0F);
	}

	private static void strike(final MinecraftServer server, final float much) {
		ServerLevel level = server.overworld();
		net.minecraft.server.level.ServerPlayer hunter = server.getPlayerList().getPlayers().getFirst();
		for (life.shizune.mistinn.home.PracticePost post : level.getEntitiesOfClass(life.shizune.mistinn.home.PracticePost.class, hunter.getBoundingBox().inflate(12.0))) {
			net.minecraft.world.entity.projectile.arrow.Arrow shaft = net.minecraft.world.entity.EntityTypes.ARROW.create(level, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
			shaft.setPos(post.getX() + 5.0, post.getY() + 1.0, post.getZ());
			post.hurtServer(level, level.damageSources().arrow(shaft, hunter), much);
		}
	}

	/** One bare stand, dressed with real clicks: what is held goes on it, and an empty hand takes it off again. */
	private static void dress(final ClientGameTestContext context, final TestSingleplayerContext world) {
		world.getServer().runOnServer(server -> {
			BlockPos p = floor(server);
			server.overworld().getEntitiesOfClass(ArmorStand.class, new net.minecraft.world.phys.AABB(p).inflate(12.0)).forEach(net.minecraft.world.entity.Entity::discard);
			ArmorStand stand = EntityTypes.ARMOR_STAND.create(server.overworld(), EntitySpawnReason.COMMAND);
			stand.snapTo(p.getX() + 0.5, Y, p.getZ() + 3.5, 180.0F, 0.0F);
			server.overworld().addFreshEntity(stand);
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
			player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(MistinnItems.RIGS.get(3)));
			look(server, p, 0.0, 1.5, 10.0F);
		});
		context.waitTicks(20);
		context.getInput().pressKey(options -> options.keyUse);
		context.waitTicks(10);
		world.getServer().runOnServer(server -> check(hung(server).rig().is(MistinnItems.RIGS.get(3)), "a click hangs the rig on the stand: " + hung(server)));
		context.getInput().pressKey(options -> options.keyUse);
		context.waitTicks(10);
		world.getServer().runOnServer(server -> check(hung(server).rig().isEmpty()
			&& server.getPlayerList().getPlayers().getFirst().getMainHandItem().is(MistinnItems.RIGS.get(3)), "and another takes it back: " + hung(server)));
	}

	private static StandGear hung(final MinecraftServer server) {
		ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
		return server.overworld().getEntitiesOfClass(ArmorStand.class, player.getBoundingBox().inflate(8.0)).getFirst().getAttachedOrElse(StandGear.WORN, StandGear.NONE);
	}

	private static void check(final boolean so, final String what) {
		if (!so) {
			throw new AssertionError(what);
		}
	}

	/** A floor of planks with a wall at the back. */
	private static BlockPos floor(final MinecraftServer server) {
		ServerLevel level = server.overworld();
		ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
		BlockPos p = new BlockPos(player.getBlockX(), Y, player.getBlockZ());
		for (BlockPos at : BlockPos.betweenClosed(p.offset(-9, -1, -3), p.offset(9, 5, 9))) {
			level.setBlock(at, at.getY() < Y ? Blocks.SPRUCE_PLANKS.defaultBlockState() : at.getZ() == p.getZ() + 8 ? Blocks.STONE_BRICKS.defaultBlockState()
				: Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
		}
		return p;
	}

	private static void look(final MinecraftServer server, final BlockPos p, final double up, final double back, final float down) {
		ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
		player.teleportTo(server.overworld(), p.getX() + 0.5, Y + up, p.getZ() + back, Set.of(), 0.0F, down, true);
	}
}
