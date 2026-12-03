package life.shizune.mistinn.test;

import java.nio.file.Path;
import java.util.Set;
import life.shizune.mistinn.domain.Domain;
import life.shizune.mistinn.domain.DomainService;
import life.shizune.mistinn.registry.MistinnBlocks;
import life.shizune.mistinn.wild.ChalkFall;
import life.shizune.mistinn.wild.WildService;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

/**
 * Chalk falling at the foot of a spire. A hunter beside a tall wall of chalk sees grit trickle over them; standing still,
 * the lump comes down on them, and bursts (no block is left where it fell). Next time the hunter steps aside as the grit
 * runs, and is not hit. Out in the open, away from any pillar, nothing falls. Picture: the grit running (wild-chalk-fall.png).
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnChalkFallTest implements FabricClientGameTest {
	private static final int Y = 140;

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

			// a spires wild a little way off; once it is shaped, a grit floor high over it with a tall chalk wall on it
			BlockPos[] at = new BlockPos[1];
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				ServerPlayer player = player(server);
				at[0] = player.blockPosition().atY(Y).offset(0, 0, 120);
				WildService.settleAt(level, Domain.Kind.SPIRES, at[0], 40);
				player.setGameMode(GameType.CREATIVE);
				player.getAbilities().flying = true;
				player.onUpdateAbilities();
				player.teleportTo(level, at[0].getX() + 0.5, Y + 4, at[0].getZ() - 10.5, Set.of(), 0.0F, 20.0F, true);
			});
			for (int i = 0; i < 80; i++) {
				context.waitTicks(10);
				if (world.getServer().computeOnServer(server -> DomainService.waiting() == 0) && i > 3) {
					break;
				}
			}
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				BlockPos p = at[0];
				check(DomainService.at(server, p.getX(), p.getZ()) != null
					&& DomainService.at(server, p.getX(), p.getZ()).kind() == Domain.Kind.SPIRES, "the ground is the spires");
				for (BlockPos pos : BlockPos.betweenClosed(p.offset(-10, -1, -10), p.offset(10, 10, 10))) {
					level.setBlock(pos, pos.getY() == Y - 1 ? MistinnBlocks.OCHRE_GRIT.defaultBlockState() : Blocks.AIR.defaultBlockState(), 2);
				}
				// a wall of chalk two steps to the east, nine high
				for (BlockPos pos : BlockPos.betweenClosed(p.offset(2, 0, -2), p.offset(2, 8, 2))) {
					level.setBlock(pos, MistinnBlocks.CHALK_STONE.defaultBlockState(), 2);
				}
				ServerPlayer player = player(server);
				player.getAbilities().flying = false;
				player.onUpdateAbilities();
				player.setGameMode(GameType.SURVIVAL);
				player.teleportTo(level, p.getX() + 0.5, Y, p.getZ() + 0.5, Set.of(), 0.0F, -60.0F, true);
				ChalkFall.certain = true;
			});
			check(world.getServer().computeOnServer(server -> ChalkFall.atFoot(server.overworld(), at[0])), "the hunter stands at a pillar's foot");

			// the grit runs over them
			boolean runs = false;
			for (int i = 0; i < 40 && !runs; i++) {
				context.waitTick();
				runs = world.getServer().computeOnServer(server -> ChalkFall.trickling(at[0]));
			}
			check(runs, "grit trickles down over the hunter");
			context.runOnClient(mc -> mc.gui.hud.toggle());
			context.waitTicks(6);
			context.takeScreenshot(TestScreenshotOptions.of("wild-chalk-fall").disableCounterPrefix().withDestinationDir(Path.of("photos")));
			context.runOnClient(mc -> mc.gui.hud.toggle());

			// standing still, the lump comes down on them, and bursts
			float before = world.getServer().computeOnServer(server -> player(server).getHealth());
			boolean down = false;
			for (int i = 0; i < 80 && !down; i++) {
				context.waitTick();
				down = world.getServer().computeOnServer(server -> !ChalkFall.trickling(at[0]) && !ChalkFall.falling());
			}
			context.waitTicks(2);
			float after = world.getServer().computeOnServer(server -> player(server).getHealth());
			check(after < before, "a hunter who stands still is hit: " + before + " to " + after);
			check(world.getServer().computeOnServer(server -> !server.overworld().getBlockState(at[0]).is(MistinnBlocks.CHALK_STONE)
				&& !server.overworld().getBlockState(at[0].above()).is(MistinnBlocks.CHALK_STONE)), "the lump bursts: no block is left where it fell");

			// next time the hunter steps aside as the grit runs; first back onto the spot, as the lump may have shoved them
			world.getServer().runOnServer(server -> player(server).teleportTo(server.overworld(), at[0].getX() + 0.5, Y, at[0].getZ() + 0.5,
				Set.of(), 0.0F, -60.0F, true));
			runs = false;
			for (int i = 0; i < 260 && !runs; i++) {
				context.waitTick();
				runs = world.getServer().computeOnServer(server -> ChalkFall.trickling(at[0]));
			}
			check(runs, "after a rest the grit runs again");
			world.getServer().runOnServer(server -> player(server).teleportTo(server.overworld(), at[0].getX() - 2.5, Y, at[0].getZ() + 0.5,
				Set.of(), 0.0F, 0.0F, true));
			float aside = world.getServer().computeOnServer(server -> player(server).getHealth());
			for (int i = 0; i < 80; i++) {
				context.waitTick();
				if (world.getServer().computeOnServer(server -> !ChalkFall.trickling(at[0]) && !ChalkFall.falling())) {
					break;
				}
			}
			context.waitTicks(2);
			float later = world.getServer().computeOnServer(server -> player(server).getHealth());
			check(later >= aside - 0.01F, "a hunter who steps aside is not hit: " + aside + " to " + later);

			// out in the open, nothing falls
			world.getServer().runOnServer(server -> player(server).teleportTo(server.overworld(), at[0].getX() - 7.5, Y, at[0].getZ() - 7.5,
				Set.of(), 0.0F, 0.0F, true));
			check(world.getServer().computeOnServer(server -> !ChalkFall.atFoot(server.overworld(), player(server).blockPosition())),
				"out in the open, no pillar stands over the hunter");
			world.getServer().runOnServer(server -> ChalkFall.certain = false);
		}
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError("failed: " + what);
		}
		System.out.println("[mistinn chalk fall] ok: " + what);
	}
}
