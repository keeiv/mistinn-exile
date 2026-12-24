package life.shizune.mistinn.mixin;

import java.util.List;
import life.shizune.mistinn.work.WorksPostBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Nothing drops from a standing work, however it is broken: its stake puts it up again whole, wherever it is next set down. */
@Mixin(BlockBehaviour.class)
public abstract class WorkDropsMixin {
	@Inject(method = "getDrops", at = @At("HEAD"), cancellable = true)
	private void mistinn$noneOfAWork(final BlockState state, final LootParams.Builder params, final CallbackInfoReturnable<List<ItemStack>> cir) {
		Vec3 at = params.getOptionalParameter(LootContextParams.ORIGIN);
		if (at != null && WorksPostBlockEntity.of(params.getLevel(), BlockPos.containing(at), state) != null) {
			cir.setReturnValue(List.of());
		}
	}
}
