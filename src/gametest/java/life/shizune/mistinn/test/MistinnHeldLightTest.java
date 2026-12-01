package life.shizune.mistinn.test;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import life.shizune.mistinn.client.ClientSettings;
import life.shizune.mistinn.client.light.HeldLight;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * Carried light. In a sealed stone room at midnight, a torch in the hunter's hand lights the floor round them, a step
 * dimmer each block, as a torch set down would; the ground is drawn with it (the picture is brighter than without it);
 * none of it shows through the wall into the next room; a block set down beside a light standing still is taken in. A zombie holding a lantern lights its own corner. Under water a
 * torch goes out and a lantern does not. Putting the torch away, or switching carried light off, takes it away again.
 * Last, what spreading one light costs.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnHeldLightTest implements FabricClientGameTest {
	private static final int Y = 200;
	private static final Path DIR = Path.of("held_light");

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			check(HeldLight.bright(new ItemStack(Items.TORCH), false) == 14 && HeldLight.bright(new ItemStack(Items.TORCH), true) == 0,
				"a torch gives fourteen, and goes out under water");
			check(HeldLight.bright(new ItemStack(Items.LANTERN), true) == 15, "a lantern keeps burning under water");
			check(HeldLight.bright(new ItemStack(Items.STONE), false) == 0, "a stone gives none");
			world.getServer().runCommand("gamemode creative @a");
			world.getServer().runCommand("gamerule spawn_mobs false");
			world.getServer().runCommand("gamerule advance_time false");
			world.getServer().runCommand("time set 18000");
			context.runOnClient(mc -> ClientSettings.set(ClientSettings.HELD_LIGHT, true));
			BlockPos[] at = new BlockPos[1];
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				ServerPlayer player = player(server);
				BlockPos p = player.blockPosition().atY(Y);
				at[0] = p;
				// a sealed stone room, with a wall across it at x+3 and a second room past it
				fill(level, p, -6, -1, -6, 7, 5, 6, Blocks.STONE);
				fill(level, p, -5, 0, -5, 6, 4, 5, Blocks.AIR);
				fill(level, p, 3, 0, -5, 3, 4, 5, Blocks.STONE);
				player.getAbilities().flying = false;
				player.onUpdateAbilities();
				player.teleportTo(level, p.getX() + 0.5, Y, p.getZ() + 0.5, Set.of(), -90.0F, 60.0F, true);
				player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
			});
			context.waitTicks(40);
			BlockPos p = at[0];
			check(context.computeOnClient(mc -> HeldLight.at(p.above())) == 0, "empty-handed, nothing is lit");
			Path dark = context.takeScreenshot(TestScreenshotOptions.of("dark").disableCounterPrefix().withDestinationDir(DIR));

			world.getServer().runOnServer(server -> player(server).setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.TORCH)));
			check(eventually(context, () -> context.computeOnClient(mc -> HeldLight.at(p.above()) == 14)), "a torch in hand lights where it is held at fourteen");
			int two = context.computeOnClient(mc -> HeldLight.at(p.offset(2, 1, 0)));
			check(two == 12, "two blocks off, twelve, as a torch set down would: " + two);
			int floor = context.computeOnClient(mc -> LightCoordsUtil.block(LightCoordsUtil.getLightCoords(mc.level, p.offset(1, 0, 0))));
			check(floor == 12, "the light the ground is drawn with is raised by it: " + floor);
			int past = context.computeOnClient(mc -> HeldLight.at(p.offset(4, 1, 0)));
			check(past == 0, "none of it shows through the wall into the next room: " + past);
			context.waitTicks(20);
			Path lit = context.takeScreenshot(TestScreenshotOptions.of("lit").disableCounterPrefix().withDestinationDir(DIR));
			double before = luma(dark);
			double after = luma(lit);
			check(after > before * 1.5 + 4.0, "the ground is drawn lit: " + before + " -> " + after);

			// a block set down beside a light that stands still: spread again within two seconds, it is not lit inside
			world.getServer().runOnServer(server -> server.overworld().setBlock(p.offset(2, 1, 0), Blocks.STONE.defaultBlockState(), 2));
			check(eventually(context, () -> context.computeOnClient(mc -> HeldLight.at(p.offset(2, 1, 0)) == 0), 60),
				"a block set beside a still light is taken into account where it stands");
			world.getServer().runOnServer(server -> server.overworld().setBlock(p.offset(2, 1, 0), Blocks.AIR.defaultBlockState(), 2));

			// a zombie holding a lantern in the far corner of the room
			int[] zombieId = new int[1];
			world.getServer().runOnServer(server -> {
				Zombie zombie = EntityTypes.ZOMBIE.create(server.overworld(), EntitySpawnReason.COMMAND);
				zombie.snapTo(p.getX() - 3.5, Y, p.getZ() - 3.5, 0.0F, 0.0F);
				zombie.setNoAi(true);
				zombie.setPersistenceRequired();
				zombie.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.LANTERN));
				server.overworld().addFreshEntity(zombie);
				zombieId[0] = zombie.getId();
			});
			check(eventually(context, () -> context.computeOnClient(mc -> HeldLight.count() == 2)), "the zombie's lantern is carried light too");
			int corner = context.computeOnClient(mc -> HeldLight.at(p.offset(-4, 1, -4)));
			check(corner == 15, "and lights its own corner: " + corner);

			// put away, and switched off
			world.getServer().runOnServer(server -> {
				player(server).setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
				server.overworld().getEntity(zombieId[0]).discard();
			});
			check(eventually(context, () -> context.computeOnClient(mc -> HeldLight.at(p.above()) == 0 && HeldLight.count() == 0)), "put away, the light goes");
			world.getServer().runOnServer(server -> player(server).setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.TORCH)));
			check(eventually(context, () -> context.computeOnClient(mc -> HeldLight.at(p.above()) == 14)), "taken out again, it comes back");
			context.runOnClient(mc -> ClientSettings.set(ClientSettings.HELD_LIGHT, false));
			check(eventually(context, () -> context.computeOnClient(mc -> HeldLight.at(p.above()) == 0)), "switched off, it goes");
			context.runOnClient(mc -> ClientSettings.set(ClientSettings.HELD_LIGHT, true));

			// what one light costs to spread, at its brightest, in the open of the room
			double ms = context.computeOnClient(mc -> {
				long start = System.nanoTime();
				for (int i = 0; i < 100; i++) {
					HeldLight.at(p);
					HeldLight.spread(mc.level, p.above().asLong(), 15);
				}
				return (System.nanoTime() - start) / 100.0e6;
			});
			System.out.printf("[mistinn held light] spreading one light: %.3f ms%n", ms);
			check(ms < 2.0, "cheap enough to spread again whenever a light moves a block");
			world.getServer().runOnServer(server -> player(server).setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY));
		}
	}

	/** The picture's average brightness, nought to two hundred and fifty-five. */
	private static double luma(final Path shot) {
		try (InputStream in = Files.newInputStream(shot); NativeImage image = NativeImage.read(in)) {
			long sum = 0;
			int count = 0;
			for (int y = 0; y < image.getHeight(); y += 4) {
				for (int x = 0; x < image.getWidth(); x += 4) {
					int argb = image.getPixel(x, y);
					sum += ((argb >> 16 & 0xFF) * 3 + (argb >> 8 & 0xFF) * 6 + (argb & 0xFF)) / 10;
					count++;
				}
			}
			return (double) sum / count;
		} catch (IOException e) {
			throw new AssertionError("failed: could not read " + shot, e);
		}
	}

	private static void fill(final ServerLevel level, final BlockPos p, final int x0, final int y0, final int z0, final int x1, final int y1,
		final int z1, final Block block) {
		for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) {
			for (int y = Math.min(y0, y1); y <= Math.max(y0, y1); y++) {
				for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) {
					level.setBlock(p.offset(x, y, z), block.defaultBlockState(), 2);
				}
			}
		}
	}

	private static boolean eventually(final ClientGameTestContext context, final java.util.function.BooleanSupplier test) {
		return eventually(context, test, 40);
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
		System.out.println("[mistinn held light] ok: " + what);
	}
}
