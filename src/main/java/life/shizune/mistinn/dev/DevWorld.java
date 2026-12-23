package life.shizune.mistinn.dev;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import life.shizune.mistinn.Mistinn;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.clock.WorldClocks;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.presets.WorldPreset;
import net.minecraft.world.level.storage.LevelData;

/**
 * 霧宿開發者世界: a world type for whoever works on the mod. Everything the mod has stands in its galleries, and every system can
 * be called up from one panel. None of it is listed by hand where the game can be asked: a creature, item,
 * building or line of the story added later is there the next time the world is opened, and is pointed out as new.
 */
public final class DevWorld {
	public static final ResourceKey<WorldPreset> PRESET = ResourceKey.create(Registries.WORLD_PRESET, Mistinn.id("developer"));
	/** Ordinary land, as any world has it, to see what the mod puts there of itself. */
	public static final ResourceKey<Level> WILDS = ResourceKey.create(Registries.DIMENSION, Mistinn.id("dev_wilds"));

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

	private DevWorld() {
	}

	/** Whether this is a developer world: asked of the land, so it holds from the first moment and in every session. */
	public static boolean is(final MinecraftServer server) {
		ServerLevel overworld = server.getLevel(Level.OVERWORLD);
		return overworld != null && overworld.getChunkSource().getGenerator() instanceof DevGround;
	}

	public static void register() {
		Registry.register(BuiltInRegistries.CHUNK_GENERATOR, Mistinn.id("developer"), DevGround.CODEC);
		Registry.register(BuiltInRegistries.BIOME_SOURCE, Mistinn.id("developer"), DevBiomes.CODEC);
		ServerLifecycleEvents.SERVER_STARTED.register(DevWorld::open);
	}

	private static void open(final MinecraftServer server) {
		if (!is(server)) {
			return;
		}
		ServerLevel level = server.overworld();
		if (!level.hasAttached(MEMORY)) {
			begin(server, level);
			level.setAttached(MEMORY, Memory.NONE);
		}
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
}
