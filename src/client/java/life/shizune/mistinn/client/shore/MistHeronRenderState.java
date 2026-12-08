package life.shizune.mistinn.client.shore;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/** What the mist heron's model needs to pose it: how far it has opened its wings to fly off. */
public class MistHeronRenderState extends LivingEntityRenderState {
	/** 0 on its feet, wings folded; 1 in the air, wings spread. */
	public float flying;
}
