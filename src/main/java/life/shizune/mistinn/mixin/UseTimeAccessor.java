package life.shizune.mistinn.mixin;

import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** How long what is in use has left to be used: a bow comes further back in a step ({@link life.shizune.mistinn.weapon.bow.BowStep}). */
@Mixin(LivingEntity.class)
public interface UseTimeAccessor {
	@Accessor("useItemRemaining")
	void mistinn$useItemRemaining(int ticks);
}
