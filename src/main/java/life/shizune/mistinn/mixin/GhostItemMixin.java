package life.shizune.mistinn.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import java.util.OptionalInt;
import java.util.function.IntConsumer;
import life.shizune.mistinn.fix.VanillaFixes;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * A drop told the inventory's sync that the client already knew the held slot's new contents, on the grounds that the
 * client had taken the item out itself (MC-240720). When the hands were swapped in the same tick, the client had taken
 * it from the stack that was there before the swap, so the server's word was wrong: the slot the swap changed was
 * never sent, and the client kept a stack the server no longer had. The drop now leaves the slot to the usual sync,
 * which sends what the server holds; when the client guessed right, that is one slot sent again unchanged.
 * Switched by {@link VanillaFixes#GHOST_ITEM}.
 */
@Mixin(ServerPlayer.class)
public abstract class GhostItemMixin {
	@WrapWithCondition(method = "drop(Z)V", at = @At(value = "INVOKE", target = "Ljava/util/OptionalInt;ifPresent(Ljava/util/function/IntConsumer;)V"))
	private boolean mistinn$leaveTheSlotToTheSync(final OptionalInt slot, final IntConsumer markKnown) {
		return !VanillaFixes.on(VanillaFixes.GHOST_ITEM);
	}
}
