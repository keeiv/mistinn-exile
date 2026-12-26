package life.shizune.mistinn.test;

import life.shizune.mistinn.edge.Edge;
import life.shizune.mistinn.edge.Sharpening;
import life.shizune.mistinn.edge.WhetstoneItem;
import life.shizune.mistinn.grid.Area;
import life.shizune.mistinn.grid.GridInventory;
import life.shizune.mistinn.grid.GridService;
import life.shizune.mistinn.grid.QuickUse;
import life.shizune.mistinn.medical.TreatmentService;
import life.shizune.mistinn.registry.MistinnComponents;
import life.shizune.mistinn.registry.MistinnItems;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;

/** 銳利: what has an edge, what takes it, what a blunt weapon still does, and how a whetstone brings it back. */
public final class MistinnSharpnessTest {
	@GameTest
	public void everyMeleeWeaponHasOne(final GameTestHelper helper) {
		for (Item item : new Item[] {Items.WOODEN_SWORD, Items.NETHERITE_AXE, Items.IRON_SPEAR, Items.TRIDENT, Items.MACE, MistinnItems.ANCHOR_BLADE}) {
			helper.assertTrue(Edge.has(new ItemStack(item)), item + " has an edge");
		}
		for (Item item : new Item[] {Items.BOW, Items.DIAMOND_PICKAXE, Items.STICK, Items.SHIELD, MistinnItems.WHETSTONE, MistinnItems.PAINKILLERS}) {
			helper.assertFalse(Edge.has(new ItemStack(item)), item + " has none");
		}
		int[][] most = {{59, 45}, {131, 70}, {250, 95}, {1561, 235}, {2031, 270}};
		for (int[] each : most) {
			helper.assertTrue(Edge.most(each[0]) == each[1], each[0] + " of durability: " + Edge.most(each[0]));
		}
		helper.assertTrue(Edge.strength(1.0F) == 1.0F && Edge.strength(0.5F) == 1.0F && Edge.strength(0.0F) == 0.4F, "whole down to half, four tenths at the end");
		helper.assertTrue(Math.abs(Edge.strength(0.25F) - 0.7F) < 0.001F, "and even in between: " + Edge.strength(0.25F));
		helper.succeed();
	}

	@GameTest(maxTicks = 60)
	public void onlyLandedBlowsTakeIt(final GameTestHelper helper) {
		ServerPlayer hunter = hunter(helper, GameType.SURVIVAL, new ItemStack(Items.IRON_SWORD));
		LivingEntity soft = still(helper, EntityTypes.HUSK, 3);
		LivingEntity hard = still(helper, EntityTypes.IRON_GOLEM, 4);
		helper.runAfterDelay(20, () -> {
			ItemStack sword = hunter.getMainHandItem();
			hunter.attack(soft);
			int light = Edge.lost(sword);
			helper.runAfterDelay(20, () -> {
				hunter.attack(hard);
				int stone = Edge.lost(sword) - light;
				ServerPlayer maker = hunter(helper, GameType.CREATIVE, new ItemStack(Items.IRON_SWORD));
				maker.attack(soft);
				int free = Edge.lost(maker.getMainHandItem());
				leave(helper, hunter, maker);
				helper.assertTrue(light == 1, "a light hit takes one: " + light);
				helper.assertTrue(stone == 2, "iron takes two: " + stone);
				helper.assertTrue(free == 0, "and a creative hunter's never goes: " + free);
				helper.succeed();
			});
		});
	}

	@GameTest(maxTicks = 60)
	public void bluntHitsLessButStaysWhole(final GameTestHelper helper) {
		ItemStack sword = new ItemStack(Items.IRON_SWORD);
		ServerPlayer hunter = hunter(helper, GameType.SURVIVAL, sword);
		helper.runAfterDelay(5, () -> {
			double sharp = hunter.getAttributeValue(Attributes.ATTACK_DAMAGE);
			hunter.getMainHandItem().set(MistinnComponents.EDGE_LOST, Edge.most(sword));
			helper.runAfterDelay(3, () -> {
				double blunt = hunter.getAttributeValue(Attributes.ATTACK_DAMAGE);
				LivingEntity husk = still(helper, EntityTypes.HUSK, 3);
				hunter.attack(husk);
				int worn = hunter.getMainHandItem().getDamageValue();
				int lost = Edge.lost(hunter.getMainHandItem());
				hunter.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
				Edge.settle(hunter);
				double other = hunter.getAttributeValue(Attributes.ATTACK_DAMAGE);
				leave(helper, hunter);
				helper.assertTrue(Math.abs(blunt - sharp * 0.4) < 0.01, "a blunt sword does four tenths: " + sharp + " -> " + blunt);
				helper.assertTrue(lost == Edge.most(sword) && worn == 1, "it goes no further, and only its durability wears on: " + lost + ", " + worn);
				helper.assertTrue(other == sharp, "and another sword drawn at once hits whole: " + other);
				helper.succeed();
			});
		});
	}

	@GameTest(maxTicks = 100)
	public void theStoneBringsItBack(final GameTestHelper helper) {
		ServerPlayer hunter = hunter(helper, GameType.SURVIVAL, new ItemStack(MistinnItems.WHETSTONE));
		ItemStack blade = new ItemStack(Items.IRON_SWORD);
		blade.set(MistinnComponents.EDGE_LOST, 60);
		blade.setDamageValue(40);
		hunter.getInventory().setItem(3, blade);
		helper.runAfterDelay(5, () -> {
			Sharpening.request(hunter, Sharpening.Where.slot(0), Sharpening.Where.slot(3));
			boolean started = TreatmentService.active(hunter);
			helper.runAfterDelay(WhetstoneItem.TICKS / 2, () -> {
				int half = Edge.lost(hunter.getInventory().getItem(3));
				helper.runAfterDelay(WhetstoneItem.TICKS / 2 + 5, () -> {
					ItemStack after = hunter.getInventory().getItem(3);
					int stone = hunter.getMainHandItem().getDamageValue();
					boolean over = !TreatmentService.active(hunter);
					leave(helper, hunter);
					helper.assertTrue(started && over, "it starts and ends: " + started + ", " + over);
					helper.assertTrue(half == 60, "nothing is given before the end: " + half);
					helper.assertTrue(Edge.lost(after) == 0 && after.getDamageValue() == 40, "sharp again, and no less worn: " + after.getDamageValue());
					helper.assertTrue(stone == 1, "at the cost of one use of the stone: " + stone);
					helper.succeed();
				});
			});
		});
	}

	@GameTest(maxTicks = 100)
	public void fromAndInThePockets(final GameTestHelper helper) {
		ServerPlayer hunter = hunter(helper, GameType.SURVIVAL, ItemStack.EMPTY);
		ItemStack blade = new ItemStack(MistinnItems.ANCHOR_BLADE);
		blade.set(MistinnComponents.EDGE_LOST, 30);
		GridService.set(hunter, GridInventory.EMPTY);
		GridService.insert(hunter, new ItemStack(MistinnItems.WHETSTONE));
		hunter.getInventory().setItem(5, blade);
		helper.runAfterDelay(5, () -> {
			QuickUse.Spot spot = QuickUse.Spot.of(Area.POCKETS, GridService.get(hunter).items(Area.POCKETS).getFirst());
			Sharpening.request(hunter, Sharpening.Where.spot(spot), Sharpening.Where.slot(5));
			boolean started = TreatmentService.active(hunter);
			helper.runAfterDelay(WhetstoneItem.TICKS + 5, () -> {
				int lost = Edge.lost(hunter.getInventory().getItem(5));
				int stone = QuickUse.at(hunter, spot).getDamageValue();
				leave(helper, hunter);
				helper.assertTrue(started && lost == 0 && stone == 1, "a stone in the pockets does as well: " + started + ", " + lost + ", " + stone);
				helper.succeed();
			});
		});
	}

	@GameTest(maxTicks = 100)
	public void movedOrTakenAwayItStops(final GameTestHelper helper) {
		ServerPlayer hunter = hunter(helper, GameType.SURVIVAL, new ItemStack(MistinnItems.WHETSTONE));
		ItemStack blade = new ItemStack(Items.IRON_SWORD);
		blade.set(MistinnComponents.EDGE_LOST, 60);
		hunter.getInventory().setItem(3, blade);
		helper.runAfterDelay(5, () -> {
			Sharpening.request(hunter, Sharpening.Where.slot(0), Sharpening.Where.slot(3));
			boolean first = TreatmentService.active(hunter);
			hunter.setPos(hunter.position().add(1.5, 0.0, 0.0));
			helper.runAfterDelay(3, () -> {
				boolean shoved = TreatmentService.active(hunter);
				hunter.setOnGround(true);
				Sharpening.request(hunter, Sharpening.Where.slot(0), Sharpening.Where.slot(3));
				boolean second = TreatmentService.active(hunter);
				hunter.getInventory().setItem(3, ItemStack.EMPTY);
				hunter.getInventory().setItem(4, blade);
				helper.runAfterDelay(3, () -> {
					boolean gone = TreatmentService.active(hunter);
					int stone = hunter.getMainHandItem().getDamageValue();
					leave(helper, hunter);
					helper.assertTrue(first && !shoved, "a shove breaks it off: " + first + ", " + shoved);
					helper.assertTrue(second && !gone, "and so does the weapon going from where it lay: " + second + ", " + gone);
					helper.assertTrue(Edge.lost(blade) == 60 && stone == 0, "neither costs or mends anything: " + Edge.lost(blade) + ", " + stone);
					helper.succeed();
				});
			});
		});
	}

	private static ServerPlayer hunter(final GameTestHelper helper, final GameType mode, final ItemStack held) {
		ServerPlayer hunter = MockHunter.in(helper, mode);
		BlockPos at = helper.absolutePos(new BlockPos(2, 2, 2));
		hunter.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
		hunter.setOnGround(true);
		hunter.getInventory().setSelectedSlot(0);
		hunter.getInventory().setItem(0, held);
		return hunter;
	}

	private static LivingEntity still(final GameTestHelper helper, final EntityType<? extends Mob> type, final int z) {
		Mob mob = helper.spawnWithNoFreeWill(type, new BlockPos(2, 2, z));
		mob.setHealth(mob.getMaxHealth());
		return mob;
	}

	private static void leave(final GameTestHelper helper, final ServerPlayer... hunters) {
		for (ServerPlayer hunter : hunters) {
			helper.getLevel().getServer().getPlayerList().remove(hunter);
		}
	}
}
