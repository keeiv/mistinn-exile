package life.shizune.mistinn.cunning;

import io.netty.buffer.ByteBuf;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.net.Synced;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.Mob;

/**
 * 預兆: what a cunning creature is about to do, shown to everyone near enough to see it: the crouch before a roll and
 * the roll itself, a blow drawn back for a charge, a rod raised for the cast. Kept apart from the windup's own record,
 * which every client already reads for the ordinary blow. It holds what the creature is doing ({@link #ROLL},
 * {@link #CHARGE}, {@link #CAST} or {@link #COVER}), the game time it began, how many ticks it lasts and, for a roll, which way it
 * goes: 1 to the creature's right, -1 to its left.
 */
public record Tell(int kind, long start, int length, float side) {
	public static final int ROLL = 0;
	public static final int CHARGE = 1;
	public static final int CAST = 2;
	/** An arm over the eyes against a hunter's flash. */
	public static final int COVER = 3;
	/** Ticks of a roll spent crouching before it goes. */
	public static final int CROUCH = 4;

	public static final StreamCodec<ByteBuf, Tell> STREAM_CODEC = StreamCodec.composite(
		ByteBufCodecs.VAR_INT, Tell::kind,
		ByteBufCodecs.VAR_LONG, Tell::start,
		ByteBufCodecs.VAR_INT, Tell::length,
		ByteBufCodecs.FLOAT, Tell::side,
		Tell::new
	);

	public static final AttachmentType<Tell> TELL = Synced.of(AttachmentRegistry.<Tell>builder()
		.syncWith(STREAM_CODEC, AttachmentSyncPredicate.all())
		.buildAndRegister(Mistinn.id("cunning_tell")), STREAM_CODEC, Synced.Reach.ALL);

	/** Registers the shown record as the game starts, so every hunter who joins hears of it. */
	public static void register() {
		java.util.Objects.requireNonNull(TELL);
	}

	/** Shows what the creature is doing now. */
	public static void show(final Mob mob, final int kind, final int length, final float side) {
		mob.setAttached(TELL, new Tell(kind, mob.level().getGameTime(), length, side));
	}

	/** The tell of this kind the creature is showing now, or null when it shows none (or that one is over). */
	public static @org.jspecify.annotations.Nullable Tell of(final Mob mob, final int kind) {
		Tell tell = mob.getAttached(TELL);
		if (tell == null || tell.kind() != kind) {
			return null;
		}
		return mob.level().getGameTime() - tell.start() <= tell.length() ? tell : null;
	}

	/** Takes the tell off once it is over. */
	public static void clear(final Mob mob, final int kind) {
		Tell tell = mob.getAttached(TELL);
		if (tell != null && tell.kind() == kind) {
			mob.removeAttached(TELL);
		}
	}
}
