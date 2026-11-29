package life.shizune.mistinn.test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import life.shizune.mistinn.gear.FlashBlind;
import life.shizune.mistinn.gear.NightVision;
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
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

/**
 * 閃盲影片: the night-vision goggles on at night among torches and zombies; a zombie's blow on the face wears them
 * through and they burst; the flash, the black, the still world's edges; the pack felt for; then (the two minutes cut
 * short) sight coming back. Frame by frame at 20 a second, with what to caption and what to sound written beside the
 * frames. Runs only with -Dmistinn.blindreel=true (build.gradle: -PblindReel); writes blindreel/.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnFlashBlindReelTest implements FabricClientGameTest {
	private static final Path OUT = Path.of("blindreel");
	private static final int Y = 200;
	private static final int BURST = 80;
	private static final int PACK = 330;
	private static final int SKIP = 560;
	private static final int END = 900;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass()) || !Boolean.getBoolean("mistinn.blindreel")) {
			return;
		}
		context.getInput().resizeWindow(1280, 720);
		context.runOnClient(mc -> {
			mc.options.languageCode = "zh_tw";
			mc.getLanguageManager().setSelected("zh_tw");
			mc.reloadResourcePacks();
		});
		context.waitTicks(200);
		List<String> captions = new ArrayList<>();
		List<String> sounds = new ArrayList<>();
		Zombie[] zombies = new Zombie[3];
		BlockPos[] at = new BlockPos[1];
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			for (String command : List.of("gamemode survival @a", "difficulty easy", "gamerule spawn_mobs false", "time set 18000",
				"gamerule advance_time false", "weather clear", "gamerule advance_weather false")) {
				world.getServer().runCommand(command);
			}
			context.waitTicks(20);
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				ServerPlayer player = player(server);
				BlockPos p = player.blockPosition().atY(Y);
				at[0] = p;
				for (int x = -14; x <= 14; x++) {
					for (int z = -8; z <= 16; z++) {
						level.setBlock(p.offset(x, -1, z), (x + z & 1) == 0 ? Blocks.STONE_BRICKS.defaultBlockState() : Blocks.STONE.defaultBlockState(), 2);
						for (int y = 0; y <= 5; y++) {
							level.setBlock(p.offset(x, y, z), Blocks.AIR.defaultBlockState(), 2);
						}
					}
				}
				// a ruined wall with a doorway and a pillar or two, torches, a lantern on a post, a campfire
				for (int x = -6; x <= 6; x++) {
					for (int y = 0; y <= 3; y++) {
						if ((Math.abs(x) > 1 || y == 3) && !(x > 3 && y > 1)) {
							level.setBlock(p.offset(x, y, 9), Blocks.STONE_BRICKS.defaultBlockState(), 2);
						}
					}
				}
				for (int y = 0; y <= 2; y++) {
					level.setBlock(p.offset(-5, y, 4), Blocks.MOSSY_STONE_BRICKS.defaultBlockState(), 2);
					level.setBlock(p.offset(5, y, 3), Blocks.STONE_BRICK_WALL.defaultBlockState(), 2);
				}
				level.setBlock(p.offset(-3, 0, 8), Blocks.TORCH.defaultBlockState(), 2);
				level.setBlock(p.offset(3, 0, 8), Blocks.TORCH.defaultBlockState(), 2);
				level.setBlock(p.offset(5, 3, 3), Blocks.LANTERN.defaultBlockState(), 2);
				level.setBlock(p.offset(-2, 0, 12), Blocks.CAMPFIRE.defaultBlockState(), 2);
				level.setBlock(p.offset(-6, 0, 2), Blocks.OAK_SLAB.defaultBlockState(), 2);
				level.setBlock(p.offset(-7, 0, 2), Blocks.OAK_STAIRS.defaultBlockState(), 2);
				for (int i = 0; i < 3; i++) {
					Zombie zombie = EntityTypes.ZOMBIE.create(level, EntitySpawnReason.COMMAND);
					zombie.snapTo(p.getX() + 0.5 + (i - 1) * 4, Y, p.getZ() + 6.0 + i, 180.0F, 0.0F);
					zombie.setNoAi(true);
					zombie.setPersistenceRequired();
					level.addFreshEntity(zombie);
					zombies[i] = zombie;
				}
				player.teleportTo(level, p.getX() + 0.5, Y, p.getZ() + 0.5, Set.of(), 0.0F, 5.0F, true);
				player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
				player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
				// the pack: a backpack with this and that in it
				GridService.set(player, GridService.get(player).withBackpack(new ItemStack(MistinnItems.BACKPACKS.get(2))));
				for (ItemStack stack : List.of(new ItemStack(Items.BREAD, 4), new ItemStack(MistinnItems.TOURNIQUET, 2), new ItemStack(Items.ARROW, 16),
					new ItemStack(MistinnItems.SPLINT), new ItemStack(Items.TORCH, 8), new ItemStack(MistinnItems.SALT, 12), new ItemStack(Items.GLASS_BOTTLE, 2),
					new ItemStack(Items.FLINT, 5))) {
					GridService.insert(player, stack);
				}
				ItemStack goggles = new ItemStack(MistinnItems.NIGHT_VISION);
				goggles.setDamageValue(goggles.getMaxDamage() - 1);
				GridService.set(player, GridService.get(player).withMask(goggles));
				NightVision.flick(player);
			});
			context.waitTicks(30);
			// the starter kit's note and the burst's words are in the captions, not across the frame
			context.runOnClient(mc -> mc.gui.hud.getChat().clearMessages(false));
			captions.add("0,78,夜視儀開著：看得見的怪物與火光都是白色");
			sounds.add("0,night_vision_on");

			for (int t = 0; t < END; t++) {
				final int tick = t;
				// the camera: a slow look about, a few steps forward while blind
				float yaw = (float) (t < BURST ? -18.0 + 36.0 * t / BURST
					: t < PACK ? 18.0 * Math.cos((t - BURST) / 220.0 * Math.PI * 2.0) - 6.0 * Math.sin((t - BURST) / 110.0 * Math.PI)
					: t >= SKIP ? 12.0 * Math.sin((t - SKIP) / 240.0 * Math.PI) : 0.0);
				if (t == BURST - 6) {
					// a zombie's blow lands on the face: the goggles, all but worn through, give out
					// (the wear alone, not a hurt: a hurt would bring up the hunter's own thoughts across the frame)
					world.getServer().runOnServer(server -> {
						ServerPlayer player = player(server);
						life.shizune.mistinn.body.BodyGear.wearMask(player, 8.0F, false);
					});
					sounds.add(t + ",night_vision_burst");
					sounds.add((t + 10) + ",flash_ringing");
					captions.add((t) + ",150,一記打在臉上：夜視管炸開，強光灼進眼睛");
					captions.add("150,329,閃盲：只剩筆直、靜止的邊，會動的活物看不見");
				}
				if (t > BURST + 20 && t < PACK && t % 40 == 0) {
					// a few steps forward: the edges near the feet shift and come back a beat late
					world.getServer().runOnServer(server -> {
						ServerPlayer player = player(server);
						player.teleportTo((ServerLevel) player.level(), player.getX(), player.getY(), player.getZ() + 0.5, Set.of(), player.getYRot(),
							player.getXRot(), true);
					});
				}
				if (t > BURST && t < PACK && t % 3 == 0) {
					// the zombies walk on unseen
					world.getServer().runOnServer(server -> {
						for (int i = 0; i < zombies.length; i++) {
							Zombie zombie = zombies[i];
							zombie.snapTo(zombie.getX() + Math.sin((tick + i * 40) / 30.0) * 0.08, zombie.getY(), zombie.getZ(), zombie.getYRot(), 0.0F);
						}
					});
				}
				if (t == PACK) {
					context.setScreen(() -> new InventoryScreen(context.computeOnClient(mc -> mc.player)));
					captions.add(PACK + ",559,背包裡什麼也看不見：一樣一樣摸，有的摸不出是什麼");
				}
				if (t == SKIP) {
					context.setScreen(() -> null);
					// most of the two minutes cut, sight coming back from near black
					world.getServer().runOnServer(server -> player(server).setAttached(FlashBlind.UNTIL, server.overworld().getGameTime() + FlashBlind.RECOVER));
					captions.add(SKIP + ",620,（略過約一分半鐘）");
					captions.add("620," + END + ",眼睛慢慢看得見了");
				}
				if (t < PACK || t >= SKIP) {
					context.runOnClient(mc -> {
						mc.player.setYRot(yaw);
						mc.player.setXRot(tick < BURST ? 5.0F : 12.0F);
					});
				}
				// the burst's words are in the captions, not across the frame; nor the hunter's own thoughts on waking
				context.runOnClient(mc -> {
					mc.gui.hud.getChat().clearMessages(false);
					try {
						java.lang.reflect.Method forget = life.shizune.mistinn.client.path.Thoughts.class.getDeclaredMethod("forget");
						forget.setAccessible(true);
						forget.invoke(null);
					} catch (ReflectiveOperationException error) {
						throw new AssertionError(error);
					}
				});
				context.takeScreenshot(TestScreenshotOptions.of(String.format("f_%05d", t)).withSize(1280, 720).disableCounterPrefix().withDestinationDir(OUT));
				context.waitTick();
			}
			context.runOnClient(mc -> mc.gui.hud.getChat().clearMessages(false));
		}
		try {
			Path dir = context.computeOnClient(mc -> mc.gameDirectory.toPath()).resolve("screenshots").resolve(OUT);
			Files.createDirectories(dir);
			Files.write(dir.resolve("captions.csv"), captions);
			Files.write(dir.resolve("sounds.csv"), sounds);
		} catch (IOException error) {
			throw new AssertionError(error);
		}
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}
}
