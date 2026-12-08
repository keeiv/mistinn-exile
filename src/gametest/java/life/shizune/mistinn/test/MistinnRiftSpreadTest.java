package life.shizune.mistinn.test;

import java.util.Set;
import life.shizune.mistinn.domain.Domain;
import life.shizune.mistinn.domain.DomainService;
import life.shizune.mistinn.rift.RiftService;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;

/** A rift spreading over real country, watched from above and from its ground: pictures, for looking at, of its front as it goes. */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnRiftSpreadTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().setUseConsistentSettings(false).adjustSettings(s -> s.setSeed("terra whole")).create()) {
			world.getServer().runCommand("gamemode spectator @a");
			world.getServer().runCommand("gamerule spawn_mobs false");
			world.getServer().runCommand("gamerule advance_time false");
			world.getServer().runCommand("time set noon");
			world.getServer().runCommand("weather clear");
			context.waitTicks(100);
			Domain rift = world.getServer().computeOnServer(server -> RiftService.tearAt(server.overworld(), server.getPlayerList().getPlayers().getFirst().blockPosition()));
			BlockPos centre = rift.centre();
			context.runOnClient(mc -> {
				if (!mc.gui.hud.isHidden()) {
					mc.gui.hud.toggle();
				}
			});
			System.out.println("[mistinn rift spread] radius " + rift.radius());
			for (int i = 0; i < 8; i++) {
				look(world, centre, -58, centre.getY() + 48, 42.0F);
				context.waitTicks(62);
				int spread = world.getServer().computeOnServer(server -> DomainService.get(server, rift.id()).spread());
				System.out.println("[mistinn rift spread] " + i + " spread " + spread + " waiting " + DomainService.waiting());
				context.takeScreenshot(TestScreenshotOptions.of("rift-spread-" + i).disableCounterPrefix());
			}
			look(world, centre, -70, centre.getY() + 35, 25.0F);
			context.waitTicks(40);
			context.takeScreenshot(TestScreenshotOptions.of("rift-spread-side").disableCounterPrefix());
			look(world, centre, -20, centre.getY() + 12, 25.0F);
			context.waitTicks(40);
			context.takeScreenshot(TestScreenshotOptions.of("rift-spread-in").disableCounterPrefix());
		}
	}

	private static void look(final TestSingleplayerContext world, final BlockPos centre, final int x, final int y, final float pitch) {
		world.getServer().runOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			player.teleportTo(player.level(), centre.getX() + x, y, centre.getZ(), Set.of(), -90.0F, pitch, true);
		});
	}
}
