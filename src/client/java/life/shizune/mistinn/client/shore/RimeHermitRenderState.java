package life.shizune.mistinn.client.shore;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/** What the rime hermit's model needs to pose it: how far it has come up out of the ground, and its claw's strike. */
public class RimeHermitRenderState extends LivingEntityRenderState {
	/** How far it has come up out of the ground: 0 dug in, 1 up. */
	public float up;
	/** How far through a strike its great claw is: 0 at rest. */
	public float strike;
}
