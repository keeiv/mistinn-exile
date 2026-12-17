package life.shizune.mistinn.test;

import java.nio.file.Path;
import java.util.Locale;
import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.client.path.ApostleWounds;
import life.shizune.mistinn.client.path.RustApostleRenderer;
import life.shizune.mistinn.hardship.Ferocity;
import life.shizune.mistinn.path.ApostleHurt;
import life.shizune.mistinn.path.ApostleMedic;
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
 * Then one with a leg badly hurt comes at the hunter for real, and is seen to walk on it with the leg felt; and one
 * whose leg has given out after the pills and the kit are spent, who has nothing left to hide it with.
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
			});
			comesOn(context, world, "hurt", BodyPart.MAX * ApostleHurt.BAD * 0.5F, false);
			comesOn(context, world, "gone", 0.0F, true);
			context.runOnClient(mc -> {
				if (mc.gui.hud.isHidden()) {
					mc.gui.hud.toggle();
				}
			});
		}
	}

	/**
	 * One whose left leg is left at {@code health}, set on the hunter from twelve blocks: walked, not stood, with the leg
	 * felt. {@code spent}: the fight's pills and what the kit can do for that leg already used up.
	 */
	private static void comesOn(final ClientGameTestContext context, final TestSingleplayerContext world, final String name, final float health,
		final boolean spent) {
		world.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			for (RustApostle old : level.getEntitiesOfClass(RustApostle.class, player.getBoundingBox().inflate(32.0))) {
				old.discard();
			}
			player.setGameMode(GameType.CREATIVE);
			BlockPos floor = player.blockPosition();
			for (BlockPos stone : BlockPos.betweenClosed(floor.offset(-2, -1, -6), floor.offset(16, -1, 6))) {
				level.setBlockAndUpdate(stone, Blocks.SMOOTH_STONE.defaultBlockState());
			}
			RustApostle apostle = MistinnEntities.RUST_APOSTLE.create(level, EntitySpawnReason.COMMAND);
			apostle.snapTo(floor.getX() + 12.5, floor.getY(), floor.getZ() + 0.5, 90.0F, 0.0F);
			level.addFreshEntity(apostle);
			apostle.spar(player, 1.0F, 0.5F, Ferocity.MADE, null, false);
			apostle.flesh.set(apostle, BodyPart.LEFT_LEG, health);
			if (spent) {
				ApostleMedic.Ledger ledger = apostle.medic.ledger();
				while (ledger.pills() > 0) {
					ledger.swallow();
				}
				while (ledger.revive(BodyPart.LEFT_LEG) > 0.0F) {
					// each revival weaker than the last, until the kit can do no more for it
				}
			}
		});
		int bit = BodyPart.LEFT_LEG.ordinal() + (health <= 0.0F ? 6 : 0);
		float fastest = 0.0F;
		int walked = 0;
		boolean felt = false;
		for (int tick = 0; tick < 120; tick++) {
			context.waitTick();
			float[] seen = context.computeOnClient(mc -> {
				for (net.minecraft.world.entity.Entity each : mc.level.entitiesForRendering()) {
					if (each instanceof RustApostle one) {
						return new float[] {one.walkAnimation.speed(), one.felt() >> bit & 1};
					}
				}
				return new float[] {0.0F, 0.0F};
			});
			fastest = Math.max(fastest, seen[0]);
			felt |= seen[1] > 0.0F;
			if (seen[0] > 0.2F && seen[1] > 0.0F) {
				walked++;
				if (walked % 3 == 1 && walked < 30) {
					shot(context, "fight_" + name + "_" + String.format(Locale.ROOT, "%03d", tick));
				}
			}
		}
		System.out.println("[mistinn limp] in the fight, leg " + name + ": fastest stride " + String.format(Locale.ROOT, "%.2f", fastest) + ", ticks walked on it felt " + walked);
		if (!felt || walked < 5) {
			throw new AssertionError("a 3412 with a leg " + name + " walks on it, felt, in a fight: felt " + felt + ", ticks walked on it " + walked);
		}
		boolean said = world.getServer().computeOnServer(server -> {
			for (RustApostle one : server.overworld().getEntitiesOfClass(RustApostle.class, server.getPlayerList().getPlayers().getFirst().getBoundingBox().inflate(32.0))) {
				return one.medic.dry;
			}
			return false;
		});
		if (said != spent) {
			throw new AssertionError("the empty pocket is said when the pills are spent, and only then: said " + said + ", spent " + spent);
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
