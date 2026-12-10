package life.shizune.mistinn.test;

import java.nio.file.Path;
import java.util.Set;
import life.shizune.mistinn.gear.LanternHold;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.CameraType;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;

/**
 * A lantern in the off hand. It is held out and not set down: the use key on the floor in front leaves the floor bare
 * and the lantern in the hand, on both sides, for every kind of lantern; a chest still opens with one carried; taken in
 * the working hand it is set down as ever. Pictures of the hold from behind, from in front, from the hunter's own eyes,
 * at a walk and crouched, are left for looking at.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnLanternHoldTest implements FabricClientGameTest {
	private static final int Y = 200;
	private static final Path DIR = Path.of("lantern_hold");

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			check(LanternHold.lantern(new ItemStack(Items.LANTERN)) && LanternHold.lantern(new ItemStack(Items.SOUL_LANTERN))
				&& LanternHold.lantern(copper("weathered_copper_lantern")), "iron, soul and weathered copper lanterns are lanterns");
			check(!LanternHold.lantern(new ItemStack(Items.TORCH)) && !LanternHold.lantern(new ItemStack(Items.SEA_LANTERN)) && !LanternHold.lantern(ItemStack.EMPTY),
				"a torch, a sea lantern and an empty hand are not");
			world.getServer().runCommand("gamemode survival @a");
			world.getServer().runCommand("gamerule spawn_mobs false");
			world.getServer().runCommand("gamerule advance_time false");
			world.getServer().runCommand("time set 13500");
			world.getServer().runCommand("weather clear");
			BlockPos[] at = new BlockPos[1];
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				ServerPlayer player = player(server);
				BlockPos p = player.blockPosition().atY(Y);
				at[0] = p;
				fill(level, p, -6, -1, -6, 6, -1, 6, Blocks.SMOOTH_STONE);
				fill(level, p, -6, 0, 6, 6, 4, 6, Blocks.STONE_BRICKS);
				fill(level, p, -6, 0, -6, 6, 4, 6 - 1, Blocks.AIR);
				player.getInventory().clearContent();
				stand(player, p, 20.0F);
				player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.LANTERN));
			});
			BlockPos p = at[0];
			context.waitTicks(30);

			// seen from outside and from their own eyes
			shot(context, CameraType.THIRD_PERSON_BACK, "behind");
			shot(context, CameraType.THIRD_PERSON_FRONT, "front");
			shot(context, CameraType.FIRST_PERSON, "own-eyes");
			world.getServer().runOnServer(server -> stand(player(server), p, 0.0F));
			context.waitTicks(10);
			shot(context, CameraType.FIRST_PERSON, "own-eyes-level");
			world.getServer().runOnServer(server -> stand(player(server), p, 35.0F));
			context.waitTicks(10);
			shot(context, CameraType.FIRST_PERSON, "own-eyes-half");
			world.getServer().runOnServer(server -> stand(player(server), p, 55.0F));
			context.waitTicks(10);
			shot(context, CameraType.FIRST_PERSON, "own-eyes-down");
			world.getServer().runOnServer(server -> {
				stand(player(server), p, 20.0F);
				player(server).setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.SOUL_LANTERN));
				player(server).setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
			});
			context.waitTicks(10);
			shot(context, CameraType.THIRD_PERSON_FRONT, "soul-with-sword");
			context.getInput().holdKey(options -> options.keyShift);
			context.waitTicks(10);
			shot(context, CameraType.THIRD_PERSON_BACK, "crouched");
			context.getInput().releaseKey(options -> options.keyShift);
			world.getServer().runOnServer(server -> stand(player(server), p.offset(0, 0, -4), 10.0F));
			context.waitTicks(5);
			context.getInput().holdKey(options -> options.keyUp);
			context.waitTicks(14);
			shot(context, CameraType.THIRD_PERSON_BACK, "walking");
			context.getInput().releaseKey(options -> options.keyUp);
			context.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
			still(context, world, p);
			extremes(context, world, p);

			// the use key on the floor in front: nothing is set down, on either side, and it is still in the hand
			for (ItemStack kind : new ItemStack[] {new ItemStack(Items.LANTERN), new ItemStack(Items.SOUL_LANTERN), copper("waxed_copper_lantern")}) {
				world.getServer().runOnServer(server -> {
					ServerPlayer player = player(server);
					stand(player, p, 60.0F);
					player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
					player.setItemInHand(InteractionHand.OFF_HAND, kind.copy());
				});
				context.waitTicks(10);
				check(context.computeOnClient(mc -> mc.hitResult instanceof net.minecraft.world.phys.BlockHitResult hit && hit.getBlockPos().getY() == Y - 1), "the floor is looked at");
				context.getInput().pressKey(options -> options.keyUse);
				context.waitTicks(8);
				String name = kind.getItem().toString();
				check(!context.computeOnClient(mc -> lanternNear(mc.level, p)), "the client shows no " + name + " set down from the off hand");
				check(!world.getServer().computeOnServer(server -> lanternNear(server.overworld(), p)), "the server has none either");
				check(world.getServer().computeOnServer(server -> player(server).getOffhandItem().getCount() == 1 && LanternHold.lantern(player(server).getOffhandItem())),
					"and the " + name + " is still in the hand");
			}

			// with a sword in the working hand it is the same
			world.getServer().runOnServer(server -> player(server).setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD)));
			context.waitTicks(5);
			context.getInput().pressKey(options -> options.keyUse);
			context.waitTicks(8);
			check(!world.getServer().computeOnServer(server -> lanternNear(server.overworld(), p)), "nor with a sword in the working hand");

			// a chest still opens with one carried
			world.getServer().runOnServer(server -> {
				server.overworld().setBlock(p.offset(0, 0, 1), Blocks.CHEST.defaultBlockState(), 3);
				player(server).setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
			});
			context.waitTicks(10);
			context.getInput().pressKey(options -> options.keyUse);
			check(eventually(context, () -> context.computeOnClient(mc -> mc.gui.screen() instanceof AbstractContainerScreen<?>)), "a chest opens with a lantern carried");
			context.runOnClient(mc -> mc.player.closeContainer());
			context.waitTicks(5);
			world.getServer().runOnServer(server -> server.overworld().setBlock(p.offset(0, 0, 1), Blocks.AIR.defaultBlockState(), 3));

			// in the working hand it is set down as ever
			world.getServer().runOnServer(server -> {
				player(server).setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
				player(server).setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.LANTERN));
			});
			context.waitTicks(10);
			context.getInput().pressKey(options -> options.keyUse);
			check(eventually(context, () -> world.getServer().computeOnServer(server -> lanternNear(server.overworld(), p))), "from the working hand a lantern is set down");
			check(world.getServer().computeOnServer(server -> player(server).getMainHandItem().isEmpty()), "and it has left the hand");
		}
	}

	/** Through their own eyes, a picture every few ticks: turning about fast, looking up and down, and at a run. */
	private static void still(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos p) {
		world.getServer().runOnServer(server -> {
			fill(server.overworld(), p, -6, -1, -6, 6, -1, 60, Blocks.SMOOTH_STONE);
			fill(server.overworld(), p, -6, 0, 6, 6, 4, 6, Blocks.AIR);
			player(server).setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
			player(server).setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.LANTERN));
			stand(player(server), p.offset(0, 0, -4), 10.0F);
		});
		context.waitTicks(20);
		for (int i = 0; i < 24; i++) {
			int step = i;
			context.runOnClient(mc -> mc.player.turn(step < 8 ? 160.0 : step < 16 ? -160.0 : 0.0, step < 16 ? 0.0 : step < 20 ? 110.0 : -190.0));
			context.waitTick();
			if (i % 2 == 1) {
				context.takeScreenshot(TestScreenshotOptions.of("still-turn-" + (char) ('a' + i / 2)).disableCounterPrefix().withDestinationDir(DIR));
			}
		}
		world.getServer().runOnServer(server -> stand(player(server), p.offset(0, 0, -4), 5.0F));
		context.waitTicks(10);
		context.getInput().holdKey(options -> options.keySprint);
		context.getInput().holdKey(options -> options.keyUp);
		for (int i = 0; i < 12; i++) {
			context.waitTicks(i == 0 ? 8 : 2);
			context.takeScreenshot(TestScreenshotOptions.of("still-run-" + (char) ('a' + i)).disableCounterPrefix().withDestinationDir(DIR));
		}
		context.getInput().releaseKey(options -> options.keyUp);
		context.getInput().releaseKey(options -> options.keySprint);
	}

	/** Through their own eyes, the far ends of what a hunter does with one carried: looks, sights, blows, food, water, a tight tunnel. */
	private static void extremes(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos p) {
		world.getServer().runOnServer(server -> player(server).setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD)));
		for (int pitch : new int[] {-90, -45, 89}) {
			look(context, world, p, pitch, "far-look" + pitch);
		}
		int plain = context.computeOnClient(mc -> mc.options.fov().get());
		for (int fov : new int[] {30, 110}) {
			context.runOnClient(mc -> mc.options.fov().set(fov));
			look(context, world, p, 5, "far-fov" + fov);
		}
		context.runOnClient(mc -> mc.options.fov().set(plain));
		context.runOnClient(mc -> mc.options.mainHand().set(net.minecraft.world.entity.HumanoidArm.LEFT));
		context.runOnClient(mc -> mc.options.broadcastOptions());
		look(context, world, p, 5, "far-left-handed");
		context.runOnClient(mc -> mc.options.mainHand().set(net.minecraft.world.entity.HumanoidArm.RIGHT));
		context.runOnClient(mc -> mc.options.broadcastOptions());
		context.getInput().holdKey(options -> options.keyShift);
		look(context, world, p, 5, "far-crouch");
		look(context, world, p, 70, "far-crouch-down");
		context.getInput().releaseKey(options -> options.keyShift);
		look(context, world, p, 5, "far-before-blow");
		context.getInput().pressKey(options -> options.keyAttack);
		for (int i = 0; i < 6; i++) {
			picture(context, "far-blow-" + i);
			context.waitTicks(2);
		}
		for (String weapon : new String[] {"iron_axe", "bow", "cooked_beef", "shield", "crossbow"}) {
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				player.getFoodData().setFoodLevel(8);
				player.getInventory().add(new ItemStack(Items.ARROW, 8));
				player.setItemInHand(InteractionHand.MAIN_HAND, copper(weapon));
			});
			look(context, world, p, 5, "far-" + weapon);
			context.getInput().holdKey(options -> options.keyUse);
			context.waitTicks(14);
			picture(context, "far-" + weapon + "-used");
			context.getInput().releaseKey(options -> options.keyUse);
			context.waitTicks(4);
		}
		// a tunnel one wide and two high, nose to the end of it
		world.getServer().runOnServer(server -> {
			fill(server.overworld(), p, -2, 0, -2, 2, 3, 2, Blocks.STONE);
			fill(server.overworld(), p, 0, 0, -2, 0, 1, 0, Blocks.AIR);
			player(server).setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_PICKAXE));
		});
		look(context, world, p, 5, "far-tunnel");
		context.getInput().holdKey(options -> options.keyUp);
		context.waitTicks(10);
		context.getInput().releaseKey(options -> options.keyUp);
		picture(context, "far-tunnel-nose");
		// deep water, standing in it and swimming
		world.getServer().runOnServer(server -> {
			fill(server.overworld(), p, -4, -1, -6, 4, 5, 20, Blocks.GLASS);
			fill(server.overworld(), p, -3, 0, -5, 3, 4, 19, Blocks.WATER);
		});
		look(context, world, p.offset(0, 0, -4), 5, "far-water");
		context.getInput().holdKey(options -> options.keySprint);
		context.getInput().holdKey(options -> options.keyUp);
		for (int i = 0; i < 4; i++) {
			context.waitTicks(7);
			picture(context, "far-swim-" + i);
		}
		shot(context, CameraType.THIRD_PERSON_BACK, "far-swim-outside");
		context.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
		context.getInput().releaseKey(options -> options.keyUp);
		context.getInput().releaseKey(options -> options.keySprint);
		world.getServer().runOnServer(server -> fill(server.overworld(), p, -6, 0, -6, 6, 6, 20, Blocks.AIR));
		world.getServer().runOnServer(server -> stand(player(server), p, 5.0F));
		context.waitTicks(10);
		// in the working hand: hanging at the side as others see it, standing and walking, and the hunter's own view as the game has it
		world.getServer().runOnServer(server -> {
			player(server).setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.LANTERN));
			player(server).setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
		});
		shot(context, CameraType.THIRD_PERSON_FRONT, "side-stand");
		shot(context, CameraType.THIRD_PERSON_BACK, "side-stand-back");
		context.getInput().holdKey(options -> options.keyUp);
		for (int i = 0; i < 3; i++) {
			context.waitTicks(4);
			context.takeScreenshot(TestScreenshotOptions.of("side-walk-" + i).disableCounterPrefix().withDestinationDir(DIR));
		}
		context.getInput().holdKey(options -> options.keySprint);
		context.waitTicks(6);
		context.takeScreenshot(TestScreenshotOptions.of("side-sprint").disableCounterPrefix().withDestinationDir(DIR));
		context.getInput().releaseKey(options -> options.keySprint);
		context.getInput().releaseKey(options -> options.keyUp);
		world.getServer().runOnServer(server -> stand(player(server), p, 5.0F));
		context.getInput().holdKey(options -> options.keyShift);
		shot(context, CameraType.THIRD_PERSON_FRONT, "side-crouch");
		context.getInput().releaseKey(options -> options.keyShift);
		context.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
		look(context, world, p, 5, "side-own");
		world.getServer().runOnServer(server -> {
			player(server).setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
			player(server).setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.LANTERN));
		});
		context.waitTicks(5);
	}

	private static void look(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos p, final int pitch, final String name) {
		world.getServer().runOnServer(server -> stand(player(server), p, pitch));
		context.waitTicks(12);
		picture(context, name);
	}

	private static void picture(final ClientGameTestContext context, final String name) {
		context.takeScreenshot(TestScreenshotOptions.of(name).disableCounterPrefix().withDestinationDir(DIR));
	}

	private static ItemStack copper(final String name) {
		return new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.withDefaultNamespace(name)));
	}

	private static void shot(final ClientGameTestContext context, final CameraType camera, final String name) {
		context.runOnClient(mc -> mc.options.setCameraType(camera));
		context.waitTicks(6);
		context.takeScreenshot(TestScreenshotOptions.of(name).disableCounterPrefix().withDestinationDir(DIR));
	}

	private static void stand(final ServerPlayer player, final BlockPos p, final float pitch) {
		player.teleportTo(player.level(), p.getX() + 0.5, Y, p.getZ() + 0.5, Set.of(), 0.0F, pitch, true);
	}

	private static boolean lanternNear(final BlockGetter level, final BlockPos p) {
		for (BlockPos pos : BlockPos.betweenClosed(p.offset(-3, -1, -3), p.offset(3, 3, 3))) {
			if (level.getBlockState(pos).getBlock() instanceof LanternBlock) {
				return true;
			}
		}
		return false;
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
		for (int i = 0; i < 40; i++) {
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
		System.out.println("[mistinn lantern hold] ok: " + what);
	}
}
