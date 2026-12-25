package life.shizune.mistinn.test;

import java.nio.file.Path;
import java.util.Locale;
import java.util.Set;
import life.shizune.mistinn.client.anim.DrawPose;
import life.shizune.mistinn.client.anim.HeavyClient;
import life.shizune.mistinn.client.anim.SwingChain;
import life.shizune.mistinn.client.anim.WeaponSwings;
import life.shizune.mistinn.client.combat.ParryClient;
import life.shizune.mistinn.client.view.RunPose;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.weapon.ParryService;
import life.shizune.mistinn.weapon.WeaponMaterial;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.Mannequin;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

/**
 * 揮擊膠卷: every branch's light swings and its heavy blow, a few frames to the tick, for a film: on two bodies at once
 * from outside (one from the weapon side, one from the front quarter), then through the hunter's own eyes with a husk
 * in front of them. Not a pass or fail: the pictures are the result, in {@code swingreel/}. Runs only when picked with
 * {@code -PonlyTest=MistinnSwingReelTest}; {@code mistinn.reel.moves} narrows it to some branches, to the {@code guard},
 * to how each is carried ({@code carry}) or taken in hand ({@code draw}).
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnSwingReelTest implements FabricClientGameTest {
	private static final Path OUT = Path.of("swingreel");
	/** Frames to a tick: 60 a second at the game's own speed. */
	private static final int PER_TICK = 3;
	/** When a filmed guard meets its blow, in ticks. */
	private static final float MET = 4.0F;
	/** Strides of a sprint filmed, and the frames to one. */
	private static final int STRIDES = 4;
	private static final int STRIDE = 32;
	private static final String ONLY = System.getProperty("mistinn.reel.moves", "");

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (!getClass().getSimpleName().equals(System.getProperty("mistinn.only"))) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("time set 5000");
			world.getServer().runCommand("gamerule advance_time false");
			world.getServer().runCommand("gamerule spawn_mobs false");
			world.getServer().runCommand("weather clear");
			BlockPos floor = world.getServer().computeOnServer(server -> {
				ServerLevel level = server.overworld();
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				BlockPos at = player.blockPosition().above(30).immutable();
				for (BlockPos stone : BlockPos.betweenClosed(at.offset(-6, -1, -8), at.offset(10, -1, 8))) {
					level.setBlockAndUpdate(stone, Blocks.SMOOTH_STONE.defaultBlockState());
				}
				body(level, at.getX() + 4.9, at.getY(), at.getZ() - 1.5, 0.0F);
				body(level, at.getX() + 4.9, at.getY(), at.getZ() + 1.75, 58.0F);
				return at;
			});
			context.runOnClient(mc -> {
				if (!mc.gui.hud.isHidden()) {
					mc.gui.hud.toggle();
				}
			});
			world.getServer().runOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				player.setGameMode(GameType.SPECTATOR);
				player.teleportTo(server.overworld(), floor.getX() + 2.15, floor.getY() - 0.35, floor.getZ() + 0.1, Set.of(), -90.0F, 4.0F, true);
			});
			context.waitTicks(40);
			for (WeaponStyle style : WeaponStyle.values()) {
				if (skipped(style)) {
					continue;
				}
				hold(context, world, style, false);
				film(context, style, "3p", false);
			}
			if (ONLY.isEmpty() || ONLY.equals("guard")) {
				guards(context, world);
			}
			if (ONLY.isEmpty() || ONLY.equals("carry")) {
				carried(context, world);
			}
			if (ONLY.isEmpty() || ONLY.equals("draw")) {
				drawn(context, world);
			}
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				player.setGameMode(GameType.CREATIVE);
				player.teleportTo(level, floor.getX() + 0.5, floor.getY(), floor.getZ() - 5.5, Set.of(), 90.0F, 4.0F, true);
				Husk husk = EntityTypes.HUSK.create(level, EntitySpawnReason.COMMAND);
				husk.setNoAi(true);
				husk.snapTo(floor.getX() - 2.4, floor.getY(), floor.getZ() - 5.5, -90.0F, 0.0F);
				level.addFreshEntity(husk);
			});
			context.waitTicks(20);
			for (WeaponStyle style : WeaponStyle.values()) {
				if (skipped(style)) {
					continue;
				}
				hold(context, world, style, true);
				film(context, style, "1p", true);
			}
			context.runOnClient(mc -> {
				if (mc.gui.hud.isHidden()) {
					mc.gui.hud.toggle();
				}
			});
		}
	}

	/** Each branch's guard from outside: raised, then one blow turned aside and one only stopped. */
	private static void guards(final ClientGameTestContext context, final TestSingleplayerContext world) {
		for (WeaponStyle style : WeaponStyle.values()) {
			hold(context, world, style, false);
			for (int kind : new int[] {ParryService.PARRIED, ParryService.BLOCKED_BLOW}) {
				for (int i = 0; i <= (ParryService.GUARD + 6) * PER_TICK; i++) {
					float tick = i / (float) PER_TICK;
					context.runOnClient(mc -> ParryClient.preview = ParryClient.posed(kind, tick, tick < MET ? -1.0F : tick - MET));
					shot(context, style.id + (kind == ParryService.PARRIED ? "-parried-3p" : "-blocked-3p"), i);
				}
			}
		}
		context.runOnClient(mc -> ParryClient.preview = null);
	}

	/** Each branch as it is carried: a second at rest, and four strides of a sprint run on the spot. */
	private static void carried(final ClientGameTestContext context, final TestSingleplayerContext world) {
		for (WeaponStyle style : WeaponStyle.values()) {
			hold(context, world, style, false);
			for (int i = 0; i < 20 * PER_TICK; i++) {
				shot(context, style.id + "-still-3p", i);
			}
			for (int i = 0; i < STRIDES * STRIDE; i++) {
				float phase = i * Mth.TWO_PI / STRIDE / 0.6662F;
				context.runOnClient(mc -> RunPose.preview = new float[] {1.0F, phase});
				shot(context, style.id + "-run-3p", i);
			}
			context.runOnClient(mc -> RunPose.preview = null);
		}
	}

	/** Each branch taken in hand after the one before it: the hand going back for it, and the weapon coming out. */
	private static void drawn(final ClientGameTestContext context, final TestSingleplayerContext world) {
		WeaponStyle[] all = WeaponStyle.values();
		hold(context, world, all[all.length - 1], false);
		for (WeaponStyle style : all) {
			context.runOnClient(mc -> DrawPose.preview = -1.0F);
			hold(context, world, style, false);
			for (int i = 0; i <= 8 * PER_TICK; i++) {
				int frame = i;
				context.runOnClient(mc -> DrawPose.preview = frame < 6 ? frame / 6.0F - 1.0F : (frame - 6) / 18.0F);
				shot(context, style.id + "-draw-3p", i);
			}
		}
		context.runOnClient(mc -> DrawPose.preview = Float.NaN);
	}

	private static boolean skipped(final WeaponStyle style) {
		return !ONLY.isEmpty() && !Set.of(ONLY.split(",")).contains(style.id);
	}

	private static void body(final ServerLevel level, final double x, final double y, final double z, final float yaw) {
		Mannequin body = EntityTypes.MANNEQUIN.create(level, EntitySpawnReason.COMMAND);
		body.setNoGravity(true);
		body.snapTo(x, y, z, yaw, 0.0F);
		body.setYHeadRot(yaw);
		body.setYBodyRot(yaw);
		level.addFreshEntity(body);
	}

	private static void hold(final ClientGameTestContext context, final TestSingleplayerContext world, final WeaponStyle style, final boolean own) {
		ItemStack weapon = new ItemStack(MistinnItems.WEAPONS.get(style).get(WeaponMaterial.IRON));
		world.getServer().runOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			player.setItemInHand(InteractionHand.MAIN_HAND, own ? weapon.copy() : ItemStack.EMPTY);
			for (Mannequin body : server.overworld().getEntitiesOfClass(Mannequin.class, player.getBoundingBox().inflate(32.0))) {
				body.setItemSlot(EquipmentSlot.MAINHAND, weapon.copy());
			}
		});
		context.waitTicks(20);
	}

	private static void film(final ClientGameTestContext context, final WeaponStyle style, final String view, final boolean own) {
		for (int step = 0; step < steps(style); step++) {
			// through their own eyes a swing is over with the swing; from outside its follow-through is held longer
			int frames = step < steps(style) - 1 ? (style.swingTicks + 1) * PER_TICK : own ? style.swingTicks * PER_TICK
				: (int) (WeaponSwings.clip(style, step).number("length", style.swingTicks) * PER_TICK);
			int at = step;
			for (int i = 0; i <= frames; i++) {
				float p = Math.max(0.001F, i / (float) (style.swingTicks * PER_TICK));
				context.runOnClient(mc -> {
					SwingChain.previewStep = at;
					show(mc, own);
					WeaponSwings.preview = p;
				});
				shot(context, style.id + "-light" + step + "-" + view, i);
			}
		}
		context.runOnClient(mc -> {
			WeaponSwings.preview = -1.0F;
			SwingChain.previewStep = 0;
		});
		context.waitTicks(style.swingTicks * 2 + 12);
		int charge = style.chargeTicks * PER_TICK;
		for (int i = 0; i <= charge; i++) {
			float p = i / (float) charge;
			float time = i / (float) PER_TICK;
			context.runOnClient(mc -> HeavyClient.preview = new HeavyClient.Pose(HeavyClient.Phase.CHARGE, style, p, p, time));
			shot(context, style.id + "-heavy-" + view, i);
		}
		int strike = HeavyClient.strikeTicks(style) * PER_TICK;
		for (int i = 0; i < strike; i++) {
			float p = i / (float) strike;
			context.runOnClient(mc -> HeavyClient.preview = new HeavyClient.Pose(HeavyClient.Phase.STRIKE, style, p, 1.0F, 0.0F));
			shot(context, style.id + "-heavy-" + view, charge + 1 + i);
		}
		context.runOnClient(mc -> HeavyClient.preview = null);
		context.waitTicks(4);
	}

	/** How many light swings follow one another before the first comes round again. */
	private static int steps(final WeaponStyle style) {
		return WeaponSwings.steps(style);
	}

	private static void show(final Minecraft mc, final boolean own) {
		for (net.minecraft.world.entity.Entity entity : mc.level.entitiesForRendering()) {
			if ((own ? entity == mc.player : entity instanceof net.minecraft.client.entity.ClientMannequin) && entity instanceof LivingEntity living && !living.isSwinging()) {
				living.swing(InteractionHand.MAIN_HAND, living.getMainHandItem().getAttackAnimation(), false);
			}
		}
	}

	private static void shot(final ClientGameTestContext context, final String name, final int frame) {
		context.waitTicks(1);
		context.takeScreenshot(TestScreenshotOptions.of(name + "-" + String.format(Locale.ROOT, "%03d", frame)).withSize(1280, 720).disableCounterPrefix().withDestinationDir(OUT));
	}
}
