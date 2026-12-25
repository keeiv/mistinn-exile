package life.shizune.mistinn.mixin;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import java.util.concurrent.CompletableFuture;
import life.shizune.mistinn.still.StillGround;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.DimensionArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** One place is never offered to a command, and a command that names it is told it is unknown, as for any that is not there. */
@Mixin(DimensionArgument.class)
public abstract class NoSuchPlaceMixin {
	/** The game's own words for it. */
	@Unique
	private static final DynamicCommandExceptionType MISTINN_UNKNOWN = new DynamicCommandExceptionType(asked -> Component.translatableEscape("argument.dimension.invalid", asked));

	@Inject(method = "getDimension", at = @At("HEAD"))
	private static void mistinn$unknown(final CommandContext<CommandSourceStack> context, final String name, final CallbackInfoReturnable<ServerLevel> cir)
		throws CommandSyntaxException {
		Identifier asked = context.getArgument(name, Identifier.class);
		if (StillGround.KEY.identifier().equals(asked)) {
			throw MISTINN_UNKNOWN.create(asked);
		}
	}

	@Inject(method = "listSuggestions", at = @At("HEAD"), cancellable = true)
	private <S> void mistinn$unoffered(final CommandContext<S> context, final SuggestionsBuilder builder, final CallbackInfoReturnable<CompletableFuture<Suggestions>> cir) {
		if (context.getSource() instanceof SharedSuggestionProvider source) {
			cir.setReturnValue(SharedSuggestionProvider.suggestResource(source.levels().stream().filter(level -> level != StillGround.KEY).map(ResourceKey::identifier), builder));
		}
	}
}
