package life.shizune.mistinn.story;

import com.mojang.serialization.Codec;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.training.TrainingGround;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import org.jspecify.annotations.Nullable;

/**
 * How a world is played. Training gives way to the story or free exploration in the same save. The story has three
 * roads: the road of rust (STORY), the path of longing (PATH) and the epic (EPIC), each a world of its own. Head-on
 * (DUEL) is a world of its own too, and stays what it is; so is the developer world (DEV), known by its land.
 */
public enum WorldMode {
	STORY("story"),
	FREE("free"),
	TRAINING("training"),
	PATH("path"),
	EPIC("epic"),
	/** Head-on: a world of nothing but practice fights against the road of rust's great ones. */
	DUEL("duel"),
	/** The developer world: every system answers there, and none comes of itself until told to. */
	DEV("dev");

	public final String id;

	WorldMode(final String id) {
		this.id = id;
	}

	public static final Codec<WorldMode> CODEC = Codec.STRING.xmap(WorldMode::byId, mode -> mode.id);

	/** Kept on the overworld. A world from before the choice existed has none: it is free. */
	public static final AttachmentType<WorldMode> ATTACHMENT = AttachmentRegistry.<WorldMode>create(Mistinn.id("world_mode"), builder -> builder
		.persistent(CODEC));

	/**
	 * The choice made on the client for the world being created now. The integrated server of
	 * that world reads it once when it first starts; a dedicated server never has one.
	 */
	private static volatile @Nullable WorldMode pending;

	public static WorldMode byId(final String id) {
		return switch (id) {
			case "story" -> STORY;
			case "training" -> TRAINING;
			case "path" -> PATH;
			case "epic" -> EPIC;
			case "duel" -> DUEL;
			case "dev" -> DEV;
			default -> FREE;
		};
	}

	/**
	 * Whether this is a world of practice only (the station's course, the head-on fights): nothing of the wider world
	 * happens in it, no tide, raid, bounty or rift, and it is not opened to other hunters.
	 */
	public boolean drill() {
		return this == TRAINING || this == DUEL;
	}

	public static void choose(final @Nullable WorldMode mode) {
		pending = mode;
	}

	public static WorldMode of(final MinecraftServer server) {
		// asked of the land itself: some things ask before a new world's mode is settled
		return life.shizune.mistinn.dev.DevWorld.is(server) ? DEV : server.overworld().getAttachedOrElse(ATTACHMENT, FREE);
	}

	/**
	 * Whether nothing of the wider world comes of itself here: a world of practice, or the developer world while its
	 * creatures are told not to spawn (what is called for by hand comes all the same).
	 */
	public static boolean still(final MinecraftServer server) {
		WorldMode mode = of(server);
		return mode.drill() || mode == DEV && !server.overworld().isSpawningMonsters();
	}

	public static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			ServerLevel overworld = server.overworld();
			boolean fresh = !overworld.hasAttached(ATTACHMENT);
			life.shizune.mistinn.hardship.Hardship.settle(server, fresh);
			if (fresh) {
				// a world made with one of the practice grounds' data packs is that ground's, whatever was pending
				WorldMode chosen = life.shizune.mistinn.dev.DevWorld.is(server) ? DEV : server.getLevel(TrainingGround.KEY) != null ? TRAINING
					: server.getLevel(life.shizune.mistinn.duel.DuelGround.KEY) != null ? DUEL : pending;
				overworld.setAttached(ATTACHMENT, chosen == null ? FREE : chosen);
				Mistinn.LOGGER.info("New world, mode {}", overworld.getAttachedOrElse(ATTACHMENT, FREE).id);
			} else {
				// a world marked as a practice ground's without that ground in it was never one: an older NeoForge build
				// put both grounds' data into every new world, and so marked them all
				WorldMode kept = overworld.getAttachedOrElse(ATTACHMENT, FREE);
				boolean groundless = kept == TRAINING && server.getLevel(TrainingGround.KEY) == null
					|| kept == DUEL && server.getLevel(life.shizune.mistinn.duel.DuelGround.KEY) == null;
				if (groundless) {
					overworld.setAttached(ATTACHMENT, FREE);
					Mistinn.LOGGER.info("World marked {} without its ground: free roaming from now on", kept.id);
				}
			}
			pending = null;
			// a head-on world raises its village now, before anyone has come into it
			life.shizune.mistinn.duel.DuelService.raise(server);
		});
	}
}
