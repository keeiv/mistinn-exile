package life.shizune.mistinn.client.still;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import org.joml.Matrix3x2fStack;

/** What is laid over the picture beside the interface: lines, the dark, and a picture that fills it. */
final class StillText {
	private static final int LINE = 11;
	private static final int BONE = 0xE8E0D0;

	private StillText() {
	}

	/** A line said between two ticks, coming up and going down, over the figure at the bottom. */
	static void line(final GuiGraphicsExtractor g, final String key, final float t, final float from, final float to) {
		float seen = Math.min(Track.part(t, from, from + 8), 1.0F - Track.part(t, to - 8, to));
		if (seen > 0.02F) {
			draw(g, Component.translatable("message.mistinn.still." + key), g.guiHeight() * 0.62F, seen);
		}
	}

	static void draw(final GuiGraphicsExtractor g, final Component text, final float y, final float seen) {
		Font font = Minecraft.getInstance().font;
		List<FormattedCharSequence> lines = font.split(text, Math.min(320, g.guiWidth() - 40));
		int at = Math.round(y) - lines.size() * LINE;
		for (FormattedCharSequence each : lines) {
			g.text(font, each, (g.guiWidth() - font.width(each)) / 2, at, (int) (Math.max(0.05F, seen) * 255.0F) << 24 | BONE);
			at += LINE;
		}
	}

	static void dark(final GuiGraphicsExtractor g, final float share) {
		if (share > 0.0F) {
			g.fill(0, 0, g.guiWidth(), g.guiHeight(), (int) (Math.min(1.0F, share) * 255.0F) << 24);
		}
	}

	/** A picture over the whole screen, cut at its edges and not stretched, a little larger than need be so that it can be shaken. */
	static void fill(final GuiGraphicsExtractor g, final Identifier picture, final int width, final int height, final float larger, final float x, final float y) {
		float scale = Math.max(g.guiWidth() / (float) width, g.guiHeight() / (float) height) * larger;
		Matrix3x2fStack pose = g.pose();
		pose.pushMatrix();
		pose.translate(g.guiWidth() / 2.0F + x, g.guiHeight() / 2.0F + y);
		pose.scale(scale, scale);
		g.blit(RenderPipelines.GUI_TEXTURED, picture, -width / 2, -height / 2, 0.0F, 0.0F, width, height, width, height);
		pose.popMatrix();
	}
}
