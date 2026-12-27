package life.shizune.mistinn.client.shore;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/** What the salt crab's model needs to pose it. */
public class SaltCrabRenderState extends LivingEntityRenderState {
	/** 0 out on the sand, 1 dug in with only its eyes showing. */
	public float buried;
	/** 0 standing with its face forward, 1 turned side on to the way it runs. */
	public float sideways;
	/** Which side it goes with, and what sets it apart from the others. */
	public float side;
	public float own;
}
