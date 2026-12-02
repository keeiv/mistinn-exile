package life.shizune.mistinn.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.Optional;
import life.shizune.mistinn.edition.Exclusives;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * A crafting grid (the table's, or the hunter's own two by two) finds nothing in a recipe only the other edition can
 * make ({@link Exclusives}): the hunter laying it out sees no result.
 */
@Mixin(CraftingMenu.class)
public abstract class EditionCraftingMixin {
	private static final String FIND = "Lnet/minecraft/world/item/crafting/RecipeManager;getRecipeFor(Lnet/minecraft/world/item/crafting/RecipeType;"
		+ "Lnet/minecraft/world/item/crafting/RecipeInput;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/crafting/RecipeHolder;)"
		+ "Ljava/util/Optional;";

	@ModifyExpressionValue(method = "slotChangedCraftingGrid", at = @At(value = "INVOKE", target = FIND))
	private static Optional<RecipeHolder<CraftingRecipe>> mistinn$edition(final Optional<RecipeHolder<CraftingRecipe>> found, @Local(argsOnly = true) final Player player) {
		return found.filter(recipe -> Exclusives.canMake(player, recipe));
	}
}
