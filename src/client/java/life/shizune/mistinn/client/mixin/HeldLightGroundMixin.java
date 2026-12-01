package life.shizune.mistinn.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import life.shizune.mistinn.client.light.HeldLight;
import net.minecraft.core.BlockPos;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.BlockAndLightGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The ground is lit by carried light ({@link HeldLight}) as by its own: wherever a block's light is read for drawing,
 * the brighter of the two is given. Every way the ground is drawn reads it here, the game's own and a faster renderer's
 * alike, so there is one place to add it. It is read for every block of every section built, so it makes nothing on
 * the way. A server's own world is left alone; only the ground on the screen is lit.
 */
@Mixin(LightCoordsUtil.class)
public abstract class HeldLightGroundMixin {
	@ModifyReturnValue(method = "getLightCoords(Lnet/minecraft/util/LightCoordsUtil$BrightnessGetter;Lnet/minecraft/world/level/BlockAndLightGetter;"
		+ "Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;)I", at = @At("RETURN"))
	private static int mistinn$carried(final int coords, final LightCoordsUtil.BrightnessGetter brightness, final BlockAndLightGetter level,
		final BlockState state, final BlockPos pos) {
		int carried = HeldLight.at(pos);
		if (carried <= LightCoordsUtil.block(coords) || level instanceof Level world && !world.isClientSide()) {
			return coords;
		}
		return LightCoordsUtil.withBlock(coords, carried);
	}
}
