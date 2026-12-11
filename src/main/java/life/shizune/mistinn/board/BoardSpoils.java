package life.shizune.mistinn.board;

import life.shizune.mistinn.board.Board.Side;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;

/**
 * What a side is paid when something of the other's falls. A pawn pays its salt to whoever struck the last blow and
 * what there was to learn to every piece that stood near; a piece pays more to whoever felled it, the more for
 * every one it had felled without falling, and something to those who helped; a post pays the whole side.
 */
final class BoardSpoils {
	/** How near a place must be to learn from a fall, and to be counted as having helped. */
	private static final double NEAR = 16.0;
	private static final double HELPED = 12.0;

	private BoardSpoils() {
	}

	/** Something of one side fell; {@code by} is whatever struck the last blow, if anything did. */
	static void fell(final LivingEntity victim, final @Nullable Entity by) {
		if (!BoardPlay.playing() || !(victim.level() instanceof ServerLevel board)) {
			return;
		}
		Side side = victim instanceof BoardUnit unit ? unit.side() : victim instanceof ServerPlayer player ? BoardService.side(player) : null;
		if (side == null) {
			return;
		}
		Side other = side.other();
		BoardSlot felled = BoardPlay.slotOf(by);
		if (felled != null && felled.side != other) {
			felled = null;
		}
		switch (victim) {
			case BoardPawn pawn -> {
				boolean heavy = pawn.kind() == BoardPawn.Kind.HEAVY;
				if (felled != null) {
					pay(board, felled, heavy ? 32 : 14);
				}
				share(board, victim, other, heavy ? 40 : 18, felled);
			}
			case BoardPost post -> {
				BoardPosts.fall(board, post);
				for (BoardSlot slot : BoardPlay.slots(other)) {
					pay(board, slot, post.kind() == BoardPost.Kind.HEART ? 0 : 80);
					learn(board, slot, 50);
				}
				if (post.kind() != BoardPost.Kind.HEART) {
					BoardPlay.tell(board, Component.translatable("message.mistinn.board.post_fell", post.getDisplayName()).withStyle(ChatFormatting.GOLD));
				}
			}
			default -> {
				BoardSlot fallen = BoardPlay.slotOf(victim);
				if (fallen == null) {
					return;
				}
				fallen.fallen++;
				int bounty = 120 + 30 * Math.min(fallen.run, 4);
				fallen.run = 0;
				if (fallen.hunter == null) {
					fallen.piece = null;
					fallen.pressedAt = BoardPlay.now() + BoardPlay.wait(fallen, BoardService.pressTicks);
				}
				if (felled != null) {
					felled.felled++;
					felled.run++;
					pay(board, felled, bounty);
				}
				for (BoardSlot slot : BoardPlay.slots(other)) {
					LivingEntity body = BoardPlay.body(board, slot);
					if (slot != felled && body != null && body.distanceToSqr(victim) <= HELPED * HELPED) {
						slot.helped++;
						pay(board, slot, felled == null ? bounty / 2 : 45);
					}
				}
				share(board, victim, other, 50 + 12 * fallen.grown, felled);
				Component who = by == null ? Component.translatable("message.mistinn.board.fell.alone", victim.getDisplayName())
					: Component.translatable("message.mistinn.board.fell", by.getDisplayName(), victim.getDisplayName());
				BoardPlay.tell(board, who.copy().withStyle(ChatFormatting.GRAY));
			}
		}
	}

	/** What there was to learn goes to every place of {@code side} standing near, and to whoever struck the blow wherever they stand. */
	private static void share(final ServerLevel board, final LivingEntity victim, final Side side, final int amount, final @Nullable BoardSlot felled) {
		for (BoardSlot slot : BoardPlay.slots(side)) {
			LivingEntity body = BoardPlay.body(board, slot);
			if (slot == felled || body != null && body.distanceToSqr(victim) <= NEAR * NEAR) {
				learn(board, slot, amount);
			}
		}
	}

	private static void pay(final ServerLevel board, final BoardSlot slot, final int salt) {
		slot.salt += salt;
		if (salt > 0 && slot.hunter != null) {
			ServerPlayer player = board.getServer().getPlayerList().getPlayer(slot.hunter);
			if (player != null) {
				chime(player, SoundEvents.AMETHYST_BLOCK_CHIME, 0.6F, 1.6F);
			}
		}
	}

	/** A sound for one hunter's ears only. */
	private static void chime(final ServerPlayer player, final net.minecraft.sounds.SoundEvent sound, final float volume, final float pitch) {
		player.connection.send(new net.minecraft.network.protocol.game.ClientboundSoundPacket(net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT.wrapAsHolder(sound),
			SoundSource.PLAYERS, player.getX(), player.getY(), player.getZ(), volume, pitch, player.getRandom().nextLong()));
	}

	private static void learn(final ServerLevel board, final BoardSlot slot, final int amount) {
		if (!slot.learn(amount)) {
			return;
		}
		LivingEntity body = BoardPlay.body(board, slot);
		if (body instanceof ServerPlayer player) {
			slot.fit(player, false);
			chime(player, SoundEvents.PLAYER_LEVELUP, 0.5F, 1.2F);
			player.sendSystemMessage(Component.translatable("message.mistinn.board.grown", slot.grown).withStyle(ChatFormatting.GOLD), true);
		} else if (body instanceof BoardPiece piece) {
			piece.refit();
		}
	}
}
