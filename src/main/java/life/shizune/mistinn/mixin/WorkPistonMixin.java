package life.shizune.mistinn.mixin;

import life.shizune.mistinn.work.WorksPostBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** No piston moves a block of a standing work. */
@Mixin(PistonBaseBlock.class)
public abstract class WorkPistonMixin {
	@Inject(method = "isPushable", at = @At("HEAD"), cancellable = true)
	private static void mistinn$workHolds(final BlockState state, final Level level, final BlockPos pos, final Direction direction, final boolean destroys, final Direction facing,
		final CallbackInfoReturnable<Boolean> cir) {
		if (!state.isAir() && WorksPostBlockEntity.of(level, pos, state) != null) {
			cir.setReturnValue(false);
		}
	}
}
