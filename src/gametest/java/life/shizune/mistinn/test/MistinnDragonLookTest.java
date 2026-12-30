package life.shizune.mistinn.test;

import java.nio.file.Path;
import life.shizune.mistinn.dragon.DragonLamp;
import life.shizune.mistinn.dragon.DragonMove;
import life.shizune.mistinn.dragon.DragonQuarter;
import life.shizune.mistinn.dragon.GhostFire;
import life.shizune.mistinn.dragon.WhiteDragon;
import life.shizune.mistinn.registry.DragonEntities;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;

/** The white dragon as it is seen: standing, at its moves, by day and by night, with its lamps about it. */
public final class MistinnDragonLookTest implements FabricClientGameTest {
	private static WhiteDragon dragon;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		boolean hidden = context.computeOnClient(mc -> mc.gui.hud.isHidden());
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			for (String line : new String[] {"gamerule spawn_mobs false", "gamerule advance_time false", "gamerule advance_weather false", "gamemode spectator @a", "time set 5000",
				"tp @a 0.5 204.0 -30.5 0 0"}) {
				world.getServer().runCommand(line);
			}
			context.waitTicks(120);
			for (int x = -48; x < 48; x += 24) {
				for (int z = -48; z < 48; z += 24) {
					world.getServer().runCommand("fill " + x + " 199 " + z + " " + (x + 23) + " 199 " + (z + 23) + " mistinn:salt_crust");
				}
			}
			context.waitTicks(40);
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				dragon = DragonEntities.WHITE_DRAGON.create(level, EntitySpawnReason.COMMAND);
				dragon.snapTo(0.5, 200.0, 0.5, 0.0F, 0.0F);
				level.addFreshEntity(dragon);
				dragon.light(7);
			});
			context.waitTicks(60);
			from(context, world, "19 206 30", "0.5 204 2", "stand-day-front");
			from(context, world, "34 206 -2", "0.5 204 -3", "stand-day-side");
			from(context, world, "8 201.7 21", "0.5 206 4", "stand-day-hunter");
			from(context, world, "-20 212 -34", "0.5 204 -4", "stand-day-behind");
			world.getServer().runCommand("time set 18000");
			context.waitTicks(30);
			from(context, world, "19 206 30", "0.5 204 2", "stand-night-front");
			from(context, world, "8 201.7 21", "0.5 206 4", "stand-night-hunter");
			from(context, world, "3.4 203.6 16.4", "2.0 205.6 9", "lamp-near");
			world.getServer().runCommand("time set 13200");
			context.waitTicks(30);
			moves(context, world);
			fires(context, world);
		} finally {
			context.runOnClient(mc -> {
				if (mc.gui.hud.isHidden() != hidden) {
					mc.gui.hud.toggle();
				}
			});
		}
	}

	private static void moves(final ClientGameTestContext context, final TestSingleplayerContext world) {
		shown(context, world, DragonMove.ROAR, 24, "20 203 27", "0.5 206 6", "move-roar");
		shown(context, world, DragonMove.BITES, 17, "-14 202 24", "0.5 204 10", "move-bites");
		shown(context, world, DragonMove.CLAW_LEFT, 19, "-12 202 22", "2.5 204 6", "move-claw");
		shown(context, world, DragonMove.TAIL_ROUND_LEFT, 34, "26 210 -30", "0.5 203 -6", "move-tail");
		shown(context, world, DragonMove.REAR_FALL, 26, "24 204 20", "0.5 207 2", "move-rear");
		shown(context, world, DragonMove.BOW, 70, "18 206 34", "0.5 202 8", "move-bow");
		shown(context, world, DragonMove.GATE, 40, "10 203 34", "0.5 206 4", "move-gate");
		shown(context, world, DragonMove.FALL_LEFT, 40, "24 206 24", "0.5 202 0", "move-fall");
		context.waitTicks(150);
		shown(context, world, DragonMove.TAKE_OFF, 54, "28 208 34", "0.5 209 2", "move-off");
		shown(context, world, DragonMove.LAND, 60, "28 208 34", "0.5 205 2", "move-land");
		context.waitTicks(40);
	}

	private static void fires(final ClientGameTestContext context, final TestSingleplayerContext world) {
		world.getServer().runCommand("time set 18000");
		// the dragon has flown and landed since it was put down here, so stand within the lamp's flight from its horn
		double z = world.getServer().computeOnServer(server -> server.overworld().getEntitiesOfClass(GhostFire.class,
			dragon.getBoundingBox().inflate(50.0), fire -> fire.lamp() == DragonLamp.HORN_LEFT).getFirst().getZ());
		world.getServer().runCommand("tp @a 0.5 200.0 " + (z + 15.0) + " 180 -4");
		world.getServer().runCommand("gamemode survival @a");
		world.getServer().runCommand("effect give @a resistance infinite 1 true");
		context.waitTicks(20);
		world.getServer().runOnServer(server -> check(dragon.sends(DragonLamp.HORN_LEFT, server.getPlayerList().getPlayers().getFirst()), "it has one to send"));
		for (int i = 0; i < 14; i++) {
			context.waitTicks(4);
			String flight = world.getServer().computeOnServer(server -> flight(server.overworld()));
			System.out.println("[mistinn dragon] flight " + i + ": " + flight);
			context.runOnClient(mc -> mc.level.entitiesForRendering().forEach(each -> {
				if (each instanceof GhostFire fire && (fire.state() == GhostFire.State.SENT || fire.state() == GhostFire.State.READY)) {
					mc.player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, fire.position());
				}
			}));
			context.waitTicks(1);
			picture(context, "fire-" + (char) ('a' + i));
		}
		float left = world.getServer().computeOnServer(server -> server.getPlayerList().getPlayers().getFirst().getHealth());
		check(left < 20.0F, "it hurts whoever stands there: " + left);
		world.getServer().runCommand("gamemode spectator @a");
		world.getServer().runOnServer(server -> dragon.struckAt(server.overworld(), dragon.damageSources().playerAttack(server.getPlayerList().getPlayers().getFirst()),
			DragonQuarter.HEAD, dragon.getMaxHealth() * 0.025F));
		context.waitTicks(30);
		int lost = world.getServer().computeOnServer(server -> server.overworld().getEntitiesOfClass(GhostFire.class, dragon.getBoundingBox().inflate(40.0),
			fire -> fire.state() == GhostFire.State.LOST).size());
		from(context, world, "10 203 26", "0.5 202 10", "fire-lost");
		check(lost > 0, "a blow hard enough parts a thread: " + lost);
	}

	private static String flight(final ServerLevel level) {
		StringBuilder told = new StringBuilder();
		for (GhostFire fire : level.getEntitiesOfClass(GhostFire.class, dragon.getBoundingBox().inflate(50.0), each -> each.state() != GhostFire.State.KEPT)) {
			told.append(String.format("%s (%.1f %.1f %.1f) ", fire.state(), fire.getX(), fire.getY() - 200.0, fire.getZ()));
		}
		return told.append(level.players().getFirst().getHealth()).toString();
	}

	private static void shown(final ClientGameTestContext context, final TestSingleplayerContext world, final DragonMove move, final int at, final String from, final String to, final String name) {
		world.getServer().runCommand("tp @a " + from + " facing " + to);
		context.waitTicks(4);
		world.getServer().runOnServer(server -> dragon.perform(move));
		context.waitTicks(at);
		picture(context, name);
		context.waitTicks(Math.max(1, move.ticks() - at + 20));
	}

	private static void from(final ClientGameTestContext context, final TestSingleplayerContext world, final String from, final String to, final String name) {
		world.getServer().runCommand("tp @a " + from + " facing " + to);
		context.waitTicks(12);
		picture(context, name);
	}

	private static void picture(final ClientGameTestContext context, final String name) {
		context.runOnClient(mc -> {
			if (!mc.gui.hud.isHidden()) {
				mc.gui.hud.toggle();
			}
		});
		context.takeScreenshot(TestScreenshotOptions.of(name).disableCounterPrefix().withSize(1280, 720).withDestinationDir(Path.of("dragon-shots")));
	}

	private static void check(final boolean condition, final String message) {
		if (!condition) {
			throw new AssertionError(message);
		}
		System.out.println("[mistinn dragon] ok: " + message);
	}
}
