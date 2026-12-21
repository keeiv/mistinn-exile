package life.shizune.mistinn.training;

import com.mojang.serialization.Codec;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.station.StaffRole;
import life.shizune.mistinn.world.Builder;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.fabric.api.resource.v1.pack.PackActivationType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Rust Anchor Station, where hunters train before the drop: see {@link StationMap}. */
public final class TrainingGround {
	public static final String PACK_ID = "mistinn:training";
	public static final ResourceKey<Level> KEY = ResourceKey.create(Registries.DIMENSION, Mistinn.id("training_ground"));
	/** Station layout version. Refits keep the hunter's course and kit. */
	public static final int VERSION = 4;
	/** Where a hunter heard in the listening pen is sent back to: its west door. */
	public static final BlockPos SNEAK_START = new BlockPos(-3, 77, -60);
	/** Where a hunter wakes: the barracks, between the bunks. */
	public static final BlockPos ENTRY = new BlockPos(-24, 65, 16);

	/** Saves from before the station: the old chain of quays. */
	private static final AttachmentType<Boolean> BUILT = AttachmentRegistry.createPersistent(Mistinn.id("training_ground_built"), Codec.BOOL);
	private static final AttachmentType<Integer> BUILT_VERSION = AttachmentRegistry.createPersistent(Mistinn.id("training_ground_version"), Codec.INT);
	/** Absent on a fresh course, false until the returning hunter joins, true if already treated. */
	static final AttachmentType<Boolean> REFIT = AttachmentRegistry.createPersistent(Mistinn.id("training_ground_refit"), Codec.BOOL);
	/** Set when an old save's quays were cleared for the station: the owner's course starts over. */
	private static final AttachmentType<Boolean> UPGRADED = AttachmentRegistry.createPersistent(Mistinn.id("training_ground_upgraded"), Codec.BOOL);

	/** Where each member of the staff keeps their post, and which way they face. */
	public static final List<Post> POSTS = List.of(
		new Post(StaffRole.ROOMMATE, new BlockPos(-21, 65, 20), 135.0F),
		new Post(StaffRole.QUARTERMASTER, new BlockPos(5, 65, 4), 0.0F),
		new Post(StaffRole.COOK, new BlockPos(-42, 77, -21), -90.0F),
		new Post(StaffRole.SMITH, new BlockPos(-54, 77, -50), -90.0F),
		new Post(StaffRole.INSTRUCTOR, new BlockPos(-22, 77, -44), 0.0F),
		new Post(StaffRole.SCOUT, new BlockPos(0, 77, -56), 135.0F),
		new Post(StaffRole.DOCTOR, new BlockPos(40, 77, -44), 90.0F),
		new Post(StaffRole.ARCHIVIST, new BlockPos(43, 77, -75), 0.0F),
		new Post(StaffRole.BELL_KEEPER, new BlockPos(5, 77, -92), -90.0F),
		new Post(StaffRole.RADIO_OPERATOR, new BlockPos(-14, 77, -88), -90.0F),
		new Post(StaffRole.CRANE_OPERATOR, new BlockPos(-24, 91, -116), 90.0F),
		new Post(StaffRole.DOCK_WORKER_1, new BlockPos(8, 65, 15), -90.0F),
		new Post(StaffRole.DOCK_WORKER_2, new BlockPos(-4, 65, 20), 0.0F),
		new Post(StaffRole.DOCK_WORKER_3, new BlockPos(-20, 65, 2), -90.0F),
		new Post(StaffRole.DOCK_WORKER_4, new BlockPos(15, 65, -11), 180.0F));

	/** The dock hands' rounds, starting from their posts. */
	private static final java.util.Map<StaffRole, List<BlockPos>> ROUTES = java.util.Map.of(
		StaffRole.DOCK_WORKER_1, List.of(new BlockPos(8, 65, 15), new BlockPos(18, 65, 13)),
		StaffRole.DOCK_WORKER_2, List.of(new BlockPos(-4, 65, 20), new BlockPos(2, 65, 9)),
		StaffRole.DOCK_WORKER_3, List.of(new BlockPos(-20, 65, 2), new BlockPos(-6, 65, 14), new BlockPos(15, 65, -6)));

	/** The stops on this member's round; empty for those who keep to one post. */
	public static List<BlockPos> route(final StaffRole role) {
		return ROUTES.getOrDefault(role, List.of());
	}

	/** Safe places on each deck, for a hunter fished out of the water. */
	public static final List<BlockPos> LANDINGS = List.of(
		new BlockPos(-6, 65, 16), new BlockPos(15, 65, -4), new BlockPos(-33, 77, -8), new BlockPos(-40, 77, -34),
		new BlockPos(-21, 77, -45), new BlockPos(10, 77, -52), new BlockPos(20, 77, -40), new BlockPos(20, 77, -15), new BlockPos(43, 77, -26),
		new BlockPos(42, 77, -57), new BlockPos(12, 77, -84), new BlockPos(-6, 77, -82), new BlockPos(-31, 77, -82),
		new BlockPos(-48, 77, -94), new BlockPos(-31, 91, -113));

	/** Where one of the station's staff stands, and which way they face. */
	public record Post(StaffRole role, BlockPos pos, float yaw) {
	}

	/** One stop on the course's route: where a hunter's feet are, and what is there. */
	public record Waypoint(String name, BlockPos pos) {
	}

	/**
	 * The course, walked from the bunk to the pod: every lesson's spot, and the door, bridge end or
	 * stair between them, in order. Each leg is meant to be walked straight; the route test walks
	 * every one of them, and the guide arrow leads along them.
	 */
	public static final List<Waypoint> ROUTE = List.of(
		new Waypoint("barracks bunks", ENTRY),
		new Waypoint("barracks door", new BlockPos(-11, 65, 16)),
		new Waypoint("arrival", new BlockPos(-6, 65, 16)),
		new Waypoint("stores counter", new BlockPos(3, 65, 9)),
		new Waypoint("foot of the cart lane", new BlockPos(-5, 65, 9)),
		new Waypoint("stair landing", new BlockPos(-5, 65, -5)),
		new Waypoint("stair head", new BlockPos(-21, 77, -5)),
		new Waypoint("market", new BlockPos(-27, 77, -5)),
		new Waypoint("north of the mess", new BlockPos(-27, 77, -31)),
		new Waypoint("forge bridge, market end", new BlockPos(-42, 77, -31)),
		new Waypoint("forge bridge, forge end", new BlockPos(-42, 77, -39)),
		new Waypoint("heavy blow", new BlockPos(-42, 77, -45)),
		new Waypoint("sprint", new BlockPos(-32, 77, -45)),
		new Waypoint("roll", new BlockPos(-32, 77, -50)),
		new Waypoint("slide", new BlockPos(-32, 77, -56)),
		new Waypoint("strike", new BlockPos(-21, 77, -56)),
		new Waypoint("pen bridge, drill end", new BlockPos(-12, 77, -60)),
		new Waypoint("pen bridge, pen end", new BlockPos(-3, 77, -60)),
		new Waypoint("listening grates", new BlockPos(5, 77, -60)),
		new Waypoint("scout's lamp", new BlockPos(10, 77, -63)),
		new Waypoint("rigging loft", new BlockPos(20, 77, -63)),
		new Waypoint("case rack", new BlockPos(20, 77, -55)),
		new Waypoint("tow line", new BlockPos(20, 77, -43)),
		new Waypoint("silk ring", new BlockPos(20, 77, -23)),
		new Waypoint("foot of the pier", new BlockPos(20, 77, -13)),
		new Waypoint("workshop west door", new BlockPos(39, 77, -13)),
		new Waypoint("workshop table", new BlockPos(45, 77, -13)),
		new Waypoint("workshop aisle", new BlockPos(43, 77, -17)),
		new Waypoint("workshop north door", new BlockPos(43, 77, -21)),
		new Waypoint("snare deck", new BlockPos(43, 77, -26)),
		new Waypoint("infirmary south door", new BlockPos(43, 77, -35)),
		new Waypoint("infirmary", new BlockPos(38, 77, -41)),
		new Waypoint("north aisle", new BlockPos(42, 77, -47)),
		new Waypoint("infirmary north door", new BlockPos(42, 77, -51)),
		new Waypoint("archive bridge", new BlockPos(42, 77, -57)),
		new Waypoint("archive south door", new BlockPos(42, 77, -63)),
		new Waypoint("archive", new BlockPos(42, 77, -71)),
		new Waypoint("archive west door", new BlockPos(31, 77, -71)),
		new Waypoint("north gallery", new BlockPos(31, 77, -84)),
		new Waypoint("bell court bridge", new BlockPos(24, 77, -84)),
		new Waypoint("east court", new BlockPos(20, 77, -84)),
		new Waypoint("golden bell", new BlockPos(15, 77, -88)),
		new Waypoint("east of the bell", new BlockPos(15, 77, -91)),
		new Waypoint("approach to the fall", new BlockPos(12, 77, -94)),
		new Waypoint("fall", new BlockPos(12, 77, -98)),
		new Waypoint("west of the bell", new BlockPos(9, 77, -92)),
		new Waypoint("memorial arch", new BlockPos(8, 77, -88)),
		new Waypoint("radio bridge", new BlockPos(-3, 77, -88)),
		new Waypoint("radio room east door", new BlockPos(-13, 77, -88)),
		new Waypoint("radio desk", new BlockPos(-13, 77, -82)),
		new Waypoint("radio", new BlockPos(-17, 77, -82)),
		new Waypoint("radio room west door", new BlockPos(-27, 77, -82)),
		new Waypoint("lamp hall east door", new BlockPos(-38, 77, -82)),
		new Waypoint("lamp hall", new BlockPos(-48, 77, -81)),
		new Waypoint("lamp hall north gate", new BlockPos(-48, 77, -94)),
		new Waypoint("cold stair top", new BlockPos(-48, 91, -113)),
		new Waypoint("report console", new BlockPos(-33, 91, -113)),
		new Waypoint("crane gantry", new BlockPos(-27, 91, -113)),
		new Waypoint("pod entrance", new BlockPos(-27, 91, -123)),
		new Waypoint("pod", new BlockPos(-27, 91, -128)));

	private TrainingGround() {
	}

	public static void init() {
		boolean registered = ResourceLoader.registerBuiltinPack(Mistinn.id("training"),
			FabricLoader.getInstance().getModContainer(Mistinn.MOD_ID).orElseThrow(),
			Component.translatable("mode.mistinn.training"), PackActivationType.NORMAL);
		if (!registered) {
			Mistinn.LOGGER.error("Could not register the hunter training data pack");
		}
	}

	/** The nearest safe place on a deck to where the hunter is. */
	public static BlockPos landing(final Vec3 near) {
		return LANDINGS.stream().min(Comparator.comparingDouble(pos -> pos.distToCenterSqr(near.x, pos.getY(), near.z))).orElse(ENTRY);
	}

	public static void ensureBuilt(final ServerLevel level) {
		if (!level.dimension().equals(KEY) || level.getAttachedOrElse(BUILT_VERSION, 0) >= VERSION) {
			return;
		}
		long started = System.nanoTime();
		Builder b = new Builder(level, new BlockPos(0, 64, 0), RandomSource.create(0x52555354414E4348L));
		int previous = level.getAttachedOrElse(BUILT_VERSION, 0);
		if (previous == 2) {
			StationMap.repairBridges(b);
		}
		if (level.getAttachedOrElse(BUILT, false)) {
			clearQuays(b);
			level.removeAttached(BUILT);
			markUpgraded(level);
		}
		if (previous == 2 || previous == 3) {
			StationRefit.rebuild(level, b);
		} else {
			StationMap.build(b);
		}
		level.setAttached(BUILT_VERSION, VERSION);
		Mistinn.LOGGER.info("Built Rust Anchor Station in {} ms", (System.nanoTime() - started) / 1_000_000L);
	}

	/** Every lesson has an approach on the deck. A workbench, a bell or a target can occupy the spot itself. */
	private record Approach(int start, int goal) {
	}

	private static final Map<TrainingLesson, Approach> STOPS = findStops();
	private static final List<Vec3> CENTRES = ROUTE.stream().map(stop -> Vec3.atBottomCenterOf(stop.pos())).toList();

	private static Map<TrainingLesson, Approach> findStops() {
		var found = new java.util.EnumMap<TrainingLesson, Approach>(TrainingLesson.class);
		int cursor = 0;
		for (TrainingLesson each : TrainingLesson.values()) {
			int best = cursor;
			for (int i = cursor; i < ROUTE.size(); i++) {
				if (ROUTE.get(i).pos().distSqr(each.target) < ROUTE.get(best).pos().distSqr(each.target)) {
					best = i;
				}
			}
			found.put(each, new Approach(cursor, best));
			cursor = best;
		}
		return Map.copyOf(found);
	}

	public static int stop(final TrainingLesson lesson) {
		return STOPS.get(lesson).goal();
	}

	/**
	 * Stay on the current part of the course through a crossing. Within a turn, show the outgoing
	 * leg early enough to keep walking. A hunter who wandered ahead can follow the same walk back.
	 */
	public static BlockPos nextStop(final Vec3 at, final TrainingLesson lesson, final BlockPos spot) {
		Approach approach = STOPS.get(lesson);
		int goal = approach.goal();
		if (at.distanceToSqr(Vec3.atBottomCenterOf(spot)) <= 12.25 || at.distanceToSqr(centre(goal)) <= 4.0) {
			return spot;
		}
		// the old infirmary course joins the runway through the west door
		if (lesson == TrainingLesson.BELT && at.x >= 14 && at.z > -50 && at.z < -28) {
			if (at.x >= 28) {
				return Math.abs(at.z + 40.5) > 2.0 ? TrainingLesson.TOURNIQUET.target : new BlockPos(25, 77, -41);
			}
			return spot;
		}
		if ((lesson == TrainingLesson.LAMPS || lesson == TrainingLesson.KEEPER) && inLampHall(at)) {
			return spot;
		}
		int leg = closest(at, approach.start(), goal);
		if (leg < 0 || distanceToLegSqr(at, centre(leg), centre(leg + 1)) > 12.25) {
			leg = closest(at, 0, ROUTE.size() - 1);
		}
		int step = leg < goal ? 1 : -1;
		int next = leg < goal ? leg + 1 : leg;
		while (next != goal && at.distanceToSqr(centre(next)) < 2.25) {
			next += step;
		}
		return ROUTE.get(next).pos();
	}

	private static boolean inLampHall(final Vec3 at) {
		return at.x > -59 && at.x < -36 && at.z > -93 && at.z < -68 && Math.abs(at.y - 77) < 4;
	}

	private static Vec3 centre(final int index) {
		return CENTRES.get(index);
	}

	private static int closest(final Vec3 at, final int start, final int end) {
		int leg = -1;
		double nearest = Double.MAX_VALUE;
		for (int i = start; i < end; i++) {
			double d = distanceToLegSqr(at, centre(i), centre(i + 1));
			if (d <= nearest + 1.0E-6) {
				nearest = d;
				leg = i;
			}
		}
		return leg;
	}

	private static double distanceToLegSqr(final Vec3 p, final Vec3 a, final Vec3 b) {
		double dx = b.x - a.x;
		double dy = b.y - a.y;
		double dz = b.z - a.z;
		double len = dx * dx + dy * dy + dz * dz;
		double dot = (p.x - a.x) * dx + (p.y - a.y) * dy + (p.z - a.z) * dz;
		double t = len == 0.0 ? 0.0 : Math.clamp(dot / len, 0.0, 1.0);
		return p.distanceToSqr(a.x + t * dx, a.y + t * dy, a.z + t * dz);
	}

	/** Test hook: builds the station again as if this level had been built by {@code version}. */
	public static void rebuildFrom(final ServerLevel level, final int version) {
		level.setAttached(BUILT_VERSION, version);
		ensureBuilt(level);
	}

	public static void markUpgraded(final ServerLevel level) {
		level.setAttached(UPGRADED, true);
	}

	public static boolean upgraded(final ServerLevel level) {
		return level.getAttachedOrElse(UPGRADED, false);
	}

	static void clearUpgraded(final ServerLevel level) {
		level.removeAttached(UPGRADED);
	}

	/** Takes the old quays, towers and rocks back down to open water. */
	private static void clearQuays(final Builder b) {
		b.fill(-36, -5, -166, 36, StationParts.WATERLINE, 20, Blocks.WATER);
		b.clear(-36, StationParts.WATERLINE + 1, -166, 36, 30, 20);
	}
}
