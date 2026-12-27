package life.shizune.mistinn.test;

import java.nio.file.Path;
import life.shizune.mistinn.client.wild.EyeShine;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;

/** Beasts' eyes give back a lantern's light in the dark, only while it is carried and they look this way. */
public final class MistinnEyesLookTest implements FabricClientGameTest {
	private static final String[] KINDS = {"cow", "sheep", "goat", "horse", "donkey", "fox", "wolf", "cat", "ocelot", "mistinn:jade_antelope", "mistinn:crystal_sheep", "zombie"};

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			for (String line : new String[] {"gamerule spawn_mobs false", "gamerule advance_time false", "gamerule advance_weather false", "gamemode creative @a", "time set 18000",
				"fill -16 199 -4 16 199 30 grass_block", "tp @a 0.5 200 0.5 0 5", "difficulty normal"}) {
				world.getServer().runCommand(line);
			}
			for (int i = 0; i < KINDS.length; i++) {
				int row = i / 6;
				world.getServer().runCommand("summon " + KINDS[i] + " " + (i % 6 * 2.2 - 5.0) + " 200 " + (7 + row * 7) + " {NoAI:1b,Rotation:[180f,0f],Tags:[\"beast\"]}");
			}
			context.waitTicks(200);
			picture(context, "eyes-no-light");
			check(shines(context, EntityTypes.COW) == 0.0F, "no light, no shine");
			world.getServer().runCommand("item replace entity @a weapon.mainhand with lantern");
			context.waitTicks(30);
			picture(context, "eyes-lantern");
			check(shines(context, EntityTypes.COW) > 0.3F, "a cow's eyes shine: " + shines(context, EntityTypes.COW));
			check(shines(context, EntityTypes.WOLF) > 0.3F, "a wolf's eyes shine: " + shines(context, EntityTypes.WOLF));
			check(shines(context, EntityTypes.ZOMBIE) == 0.0F, "a zombie's do not");
			world.getServer().runCommand("execute as @e[tag=beast] at @s run tp @s ~ ~ ~9");
			context.waitTicks(20);
			picture(context, "eyes-far");
			world.getServer().runCommand("execute as @e[tag=beast] at @s run tp @s ~ ~ ~ 0 0");
			context.waitTicks(20);
			check(shines(context, EntityTypes.COW) == 0.0F, "none while it looks away");
			world.getServer().runCommand("execute as @e[tag=beast] at @s run tp @s ~ ~ ~ 180 0");
			world.getServer().runCommand("time set 6000");
			context.waitTicks(40);
			check(shines(context, EntityTypes.COW) == 0.0F, "none by day");
		}
	}

	private static float shines(final ClientGameTestContext context, final EntityType<?> type) {
		return context.computeOnClient(mc -> {
			for (Entity entity : mc.level.entitiesForRendering()) {
				if (entity.getType() == type) {
					return of(mc, entity);
				}
			}
			throw new AssertionError("no " + type);
		});
	}

	private static float of(final Minecraft mc, final Entity entity) {
		LivingEntityRenderState state = (LivingEntityRenderState) mc.getEntityRenderDispatcher().extractEntity(entity, 1.0F);
		Float shine = state.getData(EyeShine.KEY);
		return shine == null ? 0.0F : shine;
	}

	private static void picture(final ClientGameTestContext context, final String name) {
		context.takeScreenshot(TestScreenshotOptions.of(name).disableCounterPrefix().withSize(1280, 720).withDestinationDir(Path.of("eyes-shots")));
	}

	private static void check(final boolean holds, final String what) {
		if (!holds) {
			throw new AssertionError(what);
		}
	}
}
