package life.shizune.mistinn.client.hunt;

import life.shizune.mistinn.hunt.Departure;
import life.shizune.mistinn.hunt.Letter;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

/** The answer to the other letter, folded into the ledger behind it, on paper the colour of the night it speaks of. */
public final class DawnLetterScreen extends LetterScreen {
	private final BlockPos at;

	public DawnLetterScreen(final Screen ledger, final BlockPos at) {
		super("dawnmane", new Paper(0xFF101B33, 0xFFD6DFE8, 0xFF1D2A45, 0xFF1F4F93, 0xFFB3914C), ledger);
		this.at = at;
	}

	@Override
	protected String art() {
		return "dawn_letter";
	}

	@Override
	protected @Nullable Component gloss() {
		Component said = Component.translatable("gui.mistinn.dawnmane.gloss");
		return said.getString().equals(this.title.getString()) ? null : said;
	}

	@Override
	protected void accept() {
		ClientPlayNetworking.send(new Departure.AskPayload(this.at, Letter.DAWNMANE.kind(), 0, false));
	}
}
