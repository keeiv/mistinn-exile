package life.shizune.mistinn.client.mixin;

import life.shizune.mistinn.client.combat.ParryClient;
import life.shizune.mistinn.client.hunt.HuntClient;
import life.shizune.mistinn.client.move.EarlyPress;
import life.shizune.mistinn.client.move.RollClient;
import life.shizune.mistinn.stamina.RollService;
import life.shizune.mistinn.stamina.StaminaService;
import life.shizune.mistinn.weapon.HeavyNumbers;
import life.shizune.mistinn.weapon.HeavyService;
import life.shizune.mistinn.weapon.ShieldHand;
import life.shizune.mistinn.weapon.WeaponItem;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.HitResult;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Every swing (hit or miss) is paid for with stamina; with none left, or mid-roll, the hunter
 * cannot swing. Digging at a block is not a swing. Behind a raised shield the attack key begins a heavy blow.
 */
@Mixin(Minecraft.class)
public abstract class StaminaInputMixin {
	@Shadow
	protected int missTime;

	@Shadow
	public @Nullable LocalPlayer player;

	@Shadow
	public @Nullable HitResult hitResult;

	@Shadow
	public @Nullable MultiPlayerGameMode gameMode;

	@Shadow
	@Final
	public Options options;

	/** A swing pressed as a roll ends, kept until it has. */
	@Unique
	private final EarlyPress mistinn$swing = new EarlyPress();

	@Shadow
	private boolean startAttack() {
		throw new AssertionError();
	}

	@Inject(method = "handleKeybinds", at = @At("HEAD"))
	private void mistinn$swingOutOfTheRoll(final CallbackInfo ci) {
		this.mistinn$swing.tick(() -> {
			if (RollClient.busy()) {
				return EarlyPress.Answer.LATER;
			}
			// a blow, not a block dug by mistake
			if (this.hitResult == null || this.hitResult.getType() != HitResult.Type.BLOCK) {
				this.startAttack();
			}
			return EarlyPress.Answer.SPENT;
		});
	}

	/** The attack key does nothing behind a raised shield in the game itself: here it puts the shield down for a heavy blow. */
	@Inject(method = "handleKeybinds", at = @At("HEAD"))
	private void mistinn$fromBehindTheShield(final CallbackInfo ci) {
		LocalPlayer self = this.player;
		if (self == null || this.gameMode == null || !ShieldHand.raised(self) || !(self.getMainHandItem().getItem() instanceof WeaponItem) || !this.options.keyUse.isDown()) {
			return;
		}
		boolean pressed = false;
		while (this.options.keyAttack.consumeClick()) {
			pressed = true;
		}
		if (!pressed) {
			return;
		}
		HeavyService.Refusal refusal = HeavyNumbers.refusal(self, self.getMainHandItem());
		// not now: the server is not asked either, or it could draw the weapon back behind a shield still up here
		if (refusal != HeavyService.Refusal.BUSY && refusal != HeavyService.Refusal.NO_STAMINA) {
			this.gameMode.useItem(self, InteractionHand.MAIN_HAND);
		}
	}

	/** Both hands are on the weapon while it guards; the shield, its key still held, comes up again after. */
	@Inject(method = "startUseItem", at = @At("HEAD"), cancellable = true)
	private void mistinn$afterTheGuard(final CallbackInfo ci) {
		if (this.player != null && (ShieldHand.takesUse(this.player) || WeaponStyle.of(this.player.getMainHandItem()) != null) && ParryClient.guarding(this.player)) {
			ci.cancel();
		}
	}

	@Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
	private void mistinn$payForSwing(final CallbackInfoReturnable<Boolean> cir) {
		LocalPlayer self = this.player;
		if (self == null || !StaminaService.applies(self)) {
			return;
		}
		if (HuntClient.paid(self)) {
			return;
		}
		if (RollClient.busy()) {
			this.mistinn$swing.press();
			cir.setReturnValue(false);
			return;
		}
		if (this.hitResult != null && this.hitResult.getType() == HitResult.Type.BLOCK) {
			return;
		}
		if (StaminaService.get(self) <= 0.0F) {
			cir.setReturnValue(false);
			return;
		}
		if (this.missTime > 0 || self.isHandsBusy() || self.cannotAttackWithItem(self.getMainHandItem(), 0)) {
			// the game itself is about to refuse this one: nothing is swung, nothing is paid
			return;
		}
		ClientPlayNetworking.send(new RollService.SwingPayload());
	}
}
