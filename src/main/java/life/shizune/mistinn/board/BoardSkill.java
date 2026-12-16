package life.shizune.mistinn.board;

import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import life.shizune.mistinn.Mistinn;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The three things each kind of piece can do besides its plain blow, and what they leave on whoever they touch for
 * a while: slowed, quickened, keener, or harder to hurt. A hunter's place and the board's own pieces use the same
 * three, with the same waits.
 */
public final class BoardSkill {
	/** How a skill is laid on the board. */
	public enum Shape {
		/** Everything of the other side around a point within range. */
		POINT,
		/** Everything of the other side around the one who does it. */
		AROUND,
		/** The first of the other side along a line. */
		FIRST,
		/** Everything of the other side along a line. */
		THROUGH,
		/** A leap towards a point, and whatever the skill does lands where the leap ends. */
		LEAP,
		/** Something for oneself alone. */
		SELF,
		/** Something for every one of one's own side near. */
		OWN
	}

	/** One skill: where it lands, what it takes, and what it leaves behind. */
	public record Skill(String id, Shape shape, double range, double radius, double blows, double slow, double ward, double keen, double haste,
		double mends, int lasts, int rest, int from) {
	}

	/** How many skills a kind has. */
	public static final int COUNT = 3;
	private static final Identifier SLOWED = Mistinn.id("board_slowed");
	private static final Identifier QUICK = Mistinn.id("board_quick");
	/** How hard the shove sends a piece or pawn back, a little more than a blow once did. */
	private static final double SHOVE = 0.6;

	private static final Skill[][] SKILLS = {
		// blade: a wide cut, a leap in, an edge that bites harder for a while
		{new Skill("cleave", Shape.AROUND, 0.0, 3.4, 1.6, 0.0, 0.0, 0.0, 0.0, 0.0, 0, 120, 1),
			new Skill("lunge", Shape.LEAP, 7.0, 2.4, 1.1, 0.3, 0.0, 0.0, 0.0, 0.0, 30, 200, 2),
			new Skill("whet", Shape.SELF, 0.0, 0.0, 0.0, 0.0, 0.0, 0.5, 0.15, 0.0, 100, 320, 3)},
		// shield: a shove that slows, a wall for oneself, a wall for everyone near
		{new Skill("shove", Shape.AROUND, 0.0, 3.2, 0.9, 0.5, 0.0, 0.0, 0.0, 0.0, 50, 160, 1),
			new Skill("brace", Shape.SELF, 0.0, 0.0, 0.0, 0.0, 0.55, 0.0, 0.0, 0.0, 80, 320, 2),
			new Skill("rally", Shape.OWN, 0.0, 7.0, 0.0, 0.0, 0.3, 0.0, 0.0, 0.0, 80, 400, 3)},
		// bow: one drawn full, a step away, arrows over a patch of ground
		{new Skill("drawn", Shape.FIRST, 18.0, 0.9, 2.2, 0.0, 0.0, 0.0, 0.0, 0.0, 0, 140, 1),
			new Skill("skip", Shape.LEAP, 5.5, 0.0, 0.0, 0.0, 0.0, 0.0, 0.3, 0.0, 40, 240, 2),
			new Skill("rain", Shape.POINT, 16.0, 4.0, 1.4, 0.3, 0.0, 0.0, 0.0, 0.0, 40, 280, 3)},
		// gun: a ball through the whole line, smoke that slows, a steadied hand
		{new Skill("bore", Shape.THROUGH, 20.0, 0.9, 1.5, 0.0, 0.0, 0.0, 0.0, 0.0, 0, 180, 1),
			new Skill("smoke", Shape.POINT, 14.0, 4.2, 0.3, 0.45, 0.0, 0.0, 0.0, 0.0, 60, 280, 2),
			new Skill("steady", Shape.SELF, 0.0, 0.0, 0.0, 0.0, 0.0, 0.6, 0.0, 0.0, 120, 360, 3)},
		// mender: mends everyone near, a veil over them, a thrust that slows
		{new Skill("mend", Shape.OWN, 0.0, 7.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.3, 0, 160, 1),
			new Skill("thrust", Shape.FIRST, 5.0, 1.1, 1.4, 0.4, 0.0, 0.0, 0.0, 0.0, 40, 140, 2),
			new Skill("veil", Shape.OWN, 0.0, 7.0, 0.0, 0.0, 0.35, 0.0, 0.0, 0.0, 70, 360, 3)},
		// scout: a long leap, a blow where it hurts, a burst of speed
		{new Skill("dart", Shape.LEAP, 8.5, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0, 140, 1),
			new Skill("gouge", Shape.AROUND, 0.0, 2.6, 2.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0, 160, 2),
			new Skill("sprint", Shape.SELF, 0.0, 0.0, 0.0, 0.0, 0.0, 0.2, 0.4, 0.0, 80, 280, 3)},
	};

	/** What is left on someone for a while: harder to hurt and keener, each running out in its own time. */
	private static final class Mark {
		long wardUntil;
		long keenUntil;
		double ward;
		double keen;
	}

	private static final Map<Integer, Mark> MARKS = new HashMap<>();
	/** When a slowing and a quickening run out, kept apart so a long one never stretches a short one. */
	private static final Map<Integer, Long> SLOW_UNTIL = new HashMap<>();
	private static final Map<Integer, Long> QUICK_UNTIL = new HashMap<>();

	private BoardSkill() {
	}

	public static Skill of(final BoardSlot.Kind kind, final int which) {
		return SKILLS[kind.ordinal()][Math.floorMod(which, COUNT)];
	}

	/** Takes off a body whatever the skills left on how fast it goes. */
	static void unmark(final LivingEntity body) {
		pace(body, SLOWED, 0.0);
		pace(body, QUICK, 0.0);
		MARKS.remove(body.getId());
		SLOW_UNTIL.remove(body.getId());
		QUICK_UNTIL.remove(body.getId());
	}

	static void clear() {
		MARKS.clear();
		SLOW_UNTIL.clear();
		QUICK_UNTIL.clear();
	}

	/** What a blow takes from this one, times, for what was laid on them. */
	static float ward(final LivingEntity body) {
		Mark mark = MARKS.get(body.getId());
		return mark == null || mark.wardUntil < BoardPlay.now() ? 1.0F : (float) (1.0 - mark.ward);
	}

	/** What this one's blows give, times, for what was laid on them. */
	static float keen(final LivingEntity body) {
		Mark mark = MARKS.get(body.getId());
		return mark == null || mark.keenUntil < BoardPlay.now() ? 1.0F : (float) (1.0 + mark.keen);
	}

	/** What the kind's weapon adds to a blow in the hand, as it adds to a piece holding it. */
	public static double weaponBlow(final BoardSlot.Kind kind) {
		return new ItemStack(BoardKind.weapon(kind)).getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY)
			.compute(Attributes.ATTACK_DAMAGE, 0.0, EquipmentSlot.MAINHAND);
	}

	/** What a place's plain blow takes: its kind's and its weapon's, more for each step grown and each edge bought, and what was laid on it. */
	static float blow(final LivingEntity body, final BoardSlot slot) {
		if (!(body instanceof ServerPlayer)) {
			return (float) body.getAttributeValue(Attributes.ATTACK_DAMAGE) * keen(body);
		}
		// the kind's weapon counts for a hunter's place as it does in a piece's hand
		return (float) ((slot.kind.blow + weaponBlow(slot.kind)) * (1.0 + 0.08 * (slot.grown - 1)) * (1.0 + 0.12 * slot.bought[BoardSlot.Buy.EDGE.ordinal()])) * keen(body);
	}

	/** Lets what has run out fall away. */
	static void second(final ServerLevel board) {
		long now = BoardPlay.now();
		MARKS.values().removeIf(mark -> mark.wardUntil < now && mark.keenUntil < now);
		fall(board, SLOW_UNTIL, SLOWED, now);
		fall(board, QUICK_UNTIL, QUICK, now);
	}

	private static void fall(final ServerLevel board, final Map<Integer, Long> until, final Identifier id, final long now) {
		for (Iterator<Map.Entry<Integer, Long>> it = until.entrySet().iterator(); it.hasNext();) {
			Map.Entry<Integer, Long> entry = it.next();
			if (entry.getValue() < now) {
				if (board.getEntity(entry.getKey()) instanceof LivingEntity body) {
					pace(body, id, 0.0);
				}
				it.remove();
			}
		}
	}

	private static void pace(final LivingEntity body, final Identifier id, final double amount) {
		AttributeInstance speed = body.getAttribute(Attributes.MOVEMENT_SPEED);
		if (speed == null) {
			return;
		}
		speed.removeModifier(id);
		if (amount != 0.0) {
			speed.addTransientModifier(new AttributeModifier(id, amount, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
		}
	}

	private static void quicken(final LivingEntity body, final Identifier id, final double amount, final int ticks) {
		if (body instanceof BoardPost) {
			return;
		}
		Map<Integer, Long> until = id.equals(SLOWED) ? SLOW_UNTIL : QUICK_UNTIL;
		long now = BoardPlay.now();
		AttributeInstance speed = body.getAttribute(Attributes.MOVEMENT_SPEED);
		AttributeModifier on = speed == null ? null : speed.getModifier(id);
		// a weaker one laid over a stronger one still running only makes it last
		boolean stronger = on == null || until.getOrDefault(body.getId(), Long.MIN_VALUE) < now || Math.abs(amount) >= Math.abs(on.amount());
		if (stronger) {
			pace(body, id, amount);
		}
		until.merge(body.getId(), now + ticks, Math::max);
	}

	private static void mark(final LivingEntity body, final double ward, final double keen, final int ticks) {
		Mark mark = MARKS.computeIfAbsent(body.getId(), id -> new Mark());
		long now = BoardPlay.now();
		if (ward > 0.0) {
			mark.ward = mark.wardUntil >= now ? Math.max(mark.ward, ward) : ward;
			mark.wardUntil = Math.max(mark.wardUntil, now + ticks);
		}
		if (keen > 0.0) {
			mark.keen = mark.keenUntil >= now ? Math.max(mark.keen, keen) : keen;
			mark.keenUntil = Math.max(mark.keenUntil, now + ticks);
		}
	}

	/** Whether a place may do this now: grown enough for it, and rested since the last time. */
	static boolean ready(final BoardSlot slot, final int which) {
		Skill skill = of(slot.kind, which);
		return slot.grown >= skill.from() && BoardPlay.now() >= slot.ready[which];
	}

	/**
	 * Does a place's skill towards a point; gives whether it was done. The point is brought within the skill's
	 * range first, so a hunter pointing far away does the skill as far as it goes.
	 */
	static boolean cast(final ServerLevel level, final LivingEntity self, final BoardSlot slot, final int which, final Vec3 asked) {
		if (which < 0 || which >= COUNT || !ready(slot, which) || !self.isAlive()) {
			return false;
		}
		Skill skill = of(slot.kind, which);
		Board.Side side = slot.side;
		Vec3 from = self.position();
		Vec3 flat = new Vec3(asked.x - from.x, 0.0, asked.z - from.z);
		double away = flat.length();
		// a point too near to say which way (or too far to measure) is taken as wherever the one doing it faces
		Vec3 heading = away < 0.01 || !Double.isFinite(away) ? Vec3.directionFromRotation(0.0F, self.getYRot()) : flat.scale(1.0 / away);
		Vec3 at = from.add(heading.scale(Math.min(away, skill.range())));
		float blow = blow(self, slot) * (float) skill.blows();
		List<LivingEntity> struck = List.of();
		switch (skill.shape()) {
			case POINT -> struck = BoardPlay.near(at, side.other(), skill.radius(), unit -> true);
			case AROUND -> {
				at = from;
				struck = BoardPlay.near(from, side.other(), skill.radius(), unit -> true);
			}
			case FIRST, THROUGH -> {
				Vec3 end = from.add(heading.scale(skill.range()));
				struck = along(from, end, side.other(), skill.radius(), skill.shape() == Shape.FIRST);
				at = struck.isEmpty() || skill.shape() == Shape.THROUGH ? end : struck.getFirst().position();
				BoardPlay.bolt(level, self.getEyePosition(), at.add(0.0, 1.0, 0.0), side);
			}
			case LEAP -> {
				at = land(from, heading, Math.min(Math.max(away, 2.0), skill.range()));
				BoardPlay.bolt(level, from.add(0.0, 0.6, 0.0), at.add(0.0, 0.6, 0.0), side);
				self.teleportTo(at.x, at.y, at.z);
				if (skill.radius() > 0.0) {
					struck = BoardPlay.near(at, side.other(), skill.radius(), unit -> true);
				}
			}
			case SELF -> at = from;
			case OWN -> {
				at = from;
				// the one who does it is blessed once, below, like any skill laid on oneself
				for (LivingEntity own : BoardPlay.near(from, side, skill.radius(), unit -> unit != self && !(unit instanceof BoardPost))) {
					bless(own, skill);
				}
			}
			default -> {
			}
		}
		if (skill.shape() == Shape.SELF || skill.shape() == Shape.LEAP || skill.shape() == Shape.OWN) {
			bless(self, skill);
		}
		for (LivingEntity foe : struck) {
			if (blow > 0.0F) {
				if (self instanceof ServerPlayer player) {
					BoardOrders.hit(level, player, foe, blow);
				} else {
					foe.hurtServer(level, self.damageSources().mobAttack(self), blow);
				}
			}
			if (skill.slow() > 0.0) {
				quicken(foe, SLOWED, -skill.slow(), skill.lasts());
			}
			// the shove moves what it strikes: pieces, pawns and a hunter of the other side all shrug off a blow's own
			// push on the board, so this one is its own; a hunter walks by their own hand, and is told of it
			if (skill.id().equals("shove") && (foe instanceof BoardPiece || foe instanceof BoardPawn || foe instanceof ServerPlayer)) {
				Vec3 back = foe.position().subtract(from).multiply(1.0, 0.0, 1.0);
				if (back.lengthSqr() > 1.0E-4) {
					back = back.normalize().scale(SHOVE);
					foe.setDeltaMovement(foe.getDeltaMovement().add(back.x, 0.2, back.z));
					// what others see of it, and, for a hunter, their own client too: only that one moves them
					foe.needsSync = true;
					foe.syncVelocity = true;
				}
			}
		}
		slot.ready[which] = BoardPlay.now() + skill.rest();
		self.swing(InteractionHand.MAIN_HAND, net.minecraft.world.item.component.SwingAnimation.DEFAULT, true);
		ring(level, at, Math.max(skill.radius(), 1.0), side);
		level.playSound(null, at.x, at.y, at.z, sound(skill), SoundSource.PLAYERS, 1.0F, 0.9F + which * 0.15F);
		return true;
	}

	private static void bless(final LivingEntity own, final Skill skill) {
		if (skill.ward() > 0.0 || skill.keen() > 0.0) {
			mark(own, skill.ward(), skill.keen(), skill.lasts());
		}
		if (skill.haste() > 0.0) {
			quicken(own, QUICK, skill.haste(), skill.lasts());
		}
		if (skill.mends() > 0.0) {
			BoardSlot.mend(own, (float) skill.mends());
		}
	}

	private static SoundEvent sound(final Skill skill) {
		return switch (skill.shape()) {
			case FIRST, THROUGH -> SoundEvents.TRIDENT_THROW.value();
			case LEAP -> SoundEvents.BREEZE_JUMP;
			case SELF, OWN -> SoundEvents.AMETHYST_BLOCK_CHIME;
			default -> SoundEvents.PLAYER_ATTACK_SWEEP;
		};
	}

	/** Everything of a side within {@code width} of a line, nearest first; only the nearest if asked. */
	private static List<LivingEntity> along(final Vec3 from, final Vec3 to, final Board.Side side, final double width, final boolean first) {
		Vec3 line = to.subtract(from);
		double length = line.length();
		Vec3 unit = line.scale(1.0 / Math.max(length, 0.01));
		List<LivingEntity> found = new java.util.ArrayList<>();
		for (LivingEntity foe : BoardPlay.units(side)) {
			// a post that cannot be struck yet is passed by, as the pawns pass it: it does not soak up a shot
			if (!foe.isAlive() || foe instanceof BoardPost post && !BoardPlay.open(post)) {
				continue;
			}
			Vec3 rel = foe.position().subtract(from);
			double on = rel.x * unit.x + rel.z * unit.z;
			if (on < 0.0 || on > length) {
				continue;
			}
			double off = Math.abs(rel.x * unit.z - rel.z * unit.x);
			if (off <= width + foe.getBbWidth() * 0.5) {
				found.add(foe);
			}
		}
		found.sort(java.util.Comparator.comparingDouble(foe -> foe.distanceToSqr(from)));
		return first && found.size() > 1 ? List.of(found.getFirst()) : found;
	}

	/**
	 * Where a leap ends: as far as asked, or as far as the board is open. One leaping from where nobody could stand
	 * (the kerb's edge, hard by a heart it is striking) is not stopped by that: the leap carries on to open ground,
	 * and only stops once it has reached it and leaves it again.
	 */
	public static Vec3 land(final Vec3 from, final Vec3 heading, final double far) {
		Vec3 best = from;
		boolean reached = BoardRoutes.free(from);
		double heart = BoardRoutes.toHeart(from);
		for (double d = 0.5; d <= far + 0.01; d += 0.5) {
			Vec3 at = from.add(heading.scale(Math.min(d, far)));
			if (!BoardRoutes.free(at)) {
				// out of where nobody may stand, but never on into a heart and out of its other side
				double nearer = BoardRoutes.toHeart(at);
				if (reached || BoardRoutes.inHeart(at) && nearer < heart) {
					break;
				}
				heart = nearer;
				continue;
			}
			reached = true;
			best = at;
		}
		return best;
	}

	private static void ring(final ServerLevel level, final Vec3 at, final double radius, final Board.Side side) {
		DustParticleOptions dust = new DustParticleOptions(side.colour, 1.3F);
		int motes = Math.max(10, (int) (radius * 8.0));
		for (int i = 0; i < motes; i++) {
			double turn = Math.PI * 2.0 * i / motes;
			level.sendParticles(dust, at.x + Math.cos(turn) * radius, at.y + 0.25, at.z + Math.sin(turn) * radius, 1, 0.0, 0.0, 0.0, 0.0);
		}
	}

	/**
	 * A piece the board plays does whatever of its three is worth doing against the one it is fighting: what hurts
	 * when the foe is in it, what guards when it is hurt itself, what mends when someone near is.
	 */
	static void auto(final ServerLevel level, final LivingEntity self, final BoardSlot slot, final @Nullable LivingEntity foe) {
		float share = BoardSlot.life(self) / BoardSlot.most(self);
		for (int which = 0; which < COUNT; which++) {
			if (!ready(slot, which)) {
				continue;
			}
			Skill skill = of(slot.kind, which);
			double away = foe == null ? Double.MAX_VALUE : self.distanceTo(foe);
			boolean worth = switch (skill.shape()) {
				case POINT, FIRST, THROUGH -> foe != null && away <= skill.range();
				case AROUND -> foe != null && away <= skill.radius();
				case LEAP -> foe != null && skill.blows() > 0.0 && away > 3.5 && away <= skill.range() + 1.0 && !(foe instanceof BoardPost);
				case SELF -> foe != null && away <= slot.kind.reach + 3.0 && (skill.ward() <= 0.0 || share < 0.6F);
				case OWN -> skill.mends() > 0.0 ? hurtNear(self, slot, skill.radius()) : foe != null && share < 0.7F;
			};
			if (worth && cast(level, self, slot, which, foe == null ? self.position() : foe.position())) {
				return;
			}
		}
	}

	private static boolean hurtNear(final LivingEntity self, final BoardSlot slot, final double radius) {
		for (LivingEntity own : BoardPlay.near(self.position(), slot.side, radius, unit -> !(unit instanceof BoardPost) && !(unit instanceof BoardPawn))) {
			if (BoardSlot.life(own) < BoardSlot.most(own) * 0.6F) {
				return true;
			}
		}
		return false;
	}
}
