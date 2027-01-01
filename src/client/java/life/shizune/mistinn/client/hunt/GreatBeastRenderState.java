package life.shizune.mistinn.client.hunt;

import life.shizune.mistinn.client.duel.DuelStage;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.jspecify.annotations.Nullable;

/** What a great beast's model needs to pose it: its move and how long it has gone on, its broken parts, its moods. */
public class GreatBeastRenderState extends LivingEntityRenderState {
	/** The move under way, as its kind numbers them (0 is none), and its age in ticks. */
	public int move;
	public float moveAge;
	/** Which of its parts are broken, by the part's place in its kind's list. */
	public boolean[] broken = new boolean[8];
	public boolean angry;
	public boolean sleeping;
	/** How far gone it is on the way there or back, from 0 awake to 1 asleep. */
	public float drowse;
	/** How deep in the ground it is, 1 for as deep as it goes, and how many ticks it has been struggling to get out. */
	public float sunk;
	public float struggle;
	/** How far reared up against something it is climbing, in degrees, and how far back of its middle its hind feet are, in blocks. */
	public float reared;
	public float hind;
	/** How far gone it is with being tired, 0 to 1, and how many breaths into it. */
	public float weary;
	public float breath;
	/** At a meal: its head is down in it, and the breaths are bites. */
	public boolean feeds;
	/** Paralysed, or with a storm run through it: it shakes where it stands. */
	public boolean locked;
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

	/** Extra joint angles authored for the entrance. Absent tracks, including list portraits, contribute zero. */
	public DuelStage.@Nullable Pose entrance;

	float joint(final String channel) {
		return this.entrance == null ? 0.0F : this.entrance.clip().rad(channel, this.entrance.p());
	}
}
