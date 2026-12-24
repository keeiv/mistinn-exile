package life.shizune.mistinn.test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import life.shizune.mistinn.client.hunt.ChainScreen;
import life.shizune.mistinn.client.hunt.HuntersLedgerScreen;
import life.shizune.mistinn.grid.Carried;
import life.shizune.mistinn.hunt.Departure;
import life.shizune.mistinn.hunt.Frenzy;
import life.shizune.mistinn.hunt.GreatBeast;
import life.shizune.mistinn.hunt.HuntChain;
import life.shizune.mistinn.hunt.HuntLog;
import life.shizune.mistinn.hunt.HuntSpawns;
import life.shizune.mistinn.hunt.HuntTrip;
import life.shizune.mistinn.hunt.Rageheart;
import life.shizune.mistinn.registry.HuntItems;
import life.shizune.mistinn.salt.SaltService;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.resources.language.ClientLanguage;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** 連續狩獵, walked through: a beast down, the next chosen on the spot, that one down as well, and home with what was in the pot. */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnChainScreenTest implements FabricClientGameTest {
	private static final String[] LINES = {"gui.mistinn.chain.title", "gui.mistinn.chain.more", "gui.mistinn.chain.home", "gui.mistinn.chain.rest", "gui.mistinn.chain.stake"};

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		context.runOnClient(mc -> {
			for (String code : Languages.codes(mc)) {
				ClientLanguage language = ClientLanguage.loadFrom(mc.getResourceManager(), List.of(code), false);
				for (String key : LINES) {
					int width = mc.font.width(language.getOrDefault(key).replace("%s", "23"));
					check(width <= ChainScreen.LINE - 20, code + " " + key + " fits: " + width);
				}
				for (HuntSpawns.Rule rule : HuntSpawns.rules()) {
					int width = mc.font.width(language.getOrDefault("hunt.mistinn.mark.scarred").replace("%s", language.getOrDefault(rule.type().getDescriptionId())));
					check(width <= ChainScreen.NAME, code + " " + HuntersLedgerScreen.kind(rule.type()) + " fits: " + width);
				}
				for (String key : new String[] {"gui.mistinn.chain.on", "gui.mistinn.chain.off"}) {
					check(mc.font.width(language.getOrDefault(key)) <= 66, code + " " + key + " fits its button");
				}
			}
		});
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("gamerule spawn_mobs false");
			world.getServer().runCommand("difficulty normal");
			Vec3 from = world.getServer().computeOnServer(server -> {
				ServerPlayer player = player(server);
				player.setGameMode(GameType.SURVIVAL);
				Map<String, HuntLog.Line> lines = new HashMap<>();
				for (String kind : new String[] {"cinderback", "grindmaw", "stormhide"}) {
					lines.put(kind, new HuntLog.Line(1.0F, 1.0F, 4000, 0, 0, 9, 5000));
				}
				player.setAttached(HuntLog.LOG, new HuntLog.Log(lines));
				SaltService.set(player, 1000);
				check(Departure.ask(player, player.blockPosition(), "cinderback", 5, true) == Departure.Result.GONE, "the first of a run");
				return player.position();
			});
			this.down(context, world, 1);
			context.waitFor(mc -> mc.gui.screen() instanceof ChainScreen, 200);
			context.waitTicks(5);
			context.takeScreenshot("mistinn-chain-choice");
			int before = world.getServer().computeOnServer(server -> {
				check(HuntTrip.quarry(player(server)) == null, "nothing about while they choose");
				return Carried.count(player(server), HuntItems.CORE_SHARD);
			});
			context.runOnClient(mc -> {
				((ChainScreen) mc.gui.screen()).rest(false);
				((ChainScreen) mc.gui.screen()).pick(0);
			});
			context.waitTicks(5);
			this.down(context, world, 2);
			int after = world.getServer().computeOnServer(server -> Carried.count(player(server), HuntItems.CORE_SHARD));
			check(after - before == Rageheart.shards(5), "the second leaves what it always does, and the pot is not in it: " + (after - before));
			context.waitFor(mc -> mc.gui.screen() instanceof ChainScreen, 200);
			context.takeScreenshot("mistinn-chain-second");
			context.runOnClient(mc -> ((ChainScreen) mc.gui.screen()).pick(-1));
			context.waitTicks(20);
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				check(Carried.count(player, HuntItems.CORE_SHARD) - after == HuntChain.worth(2, 5) + HuntChain.STAKE, "the pot goes home with them, and what they staked");
				check(player.position().distanceTo(from) < 2.0 && !HuntTrip.on(player), "and the run is over");
			});
		}
	}

	/** Waits for the quarry, sees that it is of the level asked for, and brings it down with one blow of the hunter's. */
	private void down(final ClientGameTestContext context, final TestSingleplayerContext world, final int which) {
		for (int i = 0; i < 80 && world.getServer().computeOnServer(server -> HuntTrip.quarry(player(server)) == null); i++) {
			context.waitTicks(10);
		}
		world.getServer().runOnServer(server -> {
			GreatBeast quarry = HuntTrip.quarry(player(server));
			check(quarry != null && Frenzy.of(quarry) == 5, which + ": one of the fifth level is about: " + quarry);
			quarry.hurtServer(player(server).level(), player(server).damageSources().playerAttack(player(server)), 50000.0F);
		});
		context.waitTicks(10);
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void check(final boolean condition, final String message) {
		if (!condition) {
			throw new AssertionError("failed: " + message);
		}
		System.out.println("[mistinn chain] ok: " + message);
	}
}
