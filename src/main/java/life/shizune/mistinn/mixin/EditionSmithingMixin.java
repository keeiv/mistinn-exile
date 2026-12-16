package life.shizune.mistinn.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import java.util.Optional;
import life.shizune.mistinn.edition.Exclusives;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.ItemCombinerMenu;
import net.minecraft.world.inventory.ItemCombinerMenuSlotDefinition;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SmithingRecipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The smithing table finds nothing in a recipe only the other edition can make ({@link Exclusives}): a gilded hunter
 * laying high-carbon silver on netherite sees no result, and a frostsilver one laying high-carbon gold the same.
 */
@Mixin(SmithingMenu.class)
public abstract class EditionSmithingMixin extends ItemCombinerMenu {
	private static final String FIND = "Lnet/minecraft/world/item/crafting/RecipeManager;getRecipeFor(Lnet/minecraft/world/item/crafting/RecipeType;"
		+ "Lnet/minecraft/world/item/crafting/RecipeInput;Lnet/minecraft/world/level/Level;)Ljava/util/Optional;";

	protected EditionSmithingMixin(final MenuType<?> type, final int id, final Inventory inventory, final ContainerLevelAccess access,
		final ItemCombinerMenuSlotDefinition slots) {
		super(type, id, inventory, access, slots);
	}

	@ModifyExpressionValue(method = "createResult", at = @At(value = "INVOKE", target = FIND))
	private Optional<RecipeHolder<SmithingRecipe>> mistinn$edition(final Optional<RecipeHolder<SmithingRecipe>> found) {
		return found.filter(recipe -> Exclusives.canMake(this.player, recipe));
	}
}
