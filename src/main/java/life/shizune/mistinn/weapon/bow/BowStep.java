package life.shizune.mistinn.weapon.bow;

import io.netty.buffer.ByteBuf;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.awakening.EasedRoll;
import life.shizune.mistinn.body.UsableBody;
import life.shizune.mistinn.enemy.NoiseService;
import life.shizune.mistinn.mixin.UseTimeAccessor;
import life.shizune.mistinn.path.Floored;
import life.shizune.mistinn.registry.MistinnSounds;
import life.shizune.mistinn.stamina.RollService;
import life.shizune.mistinn.stamina.StaminaService;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;

/**
 * 滑步: once in a draw, the roll key takes the hunter a long sliding step any way they are going without letting the string
 * down, and the arms use it to come further back. It slips by a blow only at its very start: a second press is a roll like
 * any other, and drops the string. Movement is the client's, as with a roll.
 */
public final class BowStep {
	public static final float COST = 24.0F;
	/** Ticks in which blows pass through, and what the step adds to the draw, in ticks of an ordinary one. */
	public static final int DODGE = 3;
	public static final int GAINED = 8;
	/** How far whole legs carry it, in blocks, and in how many ticks; and how long until the feet are under the hunter again. */
	public static final float DISTANCE = 3.2F;
	public static final int TICKS = 6;
	public static final int ANIM_TICKS = 9;

	/** Those who have had their step in the draw they are in, and those who have slipped a blow with it. */
	private static final Set<UUID> STEPPED = new HashSet<>();
	private static final Set<UUID> SLIPPED = new HashSet<>();

	private BowStep() {
	}

	/** Whether this hunter could step now, were it the first of the draw. */
	public static boolean able(final Player hunter) {
		return BowDraw.drawing(hunter) && StaminaService.applies(hunter) && hunter.onGround() && !hunter.isPassenger() && !Floored.bound(hunter)
			&& RollService.kind(hunter) == RollService.Kind.ROLL && StaminaService.has(hunter, cost(hunter));
	}

	/** What the step costs this hunter now: 游刃 makes it lighter for a moment, as it does a roll. */
	private static float cost(final Player hunter) {
		return EasedRoll.cost(hunter, COST);
	}

	/** A blow went by this hunter: whether it was the step that took them out of its way, and the first it did. */
	public static boolean slipped(final ServerPlayer hunter) {
		return BowDraw.drawing(hunter) && STEPPED.contains(hunter.getUUID()) && SLIPPED.add(hunter.getUUID());
	}

	/** How far the step carries this hunter: shorter on bad legs. */
	public static float reach(final Player hunter) {
		return DISTANCE * (0.45F + 0.55F * RollService.legShare(hunter, UsableBody.of(hunter)));
	}

	/** The string comes on by the step's worth, on whichever side is asked. */
	public static void gain(final Player hunter) {
		int ticks = Math.round(GAINED / BowDraw.pace(hunter, hunter.getUseItem()));
		((UseTimeAccessor) hunter).mistinn$useItemRemaining(hunter.getUseItemRemainingTicks() - ticks);
	}

	/** A new draw, a new step. */
	static void fresh(final ServerPlayer hunter) {
		STEPPED.remove(hunter.getUUID());
		SLIPPED.remove(hunter.getUUID());
	}

	/** The client asked to step towards {@code yaw}; returns whether it does. */
	public static boolean handle(final ServerPlayer hunter, final float yaw) {
		if (hunter.isDeadOrDying() || !Float.isFinite(yaw) || !able(hunter) || !STEPPED.add(hunter.getUUID())) {
			return false;
		}
		StaminaService.spend(hunter, cost(hunter));
		EasedRoll.spend(hunter);
		RollService.slip(hunter, DODGE);
		gain(hunter);
		NoiseService.emit(hunter, NoiseService.Noise.SLIDE);
		hunter.level().playSound(null, hunter.blockPosition(), MistinnSounds.SLIDE, SoundSource.PLAYERS, 0.6F, 1.25F + hunter.getRandom().nextFloat() * 0.1F);
		if (!hunter.getBlockStateOn().isAir()) {
			hunter.level().sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, hunter.getBlockStateOn()), hunter.getX(), hunter.getY() + 0.05, hunter.getZ(),
				10, 0.25, 0.02, 0.25, 0.08);
		}
		for (ServerPlayer watcher : PlayerLookup.tracking(hunter)) {
			ServerPlayNetworking.send(watcher, new ShownPayload(hunter.getId(), yaw));
		}
		return true;
	}

	public static void register() {
		PayloadTypeRegistry.serverboundPlay().register(AskPayload.TYPE, AskPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(ShownPayload.TYPE, ShownPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(AskPayload.TYPE, (payload, context) -> handle(context.player(), payload.yaw()));
		ServerPlayerEvents.LEAVE.register(BowStep::fresh);
	}

	/** The client stepped towards {@code yaw}. */
	public record AskPayload(float yaw) implements CustomPacketPayload {
		public static final Type<AskPayload> TYPE = new Type<>(Mistinn.id("bow_step"));
		public static final StreamCodec<ByteBuf, AskPayload> CODEC = ByteBufCodecs.FLOAT.map(AskPayload::new, AskPayload::yaw);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** Shows a step to everyone watching. */
	public record ShownPayload(int entity, float yaw) implements CustomPacketPayload {
		public static final Type<ShownPayload> TYPE = new Type<>(Mistinn.id("bow_step_shown"));
		public static final StreamCodec<ByteBuf, ShownPayload> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, ShownPayload::entity,
			ByteBufCodecs.FLOAT, ShownPayload::yaw, ShownPayload::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}
}
