package life.shizune.mistinn.weapon;

import life.shizune.mistinn.body.LostLimbs;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * 盾在副手: whose the use key is when a shield is carried beside one of the mod's weapons. The shield's, as it is beside a
 * sword; from behind the raised shield the attack key puts it down and begins a heavy blow, let go with the use key as ever.
 * Judged only by what the hunter holds and has in use, which their own game and the server see alike: never by whether a
 * heavy blow would be refused, or one side could raise the shield while the other draws the weapon back.
 */
public final class ShieldHand {
	private ShieldHand() {
	}

	/**
	 * Whether the use key is the shield's: the weapon leaves a hand for one (a long sword's scabbard has it), one is in the off hand,
	 * there is an arm to raise it, and it is not up yet.
	 */
	public static boolean takesUse(final Player player) {
		return WeaponStyle.of(player.getMainHandItem()) != WeaponStyle.DRAW
			&& player.getOffhandItem().has(DataComponents.BLOCKS_ATTACKS) && !LostLimbs.refuses(player, InteractionHand.OFF_HAND) && !raised(player);
	}

	/** Whether the shield in the off hand is up, or on its way there. */
	public static boolean raised(final LivingEntity entity) {
		return entity.isUsingItem() && entity.getUsedItemHand() == InteractionHand.OFF_HAND && entity.getUseItem().has(DataComponents.BLOCKS_ATTACKS);
	}
}
