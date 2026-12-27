package life.shizune.mistinn.test;

import java.nio.file.Path;
import life.shizune.mistinn.registry.MistinnEntities;
import life.shizune.mistinn.shore.MistFinch;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** The small life of the wilds and the marks a hunter leaves in them, set down to be looked at. */
public final class MistinnWildLookTest implements FabricClientGameTest {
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
			world.getServer().runCommand("time set 5000");
			// the words on the screen fade first
			context.waitTicks(200);
			world.getServer().runOnServer(MistinnWildLookTest::finches);
			context.waitTicks(20);
			picture(context, "finches");
			world.getServer().runOnServer(MistinnWildLookTest::startled);
			for (int i = 0; i < 4; i++) {
				context.waitTicks(i == 0 ? 7 : 3);
				picture(context, "finches-up-" + i);
			}
		}
	}

	private static void picture(final ClientGameTestContext context, final String name) {
		context.takeScreenshot(TestScreenshotOptions.of(name).disableCounterPrefix().withDestinationDir(Path.of("wild")));
	}

	/** A bare floor of one kind, and the hunter who looks at it put behind the south edge of it. */
	private static BlockPos floor(final MinecraftServer server, final Block ground, final double back, final double up, final float down) {
		ServerLevel level = server.overworld();
		ServerPlayer hunter = server.getPlayerList().getPlayers().getFirst();
		BlockPos p = new BlockPos(hunter.blockPosition().getX() / 64 * 64, Y, hunter.blockPosition().getZ() / 64 * 64);
		for (BlockPos at : BlockPos.betweenClosed(p.offset(-9, -1, -9), p.offset(9, 6, 9))) {
			level.setBlockAndUpdate(at, at.getY() < Y ? ground.defaultBlockState() : Blocks.AIR.defaultBlockState());
		}
		hunter.connection.teleport(p.getX() + 0.5, Y + up, p.getZ() + 0.5 + back, 180.0F, down);
		return p;
	}

	private static void finches(final MinecraftServer server) {
		ServerLevel level = server.overworld();
		BlockPos p = floor(server, Blocks.OAK_LEAVES, 2.2, -0.9, 14.0F);
		for (int i = 0; i < 4; i++) {
			MistFinch finch = MistinnEntities.MIST_FINCH.create(level, EntitySpawnReason.COMMAND);
			finch.snapTo(p.getX() - 0.9 + i * 0.85, Y, p.getZ() + 0.4 - i % 2 * 0.5, 70.0F * i - 40.0F, 0.0F);
			finch.yBodyRot = finch.getYRot();
			finch.yHeadRot = finch.getYRot();
			level.addFreshEntity(finch);
		}
	}

	private static void startled(final MinecraftServer server) {
		ServerPlayer hunter = server.getPlayerList().getPlayers().getFirst();
		Vec3 at = hunter.position().add(4.0, 0.0, 0.0);
		server.overworld().getEntitiesOfClass(MistFinch.class, hunter.getBoundingBox().inflate(12.0)).stream().findFirst()
			.ifPresent(finch -> MistFinch.startle(server.overworld(), finch, at, true));
	}
}
