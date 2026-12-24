package life.shizune.mistinn.client.anim;

import java.util.HashMap;
import java.util.Map;
import life.shizune.mistinn.client.flow.FlowClient;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;

/**
 * 連段: a weapon's light swings follow one another. Each swing seen to begin on a body is the next of its branch's chain
 * while the last is still being brought home, and the first again after a rest; it sets out from wherever the last had
 * the body. Only the picture changes from one to the next: reach, damage and timing are the branch's own.
 */
public final class SwingChain {
	/** How long after a swing has come home the next is still the chain's, in ticks. */
	private static final float REST = 6.0F;
	/** How long a swing takes to let go of the pose the last one had, in ticks. */
	private static final float LET_GO = 1.5F;

	/** A swing under way: which of the chain, since when (game time), and how fast it is played against the branch's own pace. */
	private record Swing(LivingEntity.SwingDescription seen, WeaponStyle style, InteractionHand hand, int step, double start, float pace, @Nullable Clip from, float fromTick) {
		float tick(final double now) {
			return (float) (now - this.start) * this.pace;
		}
	}

	private static final Map<Integer, Swing> SWINGS = new HashMap<>();
	/** For the frame sheets only: which of the chain {@link WeaponSwings#preview} freezes. */
	public static int previewStep;

	private SwingChain() {
	}

	/** Leaving a world: nothing carries over to whoever has the same id in the next. */
	public static void forgetAll() {
		SWINGS.clear();
	}

	/** The light swing this body is in, or null. */
	public static @Nullable Blow sample(final LivingEntity entity, final float partial) {
		Swing swing = track(entity, partial);
		if (WeaponSwings.preview >= 0.0F) {
			WeaponStyle style = swing == null ? null : swing.style();
			// one further on in the chain sets out from the last one, struck as soon as it could be
			return style == null ? null : blow(entity, swing, WeaponSwings.clip(style, previewStep), WeaponSwings.preview * style.swingTicks,
				previewStep > 0 ? WeaponSwings.clip(style, previewStep - 1) : null, style.swingTicks + 1.0F);
		}
		if (swing == null) {
			return null;
		}
		return blow(entity, swing, WeaponSwings.clip(swing.style(), swing.step()), tick(entity, swing, partial), swing.from(), swing.fromTick());
	}

	/** The branch of the light swing this body was last seen in, or null. */
	public static @Nullable WeaponStyle style(final LivingEntity entity) {
		Swing swing = SWINGS.get(entity.getId());
		return swing == null ? null : swing.style();
	}

	/** The clip of the light swing under way and where in it, for what is begun out of it; null when there is none. */
	public static FlowClient.@Nullable Before under(final LivingEntity entity) {
		Swing swing = track(entity, 0.0F);
		return swing == null || swing.style() != WeaponStyle.DRAW ? null : new FlowClient.Before(WeaponSwings.clip(swing.style(), swing.step()), swing.tick(now()));
	}

	/** Which of the chain this body is in, or -1. */
	public static int step(final LivingEntity entity) {
		Swing swing = SWINGS.get(entity.getId());
		return swing == null ? -1 : swing.step();
	}

	private static Blow blow(final LivingEntity entity, final Swing swing, final Clip clip, final float tick, final @Nullable Clip from, final float fromTick) {
		float in = from == null ? Blow.smooth(tick / clip.number("blend_in", 1.5F)) : 1.0F;
		int side = (entity.getMainArm() == HumanoidArm.RIGHT) == (swing.hand() == InteractionHand.MAIN_HAND) ? 1 : -1;
		return new Blow(clip, tick, from, fromTick, Blow.smooth(tick / LET_GO), in, true, 0.0F, side);
	}

	private static float tick(final Entity entity, final Swing swing, final float partial) {
		float tick = Math.max(0.0F, swing.tick(now() + (double) partial));
		// the local hunter's blow catches a moment in what it meets
		return entity == Minecraft.getInstance().player ? HitStop.progress(tick / swing.style().swingTicks) * swing.style().swingTicks : tick;
	}

	private static long now() {
		Minecraft mc = Minecraft.getInstance();
		return mc.level == null ? 0L : mc.level.getGameTime();
	}

	private static @Nullable Swing track(final LivingEntity entity, final float partial) {
		double now = now() + (double) partial;
		Swing last = SWINGS.get(entity.getId());
		LivingEntity.SwingDescription seen = entity.isSwinging() ? entity.getCurrentSwing() : null;
		// each swing begun is a new description of it, equal to the last or not
		if (seen != null && (last == null || seen != last.seen())) {
			WeaponStyle style = WeaponStyle.of(entity.getItemInHand(seen.hand()));
			if (style == null) {
				SWINGS.remove(entity.getId());
				return null;
			}
			float pace = style.swingTicks / (float) Math.max(1, seen.durationTicks());
			// one come upon part of the way through is taken up where it is; one begun out of the last reads as 1, not 0
			float shown = entity.getSwingAnimation(1.0F);
			float gone = shown > 0.999F ? 0.0F : shown * seen.durationTicks();
			double start = gone > 1.5F ? now() - gone : now();
			boolean follows = last != null && last.style() == style && last.hand() == seen.hand() && start >= last.start()
				&& last.tick(start) < length(last) + REST;
			boolean under = follows && last.tick(start) < length(last);
			// a long sword's swing may come out of a move of its own instead
			FlowClient.Before before = style == WeaponStyle.DRAW ? FlowClient.swung(entity) : null;
			before = under ? new FlowClient.Before(WeaponSwings.clip(style, last.step()), last.tick(start)) : before;
			last = new Swing(seen, style, seen.hand(), follows ? (last.step() + 1) % WeaponSwings.steps(style) : 0, start, pace,
				before == null ? null : before.clip(), before == null ? 0.0F : before.tick());
			SWINGS.put(entity.getId(), last);
		}
		if (last == null) {
			return null;
		}
		float tick = last.tick(now);
		if (tick < -2.0F || tick > length(last) + REST || !entity.isAlive()) {
			SWINGS.remove(entity.getId());
			return null;
		}
		// put away, or grown into something else, it is over; the place in the chain is kept a moment
		return tick >= length(last) && WeaponSwings.preview < 0.0F || WeaponStyle.of(entity.getItemInHand(last.hand())) != last.style() ? null : last;
	}

	private static float length(final Swing swing) {
		return Mth.ceil(WeaponSwings.clip(swing.style(), swing.step()).number("length", swing.style().swingTicks));
	}
}
