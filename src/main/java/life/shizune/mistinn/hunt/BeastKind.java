package life.shizune.mistinn.hunt;

import java.util.Locale;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import org.jspecify.annotations.Nullable;

/**
 * One kind of great beast, as the hunts know it: which body it is built on ({@link #skeleton}, shared by a kind and its
 * subspecies and rare kin), what it is to its line ({@link Rank}), the elements it carries, how big and how strong it is,
 * where it is met and how it comes, and the two or three things it leaves (its hide, its trophy, and for the rare and the
 * elders a gem). Its words, its texture and its sounds all follow from its id.
 * <p>
 * Built with the setters below, then frozen when registered ({@link HuntKinds}).
 */
public final class BeastKind {
	/** What a kind is to its line. */
	public enum Rank {
		/** The kind itself. */
		BASE(1.0, 1.0F, 1.0F),
		/** Its kin of another ground and colour, carrying another element, with a move of its own. */
		SUBSPECIES(1.15, 1.1F, 0.95F),
		/** Far rarer than a subspecies, with a metal sheen, harder and fiercer, and a move held back for last. */
		RARE(1.5, 1.3F, 0.85F),
		/** Not of any line: the oldest and largest things in the mist. */
		ELDER(2.2, 1.5F, 0.7F);

		/** Its health and its blows against the kind itself, and how deep its voice is. */
		public final double health;
		public final float power;
		public final float voice;

		Rank(final double health, final float power, final float voice) {
			this.health = health;
			this.power = power;
			this.voice = voice;
		}

		public String id() {
			return this.name().toLowerCase(Locale.ROOT);
		}
	}

	/** What its trophy is good for in the carbon furnace: a heart's work (the high-carbon metals) or a gizzard's (refined diamond). */
	public enum Use {
		HEART,
		GIZZARD
	}

	public final String id;
	public final String skeleton;
	private Rank rank = Rank.BASE;
	private BeastElement element = BeastElement.EARTH;
	private @Nullable BeastElement second;
	private double health = 600.0;
	private double armor = 10.0;
	private double speed = 0.24;
	private float width = 4.0F;
	private float height = 4.0F;
	private double length = 10.0;
	private String hide = "scale";
	private String trophy = "fang";
	private Use use = Use.HEART;
	private HuntSpawns.Where where = (level, hunter) -> false;
	private HuntSpawns.Arrival arrival = HuntSpawns.Arrival.ROAM;
	private int roll;

	/** What it leaves, once registered. */
	@Nullable Item hideItem;
	@Nullable Item trophyItem;
	@Nullable Item gemItem;
	@Nullable EntityType<? extends HuntBeast> type;

	private BeastKind(final String id, final String skeleton) {
		this.id = id;
		this.skeleton = skeleton;
	}

	/** A kind with this id, built on this body. */
	public static BeastKind of(final String id, final String skeleton) {
		return new BeastKind(id, skeleton);
	}

	public BeastKind rank(final Rank rank) {
		this.rank = rank;
		return this;
	}

	/** The element its breath and charged blows carry, and a second some of them carry too. */
	public BeastKind element(final BeastElement element, final @Nullable BeastElement second) {
		this.element = element;
		this.second = second;
		return this;
	}

	/** Its health and armour, before its rank is weighed in. */
	public BeastKind strength(final double health, final double armor) {
		this.health = health;
		this.armor = armor;
		return this;
	}

	/** How fast it walks. */
	public BeastKind speed(final double speed) {
		this.speed = speed;
		return this;
	}

	/** Its box (wide, high) and its length nose to tail, in blocks, at its ordinary size. */
	public BeastKind size(final float width, final float height, final double length) {
		this.width = width;
		this.height = height;
		this.length = length;
		return this;
	}

	/** The word for its hide and for its trophy (each item is named for the kind and the word), and what the trophy is good for. */
	public BeastKind leaves(final String hide, final String trophy, final Use use) {
		this.hide = hide;
		this.trophy = trophy;
		this.use = use;
		return this;
	}

	/** Where a hunter must be for it to come, and how it comes. */
	public BeastKind met(final HuntSpawns.Where where, final HuntSpawns.Arrival arrival) {
		this.where = where;
		this.arrival = arrival;
		return this;
	}

	/** One in this many times its rule fits, it comes (1 for always, higher for the rare and the elders). */
	public BeastKind seldom(final int roll) {
		this.roll = roll;
		return this;
	}

	public Rank rank() {
		return this.rank;
	}

	public BeastElement element() {
		return this.element;
	}

	public @Nullable BeastElement second() {
		return this.second;
	}

	/** Its health, its rank weighed in. */
	public double health() {
		return this.health * this.rank.health;
	}

	public double armor() {
		return this.armor;
	}

	public double speed() {
		return this.speed;
	}

	public float width() {
		return this.width;
	}

	public float height() {
		return this.height;
	}

	public double length() {
		return this.length;
	}

	/** How hard its blows land against the kind itself. */
	public float power() {
		return this.rank.power;
	}

	public String hide() {
		return this.hide;
	}

	public String trophy() {
		return this.trophy;
	}

	public Use use() {
		return this.use;
	}

	public HuntSpawns.Where where() {
		return this.where;
	}

	public HuntSpawns.Arrival arrival() {
		return this.arrival;
	}

	/** One in this many times its rule fits, it comes. */
	public int seldom() {
		return this.roll > 0 ? this.roll : switch (this.rank) {
			case BASE -> 1;
			case SUBSPECIES -> 2;
			case RARE -> 8;
			case ELDER -> 12;
		};
	}

	/** Whether it leaves a gem (the rare and the elders do). */
	public boolean gem() {
		return this.rank == Rank.RARE || this.rank == Rank.ELDER;
	}

	/** Whether fire does it no harm. */
	public boolean fireproof() {
		return this.element == BeastElement.FIRE || this.element == BeastElement.BLAST || this.second == BeastElement.FIRE;
	}

	/** Whether the cold does it no harm. */
	public boolean frostproof() {
		return this.element == BeastElement.ICE || this.second == BeastElement.ICE;
	}

	public Item hideItem() {
		return java.util.Objects.requireNonNull(this.hideItem, this.id);
	}

	public Item trophyItem() {
		return java.util.Objects.requireNonNull(this.trophyItem, this.id);
	}

	public @Nullable Item gemItem() {
		return this.gemItem;
	}

	public EntityType<? extends HuntBeast> type() {
		return java.util.Objects.requireNonNull(this.type, this.id);
	}

	/** The ids of what it leaves: its hide, its trophy, and its gem if it has one. */
	public String hideId() {
		return this.id + "_" + this.hide;
	}

	public String trophyId() {
		return this.id + "_" + this.trophy;
	}

	public String gemId() {
		return this.id + "_gem";
	}
}
