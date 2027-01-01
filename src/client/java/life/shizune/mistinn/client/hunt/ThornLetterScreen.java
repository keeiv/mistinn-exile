package life.shizune.mistinn.client.hunt;

import life.shizune.mistinn.hunt.Departure;
import life.shizune.mistinn.hunt.Letter;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;

/** The folded page inside the ledger. The sender left a drawing where their signature should be. */
public final class ThornLetterScreen extends LetterScreen {
	private final BlockPos at;

	public ThornLetterScreen(final Screen ledger, final BlockPos at) {
		super("thorncrown", new Paper(0xFF331F27, 0xFFE4CFA9, 0xFF352331, 0xFF85272C, 0xFFAE825F), ledger);
		this.at = at;
	}

	@Override
	protected String art() {
		return "thorn_letter";
	}

	@Override
	protected void accept() {
		ClientPlayNetworking.send(new Departure.AskPayload(this.at, Letter.THORNCROWN.kind(), 0, false));
	}
}
