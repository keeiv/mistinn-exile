package life.shizune.mistinn.test;

import life.shizune.mistinn.client.anim.HeavyClient;
import life.shizune.mistinn.client.gear.FlashBlindClient;
import life.shizune.mistinn.client.gear.FlashbangClient;
import life.shizune.mistinn.gear.FlashBlind;
import life.shizune.mistinn.gear.Flashbang;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.ServerLevelData;

/**
 * A world that has been played for a hundred and thirty hours moves as smoothly as a new one. Its age is a number so long
 * that, made a float, it cannot tell two parts of the same tick apart: whatever was drawn by it stood still for a whole tick
 * and then jumped, however many frames there were in between.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnOldClockTest implements FabricClientGameTest {
	/** A hundred and thirty hours, in ticks. */
	private static final long OLD = 130L * 72000L;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getServer().runOnServer(server -> ((ServerLevelData) server.overworld().getLevelData()).setGameTime(OLD));
			context.waitFor(mc -> mc.level != null && mc.level.getGameTime() >= OLD, 100);

			// the flash, on its way out
			context.runOnClient(mc -> FlashbangClient.flash(mc, new Flashbang.FlashPayload(1.0F, 60, false)));
			context.waitTicks(30);
			goesOn(context, "a flash fades", (mc, partial) -> -FlashbangClient.now(mc, partial));

			// the arm of somebody at the end of a charge
			context.runOnClient(mc -> HeavyClient.strike(mc.player.getId(), WeaponStyle.SLASH, 1.0F));
			goesOn(context, "the clock a charged arm trembles by", (mc, partial) -> HeavyClient.sample(mc.player, partial).time());

			// sight coming back
			world.getServer().runOnServer(server -> {
				ServerPlayer hunter = server.getPlayerList().getPlayers().getFirst();
				hunter.setAttached(FlashBlind.UNTIL, hunter.level().getGameTime() + FlashBlind.RECOVER / 2);
			});
			context.waitTicks(5);
			goesOn(context, "sight comes back", (mc, partial) -> -FlashBlindClient.dark(partial));
		}
	}

	/** What is drawn at some part of a tick. */
	private interface Drawn {
		float at(Minecraft mc, float partial);
	}

	/** It has come further at each quarter of one and the same tick, by about as much every time. */
	private static void goesOn(final ClientGameTestContext context, final String what, final Drawn drawn) {
		float[] at = context.computeOnClient(mc -> new float[] {drawn.at(mc, 0.0F), drawn.at(mc, 0.25F), drawn.at(mc, 0.5F), drawn.at(mc, 0.75F)});
		float whole = at[3] - at[0];
		for (int i = 1; i < at.length; i++) {
			float step = at[i] - at[i - 1];
			if (!(step > whole * 0.2F && step < whole * 0.5F)) {
				throw new AssertionError(what + " in jerks in an old world: " + java.util.Arrays.toString(at));
			}
		}
	}
}
