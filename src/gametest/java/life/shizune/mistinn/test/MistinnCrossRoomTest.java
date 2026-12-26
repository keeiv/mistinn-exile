package life.shizune.mistinn.test;

import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import life.shizune.mistinn.client.multiplayer.Invites;
import life.shizune.mistinn.client.multiplayer.RoomHosting;
import life.shizune.mistinn.client.team.PingClient;
import life.shizune.mistinn.net.Mnp;
import life.shizune.mistinn.net.Synced;
import life.shizune.mistinn.room.Invite;
import life.shizune.mistinn.team.PingService;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.network.DisconnectionDetails;
import net.minecraft.server.level.ServerPlayer;

/**
 * A room shared between two builds of the mod, the way friends play: one opens their world as a room and hands out its
 * invite, the other comes in with it. Each run takes one side, and the other side is another build's run (the NeoForge
 * build's, say) on the same computer.
 *
 * <p>With {@code -Dmistinn.crossHost=<file>} this build hosts: it opens a new world as a room on a fixed port, writes
 * the invite to the file, and waits for a guest to come in, stay and leave by themselves. With
 * {@code -Dmistinn.crossInvite=<file>} it is the guest: it waits for the file, comes in with the invite in it, checks
 * the mod's state came across and that a mark sent to the host comes back, and leaves. Either fails with the reason
 * the other side gave. Without either property the test does nothing.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnCrossRoomTest implements FabricClientGameTest {
	/** The port the room listens on. */
	private static final int PORT = 25571;
	/** How long the other side may take to turn up: five minutes of ticks. */
	private static final int PATIENCE = 6000;
	/** How long a guest must have stayed for the visit to count. */
	private static final int STAY = 100;

	@Override
	public void runTest(final ClientGameTestContext context) {
		String host = System.getProperty("mistinn.crossHost");
		String invite = System.getProperty("mistinn.crossInvite");
		if (TestFilter.skip(getClass())) {
			return;
		}
		if (host != null && !host.isBlank()) {
			host(context, Path.of(host.trim()));
		} else if (invite != null && !invite.isBlank()) {
			guest(context, Path.of(invite.trim()));
		}
	}

	private static void host(final ClientGameTestContext context, final Path file) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			if (!context.computeOnClient(mc -> ((RoomHosting) mc.getSingleplayerServer()).mistinn$publishRoom(PORT))) {
				throw new AssertionError("failed: the room would not open on port " + PORT);
			}
			Invite invite = context.computeOnClient(mc -> new Invite("127.0.0.1", PORT,
				((RoomHosting) mc.getSingleplayerServer()).mistinn$roomKey(), Invites.modVersion()));
			try {
				Files.writeString(file, invite.code(), StandardCharsets.UTF_8);
			} catch (IOException e) {
				throw new AssertionError("failed: could not write the invite to " + file, e);
			}
			System.out.println("[mistinn room] ok: the room is open, its invite written to " + file);
			context.waitFor(mc -> mc.getSingleplayerServer().getPlayerCount() >= 2, PATIENCE);
			String guest = context.computeOnClient(MistinnCrossRoomTest::guestOf);
			System.out.println("[mistinn room] ok: a guest came in: " + guest);
			int[] stayed = {0};
			context.waitFor(mc -> {
				stayed[0]++;
				return mc.getSingleplayerServer().getPlayerCount() < 2;
			}, PATIENCE);
			if (stayed[0] < STAY) {
				throw new AssertionError("failed: the guest was gone again after " + stayed[0] + " ticks");
			}
			System.out.println("[mistinn room] ok: the guest stayed " + stayed[0] + " ticks and left");
		}
	}

	/** The guest in the host's world, with what the host learnt of their copy of the mod at login. */
	private static String guestOf(final Minecraft mc) {
		for (ServerPlayer player : mc.getSingleplayerServer().getPlayerList().getPlayers()) {
			if (!mc.getSingleplayerServer().isSingleplayerOwner(player.nameAndId())) {
				Mnp.Peer peer = Mnp.peer(player);
				return player.getGameProfile().name() + (peer == null ? ", never asked"
					: ", " + peer.dialect() + " " + peer.version() + " " + peer.edition().key());
			}
		}
		return "nobody";
	}

	private static void guest(final ClientGameTestContext context, final Path file) {
		for (int waited = 0; !Files.exists(file); waited += 20) {
			if (waited > PATIENCE) {
				throw new AssertionError("failed: no invite turned up at " + file);
			}
			context.waitTicks(20);
		}
		Invite invite;
		try {
			invite = Invite.parse(Files.readString(file, StandardCharsets.UTF_8).strip());
		} catch (IOException e) {
			throw new AssertionError("failed: could not read the invite at " + file, e);
		}
		if (invite == null) {
			throw new AssertionError("failed: what is in " + file + " is not an invite");
		}
		String address = invite.address();
		context.runOnClient(mc -> {
			Invites.remember(invite);
			ConnectScreen.startConnecting(new TitleScreen(), mc, ServerAddress.parseString(address), new ServerData("room", address, ServerData.Type.OTHER), false, null);
		});
		context.waitFor(mc -> mc.level != null && mc.player != null || mc.gui.screen() instanceof DisconnectedScreen, 2400);
		check(context, "came into the room at " + address + " with its invite", mc -> mc.level != null && mc.player != null);
		context.waitTicks(STAY);
		check(context, "still there five seconds on", mc -> mc.level != null && mc.player != null);
		context.waitFor(mc -> mc.player != null && !names(mc).isEmpty() || mc.gui.screen() instanceof DisconnectedScreen, 200);
		check(context, "the hunter's data came across", mc -> !names(mc).isEmpty());
		System.out.println("[mistinn room] the data: " + context.computeOnClient(mc -> String.join(", ", names(mc))));
		context.runOnClient(mc -> ClientPlayNetworking.send(new PingService.PingPayload(mc.player.getEyePosition().add(mc.player.getLookAngle().scale(4.0)), -1, false)));
		context.waitFor(mc -> !PingClient.pings().isEmpty() || mc.gui.screen() instanceof DisconnectedScreen, 200);
		check(context, "a mark sent to the host comes back from it", mc -> !PingClient.pings().isEmpty());
		context.runOnClient(mc -> {
			mc.level.disconnect(ClientLevel.DEFAULT_QUIT_MESSAGE);
			mc.disconnectWithSavingScreen();
		});
		context.waitFor(mc -> mc.level == null, 200);
		context.setScreen(TitleScreen::new);
	}

	private static java.util.List<String> names(final Minecraft mc) {
		java.util.List<String> names = new java.util.ArrayList<>();
		for (Synced.Kind<?> kind : Synced.kinds()) {
			if (mc.player.getAttached(kind.type()) != null) {
				names.add(kind.type().identifier().getPath());
			}
		}
		return names;
	}

	private static void check(final ClientGameTestContext context, final String what, final java.util.function.Predicate<Minecraft> test) {
		String dropped = context.computeOnClient(mc -> mc.gui.screen() instanceof DisconnectedScreen screen ? reason(screen) : null);
		if (dropped != null || !context.computeOnClient(test::test)) {
			throw new AssertionError("failed: " + what + (dropped == null ? "" : "; turned away: " + dropped));
		}
		System.out.println("[mistinn room] ok: " + what);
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
