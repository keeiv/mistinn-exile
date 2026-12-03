package life.shizune.mistinn.client.wild;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/** What the chalk scorpion's model needs to pose it: whether it is on a wall, how near it is to letting go, and its blows. */
public class ChalkScorpionRenderState extends LivingEntityRenderState {
	/** On a pillar's side, belly to the chalk. */
	public boolean clinging;
	/** Going up the wall now. */
	public boolean climbing;
	/** How far along the grit has trickled before it drops, 0 to 1. */
	public float warned;
	/** How far along a pincer blow is, 0 to 1 (0 when none). */
	public float pinch;
	/** How far along the sting is, 0 to 1 (0 when none). */
	public float sting;
	/** Whether its pale plates glow now: under the night sky. */
	public boolean glowing;
}
