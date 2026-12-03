package life.shizune.mistinn.client.wild;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/** What the chalk tortoise's model needs to pose it: how far it has drawn into its shell. */
public class ChalkTortoiseRenderState extends LivingEntityRenderState {
	/** 0 out and about, 1 drawn all the way in. */
	public float tuck;
}
