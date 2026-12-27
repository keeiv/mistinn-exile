package life.shizune.mistinn.client.shore;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/** What the mist finch's model needs to pose it. */
public class MistFinchRenderState extends LivingEntityRenderState {
	/** 0 sitting with its wings folded, 1 in the air. */
	public float flying;
	/** How steeply it climbs or drops, in blocks a tick. */
	public float climb;
	/** Set apart from the others of its flock, so that no two beat together. */
	public float own;
}
