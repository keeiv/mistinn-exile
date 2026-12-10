package life.shizune.mistinn.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.entity.PersistentEntitySectionManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** A level's entity sections, so a death can have them written down with the players. */
@Mixin(ServerLevel.class)
public interface ServerLevelEntitiesAccessor {
	@Accessor("entityManager")
	PersistentEntitySectionManager<Entity> mistinn$entities();
}
