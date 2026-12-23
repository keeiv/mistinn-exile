package life.shizune.mistinn.test;

import life.shizune.mistinn.client.TitleFit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.network.chat.Component;

/** Words across the middle of the screen: a short title is as large as the game draws it, and a long one is drawn small enough to be read whole. */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnTitleFitTest implements FabricClientGameTest {
	private static final String LONG = "The fog has come up over the shore, and the bell is ringing for whoever is still out on the road tonight";

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			context.runOnClient(mc -> {
				int room = mc.getWindow().getGuiScaledWidth();
				check(TitleFit.scale(Component.literal("Fog"), 4.0F, room) == 4.0F, "a short title is left as it is");
				check(TitleFit.scale(null, 2.0F, room) == 2.0F, "and so is none at all");
				float fit = TitleFit.scale(Component.literal(LONG), 2.0F, room);
				check(fit < 2.0F && fit * mc.font.width(LONG) <= room, "a long one keeps inside the screen: " + fit);
				mc.gui.hud.setTimes(0, 100, 0);
				mc.gui.hud.setSubtitle(Component.literal(LONG));
				mc.gui.hud.setTitle(Component.translatable("title.mistinn.dust_storm"));
			});
			context.waitTicks(5);
			context.takeScreenshot("title-fit");
		}
	}

	private static void check(final boolean condition, final String message) {
		if (!condition) {
			throw new AssertionError(message);
		}
	}
}
