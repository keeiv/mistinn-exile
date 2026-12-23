package life.shizune.mistinn.test.mixin;

import java.util.List;
import net.minecraft.client.gui.screens.advancements.AdvancementWidget;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The rows an achievement's description was wrapped into. */
@Mixin(AdvancementWidget.class)
public interface AdvancementWidgetAccessor {
	@Accessor("description")
	List<FormattedCharSequence> mistinn$description();
}
