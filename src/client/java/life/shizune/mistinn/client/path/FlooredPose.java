package life.shizune.mistinn.client.path;

import com.mojang.blaze3d.vertex.PoseStack;
import life.shizune.mistinn.client.anim.Clip;
import life.shizune.mistinn.client.anim.Poser;
import life.shizune.mistinn.path.Floored;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/**
 * How a hunter put on their back in a fight is drawn: their own three takes, not a dying fall hurried through. Going
 * over ({@code floored/<how>_fall}, from the tick the blow lands), lying there for as long as it lasts
 * ({@code _held}, a loop), and getting up ({@code _rise}, the last {@link Floored#RISE_TICKS}). {@code how} is
 * {@code pinned} under one who stands on them and {@code felled} when they were only knocked over.
 */
public final class FlooredPose {
	/** Ticks over which lying is blended in after the fall, and the rise after lying. */
	private static final float INTO_HELD = 4.0F;
	private static final float INTO_RISE = 3.0F;
	/** Ticks over which the going over takes them from however they stood: the blow is sudden, not a cut. */
	private static final float INTO_FALL = 2.0F;

	/**
	 * Two takes and how far the second has taken over from the first (0 to 1), each at its own place (0 to 1); and how
	 * far the whole of it has taken them over from how they stood (0 to 1).
	 */
	public record Shown(Clip from, float fromAt, Clip to, float toAt, float weight, float taken) {
	}

	private FlooredPose() {
	}

	/** What is drawn of them now, null when they have no takes of their own (then the old fall is used). */
	public static @Nullable Shown sample(final Player player, final Floored.State state, final float partial) {
		String how = state.pinned() ? "floored/pinned" : "floored/felled";
		Clip fall = Clip.find(how + "_fall");
		Clip held = Clip.find(how + "_held");
		Clip rise = Clip.find(how + "_rise");
		if (fall == null || held == null || rise == null) {
			return null;
		}
		float at = Math.max(0.0F, player.level().getGameTime() - state.since() + partial);
		float left = state.ticks() - at;
		float falls = fall.number("length", 16.0F);
		float holds = held.number("length", 40.0F);
		float lain = at - falls;
		float taken = Mth.clamp((at + 1.0F) / INTO_FALL, 0.0F, 1.0F);
		Clip before = lain < 0.0F ? fall : held;
		float beforeAt = lain < 0.0F ? at / falls : lain % holds / holds;
		if (left <= Floored.RISE_TICKS) {
			float rising = Floored.RISE_TICKS - Math.max(0.0F, left);
			return new Shown(before, beforeAt, rise, rising / Floored.RISE_TICKS, Mth.clamp(rising / INTO_RISE, 0.0F, 1.0F), taken);
		}
		if (lain < 0.0F) {
			return new Shown(fall, beforeAt, fall, beforeAt, 0.0F, taken);
		}
		return new Shown(fall, 1.0F, held, beforeAt, Mth.clamp(lain / INTO_HELD, 0.0F, 1.0F), 1.0F);
	}

	/**
	 * How far they have lifted themself off their back while they lie, in degrees: nothing while going over or getting
	 * up, which the eye follows by its own arc.
	 */
	public static float heaved(final Player player, final Floored.State state, final float partial) {
		Shown shown = sample(player, state, partial);
		Clip held = Clip.find((state.pinned() ? "floored/pinned" : "floored/felled") + "_held");
		if (shown == null || held == null || shown.from() == shown.to()) {
			return 0.0F;
		}
		// lying, as far as lying has taken over from the fall; getting up out of a heave, as far as it has not yet been left
		if (shown.to() == held) {
			return Mth.clamp(held.at("root.pitch", shown.toAt()) + 90.0F, 0.0F, 60.0F) * shown.weight();
		}
		return shown.from() == held ? Mth.clamp(held.at("root.pitch", shown.fromAt()) + 90.0F, 0.0F, 60.0F) * (1.0F - shown.weight()) : 0.0F;
	}

	public static void root(final Shown shown, final PoseStack pose, final float scale) {
		Poser.root(mix(shown, "root.x"), mix(shown, "root.y"), mix(shown, "root.z"), mix(shown, "root.yaw"), mix(shown, "root.roll"), mix(shown, "root.pitch"),
			Mth.lerp(shown.weight(), shown.from().number("pivot", 0.0F), shown.to().number("pivot", 0.0F)), pose, 1, scale);
	}

	public static void limbs(final Shown shown, final HumanoidModel<?> model) {
		Poser.limbs(shown.from(), shown.fromAt(), model, 1, shown.taken());
		if (shown.weight() > 0.0F) {
			Poser.limbs(shown.to(), shown.toAt(), model, 1, shown.weight() * shown.taken());
		}
	}

	private static float mix(final Shown shown, final String track) {
		return shown.taken() * Mth.lerp(shown.weight(), shown.from().at(track, shown.fromAt()), shown.to().at(track, shown.toAt()));
	}
}
