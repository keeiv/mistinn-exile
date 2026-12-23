package life.shizune.mistinn.path;

import io.netty.buffer.ByteBuf;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.net.Synced;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/**
 * 倒された: a hunter put on their back by a blow that carries the whole body with it. For as long as it lasts they
 * lie where they fell: no step, no swing, no roll, nothing taken from a pocket. Then they get up, of themselves, and
 * for a moment after nothing puts them down again. It is not being downed ({@code DownService}): nobody need come.
 */
public final class Floored {
	/** Ticks going over onto the back, and ticks getting up again, both inside the whole. */
	public static final int FALL_TICKS = 8;
	public static final int RISE_TICKS = 10;
	/** Ticks after getting up in which nothing puts them down again. */
	public static final int GRACE = 30;
	private static final Identifier HOLD = Mistinn.id("floored");

	/** How far behind their feet the middle of a hunter lying on their back is, in blocks: where one who stands on them stands. */
	public static final double MIDDLE = 0.2;
	/** How far in front of them one who brings them down is as it lands, and how high one stood on them stands. */
	public static final double REACHED = 0.9;
	public static final double ON_THEM = 0.35;

	/**
	 * Since when (game time), for how long, who did it (an entity id), whether that one is standing over them, and
	 * the way they faced as they went over: they lie back from their feet along it, whichever way they look after.
	 */
	public record State(long since, int ticks, int by, boolean pinned, float yaw) {
		public static final StreamCodec<ByteBuf, State> STREAM_CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_LONG, State::since,
			ByteBufCodecs.VAR_INT, State::ticks,
			ByteBufCodecs.VAR_INT, State::by,
			ByteBufCodecs.BOOL, State::pinned,
			ByteBufCodecs.FLOAT, State::yaw,
			State::new);
	}

	/** Sent to everyone, so that they are drawn lying. Never saved: a hunter who comes back is on their feet. */
	public static final AttachmentType<State> STATE = Synced.of(AttachmentRegistry.<State>create(Mistinn.id("floored"), builder -> builder
		.syncWith(State.STREAM_CODEC, AttachmentSyncPredicate.all())), State.STREAM_CODEC, Synced.Reach.ALL);

	/** The game time each hunter was last back on their feet. */
	private static final Map<UUID, Long> ROSE = new HashMap<>();

	private Floored() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(Floored::tick);
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> ROSE.remove(handler.getPlayer().getUUID()));
		AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> helpless(player) ? InteractionResult.FAIL : InteractionResult.PASS);
		AttackBlockCallback.EVENT.register((player, level, hand, pos, direction) -> helpless(player) ? InteractionResult.FAIL : InteractionResult.PASS);
		UseItemCallback.EVENT.register((player, level, hand) -> helpless(player) ? InteractionResult.FAIL : InteractionResult.PASS);
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> helpless(player) ? InteractionResult.FAIL : InteractionResult.PASS);
		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> helpless(player) ? InteractionResult.FAIL : InteractionResult.PASS);
	}

	public static boolean is(final @Nullable Entity entity) {
		return entity instanceof Player player && player.hasAttached(STATE);
	}

	/** Whether they can do nothing of their own now: on their back, or their blade held. */
	public static boolean helpless(final @Nullable Entity entity) {
		return is(entity) || BladeBind.is(entity);
	}

	/**
	 * Whether their body is not their own to move: any of that, down, or held in a finisher. They neither roll, slide, guard
	 * nor cast; a light blow struck from inside a finisher is still theirs, for the one holding them may yet fall to it.
	 */
	public static boolean bound(final Player player) {
		return helpless(player) || life.shizune.mistinn.team.DownService.isDown(player) || life.shizune.mistinn.enemy.ExecutionService.gripped(player);
	}

	public static @Nullable State get(final Player player) {
		return player.getAttached(STATE);
	}

	/** Whether this hunter can be put down now: on their feet, alive, and not only just up. */
	public static boolean can(final ServerPlayer player) {
		Long rose = ROSE.get(player.getUUID());
		if (life.shizune.mistinn.duel.DuelService.practice(player.level()) && life.shizune.mistinn.duel.DuelService.state(player).phase() == life.shizune.mistinn.duel.DuelService.RESULT) {
			// the blow that would have floored them has lost them the fight
			return false;
		}
		return player.isAlive() && !player.isSpectator() && !player.isCreative() && !is(player) && !life.shizune.mistinn.team.DownService.isDown(player)
			&& (rose == null || player.level().getGameTime() - rose >= GRACE);
	}

	/** Puts them on their back for {@code ticks}; false when they cannot be. Whatever they were doing is broken off. */
	public static boolean floor(final ServerPlayer player, final Entity by, final int ticks, final boolean pinned) {
		if (!can(player)) {
			return false;
		}
		// they go over backwards, away from the one who did it
		double dx = by.getX() - player.getX();
		double dz = by.getZ() - player.getZ();
		float yaw = dx * dx + dz * dz < 1.0E-4 ? player.getYRot() : (float) Math.toDegrees(Math.atan2(-dx, dz));
		player.setAttached(STATE, new State(player.level().getGameTime(), Math.max(FALL_TICKS + RISE_TICKS, ticks), by.getId(), pinned, yaw));
		hold(player, true);
		player.setSprinting(false);
		player.stopRiding();
		player.stopUsingItem();
		life.shizune.mistinn.body.Hands.free(player);
		return true;
	}

	/**
	 * Sends one already going over back along the floor, away from whoever did it, at {@code speed} blocks a tick; the
	 * ground takes it off them again within a little more than that many blocks.
	 */
	public static void thrown(final ServerPlayer player, final double speed) {
		State state = get(player);
		if (state == null) {
			return;
		}
		float angle = state.yaw() * net.minecraft.util.Mth.DEG_TO_RAD;
		player.setDeltaMovement(net.minecraft.util.Mth.sin(angle) * speed, 0.0, -net.minecraft.util.Mth.cos(angle) * speed);
		player.syncVelocity = true;
	}

	/** Leaves them lying for at least {@code ticks} more from now, when whoever stands over them needs longer. */
	public static void keep(final ServerPlayer player, final int ticks) {
		State state = get(player);
		if (state == null) {
			return;
		}
		int until = (int) (player.level().getGameTime() - state.since()) + ticks;
		if (until > state.ticks()) {
			player.setAttached(STATE, new State(state.since(), until, state.by(), state.pinned(), state.yaw()));
		}
	}

	/** Where the middle of them lies: on the ground behind their feet, where one standing on them puts a foot. */
	public static net.minecraft.world.phys.Vec3 middle(final Player player, final State state) {
		return behind(player.position(), state, MIDDLE, 0.0);
	}

	/**
	 * Where one who brought them down is, tick by tick: against the front of them as it lands, riding them down as
	 * they go over, and then stood on the middle of them, that much higher than the ground.
	 */
	public static net.minecraft.world.phys.Vec3 over(final Player player, final State state) {
		return over(player.position(), state, player.level().getGameTime() - state.since());
	}

	/** {@link #over(Player, State)} for a hunter whose feet are here, this many ticks after they were brought down. */
	public static net.minecraft.world.phys.Vec3 over(final net.minecraft.world.phys.Vec3 feet, final State state, final float elapsed) {
		float down = Math.clamp(elapsed / FALL_TICKS, 0.0F, 1.0F);
		return behind(feet, state, -REACHED + (REACHED + MIDDLE) * down, ON_THEM * down);
	}

	private static net.minecraft.world.phys.Vec3 behind(final net.minecraft.world.phys.Vec3 feet, final State state, final double back, final double up) {
		float angle = state.yaw() * ((float) Math.PI / 180.0F);
		return feet.add(Math.sin(angle) * back, up, -Math.cos(angle) * back);
	}

	/** Ticks until they are on their feet again, 0 when they are. */
	public static int left(final Player player) {
		State state = get(player);
		return state == null ? 0 : Math.max(0, (int) (state.since() + state.ticks() - player.level().getGameTime()));
	}

	/** Up at once: the fight is over, or they are gone from it. */
	public static void release(final ServerPlayer player) {
		if (player.removeAttached(STATE) != null) {
			hold(player, false);
			ROSE.put(player.getUUID(), player.level().getGameTime());
		}
	}

	private static void tick(final MinecraftServer server) {
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			State state = get(player);
			if (state == null) {
				continue;
			}
			// dead, gone down for good, or the one who did it gone: nothing holds them any more
			boolean over = !player.isAlive() || life.shizune.mistinn.team.DownService.isDown(player)
				|| player.level().getGameTime() - state.since() >= state.ticks();
			if (over) {
				release(player);
			} else if (player.level().getGameTime() - state.since() >= FALL_TICKS) {
				// thrown as far as the blow threw them, then still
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

	/**
	 * How far onto their back they are drawn, 0 standing to 1 lying, at this many ticks into a floor of {@code ticks}:
	 * over quickly, lying, and up again at the end.
	 */
	public static float lying(final float at, final int ticks) {
		if (at < FALL_TICKS) {
			return Math.clamp(at / FALL_TICKS, 0.0F, 1.0F);
		}
		return Math.clamp((ticks - at) / RISE_TICKS, 0.0F, 1.0F);
	}
}
