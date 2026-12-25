package life.shizune.mistinn.test;

import com.mojang.serialization.JsonOps;
import java.util.Arrays;
import java.util.List;
import life.shizune.mistinn.duel.DuelLoadout;
import life.shizune.mistinn.grid.GridInventory;
import life.shizune.mistinn.grid.GridService;
import life.shizune.mistinn.hunt.Hirari;
import life.shizune.mistinn.hunt.WishPendant;
import life.shizune.mistinn.registry.HuntItems;
import life.shizune.mistinn.registry.MistinnAttachments;
import life.shizune.mistinn.registry.MistinnComponents;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.salt.SaltService;
import life.shizune.mistinn.skill.SkillService;
import life.shizune.mistinn.team.DownService;
import life.shizune.mistinn.tier.Tier;
import life.shizune.mistinn.tier.Tiers;
import life.shizune.mistinn.weapon.WeaponMaterial;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** What hangs at the neck: how it is come by, what it does for a death, and when it is done. */
public final class MistinnWishPendantTest {
	private static ItemStack with(final int left) {
		ItemStack pendant = new ItemStack(MistinnItems.MELLOW_WISH_PENDANT);
		pendant.set(MistinnComponents.WISHES, left);
		return pendant;
	}

	private static ServerPlayer dies(final GameTestHelper helper, final ServerPlayer hunter) {
		DownService.dieOutright(hunter, helper.getLevel().damageSources().generic());
		ServerPlayer risen = helper.getLevel().getServer().getPlayerList().respawn(hunter, false, Entity.RemovalReason.KILLED);
		risen.setGameMode(GameType.SURVIVAL);
		return risen;
	}

	@GameTest(maxTicks = 100)
	public void theLastTwoOfTen(final GameTestHelper helper) {
		helper.assertTrue(WishPendant.left(new ItemStack(MistinnItems.MELLOW_WISH_PENDANT)) == 10, "ten in a new one");
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		hunter.snapTo(helper.absoluteVec(new Vec3(1.5, 2.0, 1.5)));
		hunter.getInventory().setItem(2, new ItemStack(Items.DIAMOND_SWORD));
		hunter.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
		GridService.set(hunter, GridService.get(hunter).withBackpack(new ItemStack(MistinnItems.BACKPACKS.getFirst())).withNecklace(with(2)));
		SaltService.set(hunter, 100);
		for (int left = 1; left >= 0; left--) {
			hunter = dies(helper, hunter);
			GridInventory grid = GridService.get(hunter);
			helper.assertTrue(!hunter.hasAttached(MistinnAttachments.DEATH_MARK), "no stone");
			helper.assertTrue(hunter.getInventory().getItem(2).is(Items.DIAMOND_SWORD) && hunter.getItemBySlot(EquipmentSlot.CHEST).is(Items.IRON_CHESTPLATE)
				&& !grid.backpack().isEmpty() && SaltService.get(hunter) == 100, "everything is where it was, after " + left);
			helper.assertTrue(WishPendant.left(grid.necklace()) == left && grid.necklace().isEmpty() == (left == 0), "one fewer: " + grid.necklace());
			helper.assertTrue(hunter.getAttachedOrElse(MistinnAttachments.WORN_NECKLACE, -1) == (left == 0 ? -1 : 0), "and seen for what it is");
		}
		hunter = dies(helper, hunter);
		helper.assertTrue(hunter.hasAttached(MistinnAttachments.DEATH_MARK) && hunter.getInventory().getItem(2).isEmpty() && GridService.get(hunter).backpack().isEmpty(),
			"the next death is an ordinary one");
		helper.succeed();
	}

	@GameTest(maxTicks = 100)
	public void onlyAtTheNeck(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		hunter.snapTo(helper.absoluteVec(new Vec3(1.5, 2.0, 1.5)));
		hunter.getInventory().setItem(2, with(3));
		hunter = dies(helper, hunter);
		helper.assertTrue(hunter.hasAttached(MistinnAttachments.DEATH_MARK) && hunter.getInventory().getItem(2).isEmpty(), "in a pocket it is one more thing to lose");
		helper.succeed();
	}

	@GameTest(maxTicks = 60)
	public void savedAndOld(final GameTestHelper helper) {
		var ops = RegistryOps.create(JsonOps.INSTANCE, helper.getLevel().registryAccess());
		GridInventory worn = GridInventory.EMPTY.withNecklace(with(4)).withMask(new ItemStack(MistinnItems.MASKS.getFirst())).withSafeSize(3).with(life.shizune.mistinn.grid.Area.POCKETS, List.of());
		var saved = GridInventory.CODEC.encodeStart(ops, worn).getOrThrow().getAsJsonObject();
		helper.assertTrue(WishPendant.left(GridInventory.CODEC.parse(ops, saved).getOrThrow().necklace()) == 4, "it is saved with what is left in it");
		saved.remove("necklace");
		helper.assertTrue(GridInventory.CODEC.parse(ops, saved).getOrThrow().necklace().isEmpty(), "an older save has a bare neck");
		helper.assertTrue(worn.onlySafe().necklace().isEmpty(), "it is not in the safe box");
		helper.succeed();
	}

	@GameTest(maxTicks = 300)
	public void onTheThirdTotem(final GameTestHelper helper) {
		ServerPlayer[] hunter = {MockHunter.in(helper, GameType.SURVIVAL)};
		GridService.set(hunter[0], GridService.get(hunter[0]).withBelt(new ItemStack(MistinnItems.FOX_TAIL)));
		hunter[0].setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.TOTEM_OF_UNDYING));
		int[] falls = {0, 0};
		helper.onEachTick(() -> {
			ServerPlayer now = hunter[0];
			if (!now.isAlive()) {
				falls[0]++;
				hunter[0] = helper.getLevel().getServer().getPlayerList().respawn(now, false, Entity.RemovalReason.KILLED);
				hunter[0].setGameMode(GameType.SURVIVAL);
				helper.assertTrue(hunter[0].getOffhandItem().isEmpty(), "the totem went");
				hunter[0].setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.TOTEM_OF_UNDYING));
				ItemStack neck = GridService.get(hunter[0]).necklace();
				helper.assertTrue(neck.isEmpty() == (falls[0] < WishPendant.TOTEMS), "there on the third and not before: " + falls[0] + " " + neck);
				falls[1] = 0;
				if (!neck.isEmpty()) {
					helper.assertTrue(WishPendant.left(neck) == WishPendant.WISHES, "and that fall took nothing from it");
					helper.succeed();
				}
			} else if (falls[1]++ == 2) {
				now.snapTo(helper.absoluteVec(new Vec3(1.5, 2.0, 1.5)));
				Hirari.fling(now);
			} else if (falls[1] > 2) {
				now.setOnGround(falls[1] > 26);
			}
		});
	}

	@GameTest(maxTicks = 60)
	public void thePiecesAddUp(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		hunter.doTick();
		double falls = hunter.getAttributeValue(Attributes.SAFE_FALL_DISTANCE);
		double pace = hunter.getAttributeValue(Attributes.MOVEMENT_SPEED);
		EquipmentSlot[] at = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
		for (int i = 0; i < at.length; i++) {
			hunter.setItemSlot(at[i], new ItemStack(HuntItems.MELLOW_WISH_ARMOR.get(i)));
		}
		hunter.doTick();
		helper.assertTrue(Math.abs(hunter.getAttributeValue(Attributes.SAFE_FALL_DISTANCE) - falls - 16.0) < 0.01, "sixteen blocks more to fall");
		helper.assertTrue(Math.abs(hunter.getAttributeValue(Attributes.MOVEMENT_SPEED) / pace - Math.pow(1.05, 4)) < 0.01, "and a fifth quicker on their feet");
		helper.assertTrue(hunter.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) >= 1.0, "and nothing pushes them");
		helper.succeed();
	}

	/** Bread, and a treatment, with the rig on and without it. */
	@GameTest(maxTicks = 100)
	public void theRigIsQuick(final GameTestHelper helper) {
		ServerPlayer slow = MockHunter.in(helper, GameType.SURVIVAL);
		ServerPlayer quick = MockHunter.in(helper, GameType.SURVIVAL);
		GridService.set(slow, GridService.get(slow).withRig(new ItemStack(MistinnItems.RIGS.getFirst())));
		GridService.set(quick, GridService.get(quick).withRig(new ItemStack(MistinnItems.RIGS.getLast())));
		int usual = SkillService.treatmentTicks(slow, 100);
		int swift = SkillService.treatmentTicks(quick, 100);
		helper.assertTrue(swift * 3 <= usual && swift > 0, "a treatment takes under a third: " + swift + " for " + usual);
		helper.assertTrue(SkillService.treatmentTicks(quick, 3) <= SkillService.treatmentTicks(slow, 3), "and a short one is never made longer");
		int slowly = eats(slow);
		int quickly = eats(quick);
		helper.assertTrue(quickly > 0 && quickly * 5 <= slowly * 2, "bread goes down in " + quickly + " ticks for " + slowly);
		helper.assertTrue(quick.getFoodData().getFoodLevel() == slow.getFoodData().getFoodLevel(), "and feeds as well");
		helper.succeed();
	}

	/** How many ticks one loaf takes; a stand-in has no client to send its own, so they are run here. */
	private static int eats(final ServerPlayer hunter) {
		hunter.getFoodData().setFoodLevel(6);
		hunter.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BREAD, 2));
		hunter.startUsingItem(InteractionHand.MAIN_HAND);
		int ticks = 0;
		while (hunter.getMainHandItem().getCount() == 2 && ticks < 100) {
			hunter.doTick();
			ticks++;
		}
		return ticks;
	}

	@GameTest(maxTicks = 60)
	public void theSetIsOnlyLentForADuel(final GameTestHelper helper) {
		List<Item> set = new java.util.ArrayList<>(HuntItems.MELLOW_WISH_ARMOR);
		MistinnItems.WEAPONS.values().forEach(each -> set.add(each.get(WeaponMaterial.MELLOW_WISH)));
		set.add(MistinnItems.SCABBARDS.get(WeaponMaterial.MELLOW_WISH));
		set.add(MistinnItems.BACKPACKS.getLast());
		set.add(MistinnItems.RIGS.getLast());
		for (Item item : set) {
			helper.assertTrue(Tiers.of(new ItemStack(item)) == Tier.VII, item + " is of the seventh tier");
			helper.assertTrue(Arrays.stream(DuelLoadout.Slot.values()).anyMatch(slot -> DuelLoadout.options(slot).contains(item)), item + " may be picked for a duel");
		}
		helper.assertTrue(Arrays.stream(DuelLoadout.Slot.values()).noneMatch(slot -> DuelLoadout.options(slot).contains(MistinnItems.MELLOW_WISH_PENDANT)),
			"what hangs at the neck may not");
		for (int tier = 0; tier <= Tier.VI.ordinal(); tier++) {
			helper.assertTrue(java.util.Collections.disjoint(MistinnItems.gearOfTier(tier), set), "nothing leaves any of it behind: " + tier);
		}
		helper.assertTrue(java.util.Collections.disjoint(HuntItems.allArmor(), set), "and it is not among what is forged");
		ServerPlayer lent = MockHunter.in(helper, GameType.SURVIVAL);
		life.shizune.mistinn.epic.EpicKit.give(lent);
		GridInventory grid = GridService.get(lent);
		helper.assertTrue(Tiers.of(grid.rig()) == Tier.VI && Tiers.of(grid.backpack()) == Tier.VI, "the best that is handed out stays of the sixth tier");
		for (RecipeHolder<?> recipe : helper.getLevel().getServer().getRecipeManager().getRecipes()) {
			helper.assertTrue(!recipe.id().identifier().getPath().contains("mellow_wish"), "no recipe makes any of it: " + recipe.id());
		}
		helper.succeed();
	}
}
