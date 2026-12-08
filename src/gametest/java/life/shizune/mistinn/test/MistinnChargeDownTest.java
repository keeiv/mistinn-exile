package life.shizune.mistinn.test;

import life.shizune.mistinn.client.anim.HeavyClient;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.weapon.HeavyService;
import life.shizune.mistinn.weapon.WeaponMaterial;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

/**
 * A charge given up is let down, not dropped: with the war hammer drawn right back and the charge broken, the weapon
 * comes back to rest over several ticks. Let go part drawn, the strike starts from as far as it was drawn. Pictures of
 * both in the hunter's own view.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnChargeDownTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("time set 6000");
			world.getServer().runCommand("gamemode survival @a");
			world.getServer().runCommand("gamerule spawn_mobs false");
			world.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst().setItemInHand(InteractionHand.MAIN_HAND,
				new ItemStack(MistinnItems.WEAPONS.get(WeaponStyle.SMASH).get(WeaponMaterial.IRON))));
			context.waitTicks(20);

			// drawn right back, then broken as a guard or a stagger breaks it
			context.getInput().holdKey(options -> options.keyUse);
			context.waitTicks(40);
			float drawn = turned(context);
			check(Math.abs(drawn) > 60.0F, "the hammer is drawn right back: " + drawn);
			context.getInput().releaseKey(options -> options.keyUse);
			context.runOnClient(mc -> HeavyService.breakCharge(mc.player));
			float last = drawn;
			int between = 0;
			for (int t = 0; t < 12; t++) {
				picture(context, "broken", t);
				context.waitTick();
				float now = turned(context);
				check(Math.abs(now) <= Math.abs(last) + 0.01F, "it only comes down: " + last + " -> " + now);
				between += Math.abs(now) > 1.0F && Math.abs(now) < Math.abs(drawn) - 1.0F ? 1 : 0;
				last = now;
			}
			check(between >= 2 && last == 0.0F, "the charge broken, it is let down over some ticks: seen on the way " + between + " times, at " + last + " after");
			context.waitTicks(20);

			// let go part drawn: the strike starts where the weapon was
			context.getInput().holdKey(options -> options.keyUse);
			float share = 0.0F;
			for (int t = 0; t < 60 && share < 0.4F; t++) {
				context.waitTick();
				share = context.computeOnClient(mc -> {
					HeavyClient.Pose pose = HeavyClient.sample(mc.player, 0.0F);
					return pose == null ? 0.0F : pose.charge();
				});
			}
			float part = share;
			for (WeaponStyle style : WeaponStyle.values()) {
				float off = context.computeOnClient(mc -> {
					float most = 0.0F;
					for (String track : HeavyClient.strikeClip(style).tracks("first_person")) {
						most = Math.max(most, Math.abs(at(new HeavyClient.Pose(HeavyClient.Phase.CHARGE, style, part, part, 0.0F), track)
							- at(new HeavyClient.Pose(HeavyClient.Phase.STRIKE, style, 0.0F, part, 0.0F), track)));
					}
					return most;
				});
				check(off < 5.0F, style + ": let go at " + part + ", the strike starts within " + off + " of where the weapon was");
			}
			context.getInput().releaseKey(options -> options.keyUse);
			for (int t = 0; t < 10; t++) {
				picture(context, "part", t);
				context.waitTick();
			}
		}
	}

	private static void picture(final ClientGameTestContext context, final String what, final int t) {
		context.takeScreenshot(TestScreenshotOptions.of("charge-" + what + "-" + (t < 10 ? "0" : "") + t).disableCounterPrefix());
	}

	private static float at(final HeavyClient.Pose pose, final String track) {
		return HeavyClient.clip(pose).at("first_person." + track, pose.progress());
	}

	/** How far the weapon is turned across the hunter's view, in degrees. */
	private static float turned(final ClientGameTestContext context) {
		return context.computeOnClient(mc -> {
			HeavyClient.Pose pose = HeavyClient.sample(mc.player, 0.0F);
			return pose == null ? 0.0F : at(pose, "ry");
		});
	}

	private static void check(final boolean ok, final String what) {
		if (!ok) {
			throw new AssertionError("failed: " + what);
		}
		System.out.println("[mistinn charge] ok: " + what);
	}
}
