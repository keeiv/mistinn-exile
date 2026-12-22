package life.shizune.mistinn.test;

import java.util.List;
import life.shizune.mistinn.client.multiplayer.HostRoomScreen;
import life.shizune.mistinn.client.title.HardshipScreen;
import life.shizune.mistinn.hardship.Hardship;
import life.shizune.mistinn.story.WorldMode;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Difficulty;

/**
 * A world's hardship changed while it is played, through the pause menu as its host would: Rust Anchor left after being
 * asked twice, never to be taken up again, easy and normal swapped freely, and the epic's own left alone.
 */
public final class MistinnChangeHardshipTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		String before = context.computeOnClient(mc -> mc.options.languageCode);
		speak(context, "zh_tw");
		Hardship.choose(Hardship.RUST_ANCHOR);
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			open(context, Hardship.RUST_ANCHOR);
			check(context.computeOnClient(mc -> ((HardshipScreen) mc.gui.screen()).lit(Hardship.RUST_ANCHOR)), "the world's own hardship is lit");
			context.waitTicks(10);
			context.takeScreenshot("change-hardship");
			pick(context, Hardship.EASY);
			context.waitForScreen(ConfirmScreen.class);
			context.takeScreenshot("change-hardship-leave");
			context.clickScreenButton(context.computeOnClient(mc -> CommonComponents.GUI_NO.getString()));
			context.waitForScreen(HostRoomScreen.class);
			check(world.getServer().computeOnServer(Hardship::of) == Hardship.RUST_ANCHOR, "refused, nothing changes");

			press(context, Hardship.RUST_ANCHOR);
			pick(context, Hardship.EASY);
			context.waitForScreen(ConfirmScreen.class);
			context.clickScreenButton(context.computeOnClient(mc -> CommonComponents.GUI_YES.getString()));
			context.waitForScreen(HostRoomScreen.class);
			context.waitTicks(5);
			context.takeScreenshot("change-hardship-room");
			check(world.getServer().computeOnServer(Hardship::of) == Hardship.EASY, "agreed, the world is an easy one");
			check(world.getServer().computeOnServer(server -> server.getWorldData().getDifficulty()) == Difficulty.EASY, "and plays on easy");
			check(world.getServer().computeOnServer(Hardship::open).equals(List.of(Hardship.EASY, Hardship.NORMAL)), "Rust Anchor is not offered again");
			check(!world.getServer().computeOnServer(server -> Hardship.change(server, Hardship.RUST_ANCHOR)), "nor taken up by asking");

			press(context, Hardship.EASY);
			pick(context, Hardship.NORMAL);
			context.waitForScreen(HostRoomScreen.class);
			context.waitTicks(5);
			check(world.getServer().computeOnServer(Hardship::of) == Hardship.NORMAL, "easy to normal at once, unasked");
			context.setScreen(() -> null);
			context.waitTicks(5);
			check(context.computeOnClient(mc -> Hardship.of(mc.player)) == Hardship.NORMAL, "and the hunter's own game knows");

			world.getServer().runOnServer(server -> server.overworld().setAttached(WorldMode.ATTACHMENT, WorldMode.EPIC));
			check(world.getServer().computeOnServer(Hardship::open).isEmpty(), "the epic keeps its own");
		} finally {
			speak(context, before);
		}
	}

	/** Screenshots in Traditional Chinese, as players see it; the test after gets its own language back. */
	private static void speak(final ClientGameTestContext context, final String code) {
		if (context.computeOnClient(mc -> mc.options.languageCode.equals(code))) {
			return;
		}
		boolean[] reloaded = {false};
		context.runOnClient(mc -> {
			mc.options.languageCode = code;
			mc.getLanguageManager().setSelected(code);
			mc.reloadResourcePacks().thenRun(() -> reloaded[0] = true);
		});
		context.waitFor(mc -> reloaded[0], 1200);
	}

	/** Pause, the host's page, and the hardship button on it. */
	private static void open(final ClientGameTestContext context, final Hardship now) {
		context.setScreen(() -> new PauseScreen(true));
		context.clickScreenButton(context.computeOnClient(mc -> Component.translatable("room.mistinn.menu").getString()));
		context.waitForScreen(HostRoomScreen.class);
		press(context, now);
	}

	private static void press(final ClientGameTestContext context, final Hardship now) {
		context.clickScreenButton(context.computeOnClient(mc ->
			Component.translatable("hardship.mistinn.button", Component.translatable("hardship.mistinn." + now.id)).getString()));
		context.waitForScreen(HardshipScreen.class);
	}

	private static void pick(final ClientGameTestContext context, final Hardship to) {
		context.runOnClient(mc -> ((HardshipScreen) mc.gui.screen()).pick(to));
	}

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError("failed: " + what);
		}
		System.out.println("[mistinn change hardship] ok: " + what);
	}
}
