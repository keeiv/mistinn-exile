package life.shizune.mistinn.mixin;

import net.minecraft.world.level.chunk.storage.EntityStorage;
import net.minecraft.world.level.chunk.storage.SimpleRegionStorage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The region files entity sections go to, to know when a death's writes have landed. */
@Mixin(EntityStorage.class)
public interface EntityStorageAccessor {
	@Accessor("simpleRegionStorage")
	SimpleRegionStorage mistinn$regions();
}
