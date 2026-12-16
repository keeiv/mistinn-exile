package life.shizune.mistinn.forge;

import java.util.List;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;

/**
 * The two sets forged past netherite, both tier VI and both whole (helmet, chestplate, leggings and boots): 高碳金, netherite
 * steeped in carbon and gold, and 解放, high-carbon gold opened up with refined diamond, which carries a potential (see
 * {@link Liberation}). Each piece keeps the slot, durability and protection given here.
 */
public final class CarbonArmor {
	/** One piece of a set: where it is worn, and what it takes and gives. */
	public record Piece(String kind, EquipmentSlot slot, EquipmentSlotGroup group, int durability, int armor, float toughness,
		float knockbackResistance) {
	}

	/** The worn look and id prefix of each set. */
	public enum Set {
		CARBON_GOLD("carbon_gold", List.of(
			new Piece("helmet", EquipmentSlot.HEAD, EquipmentSlotGroup.HEAD, 760, 4, 3.5F, 0.1F),
			new Piece("chestplate", EquipmentSlot.CHEST, EquipmentSlotGroup.CHEST, 1100, 9, 3.5F, 0.1F),
			new Piece("leggings", EquipmentSlot.LEGS, EquipmentSlotGroup.LEGS, 1000, 7, 3.5F, 0.1F),
			new Piece("boots", EquipmentSlot.FEET, EquipmentSlotGroup.FEET, 700, 4, 3.5F, 0.1F))),
		LIBERATED("liberated", List.of(
			new Piece("helmet", EquipmentSlot.HEAD, EquipmentSlotGroup.HEAD, 900, 5, 4.0F, 0.12F),
			new Piece("chestplate", EquipmentSlot.CHEST, EquipmentSlotGroup.CHEST, 1300, 10, 4.0F, 0.12F),
			new Piece("leggings", EquipmentSlot.LEGS, EquipmentSlotGroup.LEGS, 1180, 8, 4.0F, 0.12F),
			new Piece("boots", EquipmentSlot.FEET, EquipmentSlotGroup.FEET, 820, 5, 4.0F, 0.12F)));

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
