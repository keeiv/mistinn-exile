package life.shizune.mistinn.test.mixin;

import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.state.gui.GuiTextRenderState;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** What is said, and where, in a line of words about to be drawn. */
@Mixin(GuiTextRenderState.class)
public interface TextSpillAccessor {
	@Accessor("font")
	Font mistinn$font();

	@Accessor("text")
	FormattedCharSequence mistinn$text();

	@Accessor("x")
	int mistinn$x();

	@Accessor("y")
	int mistinn$y();

	@Accessor("color")
	int mistinn$color();
}
