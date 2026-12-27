package life.shizune.mistinn.test;

import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import life.shizune.mistinn.registry.HomeBlocks;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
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
