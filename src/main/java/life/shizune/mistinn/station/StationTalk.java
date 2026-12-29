package life.shizune.mistinn.station;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.training.TrainingService;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/**
 * Talking with the staff. The server picks what a member opens with (the lesson they lead, or a
 * plain greeting) and which questions a hunter may ask; the client shows the lines, which live in
 * the language files as {@code staff.mistinn.<role>.<topic>.<n>}. A topic that hands something
 * over or moves the course on reports back when the hunter has heard it out.
 */
public final class StationTalk {
	/** How near a hunter must still be for what they heard to count. */
	public static final double REACH = 8.0;
	/** The questions a hunter has heard answered, each as {@code role.topic}, so a talk can show what is still new. */
	public static final AttachmentType<List<String>> HEARD = AttachmentRegistry.<List<String>>create(Mistinn.id("talk_heard"), builder -> builder
		.persistent(Codec.STRING.listOf())
		.copyOnDeath());
	/** What a member opens with when no lesson of theirs is due. */
	public static final String HELLO = "hello";
	/** The questions each member can always be asked, in menu order. */
	private static final Map<StaffRole, List<String>> TOPICS = Map.ofEntries(
		Map.entry(StaffRole.ROOMMATE, List.of("scared", "before", "came")),
		Map.entry(StaffRole.QUARTERMASTER, List.of("tiers", "cover", "grid", "mask", "station")),
		Map.entry(StaffRole.COOK, List.of("salt", "food", "gossip", "station")),
		Map.entry(StaffRole.SMITH, List.of("branches", "heavy", "special", "scar")),
		Map.entry(StaffRole.INSTRUCTOR, List.of("stamina", "roll", "slide", "windup", "why")),
		Map.entry(StaffRole.SCOUT, List.of("hearing", "smell", "pack", "stare", "outside")),
		Map.entry(StaffRole.DOCTOR, List.of("body", "bleed", "fracture", "meds", "patients")),
		Map.entry(StaffRole.ARCHIVIST, List.of("guide", "stats", "skills", "achievements", "map", "records")),
		Map.entry(StaffRole.BELL_KEEPER, List.of("bell", "death", "wall", "return", "light", "fogbell")),
		Map.entry(StaffRole.RADIO_OPERATOR, List.of("radio", "helm", "static")),
		Map.entry(StaffRole.CRANE_OPERATOR, List.of("pod", "count")),
		Map.entry(StaffRole.INNKEEPER, List.of("morning", "fog", "name")),
		Map.entry(StaffRole.XIAOLING, List.of("herbs", "letters", "wait")),
		Map.entry(StaffRole.ACHAO, List.of("sea", "station", "stayed")),
		Map.entry(StaffRole.ASHA, List.of("salt", "wall", "dig")),
		Map.entry(StaffRole.INN_GRANNY, List.of("song", "bells", "boat")),
		Map.entry(StaffRole.INN_3411, List.of("drop", "udasru", "you")),
		Map.entry(StaffRole.TOWER_KEEPER, List.of("udasru", "fog", "bells", "travel")),
		Map.entry(StaffRole.CHRONICLER, List.of("saga", "writer", "book", "you")),
		Map.entry(StaffRole.REGENT, List.of("bells", "anchor", "station")),
		Map.entry(StaffRole.CAPITAL_GUARD, List.of("gate", "city", "3411")),
		Map.entry(StaffRole.TOWNSMAN, List.of("market", "bells", "writer")),
		Map.entry(StaffRole.TOWNSWOMAN, List.of("greeting", "book", "tea")),
		Map.entry(StaffRole.SALT_WORKER, List.of("salt", "lake", "ship")),
		Map.entry(StaffRole.WOODSMAN, List.of("woods", "lighthouse", "fog")),
		Map.entry(StaffRole.FROST_GUARD, List.of("gate", "ridge", "north")),
		Map.entry(StaffRole.FORGE_SMITH, List.of("forge", "rust", "wheel")),
		Map.entry(StaffRole.GODFIRE_HEAD, List.of("fire", "drum", "village")),
		Map.entry(StaffRole.GODFIRE_QUEST, List.of("hunt", "slip", "beasts", "you")),
		Map.entry(StaffRole.GODFIRE_HALL, List.of("trial", "ledger", "came")),
		Map.entry(StaffRole.GODFIRE_SMITH, List.of("iron", "blade")),
		Map.entry(StaffRole.GODFIRE_ARMOURER, List.of("master", "armour")),
		Map.entry(StaffRole.GODFIRE_TEA, List.of("menu", "cat", "gossip")),
		Map.entry(StaffRole.GODFIRE_MERCHANT, List.of("wares", "tally", "salt", "send")),
		Map.entry(StaffRole.GODFIRE_PORTER, List.of("road", "load")),
		Map.entry(StaffRole.GODFIRE_GUIDE, List.of("road", "places")),
		Map.entry(StaffRole.GODFIRE_WARDEN, List.of("fire", "arm", "mist")),
		Map.entry(StaffRole.GODFIRE_BELLOWS_MAN, List.of("work")),
		Map.entry(StaffRole.GODFIRE_BELLOWS_WOMAN, List.of("work")),
		Map.entry(StaffRole.GODFIRE_CHARCOAL, List.of("charcoal")),
		Map.entry(StaffRole.GODFIRE_WATCHMAN, List.of("watch", "horn")),
		Map.entry(StaffRole.GODFIRE_APPRENTICE, List.of("stories", "pegs", "dream")),
		Map.entry(StaffRole.GODFIRE_ANGLER, List.of("fish", "old")),
		Map.entry(StaffRole.GODFIRE_FISHERWOMAN, List.of("catch")),
		Map.entry(StaffRole.GODFIRE_WEAVER, List.of("indigo")),
		Map.entry(StaffRole.GODFIRE_LAMPLIGHTER, List.of("lamps", "stone")),
		Map.entry(StaffRole.GODFIRE_TRAINEE, List.of("train", "hunter")),
		Map.entry(StaffRole.GODFIRE_FOLK_1, List.of("evening")),
		Map.entry(StaffRole.GODFIRE_FOLK_2, List.of("evening")),
		Map.entry(StaffRole.GODFIRE_FOLK_3, List.of("evening")),
		Map.entry(StaffRole.GODFIRE_FOLK_4, List.of("evening")),
		Map.entry(StaffRole.GODFIRE_FOLK_5, List.of("evening")),
		Map.entry(StaffRole.GODFIRE_FOLK_6, List.of("evening")),
		Map.entry(StaffRole.GODFIRE_FOLK_7, List.of("evening")),
		Map.entry(StaffRole.GODFIRE_FOLK_8, List.of("evening")));

	private StationTalk() {
	}

	public static void init() {
		PayloadTypeRegistry.clientboundPlay().register(OpenPayload.TYPE, OpenPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(HeardPayload.TYPE, HeardPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(HeardPayload.TYPE, (payload, context) ->
			heard(context.player(), payload.entity(), payload.topic()));
	}

	public static List<String> topics(final StaffRole role) {
		return TOPICS.getOrDefault(role, List.of());
	}

	/** Opens a talk with this member on the hunter's screen. */
	public static void open(final ServerPlayer hunter, final StationHand hand) {
		TrainingService.greeted(hunter, hand.role());
		String lesson = life.shizune.mistinn.epic.EpicService.active(hunter.level().getServer())
			? life.shizune.mistinn.epic.EpicService.opening(hunter, hand.role()) : TrainingService.opening(hunter, hand.role());
		String after = lesson == null ? life.shizune.mistinn.comrade.ComradeLog.opens(hunter, hand.role()) : null;
		ServerPlayNetworking.send(hunter, new OpenPayload(hand.getId(), hand.role(), lesson != null ? lesson : after != null ? after : HELLO, topics(hand.role()),
			known(hunter, hand.role())));
	}

	/** The questions of a member's that this hunter has heard answered. */
	public static List<String> known(final ServerPlayer hunter, final StaffRole role) {
		List<String> heard = hunter.getAttachedOrElse(HEARD, List.of());
		return topics(role).stream().filter(topic -> heard.contains(role.id + "." + topic)).toList();
	}

	/** Notes a question answered; what is no question of theirs is not kept, so the list ends where the questions do. */
	private static void note(final ServerPlayer hunter, final StaffRole role, final String topic) {
		if (!topics(role).contains(topic) || known(hunter, role).contains(topic)) {
			return;
		}
		List<String> heard = new ArrayList<>(hunter.getAttachedOrElse(HEARD, List.of()));
		heard.add(role.id + "." + topic);
		hunter.setAttached(HEARD, List.copyOf(heard));
	}

	/** The hunter heard a topic out: whatever it hands over or unlocks happens now, if it still applies. */
	public static void heard(final ServerPlayer hunter, final int entity, final String topic) {
		if (hunter.level().getEntity(entity) instanceof StationHand hand && hunter.distanceTo(hand) <= REACH) {
			note(hunter, hand.role(), topic);
			TrainingService.heard(hunter, hand.role(), topic);
			life.shizune.mistinn.epic.EpicService.heard(hunter, hand.role(), topic);
		}
	}

	/** Server to client: open a talk with this member; of the questions, {@code heard} are those answered before. */
	public record OpenPayload(int entity, StaffRole role, String opening, List<String> topics, List<String> heard) implements CustomPacketPayload {
		public static final Type<OpenPayload> TYPE = new Type<>(Mistinn.id("staff_talk"));
		public static final StreamCodec<ByteBuf, OpenPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, OpenPayload::entity,
			StaffRole.STREAM_CODEC, OpenPayload::role,
			ByteBufCodecs.STRING_UTF8, OpenPayload::opening,
			ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list(16)), OpenPayload::topics,
			ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list(16)), OpenPayload::heard,
			OpenPayload::new);

		@Override
		public Type<OpenPayload> type() {
			return TYPE;
		}
	}

	/** Client to server: the hunter heard this topic out. */
	public record HeardPayload(int entity, String topic) implements CustomPacketPayload {
		public static final Type<HeardPayload> TYPE = new Type<>(Mistinn.id("staff_heard"));
		public static final StreamCodec<ByteBuf, HeardPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, HeardPayload::entity,
			ByteBufCodecs.stringUtf8(64), HeardPayload::topic,
			HeardPayload::new);

		@Override
		public Type<HeardPayload> type() {
			return TYPE;
		}
	}
}
