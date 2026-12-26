package life.shizune.mistinn.body;

import net.minecraft.world.entity.EquipmentSlot;

/** Which of what a hunter wears takes a blow, by where it lands. */
final class Covering {
	private Covering() {
	}

	/** The equipment that covers a hit: helmet for the crown, body armour for the torso, leg gear for legs. */
	static EquipmentSlot[] slots(final BodyService.Hit hit) {
		if (hit.whole()) {
			return new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
		}
		if (hit.legs()) {
			return new EquipmentSlot[] {EquipmentSlot.LEGS, EquipmentSlot.FEET};
		}
		BodyPart part = hit.part();
		if (part == BodyPart.HEAD) {
			// the face is the mask's, not the helmet's
			return hit.face() ? new EquipmentSlot[0] : new EquipmentSlot[] {EquipmentSlot.HEAD};
		}
		if (part == BodyPart.TORSO) {
			return new EquipmentSlot[] {EquipmentSlot.CHEST};
		}
		if (part != null && part.isLeg()) {
			return new EquipmentSlot[] {EquipmentSlot.LEGS, EquipmentSlot.FEET};
		}
		return new EquipmentSlot[0];
	}

	/** What would have to be worn for a hit to land on something: the arms go by the body armour, the face by the helmet. */
	static EquipmentSlot[] bared(final BodyService.Hit hit) {
		EquipmentSlot[] slots = slots(hit);
		return slots.length > 0 ? slots : new EquipmentSlot[] {hit.part() == BodyPart.HEAD ? EquipmentSlot.HEAD : EquipmentSlot.CHEST};
	}
}
