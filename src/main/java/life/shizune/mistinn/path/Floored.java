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

	/** Since when (game time), for how long, who did it (an entity id), and whether that one is standing over them. */
	public record State(long since, int ticks, int by, boolean pinned) {
		public static final StreamCodec<ByteBuf, State> STREAM_CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_LONG, State::since,
			ByteBufCodecs.VAR_INT, State::ticks,
			ByteBufCodecs.VAR_INT, State::by,
			ByteBufCodecs.BOOL, State::pinned,
			State::new);
	}

	/** Sent to everyone, so that they are drawn lying. Never saved: a hunter who comes back is on their feet. */
	public static final AttachmentType<State> STATE = Synced.of(AttachmentRegistry.<State>builder()
		.syncWith(State.STREAM_CODEC, AttachmentSyncPredicate.all())
		.buildAndRegister(Mistinn.id("floored")), State.STREAM_CODEC, Synced.Reach.ALL);

	/** The game time each hunter was last back on their feet. */
	private static final Map<UUID, Long> ROSE = new HashMap<>();

	private Floored() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(Floored::tick);
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> ROSE.remove(handler.getPlayer().getUUID()));
		AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> is(player) ? InteractionResult.FAIL : InteractionResult.PASS);
		AttackBlockCallback.EVENT.register((player, level, hand, pos, direction) -> is(player) ? InteractionResult.FAIL : InteractionResult.PASS);
		UseItemCallback.EVENT.register((player, level, hand) -> is(player) ? InteractionResult.FAIL : InteractionResult.PASS);
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> is(player) ? InteractionResult.FAIL : InteractionResult.PASS);
		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> is(player) ? InteractionResult.FAIL : InteractionResult.PASS);
	}

	public static boolean is(final @Nullable Entity entity) {
		return entity instanceof Player player && player.hasAttached(STATE);
	}

	public static @Nullable State get(final Player player) {
		return player.getAttached(STATE);
	}

	/** Whether this hunter can be put down now: on their feet, alive, and not only just up. */
	public static boolean can(final ServerPlayer player) {
		Long rose = ROSE.get(player.getUUID());
		return player.isAlive() && !player.isSpectator() && !player.isCreative() && !is(player) && !life.shizune.mistinn.team.DownService.isDown(player)
			&& (rose == null || player.level().getGameTime() - rose >= GRACE);
	}

	/** Puts them on their back for {@code ticks}; false when they cannot be. Whatever they were doing is broken off. */
	public static boolean floor(final ServerPlayer player, final Entity by, final int ticks, final boolean pinned) {
		if (!can(player)) {
			return false;
		}
		player.setAttached(STATE, new State(player.level().getGameTime(), Math.max(FALL_TICKS + RISE_TICKS, ticks), by.getId(), pinned));
		hold(player, true);
		player.setSprinting(false);
		player.stopUsingItem();
		life.shizune.mistinn.medical.TreatmentService.interrupt(player);
		return true;
	}

	/** Leaves them lying for at least {@code ticks} more from now, when whoever stands over them needs longer. */
	public static void keep(final ServerPlayer player, final int ticks) {
		State state = get(player);
		if (state == null) {
			return;
		}
		int until = (int) (player.level().getGameTime() - state.since()) + ticks;
		if (until > state.ticks()) {
			player.setAttached(STATE, new State(state.since(), until, state.by(), state.pinned()));
		}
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
