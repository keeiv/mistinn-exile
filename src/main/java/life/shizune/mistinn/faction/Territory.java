package life.shizune.mistinn.faction;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.domain.Domain;
import life.shizune.mistinn.domain.DomainService;
import life.shizune.mistinn.net.Synced;
import life.shizune.mistinn.story.WorldMode;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityLevelChangeEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import org.jspecify.annotations.Nullable;

/**
 * 地盤: the overworld as the factions divide it, in squares of {@link Hold#SIDE} blocks, learnt as hunters come near. About once a minute
 * some of them make a move of their own: a neighbouring square nobody holds is scouted and taken, a friend's or their own made firmer, an
 * enemy's attacked. Far from anyone that is settled here; near a hunter two bands march and fight it out ({@link Bands}).
 */
public final class Territory {
	/** Ticks between one round of moves and the next, and how many squares move in it. */
	public static final int ROUND = 1200;
	private static final int MOVES = 12;
	/** How many squares round a hunter are known. */
	private static final int KNOWN = 2;
	/** Holding more than this share of all that is held, a faction is stretched too thin to attack. */
	private static final double THIN = 0.4;
	/** Ticks between two words to a hunter about whose ground they are on. */
	private static final int QUIET = 200;

	/** Every square known, in the order it was learnt. */
	public static final AttachmentType<List<Hold>> BOOK = AttachmentRegistry.<List<Hold>>create(Mistinn.id("territory"), builder -> builder
		.persistent(Hold.CODEC.listOf()));
	/** The squares as every client sees them: for the map. */
	public static final AttachmentType<List<Hold>> VIEW = Synced.of(AttachmentRegistry.<List<Hold>>create(Mistinn.id("territory_view"), builder -> builder
		.syncWith(Hold.STREAM_CODEC.apply(ByteBufCodecs.list()), AttachmentSyncPredicate.all())), Hold.STREAM_CODEC.apply(ByteBufCodecs.list()), Synced.Reach.ALL);

	/** Whose ground a hunter was last told they are on, and when. */
	private record Told(@Nullable Faction whose, long when) {
	}

	private static final Map<UUID, Told> TOLD = new HashMap<>();

	private Territory() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 20 == 0 && runs(server)) {
				tick(server.overworld());
			}
		});
		// the clients' view is not kept with the world: it is drawn again from the book each time the world opens
		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			List<Hold> book = server.overworld().getAttached(BOOK);
			if (book != null) {
				server.overworld().setAttached(VIEW, book);
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> TOLD.clear());
		// one who comes back into the game, or into this world, is told again whose ground they are on
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
			TOLD.remove(handler.getPlayer().getUUID());
			Comings.gone(handler.getPlayer().getUUID());
			Clashes.gone(handler.getPlayer().getUUID());
		});
		ServerEntityLevelChangeEvents.AFTER_PLAYER_CHANGE_LEVEL.register((player, from, to) -> TOLD.remove(player.getUUID()));
	}

	/** Whether the factions are about in this world at all: not where nothing comes of itself, nor in the epic's own land. */
	public static boolean runs(final MinecraftServer server) {
		return !WorldMode.still(server) && WorldMode.of(server) != WorldMode.EPIC;
	}

	// ── The book ──────────────────────────────────────────────────

	public static Map<Long, Hold> all(final ServerLevel level) {
		Map<Long, Hold> all = new LinkedHashMap<>();
		for (Hold hold : level.getAttachedOrElse(BOOK, List.<Hold>of())) {
			all.put(hold.key(), hold);
		}
		return all;
	}

	static void keep(final ServerLevel level, final Map<Long, Hold> all) {
		List<Hold> book = List.copyOf(all.values());
		if (!book.equals(level.getAttached(BOOK))) {
			level.setAttached(BOOK, book);
			level.setAttached(VIEW, book);
		}
	}

	/** The square this column lies in, if it is known. */
	public static @Nullable Hold at(final ServerLevel level, final double x, final double z) {
		return all(level).get(Hold.key(Hold.square(x), Hold.square(z)));
	}

	public static void set(final ServerLevel level, final Hold hold) {
		Map<Long, Hold> all = all(level);
		all.put(hold.key(), hold);
		keep(level, all);
	}

	/**
	 * Whose a square is to begin with: the rift's under a rift, the station's by the place hunters wake, and beyond that two squares by
	 * two, as the seed has it.
	 */
	static Hold first(final ServerLevel level, final int x, final int z) {
		Hold bare = new Hold(x, z, Optional.empty(), Optional.empty(), 0);
		Domain domain = DomainService.at(level, bare.middleX(), bare.middleZ());
		BlockPos spawn = level.getRespawnData().pos();
		RandomSource dice = RandomSource.create(level.getSeed() ^ Math.floorDiv(x, 2) * 341873128712L ^ Math.floorDiv(z, 2) * 132897987541L);
		dice.nextInt();
		float roll = dice.nextFloat();
		Faction whose;
		if (domain != null) {
			whose = domain.kind() == Domain.Kind.RIFT ? Faction.RIFT : null;
		} else if (x == Hold.square(spawn.getX()) && z == Hold.square(spawn.getZ())) {
			whose = Faction.STATION;
		} else {
			whose = roll < 0.22F ? Faction.BANDIT : roll < 0.4F ? Faction.ILLAGER : roll < 0.5F ? Faction.STATION : roll < 0.56F ? Faction.RIFT : null;
		}
		return whose == null ? bare : new Hold(x, z, Optional.of(whose), Optional.of(whose), 2 + dice.nextInt(2));
	}

	// ── Each second ───────────────────────────────────────────────

	private static void tick(final ServerLevel level) {
		Map<Long, Hold> all = all(level);
		for (ServerPlayer player : level.players()) {
			if (!player.isSpectator()) {
				learn(level, all, player);
			}
		}
		// after the squares are learnt, so that a village's are the villagers' whatever the seed had made of them
		Villages.tick(level, all);
		for (ServerPlayer player : level.players()) {
			if (!player.isSpectator()) {
				tell(player, all.get(Hold.key(Hold.square(player.getX()), Hold.square(player.getZ()))));
			}
		}
		keep(level, all);
		if (level.getServer().getTickCount() % ROUND == 0) {
			round(level);
		}
	}

	private static void learn(final ServerLevel level, final Map<Long, Hold> all, final ServerPlayer player) {
		int px = Hold.square(player.getX());
		int pz = Hold.square(player.getZ());
		for (int x = px - KNOWN; x <= px + KNOWN; x++) {
			for (int z = pz - KNOWN; z <= pz + KNOWN; z++) {
				if (!all.containsKey(Hold.key(x, z))) {
					all.put(Hold.key(x, z), first(level, x, z));
				}
			}
		}
	}

	/** A word to a hunter who has walked onto someone's ground. */
	private static void tell(final ServerPlayer player, final @Nullable Hold here) {
		Faction whose = here == null ? null : here.owner().orElse(null);
		long now = player.level().getGameTime();
		Told told = TOLD.get(player.getUUID());
		if (told != null && (told.whose() == whose || now - told.when() < QUIET)) {
			return;
		}
		TOLD.put(player.getUUID(), new Told(whose, now));
		if (whose != null) {
			player.sendOverlayMessage(Component.translatable("message.mistinn.territory.enter", whose.title()));
		}
	}

	// ── The factions' own moves ───────────────────────────────────

	/** One round: some of the squares held make a move. */
	public static void round(final ServerLevel level) {
		Map<Long, Hold> all = all(level);
		List<Hold> held = new ArrayList<>(all.values().stream().filter(hold -> hold.owner().isPresent()).toList());
		RandomSource random = level.getRandom();
		for (int i = 0; i < MOVES && !held.isEmpty(); i++) {
			Hold from = all.get(held.remove(random.nextInt(held.size())).key());
			if (from.owner().isPresent()) {
				move(level, all, from, random);
			}
		}
		keep(level, all);
	}

	private static void move(final ServerLevel level, final Map<Long, Hold> all, final Hold from, final RandomSource random) {
		Faction mine = from.owner().orElseThrow();
		int side = random.nextInt(4);
		Hold to = all.get(Hold.key(from.x() + (side == 0 ? 1 : side == 1 ? -1 : 0), from.z() + (side == 2 ? 1 : side == 3 ? -1 : 0)));
		// the highlands are nobody's to take, nor anybody's to be fought for there, but the station's
		if (to == null || to.owner().isPresent() && !mine.hostile(to.owner().get()) || TerraTruce.closed(level, to, mine)) {
			all.put(from.key(), from.firmer(1));
			return;
		}
		if (from.strength() < 2) {
			// nobody to spare
			all.put(from.key(), from.firmer(random.nextInt(2)));
			return;
		}
		if (to.owner().isEmpty()) {
			all.put(to.key(), to.taken(mine, 1));
			return;
		}
		long held = all.values().stream().filter(hold -> hold.owner().isPresent()).count();
		long ours = all.values().stream().filter(hold -> hold.heldBy(mine)).count();
		if (ours > held * THIN || Clashes.clash(level, mine, to)) {
			return;
		}
		Set<Long> villages = Villages.squares(level);
		settle(from, to, random).forEach((key, now) -> all.put(key, Villages.stands(villages, all.get(key), now)));
	}

	/** An attack nobody is there to see: what it makes of the two squares. */
	public static Map<Long, Hold> settle(final Hold from, final Hold to, final RandomSource random) {
		int attack = from.strength() + random.nextInt(4);
		int defence = to.strength() + random.nextInt(4) + (to.owner().equals(to.home()) ? 1 : 0);
		if (attack <= defence) {
			return Map.of(from.key(), from.strength() > 1 ? from.firmer(-1) : from);
		}
		return Map.of(to.key(), to.strength() > 1 ? to.firmer(-1) : to.taken(from.owner().orElseThrow(), 1));
	}

	/** A band has fought for a square, or stood on it long enough: it goes over to them if hardly held, or is held less firmly. */
	static void pressed(final ServerLevel level, final int x, final int z, final Faction by, final int hard) {
		Hold hold = all(level).get(Hold.key(x, z));
		if (hold == null || hold.owner().isPresent() && !by.hostile(hold.owner().get()) || TerraTruce.closed(level, hold, by)) {
			return;
		}
		if (hold.owner().isPresent() && hold.strength() > hard) {
			set(level, hold.firmer(-hard));
			return;
		}
		Hold stands = Villages.stands(Villages.squares(level), hold, hold.taken(by, 1));
		if (stands.heldBy(Faction.VILLAGE) && by != Faction.VILLAGE) {
			set(level, stands);
			return;
		}
		set(level, hold.taken(by, 1));
		for (ServerPlayer player : level.players()) {
			if (Math.abs(Hold.square(player.getX()) - x) <= 1 && Math.abs(Hold.square(player.getZ()) - z) <= 1) {
				player.sendSystemMessage(hold.owner().isPresent() ? Component.translatable("message.mistinn.territory.taken", by.title(), hold.owner().get().title())
					: Component.translatable("message.mistinn.territory.claimed", by.title()));
			}
		}
	}

	/** A band of theirs was wiped out on their own ground: they hold it less firmly, and at the last not at all. */
	static void lost(final ServerLevel level, final int x, final int z, final Faction theirs) {
		Hold hold = all(level).get(Hold.key(x, z));
		if (hold == null || !hold.heldBy(theirs)) {
			return;
		}
		Hold now = Villages.stands(Villages.squares(level), hold, hold.firmer(-1));
		set(level, now);
		if (now.owner().isEmpty()) {
			for (ServerPlayer player : level.players()) {
				if (Hold.square(player.getX()) == x && Hold.square(player.getZ()) == z) {
					player.sendSystemMessage(Component.translatable("message.mistinn.territory.driven", theirs.title()));
				}
			}
		}
	}
}
