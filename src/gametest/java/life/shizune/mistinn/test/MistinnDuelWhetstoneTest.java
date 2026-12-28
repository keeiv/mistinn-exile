package life.shizune.mistinn.test;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import java.util.function.Function;
import life.shizune.mistinn.client.duel.DuelClient;
import life.shizune.mistinn.client.duel.DuelCutscene;
import life.shizune.mistinn.client.duel.DuelSelectScreen;
import life.shizune.mistinn.client.edge.SharpenPose;
import life.shizune.mistinn.client.edge.SharpenScreen;
import life.shizune.mistinn.client.grid.QuickWheel;
import life.shizune.mistinn.duel.Duel;
import life.shizune.mistinn.duel.DuelKit;
import life.shizune.mistinn.duel.DuelLoadout;
import life.shizune.mistinn.duel.DuelService;
import life.shizune.mistinn.edge.Edge;
import life.shizune.mistinn.edge.WhetstoneItem;
import life.shizune.mistinn.grid.Area;
import life.shizune.mistinn.grid.QuickUse;
import life.shizune.mistinn.registry.MistinnComponents;
import life.shizune.mistinn.registry.MistinnItems;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * A blade gone blunt in the middle of a head-on fight: the whetstone is picked on the quick-use wheel out of the rig, the
 * weapon chosen, and the hunter is up again with it as sharp as it was, without once opening the pack to look for the stone.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnDuelWhetstoneTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		context.waitTicks(100);
		context.runOnClient(DuelClient::createWorld);
		context.waitFor(mc -> mc.player != null && mc.level != null, 2400);
		DuelBoard.list(context);
		String missed = onServer(context, server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			StringBuilder out = new StringBuilder();
			for (net.minecraft.world.item.Item rig : DuelLoadout.options(DuelLoadout.Slot.RIG)) {
				DuelLoadout.accept(player, told(DuelLoadout.Slot.RIG, DuelLoadout.id(rig)));
				QuickUse.Spot stone = stone(player);
				System.out.println("[mistinn duel whetstone] " + DuelLoadout.id(rig) + ": " + (stone == null ? "out of reach" : stone));
				if (stone == null) {
					out.append(rig).append("; ");
				}
			}
			DuelLoadout.accept(player, List.of());
			return out.toString();
		});
		check(missed.isEmpty(), "the wheel reaches the stone whichever rig is worn; not in " + missed);
		intoTheFight(context);
		onServer(context, server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			QuickUse.Spot stone = stone(player);
			check(stone != null && stone.area() == Area.RIG, "the stone is in the rig when the fight begins: " + stone);
			// everything but the hunter holds still, so that nothing breaks the work off
			server.tickRateManager().setFrozen(true);
			ItemStack blade = player.getInventory().getItem(DuelKit.BLADE_SLOT);
			// the last blow it had in it, which says where the stone is
			blade.set(MistinnComponents.EDGE_LOST, Edge.most(blade) - 1);
			Edge.landed(player, blade, 2, false);
			check(Edge.left(blade) == 0, "the blade is blunt: " + Edge.left(blade));
			return null;
		});
		context.waitTicks(10);
		context.takeScreenshot("mistinn-duel-whetstone-told");
		context.getInput().holdKey(InputConstants.KEY_R);
		context.waitTicks(3);
		check(context.computeOnClient(mc -> QuickWheel.open()), "the wheel opens in the fight");
		context.runOnClient(mc -> {
			List<QuickUse.Spot> spots = QuickUse.spots(mc.player);
			for (int i = 0; i < spots.size(); i++) {
				if (QuickUse.at(mc.player, spots.get(i)).is(MistinnItems.WHETSTONE)) {
					double angle = i * Math.PI * 2.0 / spots.size();
					QuickWheel.mouse(Math.sin(angle) * 200.0, -Math.cos(angle) * 200.0);
				}
			}
		});
		context.waitTicks(3);
		context.takeScreenshot("mistinn-duel-whetstone-wheel");
		context.getInput().releaseKey(InputConstants.KEY_R);
		context.waitTicks(4);
		check(context.computeOnClient(mc -> mc.gui.screen() instanceof SharpenScreen), "letting go asks which weapon: " + context.computeOnClient(mc -> String.valueOf(mc.gui.screen())));
		context.takeScreenshot("mistinn-duel-whetstone-choose");
		double[] at = context.computeOnClient(mc -> {
			double[] spot = ((SharpenScreen) mc.gui.screen()).firstLit();
			double scale = mc.getWindow().getGuiScale();
			return new double[] {spot[0] * scale, spot[1] * scale};
		});
		context.getInput().setCursorPos(at[0], at[1]);
		context.waitTicks(2);
		context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTicks(12);
		check(context.computeOnClient(mc -> SharpenPose.sitting()), "the hunter sits down to it");
		context.takeScreenshot("mistinn-duel-whetstone-work");
		context.waitTicks(WhetstoneItem.TICKS);
		onServer(context, server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			ItemStack blade = player.getInventory().getItem(DuelKit.BLADE_SLOT);
			check(Edge.lost(blade) == 0, "and the blade is sharp again: " + Edge.lost(blade));
			check(QuickUse.at(player, stone(player)).getDamageValue() == 1, "for one use of the stone");
			check(DuelService.state(player).phase() == DuelService.FIGHT, "with the fight still on");
			server.tickRateManager().setFrozen(false);
			return null;
		});
		System.out.println("[mistinn duel whetstone] picked on the wheel, sat down with, sharp again");
		closeWorld(context);
	}

	/** Where the wheel reaches a whetstone, or null. */
	private static QuickUse.@org.jspecify.annotations.Nullable Spot stone(final ServerPlayer player) {
		return QuickUse.spots(player).stream().filter(spot -> QuickUse.at(player, spot).is(MistinnItems.WHETSTONE)).findFirst().orElse(null);
	}

	/** Every place as the kit has it, but one. */
	private static List<String> told(final DuelLoadout.Slot slot, final String pick) {
		return java.util.Arrays.stream(DuelLoadout.Slot.values()).map(each -> each == slot ? pick : DuelLoadout.STANDARD).toList();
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

	private static <T> T onServer(final ClientGameTestContext context, final Function<MinecraftServer, T> action) {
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
			throw new AssertionError("[mistinn duel whetstone] " + what);
		}
	}
}
