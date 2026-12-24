package life.shizune.mistinn.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import life.shizune.mistinn.hunt.HuntTitle;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A hunter's title stands before their name, over their head and wherever they are named. */
@Mixin(Player.class)
public abstract class PlayerTitleMixin {
	@ModifyReturnValue(method = "getDisplayName", at = @At("RETURN"))
	private Component mistinn$titled(final Component name) {
		return HuntTitle.named((Player) (Object) this, name);
	}
}
