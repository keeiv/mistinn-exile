package life.shizune.mistinn.test;

import java.util.List;
import life.shizune.mistinn.achievement.Achievement;
import life.shizune.mistinn.awakening.Awakening;
import life.shizune.mistinn.awakening.Trait;
import life.shizune.mistinn.client.hunt.UnbindingScreen;
import life.shizune.mistinn.hunt.Rageheart;
import life.shizune.mistinn.registry.BowItems;
import life.shizune.mistinn.registry.HuntBlocks;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.salt.SaltService;
import life.shizune.mistinn.weapon.WeaponMaterial;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.resources.language.ClientLanguage;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;

/** 醒刃台: opened with a liberated weapon in the hand, read, and a step taken at it; every trait's words fit in every language. */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnUnbindingScreenTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		context.runOnClient(mc -> {
			for (String code : Languages.codes(mc)) {
				ClientLanguage language = ClientLanguage.loadFrom(mc.getResourceManager(), List.of(code), false);
				for (Trait trait : Trait.values()) {
					check(language.has("trait.mistinn." + trait.id()) && language.has("trait.mistinn." + trait.id() + ".desc.bow"), code + " " + trait + " is told");
					for (String reading : List.of("", ".longsword", ".bow")) {
						// a long sword has words of its own only where it reads a trait another way
						FormattedText told = FormattedText.of(language.getOrDefault("trait.mistinn." + trait.id() + ".desc" + reading, ""));
						int lines = mc.font.getSplitter().splitLines(told, UnbindingScreen.PAGE, net.minecraft.network.chat.Style.EMPTY).size();
						check(lines <= UnbindingScreen.LINES, code + " " + trait + reading + " fits: " + lines + " lines");
					}
				}
			}
		});
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("gamerule spawn_mobs false");
			world.getServer().runCommand("time set noon");
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				player.setGameMode(GameType.SURVIVAL);
				player.level().setBlockAndUpdate(player.blockPosition().offset(0, 1, 2), HuntBlocks.UNBINDING_STAND.defaultBlockState());
				player.connection.teleport(player.getBlockX() + 0.5, player.getY(), player.getBlockZ() + 0.5, 0.0F, 4.0F);
				ItemStack weapon = new ItemStack(MistinnItems.WEAPONS.get(WeaponStyle.CLEAVE).get(WeaponMaterial.LIBERATED));
				Awakening.choose(weapon, Trait.ROOTED);
				Awakening.choose(weapon, Trait.AFTERSHOCK);
				player.setItemInHand(InteractionHand.MAIN_HAND, weapon);
				SaltService.set(player, 6000);
				for (Rageheart heart : Rageheart.values()) {
					player.getInventory().add(new ItemStack(heart.item(), 2));
				}
			});
			context.waitTicks(15);
			context.takeScreenshot("mistinn-unbinding-stand");
			context.getInput().pressKey(options -> options.keyUse);
			context.waitTicks(8);
			check(context.computeOnClient(mc -> mc.gui.screen() instanceof UnbindingScreen), "a hand on the stand opens it");
			context.takeScreenshot("mistinn-unbinding-third");
			context.runOnClient(mc -> ((UnbindingScreen) mc.gui.screen()).pick(Trait.MOUNTAIN_BREAKER));
			context.waitTicks(2);
			context.takeScreenshot("mistinn-unbinding-closed");
			context.runOnClient(mc -> ((UnbindingScreen) mc.gui.screen()).pick(Trait.MARROW_QUAKE));
			context.runOnClient(mc -> mc.gui.screen().children().stream().filter(each -> each instanceof Button).forEach(each -> ((Button) each).onPress(null)));
			context.waitTicks(8);
			context.takeScreenshot("mistinn-unbinding-taken");
			world.getServer().runOnServer(server -> {
				List<Trait> traits = Awakening.traits(player(server).getMainHandItem());
				check(traits.equals(List.of(Trait.ROOTED, Trait.AFTERSHOCK, Trait.MARROW_QUAKE)), "the third step is taken: " + traits);
				check(SaltService.get(player(server)) == 1000 + Achievement.UNBOUND.reward, "and paid for: " + SaltService.get(player(server)));
				ItemStack bow = new ItemStack(BowItems.HUNTING_BOWS.get(WeaponMaterial.LIBERATED));
				Awakening.choose(bow, Trait.BORROWED_FORCE);
				player(server).setItemInHand(InteractionHand.MAIN_HAND, bow);
				player(server).closeContainer();
			});
			context.setScreen(() -> null);
			context.waitTicks(4);
			context.getInput().pressKey(options -> options.keyUse);
			context.waitTicks(8);
			check(context.computeOnClient(mc -> mc.gui.screen() instanceof UnbindingScreen), "a bow opens it too");
			context.runOnClient(mc -> ((UnbindingScreen) mc.gui.screen()).pick(Trait.UNRIVETER));
			context.waitTicks(2);
			context.takeScreenshot("mistinn-unbinding-bow");
		}
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void check(final boolean condition, final String message) {
		if (!condition) {
			throw new AssertionError("failed: " + message);
		}
		System.out.println("[mistinn unbinding] ok: " + message);
	}
}
