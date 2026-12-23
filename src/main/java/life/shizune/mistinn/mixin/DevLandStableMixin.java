package life.shizune.mistinn.mixin;

import life.shizune.mistinn.dev.DevGround;
import life.shizune.mistinn.dev.DevWorld;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.WorldDimensions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The developer world's lands are the mod's own and not an experiment: no warning as it is made, nor each time it is opened. */
@Mixin(WorldDimensions.class)
public abstract class DevLandStableMixin {
	@Inject(method = "isVanillaLike", at = @At("HEAD"), cancellable = true)
	private static void mistinn$ourLand(final ResourceKey<LevelStem> key, final LevelStem stem, final CallbackInfoReturnable<Boolean> cir) {
		if (stem.generator() instanceof DevGround || key.identifier().equals(DevWorld.WILDS.identifier())) {
			cir.setReturnValue(true);
		}
	}
}
