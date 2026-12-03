package life.shizune.mistinn.client.mixin;

import life.shizune.mistinn.client.look.ContainerInk;
import net.minecraft.client.gui.screens.inventory.EnchantmentScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * The enchanting table writes its runes in dark brown and its costs in bright green, both meant for the base game's
 * pale stone panel. On the station's ink panel the runes take a dimmed salt (the base game still halves it for an
 * option out of reach) and the costs take the experience level's verdigris, since they are paid in levels.
 */
@Mixin(EnchantmentScreen.class)
public abstract class EnchantmentCostLookMixin {
	@ModifyConstant(method = "extractBackground", constant = @Constant(intValue = 0xFF685E4A))
	private int mistinn$runeInk(final int colour) {
		return ContainerInk.RUNE;
	}

	@ModifyConstant(method = "extractBackground", constant = @Constant(intValue = 0xFF80FF20))
	private int mistinn$costInk(final int colour) {
		return ContainerInk.COST;
	}

	@ModifyConstant(method = "extractBackground", constant = @Constant(intValue = 0xFF407F10))
	private int mistinn$shortCostInk(final int colour) {
		return ContainerInk.COST_SHORT;
	}
}
