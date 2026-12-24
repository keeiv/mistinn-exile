package life.shizune.mistinn.client.anim;

import com.mojang.blaze3d.vertex.PoseStack;
import life.shizune.mistinn.client.combat.ParryClient;
import life.shizune.mistinn.client.duel.DuelDraw;
import life.shizune.mistinn.client.duel.DuelStage;
import life.shizune.mistinn.client.enemy.ExecutionView;
import life.shizune.mistinn.client.medical.TreatmentClient;
import life.shizune.mistinn.client.move.RollClient;
import life.shizune.mistinn.client.view.OwnBody;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * 一擊: one frame of a hunter's blow, light or heavy, as the whole body makes it. The clips are written a tick at a time:
 * the feet and the hips go first, the torso after them and the hand last, and the feet stay where they stand while
 * everything above them turns. {@code tick} is how far into the clip the blow is; {@code from} is the pose it set out from,
 * let go of as {@code taken} goes from 0 to 1, so a blow struck out of the last one's follow-through runs on from it.
 *
 * <p>Seen from outside, a blow is held at its end and brought home slowly. Through the hunter's own eyes it is not: the
 * clip's hold is left out ({@code own_from} to {@code own_to}), and the weapon is back by the end of the swing.
 */
public record Blow(Clip clip, float tick, @Nullable Clip from, float fromTick, float taken, float in, boolean out, float tremble, int side) {
	/** The light swing this body is in, for the renderer; a heavy blow has {@link HeavyClient#KEY}. */
	public static final RenderStateDataKey<Blow> KEY = RenderStateDataKey.create(() -> "Mistinn swing");
	private static final float D = Mth.DEG_TO_RAD;
	/** The legs step with a blow standing still, and walk when walking: past this pace the step is gone. */
	private static final float WALKING = 0.4F;

	/** The blow this body is drawn in, or null: whatever else has the whole body has it before a blow does. */
	public static @Nullable Blow of(final HumanoidRenderState state) {
		if (state.getData(DuelStage.KEY) != null) {
			// staged: the opening's own draw, and no other blow
			return state.getData(DuelDraw.KEY);
		}
		if (state.getData(RollClient.KEY) != null || state.getData(ExecutionView.KEY) != null || state.getData(TreatmentClient.KEY) != null) {
			return null;
		}
		HeavyClient.Pose heavy = state.getData(HeavyClient.KEY);
		if (heavy != null) {
			return HeavyClient.blow(heavy, state.mainArm == net.minecraft.world.entity.HumanoidArm.RIGHT ? 1 : -1);
		}
		Blow swing = state.swimAmount > 0.0F || state.isFallFlying ? null : state.getData(KEY);
		ParryClient.Pose guard = guard(state);
		if (guard == null) {
			return swing;
		}
		return own(state) ? null : ParryClient.blow(guard, state);
	}

	/** The guard this body has up, or null: a swing struck since it was raised has taken its place. */
	public static ParryClient.@Nullable Pose guard(final HumanoidRenderState state) {
		ParryClient.Pose guard = state.getData(ParryClient.KEY);
		Blow swing = state.getData(KEY);
		return guard != null && swing != null && swing.tick < guard.tick() ? null : guard;
	}

	/** Whether this body is the one behind the viewer's own eyes: it does not lean, step or turn, or it would come up into them. */
	private static boolean own(final HumanoidRenderState state) {
		return Boolean.TRUE.equals(state.getData(OwnBody.KEY));
	}

	/** How much of the feet's and the hips' part is played: none on the move, crouching, riding or swimming, nor by a creature. */
	private float planted(final HumanoidRenderState state) {
		boolean busy = state.isCrouching || state.isPassenger || state.swimAmount > 0.0F || state.isFallFlying;
		if (busy || this.clip.flag("upper") || !(state instanceof AvatarRenderState) || own(state)) {
			return 0.0F;
		}
		float walks = Mth.clamp(state.walkAnimationSpeed / WALKING, 0.0F, 1.0F);
		// a move that travels has its own steps in it, up to where the hunter may walk out of it
		float strides = this.clip.number("strides", 0.0F);
		return 1.0F - walks * (strides <= 0.0F ? 1.0F : smooth((this.tick - strides) / 3.0F));
	}

	private static float length(final Clip clip) {
		return Math.max(1.0F, clip.number("length", 1.0F));
	}

	/** Where in the clip a blow is through the hunter's own eyes, in ticks: past the cut, straight to bringing it home. */
	static float quick(final Clip clip, final float tick) {
		float leaves = clip.number("own_from", -1.0F);
		if (leaves < 0.0F || tick <= leaves) {
			return tick;
		}
		float back = clip.number("own_to", leaves);
		float home = Math.max(leaves + 0.5F, clip.number("own_end", leaves + 1.0F));
		return Mth.lerp(Math.min(1.0F, (tick - leaves) / (home - leaves)), back, length(clip));
	}

	/**
	 * A cut crosses the hunter's own view in a flick: the ticks the weapon is in view of ({@code cut0_in} to
	 * {@code cut0_out}) are drawn together about the cut's own by {@code cut0_snap}, and what is out of view takes the
	 * time that is left. The cut falls on its tick either way.
	 */
	private static float snapped(final Clip clip, final float tick) {
		float leaves = clip.number("own_from", length(clip));
		float real = 0.0F;
		float played = 0.0F;
		for (int cut = 0; clip.number("cut" + cut + "_snap", 0.0F) > 0.0F && tick < leaves; cut++) {
			float at = clip.number("cut" + cut + "_at", 0.0F);
			float snap = clip.number("cut" + cut + "_snap", 1.0F);
			float in = clip.number("cut" + cut + "_in", at);
			float out = clip.number("cut" + cut + "_out", at);
			float enters = Mth.lerp(snap, at, in);
			float gone = Mth.lerp(snap, at, out);
			if (tick < enters) {
				return Mth.map(tick, real, enters, played, in);
			}
			if (tick < gone) {
				return Mth.map(tick, enters, gone, in, out);
			}
			real = gone;
			played = out;
		}
		return tick >= leaves || real >= leaves ? tick : Mth.map(tick, real, leaves, played, leaves);
	}

	private static float share(final Clip clip, final float tick, final boolean own) {
		return (own ? quick(clip, snapped(clip, tick)) : tick) / length(clip);
	}

	/** A turn or a lean of the body: a move that goes right round has one of its own for the hunter's own view, which does not go round with it. */
	private float body(final String track, final boolean own) {
		float to = body(this.clip, track, share(this.clip, this.tick, own), own);
		return this.from == null || this.taken >= 1.0F ? to : Mth.rotLerp(this.taken, body(this.from, track, share(this.from, this.fromTick, own), own), to);
	}

	private static float body(final Clip clip, final String track, final float p, final boolean own) {
		return clip.at((own && clip.has("own." + track) ? "own." : "third_person.") + track, p);
	}

	/** How far the scabbard at the hip is brought round before the hunter for the hand to reach its mouth, 0 to 1. */
	public float scabbard() {
		return Mth.clamp(this.at("sheath.ready", false) * this.in, 0.0F, 1.0F);
	}

	private float at(final String track, final boolean own) {
		float to = this.clip.at(track, share(this.clip, this.tick, own));
		return this.from == null || this.taken >= 1.0F ? to : Mth.lerp(this.taken, this.from.at(track, share(this.from, this.fromTick, own)), to);
	}

	/** How much of the pose is the blow's: it comes in over the first ticks and goes out over the last. */
	private float weight(final boolean own) {
		float tick = own ? quick(this.clip, snapped(this.clip, this.tick)) : this.tick;
		return this.in * (this.out ? smooth((length(this.clip) - tick) / Math.max(0.01F, this.clip.number("blend_out", 3.0F))) : 1.0F);
	}

	static float smooth(final float t) {
		float c = Mth.clamp(t, 0.0F, 1.0F);
		return c * c * (3.0F - 2.0F * c);
	}

	/** How far the hips are turned, in degrees, to the hunter's right: the whole body goes round on its feet by this much. */
	public float hips(final HumanoidRenderState state) {
		return this.side * this.body("hips", own(state)) * planted(state);
	}

	/** Carries the body over its feet: called once it is turned to face where the hips do. */
	public void root(final HumanoidRenderState state, final PoseStack pose, final float scale) {
		float w = planted(state) * this.weight(false);
		if (w > 0.0F) {
			Poser.root(this.at("root.x", false) * w, this.at("root.y", false) * w, this.at("root.z", false) * w, 0.0F, 0.0F, this.at("root.pitch", false) * w, 0.9F, pose, this.side, scale);
		}
	}

	/** Poses the model: the torso leant about the hips, both arms, and the legs. */
	public void limbs(final HumanoidRenderState state, final HumanoidModel<?> model) {
		boolean own = own(state);
		float w = this.weight(own);
		float planted = planted(state);
		float turned = this.side * this.body("hips", own) * D;
		// what of the hips' turn the feet do not make is made by the torso
		float inner = turned * (1.0F - planted);
		float bodyY = this.side * this.body("body_y", own) * D;
		float[] before = life.shizune.mistinn.client.path.ApostleModel.hips(model.body.xRot, 0.0F, 0.0F);
		if (this.clip.flag("upper")) {
			// over a staged pose, let go of as this one comes in
			model.body.yRot = Mth.lerp(w, model.body.yRot, bodyY);
			model.body.xRot = Mth.lerp(w, model.body.xRot, this.at("third_person.body_x", own) * D);
			model.body.zRot = Mth.lerp(w, model.body.zRot, this.side * this.at("third_person.body_z", own) * D);
			before = life.shizune.mistinn.client.path.ApostleModel.hips(0.0F, 0.0F, 0.0F);
		} else {
			model.body.yRot = bodyY + inner;
			model.body.xRot += this.body("body_x", own) * D;
			model.body.zRot = this.side * this.body("body_z", own) * D;
		}
		float sin = Mth.sin(model.body.yRot) * 5.0F * state.ageScale;
		float cos = Mth.cos(model.body.yRot) * 5.0F * state.ageScale;
		model.rightArm.z = sin;
		model.rightArm.x = -cos;
		model.leftArm.z = -sin;
		model.leftArm.x = cos;
		if (!own) {
			// the torso leans about the hips, not the neck: the head and the shoulders go where that puts them
			float[] neck = life.shizune.mistinn.client.path.ApostleModel.hips(model.body.xRot, model.body.yRot, model.body.zRot);
			for (ModelPart part : new ModelPart[] {model.body, model.head, model.rightArm, model.leftArm}) {
				part.x += (neck[0] - before[0]) * state.ageScale;
				part.y += (neck[1] - before[1]) * state.ageScale;
				part.z += (neck[2] - before[2]) * state.ageScale;
			}
		}
		// the blow goes where the head looks, more for a thrust than for a cut, and all the way through their own eyes
		float look = (own ? 1.0F : this.clip.number("pitch_follow", 0.0F)) * model.head.xRot;
		Quaternionf aim = new Quaternionf().rotationY(inner - turned).rotateX(look).rotateY(turned);
		ModelPart arm = this.side > 0 ? model.rightArm : model.leftArm;
		ModelPart other = this.side > 0 ? model.leftArm : model.rightArm;
		// through their own eyes the fist is kept low and the weapon stood up across the view, and the other arm out of it
		String group = own ? "own." : "third_person.";
		blend(arm, aim.mul(this.joint(group + "arm", bodyY, own), new Quaternionf()), w);
		arm.xRot += this.tremble;
		blend(other, aim.mul(this.joint(group + "other", bodyY, own), new Quaternionf()), w);
		// the leg opposite the weapon arm steps into the blow, the other braces
		ModelPart front = this.side > 0 ? model.leftLeg : model.rightLeg;
		ModelPart back = this.side > 0 ? model.rightLeg : model.leftLeg;
		if (planted > 0.0F) {
			blend(front, this.joint("third_person.front_leg", 0.0F, own), w * planted);
			blend(back, this.joint("third_person.back_leg", 0.0F, own), w * planted);
		}
	}

	/** A joint's turn from its three tracks ({@code <track>_x} and so on; a leg's x has the bare name), {@code yaw} added to its y. */
	private Quaternionf joint(final String track, final float yaw, final boolean own) {
		Quaternionf turn = this.turn(this.clip, track, share(this.clip, this.tick, own), yaw);
		return this.from == null || this.taken >= 1.0F ? turn : this.turn(this.from, track, share(this.from, this.fromTick, own), yaw).slerp(turn, this.taken);
	}

	private Quaternionf turn(final Clip clip, final String track, final float p, final float yaw) {
		float x = clip.rad(clip.has(track + "_x") ? track + "_x" : track, p);
		return new Quaternionf().rotationZYX(this.side * clip.rad(track + "_z", p), this.side * clip.rad(track + "_y", p) + yaw, x);
	}

	/** Turns a part toward {@code turn} the short way round. */
	private static void blend(final ModelPart part, final Quaternionf turn, final float w) {
		if (w <= 0.0F) {
			return;
		}
		Quaternionf at = w >= 1.0F ? turn : new Quaternionf().rotationZYX(part.zRot, part.yRot, part.xRot).slerp(turn, w);
		Vector3f angles = at.getEulerAnglesZYX(new Vector3f());
		part.xRot = angles.x;
		part.yRot = angles.y;
		part.zRot = angles.z;
	}

	/** Turns the weapon in the fist, before it is drawn: about the hand, and about its own length so a cut leads with the edge. */
	public void item(final HumanoidRenderState state, final PoseStack pose) {
		boolean own = own(state);
		float w = this.weight(own);
		Quaternionf turn = this.grip(this.clip, share(this.clip, this.tick, own), own);
		if (this.from != null && this.taken < 1.0F) {
			turn = this.grip(this.from, share(this.from, this.fromTick, own), own).slerp(turn, this.taken);
		}
		WeaponSwings.turnInHand(pose, w >= 1.0F ? turn : Carry.grip(state).slerp(turn, w));
	}

	private Quaternionf grip(final Clip clip, final float p, final boolean own) {
		String group = own ? "own." : "third_person.";
		return new Quaternionf().rotationX(clip.rad(group + "item_x", p)).rotateY(this.side * clip.rad(group + "item_roll", p));
	}

	/** The view's sway with the blow, through the hunter's own eyes: yaw, pitch and roll in degrees. */
	public void camera(final float[] out) {
		out[0] += this.side * this.at("camera.yaw", true);
		out[1] += this.at("camera.pitch", true);
		out[2] += this.side * this.at("camera.roll", true);
	}

	/** Moves the item in the game's own hand pass, where the body is not drawn. */
	public void firstPerson(final PoseStack pose) {
		pose.translate(this.side * this.at("first_person.tx", false), this.at("first_person.ty", false), this.at("first_person.tz", false));
		// the whole motion tipped up toward the eye, so a level sweep is seen from above its plane and not along it
		pose.rotateDegrees(com.mojang.math.Axis.XP, this.at("first_person.lift", false));
		pose.rotateDegrees(com.mojang.math.Axis.YP, this.side * this.at("first_person.ry", false));
		pose.rotateDegrees(com.mojang.math.Axis.ZP, this.side * this.at("first_person.rz", false));
		pose.rotateDegrees(com.mojang.math.Axis.XP, this.at("first_person.rx", false));
	}

	/** One track as the hand pass reads it, for tests. */
	public float track(final String name) {
		return this.at(name, false);
	}
}
