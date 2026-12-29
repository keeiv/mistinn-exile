package life.shizune.mistinn.hunt;

import io.netty.buffer.ByteBuf;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.weapon.HeavyService;
import life.shizune.mistinn.weapon.bow.BowShot;
import life.shizune.mistinn.weapon.bow.BowVolley;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The first blow on a great beast that lies asleep, in its lair or where hunters put it to sleep: the one blow it never
 * sees coming. Any blow lands harder than it would awake. One with everything in it, a heavy blow charged in full or an
 * arrow drawn as far as the bow goes, gets as deep again into the part it meets, and the beast goes down instead of up.
 */
public record WakingBlow(boolean lair, boolean whole) {
	/** How much harder a blow lands on one asleep in its lair; on one put to sleep it is {@link BeastAilments#ASLEEP}. */
	public static final float IN_LAIR = 2.0F;

	/** A blow with everything in it woke this beast. */
	public record Payload(int beast) implements CustomPacketPayload {
		public static final Type<Payload> TYPE = new Type<>(Mistinn.id("waking_blow"));
		public static final StreamCodec<ByteBuf, Payload> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Payload::beast, Payload::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	public static void register() {
		PayloadTypeRegistry.clientboundPlay().register(Payload.TYPE, Payload.CODEC);
	}

	/** This blow, if the beast it is about to land on is asleep; null if it is awake, or if nobody struck it and it sleeps on. */
	static @Nullable WakingBlow of(final GreatBeast beast, final DamageSource source) {
		if (Capture.taken(beast)) {
			return null;
		}
		boolean lair = beast.sleeping();
		return lair || source.getEntity() != null && BeastAilment.holding(beast) == BeastAilment.SLEEP ? new WakingBlow(lair, whole(source)) : null;
	}

	/** Whether a blow has everything in it that its weapon can give. */
	private static boolean whole(final DamageSource source) {
		BowShot shot = BowShot.of(source);
		return shot == null ? HeavyService.landingFull() && source.getDirectEntity() == source.getEntity() : shot.full() && shot.power() > BowVolley.SHARE;
	}

	/** How much harder it lands for finding the beast asleep. */
	static float harder(final @Nullable WakingBlow blow) {
		return blow == null ? 1.0F : blow.lair ? IN_LAIR : BeastAilments.ASLEEP;
	}

	/** What a blow with everything in it does besides, once it has landed for this much. */
	static void lands(final @Nullable WakingBlow blow, final GreatBeast beast, final ServerLevel level, final DamageSource source, final @Nullable BeastPart part, final float landed) {
		if (blow == null || !blow.whole || !beast.isAlive()) {
			return;
		}
		BeastTrips.trip(beast, level);
		Vec3 at = part == null ? beast.position().add(0.0, beast.getBbHeight() * 0.6, 0.0) : part.centre(beast, beast.size());
		level.playSound(null, at.x, at.y, at.z, SoundEvents.MACE_SMASH_GROUND_HEAVY, SoundSource.PLAYERS, 2.0F, 0.7F);
		level.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 24, 0.5, 0.5, 0.5, 0.7);
		for (ServerPlayer near : PlayerLookup.tracking(beast)) {
			ServerPlayNetworking.send(near, new Payload(beast.getId()));
		}
		if (source.getEntity() instanceof ServerPlayer hunter) {
			hunter.sendOverlayMessage((part == null ? Component.translatable("message.mistinn.hunt.waking_blow", beast.getDisplayName())
				: Component.translatable("message.mistinn.hunt.waking_blow.part", beast.getDisplayName(), Component.translatable(beast.partKey(part)))).withStyle(ChatFormatting.GOLD));
			if (part != null) {
				beast.partBlow(level, part, landed);
			}
		}
	}
}
