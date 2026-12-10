package life.shizune.mistinn.mixin;

import com.mojang.logging.LogUtils;
import it.unimi.dsi.fastutil.objects.Reference2IntOpenHashMap;
import java.util.List;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A furnace that remembered a recipe which is no cooking recipe (a data pack's, or one set by command) threw when it paid
 * out its experience, and breaking it or taking from it disconnected the player (MC-313398). Such entries are let go
 * first, with a line in the log; the furnace's real recipes still pay out.
 */
@Mixin(AbstractFurnaceBlockEntity.class)
public abstract class FurnaceRecipesMixin {
	@Unique
	private static final Logger MISTINN_LOGGER = LogUtils.getLogger();

	@Shadow
	@Final
	private Reference2IntOpenHashMap<ResourceKey<Recipe<?>>> recipesUsed;

	@Inject(method = "getRecipesToAwardAndPopExperience", at = @At("HEAD"))
	private void mistinn$dropStrangers(final ServerLevel level, final Vec3 position, final CallbackInfoReturnable<List<RecipeHolder<?>>> cir) {
		this.recipesUsed.keySet().removeIf(key -> {
			boolean stranger = level.recipeAccess().byKey(key).map(recipe -> !(recipe.value() instanceof AbstractCookingRecipe)).orElse(false);
			if (stranger) {
				MISTINN_LOGGER.warn("A furnace remembered {}, which is no cooking recipe; it is let go without experience", key.identifier());
			}
			return stranger;
		});
	}
}
