package life.shizune.mistinn.test.mixin;

import net.minecraft.client.gui.screens.advancements.AdvancementTab;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The tab of the achievements that is open. */
@Mixin(AdvancementsScreen.class)
public interface AdvancementsScreenAccessor {
	@Accessor("selectedTab")
	AdvancementTab mistinn$selectedTab();
}
