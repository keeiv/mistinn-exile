package life.shizune.mistinn.enemy;

import io.netty.buffer.ByteBuf;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.net.Synced;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;

/**
 * How hard a hunter is being hunted: how many creatures have them as their mark right now, and how close the nearest of
 * them is. Worked out on the server a few times a second (only it knows who is after whom) and told to that hunter's
 * own client, which feels it as pressure (a heartbeat rising, the edges of the view closing in). Told only when it
 * changes, so a quiet walk sends nothing.
 */
public final class Hunted {
	/** How far round a hunter creatures are looked at, and how often. */
	private static final double REACH = 32.0;
	private static final int EVERY = 10;
	/** The nearest is told in whole blocks, up to this. */
	private static final int FARTHEST = 32;

	/** How many creatures are after a hunter, and how far the nearest is, in blocks. */
	public record Chase(int count, int nearest) {
		/** No one after them. */
		public static final Chase NONE = new Chase(0, FARTHEST);

		public static final StreamCodec<ByteBuf, Chase> STREAM_CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, Chase::count,
			ByteBufCodecs.VAR_INT, Chase::nearest,
			Chase::new
		);
	}

	/** Who is after this hunter now: kept only while the game runs, and told to their own client. */
	public static final AttachmentType<Chase> CHASE = Synced.of(AttachmentRegistry.<Chase>builder()
		.syncWith(Chase.STREAM_CODEC, AttachmentSyncPredicate.targetOnly())
		.buildAndRegister(Mistinn.id("chase")), Chase.STREAM_CODEC, Synced.Reach.SELF);

	private Hunted() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(Hunted::tick);
	}

	/** Who is after this hunter, as last worked out. */
	public static Chase of(final ServerPlayer player) {
		return player.getAttachedOrElse(CHASE, Chase.NONE);
	}

	private static void tick(final MinecraftServer server) {
		if (server.getTickCount() % EVERY != 0) {
			return;
		}
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			Chase now = look(player);
			Chase was = player.getAttached(CHASE);
			if (now.equals(Chase.NONE) ? was != null : !now.equals(was)) {
				if (now.equals(Chase.NONE)) {
					player.removeAttached(CHASE);
				} else {
					player.setAttached(CHASE, now);
				}
			}
		}
	}

	/** The creatures near a hunter that have them as their mark. */
	static Chase look(final ServerPlayer player) {
		if (!player.isAlive() || player.isSpectator()) {
			return Chase.NONE;
		}
		int count = 0;
		double nearest = FARTHEST;
		for (Mob mob : player.level().getEntitiesOfClass(Mob.class, new AABB(player.blockPosition()).inflate(REACH),
			mob -> mob.isAlive() && mob.getTarget() == player)) {
			count++;
			nearest = Math.min(nearest, mob.distanceTo(player));
		}
		return count == 0 ? Chase.NONE : new Chase(count, (int) Math.floor(nearest));
	}
}
