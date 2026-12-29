package life.shizune.mistinn.client.hunt;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Function;
import life.shizune.mistinn.hunt.BeastWind;
import life.shizune.mistinn.hunt.GreatBeast;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;

/**
 * A tired great beast ({@link BeastWind}), over whatever else its body does: its head hangs, its mouth is open, and its
 * whole trunk goes up and down with its breath. Stopped for breath the head goes nearly to the ground and the breath comes
 * quicker. A blow it throws takes most of it out again: it still strikes with all it has.
 */
final class WearyPose {
	/** Ticks to sink into it, and to be out of it. */
	private static final float SINKS = 16.0F;
	private static final float LIFTS = 12.0F;
	/** How far gone it is, tired and stopped; how much of it a blow leaves. */
	private static final float TIRED = 0.62F;
	private static final float STOPPED = 1.0F;
	private static final float STRIKING = 0.25F;
	/** How far a breath goes on each tick, tired and stopped, in turns. */
	private static final float BREATH = 1.0F / 30.0F;
	private static final float GASP = 1.0F / 17.0F;

	/** How far gone each beast is, and where in a breath, as it was last drawn. */
	private static final class Breath {
		private float gone;
		private float turn;
		private float drawn;
	}

	private static final Map<GreatBeast, Breath> BREATHS = new WeakHashMap<>();

	private WearyPose() {
	}

	/** Takes down how far gone this beast is now, and where in its breath. */
	static void extract(final GreatBeast beast, final GreatBeastRenderState state, final float now) {
		BeastWind.State wind = BeastWind.of(beast);
		Breath breath = BREATHS.get(beast);
		if (breath == null) {
			if (wind == BeastWind.State.FRESH) {
				state.weary = 0.0F;
				return;
			}
			breath = new Breath();
			breath.drawn = now;
			BREATHS.put(beast, breath);
		}
		float past = Mth.clamp(now - breath.drawn, 0.0F, 4.0F);
		breath.drawn = now;
		float to = wind == BeastWind.State.FRESH || state.drowse > 0.0F || state.sunk > 0.0F ? 0.0F : wind == BeastWind.State.STOPPED ? STOPPED : TIRED;
		if (state.move != 0) {
			to *= STRIKING;
		}
		breath.gone = Mth.approach(breath.gone, to, past / (to > breath.gone ? SINKS : LIFTS));
		breath.turn += past * (wind == BeastWind.State.STOPPED ? GASP : BREATH);
		state.weary = Mth.smoothstep(breath.gone);
		state.breath = breath.turn;
		if (wind == BeastWind.State.FRESH && breath.gone <= 0.0F) {
			BREATHS.remove(beast);
		}
	}

	/**
	 * What a body hangs its weariness on, whichever of these it has. One that lies along the ground ({@code low}) has no room
	 * to hang its head; one with neither neck nor jaw lets its arms down and sinks between its legs instead.
	 */
	record Body(ModelPart trunk, @Nullable ModelPart neck, @Nullable ModelPart head, @Nullable ModelPart jaw, List<ModelPart> arms, boolean low) {
		static Body of(final ModelPart root) {
			boolean low = root.hasChild("seg_1");
			ModelPart trunk = root.getChild(low ? "seg_1" : root.hasChild("thorax") ? "thorax" : "body");
			Function<String, @Nullable ModelPart> parts = trunk.createPartLookup();
			ModelPart neck = parts.apply("neck");
			ModelPart jaw = parts.apply("jaw");
			boolean stiff = neck == null && jaw == null && parts.apply("arm_right") != null;
			return new Body(trunk, neck, parts.apply("head"), jaw, stiff ? List.of(parts.apply("arm_right"), parts.apply("arm_left")) : List.of(), low);
		}
	}

	/** Lays it over the body as it is already posed. */
	static void over(final GreatBeastRenderState state, final Body body) {
		if (state.weary <= 0.0F) {
			return;
		}
		float w = state.weary;
		// in, quickly, and out for longer
		float p = state.breath - Mth.floor(state.breath);
		float full = p < 0.38F ? Mth.smoothstep(p / 0.38F) : 1.0F - Mth.smoothstep((p - 0.38F) / 0.62F);
		if (body.low()) {
			body.trunk().y -= w * 0.7F * full;
			if (body.jaw() != null) {
				body.jaw().xRot += w * (0.1F + 0.12F * (1.0F - full));
			}
			return;
		}
		boolean stiff = !body.arms().isEmpty();
		body.trunk().y += w * (stiff ? 3.2F - 2.0F * full : 1.1F - 1.5F * full);
		body.trunk().xRot += w * (stiff ? 0.13F - 0.06F * full : 0.045F - 0.05F * full);
		for (ModelPart arm : body.arms()) {
			arm.xRot += w * (0.42F - 0.12F * full);
		}
		float hang = 0.62F - 0.16F * full;
		if (body.neck() != null) {
			body.neck().xRot += w * hang * 0.6F;
		}
		if (body.head() != null) {
			body.head().xRot += w * hang * (body.neck() == null ? 0.9F : 0.45F);
		}
		if (body.jaw() != null) {
			body.jaw().xRot += w * (0.14F + 0.16F * (1.0F - full));
		}
	}
}
