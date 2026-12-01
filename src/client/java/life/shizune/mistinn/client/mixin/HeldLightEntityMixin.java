package life.shizune.mistinn.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import life.shizune.mistinn.client.light.HeldLight;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * A creature standing in carried light ({@link HeldLight}) is lit by it: a hunter's lantern shows what comes at them,
 * and their own hands and what they hold. Creatures read their light apart from the ground, here.
 */
@Mixin(EntityRenderer.class)
public abstract class HeldLightEntityMixin {
	@ModifyReturnValue(method = "getBlockLightLevel", at = @At("RETURN"))
	private int mistinn$carried(final int light, final Entity entity, final BlockPos pos) {
		return Math.max(light, HeldLight.at(pos));
	}
}
