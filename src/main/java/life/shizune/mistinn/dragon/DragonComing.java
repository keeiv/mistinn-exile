package life.shizune.mistinn.dragon;

import java.util.List;
import life.shizune.mistinn.living.Channel;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * One thing it might do, as it would come to somebody: what its body strikes, aimed at a place a little off from one it has
 * gone through beforehand and carried further or less far than that, and what burns of it. In its own frame as it begins.
 */
record DragonComing(DragonMove move, DragonReach.@Nullable Way way, double shiftX, double shiftZ, float stride, List<SaltFire> fires, float first, float last) {
	/** Somebody inside of fire by this much is burnt by it. */
	private static final double INSIDE = 0.45;

	/** This move aimed at this place of its own ground, carried so far, with its lane so if it has one; null while nothing is known of it. */
	static @Nullable DragonComing of(final DragonMove move, final double x, final double z, final float stride, final float lane, final boolean fed) {
		DragonReach.Way way = DragonStrikes.when(move) == null ? null : DragonReach.of(move, x, z);
		List<SaltFire> fires = switch (move) {
			case BOW, BOW_CLAWS -> List.of(SaltFire.bow(0, 0L, Vec3.ZERO, 0.0F, lane, fed));
			case LIGHT_LEFT, LIGHT_RIGHT -> List.of(light(move, 0), light(move, 1), light(move, 2));
			case BREATH_LINE -> List.of(SaltFire.line(0, 0L, Vec3.ZERO, 0.0F, breath(x, z), (float) DragonDeeds.BREATH));
			default -> List.of();
		};
		if (way == null && fires.isEmpty()) {
			return null;
		}
		float first = way == null ? Float.MAX_VALUE : way.first();
		float last = way == null ? 0.0F : way.last();
		for (SaltFire fire : fires) {
			first = Math.min(first, (float) fire.burnsAt(fire.near()) * 0.05F);
			last = Math.max(last, (float) fire.over() * 0.05F);
		}
		boolean aimed = way != null && DragonReach.of(move).size() > 1;
		return new DragonComing(move, way, aimed ? x - way.aimX : 0.0, aimed ? z - way.aimZ : 0.0, stride, fires, first, last);
	}

	private static float breath(final double x, final double z) {
		return Math.clamp((float) -Math.toDegrees(Math.atan2(x, Math.max(1.0, z - SaltFire.MOUTH))), -DragonDeeds.ASIDE, DragonDeeds.ASIDE);
	}

	private static SaltFire light(final DragonMove move, final int stop) {
		return SaltFire.light(0, 0L, Vec3.ZERO, 0.0F, stop, move == DragonMove.LIGHT_LEFT);
	}

	/** What it costs somebody who goes this way through it, thought this much wider than it is. */
	float harm(final DragonReach.Path path, final double margin) {
		float sum = this.way == null ? 0.0F : this.way.harm(this.off(path), margin);
		for (SaltFire fire : this.fires) {
			sum += this.burns(fire, path, INSIDE - margin);
		}
		return sum;
	}

	/** Somebody's way, seen from a blow that goes to another place than the one it was gone through for. */
	private DragonReach.Path off(final DragonReach.Path path) {
		if (this.shiftX == 0.0 && this.shiftZ == 0.0 && this.stride == 1.0F) {
			return path;
		}
		return new DragonReach.Path() {
			@Override
			public void at(final float time, final double[] into) {
				path.at(time, into);
				into[0] -= DragonComing.this.shiftX;
				into[2] -= DragonComing.this.shiftZ + (DragonComing.this.stride - 1.0F) * DragonComing.this.move.clip.at(Channel.GO_AHEAD, time);
			}

			@Override
			public boolean spared(final float time) {
				return path.spared(time);
			}
		};
	}

	private float burns(final SaltFire fire, final DragonReach.Path path, final double inside) {
		double[] at = new double[3];
		for (double tick = fire.burns(); tick <= fire.over(); tick += 2.0) {
			float time = (float) tick * 0.05F;
			path.at(time, at);
			if (!path.spared(time) && fire.burns(at[0], at[2], tick, inside)) {
				return fire.shape().harm;
			}
		}
		return 0.0F;
	}

	/** Where it is once the move has run this long, in the frame it began in: to its left, ahead, and the degrees it has come round to its left. */
	double[] left(final float time) {
		float turned = this.move.clip.at(Channel.GO_TURN, time);
		return new double[] {this.move.clip.at(Channel.GO_LEFT, time), this.move.clip.at(Channel.GO_AHEAD, time) * this.stride, turned};
	}
}
