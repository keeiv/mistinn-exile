package life.shizune.mistinn.test;

import java.nio.file.Path;
import java.util.Set;
import java.util.function.Consumer;
import life.shizune.mistinn.client.training.TrainingClient;
import life.shizune.mistinn.hardship.Hardship;
import life.shizune.mistinn.registry.MistinnEntities;
import life.shizune.mistinn.shore.GiltMoth;
import life.shizune.mistinn.shore.RimeHermit;
import life.shizune.mistinn.story.WorldMode;
import life.shizune.mistinn.training.TrainingGround;
import life.shizune.mistinn.udasru.Udasru;
import life.shizune.mistinn.udasru.UdasruPlaces;
import life.shizune.mistinn.udasru.UdasruSites;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.GraphicsPreset;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/**
 * Pictures for the studio site's news: each edition's shore creature on the deck of Rust Anchor Station at dusk, the
 * gilt moths drawn to the lamps for the gilded edition and the rime hermits dug out of the ground for the frost-silver
 * one, and Udasru for the epic. Runs only in photo mode (-PphotoMode -PonlyTest=MistinnNewsPhotoTest), where Sodium, Iris and the shader pack in
 * the run folder light it; writes to photos/news-*.png.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnNewsPhotoTest implements FabricClientGameTest {
	/** The deck at dusk, for the moths at the lamps: the camera's eye and the point it looks at. */
	private static final Vec3 DECK = new Vec3(0.5, 66.62, 26.5);
	private static final Vec3 DECK_AT = new Vec3(-3.5, 68.0, 8.5);
	/** The hall's open floor, for the hermits dug out of it. */
	private static final Vec3 HALL = new Vec3(-58.5, 78.62, -88.5);
	private static final Vec3 HALL_AT = new Vec3(-47.5, 77.4, -80.5);

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass()) || !Boolean.getBoolean("mistinn.photo")) {
			return;
		}
		context.runOnClient(mc -> {
			mc.options.graphicsPreset().set(GraphicsPreset.FABULOUS);
			mc.options.renderDistance().set(16);
			mc.getWindow().setWindowed(1920, 1080);
		});
		context.runOnClient(mc -> TrainingClient.createWorld(mc, life.shizune.mistinn.hardship.Hardship.NORMAL));
		context.waitFor(mc -> mc.player != null && mc.player.level().dimension().equals(TrainingGround.KEY), 2000);
		// with Sodium and Iris the chunk checks never report done: wait for the station to load and the shaders to settle
		context.waitTicks(600);
		server(context, player -> {
			// a spectator: nothing on the deck turns to the camera, and the creatures stay where they are put
			player.setGameMode(GameType.SPECTATOR);
			player.level().getServer().getCommands().performPrefixedCommand(
				player.level().getServer().createCommandSourceStack().withSuppressedOutput(), "time set 12800");
		});
		context.runOnClient(mc -> mc.gui.hud.toggle());
		try {
			shoot(context, DECK, DECK_AT, "news-gilded", level -> {
				for (int i = 0; i < 7; i++) {
					GiltMoth moth = MistinnEntities.GILT_MOTH.create(level, EntitySpawnReason.COMMAND);
					Vec3 at = along(DECK, DECK_AT, 0.25 + i * 0.09, (i % 2 == 0 ? 1.2 : -1.4) + i * 0.1, 1.4 + (i % 3) * 0.7);
					moth.snapTo(at.x, at.y, at.z, i * 47.0F, 0.0F);
					moth.setNoAi(true);
					level.addFreshEntity(moth);
				}
			});
			shoot(context, HALL, HALL_AT, "news-silver", level -> {
				for (int i = 0; i < 3; i++) {
					RimeHermit hermit = MistinnEntities.RIME_HERMIT.create(level, EntitySpawnReason.COMMAND);
					Vec3 at = along(HALL, HALL_AT, 0.35 + i * 0.1, -1.4 + i * 1.4, 0.0);
					// on the hall floor, turned to face the camera
					float yaw = (float) Math.toDegrees(Math.atan2(-(HALL.x - at.x), HALL.z - at.z));
					hermit.snapTo(at.x, HALL.y - 1.62, at.z, yaw, 0.0F);
					hermit.setYHeadRot(yaw);
					hermit.setYBodyRot(yaw);
					hermit.setNoAi(true);
					hermit.emerge();
					level.addFreshEntity(hermit);
				}
			});
		} finally {
			context.runOnClient(mc -> mc.gui.hud.toggle());
			closeWorld(context);
		}
		udasru(context);
	}

	/** Udasru for the epic's post, from a spectator's eye: no arm in the frame, nothing turns to the camera. */
	private static void udasru(final ClientGameTestContext context) {
		WorldMode.choose(WorldMode.EPIC);
		Hardship.choose(Hardship.HUNTER);
		try (TestSingleplayerContext world = context.worldBuilder().setUseConsistentSettings(false).adjustSettings(s -> s.setWorldType(
			new WorldCreationUiState.WorldTypeEntry(s.getSettings().worldgenLoadContext().lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(Udasru.PRESET))))
			.create()) {
			context.waitTicks(200);
			context.runOnClient(mc -> {
				mc.options.graphicsPreset().set(GraphicsPreset.FABULOUS);
				mc.options.renderDistance().set(16);
				mc.getWindow().setWindowed(1920, 1080);
				if (!mc.gui.hud.isHidden()) {
					mc.gui.hud.toggle();
				}
			});
			world.getServer().runOnServer(server -> {
				server.getPlayerList().getPlayers().getFirst().setGameMode(GameType.SPECTATOR);
				server.overworld().getGameRules().set(net.minecraft.world.level.gamerules.GameRules.ADVANCE_TIME, false, server);
				server.overworld().getGameRules().set(net.minecraft.world.level.gamerules.GameRules.ADVANCE_WEATHER, false, server);
			});
			world.getServer().runCommand("time set 11800");
			for (String id : UdasruSites.sites().keySet()) {
				if (id.startsWith("capital_")) {
					MistinnEpicPhotoTest.build(context, world, id);
				}
			}
			view(context, world, MistinnEpicPhotoTest.ground(context, world, 0, 60, 3), new BlockPos(0, 110, 0), "news-epic-capital");
			view(context, world, MistinnEpicPhotoTest.ground(context, world, 100, 1330, 14), MistinnEpicPhotoTest.ground(context, world, 100, 950, 20), "news-epic-land");
			UdasruPlaces.Tower tower = UdasruPlaces.Tower.ANCHOR_HILLS;
			MistinnEpicPhotoTest.build(context, world, "tower_" + tower.id);
			view(context, world, MistinnEpicPhotoTest.ground(context, world, tower.x + 26, tower.z + 22, 6),
				MistinnEpicPhotoTest.ground(context, world, tower.x, tower.z, 18), "news-epic-tower");
		}
	}

	private static void view(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos from, final BlockPos at, final String name) {
		world.getServer().runOnServer(server -> {
			double dx = at.getX() - from.getX();
			double dz = at.getZ() - from.getZ();
			double dy = at.getY() + 0.5 - (from.getY() + 1.62);
			float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
			float pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz)));
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			player.teleportTo(server.overworld(), from.getX() + 0.5, from.getY(), from.getZ() + 0.5, Set.of(), yaw, pitch, true);
		});
		context.waitTicks(240);
		// a story card the road brought up is read already: off the screen
		context.runOnClient(mc -> mc.gui.setScreen(null));
		context.waitTicks(5);
		context.takeScreenshot(TestScreenshotOptions.of(name).disableCounterPrefix().withDestinationDir(Path.of("photos")));
	}

	/** A point on the way from the camera to what it looks at, a fraction t along, moved sideways and up. */
	private static Vec3 along(final Vec3 eye, final Vec3 at, final double t, final double side, final double up) {
		Vec3 line = at.subtract(eye);
		Vec3 across = new Vec3(-line.z, 0.0, line.x).normalize();
		return eye.add(line.scale(t)).add(across.scale(side)).add(0.0, up - 0.6, 0.0);
	}

	private static void shoot(final ClientGameTestContext context, final Vec3 eye, final Vec3 at, final String name, final Consumer<ServerLevel> place) {
		Vec3 d = at.subtract(eye);
		float yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z));
		float pitch = (float) -Math.toDegrees(Math.atan2(d.y, Math.hypot(d.x, d.z)));
		server(context, player -> {
			ServerLevel level = (ServerLevel) player.level();
			level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, new net.minecraft.world.phys.AABB(BlockPos.containing(eye)).inflate(48.0),
				mob -> mob instanceof GiltMoth || mob instanceof RimeHermit).forEach(mob -> mob.discard());
			place.accept(level);
			player.teleportTo(level, eye.x, eye.y - player.getEyeHeight(), eye.z, Set.of(), yaw, pitch, true);
			player.setDeltaMovement(Vec3.ZERO);
		});
		context.waitTicks(200);
		context.takeScreenshot(TestScreenshotOptions.of(name).disableCounterPrefix().withDestinationDir(Path.of("photos")));
	}

	private static void server(final ClientGameTestContext context, final Consumer<ServerPlayer> action) {
		net.minecraft.client.server.IntegratedServer server = context.computeOnClient(Minecraft::getSingleplayerServer);
		java.util.concurrent.CompletableFuture<Void> done = server.submit(() -> action.accept(server.getPlayerList().getPlayers().getFirst()));
		context.waitFor(mc -> done.isDone(), 400);
		done.join();
	}

	private static void closeWorld(final ClientGameTestContext context) {
		net.minecraft.client.server.IntegratedServer previous = context.computeOnClient(Minecraft::getSingleplayerServer);
		context.runOnClient(mc -> {
			if (mc.level != null) {
				mc.level.disconnect(ClientLevel.DEFAULT_QUIT_MESSAGE);
				mc.disconnectWithSavingScreen();
			}
		});
		context.waitFor(mc -> mc.level == null && (previous == null || !previous.getRunningThread().isAlive()), 1200);
		context.setScreen(TitleScreen::new);
	}
}
