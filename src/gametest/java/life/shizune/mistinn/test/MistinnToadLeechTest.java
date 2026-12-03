package life.shizune.mistinn.test;

import java.nio.file.Path;
import java.util.Set;
import life.shizune.mistinn.registry.MistinnBlocks;
import life.shizune.mistinn.registry.MistinnEntities;
import life.shizune.mistinn.wild.LanternToad;
import life.shizune.mistinn.wild.MireLeech;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

/**
 * Toads eat leeches. A lantern toad a few steps from a leech in the mire hops to it and snaps it up, and is full after;
 * a second leech set by the full toad is left be. Picture: the toad where the leech was (fen-toad-leech.png).
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnToadLeechTest implements FabricClientGameTest {
	private static final int Y = 100;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("gamerule spawn_mobs false");
			world.getServer().runCommand("gamerule advance_time false");
			world.getServer().runCommand("time set 6000");
			context.waitTicks(20);

			// a patch of mire with a toad at one side and a leech four steps off
			BlockPos[] at = new BlockPos[1];
			LanternToad[] toad = new LanternToad[1];
			MireLeech[] leech = new MireLeech[1];
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				ServerPlayer player = player(server);
				at[0] = player.blockPosition().atY(Y).offset(0, 0, 120);
				BlockPos p = at[0];
				for (int x = -6; x <= 10; x++) {
					for (int z = -6; z <= 6; z++) {
						level.setBlock(p.offset(x, -1, z), MistinnBlocks.FEN_MIRE.defaultBlockState(), 2);
						level.setBlock(p.offset(x, -2, z), MistinnBlocks.FEN_PEAT.defaultBlockState(), 2);
						for (int y = 0; y <= 5; y++) {
							level.setBlock(p.offset(x, y, z), Blocks.AIR.defaultBlockState(), 2);
						}
					}
				}
				player.setGameMode(GameType.CREATIVE);
				player.teleportTo(level, p.getX() + 2.5, Y + 3, p.getZ() - 6.5, Set.of(), 0.0F, 30.0F, true);
			});
			// the hunter there first, so the ground is loaded before anything is set on it
			context.waitTicks(40);
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				BlockPos p = at[0];
				toad[0] = MistinnEntities.LANTERN_TOAD.create(level, EntitySpawnReason.COMMAND);
				toad[0].snapTo(p.getX() + 0.5, Y, p.getZ() + 0.5, -90.0F, 0.0F);
				toad[0].setPersistenceRequired();
				level.addFreshEntity(toad[0]);
				leech[0] = leech(level, p.offset(4, 0, 0));
			});

			// it goes to the leech and snaps it up
			boolean eaten = false;
			for (int i = 0; i < 300 && !eaten; i++) {
				context.waitTick();
				eaten = world.getServer().computeOnServer(server -> !leech[0].isAlive());
			}
			check(eaten, "the toad goes to the leech and snaps it up");
			check(world.getServer().computeOnServer(server -> toad[0].isFull()), "and is full after");
			context.runOnClient(mc -> mc.gui.hud.toggle());
			context.waitTicks(5);
			context.takeScreenshot(TestScreenshotOptions.of("fen-toad-leech").disableCounterPrefix().withDestinationDir(Path.of("photos")));
			context.runOnClient(mc -> mc.gui.hud.toggle());

			// full, it leaves the next one be
			world.getServer().runOnServer(server -> leech[0] = leech(server.overworld(), toad[0].blockPosition().atY(Y).offset(2, 0, 0)));
			context.waitTicks(100);
			check(world.getServer().computeOnServer(server -> leech[0].isAlive()), "full, it leaves the next leech be");
		}
	}

	private static MireLeech leech(final ServerLevel level, final BlockPos pos) {
		MireLeech mob = MistinnEntities.MIRE_LEECH.create(level, EntitySpawnReason.COMMAND);
		mob.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 90.0F, 0.0F);
		mob.setPersistenceRequired();
		level.addFreshEntity(mob);
		return mob;
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError("failed: " + what);
		}
		System.out.println("[mistinn toad leech] ok: " + what);
	}
}
