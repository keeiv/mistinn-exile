package life.shizune.mistinn.client.gear;

import java.util.Map;
import java.util.WeakHashMap;
import life.shizune.mistinn.client.death.DeathScene;
import life.shizune.mistinn.client.move.RollClient;
import life.shizune.mistinn.client.team.DownPose;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Avatar;

/**
 * How one body's tail moves: as one soft weight, not joint by joint. Two swings carry it, the whole of it from the root and
 * the far half after that, a little late, and what lies between is one even bend. A turn leaves it behind, a blow whips it
 * round, a run stretches it out, a fall sends it up. Left alone it hangs all but still; once in some minutes it flicks.
 *
 * <p>Angles are in degrees and told against how it hangs at rest: {@code lift} up, {@code side} towards the left.
 */
final class TailMotion {
	/** What the renderer needs of it: the tail, and how far into the tick this frame is. */
	record Frame(TailMotion tail, float partial) {
	}

	static final RenderStateDataKey<Frame> KEY = RenderStateDataKey.create(() -> "mistinn:fox_tail");
	private static final Map<Avatar, TailMotion> TAILS = new WeakHashMap<>();

	private static final int N = TailShape.JOINTS.length;
	/** How much of the far half's swing each joint takes. */
	private static final float[] SHARE = {0.0F, 0.08F, 0.25F, 0.5F, 0.75F, 0.92F, 1.0F};
	/** How firmly the root and the far half are drawn to where they belong, and what is left of their speed after a tick. */
	private static final float FIRM = 0.2F;
	private static final float LOOSE = 0.11F;
	private static final float ROOT_KEEPS = 0.6F;
	private static final float FAR_KEEPS = 0.72F;
	/** Ticks a hunter stays roused after a blow, given or taken. */
	private static final float ROUSED = 90.0F;
	/** The least ticks between two things it does of itself, and how many more it may take. */
	private static final int PEACE = 2400;
	private static final int PEACE_MORE = 2400;
	/** Which way it leaves the belt, from straight down, and how much further up its middle points when fully curled. */
	private static final float LEAVES = TailShape.JOINTS[0].bend();
	private static final float CURLS = 62.0F;

	/** What it does of itself: a flick of the far half, or a slow look to one side. */
	private enum Habit {
		FLICK(22),
		SWEEP(64);

		private final int ticks;

		Habit(final int ticks) {
			this.ticks = ticks;
		}
	}

	/** One swing: how it stands, how it stood a tick ago and how fast it goes. */
	private static final class Swing {
		private float at;
		private float was;
		private float speed;

		void still() {
			this.at = 0.0F;
			this.was = 0.0F;
			this.speed = 0.0F;
		}

		void to(final float goal, final float firm, final float wind, final float blown, final float keeps, final float least, final float most) {
			this.speed = (this.speed + firm * (goal - this.at) + wind * (blown - this.at)) * keeps;
			this.at = Mth.clamp(this.at + this.speed, least, most);
		}

		float now(final float partial) {
			return Mth.lerp(partial, this.was, this.at);
		}
	}

	private final Swing rootLift = new Swing();
	private final Swing rootSide = new Swing();
	private final Swing farLift = new Swing();
	private final Swing farSide = new Swing();
	private final Swing[] swings = {this.rootLift, this.rootSide, this.farLift, this.farSide};
	/** How much of its curl it has left: a wind or a stretched body pulls it straight. */
	private final Swing curl = new Swing();
	private final RandomSource random;
	private int tick = Integer.MIN_VALUE;
	private float yaw;
	/** How the body part stood when last drawn, and at the tick before: a blow turns it, not the body itself. */
	private float drawnYaw;
	private float drawnPitch;
	private float twist;
	private float lean;
	private float roll;
	/** 1 in the thick of a fight, 0 at peace; and how far the fur stands up. */
	private float roused;
	private float puff;
	private float puffWas;
	private float air;
	private Habit habit = Habit.FLICK;
	private int habitAge = Habit.FLICK.ticks;
	private int nextHabit;
	private float habitSide = 1.0F;

	private TailMotion(final int seed) {
		this.random = RandomSource.create(seed);
		this.nextHabit = PEACE / 2 + this.random.nextInt(PEACE_MORE);
		this.curl.at = 1.0F;
		this.curl.was = 1.0F;
	}

	/** Brings this body's tail up to its present tick and hands it to the renderer. */
	static void follow(final Avatar body, final AvatarRenderState state, final float partial) {
		TailMotion tail = TAILS.computeIfAbsent(body, b -> new TailMotion(b.getId()));
		int behind = body.tickCount - tail.tick;
		if (behind < 0 || behind > 20) {
			tail.settle(body);
		} else if (behind > 0) {
			tail.step(body, state);
			// a tick or two nobody saw: let it run on, the body as it is
			for (int i = 1; i < Math.min(behind, 4); i++) {
				tail.step(body, state);
			}
		}
		tail.tick = body.tickCount;
		state.setData(KEY, new Frame(tail, partial));
	}

	private void settle(final Avatar body) {
		for (Swing swing : this.swings) {
			swing.still();
		}
		this.air = 0.0F;
		this.yaw = body.yBodyRot;
		this.twist = this.drawnYaw;
		this.lean = this.drawnPitch;
		this.roll = 0.0F;
	}

	private void step(final Avatar body, final AvatarRenderState state) {
		for (Swing swing : this.swings) {
			swing.was = swing.at;
		}
		this.curl.was = this.curl.at;
		this.puffWas = this.puff;

		// ── What the body did since the last tick ────────────
		float strike = Mth.wrapDegrees(this.drawnYaw - this.twist);
		float turned = Mth.wrapDegrees(body.yBodyRot - this.yaw) + strike;
		float leaned = Mth.wrapDegrees(this.drawnPitch - this.lean);
		RollClient.Pose rolling = state.getData(RollClient.KEY);
		if (rolling != null) {
			leaned += 180.0F * Math.max(0.0F, rolling.t() - this.roll);
		}
		this.roll = rolling == null ? 0.0F : rolling.t();
		this.yaw = body.yBodyRot;
		this.twist = this.drawnYaw;
		this.lean = this.drawnPitch;
		turned = Mth.clamp(turned, -45.0F, 45.0F);
		leaned = Mth.clamp(leaned, -40.0F, 40.0F);

		boolean limp = !body.isAlive() || state.getData(DownPose.KEY) != null || state.getData(DeathScene.KEY) != null;
		boolean blow = Math.abs(strike) > 7.0F || body.isSwinging();
		if (blow || body.hurtTime > 0) {
			this.roused = 1.0F;
		}
		this.roused = Math.max(0.0F, this.roused - 1.0F / ROUSED);
		this.puff += ((body.hurtTime > 0 ? 1.0F : 0.35F * this.roused) - this.puff) * (body.hurtTime > 0 ? 0.5F : 0.08F);

		// ── The air it moves through ─────────────────────────
		double dx = body.getX() - body.xo;
		double dy = body.getY() - body.yo;
		double dz = body.getZ() - body.zo;
		float facing = body.yBodyRot * Mth.DEG_TO_RAD;
		float ahead = (float) (-Mth.sin(facing) * dx + Mth.cos(facing) * dz);
		float left = (float) (Mth.cos(facing) * dx + Mth.sin(facing) * dz);
		float up = body.onGround() ? 0.0F : (float) dy;
		// laid out flat, in the water or on the wing, its back is up and its feet are behind
		float flat = state.isFallFlying ? (90.0F + body.getXRot()) * Mth.DEG_TO_RAD : state.swimAmount * Mth.HALF_PI;
		float down = Mth.cos(flat) * up + Mth.sin(flat) * ahead;
		float back = Mth.cos(flat) * ahead - Mth.sin(flat) * up;
		float speed = Mth.sqrt(ahead * ahead + left * left + up * up);
		if (speed > 20.0F) {
			// put somewhere else altogether
			speed = 0.0F;
		}
		this.air += (Mth.clamp(speed * 0.85F - 0.03F, 0.0F, 0.65F) * (body.isInWater() ? 1.3F : 1.0F) - this.air) * 0.3F;
		float streams = Mth.clamp((float) Mth.atan2(back, down) * Mth.RAD_TO_DEG, 12.0F, 175.0F) - LEAVES - CURLS * this.curl.at;
		float blown = Mth.clamp((float) Mth.atan2(-left, Math.max(0.1F, Math.abs(back) + Math.abs(down))) * Mth.RAD_TO_DEG, -60.0F, 60.0F);

		// ── What it does of itself ───────────────────────────
		float pace = limp ? 0.0F : Math.min(1.0F, state.walkAnimationSpeed);
		this.habits(!limp && pace < 0.1F && this.roused == 0.0F && this.air < 0.1F);
		float stride = state.walkAnimationPos * 0.6662F;
		// it goes with the hips, as one, and dips at each footfall
		float side = 6.0F * pace * Mth.sin(stride);
		float farSide = 4.0F * pace * Mth.sin(stride - 0.5F);
		float farLift = 2.5F * pace * Mth.sin(stride * 2.0F + 0.8F);
		float lift = limp ? -38.0F : (state.isPassenger ? 34.0F : 0.0F) + 10.0F * this.roused - (state.isCrouching ? 8.0F : 0.0F);
		if (!limp && body.isUsingItem() && body.getUseItem().has(DataComponents.FOOD)) {
			// pleased
			side += 7.0F * Mth.sin(body.tickCount * 0.3F);
		}
		if (this.habitAge < this.habit.ticks) {
			float p = (float) this.habitAge / this.habit.ticks;
			float swell = Mth.sin(p * Mth.PI);
			if (this.habit == Habit.FLICK) {
				farSide += this.habitSide * 26.0F * swell * Mth.sin(p * 3.0F * Mth.PI);
			} else {
				side += this.habitSide * 14.0F * swell;
				farSide += this.habitSide * 10.0F * swell;
			}
		}

		// the turn leaves it behind, the far half the more
		this.rootSide.at -= turned * 0.4F;
		this.farSide.at -= turned * 0.75F;
		this.rootLift.at -= leaned * 0.4F;
		this.farLift.at -= leaned * 0.75F;
		this.rootSide.to(side, FIRM, this.air * 0.3F, blown, ROOT_KEEPS, -50.0F, 50.0F);
		this.rootLift.to(lift, FIRM, this.air * 0.3F, streams, ROOT_KEEPS, -80.0F, 80.0F);
		this.farSide.to(this.rootSide.at + farSide, LOOSE, this.air * 0.4F, blown, FAR_KEEPS, this.rootSide.at - 40.0F, this.rootSide.at + 40.0F);
		this.farLift.to(this.rootLift.at + farLift, LOOSE, this.air * 0.4F, streams, FAR_KEEPS, this.rootLift.at - 34.0F, this.rootLift.at + 34.0F);
		float curled = limp ? 0.35F : 1.0F - 0.75F * Math.max(Math.min(1.0F, flat / Mth.HALF_PI), Math.min(1.0F, this.air * 1.6F));
		this.curl.at += (curled - this.curl.at) * 0.12F;
	}

	/** Counts the minutes to the next small thing it does, as long as nothing else is going on. */
	private void habits(final boolean atPeace) {
		if (this.habitAge < this.habit.ticks) {
			this.habitAge++;
		} else if (--this.nextHabit <= 0 && atPeace) {
			this.nextHabit = PEACE + this.random.nextInt(PEACE_MORE);
			this.habit = Habit.values()[this.random.nextInt(Habit.values().length)];
			this.habitAge = 0;
			this.habitSide = this.random.nextBoolean() ? 1.0F : -1.0F;
		}
	}

	/** Which way joint {@code i} points in this frame, up and to the side. */
	private float lift(final int i, final float partial) {
		float rest = 0.0F;
		float curl = this.curl.now(partial);
		for (int j = 0; j <= i; j++) {
			// what is stretched still leaves the belt where it did
			rest += TailShape.JOINTS[j].bend() * (j == 0 ? 1.0F : curl);
		}
		return rest + Mth.lerp(SHARE[i], this.rootLift.now(partial), this.farLift.now(partial));
	}

	private float side(final int i, final float partial) {
		return Mth.lerp(SHARE[i], this.rootSide.now(partial), this.farSide.now(partial));
	}

	/** Sets the joints for this frame, and notes how the body they hang on stands: {@code stoop} is how far it leans in a crouch. */
	void pose(final ModelPart[] joints, final ModelPart body, final float partial, final float stoop) {
		this.drawnYaw = body.yRot * Mth.RAD_TO_DEG;
		this.drawnPitch = body.xRot * Mth.RAD_TO_DEG;
		float liftBefore = 0.0F;
		float sideBefore = 0.0F;
		for (int i = 0; i < N; i++) {
			float at = lift(i, partial);
			float beside = side(i, partial);
			joints[i].xRot = (at - liftBefore) * Mth.DEG_TO_RAD - (i == 0 ? 0.6F * stoop : 0.0F);
			// the first turns about the back it stands on, the rest about the one before
			joints[i].yRot = i == 0 ? beside * Mth.DEG_TO_RAD : 0.0F;
			joints[i].zRot = i == 0 ? 0.0F : -(beside - sideBefore) * Mth.DEG_TO_RAD;
			liftBefore = at;
			sideBefore = beside;
		}
		float stands = 1.0F + 0.1F * Mth.lerp(partial, this.puffWas, this.puff);
		joints[TailShape.LOW].xScale = stands;
		joints[TailShape.LOW].yScale = stands;
		joints[TailShape.LOW].zScale = stands;
	}

	/** What is tied to it hangs down whichever way it points, and swings after it. */
	void dangle(final ModelPart ribbons, final ModelPart player, final float partial) {
		float behind = (this.farLift.now(partial) - this.rootLift.now(partial)) * Mth.DEG_TO_RAD;
		float beside = (this.farSide.now(partial) - this.rootSide.now(partial)) * Mth.DEG_TO_RAD;
		float wind = 0.9F * this.air;
		ribbons.xRot = -lift(TailShape.NECK, partial) * Mth.DEG_TO_RAD + 0.7F * behind + wind;
		ribbons.zRot = -0.8F * beside;
		player.xRot = -lift(TailShape.MID, partial) * Mth.DEG_TO_RAD + 0.5F * behind + 0.7F * wind;
		player.zRot = -0.5F * beside;
	}
}
