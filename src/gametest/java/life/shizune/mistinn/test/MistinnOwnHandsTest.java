package life.shizune.mistinn.test;

import java.nio.file.Path;
import java.util.Set;
import life.shizune.mistinn.client.view.OwnHand;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.weapon.WeaponMaterial;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

/**
 * 自己的手: films what a hunter sees of their own hands, tick by tick, through the real keys: a swing, a bare-handed
 * punch and dig, a swing looking down and turned, a block mined, food eaten, a bow drawn, an injector used. Nothing is asserted; the frames in {@code hands/} are for judging the
 * motion by eye, and where each fist was on the screen is printed with them. Runs only when picked with {@code -PonlyTest=MistinnOwnHandsTest};
 * {@code -Dmistinn.hands.bulky=true} films only what is no flat tool: a dispenser, a shield, a crossbow, a bow, a rod.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnOwnHandsTest implements FabricClientGameTest {
	private static final Path OUT = Path.of("hands");

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (!getClass().getSimpleName().equals(System.getProperty("mistinn.only"))) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("time set noon");
			world.getServer().runCommand("gamerule advance_time false");
			BlockPos stage = world.getServer().computeOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				BlockPos pos = player.blockPosition().above(12).immutable();
				for (BlockPos floor : BlockPos.betweenClosed(pos.offset(-8, -1, -8), pos.offset(8, -1, 8))) {
					player.level().setBlockAndUpdate(floor, Blocks.SMOOTH_STONE.defaultBlockState());
				}
				// a wall to mine, two blocks ahead
				for (BlockPos wall : BlockPos.betweenClosed(pos.offset(-1, 0, 2), pos.offset(1, 2, 2))) {
					player.level().setBlockAndUpdate(wall, Blocks.STONE.defaultBlockState());
				}
				player.setGameMode(GameType.SURVIVAL);
				return pos;
			});
			context.runOnClient(mc -> mc.mouseHandler.grabMouse());

			bulky(context, world, stage);
			if (Boolean.getBoolean("mistinn.hands.bulky")) {
				return;
			}

			for (WeaponStyle style : WeaponStyle.values()) {
				hold(world, new ItemStack(MistinnItems.WEAPONS.get(style).get(WeaponMaterial.IRON)), ItemStack.EMPTY);
				look(context, world, stage, 180.0F, 0.0F);
				click(context, true);
				film(context, style.id, style.swingTicks + 6, 1);
			}

			// a bare fist: a punch, and a block dug out by hand
			hold(world, ItemStack.EMPTY, ItemStack.EMPTY);
			look(context, world, stage, 180.0F, 0.0F);
			click(context, true);
			film(context, "punch", 8, 1);
			look(context, world, stage, 0.0F, 10.0F);
			context.runOnClient(mc -> mc.options.keyAttack.setDown(true));
			film(context, "dig", 10, 1);
			context.runOnClient(mc -> mc.options.keyAttack.setDown(false));

			// looking down and turned away from where the body faces: the body turns square, the arm stays on its shoulder
			hold(world, new ItemStack(MistinnItems.WEAPONS.get(WeaponStyle.SLASH).get(WeaponMaterial.IRON)), ItemStack.EMPTY);
			look(context, world, stage, 180.0F, 40.0F);
			context.runOnClient(mc -> mc.player.setYRot(mc.player.getYRot() + 40.0F));
			context.waitTicks(2);
			click(context, true);
			film(context, "turned", 12, 1);
			look(context, world, stage, 180.0F, 65.0F);
			click(context, true);
			film(context, "down", 12, 1);

			// a heavy blow: drawn back while the use key is held, let go when it is full
			hold(world, new ItemStack(MistinnItems.WEAPONS.get(WeaponStyle.SLASH).get(WeaponMaterial.IRON)), ItemStack.EMPTY);
			look(context, world, stage, 180.0F, 0.0F);
			context.runOnClient(mc -> mc.options.keyUse.setDown(true));
			film(context, "heavy", 10, 2);
			context.runOnClient(mc -> mc.options.keyUse.setDown(false));
			film(context, "heavy_blow", 12, 1);

			hold(world, new ItemStack(Items.IRON_PICKAXE), new ItemStack(Items.TORCH));
			look(context, world, stage, 0.0F, 10.0F);
			context.runOnClient(mc -> mc.options.keyAttack.setDown(true));
			film(context, "mine", 10, 1);
			context.runOnClient(mc -> mc.options.keyAttack.setDown(false));

			world.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst().getFoodData().setFoodLevel(6));
			hold(world, new ItemStack(Items.BREAD), ItemStack.EMPTY);
			look(context, world, stage, 180.0F, 0.0F);
			context.runOnClient(mc -> mc.options.keyUse.setDown(true));
			film(context, "eat", 6, 6);
			context.runOnClient(mc -> mc.options.keyUse.setDown(false));

			hold(world, new ItemStack(Items.BOW), new ItemStack(Items.ARROW, 8));
			look(context, world, stage, 180.0F, 0.0F);
			context.runOnClient(mc -> mc.options.keyUse.setDown(true));
			film(context, "bow", 5, 6);
			context.runOnClient(mc -> mc.options.keyUse.setDown(false));

			// things that are not flat pictures: a shield raised, a trident drawn back, a block, a crossbow
			hold(world, new ItemStack(MistinnItems.WEAPONS.get(WeaponStyle.SLASH).get(WeaponMaterial.IRON)), new ItemStack(Items.SHIELD));
			look(context, world, stage, 180.0F, 0.0F);
			context.runOnClient(mc -> mc.options.keyUse.setDown(true));
			film(context, "shield", 4, 4);
			context.runOnClient(mc -> mc.options.keyUse.setDown(false));

			hold(world, new ItemStack(Items.TRIDENT), ItemStack.EMPTY);
			look(context, world, stage, 180.0F, 0.0F);
			context.runOnClient(mc -> mc.options.keyUse.setDown(true));
			film(context, "trident", 4, 4);
			context.runOnClient(mc -> mc.options.keyUse.setDown(false));

			hold(world, new ItemStack(Items.STONE), ItemStack.EMPTY);
			look(context, world, stage, 180.0F, 0.0F);
			click(context, true);
			film(context, "block", 4, 1);

			hold(world, new ItemStack(Items.CROSSBOW), new ItemStack(Items.ARROW, 8));
			look(context, world, stage, 180.0F, 0.0F);
			context.runOnClient(mc -> mc.options.keyUse.setDown(true));
			film(context, "crossbow", 4, 6);
			context.runOnClient(mc -> mc.options.keyUse.setDown(false));

			world.getServer().runOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				life.shizune.mistinn.body.Body body = life.shizune.mistinn.body.BodyService.get(player);
				for (life.shizune.mistinn.body.BodyPart part : life.shizune.mistinn.body.BodyPart.values()) {
					body = body.with(part, life.shizune.mistinn.body.BodyService.max(player) * 0.5F);
				}
				life.shizune.mistinn.body.BodyService.set(player, body);
			});
			hold(world, new ItemStack(MistinnItems.POTENT_INJECTOR), ItemStack.EMPTY);
			look(context, world, stage, 180.0F, 0.0F);
			click(context, false);
			film(context, "inject", 11, 6);
		}
	}

	/** What is no flat picture: a dispenser and a shield, in either hand, at rest and at work, looking ahead and down. */
	private static void bulky(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos stage) {
		ItemStack blade = new ItemStack(MistinnItems.WEAPONS.get(WeaponStyle.SLASH).get(WeaponMaterial.IRON));
		for (Item item : new Item[] {Items.DISPENSER, Items.SHIELD}) {
			for (boolean main : new boolean[] {true, false}) {
				String name = "bulky_" + BuiltInRegistries.ITEM.getKey(item).getPath() + (main ? "_main" : "_off");
				hold(world, main ? new ItemStack(item, 1) : blade.copy(), main ? ItemStack.EMPTY : new ItemStack(item, 1));
				for (float pitch : new float[] {0.0F, 30.0F, 60.0F}) {
					look(context, world, stage, 180.0F, pitch);
					film(context, name + "_rest" + (int) pitch, 1, 1);
				}
				for (float pitch : new float[] {0.0F, 30.0F}) {
					look(context, world, stage, item == Items.SHIELD ? 180.0F : 0.0F, pitch);
					if (item == Items.SHIELD) {
						context.runOnClient(mc -> mc.options.keyUse.setDown(true));
						film(context, name + "_use" + (int) pitch, 5, 2);
						context.runOnClient(mc -> mc.options.keyUse.setDown(false));
					} else {
						context.runOnClient(mc -> mc.player.swing(main ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND, SwingAnimation.DEFAULT, false));
						film(context, name + "_use" + (int) pitch, 7, 1);
					}
				}
			}
		}
		// a crossbow: empty, wound, and loaded
		hold(world, new ItemStack(Items.CROSSBOW), new ItemStack(Items.ARROW, 8));
		for (float pitch : new float[] {0.0F, 30.0F, 60.0F}) {
			look(context, world, stage, 180.0F, pitch);
			film(context, "bulky_crossbow_empty" + (int) pitch, 1, 1);
		}
		look(context, world, stage, 180.0F, 0.0F);
		context.runOnClient(mc -> mc.options.keyUse.setDown(true));
		film(context, "bulky_crossbow_wind", 5, 6);
		context.runOnClient(mc -> mc.options.keyUse.setDown(false));
		for (float pitch : new float[] {0.0F, 30.0F, 60.0F}) {
			look(context, world, stage, 180.0F, pitch);
			film(context, "bulky_crossbow_loaded" + (int) pitch, 1, 1);
		}
		click(context, false);
		film(context, "bulky_crossbow_shot", 4, 1);
		hold(world, new ItemStack(Items.BOW), new ItemStack(Items.ARROW, 8));
		look(context, world, stage, 180.0F, 0.0F);
		context.runOnClient(mc -> mc.options.keyUse.setDown(true));
		film(context, "bulky_bow_draw", 5, 5);
		context.runOnClient(mc -> mc.options.keyUse.setDown(false));
		used(context, world, stage, "right");
		mainHand(context, HumanoidArm.LEFT);
		used(context, world, stage, "left");
		mainHand(context, HumanoidArm.RIGHT);
	}

	/** The game's own things with a use of their own, in the main hand. */
	private static void used(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos stage, final String side) {
		for (Item item : new Item[] {Items.TRIDENT, Items.IRON_SPEAR, Items.FISHING_ROD, Items.BRUSH, Items.CROSSBOW, Items.BOW}) {
			String name = "bulky_" + side + "_" + BuiltInRegistries.ITEM.getKey(item).getPath();
			hold(world, new ItemStack(item), new ItemStack(item == Items.BOW || item == Items.CROSSBOW ? Items.ARROW : Items.AIR));
			look(context, world, stage, item == Items.BRUSH ? 0.0F : 180.0F, 0.0F);
			click(context, false);
			context.runOnClient(mc -> mc.options.keyUse.setDown(item != Items.FISHING_ROD));
			film(context, name, 3, 6);
			context.runOnClient(mc -> mc.options.keyUse.setDown(false));
		}
	}

	private static void mainHand(final ClientGameTestContext context, final HumanoidArm arm) {
		context.runOnClient(mc -> {
			mc.options.mainHand().set(arm);
			mc.options.broadcastOptions();
		});
	}

	private static void hold(final TestSingleplayerContext world, final ItemStack main, final ItemStack off) {
		world.getServer().runOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			player.setItemInHand(InteractionHand.MAIN_HAND, main);
			player.setItemInHand(InteractionHand.OFF_HAND, off);
		});
	}

	private static void look(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos stage, final float yaw, final float pitch) {
		world.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst()
			.teleportTo(server.overworld(), stage.getX() + 0.5, stage.getY(), stage.getZ() + 0.5, Set.of(), yaw, pitch, true));
		context.waitTicks(30);
	}

	/** One press of the attack or the use key, as the game hears a mouse click. */
	private static void click(final ClientGameTestContext context, final boolean attack) {
		context.runOnClient(mc -> KeyMapping.click(KeyMappingHelper.getBoundKeyOf(attack ? mc.options.keyAttack : mc.options.keyUse)));
	}

	private static void film(final ClientGameTestContext context, final String name, final int frames, final int every) {
		for (int i = 0; i < frames; i++) {
			context.waitTicks(every);
			String frame = name + "-" + (i < 10 ? "0" + i : Integer.toString(i));
			context.takeScreenshot(TestScreenshotOptions.of(frame).disableCounterPrefix().withDestinationDir(OUT));
			String fists = context.computeOnClient(mc -> {
				float aspect = (float) mc.getWindow().getWidth() / mc.getWindow().getHeight();
				return place(OwnHand.seen(InteractionHand.MAIN_HAND, aspect)) + " off " + place(OwnHand.seen(InteractionHand.OFF_HAND, aspect))
					+ " at " + at(OwnHand.where(InteractionHand.MAIN_HAND));
			});
			System.out.println("[hands] " + frame + " main " + fists);
		}
	}

	private static String at(final org.joml.Vector3fc[] arm) {
		if (arm == null) {
			return "-";
		}
		return String.format(java.util.Locale.ROOT, "fist (%.2f %.2f %.2f) shoulder (%.2f %.2f %.2f)", arm[0].x(), arm[0].y(), arm[0].z(), arm[1].x(), arm[1].y(), arm[1].z());
	}

	private static String place(final OwnHand.Seen at) {
		if (at == null) {
			return "none";
		}
		return String.format(java.util.Locale.ROOT, "(%.2f, %.2f)%s%s", at.fistX(), at.fistY(), at.fistInView() ? "" : " OUT", at.whole() ? "" : " STUMP");
	}
}
