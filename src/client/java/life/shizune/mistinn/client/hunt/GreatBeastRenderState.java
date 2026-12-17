package life.shizune.mistinn.client.hunt;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/** What a great beast's model needs to pose it: its move and how long it has gone on, its broken parts, its moods. */
public class GreatBeastRenderState extends LivingEntityRenderState {
	/** The move under way, as its kind numbers them (0 is none), and its age in ticks. */
	public int move;
	public float moveAge;
	/** Which of its parts are broken, by the part's place in its kind's list. */
	public boolean[] broken = new boolean[8];
	public boolean angry;
	public boolean sleeping;
	public boolean limping;
	/** Mistbitten: drawn darker. */
	public boolean mistbitten;
	/**
	 * Staged by an opening: its whole body reared back (degrees, nose up) and leant over (its right side down), about a
	 * point on the ground this far forward of its middle, in blocks.
	 */
	public float stagePitch;
	public float stageRoll;
	public float stagePivot;
}
