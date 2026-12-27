package life.shizune.mistinn.client.wendrake;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/** What a wendrake looks like this frame: how its body is, what coat it has, and what it wears. */
public class WendrakeRenderState extends LivingEntityRenderState {
	/** How its body is, by the counts in {@link WendrakeMotion}. */
	public float[] body = new float[WendrakeMotion.ALL];
	public int coat;
	public boolean saddled;
	/** Someone has the reins in hand. */
	public boolean reined;
	/** It is flat to a wall and seen from its rider's own eyes, which are where its neck is. */
	public boolean within;
}
