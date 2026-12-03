package life.shizune.mistinn.test;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.weapon.WeaponMaterial;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

/**
 * 揮擊紀錄: one swing of every kind of thing a hunter holds (each branch weapon, the plain tools, odds and ends and a bare
 * hand), a pickaxe at work on stone, a heavy blow and the guard, filmed tick by tick in the hunter's own view; bread
 * eaten, a bow drawn and a shield raised are filmed too, as things used rather than swung. Each frame is written to
 * {@code swing/<mode>.csv} as well as shot into {@code swing/<mode>/}: whether the body's arm reached for what the hand
 * pass found, how that arm was turned, and where the held thing was drawn on the screen (and where the hand pass wanted
 * it). Run once plainly and once with {@code -PphotoMode} (the shaders) to set the two side by side. Nothing is
 * asserted. Runs only when picked with {@code -PonlyTest=MistinnSwingRecordTest}.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnSwingRecordTest implements FabricClientGameTest {
	private static final String HEAD = "item,frame,attack,raised,passes,holds,poses,held,arm_visible,arm_x,arm_y,arm_z,"
		+ "drawn_mid_x,drawn_mid_y,drawn_tip_x,drawn_tip_y,drawn_butt_x,drawn_butt_y,drawn_depth,"
		+ "target_mid_x,target_mid_y,target_tip_x,target_tip_y,target_butt_x,target_butt_y,target_depth";

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (!getClass().getSimpleName().equals(System.getProperty("mistinn.only"))) {
			return;
		}
		String mode = FabricLoader.getInstance().isModLoaded("iris") ? "shader" : "vanilla";
		Path out = Path.of("swing", mode);
		List<String> rows = new ArrayList<>();
		rows.add(HEAD);
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("time set noon");
			world.getServer().runCommand("gamerule advance_time false");
			world.getServer().runCommand("weather clear");
			BlockPos stage = world.getServer().computeOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				BlockPos pos = player.blockPosition().above(12).immutable();
				for (BlockPos floor : BlockPos.betweenClosed(pos.offset(-8, -1, -8), pos.offset(8, -1, 8))) {
					player.level().setBlockAndUpdate(floor, Blocks.SMOOTH_STONE.defaultBlockState());
				}
				// a wall to mine, two blocks ahead when facing south
				for (BlockPos wall : BlockPos.betweenClosed(pos.offset(-1, 0, 2), pos.offset(1, 2, 2))) {
					player.level().setBlockAndUpdate(wall, Blocks.STONE.defaultBlockState());
				}
				player.setGameMode(GameType.SURVIVAL);
				return pos;
			});
			context.runOnClient(mc -> mc.mouseHandler.grabMouse());

			Map<String, Swing> swings = new LinkedHashMap<>();
			for (WeaponStyle style : WeaponStyle.values()) {
				swings.put(style.id, new Swing(new ItemStack(MistinnItems.WEAPONS.get(style).get(WeaponMaterial.IRON)), style.swingTicks + 6));
			}
			swings.put("sword", new Swing(new ItemStack(Items.IRON_SWORD), 10));
			swings.put("pickaxe", new Swing(new ItemStack(Items.IRON_PICKAXE), 10));
			swings.put("axe", new Swing(new ItemStack(Items.IRON_AXE), 10));
			swings.put("shovel", new Swing(new ItemStack(Items.IRON_SHOVEL), 10));
			swings.put("hoe", new Swing(new ItemStack(Items.IRON_HOE), 10));
			swings.put("shears", new Swing(new ItemStack(Items.SHEARS), 10));
			swings.put("mace", new Swing(new ItemStack(Items.MACE), 10));
			swings.put("trident", new Swing(new ItemStack(Items.TRIDENT), 10));
			swings.put("fist", new Swing(ItemStack.EMPTY, 10));
			swings.put("stick", new Swing(new ItemStack(Items.STICK), 10));
			swings.put("torch", new Swing(new ItemStack(Items.TORCH), 10));
			swings.put("bread", new Swing(new ItemStack(Items.BREAD), 10));
			swings.put("stone", new Swing(new ItemStack(Items.STONE), 10));
			swings.put("arrow", new Swing(new ItemStack(Items.ARROW), 10));
			swings.put("shield", new Swing(new ItemStack(Items.SHIELD), 10));

			for (Map.Entry<String, Swing> swing : swings.entrySet()) {
				hold(world, swing.getValue().stack());
				// facing north, away from the wall: a swing at the air
				look(context, world, stage, 180.0F, 0.0F);
				context.runOnClient(mc -> KeyMapping.click(KeyMappingHelper.getBoundKeyOf(mc.options.keyAttack)));
				film(context, out, rows, swing.getKey(), swing.getValue().frames(), 1);
			}

			// a pickaxe at work: the attack key held on the stone wall
			hold(world, new ItemStack(Items.IRON_PICKAXE));
			look(context, world, stage, 0.0F, 10.0F);
			context.runOnClient(mc -> mc.options.keyAttack.setDown(true));
			film(context, out, rows, "mine", 16, 1);
			context.runOnClient(mc -> mc.options.keyAttack.setDown(false));

			// a heavy blow: drawn back while the use key is held, let go when it is full
			hold(world, new ItemStack(MistinnItems.WEAPONS.get(WeaponStyle.SLASH).get(WeaponMaterial.IRON)));
			look(context, world, stage, 180.0F, 0.0F);
			context.runOnClient(mc -> mc.options.keyUse.setDown(true));
			film(context, out, rows, "heavy", 10, 2);
			context.runOnClient(mc -> mc.options.keyUse.setDown(false));
			film(context, out, rows, "heavy_blow", 14, 1);

			// the guard: the parry key held a moment
			look(context, world, stage, 180.0F, 0.0F);
			context.runOnClient(mc -> {
				KeyMapping.click(KeyMappingHelper.getBoundKeyOf(guard(mc)));
				guard(mc).setDown(true);
			});
			film(context, out, rows, "guard", 8, 1);
			context.runOnClient(mc -> guard(mc).setDown(false));
			film(context, out, rows, "guard_down", 8, 1);

			// things used rather than swung, for the record: bread eaten, a bow drawn, a shield raised
			world.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst().getFoodData().setFoodLevel(6));
			hold(world, new ItemStack(Items.BREAD));
			look(context, world, stage, 180.0F, 0.0F);
			context.runOnClient(mc -> mc.options.keyUse.setDown(true));
			film(context, out, rows, "eat", 12, 3);
			context.runOnClient(mc -> mc.options.keyUse.setDown(false));
			film(context, out, rows, "eat_down", 8, 1);

			hold(world, new ItemStack(Items.BOW), new ItemStack(Items.ARROW, 8));
			look(context, world, stage, 180.0F, 0.0F);
			context.runOnClient(mc -> mc.options.keyUse.setDown(true));
			film(context, out, rows, "bow", 8, 3);
			context.runOnClient(mc -> mc.options.keyUse.setDown(false));
			film(context, out, rows, "bow_down", 8, 1);

			hold(world, new ItemStack(Items.SHIELD));
			look(context, world, stage, 180.0F, 0.0F);
			context.runOnClient(mc -> mc.options.keyUse.setDown(true));
			film(context, out, rows, "shield_up", 8, 1);
			context.runOnClient(mc -> mc.options.keyUse.setDown(false));
			film(context, out, rows, "shield_down", 8, 1);
		}
		try {
			Files.createDirectories(out.getParent());
			Files.write(out.getParent().resolve(mode + ".csv"), rows);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private record Swing(ItemStack stack, int frames) {
	}

	private static void hold(final TestSingleplayerContext world, final ItemStack main) {
		hold(world, main, ItemStack.EMPTY);
	}

	private static void hold(final TestSingleplayerContext world, final ItemStack main, final ItemStack off) {
		world.getServer().runOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			player.setItemInHand(InteractionHand.MAIN_HAND, main.copy());
			player.setItemInHand(InteractionHand.OFF_HAND, off.copy());
		});
	}

	private static void look(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos stage, final float yaw, final float pitch) {
		world.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst()
			.teleportTo(server.overworld(), stage.getX() + 0.5, stage.getY(), stage.getZ() + 0.5, Set.of(), yaw, pitch, true));
		// long enough for the hands to come down from whatever came before
		context.waitTicks(30);
	}

	/** The game's own guard key. */
	private static KeyMapping guard(final net.minecraft.client.Minecraft mc) {
		for (KeyMapping key : mc.options.keyMappings) {
			if (key.getName().equals("key.mistinn.parry")) {
				return key;
			}
		}
		throw new AssertionError("no guard key");
	}

	private static void film(final ClientGameTestContext context, final Path out, final List<String> rows, final String name, final int frames, final int every) {
		for (int i = 0; i < frames; i++) {
			if (every > 1) {
				context.waitTicks(every - 1);
			}
			context.runOnClient(mc -> SwingProbe.clear());
			context.waitTicks(1);
			final int at = i;
			String frame = name + "-" + (i < 10 ? "0" + i : Integer.toString(i));
			String row = context.computeOnClient(mc -> {
				float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
				float fov = mc.options.fov().get();
				float aspect = (float) mc.getWindow().getWidth() / mc.getWindow().getHeight();
				return String.format(Locale.ROOT, "%s,%d,%.3f,%.3f,%d,%d,%d,%b,%b,%.1f,%.1f,%.1f,%s,%s", name, at, SwingProbe.attack,
					life.shizune.mistinn.client.view.OwnBody.raised(partial), SwingProbe.handPasses, SwingProbe.holds, SwingProbe.poses, SwingProbe.held, SwingProbe.armVisible,
					SwingProbe.armX, SwingProbe.armY, SwingProbe.armZ, SwingProbe.seen(SwingProbe.drawn, fov, aspect), SwingProbe.seen(SwingProbe.target, fov, aspect));
			});
			rows.add(row);
			System.out.println("[swing] " + row);
			context.takeScreenshot(TestScreenshotOptions.of(frame).disableCounterPrefix().withDestinationDir(out));
		}
	}
}
