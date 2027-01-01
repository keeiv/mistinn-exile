package life.shizune.mistinn.dawn;

import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.wits.Lie;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The prints it has left about: how they are laid, which of them it is about to be in, and how they stand round somebody. */
final class DawnPrints {
	/** No more than so many at once, and no nearer to each other than this, in blocks. */
	static final int MOST = 7;
	private static final double APART = 5.0;
	/** How much light there has to be in it for a print to keep any. */
	private static final float TAKES = 0.5F;
	/** How far off one still counts as standing round somebody, and how near is too near to. */
	private static final double ROUND = 24.0;
	private static final double WITHIN = 3.5;

	private final Dawnmane dawn;
	private final Lie lie;
	private final List<DawnPrint> out = new ArrayList<>();
	private @Nullable DawnPrint meant;
	/** How often a hunter has put one out, of late: it goes down again by itself. */
	private double snuffed;
	private boolean lost;

	DawnPrints(final Dawnmane dawn, final Lie lie) {
		this.dawn = dawn;
		this.lie = lie;
	}

	void tick() {
		this.out.removeIf(DawnPrint::isRemoved);
		this.snuffed *= 0.9985;
	}

	List<DawnPrint> all() {
		return this.out;
	}

	int count() {
		return this.out.size();
	}

	/** How much hunters have been going for its prints, 0 for not at all. */
	double hunted() {
		return this.snuffed;
	}

	/** Lays one here, on the ground, if there is light enough in it and nothing too near; whether it did. */
	boolean lay(final Vec3 at, final float yaw) {
		if (!this.dawn.embers().has(TAKES) || !(this.dawn.level() instanceof ServerLevel level)) {
			return false;
		}
		float top = this.lie.top(at.x, at.z, at.y);
		if (Float.isNaN(top) || Math.abs(top - at.y) > 4.0F) {
			return false;
		}
		Vec3 here = new Vec3(at.x, top + 0.03, at.z);
		for (DawnPrint each : this.out) {
			if (each != this.meant && each.position().distanceToSqr(here) < APART * APART) {
				return false;
			}
		}
		if (this.out.size() >= MOST) {
			DawnPrint oldest = this.out.stream().filter(each -> each != this.meant && each.state() == DawnPrint.State.LIES).min(java.util.Comparator.comparingInt(DawnPrint::left)).orElse(null);
			if (oldest == null) {
				return false;
			}
			oldest.discard();
			this.out.remove(oldest);
		}
		DawnPrint print = DawnPrint.of(this.dawn, here, yaw, false);
		if (print != null) {
			this.out.add(print);
			level.playSound(null, here.x, here.y, here.z, DawnSay.PRINTS.sound, SoundSource.HOSTILE, 0.8F, 1.0F);
		}
		return print != null;
	}

	/** One on the air under it as it goes up, that is only there to be seen. */
	void treads(final Vec3 at, final float yaw) {
		DawnPrint.of(this.dawn, at, yaw, true);
	}

	// ── Going back to one ──────────────────────────────────────────

	/** It means to be in this one, and that one shows it; {@code other} shows it as well, and means nothing. */
	void means(final @Nullable DawnPrint print, final @Nullable DawnPrint other) {
		this.quiet();
		this.meant = print;
		this.lost = false;
		if (print != null) {
			print.turns(DawnPrint.State.FLARES);
		}
		if (other != null) {
			other.turns(DawnPrint.State.FLARES);
		}
	}

	@Nullable DawnPrint meant() {
		return this.meant;
	}

	/** Whether the one it meant to be in has been put out under it. */
	boolean lost() {
		return this.lost;
	}

	/** It is there: that one is used up, and whatever else was showing is dark again. */
	void taken() {
		if (this.meant != null) {
			this.out.remove(this.meant);
			this.meant.discard();
		}
		this.quiet();
	}

	/** All of them show themselves at once, and mean no more than that: it is at somebody now. */
	void kindle() {
		this.out.stream().filter(each -> each.state() == DawnPrint.State.LIES).forEach(each -> each.turns(DawnPrint.State.FLARES));
	}

	void quiet() {
		this.meant = null;
		this.lost = false;
		for (DawnPrint each : this.out) {
			if (each.state() == DawnPrint.State.FLARES) {
				each.turns(DawnPrint.State.LIES);
			}
		}
	}

	/** A hunter has put this one out. */
	void snuffed(final DawnPrint print, final @Nullable Entity by) {
		this.out.remove(print);
		this.snuffed += 1.0;
		if (print == this.meant) {
			this.meant = null;
			this.lost = true;
		}
		this.dawn.will().snuffed(by);
	}

	/** This one is used up: something has got up out of it. */
	void spent(final DawnPrint print) {
		this.out.remove(print);
		print.discard();
	}

	/** There is nobody any more to come back to them. */
	void crumble(final ServerLevel level) {
		this.out.stream().filter(each -> !each.isRemoved()).toList().forEach(each -> each.goesOut(level));
		this.out.clear();
		this.meant = null;
	}

	// ── How they stand ─────────────────────────────────────────────

	/** Those from which something could come at somebody here. */
	List<Vec3> round(final Vec3 about) {
		return this.out.stream().map(DawnPrint::position).filter(at -> stands(at, about)).toList();
	}

	static boolean stands(final Vec3 at, final Vec3 about) {
		double far = at.subtract(about).horizontalDistance();
		return far < ROUND && far > WITHIN;
	}

	/**
	 * How far round somebody these have come, 0 for not at all and 1 for a ring with no way out of it wider than a sixth. It
	 * goes by the widest gap there is, since that is where they would go; two on one side of them are no better than one.
	 */
	static double closed(final Vec3 about, final List<Vec3> at) {
		int count = at.size();
		if (count == 0) {
			return 0.0;
		}
		double[] turns = new double[count];
		for (int i = 0; i < count; i++) {
			turns[i] = Mth.atan2(at.get(i).z - about.z, at.get(i).x - about.x);
		}
		java.util.Arrays.sort(turns);
		double widest = turns[0] + Math.PI * 2.0 - turns[count - 1];
		for (int i = 1; i < count; i++) {
			widest = Math.max(widest, turns[i] - turns[i - 1]);
		}
		return Math.clamp((Math.PI * 2.0 - widest) / (Math.PI * 5.0 / 3.0), 0.0, 1.0);
	}

	/** Which way from somebody the widest gap in the ring lies, in degrees as the game counts them; where nobody stands, it goes to stand itself. */
	static float gap(final Vec3 about, final List<Vec3> at, final float otherwise) {
		int count = at.size();
		if (count < 2) {
			return count == 0 ? otherwise : (float) (Mth.atan2(at.getFirst().z - about.z, at.getFirst().x - about.x) * Mth.RAD_TO_DEG) + 90.0F;
		}
		double[] turns = new double[count];
		for (int i = 0; i < count; i++) {
			turns[i] = Mth.atan2(at.get(i).z - about.z, at.get(i).x - about.x);
		}
		java.util.Arrays.sort(turns);
		double widest = turns[0] + Math.PI * 2.0 - turns[count - 1];
		double middle = turns[count - 1] + widest * 0.5;
		for (int i = 1; i < count; i++) {
			if (turns[i] - turns[i - 1] > widest) {
				widest = turns[i] - turns[i - 1];
				middle = turns[i - 1] + widest * 0.5;
			}
		}
		return (float) (middle * Mth.RAD_TO_DEG) - 90.0F;
	}
}
