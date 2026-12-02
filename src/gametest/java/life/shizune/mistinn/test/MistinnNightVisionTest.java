package life.shizune.mistinn.test;

import com.mojang.blaze3d.platform.NativeImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.body.BodyGear;
import life.shizune.mistinn.client.gear.DetectorClient;
import life.shizune.mistinn.client.gear.NightVisionClient;
import life.shizune.mistinn.gear.NightVision;
import life.shizune.mistinn.grid.GridService;
import life.shizune.mistinn.registry.MistinnAttachments;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.tier.Tier;
import life.shizune.mistinn.tier.Tiers;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import life.shizune.mistinn.grid.GridWear;

/**
 * The night-vision goggles: cheap and still tier VI, they go where a mask goes and guard the face a little; an empty
 * hand at the air flicks them on (the hunter is told, everyone sees the lenses lit) and the world dims while a creature
 * in sight turns white, though not one behind a wall; flicking costs nothing, a blow to the face wears them, a fall does
 * not; taken off, they are off.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnNightVisionTest implements FabricClientGameTest {
	private static final int Y = 200;
	private static final Path DIR = Path.of("night_vision");

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("gamemode survival @a");
			world.getServer().runCommand("difficulty easy");
			world.getServer().runCommand("gamerule spawn_mobs false");
			world.getServer().runCommand("gamerule advance_time false");
			world.getServer().runCommand("time set 18000");
			context.waitTicks(20);
			BlockPos[] at = new BlockPos[1];
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				ServerPlayer player = player(server);
				at[0] = player.blockPosition().atY(Y);
				BlockPos p = at[0];
				for (int x = -8; x <= 8; x++) {
					for (int z = -8; z <= 10; z++) {
						level.setBlock(p.offset(x, -1, z), Blocks.STONE.defaultBlockState(), 2);
						for (int y = 0; y <= 4; y++) {
							level.setBlock(p.offset(x, y, z), Blocks.AIR.defaultBlockState(), 2);
						}
					}
				}
				player.teleportTo(level, p.getX() + 0.5, Y, p.getZ() + 0.5, Set.of(), 0.0F, 0.0F, true);
				player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
				// a zombie five steps ahead, standing still and facing the hunter
				Zombie zombie = EntityTypes.ZOMBIE.create(level, EntitySpawnReason.COMMAND);
				zombie.snapTo(p.getX() + 0.5, Y, p.getZ() + 5.5, 180.0F, 0.0F);
				zombie.setNoAi(true);
				zombie.setPersistenceRequired();
				zombie.setItemSlot(EquipmentSlot.HEAD, new ItemStack(net.minecraft.world.item.Items.IRON_HELMET));
				level.addFreshEntity(zombie);

				ItemStack goggles = new ItemStack(MistinnItems.NIGHT_VISION);
				check(Tiers.of(goggles) == Tier.VI, "the goggles are tier VI");
				check(server.getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE, Mistinn.id("night_vision"))).isPresent(),
					"and there is a recipe for them");
				player.containerMenu.setCarried(goggles);
				GridWear.maskSlot(player);
				check(NightVision.is(GridService.get(player).mask()) && player.containerMenu.getCarried().isEmpty(), "they go where a mask goes");
				check(BodyGear.faceArmor(player, false) == NightVision.ARMOR, "and guard the face a little: " + BodyGear.faceArmor(player, false));
				check(!NightVision.on(player), "they are put on switched off");
			});
			context.waitTicks(10);
			check(context.computeOnClient(mc -> mc.player.getAttachedOrElse(MistinnAttachments.WORN_MASK, -1)) == NightVision.WORN,
				"everyone sees the goggles on the hunter");
			int whiteOff = whites(context.takeScreenshot(TestScreenshotOptions.of("off").disableCounterPrefix().withDestinationDir(DIR)));

			// an empty hand at the air flicks them on
			context.runOnClient(DetectorClient::used);
			context.waitTicks(10);
			check(world.getServer().computeOnServer(server -> NightVision.on(player(server))), "an empty hand at the air flicks them on");
			check(eventually(context, () -> context.computeOnClient(mc -> NightVision.on(mc.player))), "the hunter is told");
			context.waitTicks(30);
			check(context.computeOnClient(mc -> mc.player.getAttachedOrElse(MistinnAttachments.WORN_MASK, -1)) == NightVision.WORN_LIT,
				"everyone sees the lenses lit");
			check(context.computeOnClient(mc -> NightVisionClient.level(1.0F)) == 1.0F, "the tube is all the way up");
			int whiteOn = whites(context.takeScreenshot(TestScreenshotOptions.of("on").disableCounterPrefix().withDestinationDir(DIR)));
			check(whiteOn > 600 && whiteOn > whiteOff * 8, "the zombie in sight shows white: " + whiteOn + " white pixels, " + whiteOff + " before");

			// a wall between them: it is hidden, and does not show through
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				for (int x = -3; x <= 3; x++) {
					for (int y = 0; y <= 3; y++) {
						level.setBlock(at[0].offset(x, y, 3), Blocks.STONE.defaultBlockState(), 2);
					}
				}
			});
			context.waitTicks(10);
			int whiteWall = whites(context.takeScreenshot(TestScreenshotOptions.of("wall").disableCounterPrefix().withDestinationDir(DIR)));
			check(whiteWall < whiteOn / 10, "not through a wall: " + whiteWall + " white pixels");
			world.getServer().runOnServer(server -> {
				for (int x = -3; x <= 3; x++) {
					for (int y = 0; y <= 3; y++) {
						server.overworld().setBlock(at[0].offset(x, y, 3), Blocks.AIR.defaultBlockState(), 2);
					}
				}
			});

			// seen from outside: the goggles over the eyes, the lenses lit; and over a helmet
			context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
			context.waitTicks(5);
			context.takeScreenshot(TestScreenshotOptions.of("goggles-front").disableCounterPrefix().withDestinationDir(DIR));
			world.getServer().runOnServer(server -> player(server).setItemSlot(EquipmentSlot.HEAD, new ItemStack(MistinnItems.HELMETS.getFirst())));
			context.waitTicks(5);
			context.takeScreenshot(TestScreenshotOptions.of("goggles-helmet").disableCounterPrefix().withDestinationDir(DIR));
			context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
			context.waitTicks(5);
			context.takeScreenshot(TestScreenshotOptions.of("goggles-back").disableCounterPrefix().withDestinationDir(DIR));
			context.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));

			// flicking costs nothing; a blow to the face wears them, a fall does not
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				check(GridService.get(player).mask().getDamageValue() == 0, "flicking them on wore nothing");
				BodyGear.wearMask(player, 8.0F, false);
				check(GridService.get(player).mask().getDamageValue() == 2, "a blow to the face wears them: " + GridService.get(player).mask().getDamageValue());
				player.damageCooldownTime = 0;
				player.hurtServer((ServerLevel) player.level(), player.damageSources().fall(), 2.0F);
				check(GridService.get(player).mask().getDamageValue() == 2, "a fall does not");
			});

			// flicked off again
			context.waitTicks(40);
			context.runOnClient(DetectorClient::used);
			context.waitTicks(10);
			check(!world.getServer().computeOnServer(server -> NightVision.on(player(server))), "flicked again, they are off");
			context.waitTicks(10);
			check(context.computeOnClient(mc -> NightVisionClient.level(1.0F)) == 0.0F, "and the world is as it was");

			// on, then taken off: off
			context.waitTicks(30);
			context.runOnClient(DetectorClient::used);
			context.waitTicks(10);
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				check(NightVision.on(player), "on again");
				GridService.set(player, GridService.get(player).withMask(ItemStack.EMPTY));
				check(!NightVision.on(player), "taken off, they are off");
				// the detector's wear is its charge: a blow to the face does not spend it
				player.containerMenu.setCarried(new ItemStack(MistinnItems.DETECTOR));
				GridWear.maskSlot(player);
				BodyGear.wearMask(player, 8.0F, false);
				check(GridService.get(player).mask().getDamageValue() == 0, "a blow to the face spends none of a detector's charge");
			});
			context.waitTicks(10);
			check(context.computeOnClient(mc -> NightVisionClient.level(1.0F)) == 0.0F, "the world is as it was once they are off the face");
		}
	}

	/** Pure white pixels in the middle of the view, where the zombie stands (above the subtitles). */
	private static int whites(final Path shot) {
		try (NativeImage image = NativeImage.read(Files.newInputStream(shot))) {
			int count = 0;
			for (int y = image.getHeight() / 5; y < image.getHeight() * 37 / 50; y++) {
				for (int x = image.getWidth() * 7 / 20; x < image.getWidth() * 13 / 20; x++) {
					int c = image.getPixel(x, y);
					int r = c >> 16 & 0xFF;
					int g = c >> 8 & 0xFF;
					int b = c & 0xFF;
					if (r >= 245 && g >= 245 && b >= 245) {
						count++;
					}
				}
			}
			Mistinn.LOGGER.info("[mistinn night vision] {}: {} white pixels", shot.getFileName(), count);
			return count;
		} catch (java.io.IOException error) {
			throw new AssertionError(error);
		}
	}

	/** Whether something comes true within a second (what the server sets reaches the client a tick or two later). */
	private static boolean eventually(final ClientGameTestContext context, final java.util.function.BooleanSupplier test) {
		for (int i = 0; i < 20; i++) {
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
		Mistinn.LOGGER.info("[mistinn night vision] ok: {}", what);
	}
}
