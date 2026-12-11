package life.shizune.mistinn.mixin;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The main-hand item a player's tick last saw, by which it tells a swap that resets the attack charge. */
@Mixin(Player.class)
public interface PlayerHeldAccessor {
	@Accessor("lastItemInMainHand")
	ItemStack mistinn$lastItemInMainHand();

	@Accessor("lastItemInMainHand")
	void mistinn$setLastItemInMainHand(ItemStack stack);
}
