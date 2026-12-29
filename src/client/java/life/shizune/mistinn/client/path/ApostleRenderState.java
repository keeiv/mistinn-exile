package life.shizune.mistinn.client.path;

import life.shizune.mistinn.client.anim.Clip;
import life.shizune.mistinn.path.ApostleMove;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;

/**
 * 3412．鏽錨使徒 as drawn: the player's shape and the looker's skin (not a player's state: the game would hand that to
 * the player's own renderer), posed by their choreography. Between moves the stance of the branch in
 * hand ({@code anim/apostle/ready_<branch>}) holds the arms, torso and weapon, breathing; a move
 * ({@code anim/apostle/<move>}) is laid over it, taking over each track it has (a step need only move the legs and
 * the body; a string of blows moves everything) and handing back at its ends, so no move starts or stops with a jump.
 * Worked out once per frame here, for the model, the held weapon and the body's root alike.
 */
public class ApostleRenderState extends HumanoidRenderState {
	/** Whose skin they wear: the looker's own. */
	public PlayerSkin skin = DefaultPlayerSkin.getDefaultSkin();
	/** The weapon's tracks, as a hunter's own blows have them ({@code third_person.*}). */
	public static final String[] ARMS = {"arm_x", "arm_y", "arm_z", "other_x", "other_y", "other_z", "body_y", "body_x", "front_leg", "back_leg", "item_x", "grip",
		"item_roll"};
	/** Where the weapon's turn and the grip sit among {@link #ARMS}. */
	public static final int ITEM = 10;
	public static final int GRIP = 11;
	/** The weapon turned about its own length, so a cut leads with the edge rather than the flat. */
	public static final int ROLL = 12;
	/** The rest of the body ({@code limbs.*}). */
	public static final String[] LIMBS = {"head_x", "head_y", "body_z", "right_leg_z", "left_leg_z", "head_z", "right_leg_y", "left_leg_y", "arm_dx", "arm_dy",
		"arm_dz"};
	/** Where the weapon arm's shoulder gives, in pixels: a hand that goes to its hip for a long hilt takes the shoulder with it. */
	public static final int SHOULDER = 8;
	/** The scabbard ({@code sheath.*}): brought round for the hand, laid across for a long blade, how far the blade is down it, and whether it is home. */
	public static final String[] SHEATH = {"ready", "across", "within", "home"};
	public static final int WITHIN = 2;
	public static final int HOME = 3;
	/** The whole body ({@code root.*}). */
	public static final String[] ROOT = {"x", "y", "z", "yaw", "roll", "pitch"};

	/** Where the clips are read from; the reel may point it at another take to compare. */
	public static String folder = "apostle/";

	/** The move, or null between moves. */
	public @Nullable ApostleMove move;
	/** Ticks into the move, with the frame's part tick. */
	public float moveTicks;
	/** The branch in hand. */
	public @Nullable WeaponStyle style;
	/** Whether the blade is out yet: before it, they walk up carrying it low. */
	public boolean drawn = true;
	/** How many bugs are home in the case at their hip; -1 when they carry none. */
	public int bugs = -1;
	/** Whether anything poses them (a stance or a move). */
	public boolean posed;
	public boolean twoHanded;
	public final float[] arms = new float[ARMS.length];
	public final float[] limbs = new float[LIMBS.length];
	public final float[] root = new float[ROOT.length];
	public final float[] sheath = new float[SHEATH.length];
	/** The scabbard at their hip, as it is worn in this frame; null when they wear none. */
	public life.shizune.mistinn.client.flow.ScabbardShape.@Nullable Worn scabbard;
	public float pivot = 0.9F;
	/** Whether they stand on a hunter they have brought down: what they do there has its own take ({@code <move>_on}). */
	public boolean over;
	/** How much of each part is felt, 0 to 1, by the part's place among the body's parts ({@link ApostleWounds}). */
	public final float[] wounds = new float[6];
	/** Whether a hunter they knocked over lies near them: what they do, they do with their eyes and their point down at that one. */
	public boolean beside;
	/** Whether the move plants the feet itself: nothing of a walk is laid under it. */
	public boolean planted;
	/** A take drawn in the move's place at its own point (0 to 1), when what they do depends on another: null, and the move's own is. */
	public @Nullable Clip take;
	public float takeAt;
	/** The take they are coming out of, where in it they were, and how far what is drawn now has taken over from it (0 to 1). */
	public @Nullable Clip before;
	public float beforeAt;
	public float carried = 1.0F;
	/** The lines of silk running from them, and where the hand that holds the last of them is held out to: a direction of the body's own, and how far (0 to 1). */
	public java.util.List<ApostleLine.Silk> silk = java.util.List.of();
	public final org.joml.Vector3f reach = new org.joml.Vector3f();
	public float reaching;
	/** Whether they are still coming out of a move that was cut off ({@link ApostleCarry}). */
	public boolean carrying;

	/** A take by its name, or the long sword's own way of doing the same thing when that is in hand and there is one. */
	private @Nullable Clip own(final String name) {
		Clip theirs = this.style == WeaponStyle.DRAW ? Clip.find(folder + name + "_" + this.style.id) : null;
		return theirs != null ? theirs : Clip.find(folder + name);
	}

	/** How they stand between moves, with what they have in hand; null for the way anybody stands. */
	protected @Nullable Clip stance() {
		return this.style == null ? null : this.drawn ? Clip.find(folder + "ready_" + this.style.id) : this.own("carry");
	}

	/** What they are doing, and nothing else of it than which it is; null between moves. */
	protected @Nullable Enum<?> doing() {
		return this.move;
	}

	/** The take of what they are doing. */
	protected @Nullable Clip doingIt() {
		return this.move == null ? null : this.own(this.move.id);
	}

	/** How long it takes in all, in ticks. */
	protected float lasts() {
		return this.move == null ? 1.0F : this.move.length;
	}

	/** Whether where they are in it is told by somebody else's body, and nothing is to be brought over into it or out of it. */
	protected boolean told() {
		return this.move != null && (this.move.binds() || this.move.floors());
	}

	/** How much of their wounds is seen in what they do now. */
	protected float shows() {
		return this.move == null ? 1.0F : this.move.treats() ? 0.0F : ApostleWounds.IN_A_MOVE;
	}

	/** Whether the long sword is out of sight in its scabbard: put away, or left there for another arm. */
	public boolean home() {
		return this.style != WeaponStyle.DRAW || this.sheath[HOME] >= 0.5F;
	}

	/** Works the pose out: the stance, breathing, with the move over it. */
	public void pose() {
		Clip stance = this.stance();
		Clip clip = this.take != null ? this.take : this.doingIt();
		if (clip != null && this.take == null && this.move != null && (this.over || this.beside)) {
			Clip there = Clip.find(folder + this.move.id + (this.over ? "_on" : "_by"));
			clip = there != null ? there : clip;
		}
		this.planted = clip != null && clip.flag("planted");
		this.posed = stance != null || clip != null;
		java.util.Arrays.fill(this.root, 0.0F);
		java.util.Arrays.fill(this.sheath, 0.0F);
		if (!this.posed) {
			return;
		}
		float breath = 0.0F;
		if (stance != null) {
			float length = stance.number("length", 60.0F);
			breath = this.ageInTicks % length / length;
		}
		float p = clip == null ? 0.0F : this.take != null ? this.takeAt : Mth.clamp(this.moveTicks / this.lasts(), 0.0F, 1.0F);
		if (clip != null && this.before != null && this.carried < 1.0F) {
			// out of one take into another: both worked out whole, and the one let go of as the other takes hold
			this.lay(stance, breath, this.before, this.beforeAt);
			float[] arm = this.arms.clone();
			float[] limb = this.limbs.clone();
			float[] whole = this.root.clone();
			float turned = this.pivot;
			java.util.Arrays.fill(this.root, 0.0F);
			this.lay(stance, breath, clip, p);
			for (int i = 0; i < ARMS.length; i++) {
				this.arms[i] = Mth.lerp(this.carried, arm[i], this.arms[i]);
			}
			for (int i = 0; i < LIMBS.length; i++) {
				this.limbs[i] = Mth.lerp(this.carried, limb[i], this.limbs[i]);
			}
			for (int i = 0; i < ROOT.length; i++) {
				this.root[i] = Mth.lerp(this.carried, whole[i], this.root[i]);
			}
			this.pivot = Mth.lerp(this.carried, turned, this.pivot);
		} else {
			this.lay(stance, breath, clip, p);
		}
		ApostleWounds.lay(this);
	}

	/** One take laid over the stance, whole. */
	private void lay(final @Nullable Clip stance, final float breath, final @Nullable Clip clip, final float p) {
		// a move done with its own branch owns the whole pose from first to last; a move done with whatever is in
		// hand (a step, a flick) takes over from the stance and hands back to it, over the ticks it names when it names them
		float w = clip == null ? 0.0F : clip.flag("own") ? 1.0F : clip.number("blend_in", 0.0F) > 0.0F ? clip.owns(this.moveTicks, true) : clip.weight(p);
		for (int i = 0; i < ARMS.length; i++) {
			this.arms[i] = blend(stance, breath, clip, p, w, "third_person." + ARMS[i]);
		}
		// the weapon's turn in the hand: a move's own branch sets it outright (blended, a twirl would unwind); a move
		// done with whatever is in hand either holds it its own way, taken over and handed back with the rest of
		// the pose, or turns it by whole turns from where the stance holds it
		if (clip != null && clip.has("third_person.item_x")) {
			this.arms[ITEM] = Mth.lerp(clip.flag("own") ? 1.0F : w, this.arms[ITEM], clip.at("third_person.item_x", p));
		} else if (clip != null && clip.has("third_person.item_dx")) {
			this.arms[ITEM] += clip.at("third_person.item_dx", p);
		}
		if (clip != null && clip.has("third_person.item_roll")) {
			this.arms[ROLL] = clip.at("third_person.item_roll", p);
		}
		for (int i = 0; i < LIMBS.length; i++) {
			this.limbs[i] = blend(stance, breath, clip, p, w, "limbs." + LIMBS[i]);
		}
		for (int i = 0; i < SHEATH.length; i++) {
			this.sheath[i] = blend(stance, breath, clip, p, w, "sheath." + SHEATH[i]);
		}
		if (clip != null) {
			for (int i = 0; i < ROOT.length; i++) {
				this.root[i] = clip.at("root." + ROOT[i], p);
			}
			this.pivot = clip.number("pivot", 0.9F);
		}
		// a stance sinks onto its spread legs; a move's height is told from there, so the feet stay on the ground between the two
		if (stance != null && stance.has("root.y")) {
			this.root[1] += stance.at("root.y", breath);
		}
		// how many hands are on it: the move's say when it has one ("hands"), else the stance's
		boolean stanceTwo = stance != null && stance.flag("two_handed");
		float hands = clip == null ? 0.0F : clip.number("hands", 0.0F);
		this.twoHanded = hands > 0.0F ? hands >= 2.0F : stanceTwo;
		// the other hand stays on the grip unless a clip lets it off
		float held = stance != null && stance.has("third_person.grip") ? stance.at("third_person.grip", breath) : 1.0F;
		this.arms[GRIP] = clip != null && clip.has("third_person.grip") ? Mth.lerp(w, held, clip.at("third_person.grip", p)) : held;
	}

	private static float blend(final @Nullable Clip stance, final float breath, final @Nullable Clip clip, final float p, final float w, final String track) {
		float base = stance == null ? 0.0F : stance.at(track, breath);
		if (clip == null || !clip.has(track)) {
			return base;
		}
		return Mth.lerp(w, base, clip.at(track, p));
	}

	public float arm(final String track) {
		for (int i = 0; i < ARMS.length; i++) {
			if (ARMS[i].equals(track)) {
				return this.arms[i];
			}
		}
		throw new IllegalArgumentException(track);
	}
}
