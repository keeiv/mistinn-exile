package life.shizune.mistinn.test;

import java.nio.file.Path;
import life.shizune.mistinn.field.BarricadeBlock;
import life.shizune.mistinn.field.BellLineBlock;
import life.shizune.mistinn.registry.FieldBlocks;
import life.shizune.mistinn.registry.MistinnBlocks;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;

/** Barricades, bell lines and sandbags set up before a camp, to be looked at: by day, close to and at night. */
public final class MistinnFieldLookTest implements FabricClientGameTest {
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
			world.getServer().runOnServer(MistinnFieldLookTest::works);
			// the words on the screen fade first
			context.waitTicks(220);
			picture(context, "works");
			world.getServer().runOnServer(server -> look(server, 0.5, 1.4, 3.4, 24.0F));
			context.waitTicks(10);
			picture(context, "barricade-close");
			world.getServer().runOnServer(server -> look(server, -5.0, 1.1, 2.6, 26.0F));
			context.waitTicks(10);
			picture(context, "sandbags-close");
			world.getServer().runOnServer(server -> look(server, 5.0, 0.8, 1.6, 26.0F));
			context.waitTicks(10);
			picture(context, "bells-close");
			world.getServer().runOnServer(MistinnFieldLookTest::ring);
			context.waitTicks(4);
			picture(context, "bells-rung");
			world.getServer().runOnServer(server -> look(server, 0.5, 3.0, 8.5, 22.0F));
			world.getServer().runCommand("time set 18000");
			context.waitTicks(20);
			picture(context, "works-night");
			world.getServer().runOnServer(MistinnFieldLookTest::shut);
			context.waitTicks(20);
			picture(context, "behind-the-bags");
		}
	}

	private static void picture(final ClientGameTestContext context, final String name) {
		context.takeScreenshot(TestScreenshotOptions.of(name).disableCounterPrefix().withDestinationDir(Path.of("field")));
	}

	private static BlockPos middle(final MinecraftServer server) {
		BlockPos at = server.getPlayerList().getPlayers().getFirst().blockPosition();
		return new BlockPos(at.getX() / 64 * 64, Y, at.getZ() / 64 * 64);
	}

	private static void put(final ServerLevel level, final BlockPos at, final BlockState state) {
		level.setBlock(at, state, Block.UPDATE_ALL);
	}

	private static void works(final MinecraftServer server) {
		ServerLevel level = server.overworld();
		BlockPos p = middle(server);
		BlockPos.betweenClosed(p.offset(-10, -1, -10), p.offset(10, -1, 10)).forEach(at -> put(level, at, Blocks.GRASS_BLOCK.defaultBlockState()));
		for (int x = -1; x <= 2; x++) {
			put(level, p.offset(x, 0, 0), FieldBlocks.BARRICADE.defaultBlockState());
		}
		for (int z = -3; z <= -2; z++) {
			put(level, p.offset(3, 0, z), FieldBlocks.BARRICADE.defaultBlockState().setValue(BarricadeBlock.AXIS, Direction.Axis.Z));
		}
		BlockState bags = FieldBlocks.SANDBAGS.defaultBlockState();
		for (int x = -8; x <= -3; x++) {
			put(level, p.offset(x, 0, 0), bags.setValue(SlabBlock.TYPE, SlabType.DOUBLE));
			if (x < -5) {
				put(level, p.offset(x, 1, 0), bags);
			}
		}
		for (int z = -4; z <= -1; z++) {
			put(level, p.offset(-8, 0, z), bags.setValue(SlabBlock.TYPE, z < -2 ? SlabType.BOTTOM : SlabType.DOUBLE));
		}
		put(level, p.offset(-3, 0, 1), bags);
		put(level, p.offset(-7, 0, 1), Blocks.STONE_BRICKS.defaultBlockState());
		for (int x = 4; x <= 8; x++) {
			put(level, p.offset(x, 0, 0), FieldBlocks.BELL_LINE.defaultBlockState());
		}
		// the woods it may stand among
		put(level, p.offset(-2, 0, 2), Blocks.OAK_LOG.defaultBlockState());
		put(level, p.offset(-1, 0, 2), Blocks.SPRUCE_PLANKS.defaultBlockState());
		put(level, p.offset(1, 0, 2), MistinnBlocks.MIST_PINE_LOG.defaultBlockState());
		put(level, p.offset(2, 0, 2), MistinnBlocks.MIST_PINE_PLANKS.defaultBlockState());
		put(level, p.offset(4, 0, 3), Blocks.LANTERN.defaultBlockState());
		put(level, p.offset(-4, 0, 3), Blocks.CAMPFIRE.defaultBlockState());
		look(server, 0.5, 3.0, 8.5, 22.0F);
	}

	/** A torch shut in by sandbags on this side and by nothing on the far one: what reaches the grass before them came through. */
	private static void shut(final MinecraftServer server) {
		ServerLevel level = server.overworld();
		BlockPos p = middle(server);
		put(level, p.offset(4, 0, 3), Blocks.AIR.defaultBlockState());
		put(level, p.offset(-4, 0, 3), Blocks.AIR.defaultBlockState());
		for (int x = -3; x <= 3; x++) {
			for (int y = 0; y < 3; y++) {
				put(level, p.offset(x, y, 3), FieldBlocks.SANDBAGS.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.DOUBLE));
			}
		}
		put(level, p.offset(0, 0, 2), Blocks.TORCH.defaultBlockState());
	}

	private static void ring(final MinecraftServer server) {
		((BellLineBlock) FieldBlocks.BELL_LINE).ring(server.overworld(), middle(server).offset(5, 0, 0), null);
	}

	private static void look(final MinecraftServer server, final double x, final double up, final double back, final float down) {
		ServerPlayer hunter = server.getPlayerList().getPlayers().getFirst();
		BlockPos p = middle(server);
		hunter.teleportTo(server.overworld(), p.getX() + x, Y + up - hunter.getEyeHeight() + 0.6, p.getZ() + 0.5 + back, java.util.Set.of(), 180.0F, down, true);
	}
}
