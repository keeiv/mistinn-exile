package life.shizune.mistinn.path;

import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.registry.MistinnSounds;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * What is seen and heard of 3412 tending themselves: the thing itself in the free hand from the moment it is taken
 * from the belt until it has done its work, and the sounds a hunter's own hands make with it, closer together. The
 * weapon never leaves the other hand.
 */
public final class ApostleKit {
	/** Ticks into a treatment at which the thing is in the hand. */
	public static final int OUT = 4;

	private ApostleKit() {
	}

	/** What the free hand holds for this move, null for none. */
	public static @Nullable Item held(final ApostleMove move) {
		return switch (move) {
			case PILLS -> MistinnItems.PAINKILLERS;
			case INJECT -> MistinnItems.POTENT_INJECTOR;
			case STRAP -> MistinnItems.TOURNIQUET;
			case SURGERY -> MistinnItems.SURGERY_KIT;
			default -> null;
		};
	}

	/** One tick of a move: the free hand filled and emptied, and what is heard. */
	static void tick(final RustApostle self, final ApostleMove move, final int tick) {
		// a flashbang is in the hand from the belt to the throw
		Item item = move == ApostleMove.FLASH ? MistinnItems.FLASHBANG : held(move);
		boolean holding = item != null && tick >= OUT && tick < (move == ApostleMove.FLASH ? ApostleEyes.THROWN : move.treated() + 2);
		self.eyes.run(move, tick);
		ItemStack inHand = self.getItemBySlot(EquipmentSlot.OFFHAND);
		if (holding && !inHand.is(item)) {
			self.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(item));
			self.setDropChance(EquipmentSlot.OFFHAND, 0.0F);
		} else if (!holding && !inHand.isEmpty()) {
			self.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
		}
		SoundEvent sound = heard(move, tick);
		if (sound != null) {
			float pitch = move.floors() ? 0.6F : move == ApostleMove.TREAT_BROKEN ? 0.7F : 1.0F + self.getRandom().nextFloat() * 0.06F;
			self.level().playSound(null, self.getX(), self.getY(), self.getZ(), sound, SoundSource.HOSTILE, 0.8F, pitch);
		}
	}

	/** The body going over under them: heard where the hunter lies. */
	static void brought(final RustApostle self, final net.minecraft.world.entity.Entity down) {
		self.level().playSound(null, down.getX(), down.getY(), down.getZ(), SoundEvents.PLAYER_ATTACK_KNOCKBACK, SoundSource.HOSTILE, 1.0F, 0.7F);
		self.level().playSound(null, down.getX(), down.getY(), down.getZ(), SoundEvents.PLAYER_BIG_FALL, SoundSource.HOSTILE, 1.0F, 0.8F);
	}

	public static @Nullable SoundEvent heard(final ApostleMove move, final int tick) {
		return switch (move) {
			case PILLS -> switch (tick) {
				case 4 -> MistinnSounds.PILLS_CAP;
				case 8 -> MistinnSounds.PILLS_RATTLE;
				case 12 -> MistinnSounds.PILLS_SWALLOW;
				case 18 -> MistinnSounds.PILLS_FINISH;
				default -> null;
			};
			case INJECT -> switch (tick) {
				case 6 -> MistinnSounds.INJECT_CAP;
				case 12 -> MistinnSounds.INJECT_STAB;
				case 16 -> MistinnSounds.INJECT_PUSH;
				case 26 -> MistinnSounds.INJECT_OUT;
				default -> null;
			};
			case STRAP -> tick == 11 || tick == 20 ? MistinnSounds.REPAIR_STRAP : null;
			case SURGERY -> switch (tick) {
				case 10 -> MistinnSounds.SURGERY_OPEN;
				case 18 -> MistinnSounds.SURGERY_CUT;
				case 26 -> MistinnSounds.SURGERY_CLINK;
				case 34, 50 -> MistinnSounds.SURGERY_STITCH;
				case 42 -> MistinnSounds.SURGERY_TEAR;
				case 56 -> MistinnSounds.SURGERY_FINISH;
				default -> null;
			};
			// the pin, and the fuse: the same hiss the walking dead give a hunter to look away by
			case FLASH -> tick == 8 ? SoundEvents.TRIPWIRE_CLICK_ON : tick == 10 ? SoundEvents.TNT_PRIMED : null;
			// the thing they held, on the ground
			case TREAT_BROKEN -> tick == 1 ? MistinnSounds.PILLS_RATTLE : null;
			// cloth and weight, no blade
			case BARGE, POUNCE -> tick == move.impulses.getFirst().tick() ? SoundEvents.PLAYER_ATTACK_NODAMAGE : null;
			default -> null;
		};
	}
}
