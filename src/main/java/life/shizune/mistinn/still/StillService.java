package life.shizune.mistinn.still;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.achievement.Achievement;
import life.shizune.mistinn.achievement.AchievementService;
import life.shizune.mistinn.board.Board;
import life.shizune.mistinn.board.Seat;
import life.shizune.mistinn.body.WoundService;
import life.shizune.mistinn.dev.DevWorld;
import life.shizune.mistinn.duel.DuelService;
import life.shizune.mistinn.expedition.Grounds;
import life.shizune.mistinn.hunt.Hirari;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.story.WorldMode;
import life.shizune.mistinn.team.DownService;
import life.shizune.mistinn.training.TrainingGround;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A hunter who has stood through a part of the night without a move, another's number in their hand. The server keeps
 * the count, takes the hunter to the plain when their own game asks for it, keeps anything from touching them until they
 * are back, and stands them where they stood. What there is to see there is their own game's ({@code client.still}).
 */
public final class StillService {
	/** Ticks a hunter stands without a move; in the developer world a few seconds do. */
	public static final int STANDS = 20 * 120;
	private static final int STANDS_DEV = 20 * 10;
	/** Ticks the hunter is kept from harm while their game is at it here, and the most they are left on the plain. */
	private static final int HELD = 20 * 120;
	/** Ticks they are still kept from harm once they are back: the dark is on them for the first of these. */
	private static final int BACK = 20 * 8;
	private static final int LONGEST = 20 * 60 * 10;
	/** Whatever hunts the hunter from nearer than this spoils it. */
	private static final double HUNTED = 24.0;
	/** Once it has come to them, they may shift their feet this far without losing it. */
	private static final double SHIFTED = 3.0;

	/** What a hunter's game tells the server: they are there, it has begun, on to the room, on to the open, and home. */
	public enum Step {
		AWAKE, HOLD, ROOM, OPEN, LEAVE
	}

	/** Where the hunter stood. Kept with them, so whatever ends it, they are put back. */
	public record Stood(ResourceKey<Level> level, Vec3 at, float yaw, float pitch) {
		static final Codec<Stood> CODEC = RecordCodecBuilder.create(i -> i.group(
			Level.RESOURCE_KEY_CODEC.fieldOf("level").forGetter(Stood::level),
			Vec3.CODEC.fieldOf("at").forGetter(Stood::at),
			Codec.FLOAT.fieldOf("yaw").forGetter(Stood::yaw),
			Codec.FLOAT.fieldOf("pitch").forGetter(Stood::pitch)
		).apply(i, Stood::new));
	}

	private static final AttachmentType<Stood> STOOD = AttachmentRegistry.<Stood>create(Mistinn.id("still_stood"), builder -> builder.persistent(Stood.CODEC).copyOnDeath());

	/** One hunter's standing: where and which way, for how long; then whether it has come, and what followed. */
	private static final class Standing {
		private Vec3 at = Vec3.ZERO;
		private float yaw;
		private float pitch;
		private int ticks;
		private boolean come;
		private boolean awake;
		private int held;
		/** Their game has begun it, and may ask for the room; however long it is left waiting. */
		private boolean begun;
		private int back;
		private int lane = -1;
		private int away;
	}

	private static final Map<UUID, Standing> STANDING = new HashMap<>();

	private StillService() {
	}

	public static void register() {
		PayloadTypeRegistry.clientboundPlay().register(ComePayload.TYPE, ComePayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(PlacePayload.TYPE, PlacePayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(StepPayload.TYPE, StepPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(StepPayload.TYPE, (payload, context) -> {
			if (payload.step() >= 0 && payload.step() < Step.values().length) {
				step(context.player(), Step.values()[payload.step()]);
			}
		});
		StillGround.keepOthersOut();
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				tick(player);
			}
		});
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> !(entity instanceof ServerPlayer player) || !kept(player));
		PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, entity) -> !StillGround.is(level));
		// left in the middle of it, one way or another: back where they stood
		ServerPlayerEvents.JOIN.register(StillService::home);
		ServerPlayerEvents.AFTER_RESPAWN.register(Mistinn.RISEN, (old, hunter, alive) -> hunter.removeAttached(STOOD));
		ServerPlayerEvents.LEAVE.register(player -> STANDING.remove(player.getUUID()));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> STANDING.clear());
	}

	/** Whether nothing may touch this hunter now: they are there, or their game is about to take them. */
	private static boolean kept(final ServerPlayer player) {
		Standing standing = STANDING.get(player.getUUID());
		return StillGround.is(player.level()) || standing != null && (standing.held > 0 || standing.back > 0);
	}

	private static void tick(final ServerPlayer player) {
		Standing standing = STANDING.computeIfAbsent(player.getUUID(), id -> new Standing());
		if (StillGround.is(player.level())) {
			player.resetFallDistance();
			if (++standing.away > LONGEST) {
				home(player);
			}
			return;
		}
		if (standing.begun && (!player.isAlive() || player.position().distanceToSqr(standing.at) > SHIFTED * SHIFTED)) {
			standing.begun = false;
			standing.held = 0;
		}
		if (standing.back > 0) {
			standing.back--;
		}
		if (standing.held > 0) {
			standing.held--;
			return;
		}
		boolean moved = player.position().distanceToSqr(standing.at) > 1.0E-4 || player.getYRot() != standing.yaw || player.getXRot() != standing.pitch;
		if (standing.come) {
			// it has come to them: they have only to be there, and may look round
			if (player.position().distanceToSqr(standing.at) > SHIFTED * SHIFTED || !can(player)) {
				forget(standing);
			}
			return;
		}
		if (moved || !can(player)) {
			forget(standing);
			standing.at = player.position();
			standing.yaw = player.getYRot();
			standing.pitch = player.getXRot();
			return;
		}
		boolean dev = DevWorld.is(player.level().getServer());
		if (++standing.ticks >= (dev ? STANDS_DEV : STANDS) && ServerPlayNetworking.canSend(player, ComePayload.TYPE)) {
			standing.come = true;
			ServerPlayNetworking.send(player, new ComePayload(dev));
		}
	}

	private static void forget(final Standing standing) {
		standing.ticks = 0;
		standing.come = false;
		standing.awake = false;
	}

	/** By night, under the open sky, unhunted and whole, another's number in the hand; and nowhere that is a game of its own. */
	private static boolean can(final ServerPlayer player) {
		ServerLevel level = player.level();
		if (!player.getMainHandItem().is(MistinnItems.HUNTER_TAG) || !player.isAlive() || player.isSpectator() || !player.onGround() || player.isPassenger()
			|| player.hurtTime > 0 || DownService.isDown(player) || Hirari.is(player) || WoundService.bleeding(player)) {
			return false;
		}
		WorldMode mode = WorldMode.of(level.getServer());
		if (mode == WorldMode.PATH || mode == WorldMode.DUEL || DuelService.practice(level) || Board.is(level) || Seat.taken(player) || Grounds.is(level)
			|| level.dimension().equals(TrainingGround.KEY)) {
			return false;
		}
		return level.isDarkOutside() && level.canSeeSky(player.blockPosition().above())
			&& level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(HUNTED), mob -> hunts(mob, player)).isEmpty();
	}

	private static boolean hunts(final Mob mob, final LivingEntity player) {
		return mob.isAlive() && mob.getTarget() == player;
	}

	/** Their game has something to say: each step only follows the one before it. */
	public static void step(final ServerPlayer player, final Step step) {
		Standing standing = STANDING.computeIfAbsent(player.getUUID(), id -> new Standing());
		switch (step) {
			case AWAKE -> {
				if (standing.come && can(player)) {
					standing.awake = true;
					AchievementService.grant(player, Achievement.STILL);
				}
			}
			case HOLD -> {
				if (standing.awake && !StillGround.is(player.level())) {
					forget(standing);
					standing.held = HELD;
					standing.begun = true;
				}
			}
			case ROOM -> {
				if (!standing.begun || !room(player, standing)) {
					answer(player, Step.LEAVE, player.blockPosition());
				}
			}
			case OPEN -> {
				if (StillGround.is(player.level()) && standing.lane >= 0) {
					BlockPos at = StillGround.open(standing.lane);
					put(player, player.level(), at);
					answer(player, Step.OPEN, at);
				}
			}
			case LEAVE -> {
				standing.held = 0;
				standing.begun = false;
				forget(standing);
				home(player);
			}
		}
	}

	/** To the room, if there is a lane free for them. */
	private static boolean room(final ServerPlayer player, final Standing standing) {
		ServerLevel plain = player.level().getServer().getLevel(StillGround.KEY);
		if (plain == null || !player.isAlive() || player.hasAttached(STOOD)) {
			return false;
		}
		int lane = 0;
		while (lane < StillGround.LANES && taken(lane)) {
			lane++;
		}
		if (lane == StillGround.LANES) {
			return false;
		}
		player.closeContainer();
		player.setAttached(STOOD, new Stood(player.level().dimension(), player.position(), player.getYRot(), player.getXRot()));
		standing.lane = lane;
		standing.away = 0;
		standing.held = 0;
		standing.begun = false;
		forget(standing);
		StillGround.build(plain, lane);
		BlockPos at = StillGround.room(lane).offset(0, 0, 1);
		put(player, plain, at);
		answer(player, Step.ROOM, at);
		return true;
	}

	private static boolean taken(final int lane) {
		return STANDING.values().stream().anyMatch(each -> each.lane == lane);
	}

	private static void put(final ServerPlayer player, final ServerLevel level, final BlockPos at) {
		player.setDeltaMovement(Vec3.ZERO);
		player.teleportTo(level, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, Set.of(), 0.0F, 0.0F, true);
	}

	/** Back where they stood, if they were taken from anywhere. */
	private static void home(final ServerPlayer player) {
		Standing standing = STANDING.get(player.getUUID());
		if (standing != null) {
			standing.lane = -1;
			standing.away = 0;
		}
		Stood stood = player.getAttached(STOOD);
		if (stood == null) {
			if (StillGround.is(player.level())) {
				spawn(player);
			}
			return;
		}
		player.removeAttached(STOOD);
		if (standing != null) {
			standing.back = BACK;
		}
		ServerLevel level = player.level().getServer().getLevel(stood.level());
		if (level == null) {
			spawn(player);
			return;
		}
		player.setDeltaMovement(Vec3.ZERO);
		player.resetFallDistance();
		player.teleportTo(level, stood.at().x, stood.at().y, stood.at().z, Set.of(), stood.yaw(), stood.pitch(), true);
		answer(player, Step.LEAVE, player.blockPosition());
	}

	private static void spawn(final ServerPlayer player) {
		MinecraftServer server = player.level().getServer();
		BlockPos at = server.overworld().getRespawnData().pos();
		player.teleportTo(server.overworld(), at.getX() + 0.5, at.getY(), at.getZ() + 0.5, Set.of(), 0.0F, 0.0F, true);
		answer(player, Step.LEAVE, at);
	}

	private static void answer(final ServerPlayer player, final Step where, final BlockPos at) {
		if (ServerPlayNetworking.canSend(player, PlacePayload.TYPE)) {
			ServerPlayNetworking.send(player, new PlacePayload(where.ordinal(), at));
		}
	}

	/** Test hook: they have stood as long as they need to, all but a tick. */
	public static void hurry(final ServerPlayer player) {
		STANDING.computeIfAbsent(player.getUUID(), id -> new Standing()).ticks = STANDS;
	}

	/** Test hook: their game has been left waiting until nothing keeps them from harm any more. */
	public static void tire(final ServerPlayer player) {
		STANDING.get(player.getUUID()).held = 0;
	}

	/** Where the hunter stood before they were taken, or null when they were not. */
	public static @Nullable Stood stood(final ServerPlayer player) {
		return player.getAttached(STOOD);
	}

	/** They have stood long enough. {@code again}: this world is for trying things out, and it may come more than once. */
	public record ComePayload(boolean again) implements CustomPacketPayload {
		public static final Type<ComePayload> TYPE = new Type<>(Mistinn.id("still_come"));
		public static final StreamCodec<ByteBuf, ComePayload> CODEC = ByteBufCodecs.BOOL.map(ComePayload::new, ComePayload::again);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** Where they have been put: the room, the open, or ({@link Step#LEAVE}) the world they came from. */
	public record PlacePayload(int where, BlockPos at) implements CustomPacketPayload {
		public static final Type<PlacePayload> TYPE = new Type<>(Mistinn.id("still_place"));
		public static final StreamCodec<ByteBuf, PlacePayload> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, PlacePayload::where, BlockPos.STREAM_CODEC, PlacePayload::at,
			PlacePayload::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** The next step, asked for by the hunter's own game. */
	public record StepPayload(int step) implements CustomPacketPayload {
		public static final Type<StepPayload> TYPE = new Type<>(Mistinn.id("still_step"));
		public static final StreamCodec<ByteBuf, StepPayload> CODEC = ByteBufCodecs.VAR_INT.map(StepPayload::new, StepPayload::step);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}
}
