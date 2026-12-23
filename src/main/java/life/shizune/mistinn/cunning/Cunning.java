package life.shizune.mistinn.cunning;

import life.shizune.mistinn.hardship.Hardship;
import life.shizune.mistinn.training.TrainingGround;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.monster.zombie.ZombifiedPiglin;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * 狡詐: the longer a world has gone on, the more its creatures have learnt. Until the tenth day they fight as they were
 * made to; from then on they slowly grow stranger and cleverer, and by the hundredth they are at the height of their
 * craft. Some things come on set days, the same on every hardship: a weapon in the hand from the fifteenth, the
 * hunters' own roll and charged blow for the walking dead from the twentieth, and a shield, a rod or a few blocks in
 * their other hand from the twenty-fifth. Easy and the epic's hunts learn more slowly in everything they do; the
 * station's course never does, as it teaches the fight as made.
 *
 * <p>What a creature shows a hunter also goes by how long that hunter has been in the world: whoever joins friends in
 * an old one meets creatures that are only a little ahead of them, and catches up with its days {@link #CATCH_UP} times as fast.
 *
 * <p>Everything a creature learns has to stay fair to the hunter who meets it: each new move shows itself before it
 * comes, a pack uses one trick at a time ({@link Budget}), nothing reacts at once ({@link #reaction}), and what a
 * creature can do is in its hands for the hunter to see.
 */
public final class Cunning {
	/** The day the creatures start to learn, and the day they have learnt all they will. */
	public static final int WAKES = 10;
	public static final int PEAK = 100;
	/** How many of the world's days a hunter gets through in each day spent in it, until they are level with it. */
	public static final int CATCH_UP = 4;
	/** A weapon in the hand. */
	public static final int ARMED = 15;
	/** The walking dead roll and charge their blows as hunters do. */
	public static final int MOVES = 20;
	/** A shield, a rod or blocks in the other hand. */
	public static final int OFF_HAND = 25;
	/** Ticks a creature takes to act on what it sees, at the start of its learning and at its height. */
	public static final int SLOW_REACTION = 10;
	public static final int QUICK_REACTION = 4;

	/** Test hook: the day every world counts as being on, or null for the world's own. */
	private static @Nullable Integer forcedDay;

	private Cunning() {
	}

	/** Sets the creatures learning: what they carry, what they read off the hunter, and the tricks of the later days. */
	public static void register() {
		// the kept and shown records are registered as the game starts, on both sides alike
		Tell.register();
		java.util.Objects.requireNonNull(Arming.LOOKED);
		java.util.Objects.requireNonNull(Laid.LAID);
		java.util.Objects.requireNonNull(Omens.TOLD);
		Budget.register();
		Arming.register();
		Wits.register();
		Moves.register();
		Guard.register();
		Rod.register();
		Mason.register();
		Laid.register();
		Omens.register();
	}

	/** Test hook: every world counts as on this day (null: its own day again). */
	public static void force(final @Nullable Integer day) {
		forcedDay = day;
	}

	/** The day a world is on, counting the first as day one (nights slept through count, as any day gone by). */
	public static int day(final MinecraftServer server) {
		if (forcedDay != null) {
			return forcedDay;
		}
		return (int) Math.min(Integer.MAX_VALUE, life.shizune.mistinn.world.WorldDay.of(server.overworld().getOverworldClockTime()));
	}

	/** How far along its learning a world's creatures are on a given day, from 0 to 1, before the hardship. */
	public static float learnt(final int day) {
		if (day <= WAKES) {
			return 0.0F;
		}
		float t = Mth.clamp((day - WAKES) / (float) (PEAK - WAKES), 0.0F, 1.0F);
		// slow at first, quickest in the middle, settling at the height
		return t * t * (3.0F - 2.0F * t);
	}

	/** How much of what is learnt a hardship lets show. */
	public static float share(final Hardship hardship) {
		return switch (hardship) {
			case EASY -> 0.5F;
			case HUNTER -> 0.4F;
			default -> 1.0F;
		};
	}

	/** How cunning the creatures of this level are now, from 0 to 1. A client's level and the station's course are never cunning. */
	public static float level(final Level level) {
		MinecraftServer server = level.getServer();
		if (level.isClientSide() || server == null || level.dimension().equals(TrainingGround.KEY)) {
			return 0.0F;
		}
		return learnt(day(server)) * share(Hardship.of(server));
	}

	/** How cunning the creatures are towards this hunter: no more than the days they have spent here have shown them. */
	public static float level(final ServerPlayer hunter) {
		float world = level(hunter.level());
		if (world <= 0.0F || forcedDay != null) {
			return world;
		}
		MinecraftServer server = hunter.level().getServer();
		return shown(day(server), hunter.getStats().getValue(Stats.CUSTOM.get(Stats.PLAY_TIME))) * share(Hardship.of(server));
	}

	/** How cunning this creature is now: towards the hunter it is after, or as the world has it. */
	public static float level(final Mob mob) {
		return mob.getTarget() instanceof ServerPlayer hunter ? level(hunter) : level(mob.level());
	}

	/** How far along their learning creatures are on a given day of the world, towards a hunter who has spent so many ticks in it. */
	public static float shown(final int day, final int ticks) {
		return learnt(Math.min(day, known(ticks)));
	}

	/** The day a hunter counts as having come to, after so many ticks in the world. */
	private static int known(final int ticks) {
		return (int) Math.min(Integer.MAX_VALUE, (long) ticks * CATCH_UP / 24000L + 1L);
	}

	/** Whether a world has come to the given day (and is not the course). */
	public static boolean reached(final Level level, final int day) {
		MinecraftServer server = level.getServer();
		return !level.isClientSide() && server != null && !level.dimension().equals(TrainingGround.KEY) && day(server) >= day;
	}

	/** Ticks a creature takes to act on what it sees: slower while it is still learning. */
	public static int reaction(final float cunning) {
		return Math.round(Mth.lerp(cunning, SLOW_REACTION, QUICK_REACTION));
	}

	/**
	 * The walking dead that learn the hunters' moves: zombies and their kin, and the salt corpses. Not the zombified
	 * piglins, who leave a hunter alone, nor the lamp thralls, whose lamp is in their hand, nor the mist shades.
	 */
	public static boolean walkingDead(final Mob mob) {
		return mob instanceof Zombie && !(mob instanceof ZombifiedPiglin) && !(mob instanceof life.shizune.mistinn.shore.LampThrall)
			&& !(mob instanceof life.shizune.mistinn.shore.MistShade);
	}
}
