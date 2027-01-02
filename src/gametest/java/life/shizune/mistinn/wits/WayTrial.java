package life.shizune.mistinn.wits;

import java.util.List;
import java.util.Locale;
import life.shizune.mistinn.living.Body;
import life.shizune.mistinn.living.LivingBeast;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Sets a beast to a move at one of the places it has gone through that move for, and tells how far what its bones do is from what it thought. */
public final class WayTrial {
	private final LivingBeast beast;
	private final Way way;
	private final Runnable perform;
	private ArmorStand mark;
	private Vec3 from = Vec3.ZERO;
	private float yaw;
	private float worst;
	private int seen;
	private int times = -1;
	private String where = "";

	public WayTrial(final LivingBeast beast, final Way way, final Runnable perform) {
		this.beast = beast;
		this.way = way;
		this.perform = perform;
	}

	/** It has its eye on the place before it begins. */
	public void waits(final ServerLevel level) {
		float turn = this.beast.getYRot() * Mth.DEG_TO_RAD;
		double x = this.way.aimX * Mth.cos(turn) - this.way.aimZ * Mth.sin(turn);
		double z = this.way.aimX * Mth.sin(turn) + this.way.aimZ * Mth.cos(turn);
		Vec3 aim = this.beast.position().add(x, 1.0, z);
		this.beast.aimAt(aim);
		ArmorStand mark = new ArmorStand(level, aim.x, this.beast.getY() - 0.155, aim.z);
		mark.setNoGravity(true);
		level.addFreshEntity(mark);
		this.beast.lookAt(mark);
		this.mark = mark;
	}

	public void ends() {
		this.mark.discard();
		this.beast.discard();
	}

	public void begins() {
		this.from = this.beast.position();
		this.yaw = this.beast.getYRot() * Mth.DEG_TO_RAD;
		this.perform.run();
		this.times = this.beast.times();
	}

	/** Compares the two at the end of a tick. */
	public void sees() {
		Body now = this.beast.body();
		if (now.playing == null || this.times < 0 || this.beast.times() != this.times) {
			return;
		}
		float moment = now.playing.moment();
		List<Strike.Swing> swings = this.way.act.swings();
		for (int i = 0; i < this.way.time.length; i++) {
			if (Math.abs(this.way.time[i] - moment) > 0.004F) {
				continue;
			}
			this.seen++;
			int nth = 0;
			for (int k = this.way.from[i]; k < this.way.from[i + 1]; k++) {
				nth = k > this.way.from[i] && this.way.blow[k] == this.way.blow[k - 1] ? nth + 1 : 0;
				if (this.way.blow[k] >= swings.size()) {
					continue;
				}
				Strike.Hard hard = swings.get(this.way.blow[k]).with()[nth];
				Vec3 real = this.beast.where(now.pose.bones.find(hard.bone()), new Vector3f(hard.x(), hard.y(), hard.z())).subtract(this.from);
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

	/** What it was set to. */
	public Act act() {
		return this.way.act;
	}

	public float worst() {
		return this.worst;
	}

	/** How many moments of it there were to compare. */
	public int seen() {
		return this.seen;
	}

	@Override
	public String toString() {
		return String.format(Locale.ROOT, "%s aimed at %.0f %.0f is %.2f off in %d, %s", this.way.act, this.way.aimX, this.way.aimZ, this.worst, this.seen, this.where);
	}
}
