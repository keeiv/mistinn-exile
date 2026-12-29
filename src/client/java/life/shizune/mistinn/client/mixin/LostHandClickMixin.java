package life.shizune.mistinn.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import life.shizune.mistinn.body.LostLimbs;
import life.shizune.mistinn.client.anim.InHand;
import life.shizune.mistinn.client.anim.SpentUse;
import life.shizune.mistinn.client.bow.BowStringClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** What a hunter's missing hand cannot do to a block does not keep the hand that is left from trying. */
@Mixin(Minecraft.class)
public abstract class LostHandClickMixin {
	@WrapOperation(method = "startUseItem", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;useItemOn(Lnet/minecraft/client/player/LocalPlayer;Lnet/minecraft/world/InteractionHand;"
			+ "Lnet/minecraft/world/phys/BlockHitResult;)Lnet/minecraft/world/InteractionResult;"))
	private InteractionResult mistinn$otherHand(final MultiPlayerGameMode mode, final LocalPlayer player, final InteractionHand hand,
		final BlockHitResult hit, final Operation<InteractionResult> use) {
		if (hand == InteractionHand.OFF_HAND && SpentUse.held()) {
			return InteractionResult.PASS;
		}
		InteractionResult result = use.call(mode, player, hand, hit);
		return result == InteractionResult.FAIL && LostLimbs.refuses(player, hand) ? InteractionResult.PASS : result;
	}

	/** Nor does a key still held from a broken-off charge turn to the off hand, nor one meant for a weapon that is not out yet. */
	@WrapOperation(method = "startUseItem", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;useItem(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;)"
			+ "Lnet/minecraft/world/InteractionResult;"))
	private InteractionResult mistinn$spentPress(final MultiPlayerGameMode mode, final Player player, final InteractionHand hand,
		final Operation<InteractionResult> use) {
		return hand == InteractionHand.OFF_HAND && SpentUse.held() || BowStringClient.slack() || InHand.keepsUse(player) ? InteractionResult.PASS : use.call(mode, player, hand);
	}
}
