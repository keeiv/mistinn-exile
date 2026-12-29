package life.shizune.mistinn.test;

import java.nio.file.Path;
import life.shizune.mistinn.client.hunt.TracksClient;
import life.shizune.mistinn.client.wild.Footprints;
import life.shizune.mistinn.hunt.GreatBeast;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Walks a hunter and one of each kind over sand, snow, mud and salt: each leaves its own tracks, none on hard ground, and the rain takes them. */
public final class MistinnPrintsLookTest implements FabricClientGameTest {
	private static final String[] WALKERS = {"cow", "wolf", "chicken", "mistinn:salt_crab", "mistinn:stormhide", "mistinn:frostmane"};

	private static void shot(final ClientGameTestContext context, final String name) {
		context.waitTicks(20);
		context.takeScreenshot(TestScreenshotOptions.of(name).disableCounterPrefix().withSize(1280, 720).withDestinationDir(Path.of("prints-shots")));
	}

	private static void check(final boolean ok, final String what) {
		if (!ok) {
			throw new AssertionError(what);
		}
	}

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			for (String line : new String[] {"gamerule spawn_mobs false", "gamerule advance_time false", "gamerule advance_weather false", "gamemode creative @a", "time set 4000",
				"fill -16 198 -4 16 198 28 stone", "fill -16 199 -4 -9 199 28 snow_block", "fill -8 199 -4 0 199 28 sand", "fill 1 199 -4 8 199 28 mistinn:salt_crust",
				"fill 9 199 -4 16 199 28 mud", "tp @a -4.5 200 0.5 0 0"}) {
				world.getServer().runCommand(line);
			}
			context.waitTicks(40);
			context.getInput().holdKeyFor(options -> options.keyUp, 50);
			int walked = context.computeOnClient(mc -> Footprints.count());
			check(walked >= 8, "a hunter leaves one a stride on the sand: " + walked);
			for (int i = 0; i < WALKERS.length; i++) {
				world.getServer().runCommand("summon " + WALKERS[i] + " " + new double[] {-14.5, -10.5, -6.5, 2.5, 5.5, 12.5}[i] + " 200 1 {NoAI:1b,Tags:[\"walker\"],Invulnerable:1b}");
			}
			context.waitTicks(10);
			for (int step = 0; step < 130; step++) {
				world.getServer().runOnServer(server -> {
					for (Entity body : server.overworld().getEntitiesOfClass(Mob.class, new AABB(-20.0, 195.0, -10.0, 20.0, 210.0, 40.0), mob -> mob.entityTags().contains("walker"))) {
						Vec3 at = body.position();
						body.setPos(at.x, 200.0 - (at.x > 9.0 ? 0.125 : 0.0), at.z + 0.16);
						body.setOnGround(true);
						if (body instanceof GreatBeast beast) {
							beast.ailments().tracks().walks(server.overworld());
						}
					}
				});
				context.waitTick();
			}
			context.waitTicks(30);
			int heavy = context.computeOnClient(mc -> TracksClient.count());
			check(heavy >= 10, "the great beasts leave their own: " + heavy);
			world.getServer().runCommand("tp @a -9.5 206 7 0 62");
			shot(context, "left");
			world.getServer().runCommand("tp @a 7.5 206 7 0 62");
			shot(context, "right");
			world.getServer().runCommand("tp @a -4.5 200 1.5 0 48");
			shot(context, "own");
			int before = context.computeOnClient(mc -> Footprints.count());
			world.getServer().runCommand("fill -16 199 -4 0 199 28 stone");
			context.waitTicks(20);
			int after = context.computeOnClient(mc -> Footprints.count());
			check(after < before, "where the ground is gone the tracks are gone: " + before + " to " + after);
			world.getServer().runCommand("weather rain");
			context.waitTicks(520);
			int washed = context.computeOnClient(mc -> Footprints.count());
			check(washed == 0, "and the rain takes the rest: " + washed);
		}
	}
}
