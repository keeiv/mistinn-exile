package life.shizune.mistinn.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CreakingHeartBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * A creaking heart asks whether the blocks either side of it are pale oak logs lying its way, and reads the lie of
 * anything the pale oak logs tag holds (MC-313342). A data pack that put a block with no lie in that tag, stone say,
 * crashed the game the moment a heart was set beside one; such a block now counts as no log at all.
 */
@Mixin(CreakingHeartBlock.class)
public abstract class CreakingHeartLogsMixin {
	@WrapOperation(method = "hasRequiredLogs", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;is(Lnet/minecraft/tags/TagKey;)Z"))
	private static boolean mistinn$onlyLogsThatLie(final BlockState state, final TagKey<Block> tag, final Operation<Boolean> original) {
		return original.call(state, tag) && state.hasProperty(CreakingHeartBlock.AXIS);
	}
}
