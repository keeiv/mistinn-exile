package life.shizune.mistinn.test;

import java.nio.file.Path;
import java.util.Set;
import life.shizune.mistinn.domain.Domain;
import life.shizune.mistinn.registry.MistinnBlocks;
import life.shizune.mistinn.registry.MistinnEntities;
import life.shizune.mistinn.wild.Carrion;
import life.shizune.mistinn.wild.OchreVulture;
import life.shizune.mistinn.wild.WildService;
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
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

/**
 * Carrion in the ochre spires. A vulture wheels a way off; while nothing has died it keeps to its own sky. A pig falls on
 * the grit some way from it: the vulture comes and circles low over the place. Picture: the bird turning over the spot,
 * seen from the ground (wild-carrion.png). The place staying quiet, it comes down to feed (wild-carrion-feed.png), and a
 * hunter walking up sends it up at once.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnCarrionTest implements FabricClientGameTest {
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

			// a stand of spires far out, a vulture wheeling over its west end
			BlockPos[] at = new BlockPos[1];
			OchreVulture[] bird = new OchreVulture[1];
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				ServerPlayer player = player(server);
				at[0] = player.blockPosition().atY(Y).offset(0, 0, 200);
				BlockPos p = at[0];
				for (int x = -30; x <= 30; x++) {
					for (int z = -12; z <= 12; z++) {
						level.setBlock(p.offset(x, -1, z), MistinnBlocks.OCHRE_GRIT.defaultBlockState(), 2);
						for (int y = 0; y <= 30; y++) {
							level.setBlock(p.offset(x, y, z), Blocks.AIR.defaultBlockState(), 2);
						}
					}
				}
				WildService.settleAt(level, Domain.Kind.SPIRES, p, 40);
				Carrion.clear();
				player.setGameMode(GameType.CREATIVE);
				player.teleportTo(level, p.getX() + 0.5, Y, p.getZ() - 8.5, Set.of(), 0.0F, 0.0F, true);
				OchreVulture v = MistinnEntities.OCHRE_VULTURE.create(level, EntitySpawnReason.EVENT);
				v.snapTo(p.getX() - 24.5, Y + 14, p.getZ() + 0.5, 0.0F, 0.0F);
				v.setPersistenceRequired();
				level.addFreshEntity(v);
				bird[0] = v;
			});
			context.waitTicks(80);
			world.getConnection().waitForChunksRender();

			// nothing has died: it keeps to its own sky
			check(world.getServer().computeOnServer(server -> away(bird[0], at[0].offset(22, 0, 0)) > 20.0),
				"while nothing has died, it keeps to its own sky: " + world.getServer().computeOnServer(server -> away(bird[0], at[0].offset(22, 0, 0))));

			// a pig falls on the grit at the east end
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				Mob pig = EntityTypes.PIG.create(level, EntitySpawnReason.COMMAND);
				pig.snapTo(at[0].getX() + 22.5, Y, at[0].getZ() + 0.5, 0.0F, 0.0F);
				level.addFreshEntity(pig);
				pig.kill(level);
			});
			boolean over = false;
			for (int i = 0; i < 600 && !over; i++) {
				context.waitTick();
				over = world.getServer().computeOnServer(server -> away(bird[0], at[0].offset(22, 0, 0)) < 9.0
					&& bird[0].getY() < Y + 16 && bird[0].getY() > Y + 3);
			}
			check(over, "the vulture comes and circles low over the place: "
				+ world.getServer().computeOnServer(server -> away(bird[0], at[0].offset(22, 0, 0)) + " at " + bird[0].getY()));

			// from the ground near the spot, looking up at it
			world.getServer().runOnServer(server -> player(server).teleportTo(server.overworld(), at[0].getX() + 14.5, Y, at[0].getZ() - 6.5,
				Set.of(), -50.0F, -35.0F, true));
			context.runOnClient(mc -> mc.gui.hud.toggle());
			context.waitTicks(20);
			context.takeScreenshot(TestScreenshotOptions.of("wild-carrion").disableCounterPrefix().withDestinationDir(Path.of("photos")));
			context.runOnClient(mc -> mc.gui.hud.toggle());

			// the place stays quiet: it comes down to it
			boolean down = false;
			for (int i = 0; i < OchreVulture.CIRCLES_FOR + 600 && !down; i++) {
				context.waitTick();
				down = world.getServer().computeOnServer(server -> bird[0].feeding() != null && bird[0].mode() == OchreVulture.Mode.PERCH);
			}
			check(down, "the place staying quiet, it comes down to feed: " + world.getServer().computeOnServer(server -> bird[0].mode() + " at "
				+ bird[0].position()));
			context.waitTicks(20);
			check(world.getServer().computeOnServer(server -> bird[0].getY() < Y + 1.0 && away(bird[0], at[0].offset(22, 0, 0)) < 2.0),
				"it is down on the ground at the place: " + world.getServer().computeOnServer(server -> bird[0].position().toString()));
			world.getServer().runOnServer(server -> {
				double dx = bird[0].getX() - (at[0].getX() + 15.5);
				double dz = bird[0].getZ() - (at[0].getZ() - 5.5);
				float yaw = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90.0F;
				player(server).teleportTo(server.overworld(), at[0].getX() + 15.5, Y + 1, at[0].getZ() - 5.5, Set.of(), yaw, 18.0F, true);
			});
			context.runOnClient(mc -> mc.gui.hud.toggle());
			context.waitTicks(10);
			context.takeScreenshot(TestScreenshotOptions.of("wild-carrion-feed").disableCounterPrefix().withDestinationDir(Path.of("photos")));
			context.runOnClient(mc -> mc.gui.hud.toggle());

			// a hunter walks up: it goes up at once
			world.getServer().runOnServer(server -> {
				player(server).setGameMode(GameType.SURVIVAL);
				player(server).teleportTo(server.overworld(), at[0].getX() + 17.5, Y, at[0].getZ() + 0.5, Set.of(), -90.0F, 0.0F, true);
			});
			boolean up = false;
			for (int i = 0; i < 40 && !up; i++) {
				context.waitTick();
				up = world.getServer().computeOnServer(server -> bird[0].mode() != OchreVulture.Mode.PERCH && bird[0].feeding() == null);
			}
			check(up, "a hunter coming near, it goes up at once");
			world.getServer().runOnServer(server -> Carrion.clear());
		}
	}

	/** How far across the ground the bird is from a place. */
	private static double away(final OchreVulture bird, final BlockPos place) {
		return Math.hypot(bird.getX() - place.getX() - 0.5, bird.getZ() - place.getZ() - 0.5);
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError("failed: " + what);
		}
		System.out.println("[mistinn carrion] ok: " + what);
	}
}
