package life.shizune.mistinn.client.rift;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/** What the rift herald's model needs to pose it: what it is casting and how far into it, and its blow. */
public class RiftHeraldRenderState extends LivingEntityRenderState {
	/** How far its hand is out to drag a hunter in, 0 to 1. */
	public float drag;
	/** How far its hands are up to call the rift down, 0 to 1. */
	public float mark;
	/** How far through a blow, 0 to 1. */
	public float attack;
}
