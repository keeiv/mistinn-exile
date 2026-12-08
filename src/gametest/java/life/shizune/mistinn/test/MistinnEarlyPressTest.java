package life.shizune.mistinn.test;

import com.mojang.blaze3d.platform.InputConstants;
import life.shizune.mistinn.client.combat.ParryClient;
import life.shizune.mistinn.client.move.RollClient;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.weapon.ParryService;
import life.shizune.mistinn.weapon.WeaponMaterial;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

/**
 * A key pressed a moment too early is answered, with the real keys: the dodge pressed in the air rolls on landing, and
 * the guard or a swing pressed at the end of a roll comes after it (the guard on the server too). Pressed long before, it is not.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnEarlyPressTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("gamemode survival @a");
			world.getServer().runCommand("gamerule spawn_mobs false");
			world.getServer().runCommand("gamerule fall_damage false");
			world.getServer().runOnServer(server -> player(server).setItemInHand(InteractionHand.MAIN_HAND,
				new ItemStack(MistinnItems.WEAPONS.get(WeaponStyle.SLASH).get(WeaponMaterial.IRON))));
			world.getServer().runCommand("fill ~-12 199 ~-12 ~12 199 ~12 smooth_stone");

			drop(context, world, 8.0);
			context.getInput().pressKey(InputConstants.KEY_LALT);
			check(!rolls(context, 12), "pressed long before landing, the dodge is let go");
			context.waitTicks(30);

			drop(context, world, 0.9);
			context.getInput().pressKey(InputConstants.KEY_LALT);
			check(!context.computeOnClient(mc -> mc.player.onGround()), "still in the air as the dodge is pressed");
			check(rolls(context, 10), "pressed just before landing, it rolls as the feet touch down");

			// near the end of the roll, the guard
			until(context, 0.75F);
			context.getInput().pressKey(InputConstants.KEY_Z);
			boolean up = false;
			boolean known = false;
			for (int t = 0; t < 12; t++) {
				context.waitTick();
				up |= context.computeOnClient(mc -> ParryClient.sample(mc.player.getId()) != null);
				known |= world.getServer().computeOnServer(server -> ParryService.guarding(player(server)));
			}
			check(up && known, "pressed at the end of a roll, the guard goes up after it: seen " + up + ", on the server " + known);

			// a roll, and the swing pressed before it is over
			context.waitTicks(30);
			context.runOnClient(mc -> mc.player.setXRot(-30.0F));
			context.getInput().pressKey(InputConstants.KEY_LALT);
			check(rolls(context, 4), "a roll");
			until(context, 0.75F);
			context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
			check(context.computeOnClient(mc -> !mc.player.isSwinging()), "no swing in the roll itself");
			boolean swung = false;
			for (int t = 0; t < 8; t++) {
				context.waitTick();
				swung |= context.computeOnClient(mc -> mc.player.isSwinging() && RollClient.sample(mc.player.getId()) == null);
			}
			check(swung, "pressed at the end of a roll, the swing comes straight out of it");
		}
	}

	private static void drop(final ClientGameTestContext context, final TestSingleplayerContext world, final double height) {
		world.getServer().runOnServer(server -> player(server).teleportTo(player(server).getX(), 200.0 + height, player(server).getZ()));
		context.waitTicks(2);
	}

	/** Waits until the roll is this far through. */
	private static void until(final ClientGameTestContext context, final float through) {
		for (int t = 0; t < 20 && context.computeOnClient(mc -> {
			RollClient.Pose pose = RollClient.sample(mc.player.getId());
			return pose != null && pose.t() < through;
		}); t++) {
			context.waitTick();
		}
	}

	private static boolean rolls(final ClientGameTestContext context, final int ticks) {
		for (int t = 0; t < ticks; t++) {
			if (context.computeOnClient(mc -> RollClient.sample(mc.player.getId()) != null)) {
				return true;
			}
			context.waitTick();
		}
		return false;
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void check(final boolean ok, final String what) {
		if (!ok) {
			throw new AssertionError("failed: " + what);
		}
		System.out.println("[mistinn early] ok: " + what);
	}
}
