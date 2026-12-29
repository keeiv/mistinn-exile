package life.shizune.mistinn.hunt;

import io.netty.buffer.ByteBuf;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.living.LivingBeast;
import life.shizune.mistinn.living.Shots;
import life.shizune.mistinn.living.Touch;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A great beast is far bigger than the box it stands in: its head, tail, wings and claws reach well past it. A swing
 * that meets none of the box but one of its parts ({@link GreatBeast#boxes}) still lands: the hunter's side sees the part
 * under the crosshair and says so ({@link Payload}), and this side checks the line from the hunter's eyes again before
 * the blow is struck.
 *
 * <p>One with a living body in it ({@link LivingBeast}) never holds its head still. A swing at it has the breadth a blade
 * has: it lands on what it passes, not only on what is under the very middle of the crosshair, and on the part it was seen
 * to land on.
 */
public final class BeastReach {
	/** How much farther this side lets the line run than the hunter's own reach, for the time the word took. */
	public static final double SLACK = 1.0;

	/** How far beside the way a hunter looks a swing still lands on a living body, in degrees, and how much more this side allows for the time the word took. */
	public static final double WIDE = 38.0;
	private static final double WIDER = 30.0;
	/** How much of a wall may stand before what is struck: a head laid on the ground is a little way into it. */
	private static final double GRAZES = 0.6;

	/** A beast a swing would meet now, and which box of it, or -1 where that is worked out on the other side. */
	public record Aim(GreatBeast beast, int box) {
	}

	/** A hunter's swing met this beast's part, past its box. */
	public record Payload(int beast, int box) implements CustomPacketPayload {
		public static final Type<Payload> TYPE = new Type<>(Mistinn.id("beast_reach"));
		public static final StreamCodec<ByteBuf, Payload> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Payload::beast, ByteBufCodecs.VAR_INT, Payload::box,
			Payload::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	private BeastReach() {
	}

	public static void register() {
		PayloadTypeRegistry.serverboundPlay().register(Payload.TYPE, Payload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Payload.TYPE, (payload, context) -> reach(context.player(), payload.beast(), payload.box()));
	}

	/** A hunter's word that their swing met this beast's part: checked again here, then struck. */
	public static void reach(final ServerPlayer player, final int id, final int box) {
		Entity entity = player.level().getEntity(id);
		if (!(entity instanceof GreatBeast beast) || !beast.isAlive() || player.isSpectator()) {
			return;
		}
		double reach = player.entityInteractionRange() + SLACK;
		if (beast instanceof LivingBeast living) {
			Touch touch = living.hands().reached(box, player.getEyePosition(), player.getLookAngle(), reach);
			if (touch == null || touch.off() > WIDE + WIDER) {
				touch = living.hands().reached(player.getEyePosition(), player.getLookAngle(), reach, WIDE);
			}
			if (touch != null && clear(player, touch)) {
				living.hands().deal(touch, () -> player.attack(living));
			}
			return;
		}
		if (BeastPart.reached(beast, beast.size(), beast.boxes(), player.getEyePosition(), player.getLookAngle(), reach) == null) {
			return;
		}
		player.attack(beast);
	}

	/** Whether nothing solid stands between a hunter's eyes and what they would strike. */
	private static boolean clear(final Player player, final Touch touch) {
		HitResult wall = player.level().clip(new ClipContext(player.getEyePosition(), touch.at(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
		return wall.getType() == HitResult.Type.MISS || wall.getLocation().distanceTo(touch.at()) < GRAZES;
	}

	/** Whether a hunter has a living body before them that they can see, whatever hides the middle of it. */
	public static boolean before(final Player player, final LivingBeast beast, final double reach) {
		Touch touch = beast.hands().reached(player.getEyePosition(), player.getLookAngle(), reach, 100.0);
		return touch != null && clear(player, touch);
	}

	/** What a swing would meet now: a part looked at nearer than {@code within}, or of a living body whatever the swing passes within the hunter's own reach; null for nothing. */
	public static @Nullable Aim aim(final Player player, final double within) {
		Touch nearest = null;
		LivingBeast met = null;
		for (LivingBeast beast : Shots.in(player.level())) {
			Touch touch = beast.isAlive() ? beast.hands().reached(player.getEyePosition(), player.getLookAngle(), player.entityInteractionRange(), WIDE) : null;
			if (touch != null && (nearest == null || touch.far() < nearest.far()) && clear(player, touch)) {
				nearest = touch;
				met = beast;
			}
		}
		GreatBeast other = aimed(player, nearest == null ? within : Math.min(within, nearest.far()));
		return other != null ? new Aim(other, -1) : met == null ? null : new Aim(met, nearest.part());
	}

	/** The great beast whose part the hunter is looking at, nearer than {@code within} blocks; null for none. Living bodies are looked for by {@link #aim}. */
	public static @Nullable GreatBeast aimed(final Player player, final double within) {
		Vec3 eye = player.getEyePosition();
		Vec3 look = player.getLookAngle();
		GreatBeast best = null;
		double nearest = within;
		for (GreatBeast beast : player.level().getEntitiesOfClass(GreatBeast.class, new AABB(eye, eye).inflate(within + 40.0), each -> each.isAlive() && !(each instanceof LivingBeast))) {
			double at = BeastPart.reachedAt(beast, beast.size(), beast.boxes(), eye, look, within);
			if (at < nearest) {
				nearest = at;
				best = beast;
			}
		}
		return best;
	}
}
