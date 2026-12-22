package life.shizune.mistinn.mixin;

import life.shizune.mistinn.bell.RestService;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** An anchor that is already the hunter's does nothing when used again: after a bell it takes them back. */
@Mixin(RespawnAnchorBlock.class)
public abstract class AnchorAgainMixin {
	@Inject(method = "useWithoutItem", at = @At("RETURN"))
	private void mistinn$anchorAgain(final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult hit,
		final CallbackInfoReturnable<InteractionResult> cir) {
		if (player instanceof ServerPlayer hunter && state.getValue(RespawnAnchorBlock.CHARGE) > 0) {
			RestService.anchor(hunter, pos);
		}
	}
}
