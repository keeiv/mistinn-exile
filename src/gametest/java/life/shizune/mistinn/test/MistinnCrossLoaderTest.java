package life.shizune.mistinn.test;

import java.lang.reflect.Field;
import life.shizune.mistinn.client.team.PingClient;
import life.shizune.mistinn.net.Synced;
import life.shizune.mistinn.team.PingService;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.network.DisconnectionDetails;

/**
 * A hunter on this build joins a server of another build that is already running (the NeoForge build's, say), named
 * with {@code -Dmistinn.crossServer=host:port}. Either they reach the world, and the test checks the mod's state came
 * across with them, that a message goes each way (a mark sent and shown back), and that the state comes again after
 * dying and coming back and after going over to the Nether (the hunter must be an operator there); or the server turns
 * them away, and the test fails with the reason it gave. Without the property
 * the test does nothing: no such server runs in an ordinary test run.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnCrossLoaderTest implements FabricClientGameTest {
	/** How long a join may take before it counts as stuck: two minutes of ticks. */
	private static final int JOIN = 2400;

	@Override
	public void runTest(final ClientGameTestContext context) {
		String server = System.getProperty("mistinn.crossServer");
		if (TestFilter.skip(getClass()) || server == null || server.isBlank()) {
			return;
		}
		life.shizune.mistinn.net.Atlas.dump();
		context.runOnClient(mc -> ConnectScreen.startConnecting(new TitleScreen(), mc, ServerAddress.parseString(server),
			new ServerData("cross", server, ServerData.Type.OTHER), false, null));
		context.waitFor(mc -> mc.level != null && mc.player != null || mc.gui.screen() instanceof DisconnectedScreen, JOIN);
		String refused = context.computeOnClient(mc -> mc.gui.screen() instanceof DisconnectedScreen screen ? reason(screen) : null);
		if (refused != null) {
			context.setScreen(TitleScreen::new);
			throw new AssertionError("failed: the server at " + server + " turned the hunter away: " + refused);
		}
		System.out.println("[mistinn cross] ok: joined " + server);
		context.waitTicks(100);
		String still = context.computeOnClient(mc -> mc.gui.screen() instanceof DisconnectedScreen screen ? reason(screen) : null);
		if (still != null) {
			context.setScreen(TitleScreen::new);
			throw new AssertionError("failed: joined " + server + ", then was dropped: " + still);
		}
		System.out.println("[mistinn cross] ok: still there five seconds on");
		System.out.println("[mistinn cross] ok: the hunter's data came across: " + carried(context, "on joining"));

		// a message each way: the hunter marks a spot, the server shows the mark to everyone in the world, the hunter too
		context.runOnClient(mc -> ClientPlayNetworking.send(new PingService.PingPayload(mc.player.getEyePosition().add(mc.player.getLookAngle().scale(4.0)), -1, false)));
		context.waitFor(mc -> !PingClient.pings().isEmpty() || mc.gui.screen() instanceof DisconnectedScreen, 200);
		check(context, "a mark sent to the server comes back from it", mc -> !PingClient.pings().isEmpty());

		// dead and back: the hunter is a new creature, and their data comes to it again
		context.runOnClient(mc -> mc.player.connection.sendCommand("kill @s"));
		context.waitFor(mc -> mc.player != null && mc.player.isDeadOrDying() || mc.gui.screen() instanceof DisconnectedScreen, 400);
		context.waitTicks(40);
		context.runOnClient(mc -> mc.player.respawn());
		context.waitFor(mc -> mc.player != null && mc.player.isAlive() || mc.gui.screen() instanceof DisconnectedScreen, 400);
		System.out.println("[mistinn cross] ok: after dying and coming back, the data came again: " + carried(context, "after coming back"));

		// another world: so does it there
		context.runOnClient(mc -> mc.player.connection.sendCommand("execute in minecraft:the_nether run tp @s 0 120 0"));
		context.waitFor(mc -> mc.level != null && mc.level.dimension() == net.minecraft.world.level.Level.NETHER || mc.gui.screen() instanceof DisconnectedScreen, 600);
		check(context, "the hunter went over to the Nether", mc -> mc.level.dimension() == net.minecraft.world.level.Level.NETHER);
		System.out.println("[mistinn cross] ok: in the Nether, the data came again: " + carried(context, "in the Nether"));
		context.runOnClient(mc -> {
			mc.level.disconnect(ClientLevel.DEFAULT_QUIT_MESSAGE);
			mc.disconnectWithSavingScreen();
		});
		context.waitFor(mc -> mc.level == null, 200);
		context.setScreen(TitleScreen::new);
	}

	/** The mod's data on the hunter, waited for a few seconds; a failure, naming where, if none comes. */
	private static String carried(final ClientGameTestContext context, final String when) {
		context.waitFor(mc -> mc.player != null && !names(mc).isEmpty() || mc.gui.screen() instanceof DisconnectedScreen, 200);
		String carried = context.computeOnClient(mc -> mc.player == null ? "" : String.join(", ", names(mc)));
		if (carried.isEmpty()) {
			String dropped = context.computeOnClient(mc -> mc.gui.screen() instanceof DisconnectedScreen screen ? reason(screen) : null);
			throw new AssertionError("failed: none of the mod's data on the hunter came across " + when + (dropped == null ? "" : "; dropped: " + dropped));
		}
		return carried;
	}

	private static java.util.List<String> names(final net.minecraft.client.Minecraft mc) {
		java.util.List<String> names = new java.util.ArrayList<>();
		for (Synced.Kind<?> kind : Synced.kinds()) {
			if (mc.player.getAttached(kind.type()) != null) {
				names.add(kind.type().identifier().getPath());
			}
		}
		return names;
	}

	private static void check(final ClientGameTestContext context, final String what, final java.util.function.Predicate<net.minecraft.client.Minecraft> test) {
		String dropped = context.computeOnClient(mc -> mc.gui.screen() instanceof DisconnectedScreen screen ? reason(screen) : null);
		if (dropped != null || !context.computeOnClient(test::test)) {
			throw new AssertionError("failed: " + what + (dropped == null ? "" : "; dropped: " + dropped));
		}
		System.out.println("[mistinn cross] ok: " + what);
	}

	/** The reason a disconnected screen shows, read from it. */
	private static String reason(final DisconnectedScreen screen) {
		try {
			Field field = DisconnectedScreen.class.getDeclaredField("details");
			field.setAccessible(true);
			return ((DisconnectionDetails) field.get(screen)).reason().getString();
		} catch (ReflectiveOperationException e) {
			return screen.getNarrationMessage().getString();
		}
	}
}
