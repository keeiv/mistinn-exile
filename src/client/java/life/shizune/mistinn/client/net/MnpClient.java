package life.shizune.mistinn.client.net;

import io.netty.buffer.Unpooled;
import java.util.concurrent.CompletableFuture;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.edition.Edition;
import life.shizune.mistinn.net.Mirror;
import life.shizune.mistinn.net.Mnp;
import life.shizune.mistinn.net.Synced;
import net.fabricmc.fabric.api.attachment.v1.AttachmentTarget;
import net.fabricmc.fabric.api.client.networking.v1.ClientLoginNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

/**
 * The client's side of the Mistinn Network Protocol ({@link Mnp}): it answers the server's question at login with what
 * this copy of the mod is, and remembers what the server said it is. A hunter who walks into a world of the other
 * edition is told so once, on arrival. On a server of another loader, the mod's data comes by the protocol's mirror
 * ({@link Mirror}) and is put where it belongs here.
 */
public final class MnpClient {
	private static volatile Mnp.@Nullable Hello server;

	private MnpClient() {
	}

	public static void register() {
		ClientLoginNetworking.registerGlobalReceiver(Mnp.HELLO, (client, handler, buf, listenerAdder) -> {
			server = Mnp.Hello.read(buf);
			return CompletableFuture.completedFuture(Mnp.answer());
		});
		ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
			Mnp.Hello hello = server;
			if (hello != null && hello.edition() != Edition.build() && client.player != null) {
				client.player.sendSystemMessage(Component.translatable("mnp.mistinn.other_edition." + hello.edition().key()));
			}
		});
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> server = null);
		ClientPlayNetworking.registerGlobalReceiver(Mirror.Payload.TYPE, (payload, context) -> {
			ClientLevel level = context.client().level;
			if (level == null) {
				return;
			}
			for (Mirror.Change change : payload.changes()) {
				Synced.Kind<?> kind = Synced.named(change.type());
				AttachmentTarget target = change.world() ? level : level.getEntity(change.entity());
				if (kind != null && target != null) {
					apply(level, target, kind, change.value());
				}
			}
		});
	}

	/** Puts one piece of data the server's mirror sent on what it is kept on, or takes it off when it is gone. */
	private static <A> void apply(final ClientLevel level, final AttachmentTarget target, final Synced.Kind<A> kind, final byte @Nullable [] value) {
		if (value == null) {
			target.removeAttached(kind.type());
			return;
		}
		RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.wrappedBuffer(value), level.registryAccess());
		try {
			target.setAttached(kind.type(), kind.codec().decode(buf));
		} catch (RuntimeException broken) {
			Mistinn.LOGGER.warn("[mistinn mnp] could not read {} from the mirror", kind.type().identifier(), broken);
		}
	}

	/** What the server said it is at login, or null when it did not ask (it has no mod) or none is joined. */
	public static Mnp.@Nullable Hello server() {
		return server;
	}
}
