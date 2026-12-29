package life.shizune.mistinn.awakening;

import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.duel.DuelService;
import life.shizune.mistinn.forge.Liberation;
import life.shizune.mistinn.hunt.GreatBeast;
import life.shizune.mistinn.registry.MistinnComponents;
import life.shizune.mistinn.weapon.WeaponStyle;
import life.shizune.mistinn.weapon.bow.HuntingBowItem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * 武器覺醒: a liberated weapon is awakened a step at a time, and at each step one {@link Trait} of three is chosen for it.
 * A trait changes how the weapon is fought with against the great beasts and nothing else: whoever asks whether one
 * works asks {@link #works}, and none does in a duel.
 */
public final class Awakening {
	/** How near a great beast makes it a hunt, for the traits that want no blow to begin. */
	public static final double HUNTING = 32.0;

	private Awakening() {
	}

	/** What this weapon has been awakened to, a trait to a step from the first. */
	public static List<Trait> traits(final ItemStack stack) {
		return stack.getOrDefault(MistinnComponents.AWAKENING, List.of());
	}

	/** Whether this can be awakened: a liberated weapon with a heavy blow of its own, not a tool, or a liberated hunting bow. */
	public static boolean takes(final ItemStack stack) {
		return HuntingBowItem.liberated(stack) || Liberation.weapon(stack) && WeaponStyle.of(stack) != null;
	}

	/** Puts this trait on the weapon in place of whatever its step had; false if the steps before it are not awakened. */
	public static boolean choose(final ItemStack stack, final Trait trait) {
		List<Trait> traits = new ArrayList<>(traits(stack));
		if (!takes(stack) || traits.size() < trait.step - 1) {
			return false;
		}
		if (traits.size() >= trait.step) {
			traits.set(trait.step - 1, trait);
		} else {
			traits.add(trait);
		}
		stack.set(MistinnComponents.AWAKENING, List.copyOf(traits));
		return true;
	}

	/** Whether the weapon in this hunter's hand has the trait and it does anything where they are. */
	public static boolean works(final Player hunter, final Trait trait) {
		ItemStack weapon = hunter.getMainHandItem();
		return traits(weapon).contains(trait) && takes(weapon) && !DuelService.practice(hunter.level());
	}

	/** Whether a great beast is near enough for this to be a hunt. */
	public static boolean hunting(final Player hunter) {
		return !hunter.level().getEntitiesOfClass(GreatBeast.class, hunter.getBoundingBox().inflate(HUNTING), GreatBeast::isAlive).isEmpty();
	}
}
