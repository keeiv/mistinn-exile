package life.shizune.mistinn.test;

import java.nio.file.Path;
import java.util.function.BiConsumer;
import life.shizune.mistinn.enemy.StaggerService;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** What each creature caught open looks like, from the blow to when it has its wits back. */
public final class MistinnMoreOpeningsLookTest implements FabricClientGameTest {
	private static void shot(final ClientGameTestContext context, final String name) {
		context.takeScreenshot(TestScreenshotOptions.of(name).disableCounterPrefix().withSize(960, 540).withDestinationDir(Path.of("more-openings")));
	}

	private static void run(final TestSingleplayerContext world, final String... lines) {
		for (String line : lines) {
			world.getServer().runCommand(line);
		}
	}

	private static void with(final TestSingleplayerContext world, final BiConsumer<Mob, ServerPlayer> what) {
		world.getServer().runOnServer(server -> {
			for (Mob mob : server.overworld().getEntitiesOfClass(Mob.class, new AABB(-10.0, 195.0, -10.0, 10.0, 215.0, 20.0))) {
				what.accept(mob, server.getPlayerList().getPlayers().getFirst());
			}
		});
	}

	/** Pictures this many ticks after one another. */
	private static void reel(final ClientGameTestContext context, final String name, final int... after) {
		for (int i = 0; i < after.length; i++) {
			context.waitTicks(after[i]);
			shot(context, name + "-" + i);
		}
	}

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			run(world, "gamerule spawn_mobs false", "gamerule advance_time false", "gamemode spectator @a", "time set 14000", "effect give @a night_vision infinite 0 true",
				"fill -12 199 -6 12 199 18 stone", "tp @a 0.5 199.8 0.5 0 22");
			context.waitTicks(40);
			context.runOnClient(mc -> {
				if (!mc.gui.hud.isHidden()) {
					mc.gui.hud.toggle();
				}
			});
			spiders(context, world);
			axes(context, world);
			beasts(context, world);
			breeze(context, world);
		}
	}

	private static void beasts(final ClientGameTestContext context, final TestSingleplayerContext world) {
		run(world, "summon ravager 1.9 200 6.5 {Rotation:[200f,0f]}", "summon hoglin -1.5 200 5 {Rotation:[160f,0f],IsImmuneToZombification:1b}");
		context.waitTicks(5);
		with(world, (mob, hunter) -> StaggerService.stagger(mob, 70, new Vec3(0.0, 0.0, 1.0), StaggerService.Way.DAZED));
		reel(context, "beast", 2, 2, 9, 8, 10, 10, 18, 4, 3);
		run(world, "kill @e[type=!player]");
		context.waitTicks(60);
	}

	private static void breeze(final ClientGameTestContext context, final TestSingleplayerContext world) {
		run(world, "summon breeze 0.5 200 3.8 {Rotation:[170f,0f]}");
		context.waitTicks(5);
		with(world, (mob, hunter) -> StaggerService.stagger(mob, 80, new Vec3(0.0, 0.0, 1.0), StaggerService.Way.WINDLESS));
		reel(context, "breeze", 2, 3, 3, 4, 30, 24, 5, 4, 8);
		run(world, "kill @e[type=!player]");
		context.waitTicks(60);
	}

	private static void axes(final ClientGameTestContext context, final TestSingleplayerContext world) {
		run(world, "fill 0 200 4 0 203 4 oak_log", "summon vindicator -0.78 200 4.5 {Rotation:[-90f,0f],equipment:{mainhand:{id:\"iron_axe\"}}}");
		context.waitTicks(5);
		with(world, (mob, hunter) -> {
			mob.setAggressive(true);
			StaggerService.stagger(mob, 60, new Vec3(1.0, 0.0, 0.0), StaggerService.Way.AXE_STUCK);
		});
		reel(context, "axe", 2, 5, 9, 14, 4, 4, 13, 3, 3);
		run(world, "fill 0 200 4 0 203 4 air", "kill @e[type=!player]");
		context.waitTicks(60);
	}

	private static void spiders(final ClientGameTestContext context, final TestSingleplayerContext world) {
		run(world, "summon spider -1.2 201.2 3.6 {Rotation:[150f,0f]}", "summon cave_spider 1.2 201.2 3.0 {Rotation:[-120f,0f]}");
		context.waitTicks(2);
		with(world, (mob, hunter) -> StaggerService.stagger(mob, 60, new Vec3(1.0, 0.0, 0.0), StaggerService.Way.ON_ITS_BACK));
		reel(context, "spider", 3, 3, 8, 22, 20, 4, 6);
		run(world, "kill @e[type=!player]");
		context.waitTicks(60);
	}
}
