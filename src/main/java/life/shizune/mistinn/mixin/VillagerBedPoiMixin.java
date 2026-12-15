package life.shizune.mistinn.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.ai.behavior.ValidateNearbyPoi;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * A villager going over the places it remembers asks of each whether it is a bed someone sleeps in, and read whether it
 * was taken off anything the villagers-can-sleep-on-bed tag holds (MC-313474). A data pack that put a job site such as
 * a composter in that tag crashed the world as soon as a villager took the composter for its work; a block that cannot
 * be slept in is now no bed to it. {@link VillagerBedClaimMixin} and {@link VillagerBedSleepMixin} mend the same read
 * where a villager chooses a bed and lies down in it.
 */
@Mixin(ValidateNearbyPoi.class)
public abstract class VillagerBedPoiMixin {
	@WrapOperation(method = "bedIsOccupied", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;is(Lnet/minecraft/tags/TagKey;)Z"))
	private static boolean mistinn$onlyBeds(final BlockState state, final TagKey<Block> tag, final Operation<Boolean> original) {
		return original.call(state, tag) && state.hasProperty(BlockStateProperties.OCCUPIED);
	}
}
