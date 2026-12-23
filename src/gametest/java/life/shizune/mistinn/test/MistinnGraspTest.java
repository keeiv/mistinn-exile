package life.shizune.mistinn.test;

import java.nio.file.Path;
import life.shizune.mistinn.client.anim.Grasp;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.weapon.WeaponMaterial;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;

/** Hands take hold of a ladder and of a boat's oars, let go again, and a weapon is put away meanwhile. */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnGraspTest implements FabricClientGameTest {
	private static final int Y = 100;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("time set 6000");
			world.getServer().runCommand("gamemode creative @a");
			BlockPos at = world.getServer().computeOnServer(server -> build(player(server)));
			context.waitTicks(20);
			check(holding(context) == 0.0F, "on the ground the hands are free");

			context.getInput().holdKey(options -> options.keyUp);
			context.waitTicks(16);
			check(holding(context) == 1.0F, "on the ladder they have hold of it");
			for (int i = 0; i < 3; i++) {
				context.waitTicks(3);
				picture(context, "climb-own-" + i);
			}
			context.getInput().releaseKey(options -> options.keyUp);
			// looked at from the side, with the head turned away: the body stays to the ladder
			context.runOnClient(mc -> {
				mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
				mc.player.setYRot(100.0F);
				mc.player.setXRot(10.0F);
			});
			context.getInput().holdKey(options -> options.keyJump);
			for (int i = 0; i < 6; i++) {
				context.waitTicks(2);
				picture(context, "climb-side-" + i);
			}
			context.getInput().releaseKey(options -> options.keyJump);
			context.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
			world.getServer().runOnServer(server -> board(player(server), at));
			context.waitTicks(20);
			check(holding(context) == 0.0F, "resting in a boat they are free");

			context.getInput().holdKey(options -> options.keyUp);
			context.waitTicks(10);
			check(holding(context) == 1.0F, "rowing, they are on the oars");
			for (CameraType view : CameraType.values()) {
				context.runOnClient(mc -> mc.options.setCameraType(view));
				for (int i = 0; i < 3; i++) {
					context.waitTicks(5);
					picture(context, "row-" + view.name().toLowerCase(java.util.Locale.ROOT) + "-" + i);
				}
			}
			context.getInput().releaseKey(options -> options.keyUp);
			context.waitTicks(30);
			check(holding(context) == 0.0F, "and let go of them again");
		}
	}

	/** A tower with a ladder up its south side, the hunter before it with a greatsword, and a long pond behind them. */
	private static BlockPos build(final ServerPlayer player) {
		ServerLevel level = player.level();
		BlockPos p = player.blockPosition().atY(Y);
		for (BlockPos pos : BlockPos.betweenClosed(p.offset(-6, -2, -3), p.offset(6, -1, 40))) {
			boolean water = pos.getY() == Y - 1 && pos.getZ() > p.getZ() + 3 && pos.getZ() < p.getZ() + 40 && Math.abs(pos.getX() - p.getX()) < 6;
			level.setBlock(pos, (water ? Blocks.WATER : Blocks.STONE).defaultBlockState(), 2);
		}
		for (BlockPos pos : BlockPos.betweenClosed(p.offset(-1, 0, -2), p.offset(1, 11, -2))) {
			level.setBlock(pos, Blocks.STONE_BRICKS.defaultBlockState(), 2);
		}
		for (int y = 0; y < 12; y++) {
			level.setBlock(p.offset(0, y, -1), Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.SOUTH), 2);
		}
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(MistinnItems.WEAPONS.get(WeaponStyle.CLEAVE).get(WeaponMaterial.IRON)));
		player.getAbilities().flying = false;
		player.onUpdateAbilities();
		player.teleportTo(level, p.getX() + 0.5, Y, p.getZ() + 0.5, java.util.Set.of(), 180.0F, 0.0F, true);
		return p;
	}

	private static void board(final ServerPlayer player, final BlockPos at) {
		AbstractBoat boat = EntityTypes.OAK_BOAT.create(player.level(), EntitySpawnReason.COMMAND);
		boat.snapTo(at.getX() + 0.5, Y, at.getZ() + 7.5, 0.0F, 0.0F);
		player.level().addFreshEntity(boat);
		player.teleportTo(player.level(), at.getX() + 0.5, Y, at.getZ() + 7.5, java.util.Set.of(), 0.0F, 20.0F, true);
		player.startRiding(boat, true, true);
	}

	private static float holding(final ClientGameTestContext context) {
		return context.computeOnClient(mc -> Grasp.holding(mc.player));
	}

	private static void picture(final ClientGameTestContext context, final String name) {
		context.takeScreenshot(TestScreenshotOptions.of(name).disableCounterPrefix().withDestinationDir(Path.of("grasp")));
	}

	private static ServerPlayer player(final net.minecraft.server.MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError(what);
		}
	}
}
