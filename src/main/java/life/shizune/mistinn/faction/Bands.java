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
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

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
	/** The mark of one who keeps a village or a camp, besides. */
	public static final String WATCH = "mistinn.watch";
	/** How far off they are given up, and how many of them there may be for each hunter, up to so many hunters. */
	private static final double GONE = 112.0;
	private static final int MOST = 30;
	private static final int SHARES = 3;
	/** How far outside the place they keep its people go after anyone. */
	private static final double KEEPS = 20.0;
	/** Seconds without getting any nearer before the one in front goes on without those behind. */
	private static final int WAITS = 5;
	/** Ticks a band walks about near hunters before it goes on its way, and how far off it is out of mind; after as long again, a little nearer. */
	private static final int VISIT = 3600;
	private static final int LINGERS = 1200;
	private static final double AWAY = 72.0;
	private static final double SLIPS_AWAY = 40.0;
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
		Clashes.register();
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> forget());
	}

	/** Test hook, and what is done when the world closes. */
	public static void forget() {
		BANDS.clear();
		Clashes.forget();
		Comings.forget();
	}

	/** How many bands of a faction are about, leaving out any that have been beaten and are on the run. */
	public static int count(final Faction faction) {
		return (int) BANDS.stream().filter(band -> band.faction == faction && band.stands()).count();
	}

	/** One of a band from before the world was closed: back with the others. */
	private static void adopt(final Mob mob) {
		Faction faction = Faction.of(mob);
		if (faction == null) {
			return;
		}
		for (Band band : BANDS) {
			if (band.faction == faction && band.post != null == mob.entityTags().contains(WATCH) && !band.people.isEmpty() && band.people.getFirst().distanceToSqr(mob) < 24.0 * 24.0) {
				band.people.add(mob);
				band.came++;
				BandGoals.join(mob);
				return;
			}
		}
		Band band = new Band(faction, mob.blockPosition());
		band.people.add(mob);
		band.came = 1;
		BandGoals.join(mob);
		if (mob.entityTags().contains(WATCH) && mob.level() instanceof ServerLevel level) {
			band.post = faction == Faction.VILLAGE ? Villages.at(level, mob.getX(), mob.getZ(), 32.0) : Camps.at(level, mob.blockPosition());
			if (band.post == null) {
				mob.removeTag(WATCH);
			}
		}
		BANDS.add(band);
	}

	// ── Coming into the world ─────────────────────────────────────

	static boolean may(final ServerLevel level) {
		return level.getDifficulty() != Difficulty.PEACEFUL && level.getGameTime() >= QUIET_DAY && level.getGameRules().get(GameRules.SPAWN_MOBS)
			&& BANDS.stream().mapToInt(band -> band.people.size()).sum() < MOST * Math.clamp(level.players().size(), 1, SHARES);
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
			if (spot == null || Math.abs(spot.getY() - at.getY()) > 3 || BandGround.keepsOff(level, spot, faction)) {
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
			BandGoals.join(mob);
			band.people.add(mob);
		}
		band.came = band.people.size();
		// known before they come in, or each would be taken for a stray
		BANDS.add(band);
		List.copyOf(band.people).forEach(level::addFreshEntity);
		return band;
	}

	/** A band walks near this hunter now, if the dice ({@code chance}) and the land allow it. Whether one does. */
	public static boolean wander(final ServerLevel level, final ServerPlayer player, final float chance) {
		return Comings.wander(level, player, chance);
	}

	/** The bands with somebody no further than this from here. */
	static List<Band> near(final Vec3 at, final double off) {
		return BANDS.stream().filter(band -> band.people.stream().anyMatch(mob -> mob.position().closerThan(at, off))).toList();
	}

	/** The band this one is of, or null. */
	static @Nullable Band of(final Mob mob) {
		for (Band band : BANDS) {
			if (band.people.contains(mob)) {
				return band;
			}
		}
		return null;
	}

	/** Whether this one's band has had enough and is running. */
	static boolean beaten(final Mob mob) {
		Band band = of(mob);
		return band != null && band.beaten;
	}

	/** Whom one who is running runs from: the nearest hunter, or the nearest of a band it has a quarrel with. */
	static @Nullable LivingEntity feared(final ServerLevel level, final Mob mob, final double off) {
		LivingEntity nearest = level.getNearestPlayer(mob, off);
		for (Band band : BANDS) {
			if (band.beaten || !band.faction.hostile(Faction.of(mob))) {
				continue;
			}
			for (Mob other : band.people) {
				if (other.distanceTo(mob) < (nearest == null ? off : nearest.distanceTo(mob))) {
					nearest = other;
				}
			}
		}
		return nearest;
	}

	/** The keepers of a village or a camp are no more: it takes a village a while to find others, and a camp is left empty. */
	private static void fallen(final ServerLevel level, final Band band) {
		if (band.post instanceof Village village) {
			Comings.fell(level, village);
		} else if (band.post instanceof Camp camp) {
			Camps.cleared(level, camp);
		}
		band.post = null;
		// saved with them, it would have them taken for its keepers still
		band.people.forEach(mob -> mob.removeTag(WATCH));
	}

	/** Too few left of a band: they turn and run, and the ground under them is held the less for it. */
	private static void breaks(final ServerLevel level, final Band band) {
		band.beaten = true;
		band.leaving = true;
		band.toward = null;
		band.about = Math.max(band.about, VISIT);
		Mob one = band.people.getFirst();
		level.playSound(null, one.blockPosition(), call(band.faction), SoundSource.HOSTILE, 2.5F, 0.75F);
		fallen(level, band);
		if (band.clash == null) {
			Territory.lost(level, Hold.square(one.getX()), Hold.square(one.getZ()), band.faction);
		}
	}

	/** Whether going after this one would take a keeper too far from the place they keep, and leave it empty. */
	static boolean astray(final Mob mob, final LivingEntity quarry) {
		return BANDS.stream().anyMatch(band -> band.post != null && band.people.contains(mob)
			&& band.post.past(mob.blockPosition()) > KEEPS && band.post.past(quarry.blockPosition()) > KEEPS);
	}

	/** Whether the people who keep this place are about. */
	static boolean posted(final Post place) {
		return BANDS.stream().anyMatch(band -> band.post != null && band.post.same(place));
	}

	// ── Each second ───────────────────────────────────────────────

	private static void tick(final ServerLevel level) {
		Comings.tick(level);
		Camps.tick(level);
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
			if (fell != null) {
				fallen(level, band);
			}
			if (fell != null && band.clash == null && !band.beaten) {
				Territory.lost(level, Hold.square(fell.getX()), Hold.square(fell.getZ()), band.faction);
			}
			return;
		}
		if (fell != null && band.breaks()) {
			breaks(level, band);
		}
		band.look();
		if (band.post == null && band.clash == null && on(level, band)) {
			return;
		}
		Mob leader = band.people.stream().min(Comparator.comparingDouble(mob -> mob.distanceToSqr(Vec3.atCenterOf(band.bound)))).orElseThrow();
		if (band.clash == null) {
			BandMarch.stay(level, band, leader);
		}
		if (band.beaten) {
			// they find their own way, as fast as they can
			return;
		}
		BandMarch.halted(level, band, leader);
		sighted(level, band);
		if (band.people.stream().anyMatch(mob -> mob instanceof FactionFighter fighter && StationAid.patient(fighter) != null)) {
			// one of them is seeing to a hunter: the rest stand guard
			return;
		}
		for (Mob mob : band.people) {
			if (mob.getTarget() != null && astray(mob, mob.getTarget())) {
				mob.setTarget(null);
			}
			// the one in front waits for the ones behind, but not for ever: one who is stuck somewhere does not hold up the rest
			boolean ahead = mob == leader && band.halted < WAITS && band.people.stream().anyMatch(other -> other.distanceTo(mob) > 12.0F);
			if (mob.getTarget() == null && !ahead && mob.distanceToSqr(Vec3.atCenterOf(band.bound)) > 25.0) {
				BandMarch.walk(level, mob, band.bound, band.faction);
			}
		}
	}

	/**
	 * A band that has walked about long enough goes on its way, and out of mind once it is well off and nobody's quarry; left standing
	 * for ever, two of them would keep everybody else from coming. Whether it is gone.
	 */
	private static boolean on(final ServerLevel level, final Band band) {
		band.about += 20;
		if (band.about < VISIT) {
			return false;
		}
		// one with its hands full makes room for others all the same: the station's patrols have the dead to see to all night
		if (!band.leaving) {
			band.leaving = true;
			band.bound = BandMarch.away(level, band.people.getFirst());
		}
		double off = band.about < VISIT + LINGERS ? AWAY : SLIPS_AWAY;
		if (band.fighting() && band.about < VISIT * 2 || band.people.stream().anyMatch(mob -> level.getNearestPlayer(mob, off) != null)) {
			return false;
		}
		band.people.forEach(Mob::discard);
		BANDS.remove(band);
		return true;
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
