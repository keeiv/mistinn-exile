package life.shizune.mistinn.test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.body.WoundService;
import life.shizune.mistinn.faction.FactionFighter;
import life.shizune.mistinn.faction.FactionLook;
import life.shizune.mistinn.registry.MistinnEntities;
import life.shizune.mistinn.team.DownService;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.Blocks;

/**
 * A lone hunter struck down near the station's patrol does not die of it, however often: the medic comes over, binds what bleeds and brings
 * them back. With the patrol gone their time runs again; with no patrol to begin with they die as ever.
 */
public final class MistinnStationAidTest implements FabricClientGameTest {
	private static final List<FactionFighter> PATROL = new ArrayList<>();

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			TestServerContext server = world.getServer();
			server.runCommand("difficulty normal");
			server.runCommand("time set noon");
			server.runCommand("gamemode survival @a");
			server.runOnServer(MistinnStationAidTest::stage);
			context.waitTicks(20);
			saved(context, server);
			walled(context, server);
			left(context, server);
			alone(context, server);
		}
	}

	private static void saved(final ClientGameTestContext context, final TestServerContext server) {
		server.runOnServer(s -> {
			ServerPlayer player = player(s);
			put(s, FactionLook.PATROL_1, 6.0);
			put(s, FactionLook.PATROL_2, 12.0);
			put(s, FactionLook.PATROL_3, 8.0);
			player.setAttached(DownService.STRAIN, new DownService.Strain(DownService.STRAIN_LIMIT, s.overworld().getGameTime()));
			WoundService.inflict(player, BodyPart.LEFT_ARM, false, true);
			strike(s);
			check(player.isAlive() && DownService.isDown(player), "near the patrol a lone hunter goes down instead of dying, a fourth time too");
		});
		int before = server.computeOnServer(s -> DownService.get(player(s)).left());
		context.waitTicks(10);
		photo(context, "coming");
		for (int i = 0; i < 200 && server.computeOnServer(s -> DownService.get(player(s)).rescuer() < 0); i++) {
			context.waitTick();
		}
		check(server.computeOnServer(s -> DownService.get(player(s)).rescuer() == PATROL.get(1).getId()), "the medic comes, not the nearest");
		check(server.computeOnServer(s -> DownService.get(player(s)).left()) >= before - 2, "and meanwhile their time does not run");
		context.waitTicks(30);
		photo(context, "helped");
		context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
		context.waitTicks(30);
		photo(context, "kneeling");
		context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
		context.waitTicks(5);
		photo(context, "kneeling_back");
		context.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
		server.runOnServer(s -> {
			int left = DownService.get(player(s)).left();
			strike(s);
			check(DownService.get(player(s)).left() == left, "a blow meanwhile costs them nothing");
		});
		for (int i = 0; i < 260 && server.computeOnServer(s -> DownService.isDown(player(s))); i++) {
			context.waitTick();
		}
		check(server.computeOnServer(s -> player(s).isAlive() && !DownService.isDown(player(s))), "they are brought back");
		check(server.computeOnServer(s -> !WoundService.bleeding(player(s))), "with what bled bound up");
		context.waitTicks(10);
		check(server.computeOnServer(s -> PATROL.stream().allMatch(fighter -> fighter.getTarget() == null)), "and nobody bears them a grudge");
	}

	/** Walled in on every side: they get there all the same. */
	private static void walled(final ClientGameTestContext context, final TestServerContext server) {
		server.runOnServer(s -> {
			clear();
			put(s, FactionLook.PATROL_3, 10.0);
			for (BlockPos at : BlockPos.betweenClosed(new BlockPos(-3, 200, -3), new BlockPos(3, 203, 3))) {
				if (Math.abs(at.getX()) == 3 || Math.abs(at.getZ()) == 3) {
					s.overworld().setBlockAndUpdate(at, Blocks.STONE.defaultBlockState());
				}
			}
			strike(s);
		});
		for (int i = 0; i < 700 && server.computeOnServer(s -> DownService.isDown(player(s))); i++) {
			context.waitTick();
		}
		check(server.computeOnServer(s -> player(s).isAlive() && !DownService.isDown(player(s))), "walls between them do not keep the patrol off");
	}

	private static void left(final ClientGameTestContext context, final TestServerContext server) {
		server.runOnServer(s -> {
			clear();
			put(s, FactionLook.PATROL_1, 2.0);
			strike(s);
		});
		context.waitTicks(40);
		server.runOnServer(s -> {
			check(DownService.get(player(s)).rescuer() >= 0, "the sergeant will do with no medic about");
			clear();
		});
		int before = server.computeOnServer(s -> DownService.get(player(s)).left());
		context.waitTicks(40);
		photo(context, "nobody");
		check(server.computeOnServer(s -> player(s).isAlive() && DownService.get(player(s)).rescuer() < 0 && DownService.get(player(s)).left() < before - 20),
			"with the patrol gone the hunter is not dead at once, but their time runs");
		server.runOnServer(s -> DownService.revive(player(s), null));
	}

	private static void alone(final ClientGameTestContext context, final TestServerContext server) {
		context.waitTicks(20);
		server.runOnServer(s -> {
			strike(s);
			check(player(s).isDeadOrDying(), "with no patrol near a lone hunter dies as ever");
		});
		context.waitTicks(20);
		context.runOnClient(mc -> mc.player.respawn());
		context.waitTicks(20);
	}

	private static void strike(final MinecraftServer server) {
		ServerPlayer player = player(server);
		player.damageCooldownTime = 0;
		player.hurtServer(server.overworld(), server.overworld().damageSources().generic(), 1000.0F);
	}

	private static void put(final MinecraftServer server, final FactionLook look, final double z) {
		FactionFighter fighter = MistinnEntities.STATION_PATROL.create(server.overworld(), EntitySpawnReason.COMMAND);
		check(fighter != null, null);
		fighter.snapTo(look.ordinal() % 3 * 2.0 - 1.5, 200.0, z + 0.5, 180.0F, 0.0F);
		fighter.become(look);
		server.overworld().addFreshEntity(fighter);
		PATROL.add(fighter);
	}

	private static void clear() {
		PATROL.forEach(FactionFighter::discard);
		PATROL.clear();
	}

	private static void stage(final MinecraftServer server) {
		ServerLevel level = server.overworld();
		for (BlockPos stone : BlockPos.betweenClosed(new BlockPos(-24, 199, -24), new BlockPos(24, 199, 24))) {
			level.setBlockAndUpdate(stone, Blocks.STONE.defaultBlockState());
		}
		player(server).teleportTo(level, 0.5, 200.0, 0.5, Set.of(), 0.0F, 10.0F, true);
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void photo(final ClientGameTestContext context, final String name) {
		context.takeScreenshot(TestScreenshotOptions.of("aid_" + name).disableCounterPrefix().withDestinationDir(Path.of("photos", "aid")));
	}

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError("failed: " + what);
		}
		if (what != null) {
			System.out.println("[mistinn aid] ok: " + what);
		}
	}
}
