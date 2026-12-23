package life.shizune.mistinn.client.combat;

import life.shizune.mistinn.weapon.HeavyNumbers;
import life.shizune.mistinn.weapon.HeavyService;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * 輕點: one of the mod's weapons draws back for as long as the use key is held, so what is in the other hand never had the
 * key. Let go of before there is a blow in it, the press was meant for the other hand: a torch is set, a pearl thrown. Only
 * what is done at once; a meal or a bow is held, as the weapon is.
 */
public final class OffHandTap {
	private static boolean tapped;

	private OffHandTap() {
	}

	public static void init() {
		// not from within the letting go itself: the hand is still taken there
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			if (tapped) {
				tapped = false;
				use(mc);
			}
		});
	}

	/** The hunter let go of the weapon after {@code held} ticks. */
	public static void released(final Player player, final int held) {
		WeaponStyle style = WeaponStyle.of(player.getMainHandItem());
		// a key let go because a screen came up was not a tap
		tapped = style != null && HeavyNumbers.charge(player, style, held) < HeavyService.MIN_CHARGE && Minecraft.getInstance().gui.screen() == null;
	}

	private static boolean ready(final ItemStack stack, final Player player) {
		return !stack.isEmpty() && stack.getUseDuration(player) == 0;
	}

	/** The game's own use of a hand, for this one alone. */
	private static void use(final Minecraft mc) {
		LocalPlayer player = mc.player;
		if (player == null || mc.gameMode == null || mc.level == null || player.isUsingItem() || player.isHandsBusy()) {
			return;
		}
		ItemStack stack = player.getOffhandItem();
		if (!ready(stack, player) || !stack.isItemEnabled(mc.level.enabledFeatures())) {
			return;
		}
		int before = stack.getCount();
		InteractionResult result = InteractionResult.PASS;
		if (mc.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
			result = mc.gameMode.useItemOn(player, InteractionHand.OFF_HAND, hit);
		}
		boolean onBlock = result instanceof InteractionResult.Success;
		if (result instanceof InteractionResult.Fail) {
			return;
		}
		if (!onBlock) {
			result = mc.gameMode.useItem(player, InteractionHand.OFF_HAND);
		}
		if (result instanceof InteractionResult.Success done) {
			if (done.swingSource() == InteractionResult.SwingSource.PREDICTED) {
				player.swing(InteractionHand.OFF_HAND, stack.getInteractAnimation(), false);
			}
			if (!onBlock || stack.getCount() != before || player.hasInfiniteMaterials()) {
				player.itemUsed(InteractionHand.OFF_HAND);
			}
		}
	}
}
