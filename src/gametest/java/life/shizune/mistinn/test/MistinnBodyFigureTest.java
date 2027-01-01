package life.shizune.mistinn.test;

import java.util.List;
import life.shizune.mistinn.body.Body;
import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.body.IronLimbs;
import life.shizune.mistinn.body.LostLimbs;
import life.shizune.mistinn.body.WoundService;
import life.shizune.mistinn.body.Wounds;
import life.shizune.mistinn.client.grid.BodyColumn;
import life.shizune.mistinn.client.grid.HunterScreen;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.resources.language.ClientLanguage;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.GameType;
import static life.shizune.mistinn.test.MistinnClientGameTest.check;

/** The figure that tells how each part of the body is: photographed beside the hotbar and in the pack, whole, worn, wounded, treated and maimed. */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnBodyFigureTest implements FabricClientGameTest {
	private static final Wounds.Wound NONE = Wounds.Wound.NONE;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		context.runOnClient(mc -> {
			for (String code : Languages.codes(mc)) {
				ClientLanguage language = ClientLanguage.loadFrom(mc.getResourceManager(), List.of(code), false);
				for (BodyPart part : BodyPart.values()) {
					String name = language.getOrDefault("gui.mistinn.part." + part.id);
					check(mc.font.width(name) + BodyColumn.PICTURES + mc.font.width("120") <= BodyColumn.ROOM, code + " leaves room for two wounds and a number beside: " + name);
				}
			}
		});
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("gamerule spawn_mobs false");
			world.getServer().runCommand("gamerule advance_time false");
			world.getServer().runCommand("time set 1000");
			this.shown(context, world, "whole", Body.FULL, Wounds.NONE, 0, 0);
			this.shown(context, world, "worn", body(66.0F, 40.0F, 52.0F, 20.0F, 30.0F, 9.0F), Wounds.NONE, 0, 0);
			this.shown(context, world, "wounded", body(70.0F, 34.0F, 48.0F, 26.0F, 60.0F, 18.0F), Wounds.NONE
				.with(BodyPart.HEAD, NONE.bleeding(true)).with(BodyPart.TORSO, NONE.bleeding(true).fractured(true)).with(BodyPart.LEFT_ARM, NONE.fractured(true))
				.with(BodyPart.RIGHT_ARM, NONE.bleeding(true)).with(BodyPart.LEFT_LEG, NONE.bleeding(true)).with(BodyPart.RIGHT_LEG, NONE.fractured(true)), 0, 0);
			this.treated(context, world);
			this.shown(context, world, "spent", body(0.0F, 44.0F, 70.0F, 80.0F, 0.0F, 80.0F), Wounds.NONE, 0, 0);
			this.shown(context, world, "maimed", body(80.0F, 44.0F, 0.0F, 80.0F, 80.0F, 80.0F), Wounds.NONE,
				1 << BodyPart.LEFT_ARM.ordinal() | 1 << BodyPart.RIGHT_LEG.ordinal(), 1 << BodyPart.RIGHT_LEG.ordinal());
			this.lent(context, world, 16.0F);
			this.lent(context, world, 6.0F);
			this.lent(context, world, 0.0F);
		}
	}

	/** Life lent by a golden apple: a shell about the figure, as high as there is of it left, and none once it is gone. */
	private void lent(final ClientGameTestContext context, final TestSingleplayerContext world, final float left) {
		world.getServer().runOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 2400, 3));
			player.setAbsorptionAmount(left);
		});
		this.shown(context, world, "lent-" + (int) left, body(80.0F, 44.0F, 70.0F, 80.0F, 80.0F, 60.0F), Wounds.NONE, 0, 0);
		check(context.computeOnClient(mc -> mc.player.getAbsorptionAmount()) == left, "the hunter's own game knows how much is left: " + left);
	}

	/** Tourniquets new, ready to come off and on too long, and splints that hold. */
	private void treated(final ClientGameTestContext context, final TestSingleplayerContext world) {
		long now = world.getServer().computeOnServer(server -> server.overworld().getGameTime());
		this.shown(context, world, "treated", body(70.0F, 60.0F, 48.0F, 36.0F, 60.0F, 28.0F), Wounds.NONE
			.with(BodyPart.LEFT_ARM, NONE.bleeding(true).tourniquet(Math.max(1, now)))
			.with(BodyPart.RIGHT_ARM, NONE.fractured(true).splint(now + 6000))
			.with(BodyPart.LEFT_LEG, NONE.bleeding(true).fractured(true).tourniquet(now - WoundService.TOURNIQUET_SAFE - 40).splint(now + 6000))
			.with(BodyPart.RIGHT_LEG, NONE.bleeding(true).tourniquet(now - WoundService.TOURNIQUET_SAFE + 200)), 0, 0);
	}

	private void shown(final ClientGameTestContext context, final TestSingleplayerContext world, final String name, final Body body, final Wounds wounds, final int lost, final int iron) {
		world.getServer().runOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			player.setGameMode(GameType.SURVIVAL);
			player.setAttached(LostLimbs.LOST, lost);
			player.setAttached(IronLimbs.FITTED, iron);
			BodyService.set(player, body);
			WoundService.set(player, wounds);
		});
		context.waitTicks(4);
		context.takeScreenshot("figure-" + name + "-hud");
		context.setScreen(() -> new InventoryScreen(context.computeOnClient(mc -> mc.player)));
		context.waitTicks(3);
		context.takeScreenshot("figure-" + name + "-pack");
		if (wounds != Wounds.NONE) {
			// pointed at, the left leg says what is on it
			double[] leg = context.computeOnClient(mc -> {
				double scale = mc.getWindow().getGuiScale();
				int[] at = ((HunterScreen) mc.gui.screen()).bodyLine(BodyPart.LEFT_LEG);
				return new double[] {at[0] * scale, at[1] * scale};
			});
			context.getInput().setCursorPos(leg[0], leg[1]);
			context.waitTicks(2);
			context.takeScreenshot("figure-" + name + "-told");
			context.getInput().setCursorPos(0.0, 0.0);
		}
		context.setScreen(() -> null);
	}

	private static Body body(final float... parts) {
		Body body = Body.FULL;
		for (BodyPart part : BodyPart.values()) {
			body = body.with(part, parts[part.ordinal()]);
		}
		return body;
	}
}
