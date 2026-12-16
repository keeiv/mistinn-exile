package life.shizune.mistinn.board;

import java.util.UUID;
import life.shizune.mistinn.Mistinn;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.core.Holder;
import org.jspecify.annotations.Nullable;

/**
 * One place at the board: a piece of one kind on one side, played by a hunter or by the board itself. What the
 * piece has earned in this game is kept here and not on whoever plays it, so a piece pressed again is as strong as
 * the one that crumbled.
 */
public final class BoardSlot {
	/** The six kinds of piece: how each fights, how much it takes, how fast it goes. */
	public enum Kind {
		/** 鋒: goes in with the blade. */
		BLADE("blade", 64.0, 6.0, 4.0, 0.31, 2.4, 22),
		/** 盾: stands in front and stays there. */
		SHIELD("shield", 96.0, 4.5, 10.0, 0.28, 2.4, 24),
		/** 弓: looses from behind the line. */
		BOW("bow", 46.0, 5.0, 2.0, 0.30, 15.0, 30),
		/** 銃: one heavy shot, and a long time over the next. */
		GUN("gun", 42.0, 11.0, 2.0, 0.29, 19.0, 70),
		/** 醫: keeps the others on their feet. */
		MENDER("mender", 52.0, 3.5, 3.0, 0.30, 2.4, 24),
		/** 斥: quick, and seldom where it was. */
		SCOUT("scout", 50.0, 5.5, 3.0, 0.36, 2.4, 18);

		public final String id;
		public final double life;
		public final double blow;
		public final double armour;
		public final double pace;
		/** How far it reaches, and how many ticks lie between two of its blows. */
		public final double reach;
		public final int rest;

		Kind(final String id, final double life, final double blow, final double armour, final double pace, final double reach, final int rest) {
			this.id = id;
			this.life = life;
			this.blow = blow;
			this.armour = armour;
			this.pace = pace;
			this.reach = reach;
			this.rest = rest;
		}

		public boolean ranged() {
			return this.reach > 4.0;
		}

		public static Kind byIndex(final int index) {
			return values()[Math.floorMod(index, values().length)];
		}
	}

	/** What salt is spent on at the box: a keener edge, a thicker coat, more of oneself, a longer stride. */
	public enum Buy {
		EDGE,
		COAT,
		BODY,
		STRIDE;

		/** How many times each can be bought, and what the next one costs. */
		public static final int TIERS = 5;

		public static int cost(final int have) {
			return 180 + 140 * have;
		}
	}

	/** The highest a piece grows in one game, and what each step of growing takes. */
	public static final int TOP = 12;
	private static final Identifier GROWN = Mistinn.id("board_grown");
	private static final Identifier BOUGHT = Mistinn.id("board_bought");

	public final Board.Side side;
	public final int index;
	public Kind kind;
	/** The hunter who plays it, or null for a piece the board plays. */
	public @Nullable UUID hunter;
	/** The board's own piece standing for this place just now, if it has one and it stands. */
	public @Nullable BoardPiece piece;
	public int salt;
	public int grown = 1;
	public int learnt;
	public int felled;
	public int fallen;
	public int helped;
	/** How many it has felled since it last fell itself. */
	public int run;
	public final int[] bought = new int[Buy.values().length];
	/** The game time it is pressed again, or 0 while it stands. */
	public long pressedAt;
	/** Which road it is sent to, and whether it has been called off that road for something else. */
	public int road;
	public BoardDirector.Duty duty = BoardDirector.Duty.HOLD;
	public int dutyRoad;
	/** The game time each of its three skills may be done again. */
	public final long[] ready = new long[BoardSkill.COUNT];
	/** For a place a hunter plays: what they asked it to strike (an entity's id, or -1), when its next blow may fall, and the way home if they stand for it. */
	public int target = -1;
	public long nextBlow;
	/** For a place a hunter plays: how much of it is left. Their own body is never touched on the board; the place is what is worn down. */
	public float life;
	public long struckAt;
	public long homeAt;
	public net.minecraft.world.phys.Vec3 homeFrom = net.minecraft.world.phys.Vec3.ZERO;

	BoardSlot(final Board.Side side, final int index, final Kind kind) {
		this.side = side;
		this.index = index;
		this.kind = kind;
	}

	/** How much a hunter's place holds when whole: what a piece of its kind the board plays would. */
	public float lifeMost() {
		return (float) (this.kind.life * (1.0 + 0.10 * (this.grown - 1)) * (1.0 + 0.12 * this.bought[Buy.BODY.ordinal()]));
	}

	/** How much is left of a body on the board, and how much it holds whole: a hunter's by their place, anything else's its own. */
	static float life(final LivingEntity body) {
		BoardSlot slot = body instanceof net.minecraft.server.level.ServerPlayer ? BoardPlay.slotOf(body) : null;
		return slot == null ? body.getHealth() : slot.life;
	}

	static float most(final LivingEntity body) {
		BoardSlot slot = body instanceof net.minecraft.server.level.ServerPlayer ? BoardPlay.slotOf(body) : null;
		return slot == null ? body.getMaxHealth() : slot.lifeMost();
	}

	/** Gives a body back a share of itself. */
	static void mend(final LivingEntity body, final float share) {
		BoardSlot slot = body instanceof net.minecraft.server.level.ServerPlayer ? BoardPlay.slotOf(body) : null;
		if (slot == null) {
			body.heal(body.getMaxHealth() * share);
		} else {
			slot.life = Math.min(slot.lifeMost(), slot.life + slot.lifeMost() * share);
		}
	}

	/** What it takes to grow from {@code grown} to the next. */
	public static int toGrow(final int grown) {
		return 60 + 45 * grown;
	}

	/** Takes in what was learnt; gives whether the piece grew. */
	public boolean learn(final int amount) {
		boolean grew = false;
		float share = this.life / this.lifeMost();
		this.learnt += amount;
		while (this.grown < TOP && this.learnt >= toGrow(this.grown)) {
			this.learnt -= toGrow(this.grown);
			this.grown++;
			grew = true;
		}
		this.life = share * this.lifeMost();
		return grew;
	}

	/** Buys the next of something, if the salt is there and there is a next. */
	public boolean buy(final Buy what) {
		int have = this.bought[what.ordinal()];
		if (have >= Buy.TIERS || this.salt < Buy.cost(have)) {
			return false;
		}
		float share = this.life / this.lifeMost();
		this.salt -= Buy.cost(have);
		this.bought[what.ordinal()] = have + 1;
		this.life = share * this.lifeMost();
		return true;
	}

	/** Everything it has spent, for weighing one side against the other. */
	public int worth() {
		int worth = this.salt;
		for (int have : this.bought) {
			for (int i = 0; i < have; i++) {
				worth += Buy.cost(i);
			}
		}
		return worth;
	}

	private static void set(final LivingEntity body, final Holder<Attribute> attribute, final Identifier id, final double amount, final AttributeModifier.Operation how) {
		AttributeInstance instance = body.getAttribute(attribute);
		if (instance == null) {
			return;
		}
		instance.removeModifier(id);
		if (amount != 0.0) {
			instance.addTransientModifier(new AttributeModifier(id, amount, how));
		}
	}

	/**
	 * Makes a body as strong as this place has become: a tenth more of itself and of its blow for every step grown,
	 * and what was bought on top. A hunter's own body keeps its own life; the rest is theirs as it is the board's.
	 */
	public void fit(final LivingEntity body, final boolean life) {
		double grown = 0.10 * (this.grown - 1);
		set(body, Attributes.ATTACK_DAMAGE, GROWN, grown * 0.8, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
		set(body, Attributes.ATTACK_DAMAGE, BOUGHT, 0.12 * this.bought[Buy.EDGE.ordinal()], AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
		set(body, Attributes.ARMOR, BOUGHT, 2.5 * this.bought[Buy.COAT.ordinal()], AttributeModifier.Operation.ADD_VALUE);
		set(body, Attributes.MOVEMENT_SPEED, BOUGHT, 0.04 * this.bought[Buy.STRIDE.ordinal()], AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
		if (life) {
			float share = body.getHealth() / body.getMaxHealth();
			set(body, Attributes.MAX_HEALTH, GROWN, grown, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
			set(body, Attributes.MAX_HEALTH, BOUGHT, 0.12 * this.bought[Buy.BODY.ordinal()], AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
			body.setHealth(share * body.getMaxHealth());
		} else {
			// a hunter walks as fast as a piece of their kind the board plays would, a longer stride bought included: a
			// hunter's walk goes with the square of a piece's pace, so the stride goes into the pace, not on top of it
			double pace = this.kind.pace * 1.1 * (1.0 + 0.04 * this.bought[Buy.STRIDE.ordinal()]);
			set(body, Attributes.MOVEMENT_SPEED, BOUGHT, 0.0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
			set(body, Attributes.MOVEMENT_SPEED, GROWN, pace * pace / 0.1 - 1.0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
		}
	}

	/** Takes everything the board gave a body off it again. */
	public static void strip(final LivingEntity body) {
		BoardSkill.unmark(body);
		for (Holder<Attribute> attribute : java.util.List.of(Attributes.ATTACK_DAMAGE, Attributes.ARMOR, Attributes.MOVEMENT_SPEED, Attributes.MAX_HEALTH, Attributes.ARMOR_TOUGHNESS)) {
			AttributeInstance instance = body.getAttribute(attribute);
			if (instance != null) {
				instance.removeModifier(GROWN);
				instance.removeModifier(BOUGHT);
			}
		}
	}
}
