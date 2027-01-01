package life.shizune.mistinn.client.path;

import life.shizune.mistinn.client.anim.Clip;
import life.shizune.mistinn.path.BladeBind;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/**
 * How a hunter whose blade is held is drawn ({@code anim/bound/*}). Each asking has its own take, named for what is
 * asked ({@code push}, {@code turn}, {@code slip}), and runs from the moment it is asked to the moment it would be
 * too late: the body gives a little more with every tick, so how long is left can be read off it. An answer takes
 * them out of one into the next; how it went has a take of its own ({@code counter}, {@code cut}, {@code heave}).
 * The one who holds them is drawn by the same clock ({@code anim/apostle/bind_*}).
 */
public final class BoundPose {
	public static final RenderStateDataKey<FlooredPose.Shown> KEY = RenderStateDataKey.create(() -> "mistinn:bound");
	/** The takes of what is asked, by what is asked, and of how it went, by how. */
	public static final String[] ASKED = {"push", "turn", "slip"};
	public static final String[] WENT = {"counter", "cut", "heave"};
	/** Ticks over which one take hands over to the next, the first takes them from however they stood, and the last lets them go. */
	public static final float CROSS = 4.0F;
	private static final float INTO = 3.0F;
	private static final float OUT = 3.0F;

	private BoundPose() {
	}

	/** How far through its time the present asking is, 0 to 1. */
	public static float pressed(final BladeBind.State state, final double now) {
		return Mth.clamp((float) (now - state.asked()) / state.window(), 0.0F, 1.0F);
	}

	/** How far through its time the present asking was when it was settled, 0 to 1. */
	public static float settledAt(final BladeBind.State state) {
		return Mth.clamp((float) (state.since() - state.asked()) / state.window(), 0.0F, 1.0F);
	}

	/** How far through its time the asking before this one was when it was answered, 0 to 1. */
	public static float answeredAt(final BladeBind.State state) {
		return Mth.clamp((float) state.waited() / state.window(), 0.0F, 1.0F);
	}

	/** What is drawn of them now, null when they are not held or the takes are missing. */
	public static FlooredPose.@Nullable Shown sample(final Player player, final float partial) {
		BladeBind.State state = BladeBind.get(player);
		if (state == null) {
			return null;
		}
		double now = player.level().getGameTime() + (double) partial;
		Clip hold = Clip.find("bound/" + ASKED[state.wanted() % ASKED.length]);
		if (hold == null) {
			return null;
		}
		if (state.outcome() == BladeBind.HELD) {
			float at = Math.max(0.0F, (float) (now - state.asked()));
			Clip before = state.index() > 0 ? Clip.find("bound/" + ASKED[state.key(state.index() - 1) % ASKED.length]) : null;
			float taken = state.index() == 0 ? Mth.clamp((at + 1.0F) / INTO, 0.0F, 1.0F) : 1.0F;
			return new FlooredPose.Shown(before == null ? hold : before, before == null ? 0.0F : answeredAt(state), hold, pressed(state, now),
				before == null ? 1.0F : Mth.clamp(at / CROSS, 0.0F, 1.0F), taken);
		}
		Clip after = state.outcome() <= WENT.length ? Clip.find("bound/" + WENT[state.outcome() - 1]) : null;
		if (after == null) {
			return null;
		}
		float at = Math.max(0.0F, (float) (now - state.since()));
		return new FlooredPose.Shown(hold, settledAt(state), after, Mth.clamp(at / after.number("length", BladeBind.AFTER), 0.0F, 1.0F),
			Mth.clamp(at / CROSS, 0.0F, 1.0F), Mth.clamp((BladeBind.AFTER - at) / OUT, 0.0F, 1.0F));
	}
}
