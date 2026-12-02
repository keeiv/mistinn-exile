package life.shizune.mistinn.net;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

/**
 * The mod's data that a client must see as well as the server: every kind of it, how it is written on the wire, and
 * who is to see it. The loader carries it to a client of its own kind as it always has; to a client on another loader,
 * which cannot read that loader's way of carrying it, the protocol carries it itself ({@link Mirror}).
 */
public final class Synced {
	private static final List<Kind<?>> KINDS = new ArrayList<>();
	private static final Map<Identifier, Kind<?>> BY_NAME = new HashMap<>();

	/** Who sees a kind of data: only the hunter it is kept on, or everyone near enough to see what it is kept on. */
	public enum Reach {
		SELF,
		ALL
	}

	/** One kind of data a client sees: the data, how it is written, and who sees it. */
	public record Kind<A>(AttachmentType<A> type, StreamCodec<? super RegistryFriendlyByteBuf, A> codec, Reach reach) {
	}

	private Synced() {
	}

	/** Notes a kind of data a client sees, as it is registered, and gives it back. */
	public static synchronized <A> AttachmentType<A> of(final AttachmentType<A> type, final StreamCodec<? super RegistryFriendlyByteBuf, A> codec,
		final Reach reach) {
		Kind<A> kind = new Kind<>(type, codec, reach);
		KINDS.add(kind);
		BY_NAME.put(type.identifier(), kind);
		return type;
	}

	/** Every kind noted. */
	public static synchronized List<Kind<?>> kinds() {
		return List.copyOf(KINDS);
	}

	/** A kind by its name, or null for one this copy of the mod does not have. */
	public static synchronized @Nullable Kind<?> named(final Identifier name) {
		return BY_NAME.get(name);
	}
}
