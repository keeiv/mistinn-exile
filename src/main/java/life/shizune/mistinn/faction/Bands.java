package life.shizune.mistinn.faction;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import life.shizune.mistinn.registry.MistinnEntities;
import life.shizune.mistinn.registry.MistinnSounds;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.Vec3;

/**
 * The factions' bands as hunters meet them: three or four of one faction walking the land near them, over their own ground and onto
 * the next. One that stays long on ground that is not theirs takes it; two that meet fight. An attack made where a hunter can see it
 * is two bands marching on one place, and whoever is left standing has the ground.
 */
public final class Bands {
	/** No bands before the world is this old, in ticks: a new hunter has a day to find their feet. */
	public static final long QUIET_DAY = 24000L;
	/** The mark of one of a band, kept with it. */
	public static final String MARK = "mistinn.band";
	/** How often it is asked whether a band walks near a hunter, and how likely it is. */
	private static final int ASKED = 600;
	private static final float CHANCE = 0.35F;
	/** How near and how far off they come into the world, how far off they are given up, and how many of them there may be. */
	private static final double NEAR = 34.0;
	private static final double FAR = 58.0;
	private static final double GONE = 112.0;
	private static final int MOST = 30;
	/** How loud a band's call is: a sound carries sixteen blocks for each one of it, so this is heard from where bands come in. */
	private static final float CARRIES = 4.5F;

	private static final List<Band> BANDS = new ArrayList<>();

	private Bands() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 20 == 0 && Territory.runs(server)) {
				tick(server.overworld());
			}
		});
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (entity instanceof Mob mob && mob.entityTags().contains(MARK) && BANDS.stream().noneMatch(band -> band.people.contains(mob))) {
				adopt(mob);
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> forget());
	}

	/** Test hook, and what is done when the world closes. */
	public static void forget() {
		BANDS.clear();
		Clashes.forget();
	}

	/** How many bands of a faction are about. */
	public static int count(final Faction faction) {
		return (int) BANDS.stream().filter(band -> band.faction == faction).count();
	}

	/** One of a band from before the world was closed: back with the others. */
	private static void adopt(final Mob mob) {
		Faction faction = Faction.of(mob);
		if (faction == null) {
			return;
		}
		for (Band band : BANDS) {
			if (band.faction == faction && !band.people.isEmpty() && band.people.getFirst().distanceToSqr(mob) < 24.0 * 24.0) {
				band.people.add(mob);
				return;
			}
		}
		Band band = new Band(faction, mob.blockPosition());
		band.people.add(mob);
		BANDS.add(band);
	}

	// ── Coming into the world ─────────────────────────────────────

	static boolean may(final ServerLevel level) {
		return level.getDifficulty() != Difficulty.PEACEFUL && level.getGameTime() >= QUIET_DAY && level.getGameRules().get(GameRules.SPAWN_MOBS)
			&& BANDS.stream().mapToInt(band -> band.people.size()).sum() < MOST;
	}

	/** The people of a band: the factions' own, the rift's husks with a hound, or pillagers with an axe among them. */
	private static EntityType<? extends Mob> type(final Faction faction, final int index) {
		return switch (faction) {
			case RIFT -> index == 1 ? MistinnEntities.RIFT_HOUND : MistinnEntities.RIFT_WALKER;
			case BANDIT -> MistinnEntities.BANDIT;
			case VILLAGE -> MistinnEntities.MILITIA;
			case ILLAGER -> index == 1 ? EntityTypes.VINDICATOR : EntityTypes.PILLAGER;
			case STATION -> MistinnEntities.STATION_PATROL;
		};
	}

	/**
	 * What is heard of a faction's band before it is seen: the rift's hound, the bandits' horn, the village bell, the 窳民's
	 * raid horn, the crackle of the station's radio.
	 */
	public static SoundEvent call(final Faction faction) {
		return switch (faction) {
			case RIFT -> MistinnSounds.RIFT_HOUND_HOWL;
			case BANDIT -> SoundEvents.GOAT_HORN_SOUND_VARIANTS.get(2).value();
			case VILLAGE -> SoundEvents.BELL_BLOCK;
			case ILLAGER -> SoundEvents.RAID_HORN.value();
			case STATION -> MistinnSounds.RADIO_STATIC;
		};
	}

	/** A band come into the world is heard from where it stands, as far off as it was set down: heard first, then looked for. */
	static void heard(final ServerLevel level, final Band band, final BlockPos at) {
		level.playSound(null, at, call(band.faction), SoundSource.HOSTILE, CARRIES, 0.9F + level.getRandom().nextFloat() * 0.15F);
	}

	/** A band of {@code size} set down at {@code at}, bound for {@code bound}; returns its people. */
	public static List<Mob> raise(final ServerLevel level, final Faction faction, final BlockPos at, final BlockPos bound, final int size) {
		return raised(level, faction, at, bound, size).people;
	}

	static Band raised(final ServerLevel level, final Faction faction, final BlockPos at, final BlockPos bound, final int size) {
		Band band = new Band(faction, bound);
		List<FactionLook> looks = FactionLook.of(faction);
		for (int i = 0; i < size; i++) {
			Mob mob = type(faction, i).create(level, EntitySpawnReason.EVENT);
			if (mob == null) {
				continue;
			}
			BlockPos spot = BandGround.ground(level, at.getX() + i % 2 * 2, at.getZ() + i / 2 * 2);
			if (spot == null || Math.abs(spot.getY() - at.getY()) > 3) {
				spot = at;
			}
			mob.snapTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, level.getRandom().nextFloat() * 360.0F, 0.0F);
			mob.finalizeSpawn(level, level.getCurrentDifficultyAt(spot), EntitySpawnReason.EVENT, null);
			if (mob instanceof FactionFighter fighter) {
				// one of each before any twice
				fighter.become(looks.get(i % looks.size()));
			}
			mob.addTag(MARK);
			mob.setPersistenceRequired();
			band.people.add(mob);
		}
		// known before they come in, or each would be taken for a stray
		BANDS.add(band);
		List.copyOf(band.people).forEach(level::addFreshEntity);
		return band;
	}

	/** Now and then a band walks near a hunter: whoever holds the ground, or a neighbour come to look at it. Whether one does. */
	public static boolean wander(final ServerLevel level, final ServerPlayer player, final float chance) {
		RandomSource random = level.getRandom();
		if (player.isSpectator() || !may(level) || random.nextFloat() >= chance
			|| BANDS.stream().filter(band -> !band.people.isEmpty() && band.people.getFirst().distanceTo(player) < 96.0F).count() >= 2) {
			return false;
		}
		int aside = random.nextInt(3) == 0 ? Hold.SIDE : 0;
		Hold whose = Territory.at(level, player.getX() + (random.nextBoolean() ? aside : -aside), player.getZ() + (random.nextBoolean() ? aside : -aside));
		if (whose != null && whose.owner().isPresent()) {
			Faction faction = whose.owner().get();
			BlockPos at = BandGround.spot(level, player, NEAR, FAR, null, faction);
			// bound for ground by the hunter: a hunter in a boat or on a roof is not somewhere a band can walk to
			BlockPos by = BandGround.spot(level, player, 0.0, 10.0, null, faction);
			if (by == null && BandGround.keepsOff(level, player.blockPosition(), faction)) {
				// a hunter among villagers is not walked to by those who would fight them
				return false;
			}
			if (at != null) {
				heard(level, raised(level, faction, at, by != null ? by : player.blockPosition(), 3 + random.nextInt(2)), at);
				return true;
			}
		}
		return false;
	}

	// ── Each second ───────────────────────────────────────────────

	private static void tick(final ServerLevel level) {
		if (level.getServer().getTickCount() % ASKED == 0) {
			List.copyOf(level.players()).forEach(player -> wander(level, player, CHANCE));
		}
		for (Band band : List.copyOf(BANDS)) {
			follow(level, band);
		}
		Clashes.tick(level);
	}

	/** One band: those too far from everyone let go, the rest walked on toward where they are bound. */
	private static void follow(final ServerLevel level, final Band band) {
		Mob fell = null;
		for (Mob mob : List.copyOf(band.people)) {
			if (mob.isDeadOrDying()) {
				fell = mob;
				band.people.remove(mob);
			} else if (mob.isRemoved() || level.getNearestPlayer(mob, GONE) == null) {
				// gone home, not fallen
				mob.discard();
				band.people.remove(mob);
			}
		}
		if (band.people.isEmpty()) {
			BANDS.remove(band);
			if (fell != null && band.clash == null) {
				Territory.lost(level, Hold.square(fell.getX()), Hold.square(fell.getZ()), band.faction);
			}
			return;
		}
		Mob leader = band.people.stream().min(Comparator.comparingDouble(mob -> mob.distanceToSqr(Vec3.atCenterOf(band.bound)))).orElseThrow();
		if (band.clash == null) {
			BandMarch.stay(level, band, leader);
		}
		BandMarch.halted(level, band, leader);
		sighted(level, band);
		if (band.people.stream().anyMatch(mob -> mob instanceof FactionFighter fighter && StationAid.patient(fighter) != null)) {
			// one of them is seeing to a hunter: the rest stand guard
			return;
		}
		for (Mob mob : band.people) {
			// the one in front waits for the ones behind
			boolean ahead = mob == leader && band.people.stream().anyMatch(other -> other.distanceTo(mob) > 12.0F);
			if (mob.getTarget() == null && !ahead && mob.distanceToSqr(Vec3.atCenterOf(band.bound)) > 25.0) {
				BandMarch.walk(level, mob, band.bound, band.faction);
			}
		}
	}

	/**
	 * A band that fights hunters calls out when one of them first has a hunter in their eye: the same call as when they came,
	 * higher and nearer, so that a hunter knows the moment they have been seen.
	 */
	private static void sighted(final ServerLevel level, final Band band) {
		Mob hunting = band.faction.kind() ? null : band.people.stream().filter(mob -> mob.getTarget() instanceof ServerPlayer).findFirst().orElse(null);
		if (hunting == null) {
			band.unseen = Math.min(Band.QUIET, band.unseen + 1);
			return;
		}
		if (band.unseen >= Band.QUIET) {
			level.playSound(null, hunting.blockPosition(), call(band.faction), SoundSource.HOSTILE, 2.5F, 1.3F);
		}
		band.unseen = 0;
	}
}
