package life.shizune.mistinn.client.hunt;

import life.shizune.mistinn.hunt.Departure;
import life.shizune.mistinn.hunt.Letter;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;

/** The last of the letters, folded into the ledger behind the other two, on paper the colour of the morning it speaks of. */
public final class RougeLetterScreen extends LetterScreen {
	private final BlockPos at;

	public RougeLetterScreen(final Screen ledger, final BlockPos at) {
		super("rougeveil", new Paper(0xFF3B2233, 0xFFF3E6E1, 0xFF3B2233, 0xFFA32A35, 0xFFB98A4A), ledger);
		this.at = at;
	}

	@Override
	protected String art() {
		return "rouge_letter";
	}

	@Override
	protected void accept() {
		ClientPlayNetworking.send(new Departure.AskPayload(this.at, Letter.ROUGEVEIL.kind(), 0, false));
	}
}
