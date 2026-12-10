package life.shizune.mistinn.test;

import java.nio.file.Path;
import java.util.Locale;
import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.client.path.ApostleWounds;
import life.shizune.mistinn.client.path.RustApostleRenderer;
import life.shizune.mistinn.path.ApostleHurt;
import life.shizune.mistinn.path.RustApostle;
import life.shizune.mistinn.registry.MistinnEntities;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.weapon.WeaponMaterial;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

/**
 * 3412 walking on their wounds, frame by frame through one stride: whole, a leg badly hurt, a leg given out, and both
 * legs given out, each at the pace those legs still give. Two of them on a platform in the sky, one seen from the side
 * and one from the front. Not a pass or fail: the pictures are the result, laid side by side for the limp to be judged on.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnApostleLimpTest implements FabricClientGameTest {
	/** The walk's pace on whole legs, as the walk animation counts it. */
	private static final float PACE = 0.8F;
	/** Frames to a stride: the walk animation comes round once every 2π / 0.6662 of its position. */
	private static final int FRAMES = 12;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("time set 6000");
			world.getServer().runCommand("gamerule advance_time false");
			world.getServer().runCommand("gamerule spawn_mobs false");
			world.getServer().runCommand("weather clear");
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				BlockPos floor = player.blockPosition().above(30);
				for (BlockPos stone : BlockPos.betweenClosed(floor.offset(-2, -1, -6), floor.offset(10, -1, 6))) {
					level.setBlockAndUpdate(stone, Blocks.SMOOTH_STONE.defaultBlockState());
				}
				// one walking across the view, one walking toward it
				spawn(level, floor.getX() + 5.5, floor.getY(), floor.getZ() - 1.4, 0.0F);
				spawn(level, floor.getX() + 5.5, floor.getY(), floor.getZ() + 1.9, 90.0F);
				player.setGameMode(GameType.SPECTATOR);
				player.teleportTo(level, floor.getX() + 0.5, floor.getY() + 1.15, floor.getZ() + 0.3, java.util.Set.of(), -90.0F, 4.0F, true);
			});
			context.runOnClient(mc -> {
				if (!mc.gui.hud.isHidden()) {
					mc.gui.hud.toggle();
				}
				RustApostleRenderer.previewStyle = WeaponStyle.SLASH;
			});
			context.waitTicks(40);

			int left = BodyPart.LEFT_LEG.ordinal();
			int right = BodyPart.RIGHT_LEG.ordinal();
			String[] names = {"whole", "left_bad", "left_gone", "both_gone"};
			int[] felt = {0, 1 << left, 1 << left + 6, (1 << left + 6) | (1 << right + 6)};
			double[] legs = {0.0, ApostleHurt.BAD_WEIGHT, 1.0, 2.0};
			float stride = (float) (2.0 * Math.PI / 0.6662);
			for (int i = 0; i < names.length; i++) {
				int wounds = felt[i];
				float pace = (float) (PACE * (1.0 - 0.25 * legs[i]));
				for (int f = 0; f < FRAMES; f++) {
					float at = stride * f / FRAMES;
					context.runOnClient(mc -> {
						ApostleWounds.preview = wounds;
						RustApostleRenderer.previewWalk = pace;
						RustApostleRenderer.previewTicks = at;
					});
					context.waitTicks(1);
					shot(context, names[i] + "_" + String.format(Locale.ROOT, "%02d", f));
				}
			}
			context.runOnClient(mc -> {
				ApostleWounds.preview = -1;
				RustApostleRenderer.previewWalk = -1.0F;
				RustApostleRenderer.previewTicks = 0.0F;
				RustApostleRenderer.previewStyle = null;
				if (mc.gui.hud.isHidden()) {
					mc.gui.hud.toggle();
				}
			});
		}
	}

	private static void spawn(final ServerLevel level, final double x, final double y, final double z, final float yaw) {
		RustApostle hunter = MistinnEntities.RUST_APOSTLE.create(level, EntitySpawnReason.COMMAND);
		hunter.setNoAi(true);
		hunter.setPermanentlyInvulnerable(true);
		hunter.snapTo(x, y, z, yaw, 0.0F);
		hunter.setYHeadRot(yaw);
		hunter.setYBodyRot(yaw);
		hunter.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(MistinnItems.WEAPONS.get(WeaponStyle.SLASH).get(WeaponMaterial.NETHERITE)));
		level.addFreshEntity(hunter);
	}

	private static void shot(final ClientGameTestContext context, final String name) {
		context.takeScreenshot(TestScreenshotOptions.of(name).disableCounterPrefix().withDestinationDir(Path.of("photos", "apostle_limp")));
	}
}
