package life.shizune.mistinn.comrade;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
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
	/** How much breath it takes to go and get somebody. */
	private static final float WIND = 15.0F;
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

	/** {@code taken} is what a blow does to anybody in a fight as hard as this one. */
	public ComradeBand(final WhiteDragon dragon, final ServerPlayer hunter, final float taken) {
		this.dragon = dragon;
		this.hunter = hunter;
		this.taken = taken;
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

	/** What a blow of theirs does, beside a hunter's. */
	float share() {
		return SHARES[Math.clamp(this.all.size() - 1, 0, SHARES.length - 1)];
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

	/** Whether it is this one who goes to the hunter: the nearest of those with the breath for it. */
	boolean goes(final Comrade self) {
		return this.all.stream().filter(each -> !each.fallen() && !each.isRemoved() && (each.breath.has(WIND) || each == self && this.all.size() == 1))
			.min(Comparator.comparingDouble(each -> each.distanceToSqr(this.hunter) + (each.move() == ComradeMove.HELP ? -1000.0 : 0.0))).orElse(null) == self;
	}
}
