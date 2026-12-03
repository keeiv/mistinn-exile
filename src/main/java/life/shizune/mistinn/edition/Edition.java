package life.shizune.mistinn.edition;

import com.mojang.serialization.Codec;
import java.util.Locale;
import life.shizune.mistinn.Mistinn;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * The two editions of the mod, as a pair of games are two versions of one: the gold bell's and the silver bell's. Both
 * carry every block, item and creature, so either can play with the other and anything one has works in the other; an
 * edition only decides what can be come by where. A world keeps the edition it was made in, and its land is laid out,
 * and its creatures come, by that; a hunter crafts what their own edition knows how to make.
 *
 * <p>Which edition a build is, the build says: gold unless the loader's entry point declares otherwise before the mod
 * starts ({@link #declare}). {@code -Dmistinn.edition=silver} (or gold) overrides it, for tests. Nothing asks which
 * loader it runs on.
 */
public enum Edition {
	GOLD,
	SILVER;

	/** The edition a world was made in, kept with the overworld. */
	public static final AttachmentType<Edition> WORLD = AttachmentRegistry.<Edition>builder()
		.persistent(Codec.STRING.xmap(Edition::byName, Edition::key))
		.buildAndRegister(Mistinn.id("edition"));

	private static @Nullable Edition declared;
	/** The world last asked about, and its edition: asked of from the threads that lay the land out, so kept, not looked up. */
	private static volatile @Nullable Known last;
	private static boolean read;

	/** A world's edition, once known. */
	private record Known(MinecraftServer server, Edition edition) {
	}

	/** The edition's short name, as written in saves and on the wire: {@code gold} or {@code silver}. */
	public String key() {
		return name().toLowerCase(Locale.ROOT);
	}

	/** The other one of the pair. */
	public Edition other() {
		return this == GOLD ? SILVER : GOLD;
	}

	/** An edition by its short name; gold for anything it does not know, the edition everything began in. */
	public static Edition byName(final String name) {
		return "silver".equalsIgnoreCase(name) ? SILVER : GOLD;
	}

	/**
	 * Has a build say which edition it is. Only the loader's entry point calls it, before anything reads the edition;
	 * declaring it after would leave half the mod thinking one thing and half the other.
	 */
	public static synchronized void declare(final Edition edition) {
		if (read && declared != edition) {
			throw new IllegalStateException("The edition was declared " + edition + " after the mod had already read it as " + build());
		}
		declared = edition;
	}

	/** The edition this build is. */
	public static synchronized Edition build() {
		read = true;
		String forced = System.getProperty("mistinn.edition");
		if (forced != null && !forced.isBlank()) {
			return byName(forced.trim());
		}
		return declared == null ? GOLD : declared;
	}

	/**
	 * The edition as far as the build has said so far, without fixing it: for the window's name, which the game asks
	 * for before the loader's entry point has spoken. Reading it this way never stops a later {@link #declare}.
	 */
	public static synchronized Edition peek() {
		String forced = System.getProperty("mistinn.edition");
		if (forced != null && !forced.isBlank()) {
			return byName(forced.trim());
		}
		return declared == null ? GOLD : declared;
	}

	/** The edition a world is: the one it was made in, or this build's for a world that has not been told yet. */
	public static Edition of(final MinecraftServer server) {
		Known known = last;
		if (known != null && known.server() == server) {
			return known.edition();
		}
		Edition kept = server.overworld().getAttached(WORLD);
		Edition edition = kept == null ? build() : kept;
		last = new Known(server, edition);
		return edition;
	}

	/** As {@link #of(MinecraftServer)}, for the world a level belongs to; on a client, this build's. */
	public static Edition of(final Level level) {
		return level instanceof ServerLevel server ? of(server.getServer()) : build();
	}

	/** Sets the edition a world is (for tests, and for a world an operator means to move to the other edition). */
	public static void remember(final MinecraftServer server, final Edition edition) {
		server.overworld().setAttached(WORLD, edition);
		last = new Known(server, edition);
	}

	/** Lets go of a world that has closed. */
	public static void forget() {
		last = null;
	}

	/** A world that has no edition yet takes this build's, the first time it starts. */
	public static void remember(final MinecraftServer server) {
		ServerLevel overworld = server.overworld();
		if (overworld.getAttached(WORLD) == null) {
			overworld.setAttached(WORLD, of(server));
		}
	}
}
