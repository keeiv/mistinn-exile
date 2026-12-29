package life.shizune.mistinn.dragon;

import java.util.List;
import java.util.Locale;
import life.shizune.mistinn.living.Body;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Sets a white dragon to a move at one of the places it has gone through that move for, and tells how far what its bones do is from what it thought. */
public final class DragonTrial {
	private final WhiteDragon dragon;
	private final DragonReach.Way way;
	private ArmorStand mark;
	private Vec3 from = Vec3.ZERO;
	private float yaw;
	private float worst;
	private String where = "";

	private DragonTrial(final WhiteDragon dragon, final DragonReach.Way way) {
		this.dragon = dragon;
		this.way = way;
	}

	/** Every way of every move that strikes from the ground, or no more than this many of each. */
	public static List<Object> ways(final int most) {
		return DragonReach.learn().join().entrySet().stream().filter(each -> each.getKey() != DragonMove.SWOOP && each.getKey() != DragonMove.DROP)
			.flatMap(each -> each.getValue().stream().skip(Math.max(0, each.getValue().size() / 2 - most / 2)).limit(most)).map(Object.class::cast).toList();
	}

	public static DragonTrial of(final WhiteDragon dragon, final Object way) {
		return new DragonTrial(dragon, (DragonReach.Way) way);
	}

	private Vec3 aim() {
		float turn = this.dragon.getYRot() * Mth.DEG_TO_RAD;
		double x = this.way.aimX * Mth.cos(turn) - this.way.aimZ * Mth.sin(turn);
		double z = this.way.aimX * Mth.sin(turn) + this.way.aimZ * Mth.cos(turn);
		return this.dragon.position().add(x, 1.0, z);
	}

	/** It has its eye on the place before it begins. */
	public void waits(final ServerLevel level) {
		Vec3 aim = this.aim();
		this.dragon.aimAt(aim);
		ArmorStand mark = new ArmorStand(level, aim.x, this.dragon.getY() - 0.155, aim.z);
		mark.setNoGravity(true);
		level.addFreshEntity(mark);
		this.dragon.lookAt(mark);
		this.mark = mark;
	}

	public void ends() {
		this.mark.discard();
		this.dragon.discard();
	}

	public void begins() {
		this.from = this.dragon.position();
		this.yaw = this.dragon.getYRot() * Mth.DEG_TO_RAD;
		this.dragon.perform(this.way.move);
	}

	/** Compares the two at the end of a tick. */
	public void sees() {
		Body now = this.dragon.body();
		if (this.dragon.doing() != this.way.move || now.playing == null) {
			return;
		}
		float moment = now.playing.moment();
		List<DragonStrikes.Swing> swings = DragonStrikes.swings(this.way.move);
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
				DragonStrikes.Hard hard = swings.get(this.way.blow[k]).with()[nth];
				Vec3 real = this.dragon.where(now.pose.bones.find(hard.bone()), new Vector3f(hard.x(), hard.y(), hard.z())).subtract(this.from);
				double x = real.x * Mth.cos(this.yaw) + real.z * Mth.sin(this.yaw);
				double z = -real.x * Mth.sin(this.yaw) + real.z * Mth.cos(this.yaw);
				float off = (float) Math.sqrt(Mth.square(x - this.way.points[k * 4]) + Mth.square(real.y - this.way.points[k * 4 + 1]) + Mth.square(z - this.way.points[k * 4 + 2]));
				if (off > this.worst) {
					this.worst = off;
					this.where = String.format(Locale.ROOT, "%s at %.2f s", hard.bone(), moment);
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
