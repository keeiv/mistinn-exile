package life.shizune.mistinn.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.ai.behavior.SleepInBed;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A villager lies down only on a block that can be slept in, whatever a data pack puts in the tag (MC-313474); see {@link VillagerBedPoiMixin}. */
@Mixin(SleepInBed.class)
public abstract class VillagerBedSleepMixin {
	@WrapOperation(method = "checkExtraStartConditions", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;is(Lnet/minecraft/tags/TagKey;)Z"))
	private boolean mistinn$onlyBeds(final BlockState state, final TagKey<Block> tag, final Operation<Boolean> original) {
		return original.call(state, tag) && state.hasProperty(BlockStateProperties.OCCUPIED);
	}
}
