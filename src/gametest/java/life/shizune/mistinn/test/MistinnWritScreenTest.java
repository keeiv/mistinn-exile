package life.shizune.mistinn.test;

import java.util.List;
import life.shizune.mistinn.client.hunt.HuntersLedgerScreen;
import life.shizune.mistinn.client.hunt.WritScreen;
import life.shizune.mistinn.hunt.Frenzy;
import life.shizune.mistinn.hunt.GreatBeast;
import life.shizune.mistinn.hunt.HuntSpawns;
import life.shizune.mistinn.hunt.HuntTrip;
import life.shizune.mistinn.hunt.Writ;
import life.shizune.mistinn.hunt.WritTwist;
import life.shizune.mistinn.registry.HuntBlocks;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.resources.language.ClientLanguage;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;

/** 獵令: the cards by the ledger, whose words fit in every language, and one taken: its quarry is about, and once down the card says so. */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnWritScreenTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		context.runOnClient(mc -> {
			for (String code : Languages.codes(mc)) {
				ClientLanguage language = ClientLanguage.loadFrom(mc.getResourceManager(), List.of(code), false);
				for (HuntSpawns.Rule rule : HuntSpawns.rules()) {
					for (int name = 0; name < Writ.NAMES; name++) {
						String called = language.getOrDefault("writ.mistinn.name." + name).replace("%s", language.getOrDefault(rule.type().getDescriptionId()));
						check(language.has("writ.mistinn.name." + name) && lines(mc, called) <= WritScreen.NAMES, code + " fits: " + called);
					}
				}
				for (WritTwist twist : WritTwist.values()) {
					check(lines(mc, language.getOrDefault("writ.mistinn.twist." + twist.id())) <= WritScreen.LINES, code + " fits: " + twist);
				}
				check(mc.font.width(language.getOrDefault("gui.mistinn.writ")) <= 66, code + " fits: its button");
				check(mc.font.width(language.getOrDefault("block.mistinn.hunters_ledger")) <= HuntersLedgerScreen.TITLE_ROOM, code + " fits: the ledger's title beside its buttons");
			}
		});
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("gamerule spawn_mobs false");
			world.getServer().runCommand("difficulty normal");
			world.getServer().runCommand("time set noon");
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				player.setGameMode(GameType.SURVIVAL);
				player.level().setBlockAndUpdate(player.blockPosition().offset(0, 1, 2), HuntBlocks.HUNTERS_LEDGER.defaultBlockState());
				player.connection.teleport(player.getBlockX() + 0.5, player.getY(), player.getBlockZ() + 0.5, 0.0F, 4.0F);
			});
			context.waitTicks(15);
			context.getInput().pressKey(options -> options.keyUse);
			context.waitFor(mc -> mc.gui.screen() instanceof HuntersLedgerScreen, 60);
			context.takeScreenshot("mistinn-writ-ledger");
			press(context, "gui.mistinn.writ");
			context.waitFor(mc -> mc.gui.screen() instanceof WritScreen, 60);
			context.waitTicks(3);
			context.takeScreenshot("mistinn-writ-cards");
			context.runOnClient(mc -> ((WritScreen) mc.gui.screen()).go(((WritScreen) mc.gui.screen()).writs().getFirst()));
			for (int i = 0; i < 80 && world.getServer().computeOnServer(server -> HuntTrip.quarry(player(server)) == null); i++) {
				context.waitTicks(10);
			}
			world.getServer().runOnServer(server -> {
				GreatBeast quarry = HuntTrip.quarry(player(server));
				check(quarry != null && quarry.getType() == Writ.of(Writ.now()).quarry().type() && Frenzy.of(quarry) == 1, "its quarry is about: " + quarry);
				quarry.hurtServer(player(server).level(), player(server).damageSources().playerAttack(player(server)), 50000.0F);
			});
			context.waitTicks(20);
			world.getServer().runOnServer(server -> check(Writ.done(player(server), Writ.now()), "and the writ is done"));
			context.runOnClient(mc -> mc.gui.setScreen(new WritScreen(mc.player.blockPosition(), Writ.now())));
			context.waitTicks(3);
			context.takeScreenshot("mistinn-writ-done");
			long done = context.computeOnClient(mc -> mc.gui.screen().children().stream().filter(each -> each instanceof Button button && !button.active).count());
			check(done == 1L, "one card is done and the other is not");
		}
	}

	private static int lines(final Minecraft mc, final String words) {
		return mc.font.getSplitter().splitLines(FormattedText.of(words), WritScreen.LINE, Style.EMPTY).size();
	}

	private static void press(final ClientGameTestContext context, final String key) {
		String words = context.computeOnClient(mc -> net.minecraft.network.chat.Component.translatable(key).getString());
		context.runOnClient(mc -> mc.gui.screen().children().stream().filter(each -> each instanceof Button button && button.getMessage().getString().equals(words))
			.findFirst().ifPresent(each -> ((Button) each).onPress(null)));
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void check(final boolean condition, final String message) {
		if (!condition) {
			throw new AssertionError("failed: " + message);
		}
		System.out.println("[mistinn writ] ok: " + message);
	}
}
