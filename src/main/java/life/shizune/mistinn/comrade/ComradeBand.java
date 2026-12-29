package life.shizune.mistinn.comrade;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import life.shizune.mistinn.dragon.DragonAlly;
import life.shizune.mistinn.dragon.DragonFalls;
import life.shizune.mistinn.dragon.DragonOmen;
import life.shizune.mistinn.dragon.WhiteDragon;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ProjectileWeaponItem;
import org.jspecify.annotations.Nullable;

/** Those who have come along, the hunter they came with and the dragon they came for: what they settle between them. */
public final class ComradeBand {
	/** What share of a hunter's blow one of theirs does, by how many they are. */
	private static final float[] SHARES = {0.15F, 0.15F, 0.11F};
	/**
	 * What all of them do to it together may come to of what the hunter does, by how many they are, and how much of its health they may
	 * be ahead of that. It is always a little less than it takes more for their being there, so that nobody wins it for a hunter who is slow.
	 */
	private static final float[] PORTIONS = {0.14F, 0.24F, 0.33F};
	private static final float AHEAD = 0.02F;
	/** From how much of it left to them they hold back, and the least a blow of theirs is still worth. */
	private static final float HOLDS = 0.015F;
	private static final float LEAST = 0.2F;
	/** How much breath it takes to go and get somebody. */
	private static final float WIND = 15.0F;
	/** Somebody who is up again by themselves in less than this is left to it, in ticks; and so is one further off than that. */
	private static final int SOON = 70;
	private static final float WALK = 12.0F;
	/** How long it is between two things they are looked at for, whoever does them, and how long after something great, in ticks. */
	private static final int SHOWS = 240;
	private static final int QUIET = 60;
	/** How long one of them has for finding the time and the place for theirs before it is another's turn. */
	private static final int TRIES = 160;
	private long shown = -SHOWS;
	private final Map<Comrade, Long> had = new HashMap<>();
	private @Nullable Comrade turn;
	private long turned;
	private long great = -QUIET;
	private final WhiteDragon dragon;
	private final ServerPlayer hunter;
	private final float taken;
	private final List<Comrade> all = new ArrayList<>();
	private final ComradeSongs songs;
	private final ComradeGreat chord = new ComradeGreat(this);
	private final ComradeAids aids = new ComradeAids(this);
	private final ComradeVoice voice = new ComradeVoice(this);
	private final ComradeWatch watch = new ComradeWatch(this);
	private long ticked;

	/** {@code taken} is what a blow does to anybody in a fight as hard as this one. */
	public ComradeBand(final WhiteDragon dragon, final ServerPlayer hunter, final float taken) {
		this.dragon = dragon;
		this.hunter = hunter;
		this.taken = taken;
		this.songs = new ComradeSongs(this, hunter);
	}

	/** One tick of what they have between them, whichever of them comes to it first. */
	void tick(final long now) {
		if (this.ticked != now) {
			this.ticked = now;
			this.songs.tick(now);
			this.chord.tick(now);
			this.aids.tick(now);
			this.watch.tick(now);
			this.voice.tick(now);
		}
	}

	/** What has been blown, and holds. */
	ComradeSongs songs() {
		return this.songs;
	}

	/** What they do all three together. */
	ComradeGreat chord() {
		return this.chord;
	}

	/** What they do for the hunter. */
	ComradeAids aids() {
		return this.aids;
	}

	/** What they say. */
	ComradeVoice voice() {
		return this.voice;
	}

	/** The hunter has done something to the dragon: they come in upon it if it is time for that, and may have something to say to it. */
	void hears(final LivingEntity by, final DragonAlly.Deed what, final long now) {
		if (what == DragonAlly.Deed.STRIKES || what == DragonAlly.Deed.TURNS) {
			this.chord.answers(by, now);
		}
		this.watch.deed(by, what, now);
	}

	/** Whether there has been nothing great for a while. */
	boolean calm(final long now) {
		return now - this.great >= QUIET;
	}

	ServerPlayer hunter() {
		return this.hunter;
	}

	/** Something great has been drawn up against them all: nobody has eyes for anything else, then or for a while after. */
	void sees(final @Nullable DragonOmen omen, final long now) {
		if (omen != null && omen.great() && omen.comes(now)) {
			this.great = now;
		}
	}

	/** Whose turn it is to be looked at, if it is anybody's: the one who has not been for longest, for as long as it takes them or until they have had long enough to try. */
	boolean turn(final Comrade self, final long now) {
		if (!this.shows(now)) {
			return false;
		}
		if (this.turn == null || this.turn.fallen() || this.turn.isRemoved() || now - this.turned > TRIES || !ComradeShow.has(this.turn)) {
			if (this.turn != null) {
				this.had.put(this.turn, now);
			}
			this.turn = this.all.stream().filter(each -> !each.fallen() && !each.isRemoved() && ComradeShow.has(each))
				.min(Comparator.<Comrade>comparingLong(each -> this.had.getOrDefault(each, Long.MIN_VALUE)).thenComparing(Comrade::who)).orElse(null);
			this.turned = now;
		}
		return this.turn == self;
	}

	/** Whether one of them may do what they are looked at for. */
	boolean shows(final long now) {
		return now - this.shown >= SHOWS && now - this.great >= QUIET;
	}

	void shown(final Comrade by, final long now) {
		this.shown = now;
		this.had.put(by, now);
		this.turn = null;
	}

	/** Whether the hunter has a bow in hand, and stands well off. */
	boolean archer() {
		return this.hunter.getMainHandItem().getItem() instanceof ProjectileWeaponItem;
	}

	void joins(final Comrade one) {
		this.all.add(one);
		DragonOmen.joins(this.dragon, one);
	}

	public List<Comrade> all() {
		return List.copyOf(this.all);
	}

	@Nullable WhiteDragon dragon() {
		return this.dragon.isAlive() ? this.dragon : null;
	}

	float taken() {
		return this.taken;
	}

	/** What a blow of theirs does, beside a hunter's: the less, the further they have got ahead of the hunter they are here for. */
	float share() {
		int many = Math.clamp(this.all.size() - 1, 0, SHARES.length - 1);
		return SHARES[many] * Math.clamp(DragonOmen.owed(this.dragon, PORTIONS[many], AHEAD) / HOLDS, LEAST, 1.0F);
	}

	/** The hunter, on their feet. */
	@Nullable LivingEntity standing() {
		return this.hunter.isAlive() && !this.hunter.isRemoved() && !DragonFalls.of(this.hunter).down() ? this.hunter : null;
	}

	/** The hunter, down and able to get up again. */
	@Nullable ServerPlayer down() {
		return this.hunter.isAlive() && DragonFalls.of(this.hunter).down() && DragonFalls.of(this.hunter).falls() <= DragonFalls.MAY ? this.hunter : null;
	}

	List<Comrade> others(final Comrade self) {
		return this.all.stream().filter(each -> each != self && !each.fallen() && !each.isRemoved()).toList();
	}

	/** One of the others who is down, if this one is the nearest to them and has nobody else to go to; and nearer than a walk. */
	@Nullable Comrade lies(final Comrade self) {
		for (Comrade each : this.all) {
			if (each != self && each.fallen() && !each.isRemoved() && each.rises() > SOON && each.distanceTo(self) < WALK
				&& this.others(self).stream().noneMatch(other -> other.distanceToSqr(each) < self.distanceToSqr(each))) {
				return each;
			}
		}
		return null;
	}

	/** Whether it is this one who goes to the hunter: the nearest of those with the breath for it. */
	boolean goes(final Comrade self) {
		return this.all.stream().filter(each -> !each.fallen() && !each.isRemoved() && (each.breath.has(WIND) || each == self && this.all.size() == 1))
			.min(Comparator.comparingDouble(each -> each.distanceToSqr(this.hunter) + (each.move() == ComradeMove.HELP ? -1000.0 : 0.0))).orElse(null) == self;
	}
}
