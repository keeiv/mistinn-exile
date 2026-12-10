package life.shizune.mistinn.mixin;

import net.minecraft.world.level.entity.EntityPersistentStorage;
import net.minecraft.world.level.entity.PersistentEntitySectionManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The storage entity sections are written to, to know when the save after a death has landed. */
@Mixin(PersistentEntitySectionManager.class)
public interface PersistentEntitySectionManagerAccessor {
	@Accessor("permanentStorage")
	EntityPersistentStorage<?> mistinn$storage();
}
