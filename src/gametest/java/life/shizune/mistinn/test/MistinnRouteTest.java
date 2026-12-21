package life.shizune.mistinn.test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import life.shizune.mistinn.client.training.TrainingClient;
import life.shizune.mistinn.training.TrainingGround;
import life.shizune.mistinn.training.TrainingKit;
import life.shizune.mistinn.training.TrainingLesson;
import life.shizune.mistinn.training.TrainingService;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChiseledBookShelfBlock;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;

/**
 * Walks the training course's route ({@link TrainingGround#ROUTE}) from the bunk to the pod and
 * reports every place a hunter could not take it as planned: a stop with no room to stand, a leg
 * no way leads along, or a leg that only goes by a long way round (a bridge turned the wrong way,
 * something standing in front of it). A husk, the size of a hunter and kept out of the water,
 * finds the way with the game's own pathfinding. The report is also written to route-report.txt.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnRouteTest implements FabricClientGameTest {
	/** How much longer than the straight line a leg may be before it counts as a way round. */
	private static final double DETOUR_FACTOR = 1.5;
	private static final double DETOUR_SLACK = 6.0;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		if (Boolean.getBoolean("mistinn.photo") || Boolean.getBoolean("mistinn.animsheet")
			|| Boolean.getBoolean("mistinn.reel") || Boolean.getBoolean("mistinn.medreel") || Boolean.getBoolean("mistinn.bossreel")) {
			return;
		}
		context.runOnClient(mc -> TrainingClient.createWorld(mc, life.shizune.mistinn.hardship.Hardship.NORMAL));
		context.waitFor(mc -> mc.player != null && mc.player.level().dimension().equals(TrainingGround.KEY), 2000);
		context.waitTicks(40);
		List<String> problems = new ArrayList<>();
		server(context, player -> checkLayout(player.level(), problems));
		// a save built by the second station, with rails across the forge bridge and a bridge to nowhere off the bell court
		server(context, player -> {
			ServerLevel level = player.level();
			level.setBlockAndUpdate(new BlockPos(-42, 77, -33), Blocks.COPPER_BARS.waxed().oxidized().defaultBlockState());
			level.setBlockAndUpdate(new BlockPos(28, 76, -90), Blocks.DARK_OAK_PLANKS.defaultBlockState());
			TrainingGround.rebuildFrom(level, 2);
			check(level.getBlockState(new BlockPos(-42, 77, -33)).isAir(), "the old rail across the forge bridge is gone");
			check(!level.getBlockState(new BlockPos(28, 76, -90)).is(Blocks.DARK_OAK_PLANKS), "and the old bridge to nowhere");
		});
		server(context, player -> {
			ServerLevel level = player.level();
			checkLayout(level, problems);
			player.setAttached(TrainingService.LESSON, TrainingLesson.REPAIR);
			MistinnTrainingTest.move(player, TrainingLesson.REPAIR.target);
			checkRefit(level, problems);
			checkLayout(level, problems);
		});
		context.waitTicks(12);
		server(context, MistinnRouteTest::resumeCourse);
		RiggingChecks.across(context);
		List<TrainingGround.Waypoint> route = TrainingGround.ROUTE;
		// the guide leads along the route: halfway along each leg a hunter walks on the way to a lesson,
		// it points at that leg's end (or at the lesson's own spot once that is near)
		int previous = 0;
		for (TrainingLesson lesson : TrainingLesson.values()) {
			int goal = TrainingGround.stop(lesson);
			for (int i = previous; i < goal; i++) {
				Vec3 mid = Vec3.atBottomCenterOf(route.get(i).pos())
					.add(Vec3.atBottomCenterOf(route.get(i + 1).pos())).scale(0.5);
				BlockPos lead = TrainingGround.nextStop(mid, lesson, lesson.target);
				if (!lead.equals(route.get(i + 1).pos()) && !lead.equals(lesson.target)) {
					problems.add("the guide for " + lesson.id + " points at " + lead.toShortString() + " from halfway along leg " + (i + 1)
						+ " instead of on to " + route.get(i + 1).name());
				}
			}
			previous = goal;
		}
		try {
			for (int i = 0; i + 1 < route.size(); i++) {
				TrainingGround.Waypoint from = route.get(i);
				TrainingGround.Waypoint to = route.get(i + 1);
				// stand at the start of the leg so its part of the station is loaded
				server(context, player -> {
					player.setNoGravity(true);
					player.teleportTo(player.level(), from.pos().getX() + 0.5, from.pos().getY() + 3.0, from.pos().getZ() + 0.5, Set.of(), 0.0F, 0.0F, true);
				});
				context.waitTicks(10);
				int leg = i + 1;
				server(context, player -> {
					String stand = standing(player.level(), from.pos());
					if (stand != null && leg == 1) {
						problems.add("stop 1 (" + from.name() + ") " + from.pos().toShortString() + ": " + stand);
					}
					String standTo = standing(player.level(), to.pos());
					if (standTo != null) {
						problems.add("stop " + (leg + 1) + " (" + to.name() + ") " + to.pos().toShortString() + ": " + standTo);
					}
					String narrow = clearance(player.level(), from.pos(), to.pos());
					if (narrow != null) {
						problems.add("leg " + leg + " (" + from.name() + " -> " + to.name() + ") narrows at " + narrow);
					}
					String walked = walk(player.level(), from.pos(), to.pos());
					if (walked != null) {
						problems.add("leg " + leg + " (" + from.name() + " -> " + to.name() + ") " + from.pos().toShortString()
							+ " -> " + to.pos().toShortString() + ": " + walked);
					}
				});
			}
		} finally {
			server(context, player -> player.setNoGravity(false));
		}
		String report = problems.isEmpty() ? "The route walks clean: " + (route.size() - 1) + " legs."
			: problems.size() + " problems on the route:\n" + String.join("\n", problems);
		System.out.println("ROUTE REPORT\n" + report);
		try {
			Files.writeString(java.nio.file.Path.of("route-report.txt"), report + "\n", StandardCharsets.UTF_8);
		} catch (java.io.IOException ignored) {
			// the report is in the log as well
		}
		closeWorld(context);
		if (!problems.isEmpty()) {
			throw new AssertionError(report);
		}
	}

	/** A hunter who saved before finishing the old infirmary joins the new pier without repeating medicine. */
	private static void resumeCourse(final ServerPlayer player) {
		check(player.getAttached(TrainingService.LESSON) == TrainingLesson.REPAIR, "the refit kept the treatment in progress");
		TrainingKit.treated(player, life.shizune.mistinn.medical.Treatment.ARMOR_REPAIR);
		check(player.getAttached(TrainingService.LESSON) == TrainingLesson.BELT, "the old course joins the pier at the belt");
		BlockPos door = TrainingGround.nextStop(player.position(), TrainingLesson.BELT, TrainingLesson.BELT.target);
		check(door.equals(new BlockPos(25, 77, -41)), "the guide leaves the old infirmary through the west door");
	}

	private static void checkRefit(final ServerLevel level, final List<String> problems) {
		BlockPos lamp = TrainingLesson.LAMP_POSITIONS.getFirst();
		BlockPos radio = TrainingLesson.RADIO.target;
		var lit = net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;
		level.setBlockAndUpdate(lamp, level.getBlockState(lamp).setValue(lit, true));
		level.setBlockAndUpdate(radio, level.getBlockState(radio).setValue(lit, true));
		var chest = (Container) level.getBlockEntity(TrainingLesson.KIT);
		chest.setItem(9, new ItemStack(Items.EMERALD));
		BlockPos barrel = new BlockPos(-25, 77, -20);
		BlockPos shelf = new BlockPos(47, 77, -72);
		BlockPos counter = TrainingLesson.KIT.east();
		BlockPos jetty = new BlockPos(13, 65, -10);
		level.setBlockAndUpdate(barrel, Blocks.BARREL.defaultBlockState());
		level.setBlockAndUpdate(shelf, Blocks.CHISELED_BOOKSHELF.defaultBlockState());
		stock(level, barrel, Items.GOLD_INGOT);
		stock(level, barrel.east(2), Items.IRON_INGOT);
		stock(level, counter, Items.REDSTONE);
		stock(level, shelf, Items.BOOK);
		stock(level, jetty, Items.COPPER_INGOT);
		level.setBlockAndUpdate(new BlockPos(-22, 65, 16), Blocks.SPRUCE_SLAB.defaultBlockState());
		for (BlockPos oldRail : List.of(new BlockPos(32, 77, -71), new BlockPos(33, 77, -86), new BlockPos(-28, 77, -33), new BlockPos(-44, 77, -33))) {
			level.setBlockAndUpdate(oldRail, Blocks.COPPER_BARS.waxed().oxidized().defaultBlockState());
		}
		level.setBlockAndUpdate(new BlockPos(-27, 91, -118), Blocks.POLISHED_DEEPSLATE.defaultBlockState());
		TrainingGround.rebuildFrom(level, 3);
		checkStored(level, barrel.east(2), Items.GOLD_INGOT);
		checkStored(level, barrel.east(4), Items.IRON_INGOT);
		checkStored(level, counter, Items.REDSTONE);
		checkStored(level, shelf, Items.BOOK);
		check(level.getBlockState(shelf).getValue(ChiseledBookShelfBlock.SLOT_0_OCCUPIED), "the book is still visible on the shelf");
		checkStored(level, jetty, Items.COPPER_INGOT);
		if (!level.getBlockState(lamp).getValue(lit) || !level.getBlockState(radio).getValue(lit)
			|| !(level.getBlockEntity(TrainingLesson.KIT) instanceof Container restored) || !restored.getItem(9).is(Items.EMERALD)) {
			problems.add("a partial course lost the lamps, radio or the contents of the locker");
		}
	}

	private static void stock(final ServerLevel level, final BlockPos pos, final Item item) {
		((Container) level.getBlockEntity(pos)).setItem(0, new ItemStack(item));
	}

	private static void checkStored(final ServerLevel level, final BlockPos pos, final Item item) {
		check(level.getBlockEntity(pos) instanceof Container bin && bin.getItem(0).is(item), "supplies at " + pos.toShortString());
	}

	private static void checkLayout(final ServerLevel level, final List<String> problems) {
		// from the old jetty the whole face of the anchor is in the open
		for (int z = -16; z >= -30; z--) {
			if (standingInView(level, new BlockPos(15 + (z + 12) / 3, 67, z))) {
				problems.add("a pier support hides the anchor from the jetty at z=" + z);
				break;
			}
		}
		for (BlockPos pos : TrainingGround.LANDINGS) {
			if (standing(level, pos) != null) {
				problems.add("unsafe landing " + pos.toShortString() + ": " + standing(level, pos));
			}
		}
		for (int offset = -2; offset <= 2; offset++) {
			for (int step = 1; step <= 12; step++) {
				tread(level, problems, new BlockPos(-7 - step, 64 + step, -5 + offset), Direction.WEST);
			}
			for (int step = 1; step <= 14; step++) {
				tread(level, problems, new BlockPos(-48 + offset, 76 + step, -96 - step), Direction.NORTH);
			}
		}
		if (!TrainingGround.nextStop(Vec3.atBottomCenterOf(TrainingLesson.GEAR.target), TrainingLesson.HEAVY, TrainingLesson.HEAVY.target).equals(new BlockPos(-5, 65, 9))) {
			problems.add("the guide from the stores fails to take the lane west of the shop");
		}
		if (!TrainingGround.nextStop(new Vec3(-4.5, 65, 10.5), TrainingLesson.HEAVY, TrainingLesson.HEAVY.target).equals(new BlockPos(-5, 65, -5))) {
			problems.add("the guide waits for an exact corner before turning toward the stair");
		}
	}

	private static boolean standingInView(final ServerLevel level, final BlockPos pos) {
		return !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
	}

	private static void tread(final ServerLevel level, final List<String> problems, final BlockPos pos, final Direction facing) {
		var step = level.getBlockState(pos);
		if (!step.is(Blocks.POLISHED_DEEPSLATE_STAIRS) || step.getValue(net.minecraft.world.level.block.StairBlock.FACING) != facing || standing(level, pos.above()) != null) {
			problems.add("stairs blocked at " + pos.toShortString());
		}
	}

	/** Why a hunter could not stand at this stop, or null: feet and head in the open, something solid underfoot. */
	private static String standing(final ServerLevel level, final BlockPos feet) {
		if (!level.getBlockState(feet).getCollisionShape(level, feet).isEmpty()) {
			return "the feet are inside " + level.getBlockState(feet).getBlock().getName().getString();
		}
		if (!level.getBlockState(feet.above()).getCollisionShape(level, feet.above()).isEmpty()) {
			return "the head is inside " + level.getBlockState(feet.above()).getBlock().getName().getString();
		}
		if (level.getBlockState(feet.below()).getCollisionShape(level, feet.below()).isEmpty()) {
			return "nothing underfoot";
		}
		return null;
	}

	/** Sweep the hunter's footprint along the painted line, leaving two blocks free on both sides. */
	private static String clearance(final ServerLevel level, final BlockPos from, final BlockPos to) {
		if (from.getY() != to.getY()) {
			return null;
		}
		int samples = Math.max(1, (int) Math.ceil(8.0 * Math.sqrt(from.distSqr(to))));
		for (int i = 0; i <= samples; i++) {
			double x = from.getX() + 0.5 + (to.getX() - from.getX()) * (double) i / samples;
			double z = from.getZ() + 0.5 + (to.getZ() - from.getZ()) * (double) i / samples;
			BlockPos low = BlockPos.containing(x - 2.2999, from.getY(), z - 2.2999);
			BlockPos high = BlockPos.containing(x + 2.2999, from.getY(), z + 2.2999);
			for (BlockPos foot : BlockPos.betweenClosed(low, high)) {
				String obstruction = standing(level, foot);
				if (obstruction != null) {
					return foot.toShortString() + ": " + obstruction;
				}
			}
		}
		return null;
	}

	/** Why a hunter could not walk this leg as planned, or null. */
	private static String walk(final ServerLevel level, final BlockPos from, final BlockPos to) {
		Mob walker = EntityTypes.HUSK.create(level, EntitySpawnReason.COMMAND);
		if (walker == null) {
			return "no walker";
		}
		try {
			walker.getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(256.0);
			walker.setPathfindingMalus(PathType.WATER, -1.0F);
			walker.setPathfindingMalus(PathType.WATER_BORDER, 8.0F);
			walker.snapTo(from.getX() + 0.5, from.getY(), from.getZ() + 0.5, 0.0F, 0.0F);
			walker.setOnGround(true);
			level.addFreshEntity(walker);
			Path path = walker.getNavigation().createPath(to, 0);
			if (path == null) {
				return "no way found at all";
			}
			Node end = path.getEndNode();
			if (!path.canReach() || end == null) {
				String reached = end == null ? "nowhere" : end.asBlockPos().toShortString();
				double shortBy = end == null ? from.distManhattan(to) : end.asBlockPos().distManhattan(to);
				return "no way through: the nearest a hunter gets is " + reached + ", " + (int) shortBy + " blocks short";
			}
			// a hunter walks the station; only stairs (and slabs) take them up, never a jump over a rail or a post
			List<String> jumps = new ArrayList<>();
			for (int i = 1; i < path.getNodeCount() && jumps.size() < 3; i++) {
				BlockPos was = path.getNode(i - 1).asBlockPos();
				BlockPos now = path.getNode(i).asBlockPos();
				if (now.getY() > was.getY()) {
					net.minecraft.world.level.block.state.BlockState under = level.getBlockState(now.below());
					if (!(under.getBlock() instanceof net.minecraft.world.level.block.StairBlock)
						&& !(under.getBlock() instanceof net.minecraft.world.level.block.SlabBlock)) {
						jumps.add(under.getBlock().getName().getString() + " at " + now.below().toShortString());
					}
				}
			}
			if (!jumps.isEmpty()) {
				return "a hunter has to jump over " + String.join(", ", jumps);
			}
			double straight = Math.hypot(to.getX() - from.getX(), to.getZ() - from.getZ()) + Math.abs(to.getY() - from.getY());
			int length = path.getNodeCount() - 1;
			if (length > straight * DETOUR_FACTOR + DETOUR_SLACK) {
				return "only by a way round: " + length + " steps for a " + (int) Math.round(straight) + "-block leg, by " + widest(path, from, to);
			}
			return null;
		} finally {
			walker.discard();
		}
	}

	/** The point of the path farthest off the straight line, to say where the way round goes. */
	private static String widest(final Path path, final BlockPos from, final BlockPos to) {
		double dx = to.getX() - from.getX();
		double dz = to.getZ() - from.getZ();
		double len = Math.max(1.0, Math.hypot(dx, dz));
		BlockPos far = from;
		double most = -1.0;
		for (int i = 0; i < path.getNodeCount(); i++) {
			BlockPos p = path.getNode(i).asBlockPos();
			double off = Math.abs((p.getX() - from.getX()) * dz - (p.getZ() - from.getZ()) * dx) / len;
			if (off > most) {
				most = off;
				far = p;
			}
		}
		return far.toShortString();
	}

	private static void check(final boolean condition, final String message) {
		if (!condition) {
			throw new AssertionError(message);
		}
	}

	private static void server(final ClientGameTestContext context, final Consumer<ServerPlayer> action) {
		net.minecraft.client.server.IntegratedServer server = context.computeOnClient(Minecraft::getSingleplayerServer);
		java.util.concurrent.CompletableFuture<Void> done = server.submit(() -> action.accept(server.getPlayerList().getPlayers().getFirst()));
		context.waitFor(mc -> done.isDone(), 400);
		done.join();
	}

	private static void closeWorld(final ClientGameTestContext context) {
		net.minecraft.client.server.IntegratedServer previous = context.computeOnClient(Minecraft::getSingleplayerServer);
		context.runOnClient(mc -> {
			if (mc.level != null) {
				mc.level.disconnect(ClientLevel.DEFAULT_QUIT_MESSAGE);
				mc.disconnectWithSavingScreen();
			}
		});
		context.waitFor(mc -> mc.level == null && (previous == null || !previous.getRunningThread().isAlive()), 1200);
		context.setScreen(TitleScreen::new);
	}
}
