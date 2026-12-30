package life.shizune.mistinn.trial;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.achievement.AchievementService;
import life.shizune.mistinn.awakening.Unbinding;
import life.shizune.mistinn.board.Board;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.duel.Duel;
import life.shizune.mistinn.duel.DuelLevel;
import life.shizune.mistinn.duel.DuelService;
import life.shizune.mistinn.fix.Fleeting;
import life.shizune.mistinn.hardship.Hardship;
import life.shizune.mistinn.hunt.Frenzy;
import life.shizune.mistinn.hunt.GreatBeast;
import life.shizune.mistinn.hunt.HuntChain;
import life.shizune.mistinn.hunt.HuntLog;
import life.shizune.mistinn.salt.SaltService;
import life.shizune.mistinn.skill.SkillService;
import life.shizune.mistinn.skill.SkillTree;
import life.shizune.mistinn.skill.Skills;
import life.shizune.mistinn.story.WorldMode;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.storage.LevelResource;
import org.jspecify.annotations.Nullable;

/**
 * Keeps the hardest challenges ({@link Trial}): what counts toward them, what one pays when it is met, and those met head
 * on, which are written in a book outside every world ({@link TrialBook}). They are asked of a world at 普通 or 鏽錨站;
 * what is done in an easier one is not held against anyone and not counted either. In a head-on world only the fights
 * themselves count, and only those at the hardest.
 *
 * <p>What a fight was like is {@link Bouts}'s to follow, how a hunter moves {@link TrialFeet}'s; what is done over days
 * is counted here.
 */
public final class Trials {
	/** What a tide unscathed asks for besides: this many brought down before dawn. */
	public static final int TIDE_KILLS = 40;
	/** How often the distance walked is looked at, in ticks. */
	private static final int STEP = 100;
	/** One a cage put into the world: it counts for nothing, however many come out of it. */
	private static final AttachmentType<Boolean> CAGED = AttachmentRegistry.createPersistent(Mistinn.id("caged"), com.mojang.serialization.Codec.BOOL);

	/** How a hunter is doing in the tide that is up. */
	private static final class Night {
		private int kills;
		private boolean harmed;
	}

	private static final Map<UUID, Night> NIGHTS = Fleeting.byHunter();

	private Trials() {
	}

	public static void register() {
		Tally.register();
		Boons.register();
		Bouts.register();
		TrialFeet.register();
		ServerPlayerEvents.JOIN.register(Trials::joined);
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % STEP == 0) {
				server.getPlayerList().getPlayers().forEach(Trials::walked);
			}
		});
	}

	// ── What counts ───────────────────────────────────────────────

	/** Whether what this hunter does out in the world counts now: a world hard enough, and not a practice one. */
	public static boolean afield(final ServerPlayer player) {
		if (!BodyService.applies(player) || Board.is(player.level()) || WorldMode.of(player.level().getServer()).drill()) {
			return false;
		}
		return hard(player);
	}

	/** Whether this world is one the challenges are asked of. */
	private static boolean hard(final ServerPlayer player) {
		Hardship hardship = Hardship.of(player);
		return hardship == Hardship.NORMAL || hardship == Hardship.RUST_ANCHOR;
	}

	/** Whether this hunter is in a head-on fight now, at this level or a harder one. */
	public static boolean headOn(final ServerPlayer player, final DuelLevel least) {
		if (!DuelService.practice(player.level())) {
			return false;
		}
		DuelService.State state = DuelService.state(player);
		return state.phase() == DuelService.FIGHT && DuelLevel.byIndex(state.level()).compareTo(least) >= 0;
	}

	/** Whether a fight this hunter is in counts: afield, or head on at the hardest. */
	static boolean fights(final ServerPlayer player) {
		return afield(player) || headOn(player, DuelLevel.VETERAN);
	}

	// ── What has been met ─────────────────────────────────────────

	public static boolean has(final Player player, final Trial trial) {
		return AchievementService.has(player, trial.advancement());
	}

	/** How many of them this hunter has met. */
	public static int met(final Player player) {
		int met = 0;
		for (Trial trial : Trial.values()) {
			met += has(player, trial) ? 1 : 0;
		}
		return met;
	}

	/**
	 * A challenge is met. Its card is shown, its salt paid and its skill learnt; head on, only the card is shown and the
	 * book written, and the rest waits in the hunter's own worlds: the skill in every one, the salt in the first hard enough.
	 */
	public static void met(final ServerPlayer player, final Trial trial) {
		if (has(player, trial)) {
			return;
		}
		if (DuelService.practice(player.level())) {
			if (owner(player)) {
				TrialBook.meet(player.getUUID(), trial);
				if (AchievementService.keep(player, trial.advancement(), true)) {
					player.sendSystemMessage(Component.translatable("message.mistinn.trial.elsewhere").withStyle(ChatFormatting.GRAY));
				}
			}
			return;
		}
		give(player, trial, true);
	}

	/** Gives a hunter a challenge as met, with what it teaches; its salt only if {@code paid}. */
	public static void give(final ServerPlayer player, final Trial trial, final boolean paid) {
		if (!AchievementService.keep(player, trial.advancement(), true)) {
			return;
		}
		if (paid) {
			SaltService.add(player, trial.reward);
		}
		Boons.refresh(player);
		player.sendSystemMessage(Component.translatable("message.mistinn.trial.learnt", Component.translatable(trial.boon.key()).withStyle(ChatFormatting.AQUA),
			Component.translatable(trial.boon.descriptionKey())));
		all(player);
	}

	/** All the rest are met: the last is too. On someone else's server those that can only be met head on are not waited for. */
	private static int towardsLast(final ServerPlayer player) {
		int met = 0;
		for (Trial trial : Trial.values()) {
			if (trial != Trial.MELLOW_WISH && (has(player, trial) || trial.headOn() && !owner(player))) {
				met++;
			}
		}
		return met;
	}

	/** The seal checks the record as well as the last wish, even after a challenge has been revoked. */
	public static boolean complete(final ServerPlayer player) {
		return has(player, Trial.MELLOW_WISH) && towardsLast(player) == Trial.MELLOW_WISH.goal;
	}

	private static void all(final ServerPlayer player) {
		if (!has(player, Trial.MELLOW_WISH)) {
			Tally.set(player, Trial.MELLOW_WISH, towardsLast(player));
		}
	}

	/** Whether this is a world of the hunter's own, on their own machine, where their book lies. */
	private static boolean owner(final ServerPlayer player) {
		return player.level().getServer().isSingleplayerOwner(player.nameAndId());
	}

	// ── Coming into a world ───────────────────────────────────────

	/** What the book holds is brought into the world, and what the hunter did in it before is counted. */
	public static void joined(final ServerPlayer player) {
		if (WorldMode.of(player.level().getServer()) == WorldMode.TRAINING) {
			return;
		}
		boolean practice = DuelService.practice(player.level());
		if (owner(player)) {
			for (Trial trial : TrialBook.met(player.getUUID())) {
				if (has(player, trial)) {
					continue;
				}
				if (practice) {
					// shown as met, and not met again
					AchievementService.keep(player, trial.advancement(), false);
				} else {
					// paid once, and not spent on a world too easy to count
					give(player, trial, hard(player) && TrialBook.pays(player.getUUID(), trial, save(player.level().getServer())));
				}
			}
			if (!has(player, Trial.EVERY_NAME)) {
				Tally.set(player, Trial.EVERY_NAME, TrialBook.names(player.getUUID()));
			}
		}
		// a row is fought in one sitting
		Tally.unmark(player, Trial.ALL_NIGHT);
		Tally.lose(player, Trial.NETHER_WALK);
		Boons.refresh(player);
		if (afield(player)) {
			learned(player);
			walked(player);
		}
		if (Tally.first(player) && afield(player)) {
			// what was done before any of this was asked for still stands
			logged(player);
		}
		if (!practice) {
			all(player);
		}
	}

	/** The folder a world is kept in. */
	private static String save(final MinecraftServer server) {
		return server.getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize().getFileName().toString();
	}

	// ── What is done over days ────────────────────────────────────

	/** A creature came out of a cage, or anything else that makes them without end. */
	public static void caged(final LivingEntity creature) {
		creature.setAttached(CAGED, true);
	}

	/** A creature brought down by this hunter. */
	public static void killed(final ServerPlayer hunter, final LivingEntity creature) {
		if (!(creature instanceof Enemy) || creature.getAttachedOrElse(CAGED, false) || !afield(hunter)) {
			return;
		}
		Tally.add(hunter, Trial.TEN_THOUSAND, 1);
		Tally.add(hunter, Trial.NEVER_DOWN, 1);
		Night night = NIGHTS.get(hunter.getUUID());
		if (night != null) {
			night.kills++;
		}
	}

	/** The hunter has gone down, or died: what must be done without falling begins again. */
	public static void fell(final ServerPlayer hunter) {
		if (!DuelService.practice(hunter.level())) {
			Tally.lose(hunter, Trial.NEVER_DOWN);
		}
		Tally.lose(hunter, Trial.THREE_CLEAN);
	}

	/** The tide is up over this hunter. */
	public static void tideRose(final ServerPlayer hunter) {
		if (afield(hunter)) {
			NIGHTS.put(hunter.getUUID(), new Night());
		}
	}

	/** Dawn, and they were there when it rose and have not fallen since. */
	public static void tideFell(final ServerPlayer hunter) {
		Night night = NIGHTS.remove(hunter.getUUID());
		if (!afield(hunter)) {
			return;
		}
		Tally.add(hunter, Trial.TWENTY_TIDES, 1);
		if (night != null && !night.harmed && night.kills >= TIDE_KILLS && Bouts.fair(hunter)) {
			met(hunter, Trial.DRY_TIDE);
		}
	}

	/** Something hurt this hunter, whatever it was and however little it took. */
	static void harmed(final ServerPlayer hunter) {
		Night night = NIGHTS.get(hunter.getUUID());
		if (night != null) {
			night.harmed = true;
		}
	}

	/** An expedition came home from. */
	public static void homecoming(final ServerPlayer hunter) {
		if (afield(hunter)) {
			Tally.add(hunter, Trial.THIRTY_TRIPS, 1);
		}
	}

	/** And one that was not. */
	public static void strayed(final ServerPlayer hunter) {
		Tally.lose(hunter, Trial.THIRTY_TRIPS);
	}

	/** Metres on the hunter's own feet, as the game itself counts them. */
	private static void walked(final ServerPlayer hunter) {
		if (afield(hunter) && !has(hunter, Trial.LONG_WAY)) {
			int metres = 0;
			for (Identifier way : List.of(Stats.WALK_ONE_CM, Stats.SPRINT_ONE_CM, Stats.CROUCH_ONE_CM)) {
				metres += hunter.getStats().getValue(Stats.CUSTOM.get(way)) / 100;
			}
			Tally.set(hunter, Trial.LONG_WAY, metres);
		}
	}

	/** A great beast of this kind, size and frenzy is brought down and in the hunter's log. */
	public static void hunted(final ServerPlayer hunter, final String kind, final float size, final int frenzy) {
		if (afield(hunter)) {
			Tally.add(hunter, Trial.THREE_HUNDRED, 1);
			crowned(hunter, kind, size >= GreatBeast.GOLD_LARGE, size <= GreatBeast.GOLD_SMALL, frenzy);
		}
	}

	private static void crowned(final ServerPlayer hunter, final String kind, final boolean large, final boolean small, final int frenzy) {
		if (large) {
			Tally.mark(hunter, Trial.ALL_CROWNS, kind + ".large");
		}
		if (small) {
			Tally.mark(hunter, Trial.ALL_CROWNS, kind + ".small");
		}
		if (frenzy >= Frenzy.MOST) {
			Tally.mark(hunter, Trial.ALL_TENS, kind);
		}
	}

	/** What the log shows by itself: whose crowns are in it, and whose last frenzy. */
	private static void logged(final ServerPlayer hunter) {
		HuntLog.get(hunter).lines().forEach((kind, line) -> crowned(hunter, kind, line.crownedLarge(), line.crownedSmall(), line.frenzy()));
	}

	/** A run of hunts has come to so many, none of them easier than {@code lowest}, begun at {@code began}. */
	public static void ran(final ServerPlayer hunter, final int wins, final int lowest, final long began) {
		if (wins >= HuntChain.MOST && lowest >= Frenzy.MOST && afield(hunter)
			&& !Bouts.exemptSince(hunter, began)) {
			met(hunter, Trial.FIVE_TENS);
		}
	}

	/** After something is learnt on the chart: how many of its roads have been walked to the end. */
	public static void learned(final ServerPlayer hunter) {
		if (!afield(hunter)) {
			return;
		}
		Skills skills = SkillService.get(hunter);
		int roads = 0;
		for (SkillTree.Road road : SkillTree.Road.values()) {
			roads += skills.has(road.capstone()) ? 1 : 0;
		}
		Tally.set(hunter, Trial.WHOLE_CHART, roads);
	}

	/** A weapon of this branch has its last trait. */
	public static void awakened(final ServerPlayer hunter, final @Nullable WeaponStyle style, final int traits) {
		if (style != null && traits >= Unbinding.MOST && afield(hunter)) {
			Tally.mark(hunter, Trial.SEVEN_AWAKE, style.id);
		}
	}

	// ── Head on ───────────────────────────────────────────────────

	/** A head-on fight is over: how it was fought is {@link Bouts}'s; which it was, and in what row, is kept here. */
	static void headOnWon(final ServerPlayer hunter, final Duel duel) {
		if (!owner(hunter)) {
			return;
		}
		Tally.set(hunter, Trial.EVERY_NAME, TrialBook.beaten(hunter.getUUID(), duel.id));
		if (duel == Duel.SNUFFER || duel == Duel.SUNKEN_BELL || duel == Duel.RUST_WHEEL) {
			Tally.mark(hunter, Trial.ALL_NIGHT, duel.id);
		}
	}

	/** One lost, or left. */
	public static void headOnLost(final ServerPlayer hunter) {
		Tally.unmark(hunter, Trial.ALL_NIGHT);
		Tally.lose(hunter, Trial.THREE_CLEAN);
	}

	/** Every challenge, count and skill forgotten: for tests, and the developer's world. */
	public static void clear(final ServerPlayer player) {
		Tally.clear(player);
		Boons.refresh(player);
	}
}
