package life.shizune.mistinn.room;

import com.mojang.authlib.GameProfile;
import java.nio.file.Files;
import java.util.UUID;
import java.util.function.Predicate;
import life.shizune.mistinn.Mistinn;
import net.minecraft.core.UUIDUtil;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.StringUtil;
import net.minecraft.world.level.storage.LevelResource;
import org.jspecify.annotations.Nullable;

/**
 * Who a world knows a player as. A world keeps a player's things under an id, and that id came from the name they
 * played under: a player who then signs in to a Microsoft account has another name and another id, and would find
 * every world they were in empty-handed. So the launcher hands the game the name and id they played under before
 * (the hidden name, never shown to anyone), and a world goes on knowing them by it, while everyone sees the new
 * name.
 */
public final class Identity {
	/** The login question a host asks a guest: the name they played under before, if they have one. */
	public static final Identifier CHANNEL = Mistinn.id("room_identity");
	/** The launcher's own: the name played under before, and the id that went with it in the player's own worlds. */
	public static final String NAME_PROPERTY = "mistinn.identity.name";
	public static final String ID_PROPERTY = "mistinn.identity.uuid";

	private Identity() {
	}

	/** The name this player played under before, as the launcher gave it, or null. */
	public static @Nullable String hiddenName() {
		return name(System.getProperty(NAME_PROPERTY));
	}

	/** The id this player's own worlds knew them by before, as the launcher gave it, or null. */
	public static @Nullable UUID hiddenId() {
		String id = System.getProperty(ID_PROPERTY);
		if (id == null || id.isBlank()) {
			return null;
		}
		try {
			// the launcher writes ids without their dashes
			String hex = "[0-9a-fA-F]";
			return UUID.fromString(id.trim().replaceFirst(
				"^(" + hex + "{8})(" + hex + "{4})(" + hex + "{4})(" + hex + "{4})(" + hex + "{12})$", "$1-$2-$3-$4-$5"));
		} catch (IllegalArgumentException unreadable) {
			Mistinn.LOGGER.warn("The earlier id {} is not an id; playing as the account itself", id);
			return null;
		}
	}

	/** {@code name} if it is a player's name, else null. */
	public static @Nullable String name(final @Nullable String name) {
		if (name == null) {
			return null;
		}
		String trimmed = name.trim();
		return trimmed.length() >= 3 && trimmed.length() <= 16 && StringUtil.isValidPlayerName(trimmed) ? trimmed : null;
	}

	/** The id a room gives a guest of this name: a room asks for no account, so the id comes from the name alone. */
	public static UUID guestId(final String name) {
		return UUIDUtil.createOfflinePlayerUUID(name);
	}

	/**
	 * The id to know a player by, who comes as {@code current} and says they were {@code earlier} before. The earlier
	 * one wins where this world has something kept under it; a player who has already come back under the new id and
	 * has things under that alone keeps it; with nothing under either, the earlier one, so every world agrees. An id
	 * someone else in the world is using ({@code taken}) is never given out twice.
	 */
	public static UUID resolve(final UUID current, final @Nullable UUID earlier, final Predicate<UUID> kept, final Predicate<UUID> taken) {
		if (earlier == null || earlier.equals(current) || taken.test(earlier)) {
			return current;
		}
		return kept.test(earlier) || !kept.test(current) ? earlier : current;
	}

	/** Whether this world has a player's things kept under {@code id}. */
	public static boolean kept(final MinecraftServer server, final UUID id) {
		return Files.exists(server.getWorldPath(LevelResource.PLAYER_DATA_DIR).resolve(id + ".dat"));
	}

	/**
	 * Whether a guest asking to come in as {@code name} would be somebody already here: someone with that name, or
	 * someone the world knows by the id that name stands for, which a player carrying on from an earlier name holds
	 * under another name.
	 */
	public static boolean clashes(final String name, final Iterable<GameProfile> here) {
		UUID id = guestId(name);
		for (GameProfile other : here) {
			if (other.name().equalsIgnoreCase(name) || other.id().equals(id)) {
				return true;
			}
		}
		return false;
	}
}
