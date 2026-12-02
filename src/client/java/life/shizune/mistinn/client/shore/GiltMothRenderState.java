package life.shizune.mistinn.client.shore;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/** What the gilt moth's model needs to pose it: how hard its wings beat, and its own offset so a swarm does not beat in step. */
public class GiltMothRenderState extends LivingEntityRenderState {
	/** How hard its wings beat: 0.6 drifting, 1 drawn to a light. */
	public float beat;
	/** Its own offset, so a swarm does not beat in step. */
	public float seed;
}
