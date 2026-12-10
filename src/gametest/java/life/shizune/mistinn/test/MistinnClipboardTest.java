package life.shizune.mistinn.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;

/**
 * Copying a long text no longer takes the game down (MC-313113): half a million characters, past what LWJGL's thread
 * stack holds, go onto the clipboard and come back whole. Whatever was on the clipboard before is put back after.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnClipboardTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		context.runOnClient(client -> {
			String before = client.keyboardHandler.getClipboard();
			String text = "霧".repeat(500_000);
			try {
				client.keyboardHandler.setClipboard(text);
				String back = client.keyboardHandler.getClipboard();
				if (!text.equals(back)) {
					throw new AssertionError("failed: a long copy comes back whole, got " + back.length() + " characters");
				}
				System.out.println("[mistinn clipboard] ok: half a million characters copied and read back");
			} finally {
				client.keyboardHandler.setClipboard(before);
			}
		});
	}
}
