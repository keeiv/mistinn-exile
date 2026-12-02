package life.shizune.mistinn.mixin;

import java.util.Optional;
import life.shizune.mistinn.edition.Edition;
import life.shizune.mistinn.edition.Exclusives;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.CrafterBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A crafter has no hunter at it, so it makes what the world's edition makes ({@link Exclusives}): one in a gilded world
 * cannot turn out the frostsilver edition's gear, nor the other way round.
 */
@Mixin(CrafterBlock.class)
public abstract class EditionCrafterMixin {
	@Inject(method = "getPotentialResults", at = @At("RETURN"), cancellable = true)
	private static void mistinn$edition(final ServerLevel level, final CraftingInput input,
		final CallbackInfoReturnable<Optional<RecipeHolder<CraftingRecipe>>> cir) {
		Edition edition = Edition.of(level);
		cir.setReturnValue(cir.getReturnValue().filter(recipe -> Exclusives.allows(edition, recipe.id())));
	}
}
