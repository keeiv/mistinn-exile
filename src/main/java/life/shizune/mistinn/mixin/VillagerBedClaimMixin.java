package life.shizune.mistinn.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.ai.behavior.VillagerGoalPackages;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A villager choosing a bed takes only a block that can be slept in, whatever a data pack puts in the tag (MC-313474); see {@link VillagerBedPoiMixin}. */
@Mixin(VillagerGoalPackages.class)
public abstract class VillagerBedClaimMixin {
	@WrapOperation(method = "validateBedPoi", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;is(Lnet/minecraft/tags/TagKey;)Z"))
	private static boolean mistinn$onlyBeds(final BlockState state, final TagKey<Block> tag, final Operation<Boolean> original) {
		return original.call(state, tag) && state.hasProperty(BlockStateProperties.OCCUPIED);
	}
}
