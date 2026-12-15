package life.shizune.mistinn.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.levelgen.feature.stateproviders.RandomizedIntStateProvider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * A randomized-int block state provider named by a data pack finds its number property on the block only when it is
 * first used, and so never learned the numbers that property can take (MC-313484). A sampled number the block cannot
 * take, an age of twelve on wheat say, crashed the game; the block is now left as the provider under it gave it.
 */
@Mixin(RandomizedIntStateProvider.class)
public abstract class RandomizedIntRangeMixin {
	@WrapOperation(method = "getState", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/level/block/state/BlockState;setValue(Lnet/minecraft/world/level/block/state/properties/Property;Ljava/lang/Comparable;)Ljava/lang/Object;"))
	private Object mistinn$onlyWhatTheBlockTakes(final BlockState state, final Property<?> property, final Comparable<?> value, final Operation<Object> original) {
		return property.getPossibleValues().contains(value) ? original.call(state, property, value) : state;
	}
}
