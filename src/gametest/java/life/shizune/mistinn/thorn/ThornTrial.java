package life.shizune.mistinn.thorn;

import java.util.List;
import java.util.Locale;
import life.shizune.mistinn.living.Body;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Sets a thorncrown to a move at one of the places it has gone through that move for, and tells how far what its bones do is from what it thought. */
public final class ThornTrial {
	private final Thorncrown crown;
	private final ThornReach.Way way;
	private ArmorStand mark;
	private Vec3 from = Vec3.ZERO;
	private float yaw;
	private float worst;
	private String where = "";

	private ThornTrial(final Thorncrown crown, final ThornReach.Way way) {
		this.crown = crown;
		this.way = way;
	}

	/** Every way of every move that strikes from the ground, or no more than this many of each. */
	public static List<Object> ways(final int most) {
		return ThornReach.learn().join().entrySet().stream().filter(each -> each.getKey() != ThornMove.STOOP && each.getKey() != ThornMove.LUNGE)
			.flatMap(each -> each.getValue().stream().skip(Math.max(0, each.getValue().size() / 2 - most / 2)).limit(most)).map(Object.class::cast).toList();
	}

	public static ThornTrial of(final Thorncrown crown, final Object way) {
		return new ThornTrial(crown, (ThornReach.Way) way);
	}

	private Vec3 aim() {
		float turn = this.crown.getYRot() * Mth.DEG_TO_RAD;
		double x = this.way.aimX * Mth.cos(turn) - this.way.aimZ * Mth.sin(turn);
		double z = this.way.aimX * Mth.sin(turn) + this.way.aimZ * Mth.cos(turn);
		return this.crown.position().add(x, 1.0, z);
	}

	/** It has its eye on the place before it begins. */
	public void waits(final ServerLevel level) {
		Vec3 aim = this.aim();
		this.crown.aimAt(aim);
		ArmorStand mark = new ArmorStand(level, aim.x, this.crown.getY() - 0.155, aim.z);
		mark.setNoGravity(true);
		level.addFreshEntity(mark);
		this.crown.lookAt(mark);
		this.mark = mark;
	}

	public void ends() {
		this.mark.discard();
		this.crown.discard();
	}

	public void begins() {
		this.from = this.crown.position();
		this.yaw = this.crown.getYRot() * Mth.DEG_TO_RAD;
		this.crown.perform(this.way.move);
	}

	/** Compares the two at the end of a tick. */
	public void sees() {
		Body now = this.crown.body();
		if (this.crown.doing() != this.way.move || now.playing == null) {
			return;
		}
		float moment = now.playing.moment();
		List<ThornStrikes.Swing> swings = ThornStrikes.swings(this.way.move);
		for (int i = 0; i < this.way.time.length; i++) {
			if (Math.abs(this.way.time[i] - moment) > 0.004F) {
				continue;
			}
			int nth = 0;
			for (int k = this.way.from[i]; k < this.way.from[i + 1]; k++) {
				nth = k > this.way.from[i] && this.way.blow[k] == this.way.blow[k - 1] ? nth + 1 : 0;
				if (this.way.blow[k] >= swings.size()) {
					continue;
				}
				ThornStrikes.Hard hard = swings.get(this.way.blow[k]).with()[nth];
				Vec3 real = this.crown.where(now.pose.bones.find(hard.bone()), new Vector3f(hard.x(), hard.y(), hard.z())).subtract(this.from);
				double x = real.x * Mth.cos(this.yaw) + real.z * Mth.sin(this.yaw);
				double z = -real.x * Mth.sin(this.yaw) + real.z * Mth.cos(this.yaw);
				float off = (float) Math.sqrt(Mth.square(x - this.way.points[k * 4]) + Mth.square(real.y - this.way.points[k * 4 + 1]) + Mth.square(z - this.way.points[k * 4 + 2]));
				if (off > this.worst) {
					this.worst = off;
					this.where = String.format(Locale.ROOT, "%s at %.2f s: %.2f %.2f %.2f and not %.2f %.2f %.2f",
						hard.bone(), moment, x, real.y, z, this.way.points[k * 4], this.way.points[k * 4 + 1], this.way.points[k * 4 + 2]);
				}
			}
		}
	}

	public float worst() {
		return this.worst;
	}

	@Override
	public String toString() {
		return String.format(Locale.ROOT, "%s aimed at %.0f %.0f is %.2f off, %s", this.way.move, this.way.aimX, this.way.aimZ, this.worst, this.where);
	}
}
