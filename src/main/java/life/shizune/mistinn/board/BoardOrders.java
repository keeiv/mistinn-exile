package life.shizune.mistinn.board;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.net.Synced;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A hunter at the board plays from above, with the pointer: they say where to go and what to strike, and the
 * board does the striking for their place as it does for its own pieces, by the kind's own reach and rest. Here
 * too is what the board shows them of the whole field, which is wider than anything their own client is told of.
 */
public final class BoardOrders {
	/** What a hunter asks of their place. */
	public record OrderPayload(int what, int target, double x, double z) implements CustomPacketPayload {
		public static final int MOVE = 0;
		public static final int STRIKE = 1;
		public static final int STOP = 2;
		public static final int HOME = 3;
		/** The first of the three skills; the other two follow. */
		public static final int SKILL = 4;
		/** The first game's lesson has got as far as fighting: the pawns may come. */
		public static final int TAUGHT = 7;
		/** The first game's lesson has been gone through to its end. */
		public static final int LEARNT = 8;
		public static final Type<OrderPayload> TYPE = new Type<>(Mistinn.id("board_order"));
		public static final StreamCodec<ByteBuf, OrderPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, OrderPayload::what,
			ByteBufCodecs.VAR_INT, OrderPayload::target,
			ByteBufCodecs.DOUBLE, OrderPayload::x,
			ByteBufCodecs.DOUBLE, OrderPayload::z,
			OrderPayload::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/**
	 * The whole field in numbers: who won (0 nobody yet, 1 lamp, 2 bell), whether the pawns are held back, then
	 * every place ({@link #PLACE} numbers each: side, kind, grown, felled, fallen, helped, the body's id or -1, x, z,
	 * how whole in hundredths or -1 while pressed, whether a hunter plays it, salt's worth), then how many posts and
	 * each post, then each pawn, a post or pawn packed into one number.
	 */
	public record Field(List<Integer> numbers) {
		public static final int WON = 0;
		public static final int HELD = 1;
		public static final int PLACES = 2;
		public static final int PLACE = 12;
		public static final Field NONE = new Field(List.of());
		public static final StreamCodec<ByteBuf, Field> STREAM_CODEC = ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list(640)).map(Field::new, Field::numbers);

		public int get(final int which) {
			return which >= 0 && which < this.numbers.size() ? this.numbers.get(which) : 0;
		}

		/** Where the posts begin: the number there is how many, and the pawns follow them to the end. */
		public int posts() {
			return PLACES + PLACE * Board.PIECES * 2;
		}

		public static int pack(final double x, final double z, final int side, final int kind, final int whole) {
			return ((int) Math.round(x) + 128 & 0xFF) << 24 | ((int) Math.round(z) + 128 & 0xFF) << 16 | (side & 1) << 15 | (kind & 7) << 12 | whole & 0x7F;
		}

		public static int x(final int packed) {
			return (packed >>> 24 & 0xFF) - 128;
		}

		public static int z(final int packed) {
			return (packed >>> 16 & 0xFF) - 128;
		}

		public static int side(final int packed) {
			return packed >>> 15 & 1;
		}

		public static int kind(final int packed) {
			return packed >>> 12 & 7;
		}

		public static int whole(final int packed) {
			return packed & 0x7F;
		}
	}

	/** Told to the hunter's own client; never saved. */
	public static final AttachmentType<Field> FIELD = Synced.of(AttachmentRegistry.<Field>create(Mistinn.id("board_field"), builder -> builder
		.syncWith(Field.STREAM_CODEC, AttachmentSyncPredicate.targetOnly())), Field.STREAM_CODEC, Synced.Reach.SELF);

	/** How many games a hunter has got up from: the first one is taught, the ones after only hinted at. */
	public static final AttachmentType<Integer> GAMES = Synced.of(AttachmentRegistry.<Integer>create(Mistinn.id("board_games"), builder -> builder
		.persistent(Codec.INT)
		.copyOnDeath()
		.syncWith(ByteBufCodecs.VAR_INT, AttachmentSyncPredicate.targetOnly())), ByteBufCodecs.VAR_INT, Synced.Reach.SELF);

	/** How long a hunter stands still to be taken back to their own court. */
	public static final int HOMING = 80;
	/** Ticks they have to come to a stand once they have asked for home. */
	private static final int SETTLES = 10;
	/** The longest the pawns are held back for a first game's lesson. */
	private static final int HOLD = 1500;
	private static final java.util.Set<java.util.UUID> LEARNT = new java.util.HashSet<>();
	private static int won;
	private static long heldUntil;
	/** Nothing on the board is further from a hunter than this: a point asked for beyond it is not a point on the board. */
	private static final double ASKED_REACH = 256.0;

	private BoardOrders() {
	}

	static void register() {
		PayloadTypeRegistry.serverboundPlay().register(OrderPayload.TYPE, OrderPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(OrderPayload.TYPE, (payload, context) -> order(context.player(), payload));
		// at the board a hunter strikes only through their place, at its own reach and pace; a swing of their own lands nothing
		AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> BoardService.playing(player) ? InteractionResult.FAIL : InteractionResult.PASS);
	}

	/** A game begins: nobody has won it, and a hunter alone at their first game is given time before the pawns come. */
	static void begin(final BoardGame game, final @Nullable ServerPlayer host, final long now) {
		won = 0;
		LEARNT.clear();
		boolean first = game.mode == Board.Mode.ALONE && host != null && host.getAttachedOrElse(GAMES, 0) == 0;
		heldUntil = first ? now + HOLD : 0L;
	}

	/** Whether the pawns are held back just now. */
	static boolean held(final long now) {
		return now < heldUntil;
	}

	/** The game is decided: every hunter is told which way, at once. */
	static void decided(final ServerLevel board, final Board.Side side) {
		won = side.ordinal() + 1;
		show(board);
	}

	/**
	 * A hunter got up from a game. It counts as one played if they were sat at it when it was decided, or if they went
	 * through the whole lesson: someone who sat down and got straight up again is taught from the start next time.
	 */
	static void played(final ServerPlayer player, final boolean decided) {
		if (decided || LEARNT.remove(player.getUUID())) {
			player.setAttached(GAMES, player.getAttachedOrElse(GAMES, 0) + 1);
		}
	}

	private static void order(final ServerPlayer player, final OrderPayload asked) {
		BoardSlot slot = BoardPlay.slotOf(player);
		if (slot == null || !BoardService.playing(player) || !(player.level() instanceof ServerLevel board) || !Board.is(board)) {
			return;
		}
		if (asked.what() == OrderPayload.TAUGHT) {
			heldUntil = 0L;
			return;
		}
		if (asked.what() == OrderPayload.LEARNT) {
			LEARNT.add(player.getUUID());
			return;
		}
		if (BoardService.pressed(player)) {
			return;
		}
		slot.homeAt = 0L;
		switch (asked.what()) {
			case OrderPayload.MOVE, OrderPayload.STOP -> slot.target = -1;
			case OrderPayload.STRIKE -> slot.target = board.getEntity(asked.target()) instanceof LivingEntity foe && BoardUnit.foes(player, foe) ? foe.getId() : -1;
			case OrderPayload.HOME -> {
				slot.target = -1;
				slot.homeAt = BoardPlay.now() + HOMING;
				slot.homeFrom = player.position();
			}
			default -> {
				int which = asked.what() - OrderPayload.SKILL;
				if (which >= 0 && which < BoardSkill.COUNT && onBoard(player, asked)
					&& BoardSkill.cast(board, player, slot, which, new Vec3(asked.x(), player.getY(), asked.z()))) {
					BoardTable.tell(board, player, slot);
				}
			}
		}
	}

	/** Whether a point asked for is somewhere a hunter on the board could be pointing. */
	private static boolean onBoard(final ServerPlayer player, final OrderPayload asked) {
		return Double.isFinite(asked.x()) && Double.isFinite(asked.z())
			&& Math.abs(asked.x() - player.getX()) <= ASKED_REACH && Math.abs(asked.z() - player.getZ()) <= ASKED_REACH;
	}

	/** A blow lands on a hunter's place: less for its coat and for what was laid on it. Gives whether the place is worn to nothing. */
	static boolean struck(final ServerPlayer player, final net.minecraft.world.damagesource.DamageSource source, final float amount) {
		BoardSlot slot = BoardPlay.slotOf(player);
		if (slot == null || !(player.level() instanceof ServerLevel board)) {
			return false;
		}
		double coat = Math.min(20.0, slot.kind.armour + 2.5 * slot.bought[BoardSlot.Buy.COAT.ordinal()]);
		// a hunter is one against a board that never tires: their place gives a quarter less than a piece would
		// and a pawn's blow on a hunter is half a blow: a hunter learning the board stands in the middle of a wave more than a piece would
		slot.life -= amount * (source.getEntity() instanceof BoardPawn ? 0.5F : 1.0F) * 0.75F * (float) (1.0 - coat * 0.04) * BoardSkill.ward(player);
		slot.struckAt = BoardPlay.now();
		BoardPlay.struck(player, source.getEntity());
		board.broadcastDamageEvent(player, source);
		if (slot.life > 0.0F) {
			BoardTable.tell(board, player, slot);
			return false;
		}
		slot.life = slot.lifeMost();
		slot.target = -1;
		return true;
	}

	/**
	 * A hunter's blow on something of the other side. On another hunter it goes straight to their place: hunters
	 * cannot hurt one another anywhere else in the world, and the world's rule for that would stop it here too.
	 */
	static void hit(final ServerLevel board, final ServerPlayer by, final LivingEntity foe, final float amount) {
		if (foe instanceof ServerPlayer hunter) {
			BoardService.wear(hunter, by.damageSources().playerAttack(by), amount);
		} else {
			foe.hurtServer(board, by.damageSources().playerAttack(by), amount);
		}
	}

	/** One tick of a hunter's place: the blow they asked for, if it is in reach and rested; the way home, if they stand for it. */
	static void tick(final ServerLevel board, final ServerPlayer player, final BoardSlot slot) {
		if (BoardService.pressed(player) || !player.isAlive()) {
			slot.target = -1;
			slot.homeAt = 0L;
			return;
		}
		long now = BoardPlay.now();
		if (slot.homeAt != 0L) {
			if (slot.homeAt - now > HOMING - SETTLES) {
				// still sliding from the run they were in: it is where they come to rest that counts
				slot.homeFrom = player.position();
			}
			if (player.position().distanceToSqr(slot.homeFrom) > 0.5 || now - slot.struckAt < 10) {
				slot.homeAt = 0L;
			} else if (now >= slot.homeAt) {
				slot.homeAt = 0L;
				BlockPos at = BoardGround.press(slot.side, slot.index);
				player.teleportTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
				board.playSound(null, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, SoundEvents.CALCITE_PLACE, SoundSource.PLAYERS, 1.0F, 0.7F);
			} else if (now % 4 == 0) {
				board.sendParticles(ParticleTypes.WHITE_ASH, player.getX(), player.getY() + 1.0, player.getZ(), 10, 0.4, 0.8, 0.4, 0.0);
			}
			return;
		}
		if (slot.target < 0 || now < slot.nextBlow) {
			return;
		}
		if (!(board.getEntity(slot.target) instanceof LivingEntity foe) || !foe.isAlive() || !BoardUnit.foes(player, foe)
			|| foe instanceof ServerPlayer other && BoardService.pressed(other)) {
			slot.target = -1;
			return;
		}
		BoardSlot.Kind kind = slot.kind;
		if (player.distanceTo(foe) > kind.reach + foe.getBbWidth() * 0.5 + 0.6) {
			return;
		}
		slot.nextBlow = now + kind.rest;
		player.swing(InteractionHand.MAIN_HAND, net.minecraft.world.item.component.SwingAnimation.DEFAULT, true);
		if (kind.ranged()) {
			BoardPlay.bolt(board, player.getEyePosition(), foe.getBoundingBox().getCenter(), slot.side);
			board.playSound(null, player.getX(), player.getY(), player.getZ(), kind == BoardSlot.Kind.GUN ? SoundEvents.FIREWORK_ROCKET_BLAST : SoundEvents.ARROW_SHOOT,
				SoundSource.PLAYERS, kind == BoardSlot.Kind.GUN ? 1.4F : 0.9F, kind == BoardSlot.Kind.GUN ? 0.6F : 1.0F);
		} else {
			board.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_ATTACK_STRONG, SoundSource.PLAYERS, 0.8F, 1.0F);
		}
		hit(board, player, foe, BoardSkill.blow(player, slot));
	}

	/** Tells every hunter at the board how the whole field stands. */
	static void show(final ServerLevel board) {
		List<Integer> numbers = new ArrayList<>(256);
		numbers.add(won);
		numbers.add(held(BoardPlay.now()) ? 1 : 0);
		for (BoardSlot slot : BoardPlay.SLOTS) {
			LivingEntity body = BoardPlay.body(board, slot);
			boolean stands = body != null && body.isAlive() && !(body instanceof ServerPlayer player && BoardService.pressed(player));
			numbers.add(slot.side.ordinal());
			numbers.add(slot.kind.ordinal());
			numbers.add(slot.grown);
			numbers.add(slot.felled);
			numbers.add(slot.fallen);
			numbers.add(slot.helped);
			numbers.add(body == null ? -1 : body.getId());
			numbers.add(body == null ? 0 : (int) Math.round(body.getX()));
			numbers.add(body == null ? 0 : (int) Math.round(body.getZ()));
			numbers.add(stands ? Math.round(100.0F * BoardSlot.life(body) / Math.max(1.0F, BoardSlot.most(body))) : -1);
			numbers.add(slot.hunter != null ? 1 : 0);
			numbers.add(slot.worth());
		}
		List<Integer> posts = new ArrayList<>();
		for (BoardPost post : BoardPlay.POSTS) {
			if (post.isAlive()) {
				posts.add(Field.pack(post.getX(), post.getZ(), post.side().ordinal(), post.kind().ordinal(), Math.round(100.0F * post.getHealth() / post.getMaxHealth())));
			}
		}
		numbers.add(posts.size());
		numbers.addAll(posts);
		for (Board.Side side : Board.Side.values()) {
			for (LivingEntity unit : BoardPlay.units(side)) {
				if (unit instanceof BoardPawn pawn && pawn.isAlive() && numbers.size() < 600) {
					numbers.add(Field.pack(pawn.getX(), pawn.getZ(), side.ordinal(), 0, 100));
				}
			}
		}
		Field field = new Field(List.copyOf(numbers));
		for (ServerPlayer player : board.players()) {
			if (BoardService.side(player) != null) {
				player.setAttached(FIELD, field);
			}
		}
	}
}
