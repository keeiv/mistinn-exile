package life.shizune.mistinn.test;

import java.util.List;
import life.shizune.mistinn.grid.Area;
import life.shizune.mistinn.grid.Carried;
import life.shizune.mistinn.grid.GridInventory;
import life.shizune.mistinn.grid.GridService;
import life.shizune.mistinn.grid.Placed;
import life.shizune.mistinn.registry.MistinnAttachments;
import life.shizune.mistinn.registry.MistinnComponents;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.stamina.StaminaService;
import life.shizune.mistinn.weapon.WeaponMaterial;
import life.shizune.mistinn.weapon.WeaponStyle;
import life.shizune.mistinn.weapon.flow.FlowMove;
import life.shizune.mistinn.weapon.flow.FlowRules;
import life.shizune.mistinn.weapon.flow.FlowService;
import life.shizune.mistinn.weapon.flow.Scabbards;
import life.shizune.mistinn.weapon.flow.Spirit;
import life.shizune.mistinn.weapon.flow.SpiritService;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Unit;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;

/** 刀鞘: what a long sword can do without one, what each pair is worth and costs, and where one found with its sword ends up. */
public final class MistinnScabbardTest {
	/** With nothing at the hip only the plain swing and its two poor relations are left, and no spirit gathers. */
	@GameTest(maxTicks = 40)
	public void aBareBlade(final GameTestHelper helper) {
		ServerPlayer hunter = hunter(helper, sword(WeaponMaterial.IRON, true), null);
		helper.runAfterDelay(5, () -> {
			hunter.setOnGround(true);
			helper.assertTrue(FlowRules.bare(hunter), "a sword that was made has no scabbard");
			SpiritService.gain(hunter, 60.0F);
			helper.assertTrue(Spirit.of(hunter).equals(Spirit.NONE), "no spirit without one: " + Spirit.of(hunter));
			for (FlowMove move : FlowMove.values()) {
				helper.assertTrue(FlowRules.able(hunter, FlowRules.settle(hunter, move)) == FlowRules.settle(hunter, move).bare(), move + " by a bare blade");
			}
			helper.assertTrue(FlowRules.settle(hunter, FlowMove.SPIRIT_1) == FlowMove.FALTER && FlowRules.settle(hunter, FlowMove.BACKSTEP) == FlowMove.FADE, "what it does instead");
			helper.assertFalse(FlowService.begin(hunter, FlowMove.SHEATHE, 0), "nothing to sheathe it in");
			GridService.set(hunter, GridService.get(hunter).withScabbard(scabbard(WeaponMaterial.IRON)));
			helper.assertFalse(FlowRules.bare(hunter), "until one hangs at the hip");
			SpiritService.gain(hunter, 60.0F);
			helper.assertTrue(Spirit.of(hunter).gauge() > 50.0F && FlowRules.settle(hunter, FlowMove.SPIRIT_1) == FlowMove.SPIRIT_1, "and then it is all there");
			helper.succeed();
		});
	}

	/** 木刀配鑽石鞘 and the other way about: what the pair is worth, how keen it gets and what it does to either. */
	@GameTest(maxTicks = 20)
	public void oddPairs(final GameTestHelper helper) {
		pair(helper, WeaponMaterial.WOOD, WeaponMaterial.DIAMOND, 0.12, 1, 3);
		pair(helper, WeaponMaterial.DIAMOND, WeaponMaterial.WOOD, -0.24, 4, 1);
		pair(helper, WeaponMaterial.LIBERATED, WeaponMaterial.WOOD, -0.32, 7, 1);
		pair(helper, WeaponMaterial.IRON, WeaponMaterial.IRON, 0.04, 1, 3);
		pair(helper, WeaponMaterial.IRON, WeaponMaterial.DIAMOND, 0.06, 1, 3);
		pair(helper, WeaponMaterial.IRON, WeaponMaterial.STONE, -0.08, 2, 2);
		ServerPlayer hunter = hunter(helper, sword(WeaponMaterial.DIAMOND, true), scabbard(WeaponMaterial.WOOD));
		SpiritService.gain(hunter, 1.0F);
		SpiritService.set(hunter, new Spirit(50.0F, 3, helper.getLevel().getGameTime() + 100));
		helper.runAfterDelay(2, () -> {
			helper.assertTrue(Spirit.of(hunter).level() == 1, "a wooden scabbard keeps the edge at its first step: " + Spirit.of(hunter));
			helper.succeed();
		});
	}

	private static void pair(final GameTestHelper helper, final WeaponMaterial blade, final WeaponMaterial scabbard, final double drawn, final int worn, final int keenest) {
		ServerPlayer hunter = hunter(helper, sword(blade, true), scabbard(scabbard));
		String pair = blade + " in " + scabbard;
		double worth = Scabbards.drawn(hunter, hunter.getMainHandItem());
		helper.assertTrue(Math.abs(worth - drawn) < 1.0E-6, pair + " draws for " + worth);
		helper.assertTrue(Math.abs(Scabbards.spirited(hunter, hunter.getMainHandItem()) - drawn / 2.0) < 1.0E-6, pair + " has half of it with the blade out");
		helper.assertTrue(Scabbards.worn(scabbard, blade) == worn, pair + " wears by " + Scabbards.worn(scabbard, blade));
		helper.assertTrue(Scabbards.keenest(scabbard) == keenest, pair + " gets to " + Scabbards.keenest(scabbard));
	}

	/** A draw wears the scabbard, and the one it finishes is gone from the hip. */
	@GameTest(maxTicks = 60)
	public void wornThrough(final GameTestHelper helper) {
		ItemStack last = scabbard(WeaponMaterial.WOOD);
		last.setDamageValue(last.getMaxDamage() - 5);
		ServerPlayer hunter = hunter(helper, sword(WeaponMaterial.DIAMOND, true), last);
		helper.runAfterDelay(5, () -> {
			hunter.setOnGround(true);
			FlowService.begin(hunter, FlowMove.LIGHT, 0);
		});
		helper.runAfterDelay(12, () -> {
			hunter.setOnGround(true);
			helper.assertTrue(FlowService.begin(hunter, FlowMove.SHEATHE, 0), "the blade goes home");
		});
		helper.runAfterDelay(23, () -> {
			hunter.setOnGround(true);
			helper.assertTrue(FlowService.begin(hunter, FlowMove.IAI, 0), "and comes out again");
			ItemStack left = GridService.get(hunter).scabbard();
			helper.assertTrue(left.getDamageValue() == left.getMaxDamage() - 1, "four worse for a diamond edge: " + left.getDamageValue() + " of " + left.getMaxDamage());
		});
		helper.runAfterDelay(37, () -> {
			StaminaService.restore(hunter, 200.0F);
			hunter.setOnGround(true);
			helper.assertTrue(FlowService.begin(hunter, FlowMove.SHEATHE, 0), "home again out of the cut");
		});
		helper.runAfterDelay(48, () -> {
			hunter.setOnGround(true);
			helper.assertTrue(FlowService.begin(hunter, FlowMove.IAI, 0), "once more");
			helper.assertTrue(GridService.get(hunter).scabbard().isEmpty() && FlowRules.bare(hunter), "and it is in pieces");
			helper.succeed();
		});
	}

	/** A sword that was found has its scabbard with it: at the hip, in the pack behind another, or still on it while there is no room. */
	@GameTest(maxTicks = 80)
	public void foundWithOne(final GameTestHelper helper) {
		ServerPlayer hunter = hunter(helper, sword(WeaponMaterial.IRON, false), null);
		// nobody ticks a mock hunter's pack for them
		helper.onEachTick(() -> Scabbards.unpack(hunter, hunter.getMainHandItem()));
		helper.runAfterDelay(25, () -> {
			helper.assertTrue(GridService.get(hunter).scabbard().is(MistinnItems.SCABBARDS.get(WeaponMaterial.IRON)), "it hangs at the hip");
			helper.assertTrue(hunter.getMainHandItem().has(MistinnComponents.UNSHEATHED)
				&& hunter.getAttachedOrElse(MistinnAttachments.WORN_SCABBARD, -1) == WeaponMaterial.IRON.ordinal(), "once, and in sight");
			GridInventory grid = GridService.get(hunter);
			List<Placed> full = java.util.stream.IntStream.range(0, 4).mapToObj(i -> new Placed(i, 0, 0, false, new ItemStack(Items.DIRT, 64))).toList();
			GridService.set(hunter, GridInventory.EMPTY.with(Area.POCKETS, full).withScabbard(grid.scabbard()));
			hunter.setItemInHand(InteractionHand.MAIN_HAND, sword(WeaponMaterial.DIAMOND, false));
			helper.runAfterDelay(25, () -> {
				helper.assertFalse(hunter.getMainHandItem().has(MistinnComponents.UNSHEATHED), "no room, so it waits on the sword");
				GridService.set(hunter, GridService.get(hunter).withBackpack(new ItemStack(MistinnItems.BACKPACKS.getLast())));
				helper.runAfterDelay(25, () -> {
					GridInventory now = GridService.get(hunter);
					helper.assertTrue(now.scabbard().is(MistinnItems.SCABBARDS.get(WeaponMaterial.IRON)), "the one at the hip stays there");
					helper.assertTrue(Carried.count(hunter, MistinnItems.SCABBARDS.get(WeaponMaterial.DIAMOND)) == 1, "the other is in the pack, one of it");
					helper.assertTrue(hunter.getMainHandItem().has(MistinnComponents.UNSHEATHED), "and the sword has given it up");
					helper.succeed();
				});
			});
		});
	}

	/** Every metal has one, it wears and is mended with its own metal. */
	@GameTest(maxTicks = 20)
	public void inEveryMetal(final GameTestHelper helper) {
		for (WeaponMaterial material : WeaponMaterial.values()) {
			ItemStack scabbard = scabbard(material);
			helper.assertTrue(GridInventory.fitsScabbard(scabbard) && scabbard.isDamageableItem() && scabbard.has(DataComponents.REPAIRABLE), material + " is worn, wears and is mended");
		}
		helper.succeed();
	}

	private static ItemStack scabbard(final WeaponMaterial material) {
		return new ItemStack(MistinnItems.SCABBARDS.get(material));
	}

	private static ItemStack sword(final WeaponMaterial material, final boolean made) {
		ItemStack sword = new ItemStack(MistinnItems.WEAPONS.get(WeaponStyle.DRAW).get(material));
		if (made) {
			sword.set(MistinnComponents.UNSHEATHED, Unit.INSTANCE);
		}
		return sword;
	}

	private static ServerPlayer hunter(final GameTestHelper helper, final ItemStack sword, final @org.jspecify.annotations.Nullable ItemStack scabbard) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		hunter.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
		GridService.set(hunter, GridInventory.EMPTY.withScabbard(scabbard == null ? ItemStack.EMPTY : scabbard));
		hunter.setItemInHand(InteractionHand.MAIN_HAND, sword);
		StaminaService.restore(hunter, 200.0F);
		return hunter;
	}
}
