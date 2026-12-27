package life.shizune.mistinn.test;

import java.nio.file.Path;
import java.util.List;
import life.shizune.mistinn.elite.Affix;
import life.shizune.mistinn.elite.EliteService;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;

/** The red thread of one tied to another, the two that get up from one, and a torch drunk down to a glimmer. */
public final class MistinnAffixLookTest implements FabricClientGameTest {
	private static void shot(final ClientGameTestContext context, final String name) {
		context.takeScreenshot(TestScreenshotOptions.of(name).disableCounterPrefix().withSize(1280, 720).withDestinationDir(Path.of("affix-shots")));
	}

	private static void run(final TestSingleplayerContext world, final String... lines) {
		for (String line : lines) {
			world.getServer().runCommand(line);
		}
	}

	private static void title(final TestSingleplayerContext world, final Affix affix) {
		world.getServer().runOnServer(server -> {
			for (Mob mob : server.overworld().getEntitiesOfClass(Mob.class, new AABB(-20.0, 195.0, -20.0, 20.0, 215.0, 20.0), mob -> mob.entityTags().contains("elite"))) {
				EliteService.make(mob, List.of(affix));
			}
		});
	}

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			run(world, "gamerule spawn_mobs false", "gamerule advance_time false", "gamerule advance_weather false", "gamemode creative @a", "time set 18000",
				"fill -20 199 -20 20 199 20 stone", "tp @a 0.5 200 0.5 0 8");
			context.waitTicks(40);
			context.runOnClient(mc -> {
				if (!mc.gui.hud.isHidden()) {
					mc.gui.hud.toggle();
				}
			});
			run(world, "effect give @a night_vision infinite 0 true", "summon zombie -1.5 200 5.5 {NoAI:1b,Silent:1b,Tags:[elite],Rotation:[180f,0f]}",
				"summon skeleton 3.5 200 7.5 {NoAI:1b,Silent:1b,Rotation:[180f,0f]}");
			title(world, Affix.FATEBOUND);
			context.waitTicks(37);
			shot(context, "thread");
			context.waitTicks(4);
			shot(context, "thread-later");
			run(world, "damage @e[type=skeleton,limit=1] 500 minecraft:player_attack by @p");
			context.waitTicks(3);
			shot(context, "thread-snaps");
			run(world, "kill @e[type=!player]");
			context.waitTicks(30);
			run(world, "summon husk 0.5 200 5.5 {Silent:1b,Tags:[elite],Rotation:[180f,0f],equipment:{mainhand:{id:\"minecraft:iron_sword\",count:1}}}");
			title(world, Affix.CLOVEN);
			context.waitTicks(5);
			run(world, "damage @e[type=husk,limit=1] 500 minecraft:player_attack by @p");
			context.waitTicks(12);
			shot(context, "cloven-falls");
			for (int i = 0; i < 4; i++) {
				context.waitTicks(3);
				shot(context, "cloven-" + i);
			}
			int halves = world.getServer().computeOnServer(server -> server.overworld().getEntitiesOfClass(Mob.class, new AABB(-20.0, 195.0, -20.0, 20.0, 215.0, 20.0), Entity::isAlive).size());
			if (halves != 2) {
				throw new AssertionError("two get up: " + halves);
			}
			run(world, "kill @e[type=!player]", "effect clear @a", "item replace entity @a weapon.mainhand with minecraft:torch");
			context.waitTicks(40);
			shot(context, "torch-alone");
			run(world, "summon zombie 0.5 200 5.0 {NoAI:1b,Silent:1b,Tags:[elite],Rotation:[180f,0f]}");
			title(world, Affix.GLOOMFED);
			context.waitTicks(30);
			shot(context, "torch-drunk");
			run(world, "setblock 1 200 4 torch");
			context.waitTicks(30);
			shot(context, "torch-set-down");
		}
	}
}
