package life.shizune.mistinn.forge;

import java.util.List;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;

/**
 * The sets forged past netherite, all tier VI and all whole (helmet, chestplate, leggings and boots): 高碳金, netherite
 * steeped in carbon and gold, and 解放, high-carbon gold opened up with refined diamond, which carries a potential (see
 * {@link Liberation}); and the frostsilver edition's pair in their place, 高碳銀 and 解放銀, as strong, whose potential
 * runs cold. Beyond them all, and beyond any forge, 予願 (tier VII). Each piece keeps the slot, durability and protection given here.
 */
public final class CarbonArmor {
	/** One piece of a set: where it is worn, and what it takes and gives. */
	public record Piece(String kind, EquipmentSlot slot, EquipmentSlotGroup group, int durability, int armor, float toughness,
		float knockbackResistance) {
	}

	/** High-carbon metal: what the high-carbon gold and high-carbon silver pieces take and give. */
	private static final List<Piece> CARBON_PIECES = List.of(
		new Piece("helmet", EquipmentSlot.HEAD, EquipmentSlotGroup.HEAD, 760, 4, 3.5F, 0.1F),
		new Piece("chestplate", EquipmentSlot.CHEST, EquipmentSlotGroup.CHEST, 1100, 9, 3.5F, 0.1F),
		new Piece("leggings", EquipmentSlot.LEGS, EquipmentSlotGroup.LEGS, 1000, 7, 3.5F, 0.1F),
		new Piece("boots", EquipmentSlot.FEET, EquipmentSlotGroup.FEET, 700, 4, 3.5F, 0.1F));
	/** Opened up with refined diamond: what the liberated pieces of either metal take and give. */
	private static final List<Piece> LIBERATED_PIECES = List.of(
		new Piece("helmet", EquipmentSlot.HEAD, EquipmentSlotGroup.HEAD, 900, 5, 4.0F, 0.12F),
		new Piece("chestplate", EquipmentSlot.CHEST, EquipmentSlotGroup.CHEST, 1300, 10, 4.0F, 0.12F),
		new Piece("leggings", EquipmentSlot.LEGS, EquipmentSlotGroup.LEGS, 1180, 8, 4.0F, 0.12F),
		new Piece("boots", EquipmentSlot.FEET, EquipmentSlotGroup.FEET, 820, 5, 4.0F, 0.12F));

	/** 予願: each piece stops by itself as much as armour can stop, and the four together cannot be pushed. */
	private static final List<Piece> MELLOW_WISH_PIECES = List.of(
		new Piece("helmet", EquipmentSlot.HEAD, EquipmentSlotGroup.HEAD, 4300, 20, 10.0F, 0.25F),
		new Piece("chestplate", EquipmentSlot.CHEST, EquipmentSlotGroup.CHEST, 6200, 24, 10.0F, 0.25F),
		new Piece("leggings", EquipmentSlot.LEGS, EquipmentSlotGroup.LEGS, 5700, 22, 10.0F, 0.25F),
		new Piece("boots", EquipmentSlot.FEET, EquipmentSlotGroup.FEET, 3900, 20, 10.0F, 0.25F));

	/** The worn look and id prefix of each set. */
	public enum Set {
		CARBON_GOLD("carbon_gold", CARBON_PIECES),
		LIBERATED("liberated", LIBERATED_PIECES),
		CARBON_SILVER("carbon_silver", CARBON_PIECES),
		LIBERATED_SILVER("liberated_silver", LIBERATED_PIECES),
		MELLOW_WISH("mellow_wish", MELLOW_WISH_PIECES);

		public final String id;
		public final List<Piece> pieces;

		Set(final String id, final List<Piece> pieces) {
			this.id = id;
			this.pieces = pieces;
		}
	}

	private CarbonArmor() {
	}
}
