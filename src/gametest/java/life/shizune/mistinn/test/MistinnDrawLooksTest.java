package life.shizune.mistinn.test;

import static life.shizune.mistinn.registry.MistinnItems.WEAPONS;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import life.shizune.mistinn.client.anim.DrawPose;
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
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.decoration.Mannequin;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

/** Pictures of things taken from their places on the body and hung up again, moment by moment, from four sides. Runs only when it is asked for by name. */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnDrawLooksTest implements FabricClientGameTest {
	private static final float[] TURNS = {150.0F, 215.0F, 270.0F, 25.0F};
	private static final float[] OUT = {-1.0F, -0.5F, 0.0F, 0.1F, 0.2F, 0.3F, 0.4F, 0.5F, 0.6F, 0.7F, 0.8F, 0.9F, 0.99F};
	private static final float[] AWAY = {0.99F, 0.8F, 0.6F, 0.45F, 0.3F, 0.15F, 0.0F};

	private record Case(String name, Item held, int place, int scabbard, int pack, boolean left) {
	}

	private static Case of(final String name, final Item held, final Hung.Place place, final int scabbard, final int pack, final boolean left) {
		return new Case(name, held, place.ordinal(), scabbard, pack, left);
	}

	private static List<Case> cases() {
		WeaponMaterial iron = WeaponMaterial.IRON;
		return List.of(
			of("longsword", WEAPONS.get(WeaponStyle.DRAW).get(iron), Hung.Place.SCABBARD, iron.ordinal(), -1, false),
			of("longsword-left", WEAPONS.get(WeaponStyle.DRAW).get(iron), Hung.Place.SCABBARD, iron.ordinal(), -1, true),
			of("greatsword", WEAPONS.get(WeaponStyle.CLEAVE).get(iron), Hung.Place.BACK, -1, -1, false),
			of("greatsword-pack", WEAPONS.get(WeaponStyle.CLEAVE).get(iron), Hung.Place.BACK, -1, 5, false),
			of("blade", WEAPONS.get(WeaponStyle.SLASH).get(iron), Hung.Place.HIP, -1, -1, false),
			of("dagger", WEAPONS.get(WeaponStyle.FLURRY).get(iron), Hung.Place.SMALL, -1, -1, false),
			of("spear", WEAPONS.get(WeaponStyle.THRUST).get(iron), Hung.Place.BACK_OFF, -1, -1, false),
			of("scythe", WEAPONS.get(WeaponStyle.REAP).get(iron), Hung.Place.BACK, -1, -1, false),
			of("axe", Items.IRON_AXE, Hung.Place.HIP, -1, -1, false),
			of("pickaxe", Items.IRON_PICKAXE, Hung.Place.BACK_OFF, -1, -1, false),
			of("bow", Items.BOW, Hung.Place.BACK_OFF, -1, -1, false),
			of("trident", Items.TRIDENT, Hung.Place.BACK, -1, -1, false),
			of("shield", Items.SHIELD, Hung.Place.OUTSIDE, -1, -1, false),
			of("sword-left", Items.IRON_SWORD, Hung.Place.BACK, -1, -1, true));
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
					body.snapTo(at.getX() + 4.6, at.getY(), at.getZ() - 3.0 + 2.0 * i, TURNS[i] - 90.0F, 0.0F);
					body.setYHeadRot(TURNS[i] - 90.0F);
					body.setYBodyRot(TURNS[i] - 90.0F);
					level.addFreshEntity(body);
					ids.add(body.getId());
				}
				player.setGameMode(GameType.SPECTATOR);
				player.teleportTo(level, at.getX() + 0.2, at.getY() - 0.5, at.getZ() + 0.0, Set.of(), -90.0F, 2.0F, true);
			});
			context.runOnClient(mc -> {
				if (!mc.gui.hud.isHidden()) {
					mc.gui.hud.toggle();
				}
				mc.options.fov().set(38);
			});
			context.waitTicks(30);
			String only = System.getProperty("mistinn.reel.moves", "");
			for (Case each : cases()) {
				if (!only.isEmpty() && !Set.of(only.split(",")).contains(each.name())) {
					continue;
				}
				world.getServer().runOnServer(server -> ids.forEach(id -> dress((Mannequin) server.overworld().getEntity(id), each)));
				context.waitTicks(3);
				film(context, each.name() + "-out", OUT, false);
				film(context, each.name() + "-away", AWAY, true);
			}
			context.runOnClient(mc -> DrawPose.preview = Float.NaN);
			ownEyes(context, world);
		}
	}

	/** The same through the hunter's own eyes, by the keys and as fast as it goes. */
	private static void ownEyes(final ClientGameTestContext context, final TestSingleplayerContext world) {
		List<Case> all = cases().stream().filter(each -> each.pack() < 0 && !each.left()).toList();
		world.getServer().runOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			player.setGameMode(GameType.SURVIVAL);
			player.teleportTo(server.overworld(), player.getX(), player.blockPosition().getY() + 1.0, player.getZ(), Set.of(), 90.0F, 5.0F, true);
			player.getInventory().setItem(0, new ItemStack(Items.BREAD));
			for (int i = 0; i < Math.min(8, all.size()); i++) {
				player.getInventory().setItem(i + 1, new ItemStack(all.get(i).held()));
			}
			GridService.set(player, GridService.get(player).withScabbard(new ItemStack(MistinnItems.SCABBARDS.get(WeaponMaterial.IRON))));
		});
		context.runOnClient(mc -> mc.options.fov().set(70));
		context.waitTicks(20);
		for (int slot = 1; slot < 9 && slot <= all.size(); slot++) {
			String name = "own-" + all.get(slot - 1).name();
			for (int key : new int[] {slot, 0}) {
				context.getInput().pressKey(options -> options.keyHotbarSlots[key]);
				for (int tick = 0; tick < 12; tick++) {
					context.takeScreenshot(TestScreenshotOptions.of(name + (key == 0 ? "-away-" : "-out-") + (char) ('a' + tick)).withSize(480, 300).withDestinationDir(Path.of("drawlooks"))
						.disableCounterPrefix());
					context.waitTick();
				}
				context.waitTicks(4);
			}
		}
	}

	private static void film(final ClientGameTestContext context, final String name, final float[] moments, final boolean away) {
		for (int i = 0; i < moments.length; i++) {
			float at = moments[i];
			context.runOnClient(mc -> {
				DrawPose.preview = at;
				DrawPose.previewAway = away;
			});
			context.waitTick();
			context.takeScreenshot(TestScreenshotOptions.of(name + "-" + (char) ('a' + i)).withSize(960, 330).withDestinationDir(Path.of("drawlooks")).disableCounterPrefix());
		}
	}

	private static void dress(final Mannequin body, final Case each) {
		List<ItemStack> on = new ArrayList<>(Hung.NONE.on());
		ItemStack held = new ItemStack(each.held());
		on.set(each.place(), held);
		body.setAttached(MistinnAttachments.HUNG, new Hung(List.copyOf(on), each.place()));
		body.setAttached(MistinnAttachments.WORN_SCABBARD, each.scabbard());
		body.setAttached(MistinnAttachments.WORN_BACKPACK, each.pack());
		body.setMainArm(each.left() ? HumanoidArm.LEFT : HumanoidArm.RIGHT);
		body.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, held.copy());
	}
}
