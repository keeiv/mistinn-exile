package life.shizune.mistinn.test;

import java.nio.file.Path;
import life.shizune.mistinn.enemy.NoiseService;
import life.shizune.mistinn.wild.DozeGoal;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** A herd on its own at midnight lies down and shuts its eyes; steps, a prowler and a loud noise get it up, and by day it is up anyway. */
public final class MistinnDozeLookTest implements FabricClientGameTest {
	private static final AABB PEN = new AABB(-12.0, 198.0, -12.0, 12.0, 204.0, 12.0);

	private static void shot(final ClientGameTestContext context, final String name) {
		context.takeScreenshot(TestScreenshotOptions.of(name).disableCounterPrefix().withSize(1280, 720).withDestinationDir(Path.of("doze-shots")));
	}

	private static void check(final boolean ok, final String what) {
		if (!ok) {
			throw new AssertionError(what);
		}
	}

	private static int down(final TestSingleplayerContext world) {
		return world.getServer().computeOnServer(server -> server.overworld().getEntitiesOfClass(Mob.class, PEN, DozeGoal::asleep).size());
	}

	/** Waits until this many or fewer, or this many or more, lie down. */
	private static void until(final ClientGameTestContext context, final TestSingleplayerContext world, final int want, final boolean more, final int within, final String what) {
		int last = 0;
		for (int i = 0; i < within; i += 10) {
			last = down(world);
			if (more ? last >= want : last <= want) {
				return;
			}
			context.waitTicks(10);
		}
		check(false, what + ": " + last);
	}

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			for (String line : new String[] {"gamerule spawn_mobs false", "gamerule advance_time false", "gamemode spectator @a", "time set 18000",
				"fill -12 198 -12 12 199 12 grass_block", "fill -12 200 -12 12 201 12 oak_fence hollow", "fill -11 200 -11 11 201 11 air", "tp @a 0.5 202.5 -9.5 0 25",
				"effect give @a night_vision infinite 0 true"}) {
				world.getServer().runCommand(line);
			}
			String[] herd = {"cow", "cow", "sheep", "sheep", "pig", "pig", "chicken", "chicken"};
			for (int i = 0; i < herd.length; i++) {
				world.getServer().runCommand("summon " + herd[i] + " " + (i % 4 * 2.4 - 3.4) + " 200 " + (i / 4 * 3 - 4) + (i % 2 == 1 ? " {Rotation:[140f,0f]}" : " {Rotation:[-150f,0f]}"));
			}
			world.getServer().runCommand("summon cow 5.5 200 -2.5 {Age:-24000}");
			world.getServer().runCommand("summon sheep -6.5 200 -2.5 {Age:-24000}");
			until(context, world, 1, true, 1200, "one lies down in the dark");
			for (int i = 0; i < 4; i++) {
				context.waitTicks(9);
				shot(context, "going-" + i);
			}
			until(context, world, 10, true, 2400, "all of them lie down in the end");
			context.waitTicks(50);
			shot(context, "asleep");
			for (String kind : new String[] {"cow", "sheep", "pig", "chicken"}) {
				Vec3 at = world.getServer().computeOnServer(server -> server.overworld()
					.getEntitiesOfClass(Mob.class, PEN, mob -> net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).getPath().equals(kind) && !mob.isBaby())
					.stream().map(mob -> mob.position().add(mob.getForward().scale(2.4)).add(mob.getForward().yRot(1.2F).scale(1.1))).findFirst().orElseThrow());
				world.getServer().runCommand("execute as @a at @s run tp @s " + at.x + " 200.2 " + at.z + " facing entity @n[type=" + kind + ",x=0,y=200,z=0,distance=..20] feet");
				world.getServer().runCommand("execute as @a at @s run tp @s ~ ~ ~ facing entity @n[type=" + kind + "] feet");
				context.waitTicks(25);
				shot(context, "close-" + kind);
			}
			// someone walks in
			int asleep = down(world);
			check(asleep == 10, "one who is not there wakes nobody: " + asleep);
			world.getServer().runCommand("summon husk 0.5 200 -8.5 {NoAI:1b,Silent:1b}");
			until(context, world, 5, false, 100, "a prowler has them up");
			world.getServer().runCommand("kill @e[type=husk]");
			until(context, world, 8, true, 3000, "and they lie down again once it is gone");
			world.getServer().runOnServer(server -> NoiseService.hear(server.overworld(), new Vec3(0.0, 200.0, 0.0), 30.0));
			until(context, world, 0, false, 60, "a loud noise has every one of them up");
			world.getServer().runCommand("time set 2000");
			context.waitTicks(600);
			check(down(world) == 0, "and by day none sleeps");
		}
	}
}
