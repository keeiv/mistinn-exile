package life.shizune.mistinn.test;

import com.mojang.blaze3d.platform.InputConstants;
import life.shizune.mistinn.body.Body;
import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.client.duel.DuelClient;
import life.shizune.mistinn.client.duel.DuelCutscene;
import life.shizune.mistinn.client.duel.DuelSelectScreen;
import life.shizune.mistinn.client.path.BindClient;
import life.shizune.mistinn.duel.Duel;
import life.shizune.mistinn.duel.DuelService;
import life.shizune.mistinn.path.ApostleMove;
import life.shizune.mistinn.path.BladeBind;
import life.shizune.mistinn.path.RustApostle;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

/**
 * 鎖刃 inside a head-on fight as it is really fought: picked from the list, the opening gone through. A fight lost
 * while the blade is held, and a fight won by the cut that breaking it earns, both leave the hunter held by nothing,
 * able to walk, and looking through the eye they had; and the second fight begins as whole as the first.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnDuelBindTest implements FabricClientGameTest {
	private static final int KEYS = BladeBind.PUSH | BladeBind.TURN << 2 | BladeBind.SLIP << 4;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		context.waitTicks(100);
		context.runOnClient(DuelClient::createWorld);
		context.waitFor(mc -> mc.player != null && mc.level != null, 2400);

		// lost with the blade held
		CameraType own = intoTheFight(context);
		caught(context);
		context.waitTicks(BladeBind.OPEN + 3);
		check(context.computeOnClient(mc -> BindClient.holdsCamera()), "held in a real fight, the eye is the holding's");
		context.takeScreenshot("mistinn-duel-bind-held");
		onServer(context, server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			Body body = BodyService.get(player);
			for (BodyPart part : BodyPart.values()) {
				body = body.with(part, 0.0F);
			}
			BodyService.set(player, body);
			check(DuelService.state(player).phase() == DuelService.RESULT && DuelService.state(player).outcome() == DuelService.LOST, "the fight is lost while the blade is held");
			return null;
		});
		context.waitTicks(4);
		free(context, own, "lost");
		context.waitForScreen(DuelSelectScreen.class);
		free(context, own, "back at the list");

		// won by the cut that breaking it earns
		context.waitTicks(20);
		own = intoTheFight(context);
		caught(context);
		onServer(context, server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			foe(server, player).setHealth(1.0F);
			return null;
		});
		for (int asking = 0; asking < BladeBind.Terms.SPAR.asks(); asking++) {
			context.waitTicks(BladeBind.OPEN + 2);
			final int at = asking;
			onServer(context, server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				BladeBind.State state = BladeBind.get(player);
				check(state != null && state.index() == at && state.outcome() == BladeBind.HELD, "asking " + at + " stands in the second fight");
				BladeBind.answer(player, state.serial(), at, state.wanted());
				return null;
			});
		}
		context.waitTicks(BladeBind.COUNTER_AT + 4);
		onServer(context, server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			check(DuelService.state(player).phase() == DuelService.RESULT && DuelService.state(player).outcome() == DuelService.WON,
				"the cut into the opening brings them down, and the fight is won: " + DuelService.state(player));
			return null;
		});
		context.waitTicks(4);
		free(context, own, "won");
		context.waitForScreen(DuelSelectScreen.class);
		free(context, own, "back at the list again");
		closeWorld(context);
	}

	/** Picks the one who was trained whole from the list, cuts the opening short, and waits for the fight; gives the eye the hunter has in it. */
	private static CameraType intoTheFight(final ClientGameTestContext context) {
		context.waitForScreen(DuelSelectScreen.class);
		for (int i = 0; i < Duel.values().length && context.computeOnClient(mc -> mc.gui.screen() instanceof DuelSelectScreen list && list.duel() != Duel.RUST_APOSTLE); i++) {
			context.getInput().pressKey(InputConstants.KEY_DOWN);
			context.waitTicks(2);
		}
		context.getInput().pressKey(InputConstants.KEY_RETURN);
		context.waitFor(mc -> DuelCutscene.current() != null, 200);
		context.waitTicks(45);
		context.getInput().pressKey(InputConstants.KEY_ESCAPE);
		context.waitFor(mc -> DuelCutscene.current() == null, 40);
		context.waitFor(mc -> mc.player.getAttachedOrElse(DuelService.STATE, DuelService.State.WAITING).phase() == DuelService.FIGHT, 100);
		context.waitTicks(DuelService.BREATH + 4);
		check(context.computeOnClient(mc -> !BladeBind.is(mc.player) && !BindClient.holdsCamera()), "the fight begins with nothing held");
		return context.computeOnClient(mc -> mc.options.getCameraType());
	}

	/** Their blade caught by the fight's own foe, stood where the edges cross. */
	private static void caught(final ClientGameTestContext context) {
		onServer(context, server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			RustApostle apostle = foe(server, player);
			Vec3 before = player.position().add(Vec3.directionFromRotation(0.0F, player.getYRot()).scale(BladeBind.GAP));
			apostle.snapTo(before.x, player.getY(), before.z, player.getYRot() + 180.0F, 0.0F);
			apostle.rest(600);
			check(BladeBind.engage(player, apostle, BladeBind.Terms.SPAR, KEYS), "the fight's own foe catches their blade");
			apostle.perform(ApostleMove.BIND_HOLD);
			return null;
		});
		context.waitTicks(2);
		onServer(context, server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			check(BladeBind.holds(player, foe(server, player)), "and holds it");
			return null;
		});
	}

	private static void free(final ClientGameTestContext context, final CameraType own, final String when) {
		onServer(context, server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			check(!BladeBind.is(player) && player.getAttributeValue(Attributes.MOVEMENT_SPEED) > 0.0, when + ": nothing holds them and they can walk");
			return null;
		});
		check(context.computeOnClient(mc -> !BindClient.holdsCamera()), when + ": the holding keeps no eye");
		check(context.computeOnClient(mc -> mc.options.getCameraType()) == own || context.computeOnClient(mc -> DuelCutscene.current() != null), when + ": the eye is the one they had");
	}

	private static void closeWorld(final ClientGameTestContext context) {
		net.minecraft.client.server.IntegratedServer previous = context.computeOnClient(Minecraft::getSingleplayerServer);
		context.runOnClient(mc -> {
			if (mc.level != null) {
				mc.level.disconnect(ClientLevel.DEFAULT_QUIT_MESSAGE);
				mc.disconnectWithSavingScreen();
			}
		});
		context.waitFor(mc -> mc.level == null && (previous == null || !previous.getRunningThread().isAlive()), 2400);
		context.setScreen(TitleScreen::new);
	}

	private static RustApostle foe(final MinecraftServer server, final ServerPlayer player) {
		return (RustApostle) ((ServerLevel) player.level()).getEntity(DuelService.state(player).foe());
	}

	private static <T> T onServer(final ClientGameTestContext context, final java.util.function.Function<MinecraftServer, T> task) {
		MinecraftServer server = context.computeOnClient(Minecraft::getSingleplayerServer);
		java.util.concurrent.CompletableFuture<T> done = server.submit(() -> task.apply(server));
		context.waitFor(mc -> done.isDone(), 400);
		return done.join();
	}

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError(what);
		}
		System.out.println("[mistinn duel bind] ok: " + what.split(":")[0]);
	}
}
