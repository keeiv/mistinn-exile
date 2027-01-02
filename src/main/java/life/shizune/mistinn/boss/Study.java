package life.shizune.mistinn.boss;

import java.util.List;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * One fighter's study of one hunter, for a fighter that is not a keeper: what it has seen of them, late as a person
 * sees ({@link PlayerTrace}), what it has learned they do about each of its blows ({@link PlayerModel}), and the blow
 * it is watching them answer now ({@link Lesson}). A keeper's brain holds the same three for every hunter in its room.
 */
public final class Study {
	/** A fighter that sees this late or later makes use of the least of what it learns. */
	private static final double BLIND = 14.0;
	/** Nobody is taken to be any nearer to a body than this, in blocks. */
	private static final double CLOSE = 0.1;

	private final PlayerTrace trace = new PlayerTrace();
	private final PlayerModel model = new PlayerModel();
	private @Nullable Observation latest;
	private @Nullable Observation seen;
	private @Nullable Observation before;
	private @Nullable Lesson lesson;
	private boolean fresh;

	/** How late, in ticks, the fighter sees the hunter: the later, the less of what it learns it can use. */
	public void sight(final int ticks) {
		this.trace.sight(ticks);
		this.model.insight(Math.clamp(1.0 - ticks / BLIND, 0.3, 1.0));
	}

	public int sight() {
		return this.trace.sight();
	}

	/**
	 * Takes in this tick of the hunter and returns the newest of them the fighter can see yet, or null before it has
	 * seen anything; {@code at} is where the fighter stands and {@code pressed} whether the hunter is hard pressed.
	 * Whether that sighting is a new one is {@link #fresh}.
	 */
	public @Nullable Observation watch(final ServerPlayer hunter, final long now, final Vec3 at, final boolean pressed) {
		return this.watch(Observation.of(hunter, now, this.latest), now, at, pressed);
	}

	/** The same for somebody who is no player, told by whoever can tell what they are doing. */
	public @Nullable Observation watch(final Observation sighting, final long now, final Vec3 at, final boolean pressed) {
		this.latest = sighting;
		this.trace.record(this.latest);
		Observation o = this.trace.seen(now);
		this.fresh = o != null && o != this.seen;
		if (this.fresh) {
			if (this.lesson != null && this.lesson.read(this.model, o, this.seen, at, pressed)) {
				this.lesson = null;
			}
			this.before = this.seen;
			this.seen = o;
		}
		return o;
	}

	/** Whether the last {@link #watch} brought a sighting not seen before. */
	public boolean fresh() {
		return this.fresh;
	}

	/** The sighting before the newest one seen. */
	public @Nullable Observation before() {
		return this.before;
	}

	/** What the fighter can see of the last {@code ticks} ticks, oldest first. */
	public List<Observation> history(final long now, final int ticks) {
		return this.trace.history(now, ticks);
	}

	/**
	 * A blow of the family {@code family} begins at {@code began}, falls at {@code strike}, leaves the fighter open
	 * from {@code recovery} and is over at {@code end}: what the hunter does about it is learned. The blow before it,
	 * if it is still being watched, is counted as far as it was seen.
	 */
	public void lesson(final String family, final UUID hunter, final Vec3 at, final long began, final long strike, final long recovery, final long end) {
		if (this.lesson != null) {
			this.lesson.finish(this.model);
		}
		this.lesson = new Lesson(family, hunter, at, began, strike, recovery, end);
	}

	/**
	 * The same for a fighter so large that somebody may stand right up against it, or under it: they are {@code near} its body,
	 * and {@code away} is straight off from that. There is a way off from it, a left and a right, however close in they have come.
	 */
	public void lesson(final String family, final UUID hunter, final Vec3 them, final Vec3 away, final double near, final long began, final long strike, final long recovery,
		final long end) {
		this.lesson(family, hunter, them.subtract(away.scale(Math.max(near, CLOSE))), began, strike, recovery, end);
	}

	/** Where the hunter will be {@code ahead} ticks from {@code now}, as far as the fighter can see; the origin before it has seen them. */
	public Vec3 predict(final long now, final int ahead) {
		return this.model.predict(this.trace, now, ahead);
	}

	public PlayerModel model() {
		return this.model;
	}
}
