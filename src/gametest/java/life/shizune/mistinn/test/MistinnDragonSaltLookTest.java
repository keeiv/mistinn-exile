package life.shizune.mistinn.test;

import java.nio.file.Path;
import life.shizune.mistinn.client.dragon.SaltFires;
import life.shizune.mistinn.dragon.DragonMove;
import life.shizune.mistinn.dragon.DragonPhase;
import life.shizune.mistinn.dragon.WhiteDragon;
import life.shizune.mistinn.registry.DragonEntities;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;

/** The salt as the white dragon sets it to burn: cracked, lit, burning, and dark again where something stood in the way. */
public final class MistinnDragonSaltLookTest implements FabricClientGameTest {
	private static WhiteDragon dragon;
	private static int waited;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		boolean hidden = context.computeOnClient(mc -> mc.gui.hud.isHidden());
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			for (String line : new String[] {"gamerule spawn_mobs false", "gamerule advance_time false", "gamerule advance_weather false", "gamemode spectator @a", "time set 18000",
				"tp @a 0.5 214.0 -40.5 0 20"}) {
				world.getServer().runCommand(line);
			}
			context.waitTicks(100);
			for (int x = -48; x < 48; x += 24) {
				for (int z = -48; z < 48; z += 24) {
					world.getServer().runCommand("fill " + x + " 199 " + z + " " + (x + 23) + " 199 " + (z + 23) + " mistinn:salt_crust");
				}
			}
			for (String at : new String[] {"15 200 24 17 205 26", "-17 200 24 -15 205 26"}) {
				world.getServer().runCommand("fill " + at + " smooth_stone");
			}
			context.waitTicks(40);
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				dragon = DragonEntities.WHITE_DRAGON.create(level, EntitySpawnReason.COMMAND);
				dragon.snapTo(0.5, 200.0, 0.5, 0.0F, 0.0F);
				level.addFreshEntity(dragon);
				dragon.light(8);
			});
			context.waitTicks(40);
			context.runOnClient(mc -> {
				if (!mc.gui.hud.isHidden()) {
					mc.gui.hud.toggle();
				}
			});
			String above = "tp @a 26 226 -8 facing 0.5 200 22";
			String hunter = "tp @a 7 200 32 facing 0.5 203 12";
			begins(context, world, DragonMove.BOW, above);
			at(context, 62, "salt-bow-cracks");
			at(context, 74, "salt-bow-whitens");
			at(context, 80, "salt-bow-runs");
			at(context, 88, "salt-bow-burns");
			at(context, 112, "salt-bow-after");
			begins(context, world, DragonMove.BOW, hunter);
			at(context, 66, "salt-bow-hunter-cracks");
			at(context, 88, "salt-bow-hunter-burns");
			begins(context, world, DragonMove.LIGHT_LEFT, above);
			at(context, 34, "salt-light-first");
			at(context, 66, "salt-light-second");
			at(context, 84, "salt-light-dark");
			at(context, 101, "salt-light-third");
			at(context, 136, "salt-light-burns");
			begins(context, world, DragonMove.LIGHT_LEFT, "tp @a -13 200 33 facing 0.5 207 8");
			at(context, 34, "salt-light-hunter");
			at(context, 70, "salt-light-hunter-second");
			begins(context, world, DragonMove.BREATH_LINE, "tp @a 14 205 22 facing 0 201 20");
			at(context, 33, "salt-line-cracks");
			at(context, 42, "salt-line-burns");
			at(context, 54, "salt-line-full");
			begins(context, world, DragonMove.BREATH_LINE, "tp @a 3.5 200 30 facing 0.5 203 8");
			at(context, 46, "salt-line-hunter");
			int seen = context.computeOnClient(mc -> SaltFires.count());
			if (seen < 30) {
				throw new AssertionError("a line of the salt burns: " + seen);
			}
			world.getServer().runOnServer(server -> dragon.fate(DragonPhase.LIT));
			begins(context, world, DragonMove.CRY, "tp @a -9 201 24 facing 0.5 206 8");
			at(context, 40, "salt-lit-phase");
		} finally {
			context.runOnClient(mc -> {
				if (mc.gui.hud.isHidden() != hidden) {
					mc.gui.hud.toggle();
				}
			});
		}
	}

	private static void begins(final ClientGameTestContext context, final TestSingleplayerContext world, final DragonMove move, final String looks) {
		context.waitTicks(90);
		world.getServer().runCommand(looks);
		context.waitTicks(6);
		world.getServer().runOnServer(server -> dragon.perform(move));
		waited = 0;
	}

	private static void at(final ClientGameTestContext context, final int tick, final String name) {
		context.waitTicks(tick - waited);
		waited = tick;
		context.takeScreenshot(TestScreenshotOptions.of(name).disableCounterPrefix().withSize(1280, 720).withDestinationDir(Path.of("dragon-shots")));
	}
}
