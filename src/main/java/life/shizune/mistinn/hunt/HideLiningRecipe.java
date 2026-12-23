package life.shizune.mistinn.hunt;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import life.shizune.mistinn.Mistinn;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleSmithingRecipe;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.item.crafting.display.SmithingRecipeDisplay;
import net.minecraft.world.level.Level;

/**
 * Lining a piece of armour with a hide at the smithing table ({@link HideLining}): the armour and the hide, no template. The
 * piece comes out as it went in, wear, trim and all, and a hide of another kind takes the place of the one before.
 */
public final class HideLiningRecipe extends SimpleSmithingRecipe {
	public static final MapCodec<HideLiningRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
		Recipe.CommonInfo.MAP_CODEC.forGetter(recipe -> recipe.commonInfo),
		Ingredient.CODEC.fieldOf("base").forGetter(HideLiningRecipe::baseIngredient),
		Ingredient.CODEC.fieldOf("addition").forGetter(recipe -> recipe.addition)
	).apply(i, HideLiningRecipe::new));
	public static final StreamCodec<RegistryFriendlyByteBuf, HideLiningRecipe> STREAM_CODEC = StreamCodec.composite(
		Recipe.CommonInfo.STREAM_CODEC, recipe -> recipe.commonInfo,
		Ingredient.CONTENTS_STREAM_CODEC, HideLiningRecipe::baseIngredient,
		Ingredient.CONTENTS_STREAM_CODEC, recipe -> recipe.addition,
		HideLiningRecipe::new);
	public static final RecipeSerializer<HideLiningRecipe> SERIALIZER = Registry.register(BuiltInRegistries.RECIPE_SERIALIZER,
		Mistinn.id("smithing_lining"), new RecipeSerializer<>(CODEC, STREAM_CODEC));

	private final Ingredient base;
	private final Ingredient addition;

	public HideLiningRecipe(final Recipe.CommonInfo info, final Ingredient base, final Ingredient addition) {
		super(info);
		this.base = base;
		this.addition = addition;
	}

	/** Not for a piece lined with that very hide already: it would only eat the hide. */
	@Override
	public boolean matches(final SmithingRecipeInput input, final Level level) {
		return super.matches(input, level) && !HideLining.guards(input.addition().getItem()).isEmpty()
			&& HideLining.of(input.base()) != input.addition().getItem();
	}

	@Override
	public ItemStack assemble(final SmithingRecipeInput input) {
		return HideLining.line(input.base(), input.addition());
	}

	@Override
	public Optional<Ingredient> templateIngredient() {
		return Optional.empty();
	}

	@Override
	public Ingredient baseIngredient() {
		return this.base;
	}

	@Override
	public Optional<Ingredient> additionIngredient() {
		return Optional.of(this.addition);
	}

	@Override
	public RecipeSerializer<HideLiningRecipe> getSerializer() {
		return SERIALIZER;
	}

	/** For the notice that it can be done: the armour comes out as the armour that went in. */
	@Override
	public List<RecipeDisplay> display() {
		SlotDisplay armour = this.base.display();
		return List.of(new SmithingRecipeDisplay(SlotDisplay.Empty.INSTANCE, armour, this.addition.display(), armour,
			new SlotDisplay.ItemSlotDisplay(Items.SMITHING_TABLE)));
	}

	@Override
	protected PlacementInfo createPlacementInfo() {
		return PlacementInfo.create(List.of(this.base, this.addition));
	}

	static void init() {
		// loading the class registers the serializer
	}
}
