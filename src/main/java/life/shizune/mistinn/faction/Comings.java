package life.shizune.mistinn.faction;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/**
 * Who comes near a hunter, and when. The longer nobody has, the likelier somebody does; whose people they are is asked of all the
 * ground round the hunter, not only of what is under their feet, and those with a quarrel with a band already about come the sooner.
 * A village with people in it keeps a watch of its own militia.
 */
final class Comings {
	/** Ticks between two askings, the quiet after a band has come, and how long after it one is sure to. */
	private static final int ASKED = 200;
	private static final int QUIET = 1200;
	private static final int SURE = 18000;
	/** How near and how far off a band comes into the world, and how far when there is no room nearer. */
	private static final double NEAR = 34.0;
	private static final double FAR = 58.0;
	private static final double FARTHEST = 88.0;
	/** How many bands near a hunter are enough, and how near is that. */
	private static final int ENOUGH = 2;
	private static final double ABOUT = 96.0;
	/** How much the ground underfoot weighs against each square beside it, and a quarrel against none. */
	private static final int OWN = 3;
	private static final int QUARREL = 3;
	/** How near a village a hunter must be for its watch to be out, how far from the hunter it takes up its post, and ticks before a watch that fell is made up again. */
	private static final double WATCHED = 64.0;
	private static final double POSTED = 20.0;
	private static final int MADE_UP = 24000;

	/** When a band last came near each hunter. */
	private static final Map<UUID, Long> LAST = new HashMap<>();
	/** When each village's watch last fell, by where the village lies. */
	private static final Map<Long, Long> FELL = new HashMap<>();

	private Comings() {
	}

	static void forget() {
		LAST.clear();
		FELL.clear();
	}

	static void gone(final UUID hunter) {
		LAST.remove(hunter);
	}

	static void tick(final ServerLevel level) {
		if (level.getServer().getTickCount() % ASKED != 0) {
			return;
		}
		long now = level.getGameTime();
		for (ServerPlayer player : List.copyOf(level.players())) {
			if (player.isSpectator()) {
				continue;
			}
			watch(level, player);
			long since = now - LAST.computeIfAbsent(player.getUUID(), id -> now);
			if (wander(level, player, (since - QUIET) / (float) SURE)) {
				LAST.put(player.getUUID(), now);
			}
		}
	}

	/** A band walks near this hunter, if the dice and the land allow it. Whether one does. */
	static boolean wander(final ServerLevel level, final ServerPlayer player, final float chance) {
		RandomSource random = level.getRandom();
		if (player.isSpectator() || !Bands.may(level) || random.nextFloat() >= chance) {
			return false;
		}
		List<Band> about = Bands.near(player.position(), ABOUT);
		if (about.stream().filter(band -> !band.leaving && band.post == null).count() >= ENOUGH) {
			return false;
		}
		Faction faction = who(level, player, about);
		if (faction == null) {
			return false;
		}
		BlockPos at = BandGround.spot(level, player, NEAR, FAR, null, faction);
		if (at == null) {
			at = BandGround.spot(level, player, FAR, FARTHEST, null, faction);
		}
		if (at == null) {
			return false;
		}
		// bound for ground by the hunter: a hunter in a boat or on a roof is not somewhere a band can walk to
		BlockPos by = BandGround.spot(level, player, 0.0, 10.0, null, faction);
		if (by == null && BandGround.keepsOff(level, player.blockPosition(), faction)) {
			// a hunter at home, or among villagers they would fight, is gone past and not walked to
			by = BandGround.spot(level, player, NEAR, FARTHEST, null, faction);
			by = by == null ? at : by;
		}
		Band band = Bands.raised(level, faction, at, by != null ? by : player.blockPosition(), 3 + random.nextInt(2));
		band.toward = player.getUUID();
		Bands.heard(level, band, at);
		return true;
	}

	/** Whose band it is: anyone with ground here or beside it, the holder of this square the likeliest, and those who would fight a band already about. */
	private static @Nullable Faction who(final ServerLevel level, final ServerPlayer player, final List<Band> about) {
		List<Faction> drawn = round(level, player, about);
		return drawn.isEmpty() ? null : drawn.get(level.getRandom().nextInt(drawn.size()));
	}

	/** Everyone with ground at or round this hunter's, each as often as they are likely. */
	static List<Faction> round(final ServerLevel level, final ServerPlayer player, final List<Band> about) {
		Map<Long, Hold> land = Territory.all(level);
		int x = Hold.square(player.getX());
		int z = Hold.square(player.getZ());
		List<Faction> drawn = new ArrayList<>();
		for (int reach = 1; reach <= 2 && drawn.isEmpty(); reach++) {
			for (int dx = -reach; dx <= reach; dx++) {
				for (int dz = -reach; dz <= reach; dz++) {
					Hold hold = land.get(Hold.key(x + dx, z + dz));
					Faction whose = hold == null ? null : hold.owner().orElse(null);
					if (whose == null || TerraTruce.closed(level, player.getX(), player.getZ(), whose)) {
						continue;
					}
					if (whose == Faction.VILLAGE && about.stream().anyMatch(band -> band.post instanceof Village)) {
						// the village's watch is out already
						continue;
					}
					int weight = (dx == 0 && dz == 0 ? OWN : 1) * (about.stream().anyMatch(band -> band.faction.hostile(whose)) ? QUARREL : 1);
					for (int i = 0; i < weight; i++) {
						drawn.add(whose);
					}
				}
			}
		}
		return drawn;
	}

	// ── A village's watch ─────────────────────────────────────────

	/** Two to four of the militia, as the village has people, in place among its houses before a hunter gets there. */
	private static void watch(final ServerLevel level, final ServerPlayer player) {
		Village village = Villages.at(level, player.getX(), player.getZ(), WATCHED);
		if (village == null || !Bands.may(level) || Bands.posted(village)) {
			return;
		}
		Long fell = FELL.get(village.key());
		if (fell != null && level.getGameTime() - fell < MADE_UP) {
			return;
		}
		AABB box = new AABB(village.west(), level.getMinY(), village.north(), village.east() + 1.0, level.getMaxY(), village.south() + 1.0);
		int people = level.getEntitiesOfClass(Villager.class, box, Villager::isAlive).size();
		if (people == 0) {
			return;
		}
		for (int i = 0; i < 16; i++) {
			BlockPos at = village.somewhere(level);
			if (at != null && level.getNearestPlayer(at.getX(), at.getY(), at.getZ(), POSTED, false) == null) {
				Bands.raised(level, Faction.VILLAGE, at, at, Math.clamp(people / 4 + 1, 2, 4)).posted(village);
				return;
			}
		}
	}

	/** A village's watch has fallen: it takes the village a day to find others. */
	static void fell(final ServerLevel level, final Village village) {
		FELL.put(village.key(), level.getGameTime());
	}
}
