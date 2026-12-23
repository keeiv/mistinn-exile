package life.shizune.mistinn.faction;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.net.Synced;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.PoiTypeTags;
import net.minecraft.tags.StructureTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/**
 * 村莊: every village known, each as one place. Where it lies comes from what stands there (its houses and streets, or, for one built
 * by hand, the beds and work places its people keep); whose it is, from whether anyone lives in it. All the ground under a village
 * with people in it is the villagers', however the squares of the land cut across it, and stays theirs while one of them is left:
 * it can be pressed, not taken. One found empty, or emptied since, is anybody's.
 */
public final class Villages {
	/** Ticks between two counts of a village's people, and how many counts in a row must find nobody before it is given up. */
	private static final int COUNTED = 100;
	private static final int GIVEN_UP = 6;
	/** How far round a village its people are looked for, and how near a hunter must be for the counting to mean anything. */
	private static final int ROUND = 24;
	/** Beds and work places kept by villagers that make a village of a place built by hand, and how far round they are looked for. */
	private static final int KEPT = 3;
	private static final int REACH = 48;
	/** How firmly the villagers hold their own ground to begin with. */
	private static final int FIRM = 4;

	public static final AttachmentType<List<Village>> BOOK = AttachmentRegistry.<List<Village>>create(Mistinn.id("villages"), builder -> builder
		.persistent(Village.CODEC.listOf()));
	/** The villages as every client sees them: for the map. */
	public static final AttachmentType<List<Village>> VIEW = Synced.of(AttachmentRegistry.<List<Village>>create(Mistinn.id("village_view"), builder -> builder
		.syncWith(Village.STREAM_CODEC.apply(ByteBufCodecs.list()), AttachmentSyncPredicate.all())), Village.STREAM_CODEC.apply(ByteBufCodecs.list()), Synced.Reach.ALL);

	/** Villages come upon as their chunks loaded, taken into the book on the next second. */
	private static final List<Village> FOUND = new ArrayList<>();
	/** Counts in a row that found nobody, by where the village lies. */
	private static final Map<Long, Integer> EMPTY = new HashMap<>();

	private Villages() {
	}

	public static void register() {
		ServerChunkEvents.CHUNK_LOAD.register((level, chunk, generated) -> {
			if (level.dimension() == Level.OVERWORLD && !chunk.getAllStarts().isEmpty()) {
				chunk.getAllStarts().forEach((structure, start) -> {
					if (start.isValid() && village(level, structure)) {
						FOUND.add(of(start));
					}
				});
			}
		});
		ServerLifecycleEvents.SERVER_STARTED.register(server -> show(server.overworld(), all(server.overworld())));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			FOUND.clear();
			EMPTY.clear();
		});
	}

	private static boolean village(final ServerLevel level, final Structure structure) {
		Registry<Structure> structures = level.registryAccess().lookupOrThrow(Registries.STRUCTURE);
		return structures.wrapAsHolder(structure).is(StructureTags.VILLAGE);
	}

	/** A village as it was built: from the first house to the last, and lived in unless it was laid out for the dead. */
	private static Village of(final StructureStart start) {
		BoundingBox box = null;
		boolean dead = false;
		for (StructurePiece piece : start.getPieces()) {
			box = box == null ? piece.getBoundingBox() : BoundingBox.encapsulating(box, piece.getBoundingBox());
			dead |= piece instanceof PoolElementStructurePiece house && house.getElement().toString().contains("/zombie/");
		}
		return new Village(box.minX(), box.minZ(), box.maxX(), box.maxZ(), !dead);
	}

	// ── The book ──────────────────────────────────────────────────

	public static List<Village> all(final ServerLevel level) {
		return level.getAttachedOrElse(BOOK, List.<Village>of());
	}

	private static void keep(final ServerLevel level, final List<Village> all) {
		if (!all.equals(all(level))) {
			level.setAttached(BOOK, List.copyOf(all));
			show(level, all);
		}
	}

	private static void show(final ServerLevel level, final List<Village> all) {
		List<Village> view = level.getAttached(VIEW);
		if (view == null ? !all.isEmpty() : !view.equals(all)) {
			level.setAttached(VIEW, List.copyOf(all));
		}
	}

	/** The village people live in at this column, or no more than {@code round} blocks off; or null. */
	public static @Nullable Village at(final ServerLevel level, final double x, final double z, final double round) {
		for (Village village : all(level)) {
			if (village.lived() && village.covers(x, z, round)) {
				return village;
			}
		}
		return null;
	}

	/** Every square of the land that has part of a lived-in village on it. */
	static Set<Long> squares(final ServerLevel level) {
		Set<Long> squares = new HashSet<>();
		for (Village village : all(level)) {
			if (village.lived()) {
				village.squares((x, z) -> squares.add(Hold.key(x, z)));
			}
		}
		return squares;
	}

	/** What has become of a square, as far as it may: one with a lived-in village on it is not lost, however hard it is pressed. */
	static Hold stands(final Set<Long> squares, final Hold was, final Hold now) {
		return was.heldBy(Faction.VILLAGE) && !now.heldBy(Faction.VILLAGE) && squares.contains(was.key()) ? was.firmer(1 - was.strength()) : now;
	}

	// ── Each second ───────────────────────────────────────────────

	/** Takes in what has been found, sees who still lives where, and gives the villagers the whole of their ground. */
	static void tick(final ServerLevel level, final Map<Long, Hold> land) {
		List<Village> all = new ArrayList<>(all(level));
		FOUND.forEach(found -> add(all, found));
		FOUND.clear();
		for (ServerPlayer player : level.players()) {
			if (!player.isSpectator() && level.isVillage(player.blockPosition()) && all.stream().noneMatch(village -> village.covers(player.getX(), player.getZ(), 16.0))) {
				Village here = come(level, player.blockPosition());
				if (here != null) {
					add(all, here);
				}
			}
		}
		if (level.getServer().getTickCount() % COUNTED == 0) {
			all.replaceAll(village -> counted(level, village, land));
		}
		keep(level, all);
		for (Village village : all) {
			if (village.lived()) {
				village.squares((x, z) -> claim(level, land, x, z));
			}
		}
	}

	/** One more village, or more of one already known: the counting says who lives there, not the finding. */
	private static void add(final List<Village> all, final Village found) {
		for (int i = 0; i < all.size(); i++) {
			Village known = all.get(i);
			if (known.joins(found, 0)) {
				all.set(i, known.with(found).lived(known.lived()));
				return;
			}
		}
		all.add(found);
	}

	private static void claim(final ServerLevel level, final Map<Long, Hold> land, final int x, final int z) {
		Hold hold = land.get(Hold.key(x, z));
		if (hold != null && hold.heldBy(Faction.VILLAGE) && hold.home().orElse(null) == Faction.VILLAGE) {
			return;
		}
		Hold theirs = new Hold(x, z, Optional.of(Faction.VILLAGE), Optional.of(Faction.VILLAGE), FIRM);
		if (!TerraTruce.closed(level, theirs, Faction.VILLAGE)) {
			land.put(theirs.key(), theirs);
		}
	}

	/** The village a hunter has walked into without its first house having loaded, or that people have made of a place themselves; or null. */
	private static @Nullable Village come(final ServerLevel level, final BlockPos at) {
		List<StructureStart> starts = level.structureManager().startsForStructure(SectionPos.blockToSectionCoord(at.getX()), SectionPos.blockToSectionCoord(at.getZ()),
			structure -> village(level, structure));
		if (!starts.isEmpty()) {
			return of(starts.getFirst());
		}
		List<BlockPos> kept = level.getPoiManager().getInRange(type -> type.is(PoiTypeTags.VILLAGE), at, REACH, PoiManager.Occupancy.IS_OCCUPIED).map(poi -> poi.getPos()).toList();
		if (kept.size() < KEPT) {
			return null;
		}
		BoundingBox box = BoundingBox.encapsulatingPositions(kept).orElseThrow().inflatedBy(8);
		return new Village(box.minX(), box.minZ(), box.maxX(), box.maxZ(), true);
	}

	/** A village with a hunter by it, its people counted: given up when nobody has been found for a while, and lived in again when somebody is. */
	private static Village counted(final ServerLevel level, final Village village, final Map<Long, Hold> land) {
		long key = Hold.key(village.middleX(), village.middleZ());
		if (level.players().stream().noneMatch(player -> village.covers(player.getX(), player.getZ(), ROUND)) || !loaded(level, village)) {
			EMPTY.remove(key);
			return village;
		}
		AABB box = new AABB(village.west() - ROUND, level.getMinY(), village.north() - ROUND, village.east() + ROUND, level.getMaxY(), village.south() + ROUND);
		if (!level.getEntitiesOfClass(Villager.class, box, LivingEntity::isAlive).isEmpty()) {
			EMPTY.remove(key);
			if (!village.lived()) {
				say(level, village, "message.mistinn.village.again");
			}
			return village.lived(true);
		}
		if (!village.lived() || EMPTY.merge(key, 1, Integer::sum) < GIVEN_UP) {
			return village;
		}
		EMPTY.remove(key);
		village.squares((x, z) -> {
			Hold hold = land.get(Hold.key(x, z));
			if (hold != null && hold.heldBy(Faction.VILLAGE)) {
				land.put(hold.key(), new Hold(x, z, Optional.empty(), Optional.empty(), 0));
			}
		});
		say(level, village, "message.mistinn.village.fallen");
		return village.lived(false);
	}

	/** Whether every chunk of it is there, with whoever is in it. */
	private static boolean loaded(final ServerLevel level, final Village village) {
		for (int x = village.west() >> 4; x <= village.east() >> 4; x++) {
			for (int z = village.north() >> 4; z <= village.south() >> 4; z++) {
				if (!level.hasChunk(x, z) || !level.areEntitiesLoaded(ChunkPos.pack(x, z))) {
					return false;
				}
			}
		}
		return true;
	}

	private static void say(final ServerLevel level, final Village village, final String what) {
		for (ServerPlayer player : level.players()) {
			if (village.covers(player.getX(), player.getZ(), ROUND)) {
				player.sendSystemMessage(Component.translatable(what));
			}
		}
	}
}
