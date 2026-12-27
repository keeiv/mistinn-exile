package life.shizune.mistinn.test;

import java.nio.file.Path;
import java.util.List;
import life.shizune.mistinn.client.wild.BloodTrail;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** What is badly hurt limps past beside one of its kind that is not, and bleeds where it went. */
public final class MistinnLimpLookTest implements FabricClientGameTest {
	private static final List<String> WALKERS = List.of("zombie", "vindicator", "piglin", "spider", "hoglin", "ravager");

	private static void shot(final ClientGameTestContext context, final String name) {
		context.takeScreenshot(TestScreenshotOptions.of(name).disableCounterPrefix().withSize(1280, 720).withDestinationDir(Path.of("limp-shots")));
	}

	private static void run(final TestSingleplayerContext world, final String... lines) {
		for (String line : lines) {
			world.getServer().runCommand(line);
		}
	}

	private static void walk(final ClientGameTestContext context, final TestSingleplayerContext world, final int ticks, final double pace) {
		for (int i = 0; i < ticks; i++) {
			world.getServer().runOnServer(server -> {
				for (Mob mob : server.overworld().getEntitiesOfClass(Mob.class, new AABB(-40.0, 195.0, -10.0, 40.0, 215.0, 30.0))) {
					Vec3 at = mob.position();
					mob.setPos(at.x + pace, at.y, at.z);
					mob.setOnGround(true);
				}
			});
			context.waitTick();
		}
	}

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			run(world, "gamerule spawn_mobs false", "gamerule advance_time false", "gamerule advance_weather false", "gamemode spectator @a", "time set 18000",
				"effect give @a night_vision infinite 0 true",
				"fill -30 199 -6 30 199 24 stone", "fill -30 199 9 30 199 24 snow_block", "tp @a 0.5 199.6 0.5 0 8");
			context.waitTicks(40);
			context.runOnClient(mc -> {
				if (!mc.gui.hud.isHidden()) {
					mc.gui.hud.toggle();
				}
			});
			for (String kind : WALKERS) {
				double wide = kind.equals("ravager") ? 2.0 : 0.0;
				for (int lane = 0; lane < 2; lane++) {
					run(world, "summon " + kind + " " + (-3.0 - lane * 0.4) + " 200 " + (3.6 + wide + lane * (1.9 + wide)) + " {NoAI:1b,Silent:1b,Rotation:[-90f,0f],IsImmuneToZombification:1b,"
						+ (lane == 0 ? "Health:3f" : "") + "}");
				}
				walk(context, world, 14, 0.1);
				for (int i = 0; i < 8; i++) {
					walk(context, world, 3, 0.1);
					shot(context, kind + "-side-" + i);
				}
				// from in front, going back before them
				for (int i = 0; i < 9; i++) {
					run(world, "tp @a " + (4.2 + wide + i * 0.3) + " 199.7 " + (4.55 + wide * 1.5) + " 90 6");
					walk(context, world, 3, 0.1);
					if (i > 0) {
						shot(context, kind + "-front-" + (i - 1));
					}
				}
				context.waitTicks(20);
				shot(context, kind + "-stands");
				run(world, "tp @a 0.5 199.6 0.5 0 8");
				run(world, "kill @e[type=!player]");
				context.waitTicks(30);
			}
			int before = context.computeOnClient(mc -> BloodTrail.count());
			run(world, "summon vindicator -12 200 5 {NoAI:1b,Silent:1b,Rotation:[-90f,0f],Health:2f}", "summon wolf -12 200 12 {NoAI:1b,Silent:1b,Rotation:[-90f,0f],Health:1f}",
				"summon skeleton -12 200 8 {NoAI:1b,Silent:1b,Rotation:[-90f,0f],Health:1f}", "tp @a 0.5 205 1.5 0 48");
			walk(context, world, 60, 0.12);
			walk(context, world, 35, 0.28);
			context.waitTicks(20);
			shot(context, "trail");
			run(world, "tp @a 3.5 200 2.5 0 40");
			context.waitTicks(10);
			shot(context, "trail-near");
			int trail = context.computeOnClient(mc -> BloodTrail.count());
			if (trail - before < 12) {
				throw new AssertionError("the hurt ones leave a trail: " + before + " to " + trail);
			}
			run(world, "weather rain");
			context.waitTicks(420);
			int washed = context.computeOnClient(mc -> BloodTrail.count());
			if (washed > 12) {
				throw new AssertionError("and the rain takes it: " + washed);
			}
		}
	}
}
