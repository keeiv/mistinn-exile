package life.shizune.mistinn.test;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.client.worldmap.ExploredMapScreen;
import life.shizune.mistinn.faction.Bands;
import life.shizune.mistinn.faction.Camp;
import life.shizune.mistinn.faction.Camps;
import life.shizune.mistinn.faction.Faction;
import life.shizune.mistinn.faction.Hold;
import life.shizune.mistinn.faction.Territory;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.ServerLevelData;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * 營地: each faction that keeps camps has its own, with a fire, a barrel with something in it and people who stay by it; driven off, they
 * leave it empty and the fire out, and nobody is back the next minute. In a real country they go up by themselves on ground that is
 * held, well away from the hunter, and never by where somebody lives.
 */
public final class MistinnCampsTest implements FabricClientGameTest {
	private static final List<Faction> KEEPERS = List.of(Faction.BANDIT, Faction.ILLAGER, Faction.STATION);

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		context.runOnClient(mc -> mc.options.inactivityFpsLimit().set(net.minecraft.client.InactivityFpsLimit.MINIMIZED));
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			ready(context, world.getServer());
			for (Faction whose : KEEPERS) {
				kept(context, world.getServer(), whose);
			}
			movedInto(context, world.getServer());
		}
		try (TestSingleplayerContext world = context.worldBuilder().setUseConsistentSettings(false).adjustSettings(s -> s.setSeed("3412")).create()) {
			world.getConnection().waitForChunksRender();
			ready(context, world.getServer());
			wild(context, world.getServer());
		}
	}

	private static void ready(final ClientGameTestContext context, final TestServerContext server) {
		server.runCommand("difficulty normal");
		server.runCommand("gamerule advance_time false");
		server.runCommand("time set 9000");
		server.runCommand("weather clear");
		server.runCommand("gamemode creative @a");
		server.runOnServer(s -> {
			((ServerLevelData) s.overworld().getLevelData()).setGameTime(Bands.QUIET_DAY + 1L);
			s.overworld().getGameRules().set(GameRules.SPAWN_MOBS, true, s);
		});
		context.waitTicks(40);
	}

	/** One faction's camp on open ground. */
	private static void kept(final ClientGameTestContext context, final TestServerContext server, final Faction whose) {
		BlockPos fire = server.computeOnServer(s -> {
			ServerLevel level = s.overworld();
			// nobody's ground, so that no more are put up while these are looked at
			Territory.all(level).values().forEach(hold -> Territory.set(level, new Hold(hold.x(), hold.z(), Optional.empty(), Optional.empty(), 0)));
			ServerPlayer player = player(s);
			int x = 200 + 160 * KEEPERS.indexOf(whose);
			player.teleportTo(level, x + 0.5, -50.0, 10.5, Set.of(), 180.0F, 40.0F, true);
			return new BlockPos(x, 0, -2);
		});
		context.waitTicks(60);
		Camp camp = server.computeOnServer(s -> {
			ServerLevel level = s.overworld();
			player(s).getAbilities().flying = true;
			player(s).onUpdateAbilities();
			player(s).teleportTo(level, fire.getX() + 0.5, -54.0, 9.5, Set.of(), 180.0F, 28.0F, true);
			return Camps.pitch(level, fire.atY(level.getHeight(Heightmap.Types.MOTION_BLOCKING, fire.getX(), fire.getZ())), whose);
		});
		alone(context, server, 7);
		photo(context, whose.id);
		server.runOnServer(s -> {
			ServerLevel level = s.overworld();
			check(lit(level, camp), whose.id + ": a fire burns in it");
			ResourceKey<LootTable> loot = ResourceKey.create(Registries.LOOT_TABLE, Mistinn.id("chests/camp_" + whose.id));
			long barrels = BlockPos.betweenClosedStream(new AABB(camp.fire()).inflate(8.0))
				.filter(at -> level.getBlockEntity(at) instanceof BarrelBlockEntity barrel && loot.equals(barrel.getLootTable())).count();
			check(barrels == 1, whose.id + ": a barrel of theirs stands by it, " + barrels);
			LootParams params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.ZERO).create(LootContextParamSets.CHEST);
			RandomSource random = RandomSource.create(11L);
			LootTable table = s.reloadableRegistries().getLootTable(loot);
			int least = Integer.MAX_VALUE;
			for (int i = 0; i < 40; i++) {
				least = Math.min(least, table.getRandomItems(params, random).size());
			}
			check(least >= 3, whose.id + ": and it is never empty, " + least + " things at the least");
			List<Mob> people = people(s);
			check(people.size() >= 3 && people.size() <= 4 && people.stream().allMatch(mob -> Faction.of(mob) == whose), whose.id + ": its people are about, " + people.size());
		});
		alone(context, server, 60);
		server.runOnServer(s -> {
			List<Mob> people = people(s);
			double off = people.stream().mapToDouble(mob -> Math.sqrt(mob.blockPosition().distSqr(camp.fire()))).max().orElse(99.0);
			check(people.size() >= 3 && people.size() <= 4 && off < 34.0,
				whose.id + ": a minute on they are still there, and no more of them: " + people.size() + ", the furthest " + (int) off + " off");
			people.forEach(mob -> mob.kill(s.overworld()));
		});
		alone(context, server, 20);
		photo(context, whose.id + "_empty");
		server.runOnServer(s -> {
			check(people(s).isEmpty() && !lit(s.overworld(), camp), whose.id + ": driven off, they are not back in a moment, and the fire is out");
			check(Camps.all(s.overworld()).stream().anyMatch(known -> known.fire().equals(camp.fire()) && !known.kept()), whose.id + ": and it is known to be empty");
		});
	}

	/** The bandits' camp, emptied of people and things, three days on, with the ground gone to the 窳民: it is theirs now. */
	private static void movedInto(final ClientGameTestContext context, final TestServerContext server) {
		BlockPos fire = server.computeOnServer(s -> {
			ServerLevel level = s.overworld();
			BlockPos at = Camps.all(level).stream().filter(camp -> camp.whose() == Faction.BANDIT).findFirst().orElseThrow().fire();
			player(s).teleportTo(level, at.getX() + 48.5, -58.0, at.getZ() + 0.5, Set.of(), 90.0F, 10.0F, true);
			return at;
		});
		context.waitTicks(60);
		server.runOnServer(s -> {
			ServerLevel level = s.overworld();
			barrel(level, fire).setLootTable(null);
			barrel(level, fire).clearContent();
			Territory.set(level, new Hold(Hold.square(fire.getX()), Hold.square(fire.getZ()), Optional.empty(), Optional.of(Faction.ILLAGER), 3));
		});
		context.waitTicks(220);
		check(server.computeOnServer(s -> Camps.all(s.overworld()).stream().noneMatch(camp -> camp.fire().equals(fire) && camp.kept())), "nobody moves into an empty camp the same day");
		server.runOnServer(s -> ((ServerLevelData) s.overworld().getLevelData()).setGameTime(s.overworld().getGameTime() + 72000L));
		context.waitTicks(220);
		server.runOnServer(s -> {
			ServerLevel level = s.overworld();
			Camp now = Camps.all(level).stream().filter(camp -> camp.fire().equals(fire)).findFirst().orElseThrow();
			check(now.kept() && now.whose() == Faction.ILLAGER && lit(level, now), "three days on, those who hold the ground have moved in");
			check(!people(s).isEmpty() && people(s).stream().allMatch(mob -> Faction.of(mob) == Faction.ILLAGER), "with people of their own");
			check(barrel(level, fire).getLootTable() != null, "and something in the barrel again");
		});
	}

	private static BarrelBlockEntity barrel(final ServerLevel level, final BlockPos fire) {
		return BlockPos.betweenClosedStream(new AABB(fire).inflate(8.0)).map(level::getBlockEntity).filter(BarrelBlockEntity.class::isInstance)
			.map(BarrelBlockEntity.class::cast).findFirst().orElseThrow();
	}

	/** A country of the bandits, the 窳民 and the station: camps go up where nobody is looking. */
	private static void wild(final ClientGameTestContext context, final TestServerContext server) {
		server.runOnServer(s -> {
			player(s).getAbilities().flying = true;
			player(s).onUpdateAbilities();
		});
		int found = 0;
		for (int step = 0; step < 14 && found < 3; step++) {
			int to = step;
			server.runOnServer(s -> {
				ServerPlayer player = player(s);
				player.teleportTo(s.overworld(), 300.5 + to * 70.0, 110.0, 300.5, Set.of(), 0.0F, 30.0F, true);
			});
			context.waitTicks(20);
			server.runOnServer(s -> Territory.all(s.overworld()).values().forEach(hold -> {
				Faction whose = KEEPERS.get(Math.floorMod(hold.x() + hold.z(), KEEPERS.size()));
				Territory.set(s.overworld(), new Hold(hold.x(), hold.z(), Optional.of(whose), Optional.of(whose), 3));
			}));
			List<BlockPos> before = server.computeOnServer(s -> Camps.all(s.overworld()).stream().map(Camp::fire).toList());
			for (int i = 0; i < 8; i++) {
				context.waitTicks(100);
				server.runOnServer(s -> Camps.all(s.overworld()).stream().filter(camp -> !before.contains(camp.fire())).forEach(camp -> {
					double off = Math.sqrt(player(s).blockPosition().distSqr(camp.fire()));
					check(off > 50.0, "put up out of the hunter's way: " + (int) off + " blocks off");
				}));
			}
			found = server.computeOnServer(s -> Camps.all(s.overworld()).size());
			System.out.println("[mistinn camps] after " + (step + 1) + " places: " + found);
		}
		check(found >= 2, "they go up by themselves on ground that is held: " + found);
		List<Camp> camps = server.computeOnServer(s -> Camps.all(s.overworld()));
		check(camps.stream().map(camp -> Hold.key(Hold.square(camp.fire().getX()), Hold.square(camp.fire().getZ()))).distinct().count() == camps.size(), "one to a square");
		for (int i = 0; i < Math.min(4, camps.size()); i++) {
			BlockPos fire = camps.get(i).fire();
			server.runOnServer(s -> player(s).teleportTo(s.overworld(), fire.getX() + 0.5, fire.getY() + 9.0, fire.getZ() + 14.5, Set.of(), 180.0F, 30.0F, true));
			context.waitTicks(160);
			photo(context, "wild_" + i + "_" + camps.get(i).whose().id);
		}
		context.runOnClient(mc -> mc.gui.setScreen(new ExploredMapScreen()));
		context.waitForScreen(ExploredMapScreen.class);
		context.waitTicks(20);
		photo(context, "map");
		context.runOnClient(mc -> mc.gui.setScreen(null));
	}

	private static boolean lit(final ServerLevel level, final Camp camp) {
		return level.getBlockState(camp.fire()).is(Blocks.CAMPFIRE) && level.getBlockState(camp.fire()).getValue(CampfireBlock.LIT);
	}

	/**
	 * Lets these seconds go by with nobody else about: every band passing through is sent off, and the ground stays nobody's, so
	 * that no other camp goes up beside this one. Either would fight the camp's people, as it should, and that is not what is looked at.
	 */
	private static void alone(final ClientGameTestContext context, final TestServerContext server, final int seconds) {
		for (int i = 0; i < seconds; i++) {
			context.waitTicks(20);
			server.runOnServer(s -> {
				ServerLevel level = s.overworld();
				Territory.all(level).values().forEach(hold -> Territory.set(level, new Hold(hold.x(), hold.z(), Optional.empty(), Optional.empty(), 0)));
				level.getEntitiesOfClass(Mob.class, player(s).getBoundingBox().inflate(140.0), mob -> Faction.of(mob) != null
					&& !mob.entityTags().contains(Bands.WATCH)).forEach(Mob::discard);
			});
		}
	}

	/** Those who keep a camp near the hunter; a band may be passing by besides. */
	private static List<Mob> people(final MinecraftServer server) {
		return server.overworld().getEntitiesOfClass(Mob.class, player(server).getBoundingBox().inflate(70.0), mob -> mob.isAlive() && mob.entityTags().contains(Bands.WATCH));
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void photo(final ClientGameTestContext context, final String name) {
		context.takeScreenshot(TestScreenshotOptions.of("camp_" + name).disableCounterPrefix().withDestinationDir(Path.of("photos", "camps")));
	}

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError("failed: " + what);
		}
		System.out.println("[mistinn camps] ok: " + what);
	}
}
