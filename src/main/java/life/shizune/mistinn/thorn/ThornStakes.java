package life.shizune.mistinn.thorn;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** The thorns it has left about: how they are set, sent and called home, and which of them still stand. */
final class ThornStakes {
	/** How long into a sweep of its tail the thorns leave it, more or less, in ticks, and how fast they go, in blocks a tick. */
	static final int LEAVES = 36;
	static final double FAST = 1.55;
	/** How long after it begins to call them they begin to work loose, and come, in ticks. */
	static final int STIRS = 18;
	static final int COMES = 38;
	/** No more than this many stand at once. */
	private static final int MOST = 16;
	/** How near to the way home of one somebody has to be to be on it. */
	private static final double ON_THE_WAY = 1.6;
	/** What one that has come home is worth to it, of a whole place. */
	private static final float MENDS = 0.22F;

	private final Thorncrown crown;
	private final ThornLie lie;
	private final List<ThornStake> out = new ArrayList<>();

	ThornStakes(final Thorncrown crown, final ThornLie lie) {
		this.crown = crown;
		this.lie = lie;
	}

	void tick() {
		this.out.removeIf(ThornStake::isRemoved);
	}

	/** How many of them stand. */
	int count() {
		int count = 0;
		for (ThornStake each : this.out) {
			count += !each.isRemoved() && each.stands() ? 1 : 0;
		}
		return count;
	}

	/** For how many of them somebody here is on the straight way home. */
	int between(final Vec3 at) {
		Vec3 home = this.crown.position();
		int count = 0;
		for (ThornStake each : this.out) {
			if (each.isRemoved() || !each.stands()) {
				continue;
			}
			Vec3 way = home.subtract(each.position()).multiply(1.0, 0.0, 1.0);
			Vec3 to = at.subtract(each.position()).multiply(1.0, 0.0, 1.0);
			double along = way.lengthSqr() < 1.0 ? 0.0 : Math.clamp(to.dot(way) / way.lengthSqr(), 0.0, 1.0);
			count += to.subtract(way.scale(along)).length() < ON_THE_WAY ? 1 : 0;
		}
		return count;
	}

	/** Sets one here, on the ground; whether there was any to set it in. */
	boolean sets(final Vec3 at, final boolean black) {
		if (this.out.size() >= MOST) {
			return false;
		}
		float top = this.lie.top(at.x, at.z, at.y);
		if (Float.isNaN(top) || Math.abs(top - at.y) > 4.0F) {
			return false;
		}
		ThornStake stake = ThornStake.of(this.crown, new Vec3(at.x, top, at.z), ThornStake.State.STANDS, black);
		if (stake != null) {
			this.out.add(stake);
			this.crown.level().playSound(null, at.x, top, at.z, ThornSay.PLANTED.sound, SoundSource.HOSTILE, 1.0F, black ? 0.9F : 1.1F);
		}
		return stake != null;
	}

	/** So many of them round a place, this far from it, over so much of the way round, with room for a hunter between any two. */
	void round(final Vec3 at, final double far, final int many, final float middle, final float over, final boolean black) {
		for (int i = 0; i < many; i++) {
			float share = many == 1 ? 0.0F : over >= 360.0F ? (float) i / many : (float) i / (many - 1) - 0.5F;
			Vec3 way = Vec3.directionFromRotation(0.0F, middle + over * share);
			this.sets(at.add(way.scale(far)), black);
		}
	}

	/** A row of them between two others, across the way from the one to the other. */
	void hedge(final Vec3 from, final Vec3 to, final int many, final boolean black) {
		Vec3 way = to.subtract(from).multiply(1.0, 0.0, 1.0);
		if (way.lengthSqr() < 9.0) {
			return;
		}
		Vec3 across = new Vec3(-way.z, 0.0, way.x).normalize();
		Vec3 middle = from.add(way.scale(0.5));
		for (int i = 0; i < many; i++) {
			this.sets(middle.add(across.scale((i - (many - 1) * 0.5) * 2.3)), black);
		}
	}

	/** So many of them leave it here for somebody there, in a fan that has the middle one go to where they are. */
	void flings(final ServerLevel level, final Vec3 from, final Vec3 at, final int many, final boolean black) {
		Vec3 way = at.subtract(from);
		double far = Math.max(1.0, way.horizontalDistance());
		double ticks = far / FAST;
		// up by as much as it falls on the way
		double rise = way.y / ticks + ThornStake.FALLS * 0.5 * (ticks + 1.0);
		float yaw = (float) (Mth.atan2(-way.x, way.z) * Mth.RAD_TO_DEG);
		for (int i = 0; i < many && this.out.size() < MOST + 4; i++) {
			float aside = (i - (many - 1) * 0.5F) * 9.0F;
			ThornStake stake = ThornStake.of(this.crown, from, ThornStake.State.FLUNG, black);
			if (stake != null) {
				stake.flies(Vec3.directionFromRotation(0.0F, yaw + aside).scale(FAST * (1.0 - Math.abs(aside) * 0.004)).add(0.0, rise, 0.0));
				this.out.add(stake);
			}
		}
		level.playSound(null, from.x, from.y, from.z, ThornSay.SPLINTERS.sound, SoundSource.HOSTILE, 1.4F, 0.8F);
	}

	void stir() {
		this.out.forEach(ThornStake::stirs);
	}

	void call() {
		this.out.forEach(ThornStake::homes);
	}

	/** There is nobody any more for them to go home to. */
	void crumble(final ServerLevel level) {
		this.out.stream().filter(each -> !each.isRemoved()).toList().forEach(each -> each.goesToPieces(level));
		this.out.clear();
	}

	/** One of them is back where it grew. */
	void home(final ThornStake one) {
		this.crown.wounds().mend(one.black() ? MENDS * 1.5F : MENDS);
	}

	/** Those that stand, for whoever has to know. */
	List<ThornStake> standing() {
		return this.out.stream().filter(each -> !each.isRemoved() && each.stands()).toList();
	}
}
