package life.shizune.mistinn.test;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import life.shizune.mistinn.client.worldmap.ExploredMapScreen;
import life.shizune.mistinn.faction.Bands;
import life.shizune.mistinn.faction.Clashes;
import life.shizune.mistinn.faction.Faction;
import life.shizune.mistinn.faction.Hold;
import life.shizune.mistinn.faction.Territory;
import life.shizune.mistinn.story.WorldMode;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.ServerLevelData;

/**
 * 地盤: the land round a hunter is learnt and divided; the factions move on each other by themselves and none takes it all; two bands fight
 * for a square and the one left standing has it; a band that stays on nobody's ground claims it, and one wiped out on its own loses it.
 */
public final class MistinnTerritoryTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		// left alone for a minute the game slows itself down
		context.runOnClient(mc -> mc.options.inactivityFpsLimit().set(net.minecraft.client.InactivityFpsLimit.MINIMIZED));
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			TestServerContext server = world.getServer();
			server.runCommand("difficulty normal");
			server.runCommand("gamerule advance_time false");
			server.runCommand("time set noon");
			server.runCommand("gamemode creative @a");
			context.waitTicks(40);
			server.runOnServer(MistinnTerritoryTest::learnt);
			server.runOnServer(MistinnTerritoryTest::rounds);
			map(context, server);
			fight(context, server);
			claim(context, server);
			lost(context, server);
			sighted(context, server);
			wander(context, server);
			// from here on the world is a day old, and things spawn in it
			sides(context, server);
			beaten(context, server);
			thanked(context, server);
		}
		WorldMode.choose(WorldMode.DUEL);
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			context.waitTicks(60);
			check(world.getServer().computeOnServer(s -> !Territory.runs(s) && Territory.all(s.overworld()).isEmpty()), "a world of practice has no factions in it");
		} finally {
			WorldMode.choose(null);
		}
	}

	private static void learnt(final MinecraftServer server) {
		ServerLevel level = server.overworld();
		check(Territory.all(level).size() >= 25, "the squares round a hunter are known: " + Territory.all(level).size());
		BlockPos spawn = level.getRespawnData().pos();
		Hold home = Territory.at(level, spawn.getX(), spawn.getZ());
		check(home != null && home.heldBy(Faction.STATION), "the station holds where hunters wake: " + home);
	}

	/** Two hundred rounds over a wide land, with nobody there to see. */
	private static void rounds(final MinecraftServer server) {
		ServerLevel level = server.overworld();
		RandomSource random = RandomSource.create(3412L);
		for (int x = 40; x < 52; x++) {
			for (int z = 40; z < 52; z++) {
				int roll = random.nextInt(8);
				Optional<Faction> whose = roll < 5 ? Optional.of(Faction.values()[roll]) : Optional.empty();
				Territory.set(level, new Hold(x, z, whose, whose, whose.isPresent() ? 2 : 0));
			}
		}
		Map<Long, Hold> before = Territory.all(level);
		for (int i = 0; i < 200; i++) {
			Territory.round(level);
		}
		Map<Long, Hold> after = Territory.all(level);
		Map<Faction, Integer> count = new HashMap<>();
		after.values().forEach(hold -> hold.owner().ifPresent(whose -> count.merge(whose, 1, Integer::sum)));
		long moved = after.values().stream().filter(hold -> !hold.owner().equals(before.get(hold.key()).owner())).count();
		check(moved > 20, "left to themselves the factions take ground: " + moved + " squares changed hands, " + count);
		check(count.size() == 5 && count.values().stream().allMatch(n -> n < after.size() * 0.6), "and none is wiped out or takes it all");
		check(after.values().stream().allMatch(hold -> hold.strength() >= 0 && hold.strength() <= Hold.FIRMEST && hold.owner().isPresent() == hold.strength() > 0),
			"every square held is held by someone, and only those");
	}

	private static void map(final ClientGameTestContext context, final TestServerContext server) {
		server.runOnServer(s -> {
			ServerPlayer player = player(s);
			int x = Hold.square(player.getX());
			int z = Hold.square(player.getZ());
			for (int i = 0; i < 25; i++) {
				Faction whose = Faction.values()[i / 2 % 5];
				Territory.set(s.overworld(), new Hold(x - 2 + i % 5, z - 2 + i / 5, Optional.of(whose), i % 7 == 6 ? Optional.empty() : Optional.of(whose), i % 7 == 6 ? 0 : 3));
			}
		});
		context.waitTicks(60);
		check(context.computeOnClient(mc -> mc.level.getAttached(Territory.VIEW) != null), "the land's holders reach the hunter's map");
		context.runOnClient(mc -> mc.gui.setScreen(new ExploredMapScreen()));
		context.waitForScreen(ExploredMapScreen.class);
		context.waitTicks(20);
		photo(context, "map");
		context.runOnClient(mc -> mc.gui.setScreen(null));
	}

	private static void fight(final ClientGameTestContext context, final TestServerContext server) {
		Hold fought = server.computeOnServer(s -> {
			Bands.forget();
			ServerPlayer player = player(s);
			Hold hold = here(s, Faction.ILLAGER, 2);
			check(Clashes.clash(s.overworld(), Faction.BANDIT, hold, player), "two bands march on a place before a hunter");
			check(Bands.count(Faction.BANDIT) == 1 && Bands.count(Faction.ILLAGER) == 1, "one of each");
			List<Mob> near = people(s);
			double x = near.stream().mapToDouble(Mob::getX).average().orElseThrow();
			double z = near.stream().mapToDouble(Mob::getZ).average().orElseThrow();
			player.teleportTo(s.overworld(), x - 9.0, player.getY() + 4.0, z, Set.of(), -90.0F, 20.0F, true);
			player.getAbilities().flying = true;
			player.onUpdateAbilities();
			return hold;
		});
		context.waitTicks(100);
		photo(context, "march");
		int ticks = 0;
		while (ticks < 2500 && server.computeOnServer(s -> Bands.count(Faction.BANDIT) > 0 && Bands.count(Faction.ILLAGER) > 0)) {
			context.waitTicks(20);
			ticks += 20;
			if (ticks == 160) {
				photo(context, "clash");
			}
		}
		context.waitTicks(30);
		String end = server.computeOnServer(s -> {
			Hold hold = Territory.all(s.overworld()).get(fought.key());
			boolean won = Bands.count(Faction.BANDIT) > 0;
			boolean right = won ? hold.heldBy(Faction.BANDIT) : hold.heldBy(Faction.ILLAGER) && hold.strength() == 3;
			return (right ? "" : "WRONG ") + (won ? "bandits" : "illagers") + " left standing, " + hold;
		});
		check(ticks < 2400 && !end.startsWith("WRONG"), "whoever is left standing has the ground after " + ticks + " ticks: " + end);
		photo(context, "won");
		server.runOnServer(s -> people(s).forEach(Mob::discard));
	}

	private static void claim(final ClientGameTestContext context, final TestServerContext server) {
		server.runOnServer(s -> {
			Bands.forget();
			ServerPlayer player = player(s);
			for (Hold hold : Territory.all(s.overworld()).values()) {
				Territory.set(s.overworld(), new Hold(hold.x(), hold.z(), Optional.empty(), Optional.empty(), 0));
			}
			BlockPos at = player.blockPosition().offset(10, 0, 0).atY(-60);
			Bands.raise(s.overworld(), Faction.STATION, at, at.offset(20, 0, 0), 3);
		});
		int ticks = 0;
		while (ticks < 1600 && server.computeOnServer(s -> Territory.all(s.overworld()).values().stream().noneMatch(hold -> hold.heldBy(Faction.STATION)))) {
			context.waitTicks(20);
			ticks += 20;
		}
		check(ticks >= 1100 && ticks < 1600, "a patrol that stays on nobody's ground claims it, after " + ticks + " ticks");
		photo(context, "patrol");
		server.runOnServer(s -> people(s).forEach(Mob::discard));
	}

	private static void lost(final ClientGameTestContext context, final TestServerContext server) {
		server.runOnServer(s -> {
			Bands.forget();
			Hold hold = here(s, Faction.BANDIT, 1);
			// in the middle of it: the hunter may stand at its very edge, and they beside them on the next one
			BlockPos at = new BlockPos(hold.x() * Hold.SIDE + Hold.SIDE / 2, -60, hold.z() * Hold.SIDE + Hold.SIDE / 2);
			Bands.raise(s.overworld(), Faction.BANDIT, at, at, 3).forEach(mob -> mob.kill(s.overworld()));
		});
		context.waitTicks(30);
		check(server.computeOnServer(s -> Territory.at(s.overworld(), player(s).getX(), player(s).getZ()).owner().isEmpty()), "a band wiped out on its own ground loses it");
	}

	/** Two bands in a fight for a square go for each other, with a hunter they would both hunt standing by, until the hunter strikes one. */
	private static void sides(final ClientGameTestContext context, final TestServerContext server) {
		server.runCommand("effect give @a minecraft:resistance 600 255 true");
		server.runCommand("gamemode survival @a");
		server.runOnServer(s -> {
			Bands.forget();
			ServerPlayer player = player(s);
			player.teleportTo(s.overworld(), player.getX(), -60.0, player.getZ(), Set.of(), 0.0F, 0.0F, true);
			here(s, Faction.ILLAGER, 5);
			check(Clashes.stage(s.overworld(), player), "a fight comes to a hunter, wherever they stand");
			check(!Clashes.stage(s.overworld(), player), "and one at a time");
		});
		int atHunter = 0;
		int atEachOther = 0;
		for (int i = 0; i < 12; i++) {
			context.waitTicks(10);
			int[] eyes = server.computeOnServer(s -> new int[] {(int) people(s).stream().filter(mob -> mob.getTarget() == player(s)).count(),
				(int) people(s).stream().filter(mob -> mob.getTarget() != null && Faction.of(mob.getTarget()) != null && Faction.of(mob).hostile(Faction.of(mob.getTarget()))).count()});
			atHunter += eyes[0];
			atEachOther += eyes[1];
		}
		check(atHunter == 0 && atEachOther > 24, "they have eyes for each other, not for the hunter looking on: " + atEachOther + " to " + atHunter);
		server.runOnServer(s -> people(s).forEach(Mob::discard));
	}

	/** Four bandits, three of them down: the last runs, fights nobody, and is gone once it is well away. */
	private static void beaten(final ClientGameTestContext context, final TestServerContext server) {
		int last = server.computeOnServer(s -> {
			Bands.forget();
			here(s, Faction.BANDIT, 3);
			BlockPos at = player(s).blockPosition().offset(7, 0, 0).atY(-60);
			List<Mob> four = Bands.raise(s.overworld(), Faction.BANDIT, at, at, 4);
			int id = four.get(3).getId();
			List.copyOf(four).subList(0, 3).forEach(mob -> mob.kill(s.overworld()));
			return id;
		});
		context.waitTicks(40);
		double before = server.computeOnServer(s -> s.overworld().getEntity(last).distanceTo(player(s)));
		context.waitTicks(80);
		String after = server.computeOnServer(s -> {
			Mob mob = (Mob) s.overworld().getEntity(last);
			return mob.distanceTo(player(s)) + (mob.getTarget() == null ? "" : " fighting");
		});
		check(!after.endsWith("fighting") && Double.parseDouble(after) > before + 8.0, "the last of four runs, from " + (int) before + " blocks off to " + after);
		check(server.computeOnServer(s -> Bands.count(Faction.BANDIT) == 0 && Territory.at(s.overworld(), player(s).getX(), player(s).getZ()).strength() == 2),
			"a band on the run holds nothing, and their ground is held the less for it, once");
		int ticks = 0;
		while (ticks < 1200 && server.computeOnServer(s -> s.overworld().getEntity(last) != null)) {
			context.waitTicks(20);
			ticks += 20;
		}
		check(ticks < 1200, "and it is gone after " + ticks + " ticks more");
	}

	/** A hunter who strikes at the bandits while the militia fight them is given something when the militia have won, and only then. */
	private static void thanked(final ClientGameTestContext context, final TestServerContext server) {
		for (boolean helps : new boolean[] {false, true}) {
			server.runCommand("clear @a");
			server.runOnServer(s -> {
				Bands.forget();
				Hold hold = here(s, Faction.VILLAGE, 3);
				check(Clashes.clash(s.overworld(), Faction.BANDIT, hold, player(s)), "bandits come for the villagers' ground");
				List<Mob> bandits = people(s).stream().filter(mob -> Faction.of(mob) == Faction.BANDIT).toList();
				if (helps) {
					bandits.getFirst().hurtServer(s.overworld(), s.overworld().damageSources().playerAttack(player(s)), 1.0F);
				}
				bandits.forEach(mob -> mob.kill(s.overworld()));
			});
			context.waitTicks(60);
			int emeralds = server.computeOnServer(s -> player(s).getInventory().countItem(net.minecraft.world.item.Items.EMERALD)
				+ s.overworld().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, player(s).getBoundingBox().inflate(40.0),
					item -> item.getItem().is(net.minecraft.world.item.Items.EMERALD)).stream().mapToInt(item -> item.getItem().getCount()).sum());
			check(helps ? emeralds >= 2 && emeralds <= 4 : emeralds == 0, (helps ? "a hunter who helped is thanked: " : "one who only looked on is not: ") + emeralds + " emeralds");
			server.runOnServer(s -> people(s).forEach(Mob::discard));
		}
		server.runCommand("gamemode creative @a");
	}

	/** A band that hunts calls out the moment one of them has the hunter in their eye; a kind one never does. */
	private static void sighted(final ClientGameTestContext context, final TestServerContext server) {
		List<String> heard = new java.util.concurrent.CopyOnWriteArrayList<>();
		net.minecraft.client.sounds.SoundEventListener listener = (sound, events, range) -> heard.add(sound.getIdentifier().toString());
		context.runOnClient(mc -> mc.getSoundManager().addListener(listener));
		server.runCommand("effect give @a minecraft:resistance 60 255 true");
		server.runCommand("gamemode survival @a");
		server.runOnServer(s -> {
			Bands.forget();
			BlockPos at = player(s).blockPosition().offset(9, 0, 0).atY(-60);
			Bands.raise(s.overworld(), Faction.STATION, at, at, 3);
		});
		context.waitTicks(120);
		check(heard.stream().noneMatch(id -> id.contains("radio")), "a patrol that sees a hunter says nothing of it");
		server.runOnServer(s -> {
			people(s).forEach(Mob::discard);
			Bands.forget();
			BlockPos at = player(s).blockPosition().offset(9, 0, 0).atY(-60);
			Bands.raise(s.overworld(), Faction.BANDIT, at, at, 3);
		});
		int ticks = 0;
		while (ticks < 300 && heard.stream().noneMatch(id -> id.contains("goat_horn"))) {
			context.waitTicks(10);
			ticks += 10;
		}
		context.waitTicks(100);
		long horns = heard.stream().filter(id -> id.contains("goat_horn")).count();
		check(horns == 1, "bandits who catch sight of a hunter sound their horn, once: " + horns + " after " + ticks + " ticks");
		context.runOnClient(mc -> mc.getSoundManager().removeListener(listener));
		server.runCommand("gamemode creative @a");
		server.runOnServer(s -> people(s).forEach(Mob::discard));
	}

	/** Nothing in the first day; after it they come by themselves, out of arm's reach. */
	private static void wander(final ClientGameTestContext context, final TestServerContext server) {
		check(java.util.Arrays.stream(Faction.values()).map(Bands::call).distinct().count() == Faction.values().length, "each faction's band has a call of its own");
		List<String> heard = new java.util.concurrent.CopyOnWriteArrayList<>();
		net.minecraft.client.sounds.SoundEventListener listener = (sound, events, range) -> heard.add(sound.getIdentifier().toString());
		context.runOnClient(mc -> mc.getSoundManager().addListener(listener));
		server.runOnServer(s -> {
			Bands.forget();
			for (Hold hold : Territory.all(s.overworld()).values()) {
				Territory.set(s.overworld(), hold.taken(Faction.VILLAGE, 3));
			}
		});
		server.runOnServer(s -> {
			ServerLevel level = s.overworld();
			check(level.getGameTime() < Bands.QUIET_DAY && !Bands.wander(level, player(s), 1.0F), "no band walks in a young world");
			check(!level.getGameRules().get(GameRules.SPAWN_MOBS), "test worlds start with spawning off");
			((ServerLevelData) level.getLevelData()).setGameTime(Bands.QUIET_DAY + 1L);
			check(!Bands.wander(level, player(s), 1.0F), "nor in one where nothing spawns");
			level.getGameRules().set(GameRules.SPAWN_MOBS, true, s);
			check(Bands.wander(level, player(s), 1.0F) && Bands.wander(level, player(s), 1.0F), "after a day they come");
			check(!Bands.wander(level, player(s), 1.0F), "two near a hunter are enough");
			double near = people(s).stream().mapToDouble(mob -> mob.distanceTo(player(s))).min().orElseThrow();
			check(near > 24.0, "and none in a hunter's face: " + (int) near + " blocks off");
		});
		context.waitTicks(100);
		context.runOnClient(mc -> mc.getSoundManager().removeListener(listener));
		long bells = heard.stream().filter(id -> id.equals("minecraft:block.bell.use")).count();
		check(bells == 2, "each band that comes is heard from where the hunter stands, before it is seen: " + bells + " village bells");
		Set<Integer> first = server.computeOnServer(s -> people(s).stream().map(Mob::getId).collect(java.util.stream.Collectors.toSet()));
		int ticks = 0;
		while (ticks < 7600 && server.computeOnServer(s -> people(s).stream().anyMatch(mob -> first.contains(mob.getId())))) {
			context.waitTicks(100);
			ticks += 100;
		}
		check(ticks >= 3500 && ticks < 7600, "they do not stand about for ever and keep everyone else away: gone after " + ticks + " ticks");
		boolean others = server.computeOnServer(s -> !people(s).isEmpty());
		for (int i = 0; i < 60 && !others; i++) {
			context.waitTicks(100);
			others = server.computeOnServer(s -> !people(s).isEmpty());
		}
		check(others, "and others have come by themselves");
		server.runOnServer(s -> {
			// a hunter on nobody's ground, with neighbours: somebody comes all the same
			people(s).forEach(Mob::discard);
			Bands.forget();
			for (Hold hold : Territory.all(s.overworld()).values()) {
				Territory.set(s.overworld(), hold.taken(Faction.ILLAGER, 3));
			}
			ServerPlayer player = player(s);
			Territory.set(s.overworld(), new Hold(Hold.square(player.getX()), Hold.square(player.getZ()), Optional.empty(), Optional.empty(), 0));
			check(Bands.wander(s.overworld(), player, 1.0F) && Bands.count(Faction.ILLAGER) == 1, "on ground nobody holds, a neighbour's band comes");
		});
		server.runOnServer(s -> player(s).teleportTo(s.overworld(), 600.5, -50.0, 600.5, Set.of(), 0.0F, 0.0F, true));
		context.waitTicks(60);
		check(server.computeOnServer(s -> people(s).stream().noneMatch(mob -> mob.distanceTo(player(s)) > 200.0F)), "left behind, they are not kept");
	}

	private static Hold here(final MinecraftServer server, final Faction whose, final int strength) {
		ServerPlayer player = player(server);
		Hold hold = new Hold(Hold.square(player.getX()), Hold.square(player.getZ()), Optional.of(whose), Optional.of(whose), strength);
		Territory.set(server.overworld(), hold);
		return hold;
	}

	private static List<Mob> people(final MinecraftServer server) {
		List<Mob> people = new java.util.ArrayList<>();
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
		context.takeScreenshot(TestScreenshotOptions.of("territory_" + name).disableCounterPrefix().withDestinationDir(Path.of("photos", "territory")));
	}

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError("failed: " + what);
		}
		if (what != null) {
			System.out.println("[mistinn territory] ok: " + what);
		}
	}
}
