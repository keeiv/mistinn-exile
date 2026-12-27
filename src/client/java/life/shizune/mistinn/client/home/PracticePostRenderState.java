package life.shizune.mistinn.client.home;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/** What the post's picture is made from: how far it leans, and the line it leans along, in the model's own space. */
public class PracticePostRenderState extends LivingEntityRenderState {
	public float leanX;
	public float leanZ;
}
