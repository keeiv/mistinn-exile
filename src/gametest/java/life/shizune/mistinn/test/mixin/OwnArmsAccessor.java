package life.shizune.mistinn.test.mixin;

import life.shizune.mistinn.client.view.OwnArms;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** What the hand pass last found each hand doing, for the swing record to read. */
@Mixin(OwnArms.class)
public interface OwnArmsAccessor {
	@Accessor("HOLD")
	static OwnArms.Hold[] mistinn$hold() {
		throw new AssertionError();
	}
}
