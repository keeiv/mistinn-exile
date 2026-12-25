package life.shizune.mistinn.test.mixin;

import net.minecraft.client.gui.screens.advancements.AdvancementTab;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Where a tab of the achievements has been scrolled to. */
@Mixin(AdvancementTab.class)
public interface AdvancementTabAccessor {
	@Accessor("scrollX")
	double mistinn$scrollX();

	@Accessor("scrollY")
	double mistinn$scrollY();
}
