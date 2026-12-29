package life.shizune.mistinn.client.edge;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.HashMap;
import java.util.Map;
import life.shizune.mistinn.client.anim.Clip;
import life.shizune.mistinn.client.anim.DrawPose;
import life.shizune.mistinn.client.anim.LegBend;
import life.shizune.mistinn.client.gear.HungLayer;
import life.shizune.mistinn.client.medical.TreatmentClient;
import life.shizune.mistinn.client.trap.SetPose;
import life.shizune.mistinn.client.view.OwnBody;
import life.shizune.mistinn.medical.Treatment;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * 盤腿磨刀: a hunter goes down on the ground with their legs crossed, takes the weapon they chose from where it is on them, lays it across their
 * lap and draws the stone along it, three times from the grip to the point; then they put it back and get up. The clip
 * ({@code anim/use/sharpen.json}) says when: {@code body} how far down they are and how they bend, {@code blade} and {@code stone} how far each hand is at its
 * work and where along the edge the stone is. Where the hands, the knees and the weapon are is worked out here, from the size of the weapon,
 * so that a dagger and a greatsword are both held and both sharpened along their own length.
 *
 * <p>Everything is in the pixels of the body's model: x to the hunter's left, y down from the neck, z behind them.
 */
public final class SharpenPose {
	/** Down to the ground with the legs folded, in pixels, and what a pixel of a hunter is in blocks. */
	private static final float DOWN = 9.4F;
	private static final float PIXEL = 0.9375F / 16.0F;
	/** Half a leg, knee to hip and knee to sole. */
	private static final float HALF = 6.0F;
	private static final float HIP = 12.0F;
	/** The middle of the fist, down the arm from the shoulder and in from its middle. */
	private static final float REACH = 9.4F;
	private static final float INWARD = 1.0F;
	/** How far a shoulder gives after a hand. */
	private static final float SHOULDER = 2.4F;
	/** Where the fist holds a weapon, from where a thing is set in the hand, in blocks; and from the arm to the hand. */
	private static final Vector3f FIST = new Vector3f(0.0F, -2.0F / 16.0F, 1.0F / 16.0F);
	/** Where the grip lies over the lap, for a weapon held in the left hand, and the way the weapon runs from there. */
	private static final Vector3f LAP = new Vector3f(5.0F, 8.6F, -9.4F);
	private static final Vector3f ACROSS = new Vector3f(-1.0F, -0.05F, -0.08F);
	/** The way its edge looks: forward and a little down, so that the flat of it is seen from above and from in front. */
	private static final Vector3f OUT = new Vector3f(0.0F, 0.42F, -0.9F);
	/** The same where it comes from, at the hip on the side of the hand that holds it. */
	private static final Vector3f BELT = new Vector3f(6.0F, 9.5F, -1.5F);
	private static final Vector3f BELT_OUT = new Vector3f(0.0F, 0.78F, -0.62F);
	/** The farthest from the grip an arm can bring the stone. */
	private static final float FARTHEST = 14.0F;
	/** The stone's picture is flat: it is drawn this much thicker lying on a blade. */
	private static final float THICK = 2.6F;
	/** How much smaller than in the hand, so that it covers no more of the blade than a stone would. */
	private static final float SMALLER = 0.72F;
	/** How far behind the middle of the stone the fist has it, so that the stone shows past the knuckles; only in the hunter's own view, which has the fist in the way. */
	private static final float BEHIND = 2.4F;
	/** Where the eye goes, sitting bent over the lap: down and forward, in blocks. */
	private static final float EYE_DOWN = 0.52F;
	private static final float EYE_AHEAD = 0.17F;
	private static final Vector3f MIDDLE = new Vector3f(0.5F, 0.5F, 0.5F);

	/** One hunter at it, in one frame. */
	public static final class State {
		private final Clip clip;
		private final float p;
		private final float weight;
		/** 1 when the weapon is in the left hand and the stone in the right, -1 the other way round. */
		private final int side;
		/** Whether each was in its hand to begin with: it goes back there, and not to the belt or the pouch. */
		private final boolean bladeHeld;
		private final boolean stoneHeld;
		private final ItemStack blade;
		private final ItemStackRenderState bladeItem = new ItemStackRenderState();
		private final ItemStackRenderState stoneItem = new ItemStackRenderState();
		private final int id;
		private final float bodyRot;
		/** Where the two are drawn, from the body's model to theirs, in blocks. */
		private final Matrix4f bladeAt = new Matrix4f();
		private final Matrix4f stoneAt = new Matrix4f();

		private State(final Clip clip, final float p, final float weight, final int side, final boolean bladeHeld, final boolean stoneHeld, final ItemStack blade, final int id,
			final float bodyRot) {
			this.clip = clip;
			this.p = p;
			this.weight = weight;
			this.side = side;
			this.bladeHeld = bladeHeld;
			this.stoneHeld = stoneHeld;
			this.blade = blade;
			this.id = id;
			this.bodyRot = bodyRot;
		}

		private float at(final String track) {
			return this.clip.at(track, this.p);
		}

		/** Whether what comes off the belt or out of the pouch is out now. */
		private boolean out() {
			return this.p >= this.clip.number("draw", 0.0F) && this.p <= this.clip.number("put", 1.0F);
		}

		boolean bladeOut() {
			return this.bladeHeld || this.out();
		}

		boolean stoneOut() {
			return this.stoneHeld || this.out();
		}
	}

	/** Where a thing lies: the spot it is held by, and how it is turned. */
	private record Lie(Vector3f at, Quaternionf turn) {
		Lie to(final Lie there, final float share) {
			return new Lie(new Vector3f(this.at).lerp(there.at, share), new Quaternionf(this.turn).slerp(there.turn, share));
		}
	}

	public static final RenderStateDataKey<State> KEY = RenderStateDataKey.create(() -> "mistinn:sharpen");
	/** The weapon each hunter in sight has chosen, as the server told it. */
	private static final Map<Integer, ItemStack> BLADES = new HashMap<>();
	/** Where the stone of each is on the edge, in the world, while it bites. */
	private static final Map<Integer, Vector3f> BITES = new HashMap<>();

	private SharpenPose() {
	}

	public static void chosen(final int entity, final ItemStack blade) {
		BLADES.put(entity, blade);
	}

	private static TreatmentClient.@Nullable Pose work(final int entity) {
		TreatmentClient.Pose pose = TreatmentClient.sample(entity);
		return pose != null && pose.treatment() == Treatment.SHARPEN ? pose : null;
	}

	/** Whether the hunter at this screen is sitting at it now: their feet are under them and go nowhere. */
	public static boolean sitting() {
		TreatmentClient.Progress progress = TreatmentClient.local();
		return progress != null && progress.running() && progress.treatment() == Treatment.SHARPEN;
	}

	/** How far down a hunter is, 0 to 1. */
	private static float down(final TreatmentClient.Pose pose) {
		return TreatmentClient.clip(Treatment.SHARPEN).at("body.down", pose.p()) * pose.weight();
	}

	/** First person: how far the eye goes down with the body, in blocks, bent forward as it is. */
	public static float viewDrop() {
		TreatmentClient.Pose pose = Minecraft.getInstance().player == null ? null : work(Minecraft.getInstance().player.getId());
		return pose == null ? 0.0F : EYE_DOWN * down(pose);
	}

	/**
	 * First person: takes the eye down and forward to where the bent head has it, for a view that already looks
	 * {@code pitch} degrees down before the work turns it further. The view is moved along its own axes, so the way down
	 * and the way forward are laid out along them.
	 */
	public static void eye(final PoseStack view, final float pitch) {
		TreatmentClient.Pose pose = Minecraft.getInstance().player == null ? null : work(Minecraft.getInstance().player.getId());
		if (pose == null) {
			return;
		}
		float down = down(pose);
		float turned = (pitch + (OwnBody.active() ? look(pose, pitch) : 0.0F)) * Mth.DEG_TO_RAD;
		float cos = Mth.cos(turned);
		float sin = Mth.sin(turned);
		view.translate(0.0F, (EYE_DOWN * cos - EYE_AHEAD * sin) * down, (EYE_AHEAD * cos + EYE_DOWN * sin) * down);
	}

	/** First person: how far the view turns down to the lap from where the hunter looks, in degrees. */
	public static float look(final TreatmentClient.Pose pose, final float pitch) {
		Clip clip = TreatmentClient.clip(Treatment.SHARPEN);
		return (clip.number("look", 50.0F) - pitch) * clip.at("body.look", pose.p()) * pose.weight();
	}

	/** Takes a hunter at it into their state; everything else that would have their arms and legs lets go of them. */
	public static void extract(final Avatar entity, final AvatarRenderState state) {
		state.setData(KEY, null);
		TreatmentClient.Pose pose = work(entity.getId());
		ItemStack blade = BLADES.getOrDefault(entity.getId(), ItemStack.EMPTY);
		if (pose == null || blade.isEmpty() || state.getData(life.shizune.mistinn.client.duel.DuelStage.KEY) != null
			|| state.getData(life.shizune.mistinn.client.move.RollClient.KEY) != null || state.getData(life.shizune.mistinn.client.team.DownPose.KEY) != null
			|| state.getData(life.shizune.mistinn.client.death.DeathScene.KEY) != null || state.getData(life.shizune.mistinn.client.enemy.ExecutionView.KEY) != null) {
			return;
		}
		ItemStack main = entity.getMainHandItem();
		ItemStack off = entity.getOffhandItem();
		boolean mainBlade = ItemStack.isSameItem(main, blade);
		boolean offBlade = !mainBlade && ItemStack.isSameItem(off, blade);
		boolean offStone = off.is(MistinnItems.WHETSTONE) && !main.is(MistinnItems.WHETSTONE);
		// the weapon stays in the hand that has it, and the stone goes to the other; otherwise the better hand has the stone
		boolean mainHasStone = !mainBlade && !offStone;
		int side = mainHasStone == (state.mainArm == HumanoidArm.RIGHT) ? 1 : -1;
		State made = new State(TreatmentClient.clip(Treatment.SHARPEN), pose.p(), pose.weight(), side, mainBlade || offBlade,
			mainHasStone ? main.is(MistinnItems.WHETSTONE) : offStone, blade, entity.getId(), state.bodyRot);
		net.minecraft.client.renderer.item.ItemModelResolver items = Minecraft.getInstance().getItemModelResolver();
		items.updateForLiving(made.bladeItem, blade, ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, entity);
		items.updateForLiving(made.stoneItem, new ItemStack(MistinnItems.WHETSTONE), ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, entity);
		state.setData(KEY, made);
		state.isCrouching = false;
		state.walkAnimationSpeed = 0.0F;
		state.isUsingItem = false;
		state.setData(life.shizune.mistinn.client.view.RunPose.KEY, null);
		state.setData(life.shizune.mistinn.client.anim.Carry.KEY, null);
		state.setData(DrawPose.KEY, null);
		state.setData(life.shizune.mistinn.client.anim.AirPose.KEY, null);
		state.setData(life.shizune.mistinn.client.anim.Grasp.KEY, null);
		if (made.bladeOut() || made.stoneOut()) {
			// both hands are taken: what they had is drawn where the work has it, or not at all
			state.rightHandItemState.clear();
			state.leftHandItemState.clear();
		}
	}

	/** Whether this is the weapon a hunter has out to sharpen, and so not where it hangs on them. */
	public static boolean has(final AvatarRenderState state, final ItemStack hung) {
		State work = state.getData(KEY);
		return work != null && work.bladeOut() && ItemStack.isSameItemSameComponents(work.blade, hung);
	}

	/** The body goes down as its legs fold. */
	public static float root(final AvatarRenderState state) {
		State work = state.getData(KEY);
		return work == null ? 0.0F : -DOWN * PIXEL * work.at("body.down") * work.weight;
	}

	/** Lays the whole body, over whatever pose it had. */
	public static void limbs(final HumanoidRenderState state, final HumanoidModel<?> model) {
		State work = state.getData(KEY);
		if (work == null) {
			LegBend.straighten(model.rightLeg);
			LegBend.straighten(model.leftLeg);
			return;
		}
		Matrix4f heldBlade = HungLayer.model(work.bladeItem);
		Matrix4f heldStone = HungLayer.model(work.stoneItem);
		if (heldBlade == null || heldStone == null) {
			return;
		}
		int side = work.side;
		boolean own = Boolean.TRUE.equals(state.getData(OwnBody.KEY));
		ModelPart holds = side > 0 ? model.leftArm : model.rightArm;
		ModelPart draws = side > 0 ? model.rightArm : model.leftArm;
		Matrix4f bladeRest = resting(holds, -side, heldBlade);
		Matrix4f stoneRest = resting(draws, side, heldStone);
		float w = work.weight;
		float down = work.at("body.down");
		// bent forward from the hips: the neck and what hangs on it go forward and down
		float lean = work.clip.rad("body.lean", work.p);
		Vector3f neck = new Vector3f(0.0F, HIP - HIP * Mth.cos(lean), -HIP * Mth.sin(lean));
		Quaternionf bent = new Quaternionf().rotationX(lean);
		lay(model.body, neck, bent, w);
		for (ModelPart arm : new ModelPart[] {model.rightArm, model.leftArm}) {
			Vector3f shoulder = bent.transform(new Vector3f(arm == model.rightArm ? -5.0F : 5.0F, 2.0F, 0.0F)).add(neck);
			move(arm, shoulder, w);
		}
		leg(model.rightLeg, -1, side > 0, down, w);
		leg(model.leftLeg, 1, side < 0, down, w);
		// the weapon, from where it was to the lap
		// the game's own spears are drawn the other way about in the hand: the head of theirs is at the upper left
		boolean spear = work.blade.is(ItemTags.SPEARS);
		boolean shaft = spear || WeaponStyle.of(work.blade) == WeaponStyle.THRUST;
		Vector3f point = spear ? new Vector3f(-1.0F, 1.0F, 0.0F).normalize() : HungLayer.point(work.blade);
		Vector3f grip = new Matrix4f(heldBlade).invert().transformPosition(new Vector3f(FIST));
		float size = heldBlade.getScale(new Vector3f()).x;
		float length = 16.0F * size * (work.blade.is(Items.TRIDENT) ? 1.1F : new Vector3f(spear ? 0.06F : 0.94F, 0.94F, 0.5F).sub(grip).length());
		if (shaft && length > FARTHEST) {
			// a long shaft is taken further up, so that its head comes within reach
			grip.add(new Vector3f(point).mul((length - FARTHEST) / (16.0F * size)));
			length = FARTHEST;
		}
		boolean turned = work.blade.is(ItemTags.AXES);
		Lie lap = lie(LAP, ACROSS, OUT, point, side, turned);
		// sitting down brings the belt near the ground: a long blade lies flatter off it, and its point stays above
		float slope = Mth.clamp((24.0F - BELT.y - DOWN * down - 2.0F) / Math.max(length, 1.0F), 0.0F, 0.62F);
		Vector3f hung = new Vector3f(0.1F, slope, Mth.sqrt(1.0F - slope * slope));
		Lie from = work.bladeHeld ? new Lie(bladeRest.transformPosition(new Vector3f(grip)).mul(16.0F), bladeRest.getNormalizedRotation(new Quaternionf()))
			: lie(BELT, hung, BELT_OUT, point, side, turned);
		Lie blade = from.to(lap, work.at("blade.lap"));
		reach(holds, -side, blade.at, work.at("blade.hand") * w);
		work.bladeAt.translation(new Vector3f(blade.at).div(16.0F)).rotate(blade.turn).scale(size).translate(-grip.x, -grip.y, -grip.z);
		// the stone, along as much of the weapon as there is and as the arm can reach
		Vector3f run = blade.turn.transform(new Vector3f(point));
		Vector3f face = blade.turn.transform(new Vector3f(0.0F, 0.0F, 1.0F));
		if (face.y > 0.0F) {
			face.negate();
		}
		float near = Math.max(3.4F, length * (shaft ? 0.6F : 0.3F));
		float far = Math.max(near + 2.0F, Math.min(length * 0.92F, FARTHEST));
		float along = Mth.lerp(work.at("stone.along"), near, far);
		float lift = work.at("stone.lift");
		Vector3f touch = new Vector3f(run).mul(along).add(blade.at).add(new Vector3f(face).mul(0.9F + lift));
		// across the weapon, and slanted along it
		Vector3f lies = new Vector3f(face).cross(run).normalize().add(new Vector3f(run).mul(0.55F * side)).normalize();
		Lie worked = new Lie(touch, turn(new Vector3f(1.0F, 1.0F, 0.0F).normalize(), lies, face));
		Lie rests = new Lie(stoneRest.transformPosition(new Vector3f(MIDDLE)).mul(16.0F), stoneRest.getNormalizedRotation(new Quaternionf()));
		float hand = work.at("stone.hand");
		Lie stone = rests.to(worked, hand);
		reach(draws, side, new Vector3f(touch).add(new Vector3f(face).mul(1.0F)).add(0.0F, 0.0F, own ? BEHIND : 0.0F), hand * w);
		float drawn = heldStone.getScale(new Vector3f()).x * Mth.lerp(hand, 1.0F, SMALLER);
		work.stoneAt.translation(new Vector3f(stone.at).div(16.0F)).rotate(stone.turn).scale(drawn, drawn, drawn * Mth.lerp(hand, 1.0F, THICK)).translate(-0.5F, -0.5F, -0.5F);
		// the eyes on the stone
		move(model.head, neck, w);
		DrawPose.turn(model.head, DrawPose.of(model.head).slerp(new Quaternionf().rotationZYX(0.0F, (float) Math.atan2(-touch.x, 14.0F) * work.at("body.look"),
			work.clip.rad("body.head", work.p)), w));
		if (work.at("stone.bite") > 0.5F && w > 0.9F) {
			BITES.put(work.id, world(touch, down, work.bodyRot));
		}
	}

	/** A thing as a hand plainly holds it: from the body to its own model. */
	public static Matrix4f resting(final ModelPart arm, final int side, final Matrix4f held) {
		return new Matrix4f().translation(arm.x / 16.0F, arm.y / 16.0F, arm.z / 16.0F).rotateZYX(arm.zRot, arm.yRot, arm.xRot)
			.rotateX(-Mth.HALF_PI).rotateY(Mth.PI).translate(side / 16.0F, 2.0F / 16.0F, -10.0F / 16.0F).mul(held);
	}

	private static Lie lie(final Vector3f at, final Vector3f across, final Vector3f out, final Vector3f point, final int side, final boolean turned) {
		Vector3f run = new Vector3f(side * across.x, across.y, across.z).normalize();
		Vector3f edge = new Vector3f(side * out.x, out.y, out.z);
		edge.sub(new Vector3f(run).mul(run.dot(edge))).normalize();
		if (turned) {
			// an axe has its edge on the other side of its picture
			edge.negate();
		}
		return new Lie(new Vector3f(side * at.x, at.y, at.z), turn(point, run, edge.cross(run, new Vector3f())));
	}

	/** The turn that brings a picture's {@code point} to {@code run} and its face to {@code face}. */
	private static Quaternionf turn(final Vector3f point, final Vector3f run, final Vector3f face) {
		Vector3f out = new Vector3f(0.0F, 0.0F, 1.0F);
		Matrix3f there = new Matrix3f(run, new Vector3f(run).cross(face), face);
		return there.mul(new Matrix3f(point, new Vector3f(point).cross(out), out).transpose()).getNormalizedRotation(new Quaternionf());
	}

	/** Brings the fist of an arm to a spot; what it falls short of it, the shoulder gives a little of. */
	public static void reach(final ModelPart arm, final int side, final Vector3f spot, final float w) {
		if (w <= 0.0F) {
			return;
		}
		Vector3f way = new Vector3f(spot).sub(arm.x, arm.y, arm.z);
		Quaternionf laid = DrawPose.toward(new Vector3f(way));
		Vector3f in = new Vector3f(-side * INWARD, 0.0F, 0.0F);
		laid = DrawPose.toward(new Vector3f(way).sub(laid.transform(new Vector3f(in))));
		Vector3f left = way.sub(laid.transform(new Vector3f(in).add(0.0F, REACH, 0.0F)));
		left.mul(Math.min(1.0F, SHOULDER / Math.max(SHOULDER, left.length())) * w);
		arm.x += left.x;
		arm.y += left.y;
		arm.z += left.z;
		DrawPose.turn(arm, DrawPose.of(arm).slerp(laid, w));
	}

	/** One leg: its foot stays on the ground and comes in under the other knee as the hips go down, the knee falling outward. */
	private static void leg(final ModelPart leg, final int side, final boolean front, final float down, final float w) {
		float folded = Mth.clamp(down, 0.0F, 1.0F);
		float in = folded * folded * (3.0F - 2.0F * folded);
		float hip = side * 1.9F;
		Vector3f foot = new Vector3f(Mth.lerp(in, hip, -side * 2.2F) - hip, HIP - DOWN * down - (front ? 3.0F : 1.9F) * folded * folded * folded, in * (front ? -7.0F : -3.6F));
		fold(leg, hip, foot, new Vector3f(side * in, -0.1F * in, -1.0F + 0.45F * in), w);
	}

	/** Bends a leg from its hip, this far to the side, so that its foot is at {@code to} from there and its knee looks {@code way}. */
	public static void fold(final ModelPart leg, final float hip, final Vector3f to, final Vector3f way, final float w) {
		float far = Math.min(to.length(), 2.0F * HALF - 0.001F);
		Vector3f along = new Vector3f(to).normalize();
		Vector3f knee = new Vector3f(way);
		knee.sub(new Vector3f(along).mul(along.dot(knee))).normalize();
		float half = (float) Math.acos(far / (2.0F * HALF));
		float cos = Mth.cos(half);
		float sin = Mth.sin(half);
		Vector3f thigh = new Vector3f(along).mul(cos).add(new Vector3f(knee).mul(sin));
		Vector3f back = new Vector3f(along).mul(sin).sub(new Vector3f(knee).mul(cos));
		Quaternionf laid = new Matrix3f(new Vector3f(thigh).cross(back), thigh, back).getNormalizedRotation(new Quaternionf());
		move(leg, new Vector3f(hip, HIP, 0.0F), w);
		DrawPose.turn(leg, DrawPose.of(leg).slerp(laid, w));
		LegBend.bend(leg, 2.0F * half * w);
	}

	public static void lay(final ModelPart part, final Vector3f at, final Quaternionf turn, final float w) {
		move(part, at, w);
		DrawPose.turn(part, DrawPose.of(part).slerp(turn, w));
	}

	public static void move(final ModelPart part, final Vector3f to, final float w) {
		part.x = Mth.lerp(w, part.x, to.x);
		part.y = Mth.lerp(w, part.y, to.y);
		part.z = Mth.lerp(w, part.z, to.z);
	}

	/** From the body's model to the world, from where the hunter stands. */
	private static Vector3f world(final Vector3f at, final float down, final float bodyRot) {
		return new Vector3f(-at.x, 24.0F - at.y - DOWN * down, at.z).mul(PIXEL).rotateY((180.0F - bodyRot) * Mth.DEG_TO_RAD);
	}

	/** Every tick: sparks where a stone is on an edge. */
	public static void tick(final Minecraft mc) {
		if (mc.level == null) {
			BLADES.clear();
			BITES.clear();
			SetPose.forgetAll();
			return;
		}
		BITES.forEach((id, at) -> {
			Entity entity = mc.level.getEntity(id);
			if (entity == null || work(id) == null) {
				return;
			}
			for (int i = 0; i < 3; i++) {
				Particle spark = mc.particleEngine.createParticle(ParticleTypes.ELECTRIC_SPARK, entity.getX() + at.x, entity.getY() + at.y, entity.getZ() + at.z,
					(entity.getRandom().nextDouble() - 0.5) * 0.8, 0.1 + entity.getRandom().nextDouble() * 0.4, (entity.getRandom().nextDouble() - 0.5) * 0.8);
				if (spark instanceof SingleQuadParticle quad) {
					// off steel they are small, and burn yellow to orange
					quad.setColor(1.0F, 0.62F + entity.getRandom().nextFloat() * 0.3F, 0.28F);
					quad.scale(0.4F);
				}
			}
		});
		BITES.clear();
		BLADES.keySet().removeIf(id -> mc.level.getEntity(id) == null);
	}

	static @Nullable State of(final HumanoidRenderState state) {
		return state.getData(KEY);
	}

	static Matrix4f bladeAt(final State work) {
		return work.bladeAt;
	}

	static Matrix4f stoneAt(final State work) {
		return work.stoneAt;
	}

	static ItemStackRenderState bladeItem(final State work) {
		return work.bladeItem;
	}

	static ItemStackRenderState stoneItem(final State work) {
		return work.stoneItem;
	}
}
