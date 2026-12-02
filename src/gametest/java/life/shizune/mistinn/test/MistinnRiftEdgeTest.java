package life.shizune.mistinn.test;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;
import life.shizune.mistinn.domain.Domain;
import life.shizune.mistinn.elite.EliteService;
import life.shizune.mistinn.expedition.Expedition;
import life.shizune.mistinn.expedition.Grounds;
import life.shizune.mistinn.expedition.Layout;
import life.shizune.mistinn.expedition.RiftEdgeGround;
import life.shizune.mistinn.rift.RiftHerald;
import life.shizune.mistinn.rift.RiftHound;
import life.shizune.mistinn.rift.RiftWalker;
import life.shizune.mistinn.terra.Settlements;
import life.shizune.mistinn.terra.TerraService;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import life.shizune.mistinn.expedition.ExpeditionBuilds;

/**
 * 史大裂隙邊緣: built in steps while the party gathers, and come in at the foundation's south end. A hunter walking from
 * there reaches the ring walk's way out, the hub by the east way without a single jump, the observatory's deck with its
 * way out, and the safe by the lens; the west way's last bridge is broken a block wide, and that is the only place
 * anything walks off into the void (it is jumped). Pictures from along the way. Held on the ring walk, the party is home.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnRiftEdgeTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("gamemode survival @a");
			world.getServer().runCommand("gamerule spawn_mobs false");
			world.getServer().runCommand("gamerule advance_time false");
			world.getServer().runCommand("time set 6000");
			context.waitTicks(20);
			long[] began = new long[1];
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				ServerPlayer player = player(server);
				server.setDifficulty(Difficulty.NORMAL, true);
				BlockPos centre = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, player.blockPosition().offset(180, 0, 0));
				Domain domain = TerraService.settleAt(level, centre, 240);
				Settlements.Settlement built = Settlements.buildNow(level, domain);
				check(Settlements.light(level, built.hub(), player), "a homestead is woken");
				player.getAbilities().mayfly = true;
				player.getAbilities().flying = true;
				player.onUpdateAbilities();
				player.teleportTo(level, built.hub().getX() + 2.5, built.hub().getY() + 1.0, built.hub().getZ() + 0.5, Set.of(), 0.0F, 0.0F, true);
				check(Expedition.muster(player, Grounds.RIFT_EDGE) == Expedition.Result.MUSTERING, "a party sets out for the rift's edge");
				check(ExpeditionBuilds.building(Grounds.RIFT_EDGE), "and it is built while the party gathers");
				began[0] = level.getGameTime();
			});
			boolean in = false;
			for (int i = 0; i < 120 && !in; i++) {
				context.waitTicks(20);
				in = world.getServer().computeOnServer(server -> player(server).level().dimension() == Grounds.RIFT_EDGE);
			}
			check(in, "the party gets to the rift's edge");
			context.waitTicks(20);
			check(context.computeOnClient(mc -> mc.getSituationalMusic().sound().value() == life.shizune.mistinn.registry.MistinnSounds.MUSIC_RIFT_SCAR),
				"out on the rift's edge, the scar's lament plays");
			world.getServer().runOnServer(server -> {
				long took = server.overworld().getGameTime() - began[0];
				check(Expedition.ground(server, Grounds.RIFT_EDGE).built(), "built, in " + took + " ticks from setting out (the count is "
					+ Expedition.musterTicks + ")");
				ServerPlayer player = player(server);
				check(player.blockPosition().equals(RiftEdgeGround.STARTS.getFirst()), "the party comes in at the foundation: " + player.blockPosition());
				player.setGameMode(GameType.CREATIVE);
				ServerLevel edge = server.getLevel(Grounds.RIFT_EDGE);
				net.minecraft.world.phys.AABB all = net.minecraft.world.phys.AABB.of(new RiftEdgeGround().bounds());
				java.util.List<RiftWalker> walkers = edge.getEntitiesOfClass(RiftWalker.class, all);
				check(walkers.size() == RiftEdgeGround.WALKERS.size(), "rift walkers stand about the islands: " + walkers.size());
				check(walkers.stream().allMatch(w -> w.isPersistenceRequired()), "and they stay");
				check(edge.getEntitiesOfClass(RiftHound.class, all).size() == RiftEdgeGround.HOUNDS.size(), "two packs of hounds");
				java.util.List<RiftHerald> heralds = edge.getEntitiesOfClass(RiftHerald.class, all);
				check(heralds.size() == 1 && EliteService.isElite(heralds.getFirst()), "an elite herald keeps the observatory");
				java.util.List<BlockPos> containers = new java.util.ArrayList<>(RiftEdgeGround.CRATES);
				containers.addAll(RiftEdgeGround.LOCKERS);
				containers.add(RiftEdgeGround.SAFE);
				for (BlockPos at : containers) {
					life.shizune.mistinn.expedition.Cache cache = edge.getBlockEntity(at) == null ? null
						: edge.getBlockEntity(at).getAttached(life.shizune.mistinn.expedition.Cache.CACHE);
					check(cache != null && !cache.entries().isEmpty() && cache.next() == 0, "something to be found (by searching) at " + at);
				}
				life.shizune.mistinn.expedition.Cache safe = edge.getBlockEntity(RiftEdgeGround.SAFE).getAttached(life.shizune.mistinn.expedition.Cache.CACHE);
				check(safe.entries().stream().anyMatch(e -> e.stack().is(life.shizune.mistinn.registry.MistinnItems.SHIDA_NOTEBOOK)),
					"Shi-da's notebook is in the safe by the lens");
				for (net.minecraft.world.entity.Entity entity : edge.getEntities((net.minecraft.world.entity.Entity) null, all,
					e -> !(e instanceof ServerPlayer))) {
					entity.discard();
				}
			});
			context.waitTicks(40);
			world.getServer().runOnServer(server -> {
				ServerLevel edge = server.getLevel(Grounds.RIFT_EDGE);
				BoundingBox box = new RiftEdgeGround().bounds();
				Walk steady = walk(edge, RiftEdgeGround.STARTS.getFirst(), box, false);
				check(steady.reached.contains(RiftEdgeGround.RING_EXIT.centre().asLong()), "the ring walk's way out is reached on foot");
				check(steady.reached.contains(RiftEdgeGround.HUB.feet().asLong()), "the hub, by the east way, without a jump");
				check(steady.reached.contains(RiftEdgeGround.DECK_EXIT.centre().asLong()), "the observatory's deck and its way out, up the long stair");
				check(steady.reached.contains(RiftEdgeGround.SAFE.south().asLong()), "and the safe by the lens (" + steady.reached.size() + " places)");
				check(steady.leak != null && steady.leak.getZ() == RiftEdgeGround.GAP_Z,
					"walking without jumping, the only way off into the void is the broken bridge's gap: " + steady.leak);
				Walk jumping = walk(edge, RiftEdgeGround.STARTS.getFirst(), box, true);
				check(jumping.leak == null, "jumping it, nowhere walks or falls off into the void: " + jumping.leak);
				check(jumping.reached.contains(RiftEdgeGround.WEST_HIGH.feet().asLong()), "and the west way is walked too");
			});

			// waves: at the ring walk walkers climb up, and hounds from the third; on the deck hounds, and a herald on the fourth
			wave(context, world, RiftEdgeGround.RING_EXIT, 2, 5, 2, 0);
			wave(context, world, RiftEdgeGround.DECK_EXIT, RiftEdgeGround.HERALD_WAVE, 0, 3, 1);

			// the first hunter (playing) to set foot on the observatory brings the rift's child down out of the tear
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				player.setGameMode(GameType.SURVIVAL);
				player.getAbilities().invulnerable = true;
				player.onUpdateAbilities();
				BlockPos deck = RiftEdgeGround.OBSERVATORY.feet().offset(4, 0, 4);
				player.teleportTo(server.getLevel(Grounds.RIFT_EDGE), deck.getX() + 0.5, deck.getY(), deck.getZ() + 0.5, Set.of(), 0.0F, 0.0F, true);
			});
			context.waitTicks(40);
			world.getServer().runOnServer(server -> {
				ServerLevel edge = server.getLevel(Grounds.RIFT_EDGE);
				java.util.List<life.shizune.mistinn.rift.RiftChild> come = edge.getEntitiesOfClass(life.shizune.mistinn.rift.RiftChild.class,
					net.minecraft.world.phys.AABB.of(new RiftEdgeGround().bounds()));
				check(come.size() == 1, "setting foot on the observatory brings the rift's child down out of the tear: " + come.size());
			});
			context.waitTicks(10);
			check(context.computeOnClient(mc -> mc.getSituationalMusic().sound().value() == life.shizune.mistinn.registry.MistinnSounds.MUSIC_RIFT),
				"and with it near, the rift's own music");
			world.getServer().runOnServer(server -> {
				ServerLevel edge = server.getLevel(Grounds.RIFT_EDGE);
				java.util.List<life.shizune.mistinn.rift.RiftChild> come = edge.getEntitiesOfClass(life.shizune.mistinn.rift.RiftChild.class,
					net.minecraft.world.phys.AABB.of(new RiftEdgeGround().bounds()));
				check(RiftEdgeGround.childCome(edge), "once, until the ground is stocked again (kept with the ground)");
				// all round the way it drifts, it has room both where it hangs and where it sinks spent, on the deck within reach
				life.shizune.mistinn.rift.RiftChild child = come.getFirst();
				java.util.List<Integer> blocked = new java.util.ArrayList<>();
				net.minecraft.world.phys.Vec3 middle = net.minecraft.world.phys.Vec3.atBottomCenterOf(RiftEdgeGround.OBSERVATORY.feet());
				for (int degrees = 0; degrees < 360; degrees += 5) {
					double angle = Math.toRadians(degrees);
					double x = middle.x + Math.cos(angle) * life.shizune.mistinn.rift.RiftChild.DRIFT;
					double z = middle.z + Math.sin(angle) * life.shizune.mistinn.rift.RiftChild.DRIFT;
					for (double y : new double[] {middle.y + 0.5, middle.y + life.shizune.mistinn.rift.RiftChild.HANG}) {
						if (!edge.noCollision(child, child.getType().getDimensions().makeBoundingBox(x, y, z))) {
							blocked.add(degrees);
						}
					}
				}
				check(blocked.isEmpty(), "it has room all round its drift, hanging and spent: blocked at " + blocked);
				come.forEach(c -> c.discard());
				ServerPlayer player = player(server);
				player.getAbilities().invulnerable = false;
				player.setGameMode(GameType.CREATIVE);
			});

			// in photo mode (shaders in the run) the pictures are taken large, for the README
			boolean photos = net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("iris");
			context.runOnClient(mc -> {
				if (!mc.gui.hud.isHidden()) {
					mc.gui.hud.toggle();
				}
				if (photos) {
					mc.getWindow().setWindowed(1920, 1080);
				}
			});
			look(context, world, new BlockPos(0, 66, 66), new BlockPos(0, 76, 10), "rift-edge-start");
			look(context, world, new BlockPos(24, 70, 52), new BlockPos(15, 61, 44), "rift-edge-ring");
			look(context, world, new BlockPos(-22, 74, 30), new BlockPos(-36, 68, 2), "rift-edge-west");
			look(context, world, new BlockPos(-20, 82, -14), new BlockPos(-6, 77, -27), "rift-edge-gap");
			look(context, world, new BlockPos(14, 84, -30), new BlockPos(0, 95, -76), "rift-edge-stair");
			look(context, world, new BlockPos(10, 100, -70), new BlockPos(0, 104, -84), "rift-edge-lens");
			look(context, world, new BlockPos(0, 100, -100), new BlockPos(0, 150, -70), "rift-edge-tear");
			look(context, world, new BlockPos(60, 120, 70), new BlockPos(0, 75, -20), "rift-edge-overview");
			context.runOnClient(mc -> {
				if (mc.gui.hud.isHidden()) {
					mc.gui.hud.toggle();
				}
				if (photos) {
					mc.getWindow().setWindowed(854, 480);
				}
			});

			// and out: held on the ring walk for the whole count, the party is back at the homestead's hub
			Expedition.exitTicks = 120;
			try {
				world.getServer().runOnServer(server -> {
					ServerPlayer player = player(server);
					player.setGameMode(GameType.CREATIVE);
					BlockPos out = RiftEdgeGround.RING_EXIT.centre();
					player.teleportTo(server.getLevel(Grounds.RIFT_EDGE), out.getX() + 0.5, out.getY(), out.getZ() + 0.5, Set.of(), 0.0F, 0.0F, true);
				});
				context.waitTicks(Expedition.exitTicks + 60);
				world.getServer().runOnServer(server -> {
					ServerPlayer player = player(server);
					check(player.level() == server.overworld() && !player.hasAttached(Expedition.AWAY),
						"held on the ring walk, the party gets out and is home: " + player.level().dimension() + " " + player.blockPosition());
					player.setGameMode(GameType.SURVIVAL);
				});
			} finally {
				Expedition.exitTicks = 600;
			}
		}
	}

	/**
	 * One wave at a way out, with the hunter standing in it: so many walkers, hounds and heralds come, none in the way out
	 * itself, and every one of them finds its way to it.
	 */
	private static void wave(final ClientGameTestContext context, final TestSingleplayerContext world, final Layout.Exit exit, final int wave,
		final int walkers, final int hounds, final int heralds) {
		world.getServer().runOnServer(server -> {
			ServerPlayer player = player(server);
			player.setGameMode(GameType.CREATIVE);
			player.teleportTo(server.getLevel(Grounds.RIFT_EDGE), exit.centre().getX() + 0.5, exit.centre().getY(), exit.centre().getZ() + 0.5, Set.of(),
				0.0F, 0.0F, true);
		});
		context.waitTicks(40);
		world.getServer().runOnServer(server -> {
			ServerLevel edge = server.getLevel(Grounds.RIFT_EDGE);
			net.minecraft.world.phys.AABB about = new net.minecraft.world.phys.AABB(exit.centre()).inflate(18.0);
			java.util.Set<java.util.UUID> there = new HashSet<>();
			edge.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, about).forEach(m -> there.add(m.getUUID()));
			new RiftEdgeGround().wave(edge, exit, wave, edge.getRandom());
			java.util.List<net.minecraft.world.entity.Mob> came = edge.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, about,
				m -> !there.contains(m.getUUID()));
			long w = came.stream().filter(m -> m instanceof RiftWalker).count();
			long h = came.stream().filter(m -> m instanceof RiftHound).count();
			long r = came.stream().filter(m -> m instanceof RiftHerald).count();
			check(w == walkers && h == hounds && r == heralds, "wave " + (wave + 1) + " at " + exit.centre() + ": " + w + " walkers, " + h + " hounds, "
				+ r + " heralds");
			check(came.stream().noneMatch(exit::holds), "none of them comes up in the way out itself");
			for (net.minecraft.world.entity.Mob mob : came) {
				net.minecraft.world.level.pathfinder.Path path = mob.getNavigation().createPath(exit.centre(), 1);
				check(path != null && path.canReach(), "one at " + mob.blockPosition() + " finds its way to the way out");
				mob.discard();
			}
		});
	}

	/** Where a hunter's feet can be got to on foot from {@code start}; and the first place that falls off the world, if any. */
	private record Walk(Set<Long> reached, BlockPos leak) {
	}

	/** On foot from {@code start}; with {@code jumps}, a gap one block wide with ground at the same height beyond is jumped. */
	private static Walk walk(final ServerLevel level, final BlockPos start, final BoundingBox box, final boolean jumps) {
		Set<Long> reached = new HashSet<>();
		ArrayDeque<BlockPos> queue = new ArrayDeque<>();
		reached.add(start.asLong());
		queue.add(start);
		BlockPos leak = null;
		while (!queue.isEmpty()) {
			BlockPos at = queue.poll();
			for (Direction way : Direction.Plane.HORIZONTAL) {
				BlockPos next = at.relative(way);
				BlockPos to = null;
				if (stand(level, next)) {
					to = next;
				} else if (stand(level, next.above()) && clear(level, at.above(2))) {
					to = next.above();
				} else if (clear(level, next) && clear(level, next.above())) {
					// off an edge: down until something holds them up
					BlockPos down = next;
					while (down.getY() > box.minY() && !stand(level, down)) {
						down = down.below();
					}
					if (stand(level, down)) {
						to = down;
					} else if (jumps && stand(level, next.relative(way))) {
						to = next.relative(way);
					} else if (leak == null) {
						leak = next;
						continue;
					} else {
						continue;
					}
				}
				if (to != null && box.isInside(to) && reached.add(to.asLong())) {
					queue.add(to);
				}
			}
		}
		return new Walk(reached, leak);
	}

	/** Whether a hunter's body passes here: nothing in the way, or only something as thin as a carpet. */
	private static boolean clear(final ServerLevel level, final BlockPos at) {
		net.minecraft.world.phys.shapes.VoxelShape shape = level.getBlockState(at).getCollisionShape(level, at);
		return shape.isEmpty() || shape.max(Direction.Axis.Y) <= 0.2;
	}

	/** Whether a hunter's feet can be here: room for them, and ground under them. */
	private static boolean stand(final ServerLevel level, final BlockPos at) {
		return clear(level, at) && clear(level, at.above()) && !clear(level, at.below());
	}

	private static void look(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos from, final BlockPos at, final String name) {
		world.getServer().runOnServer(server -> {
			double dx = at.getX() - from.getX();
			double dz = at.getZ() - from.getZ();
			double dy = at.getY() + 0.5 - (from.getY() + 1.62);
			float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
			float pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz)));
			ServerPlayer player = player(server);
			player.setGameMode(GameType.SPECTATOR);
			player.teleportTo(server.getLevel(Grounds.RIFT_EDGE), from.getX() + 0.5, from.getY(), from.getZ() + 0.5, Set.of(), yaw, pitch, true);
		});
		context.waitTicks(60);
		world.getConnection().waitForChunksRender();
		context.takeScreenshot(TestScreenshotOptions.of(name).disableCounterPrefix().withDestinationDir(java.nio.file.Path.of("rift_edge")));
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError("failed: " + what);
		}
		System.out.println("[mistinn rift edge] ok: " + what);
	}
}
