package life.shizune.mistinn.client.hunt;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import life.shizune.mistinn.hunt.GreatBeast;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.util.Mth;

/**
 * A great beast lies down and gets up. Its body knows two poses, awake and asleep; between them it is drawn part of the way
 * from the one to the other, whatever its kind. Going under it nods, catches itself, and then its weight takes it down.
 */
final class DrowsyModel extends EntityModel<GreatBeastRenderState> {
	/** Ticks to the first nod, to catching itself, to lying down, and how far gone it is at the first two. */
	private static final float NOD = 7.0F;
	private static final float CAUGHT = 12.0F;
	private static final float DOWN = 24.0F;
	private static final float NODDED = 0.42F;
	private static final float HELD = 0.24F;
	/** Ticks to be up again once woken. */
	private static final float UP = 5.0F;

	/** Since when each beast has been going under or waking, and how far gone it was then. */
	private record Turn(boolean asleep, float since, float from) {
	}

	private static final Map<GreatBeast, Turn> TURNS = new WeakHashMap<>();

	private final EntityModel<GreatBeastRenderState> body;
	/** What a tired one hangs its weariness on. */
	private final WearyPose.Body limbs;

	DrowsyModel(final EntityModel<GreatBeastRenderState> body) {
		super(body.root(), body::renderType);
		this.body = body;
		this.limbs = WearyPose.Body.of(body.root());
	}

	/** How far gone this beast is, from 0 awake to 1 asleep. */
	static float gone(final GreatBeast beast, final boolean asleep, final float now) {
		Turn turn = TURNS.get(beast);
		if (turn == null) {
			// seen for the first time, it has been so for a long while
			turn = new Turn(asleep, now - DOWN, 0.0F);
			TURNS.put(beast, turn);
		} else if (turn.asleep() != asleep) {
			turn = new Turn(asleep, now, at(turn, now));
			TURNS.put(beast, turn);
		}
		return at(turn, now);
	}

	private static float at(final Turn turn, final float now) {
		float t = now - turn.since();
		return turn.asleep() ? Math.max(turn.from(), under(t)) : turn.from() * (1.0F - ease(t / UP));
	}

	/** How far gone it is this many ticks after its eyes began to close. */
	static float under(final float t) {
		if (t < NOD) {
			return NODDED * ease(t / NOD);
		}
		if (t < CAUGHT) {
			return Mth.lerp(ease((t - NOD) / (CAUGHT - NOD)), NODDED, HELD);
		}
		// it falls, faster to the end
		float p = Mth.clamp((t - CAUGHT) / (DOWN - CAUGHT), 0.0F, 1.0F);
		return Mth.lerp(p * p, HELD, 1.0F);
	}

	private static float ease(final float p) {
		return Mth.smoothstep(Mth.clamp(p, 0.0F, 1.0F));
	}

	@Override
	public void setupAnim(final GreatBeastRenderState state) {
		boolean asleep = state.sleeping;
		if (state.drowse <= 0.0F || state.drowse >= 1.0F) {
			state.sleeping = state.drowse >= 1.0F;
			this.body.setupAnim(state);
			WearyPose.over(state, this.limbs);
			state.sleeping = asleep;
			return;
		}
		List<ModelPart> parts = this.allParts();
		PartPose[] awake = new PartPose[parts.size()];
		state.sleeping = false;
		this.body.setupAnim(state);
		WearyPose.over(state, this.limbs);
		for (int i = 0; i < awake.length; i++) {
			awake[i] = parts.get(i).storePose();
		}
		state.sleeping = true;
		this.body.setupAnim(state);
		for (int i = 0; i < awake.length; i++) {
			parts.get(i).loadPose(between(awake[i], parts.get(i).storePose(), state.drowse));
		}
		state.sleeping = asleep;
	}

	private static PartPose between(final PartPose a, final PartPose b, final float p) {
		return new PartPose(Mth.lerp(p, a.x(), b.x()), Mth.lerp(p, a.y(), b.y()), Mth.lerp(p, a.z(), b.z()), Mth.lerp(p, a.xRot(), b.xRot()), Mth.lerp(p, a.yRot(), b.yRot()),
			Mth.lerp(p, a.zRot(), b.zRot()), Mth.lerp(p, a.xScale(), b.xScale()), Mth.lerp(p, a.yScale(), b.yScale()), Mth.lerp(p, a.zScale(), b.zScale()));
	}
}
