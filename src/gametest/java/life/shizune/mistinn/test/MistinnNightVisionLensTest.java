package life.shizune.mistinn.test;

import com.mojang.blaze3d.platform.NativeImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.client.gear.DetectorClient;
import life.shizune.mistinn.client.gear.NightVisionClient;
import life.shizune.mistinn.client.gear.NightVisionLens;
import life.shizune.mistinn.gear.NightVision;
import life.shizune.mistinn.grid.GridService;
import life.shizune.mistinn.registry.MistinnItems;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.WallTorchBlock;
import life.shizune.mistinn.grid.GridWear;

/**
 * The goggles' passives while switched on: a worn tube steps down by what is left of its wear (each step at its edge),
 * and a failing one cuts the stalking mode short; the lens reads the distance to the creature under the crosshair, and
 * only {@code null.null} once the tube is worn under a quarter; standing still draws the tube's reach out; a creature on
 * the move is ringed in crimson, a still one is not, and one behind a wall never; and flames show white only where they
 * burn.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnNightVisionLensTest implements FabricClientGameTest {
	private static final int Y = 200;
	private static final Path DIR = Path.of("night_vision_lens");

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		// the steps of wear, at their edges
		check(NightVision.wear(1.0F) == NightVision.Wear.SOUND && NightVision.wear(0.75F) == NightVision.Wear.SOUND, "sound from three quarters up");
		check(NightVision.wear(0.7499F) == NightVision.Wear.SNOW && NightVision.wear(0.5F) == NightVision.Wear.SNOW, "snow from half");
		check(NightVision.wear(0.4999F) == NightVision.Wear.SCANLINES && NightVision.wear(0.25F) == NightVision.Wear.SCANLINES, "scan lines from a quarter");
		check(NightVision.wear(0.2499F) == NightVision.Wear.NO_RANGE && NightVision.wear(0.10F) == NightVision.Wear.NO_RANGE, "no range from a tenth");
		check(NightVision.wear(0.0999F) == NightVision.Wear.FAILING && NightVision.wear(0.0F) == NightVision.Wear.FAILING, "failing under a tenth");
		check(NightVision.Wear.FAILING.atLeast(NightVision.Wear.NO_RANGE) && !NightVision.Wear.SNOW.atLeast(NightVision.Wear.SCANLINES),
			"each step keeps the faults before it");

		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("gamemode survival @a");
			world.getServer().runCommand("difficulty easy");
			world.getServer().runCommand("gamerule spawn_mobs false");
			world.getServer().runCommand("gamerule advance_time false");
			world.getServer().runCommand("time set 18000");
			context.waitTicks(20);
			BlockPos[] at = new BlockPos[1];
			int[] zombieId = new int[1];
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				ServerPlayer player = player(server);
				at[0] = player.blockPosition().atY(Y);
				BlockPos p = at[0];
				for (int x = -8; x <= 8; x++) {
					for (int z = -8; z <= 12; z++) {
						level.setBlock(p.offset(x, -1, z), Blocks.STONE.defaultBlockState(), 2);
						for (int y = 0; y <= 4; y++) {
							level.setBlock(p.offset(x, y, z), Blocks.AIR.defaultBlockState(), 2);
						}
					}
				}
				player.teleportTo(level, p.getX() + 0.5, Y, p.getZ() + 0.5, Set.of(), 0.0F, 0.0F, true);
				player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
				Zombie zombie = EntityTypes.ZOMBIE.create(level, EntitySpawnReason.COMMAND);
				zombie.snapTo(p.getX() + 0.5, Y, p.getZ() + 6.5, 180.0F, 0.0F);
				zombie.setNoAi(true);
				zombie.setPersistenceRequired();
				level.addFreshEntity(zombie);
				zombieId[0] = zombie.getId();
				// flames to the left: a torch, a wall torch, a lantern standing and one hanging, a lit furnace
				BlockPos f = p.offset(3, 0, 4);
				level.setBlock(f, Blocks.TORCH.defaultBlockState(), 2);
				level.setBlock(f.offset(1, 0, 1), Blocks.STONE.defaultBlockState(), 2);
				level.setBlock(f.offset(1, 1, 0), Blocks.WALL_TORCH.defaultBlockState().setValue(WallTorchBlock.FACING, Direction.WEST), 2);
				level.setBlock(f.offset(-1, 0, 2), Blocks.LANTERN.defaultBlockState(), 2);
				level.setBlock(f.offset(1, 3, 2), Blocks.STONE.defaultBlockState(), 2);
				level.setBlock(f.offset(1, 2, 2), Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true), 2);
				level.setBlock(f.offset(2, 0, 3), Blocks.FURNACE.defaultBlockState()
					.setValue(net.minecraft.world.level.block.FurnaceBlock.FACING, Direction.NORTH)
					.setValue(net.minecraft.world.level.block.FurnaceBlock.LIT, true), 2);

				player.containerMenu.setCarried(new ItemStack(MistinnItems.NIGHT_VISION));
				GridWear.maskSlot(player);
			});
			context.waitTicks(10);
			context.runOnClient(DetectorClient::used);
			check(eventually(context, () -> context.computeOnClient(mc -> NightVision.on(mc.player))), "the goggles are on");
			context.waitTicks(30);

			// the range finder: the zombie six blocks ahead
			check(eventually(context, () -> context.computeOnClient(mc -> NightVisionLens.distance() > 4.5 && NightVisionLens.distance() < 6.5)),
				"the lens reads the zombie ahead: " + context.computeOnClient(mc -> NightVisionLens.distance()));
			String reading = context.computeOnClient(NightVisionLens::readout);
			check(reading != null && reading.matches("DIST 00[456]\\.\\d m"), "as DIST 00x.x m: " + reading);
			Path sound = context.takeScreenshot(TestScreenshotOptions.of("on-sound").disableCounterPrefix().withDestinationDir(DIR));
			check(blue(sound) > 40, "the readout shows in ice blue low in the right corner");
			// looking up at the sky, nothing to read
			context.runOnClient(mc -> mc.player.setXRot(-80.0F));
			context.waitTicks(3);
			check(context.computeOnClient(NightVisionLens::readout) == null, "nothing under the crosshair, nothing read");
			context.runOnClient(mc -> mc.player.setXRot(0.0F));

			// standing still draws the tube out
			check(eventually(context, () -> context.computeOnClient(mc -> NightVisionLens.focus(1.0F) >= 0.999F), 80), "standing still, the tube settles");
			check(context.computeOnClient(mc -> NightVisionLens.reach()) == NightVisionLens.FOCUS_RANGE, "and reaches out to its focus range");
			context.takeScreenshot(TestScreenshotOptions.of("focus").disableCounterPrefix().withDestinationDir(DIR));
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				player.teleportTo(server.overworld(), player.getX() + 1.0, Y, player.getZ(), Set.of(), 0.0F, 0.0F, true);
			});
			check(eventually(context, () -> context.computeOnClient(mc -> NightVisionLens.focus(1.0F) < 0.5F)), "moving, it lets go");
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				player.teleportTo(server.overworld(), at[0].getX() + 0.5, Y, at[0].getZ() + 0.5, Set.of(), 0.0F, 0.0F, true);
			});
			context.waitTicks(5);

			// a still creature is white and not ringed; one on the move is ringed in crimson
			check(!context.computeOnClient(mc -> NightVisionLens.ringed(zombie(mc, zombieId[0]))), "a still zombie is not ringed");
			for (int i = 0; i < 6; i++) {
				final int step = i;
				world.getServer().runOnServer(server -> {
					LivingEntity zombie = (LivingEntity) server.overworld().getEntity(zombieId[0]);
					zombie.snapTo(at[0].getX() + 0.5 + (step % 2 == 0 ? 0.4 : -0.4), Y, at[0].getZ() + 6.5, 180.0F, 0.0F);
				});
				context.waitTicks(2);
			}
			check(context.computeOnClient(mc -> NightVisionLens.ringed(zombie(mc, zombieId[0]))), "a zombie on the move is ringed");
			Path moving = context.takeScreenshot(TestScreenshotOptions.of("moving").disableCounterPrefix().withDestinationDir(DIR));
			check(crimson(moving) > 30, "ringed in crimson: " + crimson(moving));
			context.waitTicks(20);
			check(!context.computeOnClient(mc -> NightVisionLens.ringed(zombie(mc, zombieId[0]))), "standing again, the ring is gone");
			// a wall between: never ringed
			world.getServer().runOnServer(server -> {
				for (int x = -3; x <= 3; x++) {
					for (int y = 0; y <= 3; y++) {
						server.overworld().setBlock(at[0].offset(x, y, 3), Blocks.STONE.defaultBlockState(), 2);
					}
				}
			});
			for (int i = 0; i < 6; i++) {
				final int step = i;
				world.getServer().runOnServer(server -> {
					LivingEntity zombie = (LivingEntity) server.overworld().getEntity(zombieId[0]);
					zombie.snapTo(at[0].getX() + 0.5 + (step % 2 == 0 ? 0.4 : -0.4), Y, at[0].getZ() + 6.5, 180.0F, 0.0F);
				});
				context.waitTicks(2);
			}
			check(!context.computeOnClient(mc -> NightVisionLens.ringed(zombie(mc, zombieId[0]))), "behind a wall, not ringed");
			Path walled = context.takeScreenshot(TestScreenshotOptions.of("moving-wall").disableCounterPrefix().withDestinationDir(DIR));
			check(crimson(walled) < 10, "and no crimson shows through: " + crimson(walled));
			world.getServer().runOnServer(server -> {
				for (int x = -3; x <= 3; x++) {
					for (int y = 0; y <= 3; y++) {
						server.overworld().setBlock(at[0].offset(x, y, 3), Blocks.AIR.defaultBlockState(), 2);
					}
				}
			});

			// flames white only where they burn
			context.runOnClient(mc -> mc.player.setYRot(-40.0F));
			context.waitTicks(15);
			check(context.computeOnClient(mc -> NightVisionClient.flames()) >= 5, "the flames are found: " + context.computeOnClient(mc -> NightVisionClient.flames()));
			context.takeScreenshot(TestScreenshotOptions.of("flames").disableCounterPrefix().withDestinationDir(DIR));
			context.runOnClient(mc -> mc.player.setYRot(0.0F));

			// worn: the steps show, and under a quarter the range finder is gone
			wear(world, 50);
			context.waitTicks(40);
			context.takeScreenshot(TestScreenshotOptions.of("worn-snow").disableCounterPrefix().withDestinationDir(DIR));
			wear(world, 90);
			context.waitTicks(40);
			context.takeScreenshot(TestScreenshotOptions.of("worn-scanlines").disableCounterPrefix().withDestinationDir(DIR));
			wear(world, 130);
			context.waitTicks(5);
			check("DIST null.null m".equals(context.computeOnClient(NightVisionLens::readout)), "under a quarter, the lens reads null.null");
			context.takeScreenshot(TestScreenshotOptions.of("worn-no-range").disableCounterPrefix().withDestinationDir(DIR));
			wear(world, 146);
			context.waitTicks(20);
			context.takeScreenshot(TestScreenshotOptions.of("worn-failing").disableCounterPrefix().withDestinationDir(DIR));

			// a failing tube holds the stalking mode three seconds less, and the bar knows it
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				check(NightVision.stalkTime(GridService.get(player).mask()) == NightVision.STALK_TIME - NightVision.FAILING_CUT, "a failing tube stalks shorter");
				long now = player.level().getGameTime();
				check(NightVision.stalk(player), "it can still be pushed with 14 wear left");
				check(player.getAttached(NightVision.STALKING) - now == NightVision.STALK_TIME - NightVision.FAILING_CUT, "for twelve seconds");
			});
			check(eventually(context, () -> context.computeOnClient(mc -> mc.player.getAttachedOrElse(NightVision.STALK_SPAN, 0)
				== NightVision.STALK_TIME - NightVision.FAILING_CUT)), "the hunter is told how long it holds");
			context.takeScreenshot(TestScreenshotOptions.of("worn-failing-stalk").disableCounterPrefix().withDestinationDir(DIR));
			world.getServer().runOnServer(server -> NightVision.endStalk(player(server)));
		}
	}

	private static void wear(final TestSingleplayerContext world, final int damage) {
		world.getServer().runOnServer(server -> {
			ServerPlayer player = player(server);
			ItemStack goggles = GridService.get(player).mask().copy();
			goggles.setDamageValue(damage);
			GridService.set(player, GridService.get(player).withMask(goggles));
		});
	}

	private static LivingEntity zombie(final net.minecraft.client.Minecraft mc, final int id) {
		return (LivingEntity) mc.level.getEntity(id);
	}

	/** Ice-blue pixels low in the right corner, where the readout sits. */
	private static int blue(final Path shot) {
		return count(shot, true, (r, g, b) -> b > 200 && g > 160 && r > 110 && r < 200 && b > r + 40);
	}

	/** Crimson pixels anywhere in the middle of the view. */
	private static int crimson(final Path shot) {
		return count(shot, false, (r, g, b) -> r > 150 && g < 70 && b < 90);
	}

	private interface Colour {
		boolean is(int r, int g, int b);
	}

	private static int count(final Path shot, final boolean corner, final Colour colour) {
		try (NativeImage image = NativeImage.read(Files.newInputStream(shot))) {
			int count = 0;
			int x0 = corner ? image.getWidth() * 3 / 4 : image.getWidth() / 5;
			int x1 = corner ? image.getWidth() : image.getWidth() * 4 / 5;
			int y0 = corner ? image.getHeight() * 3 / 4 : image.getHeight() / 8;
			int y1 = corner ? image.getHeight() : image.getHeight() * 7 / 10;
			for (int y = y0; y < y1; y++) {
				for (int x = x0; x < x1; x++) {
					int c = image.getPixel(x, y);
					int r = c >> 16 & 0xFF;
					int g = c >> 8 & 0xFF;
					int b = c & 0xFF;
					// the marks round the crosshair are not the creature's ring
					boolean centre = Math.abs(x - image.getWidth() / 2) < 40 && Math.abs(y - image.getHeight() / 2) < 40;
					if (!(centre && !corner) && colour.is(r, g, b)) {
						count++;
					}
				}
			}
			Mistinn.LOGGER.info("[mistinn night vision lens] {}: {} matching pixels", shot.getFileName(), count);
			return count;
		} catch (java.io.IOException error) {
			throw new AssertionError(error);
		}
	}

	private static boolean eventually(final ClientGameTestContext context, final java.util.function.BooleanSupplier test) {
		return eventually(context, test, 20);
	}

	private static boolean eventually(final ClientGameTestContext context, final java.util.function.BooleanSupplier test, final int ticks) {
		for (int i = 0; i < ticks; i++) {
			if (test.getAsBoolean()) {
				return true;
			}
			context.waitTick();
		}
		return test.getAsBoolean();
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void check(final boolean ok, final String what) {
		if (!ok) {
			throw new AssertionError("failed: " + what);
		}
		Mistinn.LOGGER.info("[mistinn night vision lens] ok: {}", what);
	}
}
