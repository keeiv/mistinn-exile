package life.shizune.mistinn.mixin;

import java.util.List;
import life.shizune.mistinn.registry.MistinnItems;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.FilteredText;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A hunter may still have the book open on their screen when it becomes a letter. What they write then goes on the letter
 * as it would have in the book; signing it does the same, and does not turn the letter into a signed book.
 */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class LetterSignMixin {
	@Shadow
	public ServerPlayer player;

	@Shadow
	private void updateBookContents(final List<FilteredText> contents, final int slot) {
	}

	@Inject(method = "signBook", at = @At("HEAD"), cancellable = true)
	private void mistinn$staysALetter(final FilteredText title, final List<FilteredText> contents, final int slot, final CallbackInfo ci) {
		if (this.player.getInventory().getItem(slot).is(MistinnItems.HUNTER_LETTER)) {
			this.updateBookContents(contents, slot);
			ci.cancel();
		}
	}
}
