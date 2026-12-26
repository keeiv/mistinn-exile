package life.shizune.mistinn.test;

import java.nio.file.Path;
import java.util.Set;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.bounty.BountyService;
import life.shizune.mistinn.client.worldmap.ExploredMapScreen;
import life.shizune.mistinn.nemesis.NemesisMark;
import life.shizune.mistinn.nemesis.NemesisService;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.level.block.Blocks;

/** What a hunter sees of their nemesis: its red bar and what it counts, its name, and its skull on both maps. */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnNemesisLookTest implements FabricClientGameTest {
	private static final Path DIR = Path.of("nemesis");
	private static final int Y = 200;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("gamemode survival @a");
			world.getServer().runCommand("difficulty normal");
			world.getServer().runCommand("gamerule spawn_mobs false");
			world.getServer().runCommand("time set noon");
			int[] ids = new int[3];
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				BlockPos p = player.blockPosition().atY(Y);
				for (BlockPos pos : BlockPos.betweenClosed(p.offset(-10, -1, -10), p.offset(10, -1, 12))) {
					level.setBlock(pos, Blocks.STONE.defaultBlockState(), 2);
				}
				player.teleportTo(level, p.getX() + 0.5, Y, p.getZ() + 0.5, Set.of(), 0.0F, 5.0F, true);
				Zombie zombie = EntityTypes.ZOMBIE.create(level, EntitySpawnReason.COMMAND);
				zombie.snapTo(p.getX() + 0.5, Y, p.getZ() + 5.5, 180.0F, 0.0F);
				zombie.setNoAi(true);
				level.addFreshEntity(zombie);
				NemesisService.felled(player, zombie);
				NemesisService.felled(player, zombie);
				zombie.setTarget(player);
				ids[0] = zombie.getId();
				// one with a bounty on it, and one of the many, in the same sun
				for (int i = 1; i <= 2; i++) {
					Zombie other = EntityTypes.ZOMBIE.create(level, EntitySpawnReason.COMMAND);
					other.snapTo(p.getX() + 0.5 + (i == 1 ? -5 : 5), Y, p.getZ() + 9.5, 180.0F, 0.0F);
					other.setNoAi(true);
					level.addFreshEntity(other);
					if (i == 1) {
						other.setAttached(BountyService.WANTED, true);
					}
					ids[i] = other.getId();
				}
			});
			// the sun lights one about every second and a half: long enough that any would be
			context.waitTicks(200);
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				check(!level.getEntity(ids[0]).isOnFire(), "the sun does not set it alight");
				check(!level.getEntity(ids[1]).isOnFire(), "nor one with a bounty on it");
				check(level.getEntity(ids[2]) == null || level.getEntity(ids[2]).isOnFire(), "as it does any other");
			});
			check(context.computeOnClient(mc -> mc.player.hasAttached(NemesisMark.MARK)), "the client is told where it is");
			context.takeScreenshot(TestScreenshotOptions.of("bar").disableCounterPrefix().withDestinationDir(DIR));
			context.setScreen(() -> new ExploredMapScreen());
			context.waitTicks(10);
			context.takeScreenshot(TestScreenshotOptions.of("map").disableCounterPrefix().withDestinationDir(DIR));
			context.setScreen(() -> null);
		}
	}

	private static void check(final boolean ok, final String what) {
		if (!ok) {
			throw new AssertionError("failed: " + what);
		}
		Mistinn.LOGGER.info("[mistinn nemesis] ok: {}", what);
	}
}
