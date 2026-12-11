package life.shizune.mistinn.faction;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import life.shizune.mistinn.registry.MistinnEntities;
import life.shizune.mistinn.registry.MistinnSounds;
import life.shizune.mistinn.terra.Settlements;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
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
	/** How often it is asked whether a band walks near a hunter, and how likely it is. */
	private static final int ASKED = 600;
	private static final float CHANCE = 0.35F;
	/** How near and how far off they come into the world, how far off they are given up, and how many of them there may be. */
	private static final double NEAR = 34.0;
	private static final double FAR = 58.0;
	private static final double GONE = 112.0;
	private static final int MOST = 30;
	/** Ticks on ground that is not theirs before it counts for something, and before a fight for a square is called off. */
	private static final int STAYS = 1200;
	private static final int LONGEST = 2400;
	/** Seconds without getting nearer before a band gives a place up for somewhere it can reach. */
	private static final int HALTED = 15;
	/** The ways round tried, in degrees off the straight line, when the straight line has nothing to stand on. */
	private static final int[] ROUND = {0, 35, -35, 70, -70, 105, -105};
	/** How far from a hunter's bed or a homestead's hub they keep. */
	private static final double HOMES = 48.0;
	/** How many sections off a village's houses and work places those who would fight its people keep. */
	private static final int VILLAGE_SECTIONS = 2;
	/** How loud a band's call is: a sound carries sixteen blocks for each one of it, so this is heard from where bands come in. */
	private static final float CARRIES = 4.5F;
	/** Seconds without a hunter in sight before sighting one is called out again. */
	private static final int QUIET = 30;

	/** A band: whose, who is in it, where it is bound, and the square it is fighting for, if any. */
	private static final class Band {
		final Faction faction;
		final List<Mob> people = new ArrayList<>();
		BlockPos bound;
		@Nullable Clash clash;
		int stood;
		/** The nearest its leader has been to where it is bound, and the seconds gone since it last got nearer. */
		double nearest = Double.MAX_VALUE;
		int halted;
		/** Seconds since any of them had a hunter in their eye; they call out when one comes into it after a while without. */
		int unseen = QUIET;

		Band(final Faction faction, final BlockPos bound) {
			this.faction = faction;
			this.bound = bound;
		}
	}

	/** Two bands sent to one place for a square. */
	private record Clash(int x, int z, Band attack, Band defence, long began) {
	}

	private static final List<Band> BANDS = new ArrayList<>();
	private static final List<Clash> CLASHES = new ArrayList<>();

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
		CLASHES.clear();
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

	private static boolean may(final ServerLevel level) {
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
	private static void heard(final ServerLevel level, final Band band, final BlockPos at) {
		level.playSound(null, at, call(band.faction), SoundSource.HOSTILE, CARRIES, 0.9F + level.getRandom().nextFloat() * 0.15F);
	}

	/** A band of {@code size} set down at {@code at}, bound for {@code bound}; returns its people. */
	public static List<Mob> raise(final ServerLevel level, final Faction faction, final BlockPos at, final BlockPos bound, final int size) {
		return raised(level, faction, at, bound, size).people;
	}

	private static Band raised(final ServerLevel level, final Faction faction, final BlockPos at, final BlockPos bound, final int size) {
		Band band = new Band(faction, bound);
		List<FactionLook> looks = FactionLook.of(faction);
		for (int i = 0; i < size; i++) {
			Mob mob = type(faction, i).create(level, EntitySpawnReason.EVENT);
			if (mob == null) {
				continue;
			}
			BlockPos spot = ground(level, at.getX() + i % 2 * 2, at.getZ() + i / 2 * 2);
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

	/** Ground a band can stand on in this column: the land's own top, dry, with room over it; or null. */
	static @Nullable BlockPos ground(final ServerLevel level, final int x, final int z) {
		if (!level.hasChunk(x >> 4, z >> 4)) {
			return null;
		}
		BlockPos at = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
		BlockState floor = level.getBlockState(at.below());
		if (floor.is(BlockTags.PLANKS) || floor.is(BlockTags.SLABS) || floor.is(BlockTags.STAIRS) || floor.is(BlockTags.WOOL) || !floor.isFaceSturdy(level, at.below(), Direction.UP)) {
			// someone's roof or deck, or nothing to stand on
			return null;
		}
		return level.getFluidState(at).isEmpty() && level.getBlockState(at).getCollisionShape(level, at).isEmpty()
			&& level.getBlockState(at.above()).getCollisionShape(level, at.above()).isEmpty() ? at : null;
	}

	/**
	 * Open ground round a hunter, between {@code near} and {@code far} off, out of everyone's way and everyone's home (and out of the
	 * villages, for a faction that would fight their people), and in this square if one is given; or null.
	 */
	private static @Nullable BlockPos spot(final ServerLevel level, final ServerPlayer player, final double near, final double far, final @Nullable Hold in, final Faction faction) {
		RandomSource random = level.getRandom();
		for (int i = 0; i < 32; i++) {
			double angle = random.nextDouble() * Math.PI * 2.0;
			double out = near + random.nextDouble() * (far - near);
			BlockPos at = ground(level, Mth.floor(player.getX() + Math.cos(angle) * out), Mth.floor(player.getZ() + Math.sin(angle) * out));
			if (at != null && Math.abs(at.getY() - player.getBlockY()) < 24 && level.getNearestPlayer(at.getX(), at.getY(), at.getZ(), near * 0.8, false) == null
				&& (in == null || Hold.square(at.getX()) == in.x() && Hold.square(at.getZ()) == in.z()) && !keepsOff(level, at, faction)) {
				return at;
			}
		}
		return null;
	}

	/** Whether someone lives here: by a hunter's bed, or a woken homestead. */
	private static boolean home(final ServerLevel level, final BlockPos at) {
		for (ServerPlayer player : level.players()) {
			ServerPlayer.RespawnConfig bed = player.getRespawnConfig();
			if (bed != null && bed.respawnData().dimension() == level.dimension() && bed.respawnData().pos().closerThan(at, HOMES)) {
				return true;
			}
		}
		return Settlements.homesteads(level.getServer()).stream().anyMatch(home -> home.hub().closerThan(at, HOMES));
	}

	/**
	 * Whether a band of this faction keeps off this place: everyone keeps off where people live, and those who would fight a
	 * village's people keep off the village too, so that the villagers a hunter trades with are not caught in someone else's war; and
	 * nobody but the station sets foot in the Terra highlands ({@link TerraTruce}).
	 */
	public static boolean keepsOff(final ServerLevel level, final BlockPos at, final Faction faction) {
		return home(level, at) || faction.hostile(Faction.VILLAGE) && level.isCloseToVillage(at, VILLAGE_SECTIONS) || TerraTruce.closed(level, at.getX(), at.getZ(), faction);
	}

	/** An attack on {@code hold}, if a hunter is on it to see: two bands sent to one place. False when nobody is, or there is no room. */
	static boolean clash(final ServerLevel level, final Faction attack, final Hold hold) {
		for (ServerPlayer player : level.players()) {
			if (!player.isSpectator() && Hold.square(player.getX()) == hold.x() && Hold.square(player.getZ()) == hold.z()) {
				return may(level) && CLASHES.isEmpty() && clash(level, attack, hold, player);
			}
		}
		return false;
	}

	/** The same, before this hunter. */
	public static boolean clash(final ServerLevel level, final Faction attack, final Hold hold, final ServerPlayer witness) {
		BlockPos middle = spot(level, witness, 24.0, 34.0, hold, attack);
		Faction defence = hold.owner().orElseThrow();
		if (middle == null || keepsOff(level, middle, defence)) {
			return false;
		}
		// across the hunter's view of it, not over their head
		double dx = middle.getX() - witness.getX();
		double dz = middle.getZ() - witness.getZ();
		double out = Math.max(1.0, Math.hypot(dx, dz));
		BlockPos one = ground(level, Mth.floor(middle.getX() - dz / out * 18.0), Mth.floor(middle.getZ() + dx / out * 18.0));
		BlockPos other = ground(level, Mth.floor(middle.getX() + dz / out * 18.0), Mth.floor(middle.getZ() - dx / out * 18.0));
		if (one == null || other == null || keepsOff(level, one, attack) || keepsOff(level, other, defence)) {
			return false;
		}
		Band first = raised(level, attack, one, middle, 4);
		Band second = raised(level, defence, other, middle, hold.strength() >= 4 ? 4 : 3);
		heard(level, first, one);
		heard(level, second, other);
		Clash clash = new Clash(hold.x(), hold.z(), first, second, level.getGameTime());
		first.clash = clash;
		second.clash = clash;
		CLASHES.add(clash);
		for (ServerPlayer player : level.players()) {
			if (player.blockPosition().closerThan(middle, 96.0)) {
				player.sendSystemMessage(Component.translatable("message.mistinn.territory.clash", attack.title(), defence.title()));
			}
		}
		return true;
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
			BlockPos at = spot(level, player, NEAR, FAR, null, faction);
			// bound for ground by the hunter: a hunter in a boat or on a roof is not somewhere a band can walk to
			BlockPos by = spot(level, player, 0.0, 10.0, null, faction);
			if (by == null && keepsOff(level, player.blockPosition(), faction)) {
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
		for (Clash clash : List.copyOf(CLASHES)) {
			judge(level, clash);
		}
	}

	/** Whether a fight for a square is over, and what came of it. */
	private static void judge(final ServerLevel level, final Clash clash) {
		boolean attack = !clash.attack.people.isEmpty();
		boolean defence = !clash.defence.people.isEmpty();
		if (attack && defence && level.getGameTime() - clash.began < LONGEST) {
			return;
		}
		CLASHES.remove(clash);
		clash.attack.clash = null;
		clash.defence.clash = null;
		if (attack && !defence) {
			Territory.pressed(level, clash.x, clash.z, clash.attack.faction, 2);
		} else if (defence && !attack) {
			Hold hold = Territory.all(level).get(Hold.key(clash.x, clash.z));
			if (hold != null && hold.heldBy(clash.defence.faction)) {
				Territory.set(level, hold.firmer(1));
			}
			for (ServerPlayer player : level.players()) {
				if (Hold.square(player.getX()) == clash.x && Hold.square(player.getZ()) == clash.z) {
					player.sendSystemMessage(Component.translatable("message.mistinn.territory.held", clash.defence.faction.title(), clash.attack.faction.title()));
				}
			}
		}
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
			stay(level, band, leader);
		}
		halted(level, band, leader);
		sighted(level, band);
		if (band.people.stream().anyMatch(mob -> mob instanceof FactionFighter fighter && StationAid.patient(fighter) != null)) {
			// one of them is seeing to a hunter: the rest stand guard
			return;
		}
		for (Mob mob : band.people) {
			// the one in front waits for the ones behind
			boolean ahead = mob == leader && band.people.stream().anyMatch(other -> other.distanceTo(mob) > 12.0F);
			if (mob.getTarget() == null && !ahead && mob.distanceToSqr(Vec3.atCenterOf(band.bound)) > 25.0) {
				walk(level, mob, band.bound, band.faction);
			}
		}
	}

	/** Ground that is not theirs, stood on long enough, is theirs or nearer to it; and when they are where they were bound, somewhere else. */
	private static void stay(final ServerLevel level, final Band band, final Mob leader) {
		int x = Hold.square(leader.getX());
		int z = Hold.square(leader.getZ());
		Hold here = Territory.all(level).get(Hold.key(x, z));
		band.stood = here == null || here.heldBy(band.faction) ? 0 : band.stood + 20;
		if (band.stood >= STAYS) {
			band.stood = 0;
			Territory.pressed(level, x, z, band.faction, 1);
		}
		RandomSource random = level.getRandom();
		if (leader.distanceToSqr(Vec3.atCenterOf(band.bound)) < 64.0 || random.nextInt(45) == 0) {
			BlockPos next = ground(level, leader.getBlockX() + random.nextInt(81) - 40, leader.getBlockZ() + random.nextInt(81) - 40);
			if (next != null && !keepsOff(level, next, band.faction)) {
				band.bound = next;
			}
		}
	}

	/**
	 * A band that gets no nearer to where it is bound, with nobody to fight, cannot reach it (water in the way, or a cliff):
	 * it is bound for somewhere near that it can stand on instead, and a band fighting for a square for the ground it stands on.
	 */
	private static void halted(final ServerLevel level, final Band band, final Mob leader) {
		// all of them together: the one in front waits for the rest, and is not halted by that
		Vec3 bound = Vec3.atCenterOf(band.bound);
		double off = band.people.stream().mapToDouble(mob -> Math.sqrt(mob.distanceToSqr(bound))).average().orElse(0.0);
		if (off < band.nearest - 1.5 || off < 8.0 || band.people.stream().anyMatch(mob -> mob.getTarget() != null)) {
			band.nearest = Math.min(band.nearest, off);
			band.halted = 0;
			return;
		}
		if (++band.halted < HALTED) {
			return;
		}
		band.halted = 0;
		band.nearest = Double.MAX_VALUE;
		RandomSource random = level.getRandom();
		for (int i = 0; i < 8; i++) {
			BlockPos next = ground(level, leader.getBlockX() + random.nextInt(49) - 24, leader.getBlockZ() + random.nextInt(49) - 24);
			if (next != null && Math.abs(next.getY() - leader.getBlockY()) < 8 && !keepsOff(level, next, band.faction)) {
				band.bound = next;
				return;
			}
		}
		band.bound = leader.blockPosition();
	}

	/**
	 * A band that fights hunters calls out when one of them first has a hunter in their eye: the same call as when they came,
	 * higher and nearer, so that a hunter knows the moment they have been seen.
	 */
	private static void sighted(final ServerLevel level, final Band band) {
		Mob hunting = band.faction.kind() ? null : band.people.stream().filter(mob -> mob.getTarget() instanceof ServerPlayer).findFirst().orElse(null);
		if (hunting == null) {
			band.unseen = Math.min(QUIET, band.unseen + 1);
			return;
		}
		if (band.unseen >= QUIET) {
			level.playSound(null, hunting.blockPosition(), call(band.faction), SoundSource.HOSTILE, 2.5F, 1.3F);
		}
		band.unseen = 0;
	}

	/**
	 * A dozen blocks on toward the place, over the ground: straight if there is ground that way, else round by whichever side has;
	 * round a village too, for those who would fight its people.
	 */
	private static void walk(final ServerLevel level, final Mob mob, final BlockPos bound, final Faction faction) {
		double dx = bound.getX() + 0.5 - mob.getX();
		double dz = bound.getZ() + 0.5 - mob.getZ();
		double far = Math.max(1.0, Math.hypot(dx, dz));
		double step = Math.min(far, 12.0);
		for (int turn : ROUND) {
			double angle = Math.toRadians(turn);
			double x = (dx * Math.cos(angle) - dz * Math.sin(angle)) / far * step;
			double z = (dx * Math.sin(angle) + dz * Math.cos(angle)) / far * step;
			BlockPos next = ground(level, Mth.floor(mob.getX() + x), Mth.floor(mob.getZ() + z));
			if (next != null && Math.abs(next.getY() - mob.getBlockY()) < 12 && !keepsOff(level, next, faction)) {
				mob.getNavigation().moveTo(next.getX() + 0.5, next.getY(), next.getZ() + 0.5, 0.95);
				return;
			}
		}
	}
}
