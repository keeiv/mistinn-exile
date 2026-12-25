package life.shizune.mistinn.weapon;

import life.shizune.mistinn.weapon.flow.FlowMove;
import life.shizune.mistinn.weapon.flow.FlowRules;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.level.Level;

/**
 * One of the mod's weapons. The attack key swings it; holding the use key charges a heavy blow
 * ({@link HeavyService}) that lands when the key is let go. With a shield in the other hand the use key raises that first
 * ({@link ShieldHand}).
 */
public class WeaponItem extends Item {
	/** Long enough that a charge is only ever ended by letting go. */
	private static final int HOLD = 72000;

	public WeaponItem(final Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(final Level level, final Player player, final InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (hand == InteractionHand.MAIN_HAND && WeaponStyle.of(stack) == WeaponStyle.DRAW) {
			if (!FlowRules.able(player, FlowMove.FALTER)) {
				return InteractionResult.PASS;
			}
			// a long sword charges nothing: the key is a cut's, unless the hunter's own game finds work for the off hand
			return level.isClientSide() && !drawnOnClient.test(player) ? InteractionResult.PASS : InteractionResult.CONSUME;
		}
		if (hand != InteractionHand.MAIN_HAND || ShieldHand.takesUse(player)) {
			return InteractionResult.PASS;
		}
		HeavyService.Refusal refusal = HeavyNumbers.refusal(player, stack);
		if (refusal != HeavyService.Refusal.NONE) {
			if (player instanceof ServerPlayer hunter) {
				refuse(hunter, stack, refusal);
			}
			// a pass, so whatever is in the other hand still gets the use key
			return InteractionResult.PASS;
		}
		if (player instanceof ServerPlayer hunter) {
			life.shizune.mistinn.body.Hands.take(hunter);
			life.shizune.mistinn.awakening.TraitSteps.charging(hunter);
		}
		if (ShieldHand.raised(player)) {
			player.stopUsingItem();
		}
		player.startUsingItem(hand);
		return InteractionResult.CONSUME;
	}

	private static void refuse(final ServerPlayer hunter, final ItemStack stack, final HeavyService.Refusal refusal) {
		if (refusal == HeavyService.Refusal.UNFIT) {
			SpecialWeapon special = SpecialWeapon.of(stack);
			SpecialWeapon.Requirement lacking = special == null ? null : special.lacking(hunter);
			if (lacking != null) {
				hunter.sendSystemMessage(Component.translatable("message.mistinn.unfit", lacking.describe()), true);
			}
		} else if (refusal == HeavyService.Refusal.NO_ARMS) {
			hunter.sendSystemMessage(Component.translatable("message.mistinn.no_arms"), true);
		}
	}

	/** A long sword found in a scabbard hands it over to whoever takes it up. */
	@Override
	public void inventoryTick(final ItemStack stack, final ServerLevel level, final net.minecraft.world.entity.Entity owner,
		final net.minecraft.world.entity.@org.jspecify.annotations.Nullable EquipmentSlot slot) {
		if (owner instanceof ServerPlayer hunter) {
			life.shizune.mistinn.weapon.flow.Scabbards.unpack(hunter, stack);
		}
	}

	@Override
	public void onUseTick(final Level level, final LivingEntity entity, final ItemStack stack, final int remaining) {
		WeaponStyle style = WeaponStyle.of(stack);
		if (style == null || !(entity instanceof ServerPlayer player) || !(level instanceof ServerLevel)) {
			return;
		}
		int held = this.getUseDuration(stack, entity) - remaining;
		if (held == HeavyNumbers.fullAt(player, style)) {
			level.playSound(null, player.getX(), player.getEyeY(), player.getZ(),
				life.shizune.mistinn.registry.MistinnSounds.CHARGE_FULL, SoundSource.PLAYERS, 1.0F, 1.0F);
		}
	}

	@Override
	public boolean releaseUsing(final ItemStack stack, final Level level, final LivingEntity entity, final int remaining) {
		int held = this.getUseDuration(stack, entity) - remaining;
		if (entity instanceof ServerPlayer player) {
			return HeavyService.release(player, stack, held);
		}
		if (level.isClientSide() && entity instanceof Player player) {
			releasedOnClient.accept(player, held);
		}
		return false;
	}

	/** The use key with a long sword in hand, on the client: the first of its spirit cuts, or false where the key is the off hand's. */
	public static java.util.function.Predicate<Player> drawnOnClient = player -> true;

	/** The client starts its own blow at once instead of waiting for the server's word. */
	public static java.util.function.BiConsumer<Player, Integer> releasedOnClient = (player, held) -> {
	};

	@Override
	public int getUseDuration(final ItemStack stack, final LivingEntity entity) {
		return HOLD;
	}

	@Override
	public ItemUseAnimation getUseAnimation(final ItemStack stack) {
		return ItemUseAnimation.NONE;
	}
}
