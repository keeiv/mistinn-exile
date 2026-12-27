package life.shizune.mistinn.client.shore;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/** What the mist heron's model needs to pose it: how far it has opened its wings to fly off. */
public class MistHeronRenderState extends LivingEntityRenderState {
	/** 0 on its feet, wings folded; 1 in the air, wings spread. */
	public float flying;
	/** After a crab, 0 to 1 each: creeping up with its neck low, the neck drawn back, the stab, and its beak up to swallow. */
	public float stalk;
	public float drawn;
	public float stab;
	public float swallow;
}
