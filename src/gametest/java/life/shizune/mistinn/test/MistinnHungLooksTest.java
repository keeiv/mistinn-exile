package life.shizune.mistinn.test;

import static life.shizune.mistinn.registry.MistinnItems.WEAPONS;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import life.shizune.mistinn.gear.Hung;
import life.shizune.mistinn.grid.GridService;
import life.shizune.mistinn.registry.MistinnAttachments;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.weapon.WeaponMaterial;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundSetHeldSlotPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.decoration.Mannequin;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

/** What hangs on a body, from four sides, for each way of filling a hotbar: the pictures are the result, in {@code hunglooks/}. Runs only when picked by its own name. */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnHungLooksTest implements FabricClientGameTest {
	private static final float[] TURNS = {180.0F, -115.0F, -65.0F, 25.0F};

	/** A hotbar and the rest of what is worn with it: a scabbard's metal, a pack, a rig, the case's lights (each -1 for none), and how the body stands. */
	private record Outfit(String name, List<Item> bar, int held, int scabbard, int pack, int rig, int bugs, boolean iron, boolean left, boolean low) {
	}

	private static Item of(final WeaponStyle style) {
		return WEAPONS.get(style).get(WeaponMaterial.IRON);
	}

	private static List<Outfit> outfits() {
		Item sword = of(WeaponStyle.DRAW);
		Item wood = WEAPONS.get(WeaponStyle.DRAW).get(WeaponMaterial.WOOD);
		int iron = WeaponMaterial.IRON.ordinal();
		int diamond = WeaponMaterial.DIAMOND.ordinal();
		return List.of(
			new Outfit("sword-home", List.of(sword), -1, iron, -1, -1, -1, false, false, false),
			new Outfit("sword-out", List.of(sword), 0, iron, -1, -1, 2, false, false, false),
			new Outfit("scabbard-alone-case", List.of(), -1, diamond, -1, -1, 3, false, false, false),
			new Outfit("wood-in-diamond", List.of(wood), -1, diamond, 2, 2, 2, true, false, false),
			new Outfit("sword-bare", List.of(sword), -1, -1, -1, -1, 2, false, false, false),
			new Outfit("greatsword-dagger", List.of(of(WeaponStyle.CLEAVE), of(WeaponStyle.FLURRY)), -1, -1, -1, -1, -1, false, false, false),
			new Outfit("greatsword-blade-pack", List.of(of(WeaponStyle.CLEAVE), of(WeaponStyle.SLASH), of(WeaponStyle.FLURRY)), -1, iron, 3, 3, 2, false, false, false),
			new Outfit("spear-scythe", List.of(of(WeaponStyle.THRUST), of(WeaponStyle.REAP)), -1, -1, -1, -1, -1, false, false, false),
			new Outfit("spear-scythe-bigpack", List.of(of(WeaponStyle.THRUST), of(WeaponStyle.REAP), sword, Items.IRON_AXE), -1, iron, 6, 6, 3, true, false, false),
			new Outfit("vanilla", List.of(Items.IRON_SWORD, Items.IRON_AXE, Items.IRON_PICKAXE, Items.SHIELD), -1, -1, -1, -1, -1, false, false, false),
			new Outfit("vanilla-pack", List.of(Items.DIAMOND_SWORD, Items.DIAMOND_AXE, Items.DIAMOND_PICKAXE, Items.SHIELD), -1, -1, 4, -1, -1, true, false, false),
			new Outfit("bow-trident", List.of(Items.BOW, Items.TRIDENT, Items.MACE), -1, -1, -1, -1, -1, false, false, false),
			new Outfit("crossbow-shovel", List.of(Items.CROSSBOW, Items.IRON_SHOVEL, Items.IRON_HOE), -1, -1, 1, 1, -1, false, false, false),
			new Outfit("rod-pistol", List.of(Items.FISHING_ROD, MistinnItems.FLINTLOCK_PISTOL, Items.IRON_SPEAR), -1, -1, -1, -1, -1, false, false, false),
			new Outfit("musket-hammer", List.of(MistinnItems.FLINTLOCK, of(WeaponStyle.values()[2]), sword), -1, iron, 5, 5, 2, false, true, false),
			new Outfit("tail", List.of(), -1, -1, -1, -1, 100, false, false, false),
			new Outfit("tail-scabbard", List.of(sword, of(WeaponStyle.FLURRY)), -1, iron, -1, -1, 100, false, false, false),
			new Outfit("tail-pack", List.of(of(WeaponStyle.CLEAVE), sword), -1, iron, 6, 6, 100, true, false, false),
			new Outfit("tail-low", List.of(of(WeaponStyle.CLEAVE)), -1, -1, 2, -1, 100, false, false, true),
			new Outfit("low", List.of(sword, of(WeaponStyle.CLEAVE), Items.IRON_AXE), -1, iron, -1, -1, 2, false, false, true));
	}

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (!getClass().getSimpleName().equals(System.getProperty("mistinn.only"))) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			for (String command : List.of("time set 5000", "gamerule advance_time false", "gamerule spawn_mobs false", "weather clear")) {
				world.getServer().runCommand(command);
			}
			List<Integer> ids = new ArrayList<>();
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				BlockPos at = player.blockPosition().above(30).immutable();
				for (BlockPos stone : BlockPos.betweenClosed(at.offset(-6, -1, -8), at.offset(10, 6, 8))) {
					boolean wall = stone.getY() < at.getY() || stone.getX() == at.getX() + 10;
					level.setBlockAndUpdate(stone, (wall ? Blocks.SMOOTH_STONE : Blocks.AIR).defaultBlockState());
				}
				for (int i = 0; i < TURNS.length; i++) {
					Mannequin body = EntityTypes.MANNEQUIN.create(level, EntitySpawnReason.COMMAND);
					body.setNoGravity(true);
					body.snapTo(at.getX() + 4.6, at.getY(), at.getZ() - 2.55 + 1.7 * i, TURNS[i] - 90.0F, 0.0F);
					body.setYHeadRot(TURNS[i] - 90.0F);
					body.setYBodyRot(TURNS[i] - 90.0F);
					level.addFreshEntity(body);
					ids.add(body.getId());
				}
				player.setGameMode(GameType.SPECTATOR);
				player.teleportTo(level, at.getX() + 0.6, at.getY() - 0.6, at.getZ() + 0.0, Set.of(), -90.0F, 2.0F, true);
			});
			context.runOnClient(mc -> {
				if (!mc.gui.hud.isHidden()) {
					mc.gui.hud.toggle();
				}
				mc.options.fov().set(38);
			});
			context.waitTicks(30);
			String only = System.getProperty("mistinn.reel.moves", "");
			for (Outfit outfit : outfits()) {
				if (!only.isEmpty() && !Set.of(only.split(",")).contains(outfit.name())) {
					continue;
				}
				world.getServer().runOnServer(server -> ids.forEach(id -> dress((Mannequin) server.overworld().getEntity(id), outfit)));
				context.waitTicks(12);
				context.takeScreenshot(TestScreenshotOptions.of(outfit.name()).withSize(1280, 600).withDestinationDir(Path.of("hunglooks")).disableCounterPrefix());
			}
			ownHotbar(context, world);
		}
	}

	/** A hunter's own hotbar: what the keys do to what is seen on them, frame by frame, and what they see of it looking down. */
	private static void ownHotbar(final ClientGameTestContext context, final TestSingleplayerContext world) {
		world.getServer().runOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			server.overworld().getAllEntities().forEach(entity -> {
				if (entity instanceof Mannequin) {
					entity.discard();
				}
			});
			player.teleportTo(server.overworld(), player.getX() + 4.0, player.blockPosition().getY() + 1.0, player.getZ(), Set.of(), 0.0F, 0.0F, true);
			player.setGameMode(GameType.SURVIVAL);
			int slot = 0;
			for (Item item : List.of(of(WeaponStyle.DRAW), of(WeaponStyle.CLEAVE), of(WeaponStyle.FLURRY), Items.IRON_AXE, Items.IRON_PICKAXE, Items.BREAD)) {
				player.getInventory().setItem(slot++, new ItemStack(item));
			}
			player.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
			GridService.set(player, GridService.get(player).withBelt(new ItemStack(MistinnItems.SKYTOW_CASE)).withRig(ItemStack.EMPTY).withBackpack(ItemStack.EMPTY));
			player.getInventory().setSelectedSlot(5);
			player.connection.send(new ClientboundSetHeldSlotPacket(5));
		});
		context.runOnClient(mc -> mc.options.fov().set(60));
		context.waitTicks(30);
		for (CameraType view : List.of(CameraType.THIRD_PERSON_FRONT, CameraType.THIRD_PERSON_BACK)) {
			context.runOnClient(mc -> mc.options.setCameraType(view));
			String name = view == CameraType.THIRD_PERSON_BACK ? "back" : "front";
			for (int slot : new int[] {0, 1, 2, 3, 5}) {
				context.runOnClient(mc -> mc.player.getInventory().setSelectedSlot(slot));
				for (int tick = 0; tick < 9; tick += 2) {
					context.takeScreenshot(TestScreenshotOptions.of("own-" + name + "-" + slot + "-" + tick).withSize(640, 480).withDestinationDir(Path.of("hunglooks/own")).disableCounterPrefix());
					context.waitTicks(2);
				}
				int place = slot == 0 ? 0 : slot == 1 ? Hung.Place.BACK.ordinal() : slot == 2 ? Hung.Place.SMALL.ordinal() : slot == 3 ? Hung.Place.HIP.ordinal() : -1;
				boolean told = world.getServer().computeOnServer(server -> {
					Hung hung = server.getPlayerList().getPlayers().getFirst().getAttachedOrElse(MistinnAttachments.HUNG, Hung.NONE);
					return hung.held() == place && !hung.at(Hung.Place.BACK_OFF).isEmpty();
				});
				if (!told) {
					throw new AssertionError("failed: the server tells the others which one is in the hand, slot " + slot);
				}
			}
		}
		context.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
		for (int pitch : new int[] {0, 45, 70, 88}) {
			context.runOnClient(mc -> mc.player.setXRot(pitch));
			context.waitTicks(4);
			context.takeScreenshot(TestScreenshotOptions.of("own-down-" + pitch).withSize(640, 480).withDestinationDir(Path.of("hunglooks/own")).disableCounterPrefix());
		}
	}

	private static void dress(final Mannequin body, final Outfit outfit) {
		List<ItemStack> on = new ArrayList<>(Hung.NONE.on());
		int held = -1;
		for (int i = 0; i < outfit.bar().size(); i++) {
			ItemStack stack = new ItemStack(outfit.bar().get(i));
			for (Hung.Place place : Hung.places(stack)) {
				if (on.get(place.ordinal()).isEmpty()) {
					on.set(place.ordinal(), stack);
					held = i == outfit.held() ? place.ordinal() : held;
					break;
				}
			}
		}
		body.setAttached(MistinnAttachments.HUNG, new Hung(List.copyOf(on), held));
		body.setAttached(MistinnAttachments.WORN_SCABBARD, outfit.scabbard());
		body.setAttached(MistinnAttachments.WORN_BACKPACK, outfit.pack());
		body.setAttached(MistinnAttachments.WORN_RIG, outfit.rig());
		body.setAttached(MistinnAttachments.WORN_CASE, outfit.bugs());
		body.setItemSlot(EquipmentSlot.MAINHAND, outfit.held() < 0 ? ItemStack.EMPTY : new ItemStack(outfit.bar().get(outfit.held())));
		body.setItemSlot(EquipmentSlot.CHEST, outfit.iron() ? new ItemStack(Items.IRON_CHESTPLATE) : ItemStack.EMPTY);
		body.setItemSlot(EquipmentSlot.LEGS, outfit.iron() ? new ItemStack(Items.IRON_LEGGINGS) : ItemStack.EMPTY);
		body.setMainArm(outfit.left() ? HumanoidArm.LEFT : HumanoidArm.RIGHT);
		body.setPose(outfit.low() ? Pose.CROUCHING : Pose.STANDING);
	}
}
