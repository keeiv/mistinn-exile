package life.shizune.mistinn.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SpeleothemBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Pointed dripstone and icicles look at their neighbours to know how thick to grow and which way they point, and took
 * anything the speleothems tag holds for one of their own, reading its point and thickness (MC-313449). A data pack that
 * put stone in that tag crashed the game as soon as one was set against it; a block shaped like no speleothem is now
 * none, whatever the tag says.
 */
@Mixin(SpeleothemBlock.class)
public abstract class SpeleothemTagMixin {
	@WrapOperation(method = {"isSpeleothemWithDirection", "isTip"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;is(Lnet/minecraft/tags/TagKey;)Z"))
	private static boolean mistinn$onlyShapedLikeOne(final BlockState state, final TagKey<Block> tag, final Operation<Boolean> original) {
		return original.call(state, tag) && state.hasProperty(SpeleothemBlock.TIP_DIRECTION) && state.hasProperty(SpeleothemBlock.THICKNESS);
	}
}
