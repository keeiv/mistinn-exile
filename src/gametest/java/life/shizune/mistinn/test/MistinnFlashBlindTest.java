package life.shizune.mistinn.test;

import com.mojang.blaze3d.platform.NativeImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.body.BodyGear;
import life.shizune.mistinn.client.gear.FlashBlindClient;
import life.shizune.mistinn.gear.FlashBlind;
import life.shizune.mistinn.grid.Area;
import life.shizune.mistinn.grid.GridActionPayload;
import life.shizune.mistinn.grid.GridService;
import life.shizune.mistinn.registry.MistinnItems;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

/**
 * The night-vision goggles worn through on the face burst there and leave the hunter flash-blind: the view goes black
 * but for white edges of the still world (in daylight, with a torch, a campfire and a zombie before them, nothing of
 * colour shows, not the minimap either); in the pack each thing must be felt for, one that cannot be told shows as a
 * question mark, and what is not yet told cannot be taken; then sight comes back and all is as it was.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnFlashBlindTest implements FabricClientGameTest {
	private static final int Y = 200;
	private static final Path DIR = Path.of("flash_blind");
	/** Things for the pack, from which one that can be told and one that cannot are picked. */
	private static final List<Item> THINGS = List.of(Items.BREAD, Items.APPLE, Items.COOKED_BEEF, Items.ARROW, Items.STRING, Items.FLINT, Items.BONE,
		Items.PAPER, Items.FEATHER, Items.COAL, Items.IRON_INGOT, Items.GOLD_INGOT, Items.DIAMOND, Items.EMERALD, Items.REDSTONE, Items.GLASS_BOTTLE,
		Items.SUGAR, Items.WHEAT, Items.CARROT, Items.POTATO, Items.LEATHER, Items.SLIME_BALL, Items.GUNPOWDER, Items.ENDER_PEARL);

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		Item told = THINGS.stream().filter(item -> !FlashBlind.unfelt(item)).findFirst().orElseThrow();
		Item untold = THINGS.stream().filter(FlashBlind::unfelt).findFirst().orElseThrow(() -> new AssertionError("no thing among them that cannot be told"));
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("gamemode survival @a");
			world.getServer().runCommand("difficulty easy");
			world.getServer().runCommand("gamerule spawn_mobs false");
			world.getServer().runCommand("gamerule advance_time false");
			world.getServer().runCommand("time set noon");
			context.waitTicks(20);
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				ServerPlayer player = player(server);
				BlockPos p = player.blockPosition().atY(Y);
				for (int x = -10; x <= 10; x++) {
					for (int z = -10; z <= 12; z++) {
						level.setBlock(p.offset(x, -1, z), Blocks.STONE.defaultBlockState(), 2);
						for (int y = 0; y <= 4; y++) {
							level.setBlock(p.offset(x, y, z), Blocks.AIR.defaultBlockState(), 2);
						}
					}
				}
				// a wall ahead with a doorway, a torch and a campfire, and a zombie in front of them
				for (int x = -4; x <= 4; x++) {
					for (int y = 0; y <= 2; y++) {
						if (x != 0 || y == 2) {
							level.setBlock(p.offset(x, y, 7), Blocks.STONE_BRICKS.defaultBlockState(), 2);
						}
					}
				}
				level.setBlock(p.offset(-2, 0, 5), Blocks.TORCH.defaultBlockState(), 2);
				level.setBlock(p.offset(2, 0, 5), Blocks.CAMPFIRE.defaultBlockState(), 2);
				Zombie zombie = EntityTypes.ZOMBIE.create(level, EntitySpawnReason.COMMAND);
				zombie.snapTo(p.getX() + 0.5, Y, p.getZ() + 4.0, 180.0F, 0.0F);
				zombie.setNoAi(true);
				level.addFreshEntity(zombie);
				player.teleportTo(level, p.getX() + 0.5, Y, p.getZ() + 0.5, Set.of(), 0.0F, 10.0F, true);
				// the pack: a backpack, and in it one thing that can be told by feel and one that cannot
				GridService.set(player, GridService.get(player).withBackpack(new ItemStack(MistinnItems.BACKPACKS.get(2))));
				check(GridService.insert(player, new ItemStack(told, 3)) && GridService.insert(player, new ItemStack(untold, 2)), "the pack is packed");
				// goggles all but worn through, on the face
				ItemStack goggles = new ItemStack(MistinnItems.NIGHT_VISION);
				goggles.setDamageValue(goggles.getMaxDamage() - 1);
				GridService.set(player, GridService.get(player).withMask(goggles));
			});
			context.waitTicks(10);
			context.takeScreenshot(TestScreenshotOptions.of("before").disableCounterPrefix().withDestinationDir(DIR));

			// a blow on the face wears them through: they burst
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				BodyGear.wearMask(player, 8.0F, false);
				check(GridService.get(player).mask().isEmpty(), "the goggles are worn through");
				check(FlashBlind.blind(player), "and burst: the hunter is flash-blind");
			});
			context.waitTicks(3);
			check(context.computeOnClient(mc -> FlashBlindClient.sees()), "the sparks are seen a moment first");
			context.waitTicks(60);
			check(context.computeOnClient(mc -> !FlashBlindClient.sees()), "then the sight is gone");
			int edges = context.computeOnClient(mc -> FlashBlindClient.edges());
			check(edges > 40, "the still world's edges show: " + edges);
			// the game's own notices (a recipe learned from what was packed) are no part of what the hunter sees
			context.runOnClient(mc -> mc.gui.toastManager().clear());
			context.waitTicks(1);
			int[] view = colours(context.takeScreenshot(TestScreenshotOptions.of("blind").disableCounterPrefix().withDestinationDir(DIR)));
			check(view[0] == 0, "nothing of colour shows (the torch, the campfire, the zombie, the minimap): " + view[0] + " coloured pixels");
			check(view[1] > 150, "but white lines do: " + view[1] + " bright pixels");

			// the pack, by feel
			context.setScreen(() -> new InventoryScreen(context.computeOnClient(mc -> mc.player)));
			context.waitTicks(2);
			check(context.computeOnClient(mc -> !FlashBlindClient.told(new ItemStack(told))), "nothing in the pack is told at first");
			int at = context.computeOnClient(mc -> {
				List<life.shizune.mistinn.grid.Placed> items = life.shizune.mistinn.client.grid.GridPanel.inventory(mc.player).items(Area.BACKPACK);
				for (int i = 0; i < items.size(); i++) {
					if (items.get(i).stack().is(untold)) {
						return i;
					}
				}
				return -1;
			});
			check(at >= 0 && context.computeOnClient(mc -> FlashBlindClient.blocks(GridActionPayload.PICK, Area.BACKPACK, at, 0, 0)),
				"what is not yet told cannot be taken");
			context.takeScreenshot(TestScreenshotOptions.of("pack-feeling").disableCounterPrefix().withDestinationDir(DIR));
			context.waitTicks(200);
			check(context.computeOnClient(mc -> FlashBlindClient.told(new ItemStack(told))), "felt for a while, one thing is told");
			check(context.computeOnClient(mc -> !FlashBlindClient.told(new ItemStack(untold)) && FlashBlindClient.known()[1] >= 1),
				"the other cannot be told by feel");
			check(context.computeOnClient(mc -> FlashBlindClient.tooltip(new ItemStack(untold))).getString().equals(
				net.minecraft.network.chat.Component.translatable("gui.mistinn.felt.unknown").getString()), "it says so");
			context.takeScreenshot(TestScreenshotOptions.of("pack-felt").disableCounterPrefix().withDestinationDir(DIR));
			context.setScreen(() -> null);

			// sight comes back
			world.getServer().runOnServer(server -> player(server).setAttached(FlashBlind.UNTIL, server.overworld().getGameTime() + 80));
			context.waitTicks(40);
			context.takeScreenshot(TestScreenshotOptions.of("easing").disableCounterPrefix().withDestinationDir(DIR));
			context.waitTicks(60);
			check(context.computeOnClient(mc -> FlashBlindClient.sees() && FlashBlindClient.told(new ItemStack(untold))), "sight comes back, and the pack with it");
			check(!world.getServer().computeOnServer(server -> FlashBlind.blind(player(server))), "and the hunter is no longer blind");
		}
	}

	/** In the top seven tenths of the view (under the hotbar and chat): pixels of colour, and bright pixels. */
	private static int[] colours(final Path shot) {
		try (NativeImage image = NativeImage.read(Files.newInputStream(shot))) {
			int coloured = 0;
			int bright = 0;
			for (int y = 0; y < image.getHeight() * 7 / 10; y++) {
				for (int x = 0; x < image.getWidth(); x++) {
					int c = image.getPixel(x, y);
					int r = c >> 16 & 0xFF;
					int g = c >> 8 & 0xFF;
					int b = c & 0xFF;
					if (Math.max(r, Math.max(g, b)) - Math.min(r, Math.min(g, b)) > 14) {
						coloured++;
					}
					if (r > 150 && g > 150 && b > 150) {
						bright++;
					}
				}
			}
			Mistinn.LOGGER.info("[mistinn flash blind] {}: {} coloured, {} bright", shot.getFileName(), coloured, bright);
			return new int[] {coloured, bright};
		} catch (java.io.IOException error) {
			throw new AssertionError(error);
		}
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void check(final boolean ok, final String what) {
		if (!ok) {
			throw new AssertionError("failed: " + what);
		}
		Mistinn.LOGGER.info("[mistinn flash blind] ok: {}", what);
	}
}
