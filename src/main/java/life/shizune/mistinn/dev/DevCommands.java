package life.shizune.mistinn.dev;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import life.shizune.mistinn.dev.DevCatalog.Tool;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.IdentifierArgument;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

/**
 * {@code /dev <page> <tool> [count]}: any tool of the panel as a command, so it can be bound to a key, put in a command block or
 * typed blind. There only in the developer world, for whoever owns it or may run a game master's commands.
 */
final class DevCommands {
	/** How many a tool may be asked for at once. */
	static final int MOST = 64;

	private DevCommands() {
	}

	static void register() {
		CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> register(dispatcher));
	}

	private static void register(final CommandDispatcher<CommandSourceStack> dispatcher) {
		com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> dev = Commands.literal("dev").requires(DevCommands::allowed);
		for (String page : DevCatalog.pages()) {
			SuggestionProvider<CommandSourceStack> names = (c, builder) -> SharedSuggestionProvider.suggestResource(
				DevCatalog.all(c.getSource().getServer()).stream().map(Tool::row).filter(row -> row.page().equals(page)).map(DevRow::id), builder);
			dev.then(Commands.literal(page).then(Commands.argument("tool", IdentifierArgument.id()).suggests(names)
				.executes(c -> use(c, page, 1))
				.then(Commands.argument("count", IntegerArgumentType.integer(1, MOST)).executes(c -> use(c, page, IntegerArgumentType.getInteger(c, "count"))))));
		}
		dispatcher.register(dev);
	}

	static boolean allowed(final CommandSourceStack source) {
		// the game also asks on behalf of nobody, with no server behind it, to learn which commands are restricted
		return source.getServer() != null && DevWorld.is(source.getServer()) && (Commands.<CommandSourceStack>hasPermission(Commands.LEVEL_GAMEMASTERS).test(source)
			|| source.getPlayer() != null && source.getServer().isSingleplayerOwner(source.getPlayer().nameAndId()));
	}

	private static int use(final CommandContext<CommandSourceStack> context, final String page, final int count) throws CommandSyntaxException {
		ServerPlayer player = context.getSource().getPlayerOrException();
		Identifier id = IdentifierArgument.getId(context, "tool");
		Tool tool = DevCatalog.find(context.getSource().getServer(), page, id);
		if (tool == null) {
			context.getSource().sendFailure(DevCatalog.said("unknown", page + "/" + id));
			return 0;
		}
		return DevCatalog.use(player, tool, count) ? 1 : 0;
	}
}
