package life.shizune.mistinn.client.living;

import net.minecraft.client.renderer.entity.state.EntityRenderState;
import org.jspecify.annotations.Nullable;

/** A hide laid over its bones for one frame. */
public final class BodyRenderState extends EntityRenderState {
	public @Nullable Skin skin;
	public BodyRenderer.Laid laid = BodyRenderer.Laid.NONE;
	/** The picture on it, and the picture of what shines on it, if anything does. */
	public String paint = "";
	public @Nullable String glow;
	public long groups;
	public float scale = 1.0F;
	public float shade;
	/** What its paint is toned down by; none of it in the world. */
	public int tone = -1;
}
