package life.shizune.mistinn.mixin;

import net.minecraft.world.entity.monster.illager.SpellcasterIllager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** How long a caster's arms stay up. */
@Mixin(SpellcasterIllager.class)
public interface SpellcasterCastAccessor {
	@Accessor("spellCastingTickCount")
	void mistinn$setCasting(int ticks);
}
