package life.shizune.mistinn.client.enemy;

import life.shizune.mistinn.enemy.StaggerService;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

/**
 * The staggers that look like more than a rock back on the heels ({@link StaggerService.Way}).
 *
 * <p>翻肚: a spider knocked out of its leap turns over as it falls and lies on its back, its legs drawn in and kicking,
 * until it gets a foot down and heaves itself over again.
 *
 * <p>斧頭卡住: whoever's axe is fast in a tree has both hands on it and pulls, plants a foot against the trunk and pulls
 * again, and staggers back when it comes.
 *
 * <p>撞暈: a beast that ran its head into a wall is thrown back on its haunches, then stands with its legs apart and its
 * head hanging, swinging from side to side, and shakes it clear at the end.
 */
final class StaggerPose {
	/** How it is staggered, for how long it has been, in ticks, and how long there is to go. */
	private record Held(StaggerService.Way way, float since, float left) {
	}

	private static final RenderStateDataKey<Held> KEY = RenderStateDataKey.create(() -> "mistinn:stagger_pose");
	private static final float GOES_OVER = 6.0F;
	private static final float COMES_BACK = 9.0F;
	/** One pull at an axe to the next, and how long before the end it comes loose. */
	private static final float TUG = 14.0F;
	private static final float COMES_LOOSE = 9.0F;
	/** The height a spider's body hangs at in its model, and how far it is from there to the ground lying on its back. */
	private static final float MIDDLE = 15.0F;
	private static final float DROP = 5.0F;
	private static final String[] LEGS = {"hind_leg", "middle_hind_leg", "middle_front_leg", "front_leg"};

	private StaggerPose() {
	}

	static void extract(final LivingEntity entity, final LivingEntityRenderState state, final float partialTicks) {
		StaggerService.Stagger stagger = entity.getAttached(StaggerService.STAGGER);
		if (stagger == null || stagger.way() == StaggerService.Way.ROCKED) {
			state.setData(KEY, null);
			return;
		}
		float since = entity.level().getGameTime() - stagger.start() + partialTicks;
		state.setData(KEY, since >= 0.0F && since < stagger.length() ? new Held(stagger.way(), since, stagger.length() - since) : null);
	}

	/** Poses it, and returns whether it has a pose of its own: one that does is not rocked back as others are. */
	static boolean pose(final EnemyBones bones, final LivingEntityRenderState state, final float time) {
		Held held = state.getData(KEY);
		if (held == null) {
			return false;
		}
		switch (held.way()) {
			case ON_ITS_BACK -> onItsBack(bones, held, time);
			case AXE_STUCK -> axeStuck(bones, held);
			case DAZED -> dazed(bones, held);
			default -> {
				return false;
			}
		}
		return true;
	}

	private static void axeStuck(final EnemyBones bones, final Held held) {
		float in = Mth.smoothstep(Math.min(1.0F, held.since() / 4.0F));
		float out = 1.0F - Mth.smoothstep(Mth.clamp((COMES_LOOSE - held.left()) / COMES_LOOSE, 0.0F, 1.0F));
		float hold = in * out;
		// a quick heave and a slower giving way again
		float beat = held.since() % TUG / TUG;
		float heave = hold * (beat < 0.35F ? Mth.smoothstep(beat / 0.35F) : 1.0F - Mth.smoothstep((beat - 0.35F) / 0.65F));
		// free all at once, and over backwards with it
		float loose = held.left() < COMES_LOOSE ? Mth.sin(Mth.PI * (1.0F - held.left() / COMES_LOOSE)) : 0.0F;
		float back = 0.08F * hold + 0.16F * heave + 0.30F * loose;
		bones.lean(-back, 0.0F, 0.0F, 0.0F);
		float foot = hold * Mth.smoothstep(Mth.clamp((held.since() - 1.6F * TUG) / 5.0F, 0.0F, 1.0F));
		// the hands stay where the axe is while the body goes back from it
		float reach = -0.82F + back - 0.20F * heave;
		bones.set("right_arm", reach, -0.32F, 0.0F, hold);
		bones.set("left_arm", reach + 0.05F, 0.55F, 0.0F, hold);
		bones.set("right_leg", Mth.lerp(foot, 0.30F + back, -0.95F + back), 0.0F, 0.05F, Math.max(hold, loose));
		bones.set("left_leg", -0.22F * (1.0F - foot) + back, 0.0F, -0.05F, Math.max(hold, loose));
		bones.set("head", 0.12F + back * 0.6F - 0.3F * heave, 0.0F, 0.10F * heave, hold);
		bones.turn("right_arm", -0.9F * loose, 0.0F, 0.4F * loose);
		bones.turn("left_arm", -0.5F * loose, 0.0F, -0.8F * loose);
	}

	private static void dazed(final EnemyBones bones, final Held held) {
		float t = held.since();
		float struck = t < 3.0F ? Mth.smoothstep(t / 3.0F) : 1.0F - Mth.smoothstep(Math.min(1.0F, (t - 3.0F) / 9.0F));
		float hangs = Mth.smoothstep(Mth.clamp((t - 5.0F) / 9.0F, 0.0F, 1.0F)) * Mth.smoothstep(Math.min(1.0F, held.left() / 10.0F));
		// slow and wide at first, dying away; then a quick shake to clear it
		float swing = hangs * (0.42F - 0.004F * t) * Mth.sin(t * 0.30F);
		float shake = held.left() < 16.0F ? 0.34F * Mth.sin(Mth.PI * held.left() / 16.0F) * Mth.sin(t * 1.9F) : 0.0F;
		bones.lean(-0.20F * struck, 0.05F * hangs * Mth.sin(t * 0.30F - 0.9F), 0.0F, -2.0F * struck);
		bones.turn("neck", -0.25F * struck + 0.16F * hangs, swing * 0.5F, 0.0F);
		bones.turn("head", -0.35F * struck + 0.26F * hangs, swing + shake, 0.45F * swing - shake * 0.4F);
		bones.turn("mouth", 0.35F * struck + 0.16F * hangs, 0.0F, 0.0F);
		bones.turn("right_ear", 0.0F, 0.0F, 0.5F * hangs - shake);
		bones.turn("left_ear", 0.0F, 0.0F, -0.5F * hangs - shake);
		// legs set wide to stay up on
		bones.turn("right_front_leg", -0.42F * struck, 0.0F, 0.13F * hangs);
		bones.turn("left_front_leg", -0.30F * struck, 0.0F, -0.13F * hangs);
		bones.turn("right_hind_leg", 0.20F * struck, 0.0F, 0.10F * hangs);
		bones.turn("left_hind_leg", 0.20F * struck, 0.0F, -0.10F * hangs);
	}

	private static void onItsBack(final EnemyBones bones, final Held held, final float time) {
		float over = Mth.smoothstep(Math.min(1.0F, held.since() / GOES_OVER)) * Mth.smoothstep(Math.min(1.0F, held.left() / COMES_BACK));
		// it kicks hardest at first and once more to throw itself over
		float kicks = over * (0.10F + 0.22F * Math.max(0.0F, 1.0F - held.since() / 24.0F) + 0.22F * Math.max(0.0F, 1.0F - held.left() / 20.0F));
		float sway = 0.07F * over * Mth.sin(time * 0.55F);
		float roll = Mth.PI * over + sway;
		// a cave spider is the same model drawn smaller, all but where its root stands
		float size = bones.root.yScale;
		bones.root.zRot += roll;
		bones.root.x += size * MIDDLE * Mth.sin(roll);
		bones.root.y += size * (MIDDLE * (1.0F - Mth.cos(roll)) + DROP * over - 5.0F * Mth.sin(over * Mth.PI));
		for (int i = 0; i < LEGS.length; i++) {
			float curl = 0.62F * over;
			bones.turn("right_" + LEGS[i], 0.0F, 0.0F, -curl + kicks * Mth.sin(time * 1.15F + i * 2.1F));
			bones.turn("left_" + LEGS[i], 0.0F, 0.0F, curl + kicks * Mth.sin(time * 1.05F + i * 2.6F + 1.3F));
		}
		bones.turn("head", -0.35F * over + kicks * 0.6F * Mth.sin(time * 0.8F), 0.0F, 0.0F);
	}
}
