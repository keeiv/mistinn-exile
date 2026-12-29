package life.shizune.mistinn.client.mixin;

import life.shizune.mistinn.client.anim.InHand;
import life.shizune.mistinn.client.bow.BowVolleyClient;
import life.shizune.mistinn.client.combat.ParryClient;
import life.shizune.mistinn.client.flow.FlowClient;
import life.shizune.mistinn.client.flow.FlowInput;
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
import life.shizune.mistinn.weapon.flow.FlowRules;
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

	/** A use meant for what is asked for, kept until what is held has been hung up. */
	@Unique
	private final EarlyPress mistinn$use = new EarlyPress();

	@Shadow
	private boolean startAttack() {
		throw new AssertionError();
	}

	@Shadow
	private void startUseItem() {
		throw new AssertionError();
	}

	@Inject(method = "handleKeybinds", at = @At("HEAD"))
	private void mistinn$useWhatComesNext(final CallbackInfo ci) {
		this.mistinn$use.tick(() -> {
			if (InHand.leaving()) {
				this.mistinn$use.press();
				return EarlyPress.Answer.LATER;
			}
			if (this.player != null && !this.player.isUsingItem()) {
				this.startUseItem();
			}
			return EarlyPress.Answer.SPENT;
		});
	}

	@Inject(method = "handleKeybinds", at = @At("HEAD"))
	private void mistinn$swingOutOfTheRoll(final CallbackInfo ci) {
		if (this.player != null) {
			FlowInput.read(this.player, this.options);
			BowVolleyClient.read(this.player, this.options);
		}
		this.mistinn$swing.tick(() -> {
			if (InHand.busy()) {
				// the blow is struck when the weapon is true, however long that takes
				this.mistinn$swing.press();
				return EarlyPress.Answer.LATER;
			}
			if (RollClient.busy() || FlowInput.swingWaits()) {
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
		if (self == null || this.gameMode == null || InHand.busy() || !ShieldHand.raised(self) || !(self.getMainHandItem().getItem() instanceof WeaponItem) || !this.options.keyUse.isDown()) {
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
		if (InHand.leaving()) {
			this.mistinn$use.press();
			ci.cancel();
		} else if (this.player != null && (ShieldHand.takesUse(this.player) || WeaponStyle.of(this.player.getMainHandItem()) != null) && ParryClient.guarding(this.player)) {
			ci.cancel();
		} else if (this.player != null && FlowInput.use(this.player)) {
			// among a long sword's blows the key is theirs, and nothing in front of the hunter or in the other hand has it
			ci.cancel();
		}
	}

	/** Reached only when no hand did anything with the key. */
	@Inject(method = "startUseItem", at = @At("TAIL"))
	private void mistinn$nothingUsed(final CallbackInfo ci) {
		if (this.player != null) {
			FlowInput.unused(this.player);
		}
	}

	/** A move of the long sword's has both hands, and what is not yet out cannot dig: a block looked at meanwhile is left alone. */
	@Inject(method = "continueAttack", at = @At("HEAD"), cancellable = true)
	private void mistinn$handsFull(final boolean down, final CallbackInfo ci) {
		if (this.gameMode != null && (FlowClient.moving() || InHand.busy() || this.player != null && BowVolleyClient.sample(this.player.getId()) != null)) {
			this.gameMode.stopDestroyBlock();
			ci.cancel();
		}
	}

	/** The swing goes out: with a long sword, moves may follow it. */
	@Inject(method = "startAttack", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;swing(Lnet/minecraft/world/InteractionHand;"
		+ "Lnet/minecraft/world/item/component/SwingAnimation;Z)Z"))
	private void mistinn$followed(final CallbackInfoReturnable<Boolean> cir) {
		if (this.player != null && FlowRules.wields(this.player) && (this.hitResult == null || this.hitResult.getType() != HitResult.Type.BLOCK)) {
			FlowInput.swung(this.player);
		}
	}

	@Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
	private void mistinn$payForSwing(final CallbackInfoReturnable<Boolean> cir) {
		LocalPlayer self = this.player;
		if (self != null && BowVolleyClient.press(self)) {
			cir.setReturnValue(false);
			return;
		}
		if (self != null && InHand.busy()) {
			this.mistinn$swing.press();
			cir.setReturnValue(false);
			return;
		}
		if (self != null && FlowRules.wields(self)) {
			if (!RollClient.busy() && FlowInput.attack(self)) {
				cir.setReturnValue(false);
				return;
			}
			if (FlowInput.swingWaits()) {
				this.mistinn$swing.press();
				cir.setReturnValue(false);
				return;
			}
		}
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
