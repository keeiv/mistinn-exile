package life.shizune.mistinn.residue;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.hardship.Hardship;
import life.shizune.mistinn.net.Synced;
import life.shizune.mistinn.registry.MistinnAttachments;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.ChatFormatting;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * 舊墓碑: when a hunter falls again, the salt in their last stone fades, but for a part that follows them, and their things stay in it. This remembers where
 * every stone that holds things stands, so the maps can still show the hunter the way to an old one.
 */
public final class OldStones {
	/** More than this, and the oldest is no longer shown. */
	public static final int MOST = 8;
	private static final StreamCodec<io.netty.buffer.ByteBuf, List<DeathMark>> STREAM_CODEC = DeathMark.STREAM_CODEC.apply(ByteBufCodecs.list(MOST));

	/** Every stone of the hunter's with things in it, oldest first, the newest included. */
	public static final AttachmentType<List<DeathMark>> STONES = Synced.of(AttachmentRegistry.<List<DeathMark>>create(Mistinn.id("stones"), builder -> builder
		.persistent(DeathMark.CODEC.listOf())
		.syncWith(STREAM_CODEC, AttachmentSyncPredicate.targetOnly())
		.copyOnDeath()), STREAM_CODEC, Synced.Reach.SELF);

	private OldStones() {
	}

	/** Loads the class, so {@link #STONES} is known before anyone joins. */
	static void init() {
	}

	/** The hunter's stones with things in them, but for the newest, which their residue marks. */
	public static List<DeathMark> of(final Player player) {
		DeathMark newest = player.getAttached(MistinnAttachments.DEATH_MARK);
		return player.getAttachedOrElse(STONES, List.of()).stream().filter(stone -> newest == null || stone.serial() != newest.serial()).toList();
	}

	/** How much of a residue not yet claimed follows its hunter when they fall again: none of it in a Rust Anchor world. */
	public static int kept(final Hardship hardship, final int salt) {
		return switch (hardship) {
			case EASY -> salt / 2;
			case NORMAL -> salt / 4;
			case RUST_ANCHOR -> 0;
			case HUNTER -> salt;
		};
	}

	/** What of the hunter's last residue goes into the stone about to rise; the rest fades, and they are told. Asked before the new stone is marked. */
	static int follows(final ServerPlayer player) {
		DeathMark last = player.getAttached(MistinnAttachments.DEATH_MARK);
		if (last == null || last.salt() <= 0) {
			return 0;
		}
		int kept = kept(Hardship.of(player), last.salt());
		player.sendSystemMessage(kept > 0 ? Component.translatable("message.mistinn.residue.follows", last.salt() - kept, kept).withStyle(ChatFormatting.GRAY)
			: Component.translatable("message.mistinn.residue.lost", last.salt()).withStyle(ChatFormatting.GRAY), false);
		return kept;
	}

	/** A hunter fell, and this stone will rise for them. One left behind from before is told of, once, as it becomes an old one. */
	static void fell(final ServerPlayer player, final DeathMark mark, final boolean things) {
		List<DeathMark> stones = new ArrayList<>(player.getAttachedOrElse(STONES, List.of()));
		if (!stones.isEmpty() && stones.getLast().serial() == mark.serial() - 1) {
			player.sendSystemMessage(Component.translatable("message.mistinn.residue.old").withStyle(ChatFormatting.GRAY), false);
		}
		if (things) {
			stones.add(mark);
			set(player, stones.subList(Math.max(0, stones.size() - MOST), stones.size()));
		}
	}

	/** A stone rose elsewhere than where its hunter fell. */
	static void moved(final ServerPlayer player, final int serial, final GlobalPos pos) {
		change(player, stone -> stone.serial() == serial ? new DeathMark(pos, serial, stone.salt()) : stone);
	}

	/** A stone was emptied or crumbled. */
	static void gone(final ServerPlayer player, final int serial) {
		drop(player, stone -> stone.serial() == serial);
	}

	/** Every stone in {@code swept} is gone with the ground it stood on. */
	public static void forget(final ServerPlayer player, final ResourceKey<Level> swept) {
		drop(player, stone -> stone.pos().dimension().equals(swept));
	}

	private static void change(final ServerPlayer player, final UnaryOperator<DeathMark> to) {
		set(player, player.getAttachedOrElse(STONES, List.of()).stream().map(to).toList());
	}

	private static void drop(final ServerPlayer player, final Predicate<DeathMark> which) {
		set(player, player.getAttachedOrElse(STONES, List.of()).stream().filter(which.negate()).toList());
	}

	private static void set(final ServerPlayer player, final List<DeathMark> stones) {
		if (stones.isEmpty()) {
			player.removeAttached(STONES);
		} else {
			player.setAttached(STONES, List.copyOf(stones));
		}
	}
}
