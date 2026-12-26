package life.shizune.mistinn.client.mixin;

import java.util.List;
import java.util.Map;
import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** What a part of a model is made of, for a leg that is to bend at the knee. */
@Mixin(ModelPart.class)
public interface ModelPartAccessor {
	@Accessor("cubes")
	List<ModelPart.Cube> mistinn$cubes();

	@Accessor("children")
	Map<String, ModelPart> mistinn$children();
}
