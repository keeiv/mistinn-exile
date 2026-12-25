package life.shizune.mistinn.client.anim;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import life.shizune.mistinn.client.combat.ParryClient;
import life.shizune.mistinn.client.duel.DuelStage;
import life.shizune.mistinn.client.flow.ScabbardLayer;
import life.shizune.mistinn.client.flow.ScabbardShape;
import life.shizune.mistinn.client.gear.HungLayer;
import life.shizune.mistinn.gear.DrawTimes;
import life.shizune.mistinn.gear.Hung;
import life.shizune.mistinn.gear.Hung.Place;
import life.shizune.mistinn.registry.MistinnAttachments;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * 拔與收: a thing is taken from where it hangs on the body ({@link Hung}), and hung up there again. The hand goes to the grip wherever that is, whatever
 * else is worn; the thing leaves its place turned as it hung there, is brought before the body and held true, and comes down into the way it is
 * carried. One clip a place says how ({@code anim/carry/draw/<place>.json}, played backwards to hang it up unless {@code anim/carry/stow} has its own).
 *
 * <p>In a clip, {@code hold.own} is how far the thing still has the turn and the spot it hangs at, {@code hold.pull} how many pixels it has been drawn
 * out along itself, and {@code hold.rest} how far the arm has come down into the pose it would have without all this.
 */
public final class DrawPose {
	/** A draw in one frame. Where the thing ends up in the hand is worked out with the limbs and read when it is drawn. */
	public static final class State {
		private final @Nullable Place place;
		/** From -1, the hand setting out, by 0, where it has the grip, to 1, held true. */
		private final float drawn;
		private final boolean away;
		private final float pain;
		private final Quaternionf from;
		/** From the body to the model of the thing in its place, and from the hand to the same model. */
		private final @Nullable Matrix4f hung;
		private final @Nullable Matrix4f held;
		/** The way its point lies in that model. */
		private final Vector3f point;
		private final boolean lifted;
		private final Quaternionf turn = new Quaternionf();
		private final Vector3f slide = new Vector3f();
		/** How large it is against what it is in the hand: it comes to its full size on the way. */
		private float size = 1.0F;

		private State(final @Nullable Place place, final float drawn, final boolean away, final float pain, final Quaternionf from, final @Nullable Matrix4f hung,
			final @Nullable Matrix4f held, final Vector3f point, final boolean lifted) {
			this.place = place;
			this.drawn = drawn;
			this.away = away;
			this.pain = pain;
			this.from = from;
			this.hung = hung;
			this.held = held;
			this.point = point;
			this.lifted = lifted;
		}

		/** Where the thing comes from or goes to; null for a hand that only leaves the place it has hung something at. */
		public @Nullable Place place() {
			return this.place;
		}

		public float drawn() {
			return this.drawn;
		}
	}

	private static final class Arm {
		private @Nullable Item item;
		private @Nullable Place place;
		private float drawn = 1.0F;
		/** Ticks since the hand left the place it hung something at, for one that takes nothing new from the body. */
		private float left = LEAVE;
		private float last;
		private Quaternionf from = new Quaternionf();
		/** How the arm was in the last frame, whatever had it. */
		private final Quaternionf pose = new Quaternionf();
	}

	public static final RenderStateDataKey<State> KEY = RenderStateDataKey.create(() -> "mistinn:draw");
	/** Ticks the empty hand takes to come back from the place it has hung something at. */
	private static final float LEAVE = 3.0F;
	/** A body not seen for this many ticks is taken as it stands. */
	private static final float UNSEEN = 5.0F;
	/** From the shoulder to the middle of the fist, and how far the shoulder itself goes after a grip out of reach, in blocks. */
	private static final float REACH = 9.0F / 16.0F;
	private static final float SHOULDER = 3.2F / 16.0F;
	/** The middle of the fist, from where a thing is set in the hand. */
	private static final Vector3f FIST = new Vector3f(0.0F, -2.0F / 16.0F, 1.0F / 16.0F);
	/** From the arm to the hand, as the game sets a thing in it. */
	private static final Quaternionf HAND = new Quaternionf().rotationX(-Mth.HALF_PI).rotateY(Mth.PI);
	/** How far a hurt arm shakes, in radians, and how it catches half way. */
	private static final float SHAKE = 0.07F;
	private static final float CATCH = 0.1F;
	/** How far to the outside of a grip the hand is that takes it, in blocks. */
	private static final float OUTSIDE = 1.0F / 16.0F;
	/** How far a hand swings out on its way across the chest, in radians. */
	private static final float ROUND = 0.25F;
	/** How far a shoulder makes room for an arm that reaches past the head or across the chest, in pixels. */
	private static final float ROOM = 1.5F;
	/** How far through a draw the turn a thing hangs at gives way to the one it is held at, unless its clip says otherwise. */
	private static final float MEETS = 0.4F;

	/** A draw held at one moment for a picture, from -1 to 1, and whether it is one of hanging up; not a number when nothing is filmed. */
	public static float preview = Float.NaN;
	public static boolean previewAway;

	private static final Map<Integer, Arm> ARMS = new HashMap<>();

	private DrawPose() {
	}

	/** Leaving a world: nothing carries over to whoever has the same id in the next. */
	public static void forgetAll() {
		ARMS.clear();
	}

	/** How far this body has what is in its hand out, by its own ticks; null when it is held and nothing is on its way. */
	public static @Nullable State sample(final LivingEntity entity, final AvatarRenderState state) {
		if (ARMS.size() > 256) {
			ARMS.clear();
		}
		Arm arm = ARMS.computeIfAbsent(entity.getId(), id -> new Arm());
		float gone = state.ageInTicks - arm.last;
		float dt = Mth.clamp(gone, 0.0F, 2.0F);
		// the portrait in the inventory is drawn a part of a tick ahead of the world: only what is new since either counts
		if (gone > 0.0F || gone < -UNSEEN) {
			arm.last = state.ageInTicks;
		}
		ItemStack stack = entity.getMainHandItem();
		Hung hung = entity instanceof Player || entity.hasAttached(MistinnAttachments.HUNG) ? HungLayer.hung(entity) : null;
		Place place = place(stack, hung);
		boolean stowing = entity == Minecraft.getInstance().player ? InHand.hanging() : entity.getAttachedOrElse(MistinnAttachments.STOWING, false);
		// one of the same kind may be next
		boolean another = stack.getItem() != arm.item || place != arm.place && arm.drawn <= 0.0F;
		if (another) {
			boolean seen = arm.item != null && Math.abs(gone) < UNSEEN;
			boolean hanging = arm.drawn < 0.6F && arm.place != null;
			arm.item = stack.getItem();
			arm.place = place;
			arm.from = new Quaternionf(arm.pose);
			arm.drawn = seen && place != null ? -1.0F : 1.0F;
			arm.left = seen && place == null && hanging ? 0.0F : LEAVE;
			stowing = false;
		}
		arm.left += dt;
		if (Grasp.stowed(state)) {
			// put away for the hands to take hold of something, it is drawn again once they are free
			arm.drawn = place == null ? 1.0F : -1.0F;
			arm.from = new Quaternionf(arm.pose);
			return null;
		}
		boolean struck = state.swingAnimation > 0.0F || state.getData(Blow.KEY) != null || state.getData(HeavyClient.KEY) != null || state.getData(ParryClient.KEY) != null;
		if (struck || Carry.busy(entity, state) || state.getData(DuelStage.KEY) != null) {
			arm.drawn = 1.0F;
			arm.left = LEAVE;
			return null;
		}
		float pain = DrawTimes.pain(entity, state.mainArm);
		if (place == null) {
			return arm.left < LEAVE ? new State(null, arm.left / LEAVE, true, pain, arm.from, null, null, new Vector3f(), false) : null;
		}
		DrawTimes times = DrawTimes.of(entity, stack, place);
		if (stowing) {
			arm.drawn = Math.max(0.0F, arm.drawn - dt / times.away());
		} else {
			arm.drawn = Math.min(1.0F, arm.drawn + dt / (arm.drawn < 0.0F ? times.reach() : times.out()));
		}
		boolean filmed = !Float.isNaN(preview);
		float drawn = filmed ? preview : arm.drawn;
		if (drawn >= 1.0F && !stowing) {
			return null;
		}
		boolean crossed = hung != null && !(hung.at(Place.BACK).isEmpty() && hung.at(Place.BACK_OFF).isEmpty());
		Matrix4f held = HungLayer.model(state.mainArm == HumanoidArm.RIGHT ? state.rightHandItemState : state.leftHandItemState);
		return new State(place, drawn, filmed ? previewAway : stowing, pain, arm.from, HungLayer.placed(entity, stack, place, state, crossed), held,
			HungLayer.point(stack), place == Place.HIP && HungLayer.headUp(stack, place));
	}

	private static @Nullable Place place(final ItemStack stack, final @Nullable Hung hung) {
		if (hung != null) {
			return hung.held() < 0 ? null : Place.values()[hung.held()];
		}
		List<Place> places = Hung.places(stack);
		return places.isEmpty() ? null : places.getFirst();
	}

	/** Whether the hand is still on its way to the grip, and what it is after still hangs in its place. */
	public static boolean reaching(final HumanoidRenderState state) {
		State draw = state.getData(KEY);
		return draw != null && draw.place != null && draw.drawn < 0.0F;
	}

	/** How far the scabbard at the hip comes round to meet the hand, 0 to 1. */
	public static float scabbard(final HumanoidRenderState state) {
		State draw = state.getData(KEY);
		return draw == null || draw.place != Place.SCABBARD ? 0.0F : clip(draw).at("sheath.ready", Math.max(0.0F, draw.drawn)) * come(draw);
	}

	/** How far the scabbard is laid across the body and back, for the length of the blade to clear it. */
	public static float across(final HumanoidRenderState state) {
		State draw = state.getData(KEY);
		return draw == null || draw.place != Place.SCABBARD ? 0.0F : clip(draw).at("sheath.across", Math.max(0.0F, draw.drawn)) * come(draw);
	}

	/** How far the body has turned to the work: all of it once the hand has the grip. */
	private static float come(final State draw) {
		return draw.drawn < 0.0F ? Blow.smooth(1.0F + draw.drawn) : 1.0F;
	}

	private static Clip clip(final State draw) {
		String name = String.valueOf(draw.place).toLowerCase(Locale.ROOT);
		Clip stow = draw.away ? Clip.find("carry/stow/" + name) : null;
		return stow != null ? stow : Clip.get("carry/draw/" + name);
	}

	/** Lays the arms, and turns the body with them. Whatever else has posed them by now is what they come from or go to. */
	public static void limbs(final HumanoidRenderState state, final HumanoidModel<?> model) {
		if (!(state instanceof AvatarRenderState avatar)) {
			return;
		}
		State draw = state.getData(KEY);
		int side = state.mainArm == HumanoidArm.RIGHT ? 1 : -1;
		ModelPart arm = side > 0 ? model.rightArm : model.leftArm;
		if (draw != null && draw.place == null) {
			turn(arm, new Quaternionf(draw.from).slerp(of(arm), Blow.smooth(draw.drawn)));
		} else if (draw != null && draw.hung != null && draw.held != null) {
			take(avatar, model, draw, arm, side);
		}
		Arm kept = ARMS.get(avatar.id);
		if (kept != null) {
			kept.pose.set(of(arm));
		}
	}

	private static void take(final AvatarRenderState state, final HumanoidModel<?> model, final State draw, final ModelPart arm, final int side) {
		Clip clip = clip(draw);
		float u = Math.max(0.0F, draw.drawn);
		// a hurt arm catches on the way
		u = Mth.clamp(u - CATCH * draw.pain * Mth.sin(u * 3.0F * Mth.PI), 0.0F, 1.0F);
		float come = come(draw);
		float hips = side * clip.rad("body.y", u) * come;
		twist(model, hips);
		// the shoulder goes with the hand, back past the head or forward past the chest
		float room = ROOM * Math.min(1.0F, come * 4.0F) * clip.at("hold.own", u);
		if (draw.place == Place.SCABBARD) {
			arm.z -= room;
		} else {
			arm.x -= side * room * 0.5F;
			arm.z += room;
		}
		Matrix4f body = new Matrix4f().translation(model.body.x / 16.0F, model.body.y / 16.0F, model.body.z / 16.0F)
			.rotateZYX(model.body.zRot, model.body.yRot, model.body.xRot);
		ScabbardShape.Worn worn = draw.place == Place.SCABBARD ? state.getData(ScabbardLayer.KEY) : null;
		// where the grip of the thing is while it hangs there, and how the thing is turned
		Vector3f held = new Matrix4f(draw.held).invert().transformPosition(new Vector3f(FIST));
		Matrix4f there = body.mul(worn == null ? draw.hung : ScabbardShape.sword(worn, held, side, state.isCrouching), new Matrix4f());
		Way way = new Way(draw, clip, side, there.transformPosition(held), turned(there), new Vector3f(arm.x, arm.y, arm.z).div(16.0F), of(arm), Carry.grip(state),
			side * clip.rad("body.y", clip.number("meets", MEETS)) - hips);
		Quaternionf laid = draw.drawn < 0.0F ? new Quaternionf(draw.from).slerp(way.at(u), come) : way.arm(u);
		if (worn != null && draw.drawn < 0.0F) {
			// a hand on its way across the chest goes round it
			laid.premul(new Quaternionf().rotationX(-ROUND * Mth.sin(come * Mth.PI)));
		}
		turn(arm, laid);
		float own = way.own(u);
		draw.size = Mth.lerp(own, 1.0F, size(there) / size(draw.held));
		way.item(u, laid, draw.turn);
		// what the arm falls short of the spot, the shoulder gives a little of, and the thing itself the rest
		Vector3f slide = way.grip(u).sub(way.shoulder).sub(laid.transform(new Vector3f(0.0F, REACH, 0.0F))).mul(own * come);
		Vector3f lent = new Vector3f(slide).mul(Math.min(1.0F, SHOULDER / Math.max(SHOULDER, slide.length())));
		arm.x += lent.x * 16.0F;
		arm.y += lent.y * 16.0F;
		arm.z += lent.z * 16.0F;
		new Quaternionf(laid).mul(HAND).invert().transform(slide.sub(lent), draw.slide);
		if (draw.pain > 0.0F) {
			arm.xRot += SHAKE * draw.pain * Mth.sin(state.ageInTicks * 2.1F) * (1.0F - u * u);
		}
		if (worn != null && (side > 0 ? state.leftHandItemState : state.rightHandItemState).isEmpty()) {
			// the other hand has the scabbard by its mouth
			ModelPart other = side > 0 ? model.leftArm : model.rightArm;
			Vector3f mouth = body.transformPosition(ScabbardShape.mouth(worn, side, state.isCrouching)).sub(other.x / 16.0F, other.y / 16.0F, other.z / 16.0F);
			turn(other, of(other).slerp(toward(mouth), clip.at("other.sheath", u) * come));
		}
	}

	/**
	 * The way of one draw through one frame's body: from the place, where arm and thing are held to the line it hangs on, to the free swing of the clip.
	 * Both ends move, so which way round to turn from one to the other is settled once, at the moment they meet, and never changes on the way.
	 */
	private record Way(State draw, Clip clip, int side, Vector3f hangs, Quaternionf lies, Vector3f shoulder, Quaternionf rest, Quaternionf carried, float toMeet) {
		float own(final float u) {
			return this.clip.at("hold.own", u);
		}

		private float meets() {
			return this.clip.number("meets", MEETS);
		}

		/** The same with the hips turned as they are at the moment the two ends meet, whatever they are at now. */
		private Way met() {
			Quaternionf by = new Quaternionf().rotationY(this.toMeet);
			return new Way(this.draw, this.clip, this.side, by.transform(new Vector3f(this.hangs)), new Quaternionf(by).mul(this.lies), by.transform(new Vector3f(this.shoulder)), this.rest,
				this.carried, 0.0F);
		}

		/** Where the grip has been drawn to, along the thing. */
		Vector3f grip(final float u) {
			float pull = this.clip.at("hold.pull", u) / 16.0F * (this.draw.lifted ? 1.0F : -1.0F);
			return this.lies.transform(new Vector3f(this.draw.point)).mul(pull).add(this.hangs);
		}

		/** The arm at the grip. */
		Quaternionf at(final float u) {
			// it closes round the grip from the outside, clear of the head and the chest
			Vector3f way = this.grip(u).sub(this.shoulder);
			return toward(this.draw.place == Place.SCABBARD ? way.sub(0.0F, 0.0F, OUTSIDE * 0.5F) : way.sub(this.side * OUTSIDE, 0.0F, 0.0F));
		}

		/** The arm as the clip has it, coming down into the pose it would have without all this. */
		private Quaternionf free(final float u) {
			return new Quaternionf().rotationZYX(this.side * this.clip.rad("third_person.arm_z", u), this.side * this.clip.rad("third_person.arm_y", u),
				this.clip.rad("third_person.arm_x", u)).slerp(this.rest, this.clip.at("hold.rest", u));
		}

		Quaternionf arm(final float u) {
			return between(this.at(u), this.free(u), this.met().at(this.meets()), this.free(this.meets()), this.own(u));
		}

		private Quaternionf hung(final Quaternionf arm) {
			return new Quaternionf(arm).mul(HAND).invert().mul(this.lies).mul(turned(this.draw.held).invert());
		}

		private Quaternionf swung(final float u) {
			return new Quaternionf().rotationX(this.clip.rad("third_person.item_x", u)).rotateY(this.side * this.clip.rad("third_person.item_roll", u))
				.rotateZ(this.side * this.clip.rad("third_person.item_z", u))
				.slerp(this.carried, this.clip.at("hold.rest", u));
		}

		/** How the thing is turned in the fist of an arm laid like that. */
		void item(final float u, final Quaternionf arm, final Quaternionf turn) {
			turn.set(between(this.hung(arm), this.swung(u), this.met().hung(this.met().arm(this.meets())), this.swung(this.meets()), this.own(u)));
		}

		private static Quaternionf between(final Quaternionf a, final Quaternionf b, final Quaternionf whereA, final Quaternionf whereB, final float ofA) {
			near(a, whereA);
			near(whereB, whereA);
			near(b, whereB);
			float cos = Mth.clamp(a.dot(b), -1.0F, 1.0F);
			float angle = (float) Math.acos(cos);
			float sin = Mth.sin(angle);
			if (sin < 1.0E-3F) {
				return new Quaternionf(b).slerp(a, ofA);
			}
			float fromA = Mth.sin(ofA * angle) / sin;
			float fromB = Mth.sin((1.0F - ofA) * angle) / sin;
			return new Quaternionf(a.x * fromA + b.x * fromB, a.y * fromA + b.y * fromB, a.z * fromA + b.z * fromB, a.w * fromA + b.w * fromB).normalize();
		}

		private static void near(final Quaternionf turn, final Quaternionf to) {
			if (turn.dot(to) < 0.0F) {
				turn.set(-turn.x, -turn.y, -turn.z, -turn.w);
			}
		}
	}

	/** Sets the thing in the hand as the limbs have worked it out. */
	public static boolean item(final HumanoidRenderState state, final PoseStack pose) {
		State draw = state.getData(KEY);
		if (draw == null || draw.place == null || draw.held == null) {
			return false;
		}
		pose.translate(draw.slide.x, draw.slide.y, draw.slide.z);
		WeaponSwings.turnInHand(pose, draw.turn);
		pose.translate(FIST.x, FIST.y, FIST.z);
		pose.scale(draw.size, draw.size, draw.size);
		pose.translate(-FIST.x, -FIST.y, -FIST.z);
		return true;
	}

	/** Turns the chest on the hips, both shoulders with it. */
	private static void twist(final HumanoidModel<?> model, final float by) {
		model.body.yRot += by;
		for (ModelPart arm : new ModelPart[] {model.rightArm, model.leftArm}) {
			float x = arm.x;
			arm.x = x * Mth.cos(by) + arm.z * Mth.sin(by);
			arm.z = arm.z * Mth.cos(by) - x * Mth.sin(by);
			arm.yRot += by;
		}
	}

	/** An arm that points this way: hanging back for what is low, up in front of the body and over for what is behind the shoulder. */
	private static Quaternionf toward(final Vector3f way) {
		Vector3f to = way.normalize();
		boolean over = to.y < 0.0F;
		float x = over ? -Mth.PI - (float) Math.asin(to.z) : (float) Math.asin(to.z);
		float z = over ? (float) Math.atan2(to.x, -to.y) : (float) Math.atan2(-to.x, to.y);
		return new Quaternionf().rotationZYX(z, 0.0F, x);
	}

	private static Quaternionf of(final ModelPart part) {
		return new Quaternionf().rotationZYX(part.zRot, part.yRot, part.xRot);
	}

	private static void turn(final ModelPart part, final Quaternionf to) {
		Vector3f turned = to.getEulerAnglesZYX(new Vector3f());
		part.setRotation(turned.x, turned.y, turned.z);
	}

	private static float size(final Matrix4f by) {
		return by.getScale(new Vector3f()).y;
	}

	/** How a thing is turned, whatever its size. */
	private static Quaternionf turned(final Matrix4f by) {
		return by.getUnnormalizedRotation(new Quaternionf());
	}
}
