package life.shizune.mistinn.test;

import com.mojang.blaze3d.platform.NativeImage;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import life.shizune.mistinn.body.Body;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.client.skytow.SkytowClient;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.skytow.Skytow;
import life.shizune.mistinn.skytow.SkytowService;
import life.shizune.mistinn.skytow.SkytowSnares;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerConnection;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Options;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import static life.shizune.mistinn.test.MistinnClientGameTest.check;

/**
 * 曳空 as a hunter uses it and as others see it: the bugs beside the stamina bar, a real pull off the ground (the hunter
 * goes forward and up, a bug leaves the case), a pull into a wall that runs up it, both bugs home on the server's clock,
 * and the body on the line frozen tick by tick on a mannequin, from the side, three-quarter and front, for the frame
 * strips; then the same moves on a dedicated server, where the hunter's moves are checked. Writes to skytow/.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnSkytowLookTest implements FabricClientGameTest {
	private static final int Y = 200;
	private static final Path OUT = Path.of("skytow");
	/** Where the pull is frozen, in ticks: the bug flying out, the pull, the slack. */
	private static final float[] PULL_TICKS = {0.5F, 1.0F, 2.0F, 3.0F, 5.0F, 7.0F, 9.0F, 11.0F, 13.0F};
	private static final float[] CATCH_TICKS = {0.5F, 1.5F, 3.0F, 6.0F, 9.0F, 12.0F};
	private static final float[] SNAP_TICKS = {0.5F, 1.5F, 3.0F, 5.0F, 7.0F, 9.0F};
	private static final float[] RESCUE_TICKS = {0.5F, 1.5F, 3.0F, 8.0F, 16.0F, 24.0F, 28.0F};

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("gamemode survival @a");
			world.getServer().runCommand("gamerule spawn_mobs false");
			world.getServer().runCommand("gamerule advance_time false");
			world.getServer().runCommand("gamerule advance_weather false");
			world.getServer().runCommand("weather clear");
			world.getServer().runCommand("time set 6000");
			context.waitTicks(20);
			BlockPos[] at = new BlockPos[1];
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				at[0] = player.blockPosition().atY(Y);
				BlockPos p = at[0];
				// a stone floor high in the sky, and a wall eight high ahead of the hunter
				for (int x = -10; x <= 10; x++) {
					for (int z = -6; z <= 16; z++) {
						level.setBlock(p.offset(x, -1, z), Blocks.STONE.defaultBlockState(), 2);
						for (int y = 0; y <= 10; y++) {
							level.setBlock(p.offset(x, y, z), Blocks.AIR.defaultBlockState(), 2);
						}
					}
				}
				for (int x = 4; x <= 10; x++) {
					for (int y = 0; y < 8; y++) {
						level.setBlock(p.offset(x, y, 4), Blocks.STONE.defaultBlockState(), 2);
					}
				}
				player.getInventory().clearContent();
				player.teleportTo(level, p.getX() + 0.5, Y, p.getZ() + 0.5, Set.of(), 0.0F, -12.0F, true);
				check(!SkytowService.request(player, SkytowService.Kind.PULL, player.position().add(0.0, 2.0, 6.0)), "with no case nothing goes");
				player.getInventory().add(new ItemStack(MistinnItems.SKYTOW_CASE));
				SkytowService.keepNow(player);
			});
			context.waitTicks(10);
			check(context.computeOnClient(mc -> Skytow.of(mc.player).ready()) == SkytowService.BUGS, "the hunter is told of both bugs");
			context.takeScreenshot(TestScreenshotOptions.of("hud").disableCounterPrefix().withDestinationDir(OUT));

			// ── A real pull off the ground ───────────────────────
			Vec3 before = context.computeOnClient(mc -> mc.player.position());
			context.getInput().pressKey(MistinnSkytowLookTest::skytowKey);
			context.waitTicks(3);
			context.takeScreenshot(TestScreenshotOptions.of("pull-first").disableCounterPrefix().withDestinationDir(OUT));
			context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
			context.waitTick();
			context.takeScreenshot(TestScreenshotOptions.of("pull-back").disableCounterPrefix().withDestinationDir(OUT));
			context.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
			context.waitTicks(30);
			Vec3 after = context.computeOnClient(mc -> mc.player.position());
			check(after.z - before.z > 4.0, "the line carried the hunter forward: " + before + " to " + after);
			context.takeScreenshot(TestScreenshotOptions.of("hud-one-out").disableCounterPrefix().withDestinationDir(OUT));
			int[] ready = new int[1];
			world.getServer().runOnServer(server -> ready[0] = Skytow.of(server.getPlayerList().getPlayers().getFirst()).ready());
			check(ready[0] == 1, "the server let one bug go: " + ready[0] + " left");
			check(context.computeOnClient(mc -> mc.player.fallDistance) < 1.0, "and nothing of the fall is kept");

			// ── Into the wall and up it ──────────────────────────
			world.getServer().runOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				BlockPos p = at[0];
				player.teleportTo(server.overworld(), p.getX() + 7.5, Y, p.getZ() + 1.5, Set.of(), 0.0F, -5.0F, true);
				life.shizune.mistinn.stamina.StaminaService.restore(player, 1000.0F);
			});
			context.waitTicks(30);
			double ground = context.computeOnClient(mc -> mc.player.getY());
			context.getInput().holdKey(options -> options.keyUp);
			context.getInput().pressKey(MistinnSkytowLookTest::skytowKey);
			boolean ran = false;
			double top = ground;
			for (int i = 0; i < 40; i++) {
				context.waitTick();
				ran |= context.computeOnClient(mc -> SkytowClient.wallTicks() >= 0);
				top = Math.max(top, context.computeOnClient(mc -> mc.player.getY()));
				if (i == 8) {
					context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
					context.waitTick();
					context.takeScreenshot(TestScreenshotOptions.of("wall-back").disableCounterPrefix().withDestinationDir(OUT));
					context.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
				}
			}
			context.getInput().releaseKey(options -> options.keyUp);
			check(ran, "the pull met the wall and the hunter ran up it");
			check(top - ground > 4.0, "high up the wall: " + (top - ground));
			spentOnTheWall(context, world, at[0]);
			// both bugs come home on the server's own clock
			world.getServer().waitFor(server -> Skytow.of(server.getPlayerList().getPlayers().getFirst()).ready() == SkytowService.BUGS, SkytowService.BACK_TICKS + 60);
			context.waitTicks(5);
			context.takeScreenshot(TestScreenshotOptions.of("hud-home").disableCounterPrefix().withDestinationDir(OUT));
			// a wild bug: a firefly bush two steps ahead, the case out of the hand, and a hand reached into the bush
			world.getServer().runOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				BlockPos p = at[0];
				server.overworld().setBlock(p.offset(0, -1, 2), Blocks.GRASS_BLOCK.defaultBlockState(), 2);
				server.overworld().setBlock(p.offset(0, 0, 2), Blocks.FIREFLY_BUSH.defaultBlockState(), 2);
				net.minecraft.world.item.ItemStack held = player.getInventory().getItem(player.getInventory().getSelectedSlot());
				player.getInventory().setItem(player.getInventory().getSelectedSlot(), net.minecraft.world.item.ItemStack.EMPTY);
				player.getInventory().setItem(20, held);
				player.teleportTo(server.overworld(), p.getX() + 0.5, Y, p.getZ() + 0.5, Set.of(), 0.0F, 30.0F, true);
			});
			context.waitTicks(10);
			context.runOnClient(mc -> {
				mc.player.setYRot(0.0F);
				mc.player.setXRot(30.0F);
			});
			context.waitTicks(2);
			check(context.computeOnClient(mc -> mc.hitResult instanceof BlockHitResult hit && mc.level.getBlockState(hit.getBlockPos()).is(Blocks.FIREFLY_BUSH)),
				"the hunter looks into the bush");
			context.getInput().pressKey(options -> options.keyUse);
			context.waitTicks(5);
			check(world.getServer().computeOnServer(server -> Skytow.of(server.getPlayerList().getPlayers().getFirst()).wild()) == 0, "by day the bush gives nothing");
			world.getServer().runCommand("time set 18000");
			context.waitTicks(5);
			context.getInput().pressKey(options -> options.keyUse);
			context.waitTicks(5);
			check(world.getServer().computeOnServer(server -> Skytow.of(server.getPlayerList().getPlayers().getFirst()).ready()) == 3, "at night a wild bug comes into the case");
			check(context.computeOnClient(mc -> Skytow.of(mc.player).ready()) == 3, "and the hunter is told of it");
			check(colour(shot(context, "hud-wild"), 0xFFCF6B), "the wild bug has a golden clock");
			world.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst().setAttached(Skytow.BUGS, new Skytow(3, List.of(300), 180)));
			context.waitTicks(4);
			Path snapped = shot(context, "hud-snapped");
			check(colour(snapped, 0xF38668), "a snapped line leaves a broken mark while the bug is lost");
			check(colour(snapped, 0xFF9C4A), "the wild bug is about to leave");
			world.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst().setAttached(Skytow.BUGS, new Skytow(3, List.of(240), 2800)));
			context.waitTicks(4);
			Path longTrip = shot(context, "hud-long");
			check(!colour(longTrip, 0xF38668) && colour(longTrip, 0x8ACDE8), "a long art's return is not a snapped line");
			world.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst().setAttached(Skytow.BUGS, new Skytow(3, List.of(), 3000)));
			world.getServer().runCommand("time set 6000");

			// ── A snare line, crouched, at the ground ahead ──────
			int[] bugsBefore = new int[1];
			world.getServer().runOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				BlockPos p = at[0];
				player.teleportTo(server.overworld(), p.getX() + 0.5, Y, p.getZ() + 0.5, Set.of(), -90.0F, 20.0F, true);
				bugsBefore[0] = Skytow.of(player).ready();
			});
			context.waitTicks(5);
			context.runOnClient(mc -> {
				mc.player.setYRot(-90.0F);
				mc.player.setXRot(20.0F);
			});
			context.getInput().holdKey(options -> options.keyShift);
			context.waitTicks(3);
			int pin = firstColumn(shot(context, "snare-aim"), 0x96E7DF);
			check(pin >= 0, "two ready bugs show the line before the hunter lets go");
			context.runOnClient(mc -> mc.player.setXRot(80.0F));
			context.waitTicks(3);
			check(!colour(shot(context, "snare-short"), 0x96E7DF), "no line at the hunter's feet");
			context.runOnClient(mc -> mc.player.setXRot(20.0F));
			context.waitTicks(3);
			check(context.computeOnClient(mc -> SkytowClient.snareCount()) == 0 && world.getServer().computeOnServer(server -> SkytowSnares.count()) == 0,
				"aiming alone strings no line");
			context.getInput().pressKey(MistinnSkytowLookTest::skytowKey);
			context.waitTicks(4);
			context.getInput().releaseKey(options -> options.keyShift);
			check(world.getServer().computeOnServer(server -> SkytowSnares.count()) == 1, "crouched, the key strings a line along the ground");
			check(world.getServer().computeOnServer(server -> Skytow.of(server.getPlayerList().getPlayers().getFirst()).ready()) == bugsBefore[0] - SkytowSnares.BUGS,
				"for two bugs");
			check(context.computeOnClient(mc -> SkytowClient.snareCount()) == 1, "and the hunter sees it");
			check(firstColumn(shot(context, "hud-strung"), 0xF5E5C3) == pin, "the silk thread stays over the same two places, even with a wild bug");
			// seen from the side, or the hunter's own legs hide a line running straight ahead of them
			turnedShot(context, 0.0F, "snare");
			world.getServer().waitFor(server -> SkytowSnares.count() == 0, SkytowSnares.SNARE_TICKS + 20);
			context.waitTicks(5);
			check(context.computeOnClient(mc -> SkytowClient.snareCount()) == 0, "its time up, the line is gone for the hunter too");
			lateArrival(context, world, at[0]);

			// ── A downed teammate hauled in ──────────────────────
			ServerPlayer[] mate = new ServerPlayer[1];
			world.getServer().runOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				BlockPos p = at[0];
				mate[0] = MockHunter.in(server.overworld(), net.minecraft.world.level.GameType.SURVIVAL);
				mate[0].teleportTo(server.overworld(), p.getX() + 0.5, Y, p.getZ() + 6.5, Set.of(), 180.0F, 0.0F, true);
				life.shizune.mistinn.team.DownService.knockDown(mate[0]);
				player.teleportTo(server.overworld(), p.getX() + 0.5, Y, p.getZ() + 0.5, Set.of(), 0.0F, 12.0F, true);
				player.setAttached(Skytow.BUGS, new Skytow(SkytowService.BUGS, List.of(), 0));
				life.shizune.mistinn.stamina.StaminaService.restore(player, 100.0F);
			});
			context.waitTicks(10);
			context.runOnClient(mc -> {
				mc.player.setYRot(0.0F);
				mc.player.setXRot(12.0F);
			});
			check(context.computeOnClient(mc -> mc.level.players().stream().anyMatch(other -> other != mc.player && life.shizune.mistinn.team.DownService.isDown(other))),
				"the hunter sees the teammate down");
			context.getInput().holdKey(options -> options.keyShift);
			context.waitTicks(3);
			behindTheWall(context, world, at[0]);
			context.getInput().pressKey(MistinnSkytowLookTest::skytowKey);
			context.waitTicks(3);
			context.getInput().releaseKey(options -> options.keyShift);
			check(world.getServer().computeOnServer(server -> Skytow.of(server.getPlayerList().getPlayers().getFirst()).ready()) == SkytowService.BUGS - 1,
				"crouched, looking at them, a bug goes to haul them in");
			check(context.computeOnClient(mc -> SkytowClient.sample(mc.player.getId()) != null && SkytowClient.sample(mc.player.getId()).kind() == SkytowService.Kind.RESCUE),
				"and the line runs out to them");
			turnedShot(context, -90.0F, "rescue");
			// even with the drawing clock held still, the server lets go the moment the teammate stands
			context.runOnClient(mc -> SkytowClient.preview = 6.0F);
			try {
				world.getServer().runOnServer(server -> life.shizune.mistinn.team.DownService.revive(mate[0], null));
				context.waitTicks(4);
				check(context.computeOnClient(mc -> SkytowClient.sample(mc.player.getId()) == null), "the line is gone when the teammate is up");
			} finally {
				context.runOnClient(mc -> SkytowClient.preview = -1.0F);
			}

			// ── The other way round: the hunter down, hauled in by a teammate's bug ──
			world.getServer().runOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				BlockPos p = at[0];
				mate[0].teleportTo(server.overworld(), p.getX() + 0.5, Y, p.getZ() + 6.5, Set.of(), 180.0F, 0.0F, true);
				mate[0].getInventory().add(new ItemStack(MistinnItems.SKYTOW_CASE));
				mate[0].setAttached(Skytow.BUGS, new Skytow(SkytowService.BUGS, List.of(), 0));
				life.shizune.mistinn.stamina.StaminaService.restore(mate[0], 100.0F);
				player.teleportTo(server.overworld(), p.getX() + 0.5, Y, p.getZ() + 0.5, Set.of(), 0.0F, 0.0F, true);
			});
			context.waitTicks(10);
			world.getServer().runOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				life.shizune.mistinn.team.DownService.knockDown(player);
				check(life.shizune.mistinn.skytow.SkytowRescue.haul(mate[0], player.getId()), "a teammate's bug goes to haul the downed hunter in");
			});
			context.waitTicks(30);
			double gap = world.getServer().computeOnServer(server -> {
				Vec3 between = server.getPlayerList().getPlayers().getFirst().position().subtract(mate[0].position());
				return Math.hypot(between.x, between.z);
			});
			check(gap < life.shizune.mistinn.skytow.SkytowRescue.HOME + 0.8, "down and held still, the hunter came along the ground to the teammate's feet: " + gap);
			check(!world.getServer().computeOnServer(server -> life.shizune.mistinn.skytow.SkytowRescue.hauled(server.getPlayerList().getPlayers().getFirst())),
				"and the line let go there");
			world.getServer().runOnServer(server -> {
				life.shizune.mistinn.team.DownService.revive(server.getPlayerList().getPlayers().getFirst(), null);
				server.getPlayerList().remove(mate[0]);
			});
			context.waitTicks(5);

			// ── The body on the line, tick by tick ───────────────
			world.getServer().runCommand("gamemode creative @a");
			BlockPos p = at[0];
			Vec3 body = new Vec3(p.getX() - 5.5, Y, p.getZ() + 0.5);
			world.getServer().runCommand("summon minecraft:mannequin " + body.x + " " + body.y + " " + body.z + " {Rotation:[0.0f,0.0f],Tags:[\"skytow\"]}");
			context.waitTicks(10);
			int id = world.getServer().computeOnServer(server -> server.overworld().getEntities(net.minecraft.world.entity.EntityTypes.MANNEQUIN,
				e -> e.entityTags().contains("skytow")).getFirst().getId());
			context.runOnClient(mc -> {
				mc.player.getAbilities().flying = true;
				mc.options.setCameraType(CameraType.FIRST_PERSON);
				if (!mc.gui.hud.isHidden()) {
					mc.gui.hud.toggle();
				}
			});
			// the side, three-quarter and front, all about the height of the chest
			double[][] eyes = {{4.0, 0.0, 0.0, 90.0, 9.0}, {2.85, 0.0, 2.85, 135.0, 9.0}, {0.0, 0.0, 4.0, 180.0, 9.0}};
			String[] views = {"side", "three", "front"};
			for (int v = 0; v < eyes.length; v++) {
				double[] eye = eyes[v];
				world.getServer().runCommand("tp @a " + (body.x + eye[0]) + " " + (body.y + eye[1]) + " " + (body.z + eye[2]) + " " + eye[3] + " " + eye[4]);
				context.runOnClient(mc -> mc.player.getAbilities().flying = true);
				context.waitTicks(6);
				frames(context, id, SkytowService.Kind.PULL, body.add(0.0, 3.0, 7.0), PULL_TICKS, "pull-" + views[v]);
				frames(context, id, SkytowService.Kind.CATCH, body.add(0.0, 4.0, 0.0), CATCH_TICKS, "catch-" + views[v]);
				frames(context, id, SkytowService.Kind.SNAP, body.add(0.0, 3.0, 7.0), SNAP_TICKS, "snap-" + views[v]);
				frames(context, id, SkytowService.Kind.RESCUE, body.add(0.0, 0.3, 6.0), RESCUE_TICKS, "rescue-" + views[v]);
			}
			context.runOnClient(mc -> {
				SkytowClient.preview = -1.0F;
				if (mc.gui.hud.isHidden()) {
					mc.gui.hud.toggle();
				}
			});
		}
		dedicated(context);
	}

	/**
	 * On a dedicated server, where every move the hunter sends is checked: a level pull and a steep one carry them and the
	 * server keeps them there, landing back at the height a pull began costs the legs nothing, and a hunter blown into the
	 * air is caught by a bug at no stamina.
	 */
	private static void dedicated(final ClientGameTestContext context) {
		// the test run's own folder, as the server game test does for its own
		try {
			java.nio.file.Files.writeString(Path.of("eula.txt"), "eula=true\n");
		} catch (java.io.IOException e) {
			throw new java.io.UncheckedIOException(e);
		}
		try (TestDedicatedServerContext server = context.worldBuilder().createServer(); TestDedicatedServerConnection connection = server.connect()) {
			connection.waitForChunksRender();
			server.runCommand("gamerule spawn_mobs false");
			server.runCommand("gamerule advance_time false");
			server.runCommand("time set 6000");
			context.waitTicks(20);
			BlockPos[] at = new BlockPos[1];
			server.runOnServer(s -> {
				ServerLevel level = s.overworld();
				ServerPlayer player = player(s);
				at[0] = player.blockPosition().atY(Y);
				BlockPos p = at[0];
				for (int x = -4; x <= 4; x++) {
					for (int z = -4; z <= 30; z++) {
						level.setBlock(p.offset(x, -1, z), Blocks.STONE.defaultBlockState(), 2);
						for (int y = 0; y <= 12; y++) {
							level.setBlock(p.offset(x, y, z), Blocks.AIR.defaultBlockState(), 2);
						}
					}
				}
				player.getInventory().clearContent();
				player.teleportTo(level, p.getX() + 0.5, Y, p.getZ() + 0.5, Set.of(), 0.0F, 0.0F, true);
				player.getInventory().add(new ItemStack(MistinnItems.SKYTOW_CASE));
				SkytowService.keepNow(player);
			});
			context.waitTicks(40);
			pullAndLand(context, server, 0.0F, "level");
			pullAndLand(context, server, -45.0F, "steep");
			artOverTheWire(context, server);

			// blown into the air, and caught
			server.runOnServer(s -> {
				ServerPlayer player = player(s);
				player.setAttached(Skytow.BUGS, new Skytow(SkytowService.BUGS, List.of(), 0));
				BlockPos p = at[0];
				player.teleportTo(s.overworld(), p.getX() + 0.5, Y + 3.0, p.getZ() + 0.5, Set.of(), 0.0F, 0.0F, true);
			});
			context.waitTicks(2);
			float stamina = server.computeOnServer(s -> life.shizune.mistinn.stamina.StaminaService.get(player(s)));
			server.runOnServer(s -> check(player(s).hurtServer(s.overworld(), s.overworld().damageSources().explosion(null, null), 1.0F), "the blast lands"));
			context.waitTick();
			context.getInput().pressKey(MistinnSkytowLookTest::skytowKey);
			context.waitTicks(6);
			check(server.computeOnServer(s -> Skytow.of(player(s)).ready()) == SkytowService.BUGS - 1, "a blow in the air, and a bug catches the hunter");
			check(server.computeOnServer(s -> life.shizune.mistinn.stamina.StaminaService.get(player(s))) >= stamina - 0.01F, "a catch costs no stamina");

			// struck while towed, on the real server: the line snaps
			context.waitTicks(30);
			server.runOnServer(s -> {
				ServerPlayer player = player(s);
				player.setAttached(Skytow.BUGS, new Skytow(SkytowService.BUGS, List.of(), 0));
				life.shizune.mistinn.stamina.StaminaService.restore(player, 100.0F);
			});
			context.runOnClient(mc -> mc.player.setXRot(0.0F));
			context.waitTicks(5);
			context.getInput().pressKey(MistinnSkytowLookTest::skytowKey);
			context.waitTicks(2);
			check(context.computeOnClient(mc -> SkytowClient.busy()), "on the line");
			server.runOnServer(s -> check(player(s).hurtServer(s.overworld(), s.overworld().damageSources().explosion(null, null), 1.0F), "a blast mid-pull"));
			// the pull would run seven ticks; snapped, it ends within a tick or two of the blow
			int after = 0;
			while (after < 3 && context.computeOnClient(mc -> SkytowClient.busy())) {
				context.waitTick();
				after++;
			}
			check(2 + after < SkytowService.PULL_TICKS && !context.computeOnClient(mc -> SkytowClient.busy()), "the pull stopped " + after + " ticks after the blow");
			double speed = context.computeOnClient(mc -> mc.player.getDeltaMovement().horizontalDistance());
			check(speed < SkytowClient.SPEED * 0.5, "and the speed it gave went with it: " + speed);
			check(server.computeOnServer(s -> Skytow.of(player(s)).away().stream().mapToInt(Integer::intValue).max().orElse(0)) > SkytowService.BACK_TICKS,
				"the line snapped, and its bug is longer coming home");
		}
	}

	/** A full charge reaches a dedicated server once, even when the hand releases a moment later. */
	private static void artOverTheWire(final ClientGameTestContext context, final TestDedicatedServerContext server) {
		life.shizune.mistinn.weapon.WeaponStyle style = life.shizune.mistinn.weapon.WeaponStyle.SMASH;
		server.runOnServer(s -> {
			ServerPlayer hunter = player(s);
			hunter.getInventory().setSelectedSlot(0);
			hunter.getInventory().setItem(1, new ItemStack(MistinnItems.SKYTOW_CASE));
			hunter.getInventory().setItem(0, new ItemStack(MistinnCombatTest.iron(style)));
			hunter.setAttached(Skytow.BUGS, new Skytow(2, List.of(), 0));
			life.shizune.mistinn.stamina.StaminaService.restore(hunter, 100.0F);
		});
		context.waitTicks(8);
		Vec3 from = context.computeOnClient(mc -> mc.player.position());
		context.getInput().holdKey(options -> options.keyUse);
		try {
			context.waitTicks(style.chargeTicks + 3);
			context.getInput().pressKey(MistinnSkytowLookTest::skytowKey);
			context.waitTicks(2);
		} finally {
			context.getInput().releaseKey(options -> options.keyUse);
		}
		context.waitTicks(9);
		check(server.computeOnServer(s -> Skytow.of(player(s)).away().size()) == 2 && context.computeOnClient(mc -> Skytow.of(mc.player).ready()) == 0,
			"the hammer sent both bugs on both sides");
		check(server.computeOnServer(s -> player(s).getMainHandItem().getDamageValue()) == life.shizune.mistinn.weapon.HeavyService.DURABILITY,
			"one stroke, even with the release close behind");
		check(server.computeOnServer(s -> player(s).position().distanceToSqr(from)) < 0.2, "the art did not launch the hunter");
		server.runOnServer(s -> player(s).getInventory().setItem(0, ItemStack.EMPTY));
	}

	/** A hunter who comes over the hill after a teammate strung a line still sees what they are walking into. */
	private static void lateArrival(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos floor) {
		ServerPlayer owner = world.getServer().computeOnServer(server -> {
			ServerLevel level = server.overworld();
			ServerPlayer mate = MockHunter.in(level, net.minecraft.world.level.GameType.SURVIVAL);
			mate.teleportTo(level, floor.getX() + 0.5, Y, floor.getZ() + 0.5, Set.of(), 0.0F, 0.0F, true);
			mate.getInventory().add(new ItemStack(MistinnItems.SKYTOW_CASE));
			SkytowService.keepNow(mate);
			level.setBlock(floor.offset(115, -1, 0), Blocks.STONE.defaultBlockState(), 2);
			player(server).teleportTo(level, floor.getX() + 115.5, Y, floor.getZ() + 0.5, Set.of(), 0.0F, 0.0F, true);
			check(SkytowSnares.string(mate, mate.position().add(5.0, 0.0, 0.0)), "a teammate strings a line out of sight");
			return mate;
		});
		context.waitTicks(5);
		check(context.computeOnClient(mc -> SkytowClient.snareCount()) == 0, "the distant hunter is not told of it");
		world.getServer().runOnServer(server -> player(server).teleportTo(server.overworld(), floor.getX() + 2.5, Y, floor.getZ() - 4.5, Set.of(), 0.0F, 12.0F, true));
		context.waitTicks(16);
		check(context.computeOnClient(mc -> SkytowClient.snareCount()) == 1, "coming into reach reveals the line");
		context.takeScreenshot(TestScreenshotOptions.of("snare-arrival").disableCounterPrefix().withDestinationDir(OUT));
		world.getServer().runOnServer(server -> server.getPlayerList().remove(owner));
		context.waitTicks(4);
		check(context.computeOnClient(mc -> SkytowClient.snareCount()) == 0, "the line went with the hunter who strung it");
	}

	private static Path shot(final ClientGameTestContext context, final String name) {
		return context.takeScreenshot(TestScreenshotOptions.of(name).disableCounterPrefix().withDestinationDir(OUT));
	}

	/** Look for the case's marks just left of the stamina bar. */
	private static boolean colour(final Path shot, final int colour) {
		return firstColumn(shot, colour) >= 0;
	}

	private static int firstColumn(final Path shot, final int colour) {
		try (NativeImage image = NativeImage.read(java.nio.file.Files.newInputStream(shot))) {
			for (int y = image.getHeight() * 2 / 3; y < image.getHeight(); y++) {
				// even at the smallest scale the case is outside the hotbar, well clear of the sight itself
				for (int x = 0; x < image.getWidth() / 2 - 91; x++) {
					int rgb = image.getPixel(x, y) & 0xFFFFFF;
					if (rgb == colour || ((rgb & 0xFF) << 16 | rgb & 0xFF00 | rgb >> 16 & 0xFF) == colour) {
						return x;
					}
				}
			}
			return -1;
		} catch (java.io.IOException error) {
			throw new AssertionError(error);
		}
	}

	/** Up the wall with less breath left than another step takes: the legs give out there and then, on both sides. */
	private static void spentOnTheWall(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos p) {
		world.getServer().runOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			player.teleportTo(server.overworld(), p.getX() + 7.5, Y, p.getZ() + 1.5, Set.of(), 0.0F, -5.0F, true);
			player.setAttached(Skytow.BUGS, new Skytow(SkytowService.BUGS, List.of(), 0));
			life.shizune.mistinn.stamina.StaminaService.restore(player, 1000.0F);
		});
		context.waitTicks(30);
		context.getInput().holdKey(options -> options.keyUp);
		context.getInput().pressKey(MistinnSkytowLookTest::skytowKey);
		context.waitFor(mc -> SkytowClient.wallTicks() >= 3, 20);
		world.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst()
			.setAttached(life.shizune.mistinn.registry.MistinnAttachments.STAMINA, SkytowService.WALL_COST - 0.4F));
		context.waitTicks(4);
		int still = context.computeOnClient(mc -> SkytowClient.wallTicks());
		context.getInput().releaseKey(options -> options.keyUp);
		check(still < 0, "without the breath for another step the hunter comes off the wall: " + still);
		world.getServer().runOnServer(server -> life.shizune.mistinn.stamina.StaminaService.restore(server.getPlayerList().getPlayers().getFirst(), 1000.0F));
	}

	/** A wall between the hunter and a downed teammate: what is aimed at is the wall, and a line can be strung before it. */
	private static void behindTheWall(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos p) {
		for (boolean up : new boolean[] {true, false}) {
			world.getServer().runOnServer(server -> {
				for (int x = -2; x <= 2; x++) {
					for (int y = 0; y < 3; y++) {
						server.overworld().setBlock(p.offset(x, y, 4), (up ? Blocks.STONE : Blocks.AIR).defaultBlockState(), 3);
					}
				}
			});
			// the words of the fall lie over the case
			context.runOnClient(mc -> mc.gui.hud.getChat().clearMessages(false));
			context.waitTicks(5);
			check(colour(shot(context, up ? "rescue-walled" : "rescue-clear"), 0x96E7DF) == up,
				up ? "before a wall the snare sight shows, whoever lies behind it" : "with the wall gone the teammate is aimed at again");
		}
	}

	/**
	 * A shot from over the shoulder of the hunter turned to {@code yaw}, so a line running straight out from them is seen
	 * side-on rather than hidden behind their own back.
	 */
	private static void turnedShot(final ClientGameTestContext context, final float yaw, final String name) {
		float[] was = new float[2];
		context.runOnClient(mc -> {
			was[0] = mc.player.getYRot();
			was[1] = mc.player.getXRot();
			mc.player.setYRot(yaw);
			mc.player.setXRot(25.0F);
			mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
		});
		context.waitTicks(2);
		context.takeScreenshot(TestScreenshotOptions.of(name).disableCounterPrefix().withDestinationDir(OUT));
		context.runOnClient(mc -> {
			mc.options.setCameraType(CameraType.FIRST_PERSON);
			mc.player.setYRot(was[0]);
			mc.player.setXRot(was[1]);
		});
	}

	/** One pull on the dedicated server at {@code pitch}, and the landing after it. */
	private static void pullAndLand(final ClientGameTestContext context, final TestDedicatedServerContext server, final float pitch, final String name) {
		context.runOnClient(mc -> {
			mc.player.setYRot(0.0F);
			mc.player.setXRot(pitch);
		});
		context.waitTicks(2);
		Body before = server.computeOnServer(s -> BodyService.get(player(s)));
		int ready = server.computeOnServer(s -> Skytow.of(player(s)).ready());
		Vec3 from = context.computeOnClient(mc -> mc.player.position());
		context.getInput().pressKey(MistinnSkytowLookTest::skytowKey);
		context.waitTicks(50);
		Vec3 client = context.computeOnClient(mc -> mc.player.position());
		Vec3 held = server.computeOnServer(s -> player(s).position());
		check(client.z - from.z > 3.0, name + " pull carries the hunter on a real server: " + from + " to " + client);
		check(client.distanceTo(held) < 0.5, name + " pull is kept by the server, not pulled back: " + client + " against " + held);
		check(server.computeOnServer(s -> Skytow.of(player(s)).ready()) == ready - 1, name + " pull spends a bug");
		Body after = server.computeOnServer(s -> BodyService.get(player(s)));
		check(after.equals(before), name + " pull lands back at the height it began, and the legs pay nothing: " + before + " to " + after);
	}

	private static ServerPlayer player(final net.minecraft.server.MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void frames(final ClientGameTestContext context, final int id, final SkytowService.Kind kind, final Vec3 anchor, final float[] ticks, final String name) {
		for (float t : ticks) {
			context.runOnClient(mc -> {
				SkytowClient.preview = t;
				SkytowClient.show(id, kind, anchor);
			});
			context.waitTick();
			String tick = String.valueOf(t).replace('.', '_');
			context.takeScreenshot(TestScreenshotOptions.of(name + "-" + tick).disableCounterPrefix().withDestinationDir(OUT));
		}
	}

	static KeyMapping skytowKey(final Options options) {
		return java.util.Arrays.stream(options.keyMappings).filter(k -> k.getName().equals("key.mistinn.skytow")).findFirst().orElseThrow();
	}
}
