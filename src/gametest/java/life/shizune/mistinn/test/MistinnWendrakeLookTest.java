package life.shizune.mistinn.test;

import java.nio.file.Path;
import java.util.Set;
import life.shizune.mistinn.client.worldmap.ExploredMapScreen;
import life.shizune.mistinn.registry.MistinnEntities;
import life.shizune.mistinn.wendrake.Errand;
import life.shizune.mistinn.wendrake.Keeping;
import life.shizune.mistinn.wendrake.Wendrake;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** A wendrake ridden by a hunter with their own hands on the keys, measured as it goes, and one ridden by another, seen from the side. */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnWendrakeLookTest implements FabricClientGameTest {
	private static final int TOP = 200;
	private static Wendrake own;
	private static ServerPlayer mate;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			for (String line : new String[] {"gamerule spawn_mobs false", "gamerule advance_time false", "gamerule advance_weather false", "gamemode creative @a", "time set 4000",
				"tp @a 0.5 201.0 0.5 0 0", "fill -12 199 -14 12 199 14 grass_block",
				"fill -11 200 -14 -7 213 -13 stone"}) {
				world.getServer().runCommand(line);
			}
			context.waitTicks(200);
			for (int z = -90; z < 85; z += 25) {
				world.getServer().runCommand("fill -5 199 " + z + " 5 199 " + (z + 24) + " grass_block");
			}
			coats(context, world);
			ridden(context, world);
			loose(context, world);
			another(context, world);
			night(context, world);
			maps(context, world);
		}
	}

	private static void coats(final ClientGameTestContext context, final TestSingleplayerContext world) {
		world.getServer().runCommand("gamemode spectator @a");
		world.getServer().runCommand("tp @a 0.5 200.2 -4.0 0 6");
		String[] at = {"-3.2 200 2.0", "0.5 200 3.2", "4.2 200 2.0"};
		for (int i = 0; i < 3; i++) {
			world.getServer().runCommand("summon mistinn:wendrake " + at[i] + " {Rotation:[" + (120 + i * 60) + "f,0f]}");
			int coat = i;
			world.getServer().runOnServer(server -> server.overworld().getEntitiesOfClass(Wendrake.class, new net.minecraft.world.phys.AABB(new BlockPos(0, TOP, 0)).inflate(12.0)).stream()
				.filter(w -> Math.abs(w.getX() - (-3.2 + coat * 3.7)) < 0.6).forEach(w -> w.setCoat(coat)));
		}
		// standing, but going nowhere
		world.getServer().runCommand("execute as @e[type=mistinn:wendrake] run attribute @s minecraft:movement_speed base set 0");
		world.getServer().runCommand("summon horse 7.4 200 4.0 {NoAI:1b,Rotation:[150f,0f]}");
		world.getServer().runCommand("summon villager -6.0 200 3.5 {NoAI:1b,Rotation:[180f,0f]}");
		context.waitTicks(40);
		picture(context, "coats");
		world.getServer().runCommand("tp @a 0.5 199.8 0.4 0 -4");
		context.waitTicks(20);
		picture(context, "coats-near");
		world.getServer().runCommand("kill @e[type=!player]");
		context.waitTicks(30);
	}

	private static void up(final MinecraftServer server, final ServerPlayer hunter, final Vec3 at, final float yaw) {
		if (own == null || own.isRemoved()) {
			own = MistinnEntities.WENDRAKE.create(server.overworld(), EntitySpawnReason.COMMAND);
			own.snapTo(at.x, at.y, at.z, yaw, 0.0F);
			server.overworld().addFreshEntity(own);
			own.joins(hunter);
			own.setItemSlot(EquipmentSlot.SADDLE, new ItemStack(Items.SADDLE));
		}
		hunter.stopRiding();
		own.teleportTo(server.overworld(), at.x, at.y, at.z, Set.of(), yaw, 0.0F, true);
		hunter.teleportTo(server.overworld(), at.x, at.y, at.z, Set.of(), yaw, 0.0F, true);
		hunter.startRiding(own, true, true);
	}

	private static double[] pace(final ClientGameTestContext context, final int ticks) {
		Vec3 from = context.computeOnClient(mc -> mc.player.getVehicle().position());
		context.waitTicks(ticks);
		Vec3 to = context.computeOnClient(mc -> mc.player.getVehicle().position());
		return new double[] {to.subtract(from).horizontalDistance() / ticks, (to.y - from.y) / ticks};
	}

	private static void ridden(final ClientGameTestContext context, final TestSingleplayerContext world) {
		world.getServer().runCommand("gamemode survival @a");
		world.getServer().runCommand("effect give @a resistance infinite 4 true");
		world.getServer().runCommand("item replace entity @a weapon.mainhand with mistinn:quill_whistle");
		context.waitTicks(10);
		world.getServer().runOnServer(server -> up(server, server.getPlayerList().getPlayers().getFirst(), new Vec3(0.5, TOP, -84.5), 0.0F));
		context.waitTicks(20);
		check(context.computeOnClient(mc -> mc.player.getVehicle() instanceof Wendrake w && w.getControllingPassenger() == mc.player), "they have the reins of it");
		picture(context, "first-person-standing");
		view(context, CameraType.THIRD_PERSON_BACK);
		context.waitTicks(3);
		picture(context, "behind-standing");
		view(context, CameraType.THIRD_PERSON_FRONT);
		context.waitTicks(3);
		picture(context, "front-standing");
		view(context, CameraType.FIRST_PERSON);
		context.runOnClient(mc -> mc.player.setXRot(35.0F));
		context.waitTicks(3);
		picture(context, "first-person-looking-down");
		context.runOnClient(mc -> mc.player.setXRot(4.0F));
		context.getInput().holdKey(options -> options.keyUp);
		context.waitTicks(12);
		double[] early = pace(context, 10);
		picture(context, "first-person-run");
		view(context, CameraType.THIRD_PERSON_BACK);
		context.waitTicks(20);
		picture(context, "behind-run");
		view(context, CameraType.THIRD_PERSON_FRONT);
		context.waitTicks(12);
		picture(context, "front-run");
		view(context, CameraType.FIRST_PERSON);
		context.waitTicks(82);
		double[] late = pace(context, 10);
		float way = context.computeOnClient(mc -> ((Wendrake) mc.player.getVehicle()).gait().way());
		picture(context, "first-person-full-way");
		check(early[0] > 0.45 && early[0] < 0.7, "it sets off at a run: " + early[0]);
		check(late[0] > early[0] * 1.25 && way > 0.85F, "and is faster the longer it goes straight: " + late[0] + " with " + way);
		float known = world.getServer().computeOnServer(server -> under(server).gait().way());
		check(known > 0.85F, "and the world knows it, to hear it and to feel its draught: " + known);
		// over the end of the road with the key held: a leap, and then wings
		double end = context.computeOnClient(mc -> mc.player.getZ());
		int left = (int) Math.max(0, (82.0 - end) / late[0]);
		context.waitTicks(Math.max(1, left));
		context.getInput().holdKey(options -> options.keyJump);
		context.waitTicks(3);
		check(context.computeOnClient(mc -> mc.player.getVehicle().getY()) > TOP + 0.8, "it leaps as it is asked: " + context.computeOnClient(mc -> mc.player.getVehicle().getY()));
		picture(context, "first-person-leap");
		context.waitTicks(25);
		double[] glide = pace(context, 40);
		check(context.computeOnClient(mc -> ((Wendrake) mc.player.getVehicle()).isGliding()), "its wings are out");
		check(world.getServer().computeOnServer(server -> under(server).isGliding()), "for others too");
		check(glide[0] > 0.4 && glide[1] < -0.03 && glide[1] > -0.2, "it goes far and sinks slowly: " + glide[0] + " and " + glide[1]);
		picture(context, "first-person-glide");
		view(context, CameraType.THIRD_PERSON_BACK);
		context.waitTicks(4);
		picture(context, "behind-glide");
		context.getInput().releaseKey(options -> options.keyJump);
		context.waitTicks(15);
		check(pace(context, 5)[1] < -0.3, "and falls with them put away");
		context.getInput().releaseKey(options -> options.keyUp);

		// at the foot of a wall
		world.getServer().runOnServer(server -> up(server, server.getPlayerList().getPlayers().getFirst(), new Vec3(-8.5, TOP, -9.5), 180.0F));
		context.waitTicks(20);
		view(context, CameraType.THIRD_PERSON_BACK);
		context.runOnClient(mc -> mc.player.setYRot(180.0F));
		context.getInput().holdKey(options -> options.keyUp);
		context.getInput().holdKey(options -> options.keyJump);
		context.waitTicks(22);
		double[] climb = pace(context, 10);
		check(climb[1] > 0.15 && context.computeOnClient(mc -> ((Wendrake) mc.player.getVehicle()).isClimbing()), "it goes up the wall by its claws: " + climb[1]);
		check(world.getServer().computeOnServer(server -> under(server).isClimbing() && !under(server).isGliding()), "for others too");
		picture(context, "behind-climb");
		view(context, CameraType.FIRST_PERSON);
		context.waitTicks(3);
		picture(context, "first-person-climb");
		context.runOnClient(mc -> mc.player.setXRot(-50.0F));
		context.waitTicks(3);
		picture(context, "first-person-climb-up");
		context.runOnClient(mc -> mc.player.setXRot(4.0F));
		context.waitTicks(20);
		context.getInput().releaseKey(options -> options.keyJump);
		context.getInput().releaseKey(options -> options.keyUp);
		context.waitTicks(20);
		double top = context.computeOnClient(mc -> mc.player.getVehicle().getY());
		System.out.println("[mistinn wendrake] after the wall it is at " + top);
	}

	/** The one they ride, as the world has it. */
	private static Wendrake under(final net.minecraft.server.MinecraftServer server) {
		return (Wendrake) server.getPlayerList().getPlayers().getFirst().getVehicle();
	}

	/** With the reins down the view is the rider's own, and the beast goes where it goes. */
	private static void loose(final ClientGameTestContext context, final TestSingleplayerContext world) {
		world.getServer().runOnServer(server -> up(server, server.getPlayerList().getPlayers().getFirst(), new Vec3(0.5, TOP, 0.5), 0.0F));
		context.waitTicks(20);
		view(context, CameraType.THIRD_PERSON_BACK);
		world.getServer().runOnServer(server -> check(Errand.marked(server.getPlayerList().getPlayers().getFirst(), new BlockPos(0, TOP, 70)), "it goes where they mark"));
		context.runOnClient(mc -> {
			mc.player.setYRot(90.0F);
			mc.player.setXRot(8.0F);
		});
		context.waitTicks(30);
		for (int i = 0; i < 4; i++) {
			context.waitTicks(3);
			picture(context, "loose-side-" + i);
		}
		context.runOnClient(mc -> mc.player.setYRot(40.0F));
		context.waitTicks(6);
		picture(context, "loose-quarter");
		view(context, CameraType.FIRST_PERSON);
		context.runOnClient(mc -> mc.player.setYRot(60.0F));
		context.waitTicks(6);
		picture(context, "loose-first-person");
		context.waitFor(mc -> mc.player.getVehicle() instanceof Wendrake w && !w.isLoose(), 400);
		check(Math.abs(context.computeOnClient(mc -> mc.player.getZ()) - 70.0) < 6.0, "and is there");
	}

	/** Another hunter's, moved as that hunter's own side would have it, seen from the side. */
	private static void another(final ClientGameTestContext context, final TestSingleplayerContext world) {
		world.getServer().runOnServer(server -> {
			ServerPlayer hunter = server.getPlayerList().getPlayers().getFirst();
			hunter.stopRiding();
			own.teleportTo(server.overworld(), 6.0, TOP, -8.0, Set.of(), 0.0F, 0.0F, true);
			hunter.setGameMode(GameType.SPECTATOR);
			mate = MockHunter.in(server.overworld(), GameType.SURVIVAL);
			mate.teleportTo(server.overworld(), 0.5, TOP, 6.5, Set.of(), -90.0F, 0.0F, true);
		});
		Wendrake[] theirs = new Wendrake[1];
		world.getServer().runOnServer(server -> {
			theirs[0] = MistinnEntities.WENDRAKE.create(server.overworld(), EntitySpawnReason.COMMAND);
			theirs[0].setCoat(1);
			theirs[0].snapTo(-8.0, TOP, 6.5, -90.0F, 0.0F);
			server.overworld().addFreshEntity(theirs[0]);
			theirs[0].joins(mate);
			theirs[0].setItemSlot(EquipmentSlot.SADDLE, new ItemStack(Items.SADDLE));
			mate.startRiding(theirs[0], true, true);
		});
		// a run past, a glide past and a wall, each at the pace it has under a hand
		String[] ways = {"run", "glide", "climb"};
		for (int w = 0; w < ways.length; w++) {
			int way = w;
			if (way < 2) {
				world.getServer().runCommand("tp @a[gamemode=spectator] 0.5 " + (way == 0 ? 200.0 : 202.0) + " -0.5 0 " + (way == 0 ? 4 : -4));
			} else {
				world.getServer().runCommand("tp @a[gamemode=spectator] -2.6 203.0 -11.2 90 4");
			}
			context.waitTicks(10);
			for (int t = 0; t < 34; t++) {
				int tick = t;
				world.getServer().runOnServer(server -> {
					mate.setLastClientInput(new Input(true, false, false, false, way > 0, false, false));
					Vec3 at = way == 0 ? new Vec3(-10.0 + tick * 0.56, TOP, 5.0)
						: way == 1 ? new Vec3(-11.0 + tick * 0.6, TOP + 5.5 - tick * 0.12, 5.5) : new Vec3(-8.5, TOP + 0.5 + tick * 0.2, -11.3);
					float yaw = way == 2 ? 180.0F : -90.0F;
					theirs[0].setYRot(yaw);
					theirs[0].setYHeadRot(yaw);
					theirs[0].yBodyRot = yaw;
					mate.setYRot(yaw);
					mate.setYHeadRot(yaw);
					theirs[0].setOnGround(way == 0);
					theirs[0].setDeltaMovement(way == 2 ? new Vec3(0.0, 0.2, 0.0) : new Vec3(way == 0 ? 0.56 : 0.6, way == 0 ? 0.0 : -0.12, 0.0));
					theirs[0].setPos(at);
				});
				context.waitTicks(1);
				if (tick >= 15 && tick % 3 == 0 && tick < 30) {
					picture(context, "mate-" + ways[way] + "-" + tick);
				}
			}
		}
		world.getServer().runOnServer(server -> {
			mate.stopRiding();
			theirs[0].discard();
			server.getPlayerList().remove(mate);
		});
	}

	private static void night(final ClientGameTestContext context, final TestSingleplayerContext world) {
		world.getServer().runCommand("gamemode survival @a");
		world.getServer().runCommand("tp @a 5.0 200.0 -6.0 -150 14");
		world.getServer().runOnServer(server -> {
			own.teleportTo(server.overworld(), 6.0, TOP, -8.0, Set.of(), 30.0F, 0.0F, true);
			own.openCustomInventoryScreen(server.getPlayerList().getPlayers().getFirst());
		});
		context.waitTicks(10);
		picture(context, "bags");
		context.runOnClient(mc -> mc.player.closeContainer());
		world.getServer().runCommand("time set 14000");
		world.getServer().runCommand("gamemode creative @a");
		world.getServer().runCommand("tp @a 3.0 200.0 -4.0 -150 14");
		world.getServer().runCommand("effect give @a night_vision infinite 0 true");
		world.getServer().runOnServer(server -> own.teleportTo(server.overworld(), 6.0, TOP, -8.0, Set.of(), 30.0F, 0.0F, true));
		context.waitFor(mc -> wendrake(mc) != null && wendrake(mc).isAsleep(), 1200);
		context.waitTicks(40);
		picture(context, "asleep");
		world.getServer().runCommand("summon zombie -4.0 200 6.0 {NoAI:1b,Silent:1b}");
		context.waitFor(mc -> !wendrake(mc).isAsleep(), 60);
		check(true, "it is up before the zombie is near");
		context.waitTicks(12);
		picture(context, "on-watch");
		world.getServer().runCommand("kill @e[type=zombie]");
		world.getServer().runCommand("time set 4000");
		world.getServer().runOnServer(server -> own.hurtServer(server.overworld(), server.overworld().damageSources().generic(), 200.0F));
		context.waitTicks(70);
		picture(context, "beaten-down");
		check(context.computeOnClient(mc -> wendrake(mc).isDowned()), "it lies where it fell");
	}

	private static Wendrake wendrake(final Minecraft mc) {
		for (net.minecraft.world.entity.Entity entity : mc.level.entitiesForRendering()) {
			if (entity instanceof Wendrake found) {
				return found;
			}
		}
		return null;
	}

	private static void maps(final ClientGameTestContext context, final TestSingleplayerContext world) {
		world.getServer().runOnServer(server -> {
			ServerPlayer hunter = server.getPlayerList().getPlayers().getFirst();
			own.setHealth(20.0F);
			own.discard();
			own = null;
			Wendrake now = MistinnEntities.WENDRAKE.create(server.overworld(), EntitySpawnReason.COMMAND);
			now.snapTo(60.0, server.overworld().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, 60, -70), -70.0, 0.0F, 0.0F);
			server.overworld().addFreshEntity(now);
			now.joins(hunter);
			Keeping.call(hunter);
		});
		world.getServer().runCommand("give @a mistinn:wendrake_plume");
		world.getServer().runCommand("give @a mistinn:wendrake_spawn_egg");
		context.waitTicks(30);
		picture(context, "minimap-coming");
		context.runOnClient(mc -> mc.gui.setScreen(new ExploredMapScreen()));
		context.waitTicks(20);
		picture(context, "map-coming");
		context.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_TAB);
		context.waitTicks(5);
		picture(context, "map-legend");
		context.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_TAB);
		context.runOnClient(mc -> mc.gui.setScreen(null));
	}

	private static void view(final ClientGameTestContext context, final CameraType type) {
		context.runOnClient(mc -> mc.options.setCameraType(type));
	}

	/** Without the hunter's own figures over it, but for the pictures that are of those. */
	private static void picture(final ClientGameTestContext context, final String name) {
		boolean bare = !name.startsWith("m") || name.startsWith("mate");
		context.runOnClient(mc -> {
			if (mc.gui.hud.isHidden() != bare) {
				mc.gui.hud.toggle();
			}
		});
		context.takeScreenshot(TestScreenshotOptions.of(name).disableCounterPrefix().withSize(1280, 720).withDestinationDir(Path.of("wendrake-shots")));
	}

	private static void check(final boolean condition, final String message) {
		if (!condition) {
			throw new AssertionError(message);
		}
		System.out.println("[mistinn wendrake] ok: " + message);
	}
}
