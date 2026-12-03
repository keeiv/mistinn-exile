package life.shizune.mistinn.client.wild;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/** What the mire leech's model needs to pose it: whether it lies sunk in the mud, and whether it holds on to a hunter. */
public class MireLeechRenderState extends LivingEntityRenderState {
	/** Lying still in the mire, only its ridged back showing. */
	public boolean sunk;
	/** Fastened on a hunter's leg, drinking. */
	public boolean holding;
	/** How far to lift it, standing in the mire, to the mud's face. */
	public float lift;
}
