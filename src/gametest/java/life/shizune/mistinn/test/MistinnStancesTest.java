package life.shizune.mistinn.test;

import com.mojang.authlib.GameProfile;
import java.nio.file.Path;
import java.util.UUID;
import life.shizune.mistinn.client.anim.Lying;
import life.shizune.mistinn.client.anim.Reins;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.weapon.WeaponMaterial;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.animal.equine.Horse;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/** A weapon in the hand of one who swims or glides lies along the body, and one who rides has a hand on the reins. */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnStancesTest implements FabricClientGameTest {
	private static final int Y = 120;
	private static final int BODY = 990_001;
	private static final int MOUNT = 990_002;
	private static final WeaponStyle[] STYLES = {WeaponStyle.CLEAVE, WeaponStyle.THRUST};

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
				boolean above = view == 1;
				world.getServer().runOnServer(server -> player(server).teleportTo(player(server).level(), at.getX() + 0.5, Y + (above ? 1.0 : -0.9),
					at.getZ() + (above ? 2.6 : 3.2), java.util.Set.of(), 180.0F, above ? 45.0F : 5.0F, true));
				context.waitTicks(10);
				for (WeaponStyle style : STYLES) {
					for (int stance = 0; stance < 6; stance++) {
						int which = stance;
						context.runOnClient(mc -> pose(mc.level, at, style, which));
						context.waitTicks(14);
						String fault = context.computeOnClient(mc -> fault(mc, which));
						if (fault != null) {
							throw new AssertionError(style + ": " + fault);
						}
						context.takeScreenshot(TestScreenshotOptions.of(view + "-" + style.id + "-" + stance).disableCounterPrefix().withDestinationDir(Path.of("stance")));
						context.runOnClient(mc -> {
							mc.level.removeEntity(BODY, net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
							mc.level.removeEntity(MOUNT, net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
						});
					}
				}
			}
			context.runOnClient(mc -> mc.gui.hud.toggle());
		}
	}

	/** What is wrong with how the body is held in this stance; null when nothing is. */
	private static @Nullable String fault(final Minecraft mc, final int stance) {
		if (!(mc.level.getEntity(BODY) instanceof RemotePlayer body)) {
			return "nobody is there";
		}
		AvatarRenderer<RemotePlayer> renderer = (AvatarRenderer<RemotePlayer>) (Object) mc.getEntityRenderDispatcher().getRenderer(body);
		AvatarRenderState state = renderer.createRenderState(body, 1.0F);
		Reins.State reins = state.getData(Reins.KEY);
		if (stance >= 4) {
			return reins != null && reins.left() && reins.right() == (stance == 5) ? null : "the hands that hold nothing are on the reins, not " + reins;
		}
		if (reins != null) {
			return "there are no reins to hold";
		}
		renderer.getModel().setupAnim(state);
		ModelPart arm = renderer.getModel().rightArm;
		// a weapon stands out before the fist, and a body stretched out has its head up its own y axis
		Vector3f way = Lying.grip(state, renderer.getModel(), body.getMainHandItem(), new Quaternionf()).transform(new Vector3f(0.0F, 1.0F, 0.0F));
		way.rotateY(Mth.PI).rotateX(-Mth.HALF_PI).rotate(new Quaternionf().rotationZYX(arm.zRot, arm.yRot, arm.xRot));
		return stance < 3 ? way.y < -0.9F ? null : "it points ahead of a swimmer, not " + way : way.y > 0.9F ? null : "it trails behind a glider, not " + way;
	}

	/** Stances 0 to 2 swim, each further into the stroke; 3 glides; 4 rides; 5 rides with nothing in hand. */
	private static void pose(final ClientLevel level, final BlockPos at, final WeaponStyle style, final int stance) {
		RemotePlayer body = new RemotePlayer(level, new GameProfile(UUID.nameUUIDFromBytes(new byte[] {1}), "body"));
		body.setId(BODY);
		turn(body, at, stance < 3 ? 0.3 : stance == 3 ? 0.4 : 0.0);
		if (stance != 5) {
			body.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(MistinnItems.WEAPONS.get(style).get(WeaponMaterial.IRON)));
		}
		level.addEntity(body);
		if (stance < 3) {
			body.setPose(Pose.SWIMMING);
			for (int i = 0; i < 4 + stance * 9; i++) {
				body.walkAnimation.update(1.0F, 1.0F, 1.0F);
			}
			body.walkAnimation.setSpeed(0.0F);
		} else if (stance == 3) {
			body.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.ELYTRA));
			body.setPose(Pose.FALL_FLYING);
			body.startFallFlying();
		} else {
			Horse horse = EntityTypes.HORSE.create(level, EntitySpawnReason.COMMAND);
			horse.setId(MOUNT);
			turn(horse, at, -0.8);
			horse.setItemSlot(EquipmentSlot.SADDLE, new ItemStack(Items.SADDLE));
			level.addEntity(horse);
			body.startRiding(horse, true, false);
		}
	}

	private static void turn(final net.minecraft.world.entity.LivingEntity body, final BlockPos at, final double up) {
		body.snapTo(at.getX() + 0.5, Y + up, at.getZ() - 0.5, -90.0F, 0.0F);
		body.setNoGravity(true);
		body.setYHeadRot(-90.0F);
		body.yHeadRotO = -90.0F;
		body.yBodyRot = -90.0F;
		body.yBodyRotO = -90.0F;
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
