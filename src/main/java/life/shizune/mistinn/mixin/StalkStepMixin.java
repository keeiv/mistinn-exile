package life.shizune.mistinn.mixin;

import life.shizune.mistinn.gear.NightVision;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A hunter in the night-vision goggles' stalking mode makes no sound underfoot, for themselves or anyone near. */
@Mixin(Entity.class)
public abstract class StalkStepMixin {
	@Inject(method = "walkingStepSound", at = @At("HEAD"), cancellable = true)
	private void mistinn$quietSteps(final BlockPos pos, final BlockState state, final CallbackInfo ci) {
		if ((Object) this instanceof Player player && NightVision.stalking(player)) {
			ci.cancel();
		}
	}
}
