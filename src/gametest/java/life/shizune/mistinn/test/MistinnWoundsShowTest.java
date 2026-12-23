package life.shizune.mistinn.test;

import com.mojang.authlib.GameProfile;
import java.nio.file.Path;
import java.util.UUID;
import life.shizune.mistinn.body.Body;
import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.body.FeltWounds;
import life.shizune.mistinn.client.anim.WoundPose;
import life.shizune.mistinn.medical.TreatmentService;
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
import net.minecraft.world.level.block.Blocks;
import org.jspecify.annotations.Nullable;

/** A hunter's wounds show in how they stand and walk, to everyone who sees them, and painkillers hide them. */
@SuppressWarnings({"UnstableApiUsage", "unchecked"})
public final class MistinnWoundsShowTest implements FabricClientGameTest {
	private static final int Y = 120;
	private static final int BODY = 990_001;
	private static final int OUT = 1 << FeltWounds.OUT;
	/** What is felt, how far into a stride the body is, and the branch in hand (none under 0). */
	private static final int[][] FELT = {{0, 0, 0}, {OUT << 4, 0, 0}, {OUT << 4, 3, 0}, {OUT << 4, 7, 0}, {OUT << 5, 11, -1}, {OUT << 3, 0, 1},
		{OUT << 3, 0, 0}, {OUT << 2, 0, 2}, {OUT << 1, 0, -1}, {OUT, 0, -1}, {OUT << 2 | OUT << 3, 0, -1}, {OUT << 1 | OUT << 4 | 8, 5, 5}};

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
				for (int stance = 0; stance < FELT.length; stance++) {
					int which = stance;
					context.runOnClient(mc -> {
						WoundPose.preview = FELT[which][0];
						pose(mc.level, at, which);
					});
					context.waitTicks(14);
					String fault = context.computeOnClient(mc -> fault(mc, which));
					if (fault != null) {
						throw new AssertionError(fault);
					}
					context.takeScreenshot(TestScreenshotOptions.of(view + "-" + stance).disableCounterPrefix().withDestinationDir(Path.of("wounds")));
					context.runOnClient(mc -> mc.level.removeEntity(BODY, Entity.RemovalReason.DISCARDED));
				}
			}
			context.runOnClient(mc -> {
				mc.gui.hud.toggle();
				WoundPose.preview = -1;
			});
			world.getServer().runCommand("gamemode survival @a");
			world.getServer().runOnServer(server -> BodyService.set(player(server), Body.whole(BodyService.max(player(server))).with(BodyPart.LEFT_LEG, 0.0F).with(BodyPart.HEAD, 9.0F)));
			context.waitTicks(10);
			int told = context.computeOnClient(mc -> mc.player.getAttachedOrElse(FeltWounds.FELT, 0));
			if (told != (OUT << 4 | 1)) {
				throw new AssertionError("a leg gone out and a head badly hurt are told: " + told);
			}
			world.getServer().runOnServer(server -> TreatmentService.numb(player(server), 200));
			context.waitTicks(10);
			if (context.computeOnClient(mc -> mc.player.hasAttached(FeltWounds.FELT))) {
				throw new AssertionError("painkillers hide them");
			}
		}
	}

	/** What is wrong with how the body is held; null when nothing is. */
	private static @Nullable String fault(final Minecraft mc, final int stance) {
		if (!(mc.level.getEntity(BODY) instanceof RemotePlayer body)) {
			return "nobody is there";
		}
		AvatarRenderer<RemotePlayer> renderer = (AvatarRenderer<RemotePlayer>) (Object) mc.getEntityRenderDispatcher().getRenderer(body);
		AvatarRenderState state = renderer.createRenderState(body, 1.0F);
		WoundPose.State wounds = state.getData(WoundPose.KEY);
		if (stance == 0) {
			return wounds == null ? null : "a whole body shows nothing";
		}
		if (wounds == null) {
			return "stance " + stance + " shows its wounds";
		}
		float lean = WoundPose.root(state, wounds)[0];
		// one first seen already on the ground has other things to show
		body.setPose(Pose.SWIMMING);
		WoundPose.forgetAll();
		WoundPose.State low = renderer.createRenderState(body, 1.0F).getData(WoundPose.KEY);
		body.setPose(Pose.STANDING);
		WoundPose.forgetAll();
		for (float felt : low.felt()) {
			if (felt > 0.0F) {
				return "stance " + stance + " shows through lying down";
			}
		}
		return stance == 1 && !(lean < -2.0F) ? "it stands off the left leg, not " + lean : null;
	}

	private static void pose(final ClientLevel level, final BlockPos at, final int stance) {
		RemotePlayer body = new RemotePlayer(level, new GameProfile(UUID.nameUUIDFromBytes(new byte[] {1}), "body")) {
			@Override
			public void calculateEntityAnimation(final boolean flying) {
				// the stride is held where the picture wants it
			}
		};
		body.setId(BODY);
		body.snapTo(at.getX() + 0.5, Y, at.getZ() - 0.5, -90.0F, 0.0F);
		body.setNoGravity(true);
		body.setYHeadRot(-90.0F);
		body.yHeadRotO = -90.0F;
		body.yBodyRot = -90.0F;
		body.yBodyRotO = -90.0F;
		if (FELT[stance][2] >= 0) {
			body.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(MistinnItems.WEAPONS.get(WeaponStyle.values()[FELT[stance][2]]).get(WeaponMaterial.IRON)));
		}
		level.addEntity(body);
		for (int i = 0; i < FELT[stance][1]; i++) {
			body.walkAnimation.update(0.6F, 1.0F, 1.0F);
		}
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
