package life.shizune.mistinn.test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import life.shizune.mistinn.client.hunt.HuntMarks;
import life.shizune.mistinn.client.hunt.HuntersLedgerScreen;
import life.shizune.mistinn.hunt.Departure;
import life.shizune.mistinn.hunt.Frenzy;
import life.shizune.mistinn.hunt.GreatBeast;
import life.shizune.mistinn.hunt.HuntLog;
import life.shizune.mistinn.hunt.HuntSpawns;
import life.shizune.mistinn.hunt.HuntTrip;
import life.shizune.mistinn.hunt.Trap;
import life.shizune.mistinn.registry.HuntBlocks;
import life.shizune.mistinn.salt.SaltService;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.resources.language.ClientLanguage;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** 狩獵桌: opened with a hand, read, and a frenzied beast gone after from it; its salt is taken and it is out there. */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnHuntersLedgerTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		context.runOnClient(mc -> {
			for (String code : Languages.codes(mc)) {
				ClientLanguage language = ClientLanguage.loadFrom(mc.getResourceManager(), List.of(code), false);
				for (HuntSpawns.Rule rule : HuntSpawns.rules()) {
					int width = mc.font.width(language.getOrDefault(rule.type().getDescriptionId())) + 9 + HuntMarks.WIDTH;
					check(width <= HuntersLedgerScreen.PAGE, code + " " + HuntersLedgerScreen.kind(rule.type()) + " and its marks fit their line: " + width + " wide");
				}
				int first = mc.font.width(language.getOrDefault("gui.mistinn.ledger.first").replace("%s", "5"));
				check(first <= HuntersLedgerScreen.PAGE, code + " what a first leaves fits its line: " + first + " wide");
				for (int turn : HuntersLedgerScreen.TURNS) {
					int width = mc.font.width(language.getOrDefault("gui.mistinn.ledger.turn." + turn));
					check(width <= HuntersLedgerScreen.PAGE, code + " what level " + turn + " brings fits its line: " + width + " wide");
				}
			}
		});
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("gamerule spawn_mobs false");
			world.getServer().runCommand("time set noon");
			world.getServer().runCommand("difficulty normal");
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				player.setGameMode(GameType.SURVIVAL);
				BlockPos at = player.blockPosition().offset(0, 1, 2);
				player.level().setBlockAndUpdate(at, HuntBlocks.HUNTERS_LEDGER.defaultBlockState());
				player.connection.teleport(player.getBlockX() + 0.5, player.getY(), player.getBlockZ() + 0.5, 0.0F, 4.0F);
			});
			context.waitTicks(10);
			this.open(context);
			context.takeScreenshot("mistinn-ledger-empty");
			context.runOnClient(mc -> mc.gui.setScreen(null));
			world.getServer().runOnServer(server -> {
				Map<String, HuntLog.Line> lines = new HashMap<>();
				int i = 0;
				for (HuntSpawns.Rule rule : HuntSpawns.rules()) {
					lines.put(HuntersLedgerScreen.kind(rule.type()), new HuntLog.Line(1.0F, 1.0F, 4000, 0, 0, i++ % 10, 0));
				}
				lines.put("stormhide", new HuntLog.Line(GreatBeast.GOLD_LARGE, 1.0F, 4000, 4000, 0, 9, 5000));
				player(server).setAttached(HuntLog.LOG, new HuntLog.Log(lines));
				SaltService.set(player(server), 1000);
			});
			context.waitTicks(5);
			this.open(context);
			context.takeScreenshot("mistinn-ledger-list");
			int storm = context.computeOnClient(mc -> HuntSpawns.rules().stream().map(rule -> HuntersLedgerScreen.kind(rule.type())).toList().indexOf("stormhide"));
			context.runOnClient(mc -> ((HuntersLedgerScreen) mc.gui.screen()).pick(storm));
			context.waitTicks(2);
			context.takeScreenshot("mistinn-ledger-stormhide");
			check(context.computeOnClient(mc -> ((HuntersLedgerScreen) mc.gui.screen()).level()) == Frenzy.MOST, "it opens at the highest level open");
			context.runOnClient(mc -> mc.gui.screen().children().stream().filter(each -> each instanceof Button button && button.getWidth() == 80)
				.forEach(each -> ((Button) each).onPress(null)));
			context.waitTicks(10);
			Vec3 from = world.getServer().computeOnServer(server -> player(server).position());
			world.getServer().runOnServer(server -> {
				check(SaltService.get(player(server)) == 1000 - Departure.fee(Frenzy.MOST, 0), "its salt is taken");
				check(Departure.ask(player(server), "stormhide", 0) == Departure.Result.BUSY, "one hunt at a time");
			});
			for (int i = 0; i < 60 && world.getServer().computeOnServer(server -> HuntTrip.quarry(player(server)) == null); i++) {
				context.waitTicks(10);
			}
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				GreatBeast quarry = HuntTrip.quarry(player);
				check(quarry != null && Frenzy.of(quarry) == Frenzy.MOST && quarry.kind().equals("stormhide"), "one of that kind and level is about: " + quarry);
				check(player.position().distanceTo(from) > HuntTrip.NEAREST - 32.0, "a long way from the ledger: " + player.position());
				quarry.kill(player.level());
			});
			context.waitTicks(20);
			context.takeScreenshot("mistinn-ledger-out");
			world.getServer().runOnServer(server -> check(HuntTrip.home(player(server)), "and the way home is open"));
			context.waitTicks(20);
			world.getServer().runOnServer(server -> {
				check(player(server).position().distanceTo(from) < 2.0, "back at the ledger");
				check(!HuntTrip.on(player(server)), "and the hunt is over");
				check(Departure.ask(player(server), "stormhide", 0) == Departure.Result.GONE, "out again, for a plain one");
			});
			for (int i = 0; i < 60 && world.getServer().computeOnServer(server -> HuntTrip.quarry(player(server)) == null); i++) {
				context.waitTicks(10);
			}
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				GreatBeast quarry = HuntTrip.quarry(player);
				quarry.setHealth(quarry.getMaxHealth() * 0.1F);
				quarry.ailments().capture().breathe(player.level(), player);
				quarry.ailments().capture().breathe(player.level(), player);
				quarry.setOnGround(true);
				quarry.ailments().traps().tread(player.level(), Trap.SINKSTAKE, quarry.position());
			});
			context.waitTicks(20);
			context.takeScreenshot("mistinn-ledger-taken");
			world.getServer().runOnServer(server -> {
				check(HuntLog.get(player(server)).line("stormhide").largest() > 0.0F, "it was taken alive");
				check(HuntTrip.home(player(server)), "and that is the end of a hunt as well");
			});
		}
	}

	private void open(final ClientGameTestContext context) {
		context.getInput().pressKey(options -> options.keyUse);
		context.waitTicks(6);
		check(context.computeOnClient(mc -> mc.gui.screen() instanceof HuntersLedgerScreen), "a hand on the desk opens the ledger");
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void check(final boolean condition, final String message) {
		if (!condition) {
			throw new AssertionError("failed: " + message);
		}
		System.out.println("[mistinn hunters ledger] ok: " + message);
	}
}
