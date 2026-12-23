package life.shizune.mistinn.mixin;

import life.shizune.mistinn.grid.Carried;
import life.shizune.mistinn.grid.GridRules;
import life.shizune.mistinn.grid.GridService;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.MerchantContainer;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.Merchant;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A trade picked from the list is paid out of the packs too, and what lay there for the last one goes back into them. */
@Mixin(MerchantMenu.class)
public abstract class TradeFromPacksMixin {
	@Shadow
	@Final
	private Merchant trader;

	@Shadow
	@Final
	private MerchantContainer tradeContainer;

	@Inject(method = "tryMoveItems", at = @At("HEAD"))
	private void mistinn$putBack(final int newTradeIndex, final CallbackInfo ci) {
		if (this.mistinn$hunter() instanceof ServerPlayer hunter) {
			for (int slot = 0; slot < 2; slot++) {
				ItemStack paid = this.tradeContainer.getItem(slot).copy();
				if (!paid.isEmpty() && GridService.store(hunter, paid)) {
					this.tradeContainer.setItem(slot, paid);
				}
			}
		}
	}

	/** The screen has already moved the old payment where it would go without the packs: it is told where things really lie. */
	@Inject(method = "tryMoveItems", at = @At("RETURN"))
	private void mistinn$tell(final int newTradeIndex, final CallbackInfo ci) {
		if (this.mistinn$hunter() instanceof ServerPlayer hunter) {
			hunter.containerMenu.sendAllDataToRemote();
		}
	}

	@Inject(method = "moveFromInventoryToPaymentSlot", at = @At("TAIL"))
	private void mistinn$pay(final int paymentSlot, final ItemCost cost, final CallbackInfo ci) {
		if (this.mistinn$hunter() instanceof ServerPlayer hunter) {
			ItemStack there = this.tradeContainer.getItem(paymentSlot);
			ItemStack more = Carried.takeLike(hunter, there, cost::test);
			if (!more.isEmpty()) {
				this.tradeContainer.setItem(paymentSlot, more.copyWithCount(there.getCount() + more.getCount()));
			}
		}
	}

	@Unique
	private @Nullable ServerPlayer mistinn$hunter() {
		return this.trader.getTradingPlayer() instanceof ServerPlayer hunter && GridRules.usesGrid(hunter) ? hunter : null;
	}
}
