package life.shizune.mistinn.test;

import java.nio.file.Path;
import java.util.Set;
import life.shizune.mistinn.block.FenMireBlock;
import life.shizune.mistinn.registry.MistinnBlocks;
import life.shizune.mistinn.registry.MistinnEntities;
import life.shizune.mistinn.wild.LanternToad;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * The fen's mire. Two pigs led the same way, one over peat and one over mire, and the one in the mire falls well behind;
 * it stands sunk in, lower than the ground's top. A lantern toad is the fen's own and is not held back. Two pigs let fall
 * the same height, one onto peat and one onto mire, and the mire takes much of the fall. A picture of the mire by a pool
 * (wild-mire.png).
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnMireTest implements FabricClientGameTest {
	private static final int Y = 100;
	private static final int LANE = 24;
	private static final int WALK = 80;
	private static final int DROP = 10;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("gamemode creative @a");
			world.getServer().runCommand("gamerule spawn_mobs false");
			world.getServer().runCommand("gamerule advance_time false");
			world.getServer().runCommand("time set 6000");
			context.waitTicks(20);

			BlockPos[] at = new BlockPos[1];
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				ServerPlayer player = player(server);
				at[0] = player.blockPosition().atY(Y).offset(0, 0, 200);
				BlockPos p = at[0];
				for (int x = -6; x <= 6; x++) {
					for (int z = -4; z <= LANE + 4; z++) {
						Block ground = x < 0 ? MistinnBlocks.FEN_PEAT : x > 0 ? MistinnBlocks.FEN_MIRE : Blocks.STONE;
						level.setBlock(p.offset(x, -1, z), ground.defaultBlockState(), 2);
						level.setBlock(p.offset(x, -2, z), MistinnBlocks.FEN_PEAT.defaultBlockState(), 2);
						for (int y = 0; y <= DROP + 2; y++) {
							level.setBlock(p.offset(x, y, z), Blocks.AIR.defaultBlockState(), 2);
						}
					}
				}
				// a pool beside the mire, for the picture
				for (int x = 4; x <= 6; x++) {
					for (int z = 8; z <= 14; z++) {
						level.setBlock(p.offset(x, -1, z), Blocks.WATER.defaultBlockState(), 2);
					}
				}
				player.teleportTo(level, p.getX() + 0.5, Y + 3, p.getZ() - 4.5, Set.of(), 0.0F, 20.0F, true);
			});
			context.waitTicks(40);
			world.getConnection().waitForChunksRender();

			// led the same way, the pig in the mire falls behind
			Pig[] pigs = new Pig[2];
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				BlockPos p = at[0];
				pigs[0] = pig(level, p.getX() - 2.5, p.getZ() + 0.5);
				pigs[1] = pig(level, p.getX() + 2.5, p.getZ() + 0.5);
			});
			context.waitTicks(10);
			for (int i = 0; i < WALK; i++) {
				world.getServer().runOnServer(server -> {
					BlockPos p = at[0];
					pigs[0].getNavigation().moveTo(p.getX() - 2.5, Y, p.getZ() + LANE + 0.5, 1.0);
					pigs[1].getNavigation().moveTo(p.getX() + 2.5, Y, p.getZ() + LANE + 0.5, 1.0);
				});
				context.waitTick();
			}
			world.getServer().runOnServer(server -> {
				BlockPos p = at[0];
				double dry = pigs[0].getZ() - (p.getZ() + 0.5);
				double wet = pigs[1].getZ() - (p.getZ() + 0.5);
				System.out.println("[mistinn mire] over peat " + dry + ", over mire " + wet);
				check(dry > 4.0, "the pig on peat walks on: " + dry);
				check(wet < dry * 0.75, "the pig in the mire falls behind: " + wet + " to " + dry);
				check(pigs[1].getY() < Y - 0.2, "and stands sunk in: " + pigs[1].getY());
				check(pigs[0].getY() >= Y - 0.01, "the pig on peat stands on top: " + pigs[0].getY());
				LanternToad toad = MistinnEntities.LANTERN_TOAD.create(server.overworld(), EntitySpawnReason.EVENT);
				check(!FenMireBlock.dragged(toad), "a lantern toad is not held back by the mire");
				check(FenMireBlock.dragged(pigs[1]), "a pig is");
				pigs[0].discard();
				pigs[1].discard();
			});

			// the same fall, onto peat and onto mire
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				BlockPos p = at[0];
				pigs[0] = pig(level, p.getX() - 4.5, p.getZ() + LANE + 2.5);
				pigs[1] = pig(level, p.getX() + 4.5, p.getZ() + LANE + 2.5);
				pigs[0].setPos(pigs[0].getX(), Y + DROP, pigs[0].getZ());
				pigs[1].setPos(pigs[1].getX(), Y + DROP, pigs[1].getZ());
			});
			context.waitTicks(60);
			world.getServer().runOnServer(server -> {
				float dry = pigs[0].getMaxHealth() - pigs[0].getHealth();
				float wet = pigs[1].getMaxHealth() - pigs[1].getHealth();
				System.out.println("[mistinn mire] fall onto peat " + dry + ", onto mire " + wet);
				check(dry > 3.0F, "a fall onto peat hurts: " + dry);
				check(wet <= dry * 0.6F, "the mire takes much of it: " + wet + " to " + dry);
				pigs[0].discard();
				pigs[1].discard();
			});

			// a picture of the mire by its pool
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				BlockPos p = at[0];
				player.getAbilities().flying = true;
				player.onUpdateAbilities();
				player.teleportTo(server.overworld(), p.getX() + 0.5, Y + 2.2, p.getZ() + 4.5, Set.of(), -40.0F, 30.0F, true);
			});
			context.waitTicks(20);
			world.getConnection().waitForChunksRender();
			context.takeScreenshot(TestScreenshotOptions.of("wild-mire").disableCounterPrefix().withDestinationDir(Path.of("photos")));
		}
	}

	private static Pig pig(final ServerLevel level, final double x, final double z) {
		Pig pig = EntityTypes.PIG.create(level, EntitySpawnReason.EVENT);
		pig.snapTo(x, Y, z, 0.0F, 0.0F);
		pig.setPersistenceRequired();
		level.addFreshEntity(pig);
		return pig;
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError("failed: " + what);
		}
		System.out.println("[mistinn mire] ok: " + what);
	}
}
