package life.shizune.mistinn.test;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import life.shizune.mistinn.domain.Domain;
import life.shizune.mistinn.elite.EliteService;
import life.shizune.mistinn.expedition.StationGround;
import life.shizune.mistinn.terra.GateSentry;
import life.shizune.mistinn.expedition.Expedition;
import life.shizune.mistinn.expedition.Grounds;
import life.shizune.mistinn.terra.CrystalDrake;
import life.shizune.mistinn.terra.CrystalLizard;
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
import net.minecraft.world.phys.AABB;
import life.shizune.mistinn.expedition.ExpeditionBuilds;

/**
 * 航天中轉站: opened at the tillers' fourth trust, built in steps while the party gathers, and come in by the rail's
 * terminus. It is stocked richer than the dam: more sentries and elites, and the launch key in the control room's
 * safe. A hunter walking from where the party comes in reaches the pad's way out, the control room and the lift shaft's
 * roof, and nowhere walks or falls off the mountain. Waves at both ways out. Pictures from along the way.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnTransitTest implements FabricClientGameTest {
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
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				ServerPlayer player = player(server);
				server.setDifficulty(Difficulty.NORMAL, true);
				BlockPos centre = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, player.blockPosition().offset(180, 0, 0));
				Domain domain = TerraService.settleAt(level, centre, 240);
				Settlements.Settlement built = Settlements.buildNow(level, domain);
				check(Settlements.light(level, built.hub(), player), "a homestead is woken");
				check(life.shizune.mistinn.terra.Commissions.expeditions(server).stream().noneMatch(c -> c.what().contains("station")),
					"the station is not offered to a homestead the tillers hardly trust yet");
				player.getAbilities().mayfly = true;
				player.getAbilities().flying = true;
				player.onUpdateAbilities();
				player.teleportTo(level, built.hub().getX() + 2.5, built.hub().getY() + 1.0, built.hub().getZ() + 0.5, Set.of(), 0.0F, 0.0F, true);
				check(Expedition.muster(player, Grounds.STATION) == Expedition.Result.MUSTERING, "a party sets out for the station");
				check(ExpeditionBuilds.building(Grounds.STATION), "and the station is built while it gathers");
			});
			boolean in = false;
			for (int i = 0; i < 120 && !in; i++) {
				context.waitTicks(20);
				in = world.getServer().computeOnServer(server -> player(server).level().dimension() == Grounds.STATION);
			}
			check(in, "the party gets to the station");
			context.waitTicks(20);
			check(context.computeOnClient(mc -> mc.getSituationalMusic().sound().value() == life.shizune.mistinn.registry.MistinnSounds.MUSIC_EXPEDITION_STATION),
				"the station has its own music");
			check(world.getServer().computeOnServer(server -> {
				ServerPlayer player = player(server);
				float here = life.shizune.mistinn.stamina.StaminaService.rate(player);
				return Math.abs(here - life.shizune.mistinn.stamina.StaminaService.REGEN * life.shizune.mistinn.gear.GearBurden.stamina(player)
					* StationGround.THIN_AIR) < 1.0E-4F;
			}), "the air is thin: breath comes back slower");
			check(context.computeOnClient(mc -> mc.level.environmentAttributes().getValue(net.minecraft.world.attribute.EnvironmentAttributes.AMBIENT_SOUNDS,
				mc.player.position()).loop().map(l -> l.value() == life.shizune.mistinn.registry.MistinnSounds.AMBIENT_STATION_LOOP).orElse(false)),
				"and the wind over the mountaintop");
			world.getServer().runOnServer(server -> {
				check(Expedition.ground(server, Grounds.STATION).built(), "built");
				ServerPlayer player = player(server);
				check(player.blockPosition().equals(StationGround.STARTS.getFirst()), "the party comes in by the terminus: " + player.blockPosition());
				player.setGameMode(GameType.CREATIVE);
				AABB all = AABB.of(new StationGround().bounds());
				ServerLevel station = server.getLevel(Grounds.STATION);
				List<CrystalLizard> lizards = station.getEntitiesOfClass(CrystalLizard.class, all);
				check(lizards.size() == StationGround.LIZARDS.size() + StationGround.GUARDS.size(), "the lizards lie in wait: " + lizards.size());
				check(lizards.stream().allMatch(l -> l.getMaxHealth() >= 23.0F && l.isPersistenceRequired()), "stronger than outside, and they stay");
				check(lizards.stream().filter(EliteService::isElite).count() == StationGround.GUARDS.size(), "the second pad's keepers are elites");
				check(station.getEntitiesOfClass(GateSentry.class, all).size() == StationGround.SENTRIES.size(), "three sentries keep their posts");
				check(station.getEntitiesOfClass(CrystalDrake.class, all).size() == StationGround.DRAKES.size(), "drakes keep the spire");
				List<BlockPos> containers = new java.util.ArrayList<>(StationGround.CRATES);
				containers.addAll(StationGround.WAGONS);
				containers.addAll(StationGround.LOCKERS);
				containers.add(StationGround.SAFE);
				for (BlockPos at : containers) {
					life.shizune.mistinn.expedition.Cache cache = station.getBlockEntity(at) == null ? null
						: station.getBlockEntity(at).getAttached(life.shizune.mistinn.expedition.Cache.CACHE);
					check(cache != null && !cache.entries().isEmpty() && cache.next() == 0, "something to be found (by searching) at " + at);
				}
				life.shizune.mistinn.expedition.Cache safe = station.getBlockEntity(StationGround.SAFE).getAttached(life.shizune.mistinn.expedition.Cache.CACHE);
				check(safe.entries().stream().anyMatch(e -> e.stack().is(life.shizune.mistinn.registry.MistinnItems.LAUNCH_KEY)), "the launch key is in the safe");
				// however much else a safe rolls, the relic goes in first
				List<net.minecraft.world.item.ItemStack> crowd = new java.util.ArrayList<>();
				for (String id : List.of("sky_gauge_part", "star_chart_plate", "lattice_cell", "shida_sky_lens")) {
					crowd.add(new net.minecraft.world.item.ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(life.shizune.mistinn.Mistinn.id(id))));
				}
				crowd.add(new net.minecraft.world.item.ItemStack(life.shizune.mistinn.registry.MistinnItems.LAUNCH_KEY));
				check(life.shizune.mistinn.expedition.Cache.pack(4, 4, crowd).entries().stream()
					.anyMatch(e -> e.stack().is(life.shizune.mistinn.registry.MistinnItems.LAUNCH_KEY)), "a crowded safe still holds its relic");
			});
			context.waitTicks(40);
			world.getServer().runOnServer(server -> {
				ServerLevel station = server.getLevel(Grounds.STATION);
				BoundingBox box = new StationGround().bounds();
				Walk walk = walk(station, StationGround.STARTS.getFirst(), box);
				check(walk.leak == null, "nowhere walks or falls off the mountain: " + walk.leak);
				check(walk.reached.contains(StationGround.PAD_EXIT.centre().asLong()), "the pad's way out is reached on foot");
				check(walk.reached.contains(StationGround.CONTROL.asLong()), "so is the control room");
				check(walk.reached.contains(StationGround.SAFE.south().asLong()), "and the safe in it");
				check(walk.reached.contains(StationGround.ROOF_EXIT.centre().asLong()), "and the shaft's roof, the other way out (" + walk.reached.size() + " places)");
			});
			// a wave at the pad: lizards come up out of the ground about it
			world.getServer().runOnServer(server -> player(server).teleportTo(server.getLevel(Grounds.STATION), StationGround.PADS.getFirst().getX() + 0.5,
				StationGround.PADS.getFirst().getY(), StationGround.PADS.getFirst().getZ() + 0.5, Set.of(), 0.0F, 0.0F, true));
			context.waitTicks(60);
			world.getServer().runOnServer(server -> {
				ServerLevel station = server.getLevel(Grounds.STATION);
				AABB about = new AABB(StationGround.PAD_EXIT.centre()).inflate(16.0);
				java.util.Set<java.util.UUID> there = new HashSet<>();
				station.getEntitiesOfClass(CrystalLizard.class, about).forEach(l -> there.add(l.getUUID()));
				int before = there.size();
				int sentries = station.getEntitiesOfClass(GateSentry.class, about).size();
				new StationGround().wave(station, StationGround.PAD_EXIT, 2, station.getRandom());
				List<CrystalLizard> after = station.getEntitiesOfClass(CrystalLizard.class, about);
				check(after.size() - before == 5, "the third wave at the pad is five lizards: " + before + " then " + after.size());
				check(station.getEntitiesOfClass(GateSentry.class, about).size() == sentries, "and no sentry walks in with them");
				new StationGround().wave(station, StationGround.PAD_EXIT, StationGround.SENTRY_WAVES.getFirst(), station.getRandom());
				check(station.getEntitiesOfClass(GateSentry.class, about).size() == sentries + 1, "but one does with the wave that has one");
				check(after.stream().noneMatch(l -> StationGround.PAD_EXIT.holds(l)), "none of them comes up in the way out itself");
				for (CrystalLizard lizard : after.stream().filter(l -> !there.contains(l.getUUID())).toList()) {
					net.minecraft.world.level.pathfinder.Path path = lizard.getNavigation().createPath(StationGround.PAD_EXIT.centre(), 1);
					check(path != null && path.canReach(), "a lizard at " + lizard.blockPosition() + " finds its way to the pad");
				}
				player(server).teleportTo(station, StationGround.ROOF_EXIT.centre().getX() + 0.5, StationGround.ROOF, StationGround.ROOF_EXIT.centre().getZ() + 0.5,
					Set.of(), 0.0F, 0.0F, true);
			});
			context.waitTicks(60);
			world.getServer().runOnServer(server -> {
				ServerLevel station = server.getLevel(Grounds.STATION);
				AABB about = new AABB(StationGround.ROOF_EXIT.centre()).inflate(24.0);
				int before = station.getEntitiesOfClass(CrystalDrake.class, about).size();
				new StationGround().wave(station, StationGround.ROOF_EXIT, 2, station.getRandom());
				check(station.getEntitiesOfClass(CrystalDrake.class, about).size() - before == 2, "on the roof the third wave is two drakes");
				for (net.minecraft.world.entity.Entity entity : station.getEntities((net.minecraft.world.entity.Entity) null, AABB.of(new StationGround().bounds()),
					e -> !(e instanceof ServerPlayer))) {
					entity.discard();
				}
			});

			// every cell a surge runs through is cable; a surge timed by another world's clock is let go
			world.getServer().runOnServer(server -> {
				ServerLevel station = server.getLevel(Grounds.STATION);
				for (List<BlockPos> line : StationGround.CABLES) {
					for (BlockPos at : line) {
						check(station.getBlockState(at).is(net.minecraft.world.level.block.Blocks.POLISHED_BLACKSTONE), "the line is laid at " + at);
					}
				}
				((StationGround) Expedition.layout(Grounds.STATION)).surgeNow(1, station.getGameTime() + 100_000L);
			});
			context.waitTicks(3);
			check(world.getServer().computeOnServer(server -> !((StationGround) Expedition.layout(Grounds.STATION)).surging()),
				"a surge from another world's clock is let go");
			// a surge: the line sparks first (harmless), then runs live, and whoever stands on it is struck and slowed
			BlockPos[] cell = new BlockPos[1];
			java.util.UUID[] onLine = new java.util.UUID[1];
			world.getServer().runOnServer(server -> {
				ServerLevel station = server.getLevel(Grounds.STATION);
				List<BlockPos> line = StationGround.CABLES.getFirst();
				cell[0] = line.get(line.size() / 3);
				ServerPlayer player = player(server);
				player.setGameMode(GameType.SURVIVAL);
				player.teleportTo(station, cell[0].getX() + 0.5, cell[0].getY() + 1.0, cell[0].getZ() + 0.5, Set.of(), 0.0F, 0.0F, true);
				player.setHealth(player.getMaxHealth());
				BlockPos other = line.get(line.size() / 3 + 4);
				CrystalLizard lizard = life.shizune.mistinn.registry.MistinnEntities.CRYSTAL_LIZARD.create(station, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
				lizard.snapTo(other.getX() + 0.5, other.getY() + 1.0, other.getZ() + 0.5, 0.0F, 0.0F);
				lizard.setNoAi(true);
				station.addFreshEntity(lizard);
				onLine[0] = lizard.getUUID();
			});
			context.waitTicks(20);
			world.getServer().runOnServer(server -> {
				ServerLevel station = server.getLevel(Grounds.STATION);
				((StationGround) Expedition.layout(Grounds.STATION)).surgeNow(0, station.getGameTime());
			});
			context.waitTicks(StationGround.SURGE_WARN - 10);
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				check(player.getHealth() == player.getMaxHealth(), "a line's warning crackles, but does nothing yet");
			});
			context.waitTicks(25);
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				check(player.getHealth() < player.getMaxHealth() && player.hasEffect(net.minecraft.world.effect.MobEffects.SLOWNESS),
					"then it runs live, and a hunter standing on it is struck and slowed: " + player.getHealth() + " at " + player.blockPosition());
				CrystalLizard lizard = (CrystalLizard) server.getLevel(Grounds.STATION).getEntity(onLine[0]);
				check(lizard != null && lizard.getHealth() < lizard.getMaxHealth(), "a lizard on the line is struck too");
				lizard.discard();
				player.setHealth(player.getMaxHealth());
				player.removeAllEffects();
				player.setGameMode(GameType.CREATIVE);
			});

			context.runOnClient(mc -> {
				if (!mc.gui.hud.isHidden()) {
					mc.gui.hud.toggle();
				}
			});
			look(context, world, new BlockPos(-6, 86, 104), new BlockPos(0, 90, 0), "station-terminus");
			look(context, world, new BlockPos(-30, 88, 60), new BlockPos(-30, 88, 0), "station-rail");
			look(context, world, new BlockPos(20, 90, 60), new BlockPos(36, 82, 44), "station-pad");
			look(context, world, new BlockPos(0, 84, 20), new BlockPos(0, 86, -20), "station-control-outside");
			look(context, world, new BlockPos(24, 89, -32), new BlockPos(32, 83, -44), "station-wreck");
			look(context, world, new BlockPos(22, 92, -8), new BlockPos(40, 81, 10), "station-cables");
			look(context, world, new BlockPos(6, 88, -10), new BlockPos(0, 88, -30), "station-control-room");
			look(context, world, new BlockPos(-20, 92, -40), new BlockPos(-41, 110, -71), "station-shaft");
			look(context, world, new BlockPos(-41, 99, -71), new BlockPos(-41, 95, -74), "station-shaft-inside");
			look(context, world, new BlockPos(-30, 132, -60), new BlockPos(0, 130, -100), "station-roof");
			look(context, world, new BlockPos(40, 120, 100), new BlockPos(0, 82, -30), "station-overview");
			context.runOnClient(mc -> {
				if (mc.gui.hud.isHidden()) {
					mc.gui.hud.toggle();
				}
			});
			// and out: held on the first pad for the whole count, the party is back at the homestead's hub
			Expedition.exitTicks = 120;
			try {
				world.getServer().runOnServer(server -> {
					BlockPos out = StationGround.PAD_EXIT.centre();
					player(server).teleportTo(server.getLevel(Grounds.STATION), out.getX() + 0.5, out.getY(), out.getZ() + 0.5, Set.of(), 0.0F, 0.0F, true);
				});
				context.waitTicks(Expedition.exitTicks + 60);
				world.getServer().runOnServer(server -> {
					ServerPlayer player = player(server);
					check(player.level() == server.overworld() && !player.hasAttached(Expedition.AWAY),
						"held on the pad, the party gets out and is home: " + player.level().dimension() + " " + player.blockPosition());
					player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
				});
			} finally {
				Expedition.exitTicks = 600;
			}
		}
	}

	/** Where a hunter's feet can be got to on foot (and swimming) from {@code start}; and the first place that falls off the world, if any. */
	private record Walk(Set<Long> reached, BlockPos leak) {
	}

	private static Walk walk(final ServerLevel level, final BlockPos start, final BoundingBox box) {
		Set<Long> reached = new HashSet<>();
		ArrayDeque<BlockPos> queue = new ArrayDeque<>();
		reached.add(start.asLong());
		queue.add(start);
		while (!queue.isEmpty()) {
			BlockPos at = queue.poll();
			boolean swimming = !level.getFluidState(at).isEmpty();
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
					if (!stand(level, down)) {
						return new Walk(reached, next);
					}
					to = down;
				}
				if (to != null) {
					if (!box.isInside(to)) {
						return new Walk(reached, to);
					}
					if (reached.add(to.asLong())) {
						queue.add(to);
					}
				}
			}
			if (swimming && stand(level, at.above()) && reached.add(at.above().asLong())) {
				queue.add(at.above());
			}
		}
		return new Walk(reached, null);
	}

	private static boolean clear(final ServerLevel level, final BlockPos at) {
		return level.getBlockState(at).getCollisionShape(level, at).isEmpty();
	}

	/** Whether a hunter's feet can be here: room for them, and ground under them (or water about them). */
	private static boolean stand(final ServerLevel level, final BlockPos at) {
		return clear(level, at) && clear(level, at.above())
			&& (!clear(level, at.below()) || !level.getFluidState(at).isEmpty() || !level.getFluidState(at.below()).isEmpty());
	}

	private static void look(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos from, final BlockPos at, final String name) {
		world.getServer().runOnServer(server -> {
			double dx = at.getX() - from.getX();
			double dz = at.getZ() - from.getZ();
			double dy = at.getY() + 0.5 - (from.getY() + 1.62);
			float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
			float pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz)));
			ServerPlayer player = player(server);
			player.setGameMode(net.minecraft.world.level.GameType.SPECTATOR);
			player.teleportTo(server.getLevel(Grounds.STATION), from.getX() + 0.5, from.getY(), from.getZ() + 0.5, Set.of(), yaw, pitch, true);
		});
		context.waitTicks(60);
		world.getConnection().waitForChunksRender();
		context.takeScreenshot(TestScreenshotOptions.of(name).disableCounterPrefix().withDestinationDir(java.nio.file.Path.of("station")));
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError("failed: " + what);
		}
		System.out.println("[mistinn station] ok: " + what);
	}
}
