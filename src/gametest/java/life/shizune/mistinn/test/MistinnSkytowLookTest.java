package life.shizune.mistinn.test;

import java.nio.file.Path;
import java.util.Set;
import life.shizune.mistinn.client.skytow.SkytowClient;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.skytow.Skytow;
import life.shizune.mistinn.skytow.SkytowService;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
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
import net.minecraft.world.phys.Vec3;
import static life.shizune.mistinn.test.MistinnClientGameTest.check;

/**
 * 曳空 as a hunter uses it and as others see it: the bugs beside the stamina bar, a real pull off the ground (the hunter
 * goes forward and up, a bug leaves the case), a pull into a wall that runs up it, and the body on the line frozen tick
 * by tick on a mannequin, from the side, three-quarter and front, for the frame strips. Writes to skytow/.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnSkytowLookTest implements FabricClientGameTest {
	private static final int Y = 200;
	private static final Path OUT = Path.of("skytow");
	/** Where the pull is frozen, in ticks: the bug flying out, the pull, the slack. */
	private static final float[] PULL_TICKS = {0.5F, 1.0F, 2.0F, 3.0F, 5.0F, 7.0F, 9.0F, 11.0F, 13.0F};
	private static final float[] CATCH_TICKS = {0.5F, 1.5F, 3.0F, 6.0F, 9.0F, 12.0F};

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
			}
			context.runOnClient(mc -> {
				SkytowClient.preview = -1.0F;
				if (mc.gui.hud.isHidden()) {
					mc.gui.hud.toggle();
				}
			});
		}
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

	private static KeyMapping skytowKey(final Options options) {
		return java.util.Arrays.stream(options.keyMappings).filter(k -> k.getName().equals("key.mistinn.skytow")).findFirst().orElseThrow();
	}
}
