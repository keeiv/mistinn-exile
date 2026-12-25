package life.shizune.mistinn.client.still;

import life.shizune.mistinn.client.ledger.Ledger;
import life.shizune.mistinn.client.ledger.LedgerClient;
import life.shizune.mistinn.registry.MistinnSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Back where they stood, whole. The interface goes to where it belongs, and 3412 asks, or does not need to. */
final class ReturnPart extends StillPart {
	private static final int LENGTH = 214;
	private static final int SEES = 30;

	private final String asks;

	ReturnPart() {
		Ledger ledger = LedgerClient.ledger();
		this.asks = ledger.kindStory() ? "hand.kind" : ledger.cruelStory() ? "hand.cruel" : "hand";
	}

	@Override
	int length() {
		return LENGTH;
	}

	@Override
	boolean pauses() {
		return false;
	}

	/** Theirs again as soon as they can see. */
	@Override
	boolean holds(final int t) {
		return t < SEES;
	}

	@Override
	boolean bare() {
		return StillHud.gathered > 0.0F;
	}

	@Override
	void begin(final Minecraft mc) {
		StillWorld.clear(mc);
		if (mc.player != null) {
			StillHud.take(mc.player);
		}
		StillHud.gathered = 1.0F;
		StillClient.sound(MistinnSounds.STILL_BREATH, 0.8F, 1.0F);
	}

	@Override
	void end(final Minecraft mc) {
		StillAfter.leave(mc);
	}

	@Override
	void tick(final Minecraft mc, final int t) {
		StillInput.taken();
		StillHud.gathered = 1.0F - Track.part(t, SEES, 90);
	}

	@Override
	void over(final GuiGraphicsExtractor g, final float t) {
		if (StillHud.gathered > 0.0F) {
			StillHud.draw(g, t - (int) t);
		}
		StillText.line(g, this.asks, t, 112, LENGTH);
		StillText.dark(g, 1.0F - Track.part(t, 4, SEES));
	}
}
