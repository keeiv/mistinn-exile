package life.shizune.mistinn.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import life.shizune.mistinn.client.trial.BoonClient;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** What a crouching hunter can hear is drawn in outline ({@link BoonClient#hears}). */
@Mixin(Minecraft.class)
public abstract class HeardOutlineMixin {
	@ModifyReturnValue(method = "shouldEntityAppearGlowing", at = @At("RETURN"))
	private boolean mistinn$heard(final boolean glows, final Entity entity) {
		return glows || BoonClient.hears(entity);
	}
}
