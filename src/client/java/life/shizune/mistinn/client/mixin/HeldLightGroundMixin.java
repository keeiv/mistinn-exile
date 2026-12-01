package life.shizune.mistinn.client.mixin;

import life.shizune.mistinn.client.light.HeldLight;
import net.minecraft.core.BlockPos;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.BlockAndLightGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The ground is lit by carried light ({@link HeldLight}) as by its own: wherever a block's light is read for drawing,
 * the brighter of the two is given. Every way the ground is drawn reads it here, the game's own and a faster renderer's
 * alike, so there is one place to add it. A server's own world is left alone; only the ground on the screen is lit.
 */
@Mixin(LightCoordsUtil.class)
public abstract class HeldLightGroundMixin {
	@Inject(method = "getLightCoords(Lnet/minecraft/util/LightCoordsUtil$BrightnessGetter;Lnet/minecraft/world/level/BlockAndLightGetter;"
		+ "Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;)I", at = @At("RETURN"), cancellable = true)
	private static void mistinn$carried(final LightCoordsUtil.BrightnessGetter brightness, final BlockAndLightGetter level, final BlockState state,
		final BlockPos pos, final CallbackInfoReturnable<Integer> cir) {
		int carried = HeldLight.at(pos);
		if (carried <= 0 || level instanceof Level world && !world.isClientSide()) {
			return;
		}
		int coords = cir.getReturnValueI();
		if (carried > LightCoordsUtil.block(coords)) {
			cir.setReturnValue(LightCoordsUtil.withBlock(coords, carried));
		}
	}
}
