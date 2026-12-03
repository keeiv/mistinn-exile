package life.shizune.mistinn.client.deep;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/** What the salt mimic's model needs to pose it: how far it has risen out of hiding, and its bite. */
public class SaltMimicRenderState extends LivingEntityRenderState {
	/** How far it has risen: 0 lying hidden, 1 up and hunting. */
	public float risen;
	/** How far through a bite its jaw is: 0 at rest. */
	public float bite;
}
