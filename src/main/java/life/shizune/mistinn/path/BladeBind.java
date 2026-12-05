package life.shizune.mistinn.path;

import io.netty.buffer.ByteBuf;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.net.Synced;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/**
 * 鎖刃: in a practice fight, the one who was trained whole catches the hunter's blade on their own and holds it there,
 * edge on edge. Neither can strike. What the other body does next is asked of the hunter a few times over, each to be
 * answered with the key that already does that thing (a blow, a guard, a roll) before the pressure tells. Answered
 * every time, the blade is turned off and the hunter cuts into the opening; answered wrongly, the blade is wrenched
 * aside and they are cut; not answered, they are borne down onto their back. The server asks, keeps the time and
 * settles it once; the client only shows what it is told and says which key was pressed.
 */
public final class BladeBind {
	/** What is asked: lean into it, roll the edge off, or step off the line. */
	public static final int PUSH = 0;
	public static final int TURN = 1;
	public static final int SLIP = 2;
	public static final int KEYS = 3;

	/** How it stands: still held, or how it went. */
	public static final int HELD = 0;
	public static final int BROKEN = 1;
	public static final int CUT = 2;
	public static final int HEAVED = 3;
	public static final int LET_GO = 4;

	/** Ticks from an asking before an answer counts: a key already down when it is asked answers nothing. */
	public static final int OPEN = 3;
	/** Ticks the hunter is still in it after it is settled, while what came of it is played out, and the tick their own cut lands. */
	public static final int AFTER = 14;
	public static final int COUNTER_AT = 6;
	/** How far apart the two stand while it is held, in blocks, and how far apart ends it. */
	public static final double GAP = 1.35;
	public static final double BROKEN_OFF = 4.5;
	private static final Identifier HOLD = Mistinn.id("blade_bind");

	/**
	 * The terms it is fought on: how many times it is asked, how long each asking waits, how long before it is tried
	 * again, and what a wrong answer, no answer, and the hunter's own cut take.
	 */
	public record Terms(int asks, int window, int cooldown, float cut, float heave, float counter) {
		/** 切磋. */
		public static final Terms SPAR = new Terms(3, 18, 420, 9.0F, 5.0F, 22.0F);
		/** 夢魘. */
		public static final Terms NIGHTMARE = new Terms(4, 11, 300, 14.0F, 8.0F, 22.0F);

		/** The longest it can be held, in ticks. */
		public int most() {
			return this.asks * (this.window + 1) + 4;
		}
	}

	/**
	 * Since when (game time; once settled, since it was settled), which holding this is, who holds them (an entity
	 * id), what is asked each time (two bits each), how many times, which asking it has come to and since when, how
	 * long each waits, how long the asking before had waited when it was answered, how it stands, and the way the hunter
	 * faces across the blades.
	 */
	public record State(long since, int serial, int by, int keys, int asks, int index, long asked, int window, int waited, int outcome, float yaw) {
		public static final StreamCodec<ByteBuf, State> STREAM_CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_LONG, State::since,
			ByteBufCodecs.VAR_INT, State::serial,
			ByteBufCodecs.VAR_INT, State::by,
			ByteBufCodecs.VAR_INT, State::keys,
			ByteBufCodecs.VAR_INT, State::asks,
			ByteBufCodecs.VAR_INT, State::index,
			ByteBufCodecs.VAR_LONG, State::asked,
			ByteBufCodecs.VAR_INT, State::window,
			ByteBufCodecs.VAR_INT, State::waited,
			ByteBufCodecs.VAR_INT, State::outcome,
			ByteBufCodecs.FLOAT, State::yaw,
			State::new);

		/** What the asking at this place wants. */
		public int key(final int at) {
			return this.keys >> at * 2 & 3;
		}

		/** What is wanted now. */
		public int wanted() {
			return this.key(this.index);
		}

		State next(final long now) {
			return new State(this.since, this.serial, this.by, this.keys, this.asks, this.index + 1, now, this.window, (int) (now - this.asked), this.outcome, this.yaw);
		}

		State ended(final long now, final int how) {
			return new State(now, this.serial, this.by, this.keys, this.asks, this.index, this.asked, this.window, this.waited, how, this.yaw);
		}
	}

	/** What an answer comes to. */
	public enum Verdict {
		/** Not an answer to anything being asked: nothing happens. */
		IGNORED,
		/** Right, and more is asked. */
		ANSWERED,
		/** Right, and it was the last. */
		BROKEN,
		/** Wrong. */
		CUT
	}

	/** Sent to everyone, so that both bodies are drawn in it. Never saved: a hunter who comes back is out of it. */
	public static final AttachmentType<State> STATE = Synced.of(AttachmentRegistry.<State>builder()
		.syncWith(State.STREAM_CODEC, AttachmentSyncPredicate.all())
		.buildAndRegister(Mistinn.id("blade_bind")), State.STREAM_CODEC, Synced.Reach.ALL);

	/** The hunter's answer: which holding, which asking, and what they did. */
	public record AnswerPayload(int serial, int index, int key) implements CustomPacketPayload {
		public static final Type<AnswerPayload> TYPE = new Type<>(Mistinn.id("blade_bind_answer"));
		public static final StreamCodec<ByteBuf, AnswerPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, AnswerPayload::serial,
			ByteBufCodecs.VAR_INT, AnswerPayload::index,
			ByteBufCodecs.VAR_INT, AnswerPayload::key,
			AnswerPayload::new);

		@Override
		public Type<AnswerPayload> type() {
			return TYPE;
		}
	}

	/** Counts of how each holding went, by outcome, and of answers that came to nothing (for tests). */
	public static final int[] SETTLED = new int[LET_GO + 1];
	public static int ignored;
	private static int serials;

	private BladeBind() {
	}

	public static void register() {
		PayloadTypeRegistry.serverboundPlay().register(AnswerPayload.TYPE, AnswerPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(AnswerPayload.TYPE,
			(payload, context) -> answer(context.player(), payload.serial(), payload.index(), payload.key()));
		ServerTickEvents.END_SERVER_TICK.register(BladeBind::tick);
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> settle(handler.getPlayer(), LET_GO));
	}

	public static boolean is(final @Nullable Entity entity) {
		return entity instanceof Player player && player.hasAttached(STATE);
	}

	public static @Nullable State get(final Player player) {
		return player.getAttached(STATE);
	}

	/** Whether this hunter is held, not yet settled, by this one. */
	public static boolean holds(final Player player, final Entity by) {
		State state = get(player);
		return state != null && state.outcome() == HELD && state.by() == by.getId();
	}

	/**
	 * What this answer comes to, given how it stands now. Only an answer to this holding's present asking, with a key
	 * there is, inside its time, comes to anything; whatever else arrives (twice, late, early, for another holding,
	 * after it was settled, nonsense) is nothing, and is never a wrong answer.
	 */
	public static Verdict judge(final @Nullable State state, final long now, final int serial, final int index, final int key) {
		if (state == null || state.outcome() != HELD || serial != state.serial() || index != state.index() || key < 0 || key >= KEYS) {
			return Verdict.IGNORED;
		}
		long waited = now - state.asked();
		if (waited < OPEN || waited > state.window()) {
			return Verdict.IGNORED;
		}
		if (key != state.wanted()) {
			return Verdict.CUT;
		}
		return state.index() + 1 >= state.asks() ? Verdict.BROKEN : Verdict.ANSWERED;
	}

	/** Whether the present asking has waited long enough without an answer. */
	public static boolean due(final @Nullable State state, final long now) {
		return state != null && state.outcome() == HELD && now - state.asked() > state.window();
	}

	/** What is asked, each time: never the same thing twice running. */
	public static int asked(final RandomSource random, final int asks) {
		int keys = 0;
		int last = -1;
		for (int i = 0; i < asks; i++) {
			int key = random.nextInt(KEYS);
			if (key == last) {
				key = (key + 1 + random.nextInt(KEYS - 1)) % KEYS;
			}
			keys |= key << i * 2;
			last = key;
		}
		return keys;
	}

	/** Whether this hunter's blade can be caught now: on their feet, alive, not already held. */
	public static boolean can(final ServerPlayer player) {
		return player.isAlive() && !player.isSpectator() && !player.isCreative() && !is(player) && !Floored.is(player)
			&& !life.shizune.mistinn.team.DownService.isDown(player);
	}

	/** Catches their blade; false when it cannot be. Whatever they were doing is broken off. */
	public static boolean engage(final ServerPlayer player, final Entity by, final Terms terms) {
		return engage(player, by, terms, asked(player.getRandom(), terms.asks()));
	}

	/** {@link #engage(ServerPlayer, Entity, Terms)}, asking exactly these things. */
	public static boolean engage(final ServerPlayer player, final Entity by, final Terms terms, final int keys) {
		if (!can(player)) {
			return false;
		}
		long now = player.level().getGameTime();
		double dx = by.getX() - player.getX();
		double dz = by.getZ() - player.getZ();
		float yaw = dx * dx + dz * dz < 1.0E-4 ? player.getYRot() : (float) Math.toDegrees(Math.atan2(-dx, dz));
		player.setAttached(STATE, new State(now, ++serials, by.getId(), keys, terms.asks(), 0, now, terms.window(), 0, HELD, yaw));
		hold(player, true);
		player.setSprinting(false);
		player.stopUsingItem();
		life.shizune.mistinn.weapon.HeavyService.breakCharge(player);
		life.shizune.mistinn.medical.TreatmentService.interrupt(player);
		player.level().playSound(null, player.blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 0.55F, 1.7F);
		return true;
	}

	/** The hunter's answer, as it arrived. */
	public static void answer(final ServerPlayer player, final int serial, final int index, final int key) {
		State state = get(player);
		long now = player.level().getGameTime();
		switch (judge(state, now, serial, index, key)) {
			case IGNORED -> ignored++;
			case ANSWERED -> {
				player.setAttached(STATE, state.next(now));
				player.level().playSound(null, player.blockPosition(), SoundEvents.TRIDENT_HIT, SoundSource.PLAYERS, 0.7F, 1.5F + 0.12F * index);
			}
			case BROKEN -> settle(player, BROKEN);
			case CUT -> settle(player, CUT);
		}
	}

	/**
	 * Settles it, once: what stands is changed first, so that nothing that follows from it (a blow, a fall, another
	 * answer in the same tick) can settle it again. False when there was nothing to settle.
	 */
	public static boolean settle(final ServerPlayer player, final int how) {
		State state = get(player);
		if (state == null || state.outcome() != HELD) {
			return false;
		}
		// what came of it is played out with them still in it; only let go, nothing holds them at once
		if (how != LET_GO) {
			player.setAttached(STATE, state.ended(player.level().getGameTime(), how));
		} else {
			free(player);
		}
		SETTLED[how]++;
		if (player.level() instanceof ServerLevel level && level.getEntity(state.by()) instanceof RustApostle apostle && apostle.isAlive()) {
			apostle.bind.settled(level, player, how);
		}
		return true;
	}

	private static void free(final ServerPlayer player) {
		player.removeAttached(STATE);
		hold(player, false);
	}

	private static void tick(final MinecraftServer server) {
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			State state = get(player);
			if (state == null) {
				continue;
			}
			long now = player.level().getGameTime();
			RustApostle holder = player.level().getEntity(state.by()) instanceof RustApostle apostle && apostle.isAlive() ? apostle : null;
			// a practice fight that is over holds nobody, however it stood
			if (life.shizune.mistinn.duel.DuelService.practice(player.level())
				&& life.shizune.mistinn.duel.DuelService.state(player).phase() != life.shizune.mistinn.duel.DuelService.FIGHT) {
				if (!settle(player, LET_GO)) {
					free(player);
				}
				continue;
			}
			if (state.outcome() != HELD) {
				// what came of it, played out: their cut lands on the tick it lands, and then nothing holds them
				if (state.outcome() == BROKEN && now - state.since() == COUNTER_AT && holder != null && player.isAlive()) {
					holder.bind.countered((ServerLevel) player.level(), player);
				}
				if (now - state.since() >= AFTER || !player.isAlive() || holder == null) {
					free(player);
				}
				continue;
			}
			// dead, down, or the one who holds them gone, fallen or no longer at it: nothing is held any more
			boolean gone = !player.isAlive() || life.shizune.mistinn.team.DownService.isDown(player) || holder == null || !holder.bind.holding()
				|| holder.distanceToSqr(player) > BROKEN_OFF * BROKEN_OFF;
			if (gone) {
				settle(player, LET_GO);
			} else if (due(state, now)) {
				settle(player, HEAVED);
			} else {
				player.setSprinting(false);
				player.setDeltaMovement(0.0, Math.min(0.0, player.getDeltaMovement().y), 0.0);
			}
		}
	}

	private static void hold(final ServerPlayer player, final boolean held) {
		for (net.minecraft.core.Holder<Attribute> attribute : java.util.List.of(Attributes.MOVEMENT_SPEED, Attributes.JUMP_STRENGTH)) {
			AttributeInstance instance = player.getAttribute(attribute);
			if (instance == null) {
				continue;
			}
			if (held) {
				instance.addOrUpdateTransientModifier(new AttributeModifier(HOLD, -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
			} else {
				instance.removeModifier(HOLD);
			}
		}
	}
}
