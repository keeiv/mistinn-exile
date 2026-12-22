package life.shizune.mistinn.medical;

import life.shizune.mistinn.body.LostLimbs;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * 處置道具: an item that is used over a few seconds rather than at once. Using it starts a
 * channel on the server ({@link TreatmentService}). Holding the button repeats the click, so a
 * click while the channel runs changes nothing; switching to another slot calls it off. Only
 * the server decides whether it starts and what it does when it ends.
 */
public abstract class TreatmentItem extends Item {
	protected TreatmentItem(final Properties properties) {
		super(properties);
	}

	/** Which animation and slowdown the use has. */
	public abstract Treatment treatment(ServerPlayer player, ItemStack stack);

	/** Why it cannot be used now, as a translation key; null when it can. */
	public abstract @Nullable String refusal(ServerPlayer player, ItemStack stack);

	/** How long the use takes, in ticks. */
	public abstract int ticks(ServerPlayer player, ItemStack stack);

	/** The use has run its full time: apply it and spend the item. */
	public abstract void finish(ServerPlayer player, ItemStack stack, InteractionHand hand);

	/** The thing being worked on is still there (checked every tick). */
	public boolean stillValid(final ServerPlayer player, final ItemStack stack) {
		return true;
	}

	/** What the channel works on, remembered at the start (the worn piece for a repair). */
	public ItemStack target(final ServerPlayer player) {
		return ItemStack.EMPTY;
	}

	/** Whether a teammate has a use for it; whether they may be treated with it at all is up to the item too. */
	public boolean helps(final ServerPlayer patient, final ItemStack stack) {
		return this.refusal(patient, stack) == null;
	}

	/** On a teammate who needs it, it is theirs; the client passes, so the click goes on to {@link #use} and changes nothing there. */
	@Override
	public InteractionResult interactLivingEntity(final ItemStack stack, final Player player, final LivingEntity target, final InteractionHand hand) {
		if (player instanceof ServerPlayer hunter && target instanceof ServerPlayer patient && !TreatmentService.active(hunter) && !Tending.settling(hunter)
			&& !LostLimbs.refuses(hunter, hand) && Tending.wanted(hunter, patient, stack, this)) {
			TreatmentService.start(hunter, patient, hand, stack, this);
			return InteractionResult.CONSUME;
		}
		return InteractionResult.PASS;
	}

	@Override
	public InteractionResult use(final Level level, final Player player, final InteractionHand hand) {
		if (player instanceof ServerPlayer serverPlayer) {
			if (TreatmentService.active(serverPlayer) || Tending.settling(serverPlayer)) {
				return InteractionResult.CONSUME;
			}
			ItemStack stack = player.getItemInHand(hand);
			if (!TreatmentService.applies(serverPlayer)) {
				return InteractionResult.PASS;
			}
			String refusal = this.refusal(serverPlayer, stack);
			if (refusal != null) {
				serverPlayer.sendSystemMessage(Component.translatable(refusal), true);
				return InteractionResult.FAIL;
			}
			TreatmentService.start(serverPlayer, hand, stack, this);
		}
		// no swing: the channel's own animation shows the use
		return InteractionResult.CONSUME;
	}
}
