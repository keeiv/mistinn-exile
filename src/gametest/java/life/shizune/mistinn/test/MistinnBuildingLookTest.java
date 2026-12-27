package life.shizune.mistinn.test;

import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import life.shizune.mistinn.registry.BuildingBlocks;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;

/** The shapes cut from the mod's stones, laid out in rows to be looked at. */
public final class MistinnBuildingLookTest implements FabricClientGameTest {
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
			world.getServer().runCommand("time set 4000");
			// all of them side by side, eight families to a picture
			int pictures = (stones().size() + 7) / 8;
			for (int i = 0; i < pictures; i++) {
				int from = i * 8;
				world.getServer().runOnServer(server -> lay(server, stones().subList(from, Math.min(stones().size(), from + 8))));
				context.waitTicks(20);
				world.getConnection().waitForChunksRender();
				context.takeScreenshot(TestScreenshotOptions.of("building-" + (i + 1)).disableCounterPrefix().withDestinationDir(Path.of("building")));
			}
			world.getServer().runOnServer(MistinnBuildingLookTest::layPatches);
			context.waitTicks(20);
			context.takeScreenshot(TestScreenshotOptions.of("building-patches").disableCounterPrefix().withDestinationDir(Path.of("building")));
		}
	}

	/** What is worked but not cut (pillars, grates, bars): a patch of each, three wide and two high. */
	private static void layPatches(final MinecraftServer server) {
		ServerLevel level = server.overworld();
		lay(server, List.of());
		BlockPos p = server.getPlayerList().getPlayers().getFirst().blockPosition().atY(Y);
		List<Block> patches = BuildingBlocks.worked().stream().filter(block -> BuildingBlocks.cutFrom(block).isEmpty()).toList();
		for (int i = 0; i < patches.size(); i++) {
			for (int x = 0; x < 3; x++) {
				for (int y = 0; y < 2; y++) {
					level.setBlock(p.offset(6 - i % 4 * 4 - x, y, 5 + i / 4 * 4), patches.get(i).defaultBlockState(), Block.UPDATE_ALL);
				}
			}
		}
	}

	private static List<Block> stones() {
		return BuiltInRegistries.BLOCK.stream().filter(block -> !BuildingBlocks.cutFrom(block).isEmpty()).toList();
	}

	/** Each family in a column running away from the eye: the stone, its stairs, slab and a stretch of wall. */
	private static void lay(final MinecraftServer server, final List<Block> stones) {
		ServerLevel level = server.overworld();
		ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
		BlockPos p = new BlockPos(player.getBlockX(), Y, player.getBlockZ());
		for (BlockPos at : BlockPos.betweenClosed(p.offset(-9, -1, 0), p.offset(9, 6, 14))) {
			level.setBlock(at, at.getY() < Y ? Blocks.SMOOTH_STONE.defaultBlockState() : Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
		}
		for (int i = 0; i < stones.size(); i++) {
			Block stone = stones.get(i);
			BlockPos at = p.offset(7 - i * 2, 0, 4);
			for (int up = 0; up < 3; up++) {
				level.setBlock(at.offset(0, up, 6), stone.defaultBlockState(), Block.UPDATE_ALL);
				level.setBlock(at.offset(-1, up, 6), stone.defaultBlockState(), Block.UPDATE_ALL);
			}
			for (Block shape : BuildingBlocks.cutFrom(stone)) {
				BlockState state = shape.defaultBlockState();
				if (shape instanceof StairBlock) {
					level.setBlock(at.offset(0, 0, 3), state.setValue(StairBlock.FACING, Direction.SOUTH), Block.UPDATE_ALL);
				} else if (shape instanceof SlabBlock) {
					level.setBlock(at.offset(0, 0, 2), state, Block.UPDATE_ALL);
				} else if (shape instanceof WallBlock) {
					level.setBlock(at, state, Block.UPDATE_ALL);
					level.setBlock(at.above(), state, Block.UPDATE_ALL);
				}
			}
		}
		player.teleportTo(level, p.getX() + 0.5, Y + 3.0, p.getZ() - 1.5, Set.of(), 0.0F, 22.0F, true);
	}
}
