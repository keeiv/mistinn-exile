package life.shizune.mistinn.client.mixin;

import life.shizune.mistinn.client.letter.SeventhTitle;
import life.shizune.mistinn.trial.Trial;
import life.shizune.mistinn.trial.TrialTab;
import net.minecraft.advancements.AdvancementNode;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.advancements.AdvancementWidget;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The last of the hardest challenges asks for all the others, so every row of them runs into it, as they all run out of
 * the first: the game itself draws a line only from the one it hangs on ({@link SeventhTitle} has its frame).
 */
@Mixin(AdvancementWidget.class)
public abstract class TrialLinesMixin {
	/** From one row, or one column, to the next, as the game lays them out. */
	private static final int ROW = 27;
	private static final int COLUMN = 28;
	private static final int BLACK = 0xFF000000;
	private static final int WHITE = 0xFFFFFFFF;

	@Shadow
	@Final
	private AdvancementNode advancementNode;
	@Shadow
	@Final
	private int x;
	@Shadow
	@Final
	private int y;

	@Inject(method = "extractConnectivity", at = @At("HEAD"), cancellable = true)
	private void mistinn$allIntoTheLast(final GuiGraphicsExtractor g, final int xo, final int yo, final boolean background, final CallbackInfo info) {
		if (!this.advancementNode.holder().id().getPath().endsWith("/" + Trial.MELLOW_WISH.advancement())) {
			return;
		}
		info.cancel();
		int from = xo + this.x - COLUMN + 13;
		int trunk = from + 17;
		int to = xo + this.x + 13;
		int middle = yo + this.y + 13;
		int top = yo + 13;
		int bottom = top + (TrialTab.DOWN - 1) * ROW;
		// all the black first, so that no line's edge lies over another line
		for (int row = 0; row < TrialTab.DOWN; row++) {
			int at = top + row * ROW;
			if (background) {
				g.fill(from, at - 1, trunk + 2, at + 2, BLACK);
			} else {
				g.fill(from, at, trunk + 1, at + 1, WHITE);
			}
		}
		if (background) {
			g.fill(trunk - 1, top - 1, trunk + 2, bottom + 2, BLACK);
			g.fill(trunk - 1, middle - 1, to, middle + 2, BLACK);
		} else {
			g.fill(trunk, top, trunk + 1, bottom + 1, WHITE);
			g.fill(trunk, middle, to, middle + 1, WHITE);
		}
	}
}
