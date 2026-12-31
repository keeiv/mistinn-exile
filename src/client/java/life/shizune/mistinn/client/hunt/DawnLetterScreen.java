package life.shizune.mistinn.client.hunt;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

/**
 * The answer to the other letter, written on paper the colour of the night it speaks of. Nothing hands it to anybody yet, and
 * whoever comes to read it all the same has nobody to say yes to.
 */
public final class DawnLetterScreen extends LetterScreen {
	public DawnLetterScreen(final @Nullable Screen before) {
		super("dawnmane", new Paper(0xFF101B33, 0xFFD6DFE8, 0xFF1D2A45, 0xFF1F4F93, 0xFFB3914C), before);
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
	protected boolean open() {
		return false;
	}

	@Override
	protected void accept() {
	}
}
