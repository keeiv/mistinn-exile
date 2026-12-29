package life.shizune.mistinn.client.trap;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.HashMap;
import java.util.Map;
import life.shizune.mistinn.client.anim.AirPose;
import life.shizune.mistinn.client.anim.Carry;
import life.shizune.mistinn.client.anim.DrawPose;
import life.shizune.mistinn.client.anim.Grasp;
import life.shizune.mistinn.client.duel.DuelStage;
import life.shizune.mistinn.client.edge.SharpenPose;
import life.shizune.mistinn.client.gear.HungLayer;
import life.shizune.mistinn.client.view.OwnBody;
import life.shizune.mistinn.client.view.RunPose;
import life.shizune.mistinn.hunt.Trap;
import life.shizune.mistinn.trap.TrapItem;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * 埋樁: a hunter goes down on one knee over a trap and works it into the ground with both hands on it: wound back, then
 * brought round with the whole of their weight over it, and it is lower by that much each time. Everything is in the pixels of
 * the body's model: x to the hunter's left, y down from the neck, z behind them.
 */
public final class SetPose {
	/** Down onto the knee, in pixels, and what a pixel of a hunter is in blocks. */
	private static final float DOWN = 4.0F;
	private static final float PIXEL = 0.9375F / 16.0F;
	private static final float HIP = 12.0F;
	/** Where the ground is once they are down. */
	private static final float GROUND = 24.0F - DOWN;
	/** Ticks to go down, and to get up. */
	private static final float EASE = 5.0F;
	private static final float UNSEEN = 5.0F;
	/** The kneeling foot behind, and the standing one before and out to the side, from their hips. */
	private static final Vector3f BEHIND = new Vector3f(0.0F, 6.0F, 6.0F);
	private static final Vector3f BEFORE = new Vector3f(3.2F, 8.0F, -5.2F);
	/** How far over it the back is bent (radians), and how much more as they lean on it. */
	private static final float BENT = 0.5F;
	private static final float LEANT = 0.14F;
	/** The middle of what they set, before them on the ground, and how large a pixel of a block is in theirs. */
	private static final float AHEAD = -10.6F;
	/** The same in their own view, where nearer would be right under the eye. */
	private static final float OWN_AHEAD = -14.6F;
	private static final float BLOCK = 1.0F / 0.9375F;
	/** Where its bar is held, out from the middle and up, in the pixels of its block; a reel has none, and is taken round its middle. */
	private static final float GRIP_OUT = 6.4F;
	private static final float REEL_OUT = 2.7F;
	private static final float GRIP_UP = 7.0F;
	/** How far over the ground it stands before the first stroke, and how far one is wound back and brought round (radians). */
	private static final float STANDS = 4.4F;
	private static final float ROUND = 0.42F;
	/** The share of a stroke in which they rest on it, and by which they have wound back. */
	private static final float RESTED = 0.18F;
	private static final float WOUND = 0.62F;
	/** Ticks what they carry takes from the hand to the ground. */
	private static final float BRINGS = 7.0F;
	/** Where the eye goes: down and forward, in blocks. */
	private static final float EYE_DOWN = 0.08F;
	private static final float EYE_AHEAD = 0.02F;

	/** One hunter at it, in one frame: how far down they are, how many ticks they have been at it, which hand had it, and whether it is still theirs to hold. */
	public static final class State {
		private final float weight;
		private final float ticks;
		private final int side;
		private final boolean out;
		private final Trap trap;
		private final ItemStackRenderState item = new ItemStackRenderState();
		private final Matrix4f at = new Matrix4f();

		private State(final float weight, final float ticks, final int side, final boolean out, final Trap trap) {
			this.weight = weight;
			this.ticks = ticks;
			this.side = side;
			this.out = out;
			this.trap = trap;
		}

		public boolean out() {
			return this.out;
		}

		public ItemStackRenderState item() {
			return this.item;
		}

		/** Where it is drawn, from the body's model to its own, in blocks. */
		public Matrix4f at() {
			return this.at;
		}
	}

	private static final class Work {
		private float weight;
		private float ticks;
		private int side = 1;
		private Trap trap = Trap.SINKSTAKE;
		private float last = Float.NaN;
	}

	private static final RenderStateDataKey<State> KEY = RenderStateDataKey.create(() -> "mistinn:set");
	private static final Map<Integer, Work> WORKS = new HashMap<>();

	private SetPose() {
	}

	/** Leaving a world: nothing carries over to whoever has the same id in the next. */
	public static void forgetAll() {
		WORKS.clear();
	}

	public static @Nullable State of(final HumanoidRenderState state) {
		return state.getData(KEY);
	}

	/** Whether this body is setting one now. */
	public static boolean sets(final @Nullable Avatar entity) {
		return entity != null && entity.isUsingItem() && entity.getUseItem().getItem() instanceof TrapItem;
	}

	/** Whether the hunter at this screen is on their knee over one, and so goes nowhere. */
	public static boolean kneeling() {
		return sets(Minecraft.getInstance().player);
	}

	/** Takes a hunter at it into their state; everything else that would have their arms and legs lets go of them. */
	public static void extract(final Avatar entity, final AvatarRenderState state) {
		state.setData(KEY, null);
		boolean at = sets(entity) && state.getData(DuelStage.KEY) == null;
		Work work = WORKS.get(entity.getId());
		if (work == null) {
			if (!at) {
				return;
			}
			if (WORKS.size() > 256) {
				WORKS.clear();
			}
			work = new Work();
			WORKS.put(entity.getId(), work);
		}
		float gone = state.ageInTicks - work.last;
		boolean first = !(Math.abs(gone) < UNSEEN);
		float dt = first ? 0.0F : Mth.clamp(gone, 0.0F, 2.0F);
		if (first || gone > 0.0F) {
			work.last = state.ageInTicks;
		}
		if (at) {
			work.side = entity.getUsedItemHand().asArm(state.mainArm) == HumanoidArm.RIGHT ? 1 : -1;
			work.ticks = state.ticksUsingItem;
			work.trap = ((TrapItem) entity.getUseItem().getItem()).trap();
		}
		work.weight = Mth.clamp(work.weight + (at ? dt : -dt) / EASE, 0.0F, 1.0F);
		if (work.weight <= 0.0F && !at) {
			WORKS.remove(entity.getId());
			return;
		}
		State made = new State(Mth.smoothstep(work.weight), work.ticks, work.side, at, work.trap);
		state.setData(KEY, made);
		state.isCrouching = false;
		state.walkAnimationSpeed *= 1.0F - made.weight;
		state.isUsingItem = false;
		// the shoulders come round to what they look at
		state.bodyRot += state.yRot * made.weight;
		state.yRot *= 1.0F - made.weight;
		state.setData(RunPose.KEY, null);
		state.setData(Carry.KEY, null);
		state.setData(DrawPose.KEY, null);
		state.setData(AirPose.KEY, null);
		state.setData(Grasp.KEY, null);
		if (at) {
			Minecraft.getInstance().getItemModelResolver().updateForLiving(made.item, entity.getUseItem(), ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, entity);
			(work.side > 0 ? state.rightHandItemState : state.leftHandItemState).clear();
		}
	}

	/** The body goes down on its knee. */
	public static float root(final AvatarRenderState state) {
		State work = state.getData(KEY);
		return work == null ? 0.0F : -DOWN * PIXEL * work.weight;
	}

	/** How far through its stroke the work is, 0 as the last one ended to 1 as this one does; and how much of the whole has gone in. */
	private static float[] stroke(final float ticks, final Trap trap) {
		int strokes = TrapItem.strokes(trap);
		float at = (ticks - TrapItem.FIRST) / TrapItem.STROKE + 1.0F;
		float p = at <= 0.0F ? 0.0F : at - Mth.floor(at);
		float press = Mth.clamp((p - WOUND) / (1.0F - WOUND), 0.0F, 1.0F);
		return new float[] {p, Mth.clamp(Mth.floor(at) + press * press, 0.0F, strokes) / strokes, press * press};
	}

	/** Lays the whole body, over whatever pose it had. */
	public static void limbs(final HumanoidRenderState state, final HumanoidModel<?> model) {
		State work = state.getData(KEY);
		if (work == null) {
			return;
		}
		boolean own = Boolean.TRUE.equals(state.getData(OwnBody.KEY));
		float w = work.weight;
		float[] stroke = stroke(work.ticks, work.trap);
		float back = Mth.smoothstep(Mth.clamp((stroke[0] - RESTED) / (WOUND - RESTED), 0.0F, 1.0F));
		float press = stroke[2];
		// wound back as far as it was brought round, and round again
		float turn = work.side * ROUND * (1.0F - 2.0F * back + 2.0F * press);
		ModelPart holds = work.side > 0 ? model.rightArm : model.leftArm;
		Matrix4f held = work.out ? HungLayer.model(work.item) : null;
		Matrix4f rest = held == null ? null : SharpenPose.resting(holds, work.side, held);
		float lean = BENT + LEANT * (press - 0.5F * back);
		Vector3f neck = new Vector3f(0.0F, HIP - HIP * Mth.cos(lean), -HIP * Mth.sin(lean));
		Quaternionf bent = new Quaternionf().rotationX(lean).rotateY(turn * 0.35F);
		SharpenPose.lay(model.body, neck, bent, w);
		for (ModelPart arm : new ModelPart[] {model.rightArm, model.leftArm}) {
			SharpenPose.move(arm, bent.transform(new Vector3f(arm == model.rightArm ? -5.0F : 5.0F, 2.0F, 0.0F)).add(neck), w);
		}
		// the knee on the side of the hand that carried it goes down
		ModelPart knelt = work.side > 0 ? model.rightLeg : model.leftLeg;
		ModelPart stood = work.side > 0 ? model.leftLeg : model.rightLeg;
		SharpenPose.fold(knelt, -work.side * 1.9F, BEHIND, new Vector3f(0.0F, 1.0F, -1.0F), w);
		SharpenPose.fold(stood, work.side * 1.9F, new Vector3f(work.side * BEFORE.x, BEFORE.y, BEFORE.z), new Vector3f(work.side * 0.35F, -0.4F, -1.0F), w);
		float brought = work.out ? Mth.smoothstep(Mth.clamp(work.ticks / BRINGS, 0.0F, 1.0F)) : 1.0F;
		float high = STANDS * (1.0F - stroke[1]) + 0.5F * back * (1.0F - press);
		Vector3f foot = new Vector3f(0.0F, GROUND - high, own ? OWN_AHEAD : AHEAD);
		Quaternionf upright = new Quaternionf().rotationX(Mth.PI).rotateY(turn);
		for (ModelPart arm : new ModelPart[] {model.rightArm, model.leftArm}) {
			int side = arm == model.rightArm ? 1 : -1;
			Vector3f grip = upright.transform(new Vector3f(-side * (work.trap == Trap.STORMWIRE ? REEL_OUT : GRIP_OUT), GRIP_UP, 0.0F).mul(BLOCK)).add(foot);
			SharpenPose.reach(arm, side, grip, brought * w);
		}
		if (rest != null) {
			Vector3f from = rest.getTranslation(new Vector3f());
			Matrix4f to = new Matrix4f().translation(new Vector3f(foot).div(16.0F)).rotate(upright).scale(BLOCK).translate(-0.5F, 0.0F, -0.5F);
			float size = Mth.lerp(brought, rest.getScale(new Vector3f()).x, BLOCK);
			Quaternionf turned = rest.getNormalizedRotation(new Quaternionf()).slerp(upright, brought);
			work.at.translation(from.lerp(to.getTranslation(new Vector3f()), brought)).rotate(turned).scale(size);
		}
		SharpenPose.move(model.head, neck, w);
		DrawPose.turn(model.head, DrawPose.of(model.head).slerp(new Quaternionf().rotationX(0.85F), own ? 0.0F : w));
	}

	/** First person: takes the eye down and forward with the body, along the axes of a view that looks {@code pitch} degrees down. */
	public static void eye(final PoseStack view, final Player player, final float pitch) {
		Work work = WORKS.get(player.getId());
		if (work == null || !OwnBody.active()) {
			return;
		}
		float down = Mth.smoothstep(work.weight);
		float cos = Mth.cos(pitch * Mth.DEG_TO_RAD);
		float sin = Mth.sin(pitch * Mth.DEG_TO_RAD);
		view.translate(0.0F, (EYE_DOWN * cos - EYE_AHEAD * sin) * down, (EYE_AHEAD * cos + EYE_DOWN * sin) * down);
	}
}
