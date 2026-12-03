package life.shizune.mistinn.wild;

import com.mojang.brigadier.CommandDispatcher;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import life.shizune.mistinn.domain.Domain;
import life.shizune.mistinn.domain.DomainService;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jspecify.annotations.Nullable;

/**
 * {@code /eco tp fen}, {@code /eco tp spires}, {@code /eco tp terra}: straight to the middle of the nearest lantern fen,
 * ochre spires or Terra highland, from anywhere (out of the Nether or the End too). The ground there is made and turned
 * first, so the hunter lands on top of it, never inside a spire. For those allowed to cheat only: an operator, or a
 * single-player world with cheats on.
 */
public final class WildTravel {
	private WildTravel() {
	}

	public static void register() {
		CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> register(dispatcher));
	}

	private static void register(final CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(Commands.literal("eco").then(Commands.literal("tp")
			.requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
			.then(Commands.literal("fen").executes(c -> go(c.getSource(), Domain.Kind.FEN)))
			.then(Commands.literal("spires").executes(c -> go(c.getSource(), Domain.Kind.SPIRES)))
			.then(Commands.literal("terra").executes(c -> go(c.getSource(), Domain.Kind.TERRA)))));
	}

	private static int go(final CommandSourceStack source, final Domain.Kind kind) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
		ServerPlayer player = source.getPlayerOrException();
		BlockPos to = travel(player, kind);
		String name = kind.name().toLowerCase(java.util.Locale.ROOT);
		if (to == null) {
			source.sendFailure(Component.translatable("message.mistinn.eco_tp.none", Component.translatable("zone.mistinn." + name)));
			return 0;
		}
		source.sendSuccess(() -> Component.translatable("message.mistinn.eco_tp.done", Component.translatable("zone.mistinn." + name), to.getX(), to.getY(),
			to.getZ()).withStyle(ChatFormatting.AQUA), false);
		return 1;
	}

	/** Takes the hunter to the middle of the nearest place of this kind, its ground made and turned first; where they landed, or null if there is none. */
	public static @Nullable BlockPos travel(final ServerPlayer player, final Domain.Kind kind) {
		MinecraftServer server = player.level().getServer();
		ServerLevel overworld = server.overworld();
		boolean here = player.level() == overworld;
		List<Domain> places = DomainService.of(server, kind);
		Domain nearest = places.stream()
			.min(Comparator.comparingDouble(d -> here ? d.distance(player.getX(), player.getZ()) : d.distance(0, 0)))
			.orElse(null);
		if (nearest == null) {
			return null;
		}
		int x = nearest.centre().getX();
		int z = nearest.centre().getZ();
		// make the chunk and turn it now, before anyone stands in it
		LevelChunk chunk = overworld.getChunk(x >> 4, z >> 4);
		DomainService.workNow(overworld, chunk);
		int y = chunk.getHeight(Heightmap.Types.MOTION_BLOCKING, x & 15, z & 15) + 1;
		player.teleportTo(overworld, x + 0.5, y, z + 0.5, Set.<Relative>of(), player.getYRot(), player.getXRot(), true);
		return new BlockPos(x, y, z);
	}
}
