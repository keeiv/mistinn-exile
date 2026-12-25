package life.shizune.mistinn.client.mixin;

import life.shizune.mistinn.client.letter.SeventhTitle;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** What the server tells everyone in the chat: {@link SeventhTitle}. */
@Mixin(ChatComponent.class)
public abstract class SeventhTitleChatMixin {
	@ModifyVariable(method = "addServerSystemMessage", at = @At("HEAD"), argsOnly = true)
	private Component mistinn$seventh(final Component message) {
		return SeventhTitle.in(message);
	}
}
