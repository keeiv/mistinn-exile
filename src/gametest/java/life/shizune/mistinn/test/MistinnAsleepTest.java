package life.shizune.mistinn.test;

import com.mojang.authlib.GameProfile;
import java.nio.file.Path;
import java.util.UUID;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.weapon.WeaponMaterial;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BedPart;
import org.jspecify.annotations.Nullable;

/** A hunter asleep lies easy, what they held laid down beside them. */
@SuppressWarnings({"UnstableApiUsage", "unchecked"})
public final class MistinnAsleepTest implements FabricClientGameTest {
	private static final int Y = 120;
	private static final int BODY = 990_001;
	@SuppressWarnings("rawtypes")
	private static final java.util.function.Supplier<ItemStack>[] HELD = new java.util.function.Supplier[] {
		() -> new ItemStack(MistinnItems.WEAPONS.get(WeaponStyle.CLEAVE).get(WeaponMaterial.IRON)), () -> new ItemStack(MistinnItems.WEAPONS.get(WeaponStyle.SLASH).get(WeaponMaterial.IRON)),
		() -> new ItemStack(MistinnItems.WEAPONS.get(WeaponStyle.SMASH).get(WeaponMaterial.IRON)), () -> new ItemStack(Items.TORCH), () -> new ItemStack(Items.IRON_PICKAXE), () -> ItemStack.EMPTY};

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("time set 6000");
			world.getServer().runCommand("gamemode spectator @a");
			BlockPos at = world.getServer().computeOnServer(server -> build(player(server)));
			context.runOnClient(mc -> mc.gui.hud.toggle());
			for (int view = 0; view < 2; view++) {
				boolean front = view == 1;
				world.getServer().runOnServer(server -> player(server).teleportTo(player(server).level(), at.getX() + (front ? 2.4 : 0.5), Y - 0.5,
					at.getZ() + (front ? 1.2 : 2.6), java.util.Set.of(), front ? 132.0F : 180.0F, 10.0F, true));
				context.waitTicks(10);
				for (int stance = 0; stance < HELD.length; stance++) {
					int which = stance;
					context.runOnClient(mc -> pose(mc.level, at, which));
					context.waitTicks(12);
					String fault = context.computeOnClient(mc -> fault(mc, which));
					if (fault != null) {
						throw new AssertionError(fault);
					}
					context.takeScreenshot(TestScreenshotOptions.of(view + "-" + stance).disableCounterPrefix().withDestinationDir(Path.of("asleep")));
					context.runOnClient(mc -> mc.level.removeEntity(BODY, Entity.RemovalReason.DISCARDED));
				}
			}
			context.runOnClient(mc -> mc.gui.hud.toggle());
		}
	}

	/** What is wrong with what they are seen to hold; null when nothing is. */
	private static @Nullable String fault(final Minecraft mc, final int stance) {
		RemotePlayer body = (RemotePlayer) mc.level.getEntity(BODY);
		AvatarRenderState state = ((AvatarRenderer<RemotePlayer>) (Object) mc.getEntityRenderDispatcher().getRenderer(body)).createRenderState(body, 1.0F);
		boolean arms = stance != 3 && stance != 5;
		if (state.rightHandItemStack.isEmpty() == arms) {
			return arms ? "stance " + stance + ": it lies beside them" : "stance " + stance + ": it is put away";
		}
		return state.leftHandItemStack.isEmpty() ? null : "nothing in the other hand";
	}

	private static void pose(final ClientLevel level, final BlockPos at, final int stance) {
		RemotePlayer body = new RemotePlayer(level, new GameProfile(UUID.nameUUIDFromBytes(new byte[] {1}), "body"));
		BlockPos bed = at.offset(0, 0, -1);
		level.setBlock(bed, Blocks.BED.red().defaultBlockState().setValue(BedBlock.PART, BedPart.HEAD).setValue(BedBlock.FACING, Direction.WEST), 18);
		level.setBlock(bed.east(), Blocks.BED.red().defaultBlockState().setValue(BedBlock.PART, BedPart.FOOT).setValue(BedBlock.FACING, Direction.WEST), 18);
		body.setId(BODY);
		body.snapTo(bed.getX() + 0.5, Y + 0.6875, bed.getZ() + 0.5, 0.0F, 0.0F);
		body.setNoGravity(true);
		body.setPose(Pose.SLEEPING);
		body.setSleepingPos(bed);
		body.setItemInHand(InteractionHand.MAIN_HAND, HELD[stance].get());
		if (stance == 1) {
			body.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.SHIELD));
		}
		level.addEntity(body);
	}

	private static BlockPos build(final ServerPlayer player) {
		ServerLevel level = player.level();
		BlockPos p = player.blockPosition().atY(Y);
		for (BlockPos pos : BlockPos.betweenClosed(p.offset(-9, -1, -6), p.offset(9, 6, 5))) {
			boolean wall = pos.getY() == Y - 1 || pos.getZ() == p.getZ() - 6;
			level.setBlock(pos, (wall ? Blocks.SMOOTH_SANDSTONE : Blocks.AIR).defaultBlockState(), 2);
		}
		return p;
	}

	private static ServerPlayer player(final net.minecraft.server.MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}
}
