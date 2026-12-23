package life.shizune.mistinn.test;

import com.mojang.datafixers.util.Pair;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import life.shizune.mistinn.faction.Bands;
import life.shizune.mistinn.faction.Clashes;
import life.shizune.mistinn.faction.Faction;
import life.shizune.mistinn.faction.Hold;
import life.shizune.mistinn.faction.Territory;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.StructureTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.ServerLevelData;
import net.minecraft.world.phys.Vec3;

/**
 * The bands on the land as it is, not on a flat floor: in a forest, on a mountain, by a river and at a village, a band comes when
 * asked, walks toward where it is bound without drowning or standing stuck, and two sent at each other meet and settle it (at
 * the village, only if there is room for it outside the houses).
 */
public final class MistinnBandsWildTest implements FabricClientGameTest {
	private static final long SEED = 3412L;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		context.runOnClient(mc -> mc.options.inactivityFpsLimit().set(net.minecraft.client.InactivityFpsLimit.MINIMIZED));
		try (TestSingleplayerContext world = context.worldBuilder().setUseConsistentSettings(false).adjustSettings(s -> s.setSeed(String.valueOf(SEED))).create()) {
			world.getConnection().waitForChunksRender();
			TestServerContext server = world.getServer();
			server.runCommand("difficulty normal");
			server.runCommand("gamerule advance_time false");
			server.runCommand("gamerule advance_weather false");
			server.runCommand("time set noon");
			server.runCommand("gamemode creative @a");
			server.runOnServer(s -> {
				((ServerLevelData) s.overworld().getLevelData()).setGameTime(Bands.QUIET_DAY + 1L);
				s.overworld().getGameRules().set(GameRules.SPAWN_MOBS, true, s);
			});
			Map<String, BlockPos> places = server.computeOnServer(MistinnBandsWildTest::places);
			System.out.println("[mistinn wild] places: " + places);
			for (Map.Entry<String, BlockPos> place : places.entrySet()) {
				trial(context, server, place.getKey(), place.getValue());
			}
		}
	}

	private static Map<String, BlockPos> places(final MinecraftServer server) {
		ServerLevel level = server.overworld();
		BlockPos from = player(server).blockPosition();
		Map<String, BlockPos> places = new java.util.LinkedHashMap<>();
		put(places, "forest", level, BiomeTags.IS_FOREST, from);
		put(places, "mountain", level, BiomeTags.IS_MOUNTAIN, from);
		put(places, "river", level, BiomeTags.IS_RIVER, from);
		BlockPos village = level.findNearestMapStructure(StructureTags.VILLAGE, from, 100, false);
		if (village != null) {
			places.put("village", village);
		}
		return places;
	}

	private static void put(final Map<String, BlockPos> places, final String name, final ServerLevel level, final TagKey<Biome> tag, final BlockPos from) {
		Pair<BlockPos, Holder<Biome>> found = level.findClosestBiome3d(biome -> biome.is(tag), from, 3200, 32, 64);
		if (found != null) {
			places.put(name, found.getFirst());
		}
	}

	private static void trial(final ClientGameTestContext context, final TestServerContext server, final String name, final BlockPos place) {
		server.runOnServer(s -> {
			people(s).forEach(Mob::discard);
			Bands.forget();
			ServerPlayer player = player(s);
			player.getAbilities().flying = true;
			player.onUpdateAbilities();
			player.teleportTo(s.overworld(), place.getX() + 0.5, 220.0, place.getZ() + 0.5, Set.of(), 0.0F, 60.0F, true);
		});
		context.waitTicks(120);
		server.runOnServer(s -> {
			ServerLevel level = s.overworld();
			ServerPlayer player = player(s);
			int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, place.getX(), place.getZ());
			player.teleportTo(level, place.getX() + 0.5, y + 14.0, place.getZ() + 0.5, Set.of(), 0.0F, 50.0F, true);
			for (int dx = -2; dx <= 2; dx++) {
				for (int dz = -2; dz <= 2; dz++) {
					Territory.set(level, new Hold(Hold.square(player.getX()) + dx, Hold.square(player.getZ()) + dz, Optional.of(Faction.STATION), Optional.of(Faction.STATION), 3));
				}
			}
		});
		context.waitTicks(60);
		// ── a band comes when asked ───────────────────────────────
		int came = server.computeOnServer(s -> {
			int n = 0;
			for (int i = 0; i < 6; i++) {
				people(s).forEach(Mob::discard);
				Bands.forget();
				n += Bands.wander(s.overworld(), player(s), 1.0F) ? 1 : 0;
			}
			return n;
		});
		// ── and walks to where it is bound ────────────────────────
		Map<Integer, Vec3> began = server.computeOnServer(s -> {
			Map<Integer, Vec3> at = new HashMap<>();
			people(s).forEach(mob -> at.put(mob.getId(), mob.position()));
			return at;
		});
		context.waitTicks(100);
		Vec3 stood = server.computeOnServer(s -> player(s).position());
		server.runOnServer(MistinnBandsWildTest::watch);
		context.waitTicks(20);
		photo(context, name + "_walk");
		// back where they are bound for, so that being watched does not change where they go
		server.runOnServer(s -> player(s).teleportTo(s.overworld(), stood.x, stood.y, stood.z, Set.of(), 0.0F, 50.0F, true));
		context.waitTicks(480);
		String walked = server.computeOnServer(s -> {
			ServerPlayer player = player(s);
			List<Mob> people = people(s);
			int wet = 0;
			int stuck = 0;
			double nearest = 999.0;
			double first = 999.0;
			for (Mob mob : people) {
				Vec3 was = began.get(mob.getId());
				wet += mob.isInWater() ? 1 : 0;
				stuck += was != null && was.distanceTo(mob.position()) < 3.0 ? 1 : 0;
				nearest = Math.min(nearest, Math.hypot(mob.getX() - player.getX(), mob.getZ() - player.getZ()));
				if (was != null) {
					first = Math.min(first, Math.hypot(was.x - player.getX(), was.z - player.getZ()));
				}
			}
			check(!began.isEmpty() && people.size() >= began.size(), name + ": nobody is lost on the way");
			check(wet == 0 && stuck == 0, name + ": none stands in water or has not moved (" + wet + " wet, " + stuck + " still)");
			// they wander as well as march, so it is the walking that is asked for, not the arriving
			double gone = people.stream().filter(mob -> began.containsKey(mob.getId())).mapToDouble(mob -> began.get(mob.getId()).distanceTo(mob.position())).average().orElse(0.0);
			check(gone > 8.0, name + ": they have walked, " + (int) gone + " blocks each on average (from " + (int) first + " to " + (int) nearest + " off)");
			return began.size() + " set down " + (int) first + " off, " + people.size() + " alive after 600 ticks, nearest " + (int) nearest + " off, " + wet + " in water, " + stuck + " not moved";
		});
		// ── and two sent at each other settle it ──────────────────
		boolean met = server.computeOnServer(s -> {
			people(s).forEach(Mob::discard);
			Bands.forget();
			ServerPlayer player = player(s);
			Hold hold = new Hold(Hold.square(player.getX()), Hold.square(player.getZ()), Optional.of(Faction.ILLAGER), Optional.of(Faction.ILLAGER), 2);
			Territory.set(s.overworld(), hold);
			for (int i = 0; i < 6; i++) {
				if (Clashes.clash(s.overworld(), Faction.BANDIT, hold, player)) {
					return true;
				}
			}
			return false;
		});
		int ticks = 0;
		String fought = "no room for a fight";
		if (met) {
			while (ticks < 2600 && server.computeOnServer(s -> Bands.count(Faction.BANDIT) > 0 && Bands.count(Faction.ILLAGER) > 0)) {
				context.waitTicks(20);
				ticks += 20;
				if (ticks == 160) {
					server.runOnServer(MistinnBandsWildTest::watch);
				}
				if (ticks == 200) {
					photo(context, name + "_clash");
				}
			}
			int took = ticks;
			fought = server.computeOnServer(s -> {
				List<Mob> left = people(s);
				long wet = left.stream().filter(Mob::isInWater).count();
				return (took >= 2600 ? "NOT SETTLED" : "settled") + " after " + took + " ticks, " + left.size() + " left (" + Bands.count(Faction.BANDIT) + " bandit bands, "
					+ Bands.count(Faction.ILLAGER) + " illager), " + wet + " in water";
			});
		}
		check(came >= 4, name + ": a band comes when asked, " + came + " times of 6");
		// in a village neither the bandits nor the 窳民 are set down among the houses, so there may be no room for their fight there
		check(met ? ticks < 2600 : name.equals("village"), name + ": two bands sent at each other meet and settle it, in " + ticks + " ticks");
		System.out.println("[mistinn wild] " + name + " at " + place.toShortString() + ": came " + came + "/6; " + walked + "; fight: " + fought);
	}

	/** Puts the hunter a little off and above the bands, looking at them. */
	private static void watch(final MinecraftServer server) {
		List<Mob> people = people(server);
		if (people.isEmpty()) {
			return;
		}
		double x = people.stream().mapToDouble(Mob::getX).average().orElseThrow();
		double y = people.stream().mapToDouble(Mob::getY).max().orElseThrow();
		double z = people.stream().mapToDouble(Mob::getZ).average().orElseThrow();
		player(server).teleportTo(server.overworld(), x - 11.0, y + 7.0, z, Set.of(), -90.0F, 30.0F, true);
	}

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError("failed: " + what);
		}
		System.out.println("[mistinn wild] ok: " + what);
	}

	private static List<Mob> people(final MinecraftServer server) {
		List<Mob> people = new ArrayList<>();
		server.overworld().getAllEntities().forEach(entity -> {
			if (entity instanceof Mob mob && mob.isAlive() && mob.entityTags().contains(Bands.MARK)) {
				people.add(mob);
			}
		});
		return people;
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void photo(final ClientGameTestContext context, final String name) {
		context.takeScreenshot(TestScreenshotOptions.of("wild_" + name).disableCounterPrefix().withDestinationDir(Path.of("photos", "wild")));
	}
}
