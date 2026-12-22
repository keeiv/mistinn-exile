package life.shizune.mistinn.test;

import com.mojang.blaze3d.platform.InputConstants;
import life.shizune.mistinn.client.duel.DuelClient;
import life.shizune.mistinn.client.duel.DuelCutscene;
import life.shizune.mistinn.client.duel.DuelSelectScreen;
import life.shizune.mistinn.duel.Duel;
import life.shizune.mistinn.duel.DuelArena;
import life.shizune.mistinn.duel.DuelKit;
import life.shizune.mistinn.duel.DuelService;
import life.shizune.mistinn.grid.GridService;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.skytow.Skytow;
import life.shizune.mistinn.skytow.SkytowService;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * 曳空 in a head-on fight: the case is on the hunter's belt with both bugs home at the start of every fight, whatever
 * the last one spent; a pull there is a pull like any other; and none of the old places lets a line carry them over its edge.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnDuelTowTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		context.waitTicks(100);
		context.runOnClient(DuelClient::createWorld);
		context.waitFor(mc -> mc.player != null && mc.level != null, 2400);
		DuelBoard.list(context);
		onServer(context, server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			for (Duel duel : new Duel[] {Duel.SNUFFER, Duel.SUNKEN_BELL, Duel.RUST_WHEEL, Duel.RUST_APOSTLE}) {
				railed(player.level(), player, duel);
			}
			return null;
		});
		intoTheFight(context);
		onServer(context, server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			check(GridService.get(player).belt().is(MistinnItems.SKYTOW_CASE), "the case is on the belt");
			check(Skytow.of(player).ready() == SkytowService.BUGS, "with every bug home: " + Skytow.of(player));
			return null;
		});
		context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
		context.waitTicks(10);
		context.takeScreenshot("mistinn-duel-tow-case");
		context.runOnClient(mc -> {
			mc.options.setCameraType(CameraType.FIRST_PERSON);
			// up and away from the other, so the pull has room
			mc.player.setYRot(0.0F);
			mc.player.setXRot(-20.0F);
		});
		Vec3 from = context.computeOnClient(mc -> mc.player.position());
		context.getInput().pressKey(InputConstants.KEY_C);
		context.waitTicks(8);
		Vec3 to = context.computeOnClient(mc -> mc.player.position());
		check(to.distanceTo(from) > 3.0, "the line pulls the hunter in a fight as anywhere: " + from + " to " + to);
		onServer(context, server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			check(Skytow.of(player).ready() == SkytowService.BUGS - 1, "and spends a bug: " + Skytow.of(player));
			DuelKit.equip(player);
			check(Skytow.of(player).ready() == SkytowService.BUGS && !SkytowService.towed(player), "laid out again, both are home: " + Skytow.of(player));
			return null;
		});
		System.out.println("[mistinn duel tow] the case, a pull and the rails all hold");
		closeWorld(context);
	}

	/** From the middle of the place, at the heights a pull takes a hunter to, there is no way out in any of thirty-two directions. */
	private static void railed(final ServerLevel level, final ServerPlayer player, final Duel duel) {
		DuelArena.build(level, duel);
		DuelArena.turn(level, duel);
		Vec3 middle = Vec3.atBottomCenterOf(duel.origin);
		for (double up : new double[] {6.5, 8.5, 14.5, 20.5}) {
			for (int i = 0; i < 32; i++) {
				double a = i * Math.PI / 16.0;
				Vec3 way = new Vec3(Math.cos(a), 0.0, Math.sin(a));
				HitResult hit = level.clip(new ClipContext(middle.add(way.scale(3.0)).add(0.0, up, 0.0), middle.add(way.scale(24.0)).add(0.0, up, 0.0),
					ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
				check(hit.getType() == HitResult.Type.BLOCK, duel.id + " is open " + up + " up, at " + BlockPos.containing(hit.getLocation()).toShortString());
			}
		}
	}

	private static void intoTheFight(final ClientGameTestContext context) {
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
		context.waitTicks(3);
	}

	private static <T> T onServer(final ClientGameTestContext context, final java.util.function.Function<MinecraftServer, T> action) {
		MinecraftServer server = context.computeOnClient(Minecraft::getSingleplayerServer);
		java.util.concurrent.CompletableFuture<T> done = server.submit(() -> action.apply(server));
		context.waitFor(mc -> done.isDone(), 1200);
		return done.join();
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

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError("[mistinn duel tow] " + what);
		}
	}
}
