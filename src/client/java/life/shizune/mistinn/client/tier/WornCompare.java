package life.shizune.mistinn.client.tier;

import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.body.BodyGear;
import life.shizune.mistinn.client.grid.GridPanel;
import life.shizune.mistinn.gear.Gear;
import life.shizune.mistinn.gear.GearBurden;
import life.shizune.mistinn.grid.GridInventory;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.Equippable;

/**
 * What changes if the hunter puts a piece on in place of the one they wear, or takes up a weapon for the one in hand: only what differs, better in green and worse
 * in red, and whether a whole set is made or broken by it. Nothing for a piece already worn, or with nothing to take off.
 */
final class WornCompare {
	private static final int HEADING = 0xFF9AA0A6;
	/** How many differences go on one line before the next begins. */
	private static final int A_LINE = 3;

	private WornCompare() {
	}

	/** One thing a piece does: how much, whether more of it is better, and whether it is told in percent. */
	private record Stat(String name, float value, boolean more, boolean percent) {
	}

	static List<Component> lines(final ItemStack piece) {
		LocalPlayer player = Minecraft.getInstance().player;
		if (player == null) {
			return List.of();
		}
		EquipmentSlot slot = slot(piece);
		ItemStack worn = worn(player, piece, slot);
		if (worn.isEmpty() || worn == piece || ItemStack.isSameItemSameComponents(worn, piece)) {
			return List.of();
		}
		List<Component> told = new ArrayList<>();
		MutableComponent row = Component.empty();
		List<Stat> before = stats(worn, slot);
		List<Stat> after = stats(piece, slot);
		for (int i = 0; i < after.size(); i++) {
			Stat stat = after.get(i);
			// whole percents, and tenths of anything else
			int by = Math.round((stat.value() - before.get(i).value()) * (stat.percent() ? 100.0F : 10.0F));
			if (by == 0) {
				continue;
			}
			if (row.getSiblings().size() >= A_LINE * 2 - 1) {
				told.add(row);
				row = Component.empty();
			}
			if (!row.getSiblings().isEmpty()) {
				row.append(Component.literal(" · ").withColor(HEADING));
			}
			String much = (by > 0 ? "+" : "-") + (stat.percent() ? Math.abs(by) + "%" : Math.abs(by) / 10 + (by % 10 == 0 ? "" : "." + Math.abs(by) % 10));
			row.append(Component.translatable("tooltip.mistinn.compare." + stat.name(), much).withColor(by > 0 == stat.more() ? TierText.GOOD : TierText.BAD));
		}
		if (!row.getSiblings().isEmpty()) {
			told.add(row);
		}
		Gear.Line set = GearBurden.set(player);
		Gear.Line then = GearBurden.setWith(player, piece);
		if (set != then) {
			told.add(Component.translatable(then == null ? "tooltip.mistinn.compare.set_broken" : "tooltip.mistinn.compare.set_made")
				.withColor(then == null ? TierText.BAD : TierText.GOOD));
		}
		if (!told.isEmpty()) {
			String next = slot == EquipmentSlot.MAINHAND && weapon(piece) ? "tooltip.mistinn.compare.held" : "tooltip.mistinn.compare";
			told.addFirst(Component.translatable(next, worn.getHoverName()).withColor(HEADING));
		}
		return told;
	}

	/** What a hunter fights with, their own weapons or the game's: a branch of the hunter's arts is not asked for. */
	private static boolean weapon(final ItemStack stack) {
		return WeaponStyle.of(stack) != null || stack.is(ItemTags.WEAPON_ENCHANTABLE) || stack.is(ItemTags.AXES);
	}

	/** Where vanilla has the piece worn, or the main hand for a weapon and for what the grid wears. */
	private static EquipmentSlot slot(final ItemStack piece) {
		Equippable equippable = piece.get(DataComponents.EQUIPPABLE);
		return equippable == null || !equippable.slot().isArmor() ? EquipmentSlot.MAINHAND : equippable.slot();
	}

	/** The piece this one would take the place of. */
	private static ItemStack worn(final LocalPlayer player, final ItemStack piece, final EquipmentSlot slot) {
		if (GridPanel.active()) {
			GridInventory inv = GridPanel.inventory(player);
			if (GridInventory.backpackOf(piece) != null) {
				return inv.backpack();
			}
			if (GridInventory.rigOf(piece) != null) {
				return inv.rig();
			}
			Gear.Face face = GridInventory.faceOf(piece);
			if (face != null) {
				return inv.guarding(face == Gear.Face.LOWER);
			}
		}
		if (slot == EquipmentSlot.MAINHAND && (!weapon(piece) || !weapon(player.getMainHandItem()))) {
			return ItemStack.EMPTY;
		}
		return player.getItemBySlot(slot);
	}

	/** All a piece does, always in the same order. */
	private static List<Stat> stats(final ItemStack piece, final EquipmentSlot slot) {
		Gear.Backpack pack = GridInventory.backpackOf(piece);
		Gear.ChestRig rig = GridInventory.rigOf(piece);
		Gear.Burden burden = GearBurden.of(piece);
		double weight = pack != null ? pack.speedPenalty() : rig != null ? rig.speedPenalty() : -attribute(piece, slot, Attributes.MOVEMENT_SPEED);
		return List.of(
			new Stat("damage", (float) attribute(piece, slot, Attributes.ATTACK_DAMAGE), true, false),
			new Stat("pace", (float) attribute(piece, slot, Attributes.ATTACK_SPEED), true, false),
			new Stat("armor", (float) attribute(piece, slot, Attributes.ARMOR), true, false),
			new Stat("toughness", (float) attribute(piece, slot, Attributes.ARMOR_TOUGHNESS), true, false),
			new Stat("face", GearBurden.face(piece) + BodyGear.armorOf(piece), true, false),
			new Stat("cells", pack != null ? pack.shape().cells() : rig != null ? rig.shape().cells() : 0, true, false),
			new Stat("durability", piece.isDamageableItem() ? piece.getMaxDamage() - piece.getDamageValue() : 0, true, false),
			new Stat("speed", slot == EquipmentSlot.MAINHAND && pack == null && rig == null ? 0.0F : (float) -weight, true, true),
			new Stat("noise", burden.noise(), false, true),
			new Stat("stamina", burden.stamina(), true, true),
			new Stat("swing", -burden.swing(), true, true));
	}

	private static double attribute(final ItemStack piece, final EquipmentSlot slot, final Holder<Attribute> wanted) {
		double[] sum = new double[1];
		piece.forEachModifier(slot, (attribute, modifier) -> {
			if (attribute.is(wanted)) {
				sum[0] += modifier.amount();
			}
		});
		return sum[0];
	}
}
