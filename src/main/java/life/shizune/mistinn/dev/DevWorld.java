package life.shizune.mistinn.dev;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BooleanSupplier;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.net.Synced;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.clock.WorldClocks;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.presets.WorldPreset;
import net.minecraft.world.level.storage.LevelData;

/**
 * 霧宿開發者世界: a world type for whoever works on the mod. Everything the mod has stands in its galleries, and every system can
 * be called up from one panel ({@link DevCatalog}). None of it is listed by hand where the game can be asked: a creature, item,
 * building or line of the story added later is there the next time the world is opened, and is pointed out as new.
 */
public final class DevWorld {
	public static final ResourceKey<WorldPreset> PRESET = ResourceKey.create(Registries.WORLD_PRESET, Mistinn.id("developer"));
	/** Ordinary land, as any world has it, to see what the mod puts there of itself. */
	public static final ResourceKey<Level> WILDS = ResourceKey.create(Registries.DIMENSION, Mistinn.id("dev_wilds"));
	/** Whether this client is in the developer world, set by the client: it can't see the generator. */
	public static BooleanSupplier clientHere = () -> false;

	/**
	 * What the world remembers of the mod: every tool it knew when last opened, those that were new to it then, and which
	 * galleries stand (and from what), so they are laid again when what they show has changed.
	 */
	public record Memory(List<String> known, List<String> fresh, String laid, List<Long> tiles) {
		public static final Memory NONE = new Memory(List.of(), List.of(), "", List.of());
		public static final Codec<Memory> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.STRING.listOf().fieldOf("known").forGetter(Memory::known),
			Codec.STRING.listOf().fieldOf("fresh").forGetter(Memory::fresh),
			Codec.STRING.fieldOf("laid").forGetter(Memory::laid),
			Codec.LONG.listOf().fieldOf("tiles").forGetter(Memory::tiles)
		).apply(i, Memory::new));
	}

	public static final AttachmentType<Memory> MEMORY = AttachmentRegistry.<Memory>create(Mistinn.id("dev_memory"), builder -> builder.persistent(Memory.CODEC));

	private static final StreamCodec<ByteBuf, Boolean> SHOWN_CODEC = ByteBufCodecs.BOOL.cast();
	/** On something put out to be looked at: it neither moves nor acts, and what follows a fight leaves it alone. */
	public static final AttachmentType<Boolean> EXHIBIT = Synced.of(AttachmentRegistry.<Boolean>create(Mistinn.id("dev_exhibit"), builder -> builder
		.persistent(Codec.BOOL)
		.syncWith(SHOWN_CODEC, AttachmentSyncPredicate.all())), SHOWN_CODEC, Synced.Reach.ALL);

	private DevWorld() {
	}

	/** Whether this is a developer world: asked of the land, so it holds from the first moment and in every session. */
	public static boolean is(final MinecraftServer server) {
		ServerLevel overworld = server.getLevel(Level.OVERWORLD);
		return overworld != null && overworld.getChunkSource().getGenerator() instanceof DevGround;
	}

	/** Whether the galleries stand, with nothing left to put out. */
	public static boolean laid(final MinecraftServer server) {
		return is(server) && !DevGalleries.laying();
	}

	/** Whether this is something put out to be looked at. */
	public static boolean exhibit(final Entity entity) {
		return entity.getAttachedOrElse(EXHIBIT, false);
	}

	public static void register() {
		Registry.register(BuiltInRegistries.CHUNK_GENERATOR, Mistinn.id("developer"), DevGround.CODEC);
		Registry.register(BuiltInRegistries.BIOME_SOURCE, Mistinn.id("developer"), DevBiomes.CODEC);
		DevPayloads.register();
		DevCommands.register();
		DevGalleries.register();
		DevInspector.register();
		ServerLifecycleEvents.SERVER_STARTED.register(DevWorld::open);
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			DevCatalog.forget();
			DevHand.forget();
		});
		ServerPlayerEvents.JOIN.register(DevWorld::joined);
	}

	private static void open(final MinecraftServer server) {
		if (!is(server)) {
			return;
		}
		ServerLevel level = server.overworld();
		Memory memory = level.getAttached(MEMORY);
		if (memory == null) {
			begin(server, level);
			memory = Memory.NONE;
		}
		List<String> now = DevCatalog.all(server).stream().map(tool -> tool.row().key()).toList();
		if (!now.equals(memory.known())) {
			Set<String> old = new HashSet<>(memory.known());
			List<String> fresh = new ArrayList<>(now);
			fresh.removeIf(old::contains);
			// all of it is new to a world just made: nothing is worth pointing out
			memory = new Memory(now, memory.known().isEmpty() ? List.of() : fresh, memory.laid(), memory.tiles());
			level.setAttached(MEMORY, memory);
			Mistinn.LOGGER.info("Developer world: {} tools, {} of them new", now.size(), memory.fresh().size());
		}
		DevGalleries.open(level);
	}

	/** A developer world just made: noon and clear until told otherwise, and nothing comes of itself. */
	private static void begin(final MinecraftServer server, final ServerLevel level) {
		GameRules rules = level.getGameRules();
		rules.set(GameRules.ADVANCE_TIME, false, server);
		rules.set(GameRules.ADVANCE_WEATHER, false, server);
		rules.set(GameRules.SPAWN_MOBS, false, server);
		rules.set(GameRules.SPAWN_MONSTERS, false, server);
		rules.set(GameRules.KEEP_INVENTORY, true, server);
		rules.set(GameRules.IMMEDIATE_RESPAWN, true, server);
		rules.set(GameRules.RESPAWN_RADIUS, 0, server);
		// a panel that sends commands would otherwise fill the chat with them
		rules.set(GameRules.COMMAND_BLOCK_OUTPUT, false, server);
		time(server, 6000L);
		level.setRespawnData(new LevelData.RespawnData(GlobalPos.of(Level.OVERWORLD, new BlockPos(0, DevGround.FLOOR + 1, 8)), 180.0F, 0.0F));
	}

	/** Sets the hour of the day the overworld is in now. */
	static void time(final MinecraftServer server, final long hour) {
		long day = Math.floorDiv(server.overworld().getOverworldClockTime(), 24000L);
		server.registryAccess().lookupOrThrow(Registries.WORLD_CLOCK).get(WorldClocks.OVERWORLD)
			.ifPresent(clock -> server.clockManager().setTotalTicks(clock, day * 24000L + hour));
	}

	private static void joined(final ServerPlayer player) {
		MinecraftServer server = player.level().getServer();
		if (!is(server)) {
			return;
		}
		// the galleries are for anyone; what the panel does is for whoever the host trusts with the world's commands
		boolean host = DevCommands.allowed(player.createCommandSourceStack());
		player.sendSystemMessage(!host ? Component.translatable("dev.mistinn.welcome.guest")
			: Component.translatable("dev.mistinn.welcome", Component.keybind("key.mistinn.dev_panel").withStyle(ChatFormatting.GOLD)));
		int fresh = server.overworld().getAttachedOrElse(MEMORY, Memory.NONE).fresh().size();
		if (host && fresh > 0) {
			player.sendSystemMessage(Component.translatable("dev.mistinn.fresh", fresh).withStyle(ChatFormatting.AQUA));
		}
		DevPayloads.sendCatalog(player);
		DevPayloads.sendState(player);
	}
}
