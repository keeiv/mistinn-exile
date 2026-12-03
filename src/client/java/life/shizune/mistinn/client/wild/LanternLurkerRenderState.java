package life.shizune.mistinn.client.wild;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/** What the lantern lurker's model needs to pose it: how far its jaw hangs open. */
public class LanternLurkerRenderState extends LivingEntityRenderState {
	/** 0 shut, 1 gaping. */
	public float jaw;
}
