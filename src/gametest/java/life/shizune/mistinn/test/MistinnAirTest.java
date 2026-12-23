package life.shizune.mistinn.test;

import com.mojang.authlib.GameProfile;
import java.nio.file.Path;
import java.util.UUID;
import life.shizune.mistinn.client.anim.AirPose;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.weapon.WeaponMaterial;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** A hunter seen jumping, at a stand and at a run, and coming down from a height: up off one leg, down on bent ones. */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnAirTest implements FabricClientGameTest {
	private static final int Y = 120;
	private static final int BODY = 990_003;

	private AirPose.State most;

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
			world.getServer().runOnServer(server -> player(server).teleportTo(player(server).level(), at.getX() + 0.5, Y - 0.3, at.getZ() + 2.8, java.util.Set.of(),
				180.0F, 0.0F, true));
			context.waitTicks(10);
			context.runOnClient(mc -> mc.gui.hud.toggle());

			AirPose.State stood = this.go(context, at, "stand", 0.0, 0.0, 0.42, false);
			check(stood.rise() > 0.8F && stood.landing() > 0.1F && stood.landing() < 0.45F && stood.flail() == 0.0F, "a jump at a stand: " + stood);
			AirPose.State ran = this.go(context, at, "run", 0.26, 0.0, 0.42, true);
			check(ran.rise() > 0.8F && ran.fall() > 0.15F, "a jump at a run: " + ran);
			AirPose.State fell = this.go(context, at, "fall", 0.0, 13.0, 0.0, true);
			check(fell.fall() > 0.95F && fell.landing() > 0.9F && fell.flail() > 0.9F, "a long fall: " + fell);
			AirPose.State stair = this.go(context, at, "stair", 0.26, 0.5, 0.0, false);
			check(stair.fall() < 0.02F && stair.landing() == 0.0F, "a step down is no fall: " + stair);
			context.runOnClient(mc -> mc.gui.hud.toggle());
		}
	}

	/** Moves a body as the server would tell of it, off the ground from a height and with a speed upward, and gives the most of each pose seen. */
	private AirPose.State go(final ClientGameTestContext context, final BlockPos at, final String name, final double along, final double from, final double up,
		final boolean armed) {
		double x = at.getX() + 0.5 - along * 8.0;
		context.runOnClient(mc -> {
			RemotePlayer body = new RemotePlayer(mc.level, new GameProfile(UUID.nameUUIDFromBytes(new byte[] {1}), "body"));
			body.setId(BODY);
			body.snapTo(x, Y + from, at.getZ() - 0.5, -90.0F, 0.0F);
			body.setYHeadRot(-90.0F);
			body.yBodyRot = -90.0F;
			body.setOnGround(true);
			if (armed) {
				body.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(MistinnItems.WEAPONS.get(WeaponStyle.CLEAVE).get(WeaponMaterial.IRON)));
			}
			mc.level.addEntity(body);
		});
		context.waitTicks(4);
		this.most = new AirPose.State(0.0F, 0.0F, 0.0F, 1, 0.0F, 0.0F);
		double y = from;
		double speed = up;
		int down = 0;
		for (int tick = 0; down < 10; tick++) {
			y = Math.max(0.0, y + speed);
			speed = (speed - 0.08) * 0.98;
			boolean landed = y <= 0.0;
			down += landed ? 1 : 0;
			Vec3 to = new Vec3(x + along * (tick + 1), Y + y, at.getZ() - 0.5);
			context.runOnClient(mc -> {
				RemotePlayer body = (RemotePlayer) mc.level.getEntity(BODY);
				body.moveOrInterpolateTo(to, -90.0F, 0.0F);
				body.setOnGround(landed);
			});
			context.waitTick();
			context.runOnClient(this::watch);
			if (y < 4.0 && tick % 2 == 0) {
				context.takeScreenshot(TestScreenshotOptions.of(name + "-" + (tick < 10 ? "0" : "") + tick).disableCounterPrefix().withDestinationDir(Path.of("air")));
			}
		}
		context.runOnClient(mc -> mc.level.removeEntity(BODY, Entity.RemovalReason.DISCARDED));
		context.waitTicks(2);
		return this.most;
	}

	private void watch(final Minecraft mc) {
		RemotePlayer body = (RemotePlayer) mc.level.getEntity(BODY);
		AirPose.@Nullable State air = mc.getEntityRenderDispatcher().getRenderer(body).createRenderState(body, 1.0F).getData(AirPose.KEY);
		if (air != null) {
			this.most = new AirPose.State(Math.max(this.most.rise(), air.rise()), Math.max(this.most.fall(), air.fall()), Math.max(this.most.landing(), air.landing()),
				air.lead(), 0.0F, Math.max(this.most.flail(), air.flail()));
		}
	}

	private static BlockPos build(final ServerPlayer player) {
		ServerLevel level = player.level();
		BlockPos p = player.blockPosition().atY(Y);
		for (BlockPos pos : BlockPos.betweenClosed(p.offset(-9, -1, -4), p.offset(9, 8, 6))) {
			boolean wall = pos.getY() == Y - 1 || pos.getZ() == p.getZ() - 4;
			level.setBlock(pos, (wall ? Blocks.SMOOTH_SANDSTONE : Blocks.AIR).defaultBlockState(), 2);
		}
		return p;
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
