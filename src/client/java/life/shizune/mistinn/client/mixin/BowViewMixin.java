package life.shizune.mistinn.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import life.shizune.mistinn.client.bow.BowSight;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The view draws in with a hunting bow as it does with the game's own, by how far the bow really is drawn. */
@Mixin(AbstractClientPlayer.class)
public abstract class BowViewMixin {
	@ModifyReturnValue(method = "getFieldOfViewModifier", at = @At("RETURN"))
	private float mistinn$drawIn(final float modifier, final boolean firstPerson, final float effectScale) {
		return modifier * Mth.lerp(effectScale, 1.0F, BowSight.view((AbstractClientPlayer) (Object) this));
	}
}
