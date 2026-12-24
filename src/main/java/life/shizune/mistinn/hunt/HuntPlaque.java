package life.shizune.mistinn.hunt;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Locale;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.grid.Carried;
import life.shizune.mistinn.registry.HuntBlocks;
import life.shizune.mistinn.registry.HuntItems;
import life.shizune.mistinn.registry.MistinnComponents;
import life.shizune.mistinn.salt.SaltService;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;

/**
 * 狩獵銘牌: a hunter's records of one kind of great beast as they stood on a day, cut into a plaque for the wall. The ledger
 * cuts one for whoever has earned all four of the kind's marks, as often as they like. The {@code length} is how many
 * blocks long an ordinary one of the kind is, which the sizes in the line are shares of; the {@code day} is counted as
 * {@link LocalDate#ofEpochDay} does.
 */
public record HuntPlaque(String kind, HuntLog.Line line, float length, String hunter, int day) {
	public static final int SALT = 200;

	public static final Codec<HuntPlaque> CODEC = RecordCodecBuilder.create(i -> i.group(
		Codec.STRING.fieldOf("kind").forGetter(HuntPlaque::kind),
		HuntLog.Line.CODEC.fieldOf("line").forGetter(HuntPlaque::line),
		Codec.FLOAT.fieldOf("length").forGetter(HuntPlaque::length),
		Codec.STRING.fieldOf("hunter").forGetter(HuntPlaque::hunter),
		Codec.INT.fieldOf("day").forGetter(HuntPlaque::day)
	).apply(i, HuntPlaque::new));
	public static final StreamCodec<ByteBuf, HuntPlaque> STREAM_CODEC = StreamCodec.composite(
		ByteBufCodecs.STRING_UTF8, HuntPlaque::kind, HuntLog.Line.STREAM_CODEC, HuntPlaque::line, ByteBufCodecs.FLOAT, HuntPlaque::length,
		ByteBufCodecs.STRING_UTF8, HuntPlaque::hunter, ByteBufCodecs.VAR_INT, HuntPlaque::day, HuntPlaque::new);

	/** What comes of asking for one. */
	public enum Result {
		DONE, AWAY, MARKS, SALT
	}

	/** The beast's name. */
	public Component beast() {
		return BuiltInRegistries.ENTITY_TYPE.getValue(Mistinn.id(this.kind)).getDescription();
	}

	public LocalDate date() {
		return LocalDate.ofEpochDay(this.day);
	}

	static void register() {
		PayloadTypeRegistry.serverboundPlay().register(AskPayload.TYPE, AskPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(ReadPayload.TYPE, ReadPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(AskPayload.TYPE, (payload, context) -> {
			ServerPlayer hunter = context.player();
			boolean near = hunter.level().getBlockState(payload.ledger()).is(HuntBlocks.HUNTERS_LEDGER) && payload.ledger().closerToCenterThan(hunter.position(), Departure.AT);
			Result result = near ? cut(hunter, payload.kind()) : Result.AWAY;
			hunter.sendSystemMessage(Component.translatable("message.mistinn.plaque." + result.name().toLowerCase(Locale.ROOT)).withStyle(ChatFormatting.GRAY));
		});
	}

	/** Cuts this hunter a plaque for the kind as their records stand, or says why not. */
	public static Result cut(final ServerPlayer hunter, final String kind) {
		HuntLog.Line line = HuntLog.get(hunter).line(kind);
		HuntSpawns.Rule rule = Departure.rule(kind);
		if (rule == null || !HuntMark.all(line)) {
			return Result.MARKS;
		}
		if (!hunter.isCreative()) {
			if (SaltService.get(hunter) < SALT) {
				return Result.SALT;
			}
			SaltService.set(hunter, SaltService.get(hunter) - SALT);
		}
		float length = rule.type().create(hunter.level(), EntitySpawnReason.LOAD) instanceof GreatBeast beast ? (float) (beast.measured() / beast.size()) : 0.0F;
		ItemStack plaque = new ItemStack(HuntItems.HUNT_PLAQUE);
		plaque.set(MistinnComponents.HUNT_PLAQUE, new HuntPlaque(kind, line, length, hunter.getGameProfile().name(), (int) LocalDate.now(ZoneOffset.UTC).toEpochDay()));
		Carried.give(hunter, plaque);
		hunter.level().playSound(null, hunter.blockPosition(), SoundEvents.UI_STONECUTTER_TAKE_RESULT, SoundSource.PLAYERS, 1.0F, 0.9F);
		return Result.DONE;
	}

	/** Tells a hunter who has just earned the last of a kind's marks that a plaque may be cut. */
	static void told(final ServerPlayer hunter, final GreatBeast beast, final HuntLog.Line was, final HuntLog.Line now) {
		if (!HuntMark.all(was) && HuntMark.all(now)) {
			hunter.sendSystemMessage(Component.translatable("message.mistinn.plaque.earned", beast.getType().getDescription()).withStyle(ChatFormatting.GOLD));
		}
	}

	/** A hunter asks the ledger at this place for a plaque of this kind. */
	public record AskPayload(BlockPos ledger, String kind) implements CustomPacketPayload {
		public static final Type<AskPayload> TYPE = new Type<>(Mistinn.id("plaque_ask"));
		public static final StreamCodec<ByteBuf, AskPayload> CODEC = StreamCodec.composite(
			BlockPos.STREAM_CODEC, AskPayload::ledger, ByteBufCodecs.stringUtf8(64), AskPayload::kind, AskPayload::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** A hunter reads this plaque off the wall. */
	public record ReadPayload(HuntPlaque plaque) implements CustomPacketPayload {
		public static final Type<ReadPayload> TYPE = new Type<>(Mistinn.id("plaque_read"));
		public static final StreamCodec<ByteBuf, ReadPayload> CODEC = HuntPlaque.STREAM_CODEC.map(ReadPayload::new, ReadPayload::plaque);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}
}
