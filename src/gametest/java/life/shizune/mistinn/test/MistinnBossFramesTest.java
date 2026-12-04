package life.shizune.mistinn.test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import life.shizune.mistinn.boss.BossMove;
import life.shizune.mistinn.client.anim.Clip;
import life.shizune.mistinn.client.keeper.SnufferModel;
import life.shizune.mistinn.client.keeper.SunkenBellModel;
import life.shizune.mistinn.client.path.RustApostleRenderer;
import life.shizune.mistinn.keeper.BellMoves;
import life.shizune.mistinn.keeper.SnufferMoves;
import life.shizune.mistinn.path.ApostleMove;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;

/**
 * 首領動作的逐刻底片: every clip of a great one's fight held at each of its ticks and shot, two bodies in the picture
 * (one seen from its weapon side, one from three quarters in front), so a move can be gone through frame by frame
 * for a limb through the body, a foot under the floor or a jump between two ticks. Not a pass or fail: the pictures
 * are the result. Runs only with -Dmistinn.bossframes=<who>[,<who>] (build.gradle: -PbossFrames), who being
 * apostle, snuffer, bell, wheel or grip (熄燈人's fist on its pole, close); -PbossFramesClips=<clip>[,<clip>] keeps it to
 * some clips and -PbossFramesStep=<ticks> thins the frames. Writes to bossframes/<who>/.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnBossFramesTest implements FabricClientGameTest {
	private static final Path OUT = Path.of("bossframes");

	@Override
	public void runTest(final ClientGameTestContext context) {
		String who = System.getProperty("mistinn.bossframes", "");
		if (TestFilter.skip(getClass()) || who.isBlank()) {
			return;
		}
		List<String> wanted = List.of(who.split(","));
		context.getInput().resizeWindow(1280, 720);
		String only = System.getProperty("mistinn.bossframes.clips", "");
		List<String> clips = only.isBlank() ? List.of() : List.of(only.split(","));
		int step = Math.max(1, Integer.getInteger("mistinn.bossframes.step", 1));
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("time set 6000");
			world.getServer().runCommand("gamerule advance_time false");
			world.getServer().runCommand("gamerule spawn_mobs false");
			world.getServer().runCommand("weather clear");
			world.getServer().runCommand("gamemode spectator @a");
			BlockPos stage = world.getServer().computeOnServer(server -> {
				net.minecraft.server.level.ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				BlockPos pos = player.blockPosition().above(30).immutable();
				for (BlockPos floor : BlockPos.betweenClosed(pos.offset(-4, -1, -9), pos.offset(14, -1, 9))) {
					player.level().setBlockAndUpdate(floor, Blocks.SMOOTH_STONE.defaultBlockState());
				}
				return pos;
			});
			context.runOnClient(mc -> {
				if (!mc.gui.hud.isHidden()) {
					mc.gui.hud.toggle();
				}
			});
			// a long lens: the bodies fill the picture, and what is near is not drawn larger than what is far
			int lens = context.computeOnClient(mc -> mc.options.fov().get());
			context.runOnClient(mc -> mc.options.fov().set(30));
			double x = stage.getX() + 0.5;
			double y = stage.getY();
			double z = stage.getZ() + 0.5;
			if (wanted.contains("apostle")) {
				apostle(context, world, x, y, z, clips, step);
			}
			if (wanted.contains("snuffer")) {
				keeper(context, world, "snuffer", x, y, z, clips, step);
			}
			if (wanted.contains("bell")) {
				keeper(context, world, "bell", x, y, z, clips, step);
			}
			if (wanted.contains("wheel")) {
				wheel(context, world, x, y, z, clips, step);
			}
			if (wanted.contains("grip")) {
				grip(context, world, x, y, z);
			}
			context.runOnClient(mc -> {
				mc.options.fov().set(lens);
				if (mc.gui.hud.isHidden()) {
					mc.gui.hud.toggle();
				}
			});
		}
	}

	/** Two of them stood in the picture: one side on to the view, one turned three quarters toward it. */
	private static void pair(final TestSingleplayerContext world, final String type, final double x, final double y, final double z, final double away,
		final double apart) {
		world.getServer().runCommand("kill @e[tag=frames]");
		world.getServer().runCommand(String.format(Locale.ROOT, "summon mistinn:%s %.2f %.2f %.2f {NoAI:1b,Invulnerable:1b,PersistenceRequired:1b,Rotation:[0.0f,0.0f],Tags:[\"frames\"]}",
			type, x + away, y, z - apart));
		world.getServer().runCommand(String.format(Locale.ROOT, "summon mistinn:%s %.2f %.2f %.2f {NoAI:1b,Invulnerable:1b,PersistenceRequired:1b,Rotation:[62.0f,0.0f],Tags:[\"frames\"]}",
			type, x + away, y, z + apart));
	}

	private static void view(final TestSingleplayerContext world, final double x, final double y, final double z, final float pitch) {
		world.getServer().runCommand(String.format(Locale.ROOT, "tp @a %.2f %.2f %.2f -90 %.1f", x, y, z, pitch));
	}

	private static void apostle(final ClientGameTestContext context, final TestSingleplayerContext world, final double x, final double y, final double z,
		final List<String> clips, final int step) {
		pair(world, "rust_apostle", x, y, z, 6.5, 1.9);
		// the view is given as where the feet would be: the eye is 1.62 above it
		view(world, x, y - 0.45, z + 0.1, 0.0F);
		context.waitTicks(30);
		WeaponStyle[] branches = {WeaponStyle.SLASH, WeaponStyle.CLEAVE, WeaponStyle.THRUST, WeaponStyle.FLURRY, WeaponStyle.REAP};
		for (WeaponStyle style : branches) {
			if (!clips.isEmpty() && !clips.contains("ready_" + style.id)) {
				continue;
			}
			hold(context, world, style);
			context.runOnClient(mc -> {
				RustApostleRenderer.previewMove = null;
				RustApostleRenderer.previewStyle = style;
			});
			context.waitTicks(3);
			shot(context, "apostle", "ready_" + style.id, 0);
		}
		for (ApostleMove move : ApostleMove.values()) {
			if (!clips.isEmpty() && !clips.contains(move.id)) {
				continue;
			}
			WeaponStyle style = move.style != null ? move.style : WeaponStyle.SLASH;
			hold(context, world, style);
			for (int t = 0; t <= move.length; t += step) {
				int tick = t;
				context.runOnClient(mc -> {
					RustApostleRenderer.previewStyle = style;
					RustApostleRenderer.previewMove = move;
					RustApostleRenderer.previewTicks = tick;
				});
				context.waitTicks(1);
				shot(context, "apostle", move.id, tick);
			}
		}
		context.runOnClient(mc -> {
			RustApostleRenderer.previewMove = null;
			RustApostleRenderer.previewStyle = null;
		});
		world.getServer().runCommand("kill @e[tag=frames]");
	}

	/** Puts the branch in every apostle's hand. */
	private static void hold(final ClientGameTestContext context, final TestSingleplayerContext world, final WeaponStyle style) {
		world.getServer().runOnServer(server -> {
			for (life.shizune.mistinn.path.RustApostle hunter : server.overworld().getEntitiesOfClass(life.shizune.mistinn.path.RustApostle.class,
				server.getPlayerList().getPlayers().getFirst().getBoundingBox().inflate(48.0))) {
				hunter.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND,
					new net.minecraft.world.item.ItemStack(life.shizune.mistinn.registry.MistinnItems.WEAPONS.get(style).get(life.shizune.mistinn.weapon.WeaponMaterial.NETHERITE)));
			}
		});
		context.waitTicks(2);
	}

	private static void keeper(final ClientGameTestContext context, final TestSingleplayerContext world, final String which, final double x, final double y,
		final double z, final List<String> clips, final int step) {
		boolean bell = which.equals("bell");
		List<String> names = new ArrayList<>();
		for (BossMove move : bell ? BellMoves.SET.moves() : SnufferMoves.SET.moves()) {
			names.add(move.id());
		}
		names.addAll(List.of(bell ? SunkenBellModel.IDLES : SnufferModel.IDLES));
		pair(world, bell ? "sunken_bell" : "snuffer", x, y, z, 9.0, 3.0);
		view(world, x, y - 0.1, z + 0.2, 0.0F);
		context.waitTicks(30);
		String folder = bell ? "bell/" : "keeper/";
		for (String name : names) {
			if (!clips.isEmpty() && !clips.contains(name)) {
				continue;
			}
			Clip clip = context.computeOnClient(mc -> Clip.find(folder + name));
			if (clip == null) {
				continue;
			}
			int length = Math.round(clip.number("length", 40.0F));
			for (int t = 0; t <= length; t += step) {
				float at = (float) t / length;
				preview(context, bell, name, at);
				context.waitTicks(1);
				shot(context, which, name, t);
			}
		}
		preview(context, bell, null, 0.0F);
		world.getServer().runCommand("kill @e[tag=frames]");
	}

	/** 鏽輪 through every move's clip: one side on, one turned so the man behind it shows. */
	private static void wheel(final ClientGameTestContext context, final TestSingleplayerContext world, final double x, final double y, final double z,
		final List<String> clips, final int step) {
		world.getServer().runCommand("kill @e[tag=frames]");
		// the man is behind it: one side on with him in the picture, one seen from behind its shoulder
		String summon = "summon mistinn:rust_wheel %.2f %.2f %.2f {NoAI:1b,Invulnerable:1b,PersistenceRequired:1b,Rotation:[%.1ff,0.0f],Tags:[\"frames\"]}";
		world.getServer().runCommand(String.format(Locale.ROOT, summon, x + 15.0, y, z - 2.0, 0.0F));
		world.getServer().runCommand(String.format(Locale.ROOT, summon, x + 15.0, y, z + 3.6, 140.0F));
		view(world, x, y + 0.3, z + 0.2, 0.0F);
		context.waitTicks(30);
		for (BossMove move : life.shizune.mistinn.keeper.WheelMoves.SET.moves()) {
			String name = move.id();
			if (!clips.isEmpty() && !clips.contains(name)) {
				continue;
			}
			Clip clip = context.computeOnClient(mc -> Clip.find("wheel/" + name));
			if (clip == null) {
				continue;
			}
			int length = Math.round(clip.number("length", 40.0F));
			for (int t = 0; t <= length; t += step) {
				float at = (float) t / length;
				context.runOnClient(mc -> {
					life.shizune.mistinn.client.keeper.RustWheelModel.previewClip = name;
					life.shizune.mistinn.client.keeper.RustWheelModel.previewProgress = at;
				});
				context.waitTicks(1);
				shot(context, "wheel", name, t);
			}
		}
		context.runOnClient(mc -> life.shizune.mistinn.client.keeper.RustWheelModel.previewClip = null);
		world.getServer().runCommand("kill @e[tag=frames]");
	}

	private static void preview(final ClientGameTestContext context, final boolean bell, final String clip, final float at) {
		context.runOnClient(mc -> {
			if (bell) {
				SunkenBellModel.previewClip = clip;
				SunkenBellModel.previewProgress = at;
			} else {
				SnufferModel.previewClip = clip;
				SnufferModel.previewProgress = at;
			}
		});
	}

	/** 熄燈人's fist on its pole, close, from its weapon side and from in front: standing, and through the moves that turn the pole furthest. */
	private static void grip(final ClientGameTestContext context, final TestSingleplayerContext world, final double x, final double y, final double z) {
		world.getServer().runCommand("kill @e[tag=frames]");
		world.getServer().runCommand("kill @e[type=item]");
		world.getServer().runCommand(String.format(Locale.ROOT, "summon mistinn:snuffer %.2f %.2f %.2f {NoAI:1b,Invulnerable:1b,PersistenceRequired:1b,Rotation:[0.0f,0.0f],Tags:[\"frames\"]}",
			x + 6.0, y, z));
		int before = context.computeOnClient(mc -> mc.options.fov().get());
		context.runOnClient(mc -> mc.options.fov().set(30));
		String[][] views = {
			{"side", String.format(Locale.ROOT, "tp @a %.2f %.2f %.2f -90 0", x - 1.0, y - 0.2, z + 0.3)},
			{"front", String.format(Locale.ROOT, "tp @a %.2f %.2f %.2f 180 0", x + 6.0 - 0.6, y - 0.2, z + 7.0)},
		};
		String[][] poses = {{"rest", "0"}, {"thrust", "0.46"}, {"sweep", "0.43"}, {"overhead", "0.5"}, {"hook_thrust", "0.47"}, {"twirl", "0.4"}, {"spin", "0.5"},
			{"upswing", "0.45"}, {"idle_breathe", "0.5"}};
		for (String[] view : views) {
			world.getServer().runCommand(view[1]);
			context.waitTicks(20);
			for (String[] pose : poses) {
				preview(context, false, pose[0].equals("rest") ? null : pose[0], Float.parseFloat(pose[1]));
				context.waitTicks(2);
				context.takeScreenshot(TestScreenshotOptions.of(pose[0] + "-" + view[0]).disableCounterPrefix().withDestinationDir(OUT.resolve("grip")));
			}
		}
		preview(context, false, null, 0.0F);
		context.runOnClient(mc -> mc.options.fov().set(before));
		world.getServer().runCommand("kill @e[tag=frames]");
	}

	private static void shot(final ClientGameTestContext context, final String who, final String clip, final int tick) {
		context.takeScreenshot(TestScreenshotOptions.of(clip + "_" + String.format(Locale.ROOT, "%03d", tick)).disableCounterPrefix().withDestinationDir(OUT.resolve(who)));
	}
}
