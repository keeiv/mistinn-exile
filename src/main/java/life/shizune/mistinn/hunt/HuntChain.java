package life.shizune.mistinn.hunt;

import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.achievement.Achievement;
import life.shizune.mistinn.achievement.AchievementService;
import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.stamina.StaminaService;
import life.shizune.mistinn.trial.Trials;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;

/**
 * 連續狩獵: one hunt after another without going home ({@link HuntTrip}). Three are the usual run, and two more are there for
 * whoever wants them. What each beast leaves is the hunter's at once; beside it a pot of shards grows with every win, and
 * is lost by falling, or by leaving with the next beast about. At the third it is paid out, so what grows after is all
 * there is left to lose.
 */
public final class HuntChain {
	/** How many wins pay the pot out, and how many there are at the most. */
	public static final int USUAL = 3;
	public static final int MOST = 5;
	/** How long the hunters may think between two, in ticks. */
	public static final int REST = 1200;
	/** What going on without a rest puts in the pot, in shards, and how much of a hunter's health a rest gives back. */
	public static final int STAKE = 2;
	/** And what a scarred beast does. */
	public static final int SCARRED = 3;
	public static final float RESTED = 0.25F;
	/** What so many wins have come to, in shards, at the middle of the levels. */
	private static final int[] POT = {0, 0, 2, 5, 9, 15};

	/** One of the beasts that may come next: its kind, its level, and whether it is a scarred one, for more in the pot. */
	public record Next(String kind, int level, boolean scarred) {
		public static final StreamCodec<ByteBuf, Next> STREAM_CODEC = StreamCodec.composite(
			ByteBufCodecs.stringUtf8(64), Next::kind, ByteBufCodecs.VAR_INT, Next::level, ByteBufCodecs.BOOL, Next::scarred, Next::new);
	}

	private int wins;
	private int lowest = Frenzy.MOST;
	private double grown;
	private int paid;
	private int staked;
	private long began;
	private long last;
	private final Set<UUID> told = new HashSet<>();
	private List<Next> nexts = List.of();

	/** What a run of so many wins is worth, all of them at this level: more for harder ones, half as much for plain ones. */
	public static int worth(final int wins, final int level) {
		return whole(POT[Math.clamp(wins, 0, MOST)] * (5 + level) / 10.0);
	}

	/** What the pot grows by at this win, by how hard that one was alone: an easy one takes nothing from what is in it. */
	private static double grows(final int win, final int level) {
		return win <= 0 || win > MOST ? 0.0 : (POT[win] - POT[win - 1]) * (5 + level) / 10.0;
	}

	/** Part of a shard counts for one; what is only a sum gone a hair over does not. */
	private static int whole(final double shards) {
		return (int) Math.ceil(shards - 1.0E-6);
	}

	public int wins() {
		return this.wins;
	}

	/** A beast is about, at this time; the run's clock starts with the first. */
	public void met(final long now) {
		if (this.began == 0) {
			this.began = now;
		}
	}

	/** One more brought down, at this level and time. */
	public void won(final int level, final long now) {
		this.wins++;
		this.last = now;
		this.lowest = Math.min(this.lowest, level);
		this.grown += grows(this.wins, level);
	}

	/** What a run of this many is remembered for. */
	public void remembered(final ServerPlayer hunter) {
		if (this.wins >= USUAL) {
			AchievementService.grant(hunter, Achievement.RUN_THREE);
		}
		if (this.wins >= MOST) {
			AchievementService.grant(hunter, Achievement.RUN_FIVE);
		}
		Trials.ran(hunter, this.wins, this.lowest, this.began);
	}

	/** This hunter's part in the run is over, however it ended, with so many shards more for them alone; said and kept once. */
	public void over(final ServerPlayer hunter, final int more) {
		if (this.told.add(hunter.getUUID())) {
			RunRecord.over(hunter, this.wins, this.lowest, (int) Math.max(1, this.last - this.began), this.paid + more);
		}
	}

	/** What has grown and is not paid out yet. */
	public int pot() {
		return whole(this.grown) + this.staked - this.paid;
	}

	/** Pays the pot out: what was in it, and it is empty. */
	public int take() {
		int pot = this.pot();
		this.paid += pot;
		return pot;
	}

	/** So much more is in the pot for something the hunters took on: no rest, or a scarred beast. */
	public void stake(final int shards) {
		this.staked += shards;
	}

	/** A hunter has rested: this share of their health is back, and all of their breath. */
	public static void rested(final ServerPlayer hunter, final float share) {
		BodyService.heal(hunter, BodyService.max(hunter) * BodyPart.values().length * share / BodyService.DAMAGE_SCALE);
		StaminaService.restore(hunter, StaminaService.max(hunter));
	}

	/** Whether this win pays the pot out by itself. */
	public boolean pays() {
		return this.wins == USUAL || this.wins == MOST;
	}

	public List<Next> nexts() {
		return this.nexts;
	}

	void offer(final List<Next> offered) {
		this.nexts = List.copyOf(offered);
	}

	/**
	 * What may come after a beast of this kind and level: another kind at the same level, and one a level on. Kinds that are open
	 * so far to the hunter this log is of come before any that are not, and the same kind again only if there is no other.
	 */
	public static List<Next> after(final HuntLog.Log log, final String last, final int level, final RandomSource random) {
		List<String> kinds = new ArrayList<>(HuntSpawns.rules().stream().map(rule -> EntityType.getKey(rule.type()).getPath())
			.filter(kind -> !kind.equals(last) && Departure.open(log, kind, 0)).toList());
		if (kinds.isEmpty()) {
			kinds.add(last);
		}
		String first = one(log, kinds, level, random);
		kinds.remove(first);
		Next even = new Next(first, Math.min(level, Frenzy.open(log, first)), false);
		String other = kinds.isEmpty() ? even.kind() : one(log, kinds, level + 1, random);
		Next harder = new Next(other, Math.min(level + 1, Frenzy.open(log, other)), false);
		return harder.equals(even) ? List.of(even) : List.of(even, harder);
	}

	/** One of these kinds, open as far as this level, or as near to it as any of them is. */
	private static String one(final HuntLog.Log log, final List<String> kinds, final int level, final RandomSource random) {
		int far = Math.min(level, kinds.stream().mapToInt(kind -> Frenzy.open(log, kind)).max().orElse(0));
		List<String> open = kinds.stream().filter(kind -> Frenzy.open(log, kind) >= far).toList();
		return open.get(random.nextInt(open.size()));
	}

	/** The third choice a lodge at home finds them: a kind open to this hunter, as hard as the easiest offered, and scarred. */
	public static Next scarred(final HuntLog.Log log, final List<Next> offered, final RandomSource random) {
		List<String> kinds = HuntSpawns.rules().stream().map(rule -> EntityType.getKey(rule.type()).getPath()).filter(kind -> Departure.open(log, kind, 0)).toList();
		String kind = kinds.isEmpty() ? offered.getFirst().kind() : one(log, kinds, offered.getFirst().level(), random);
		return new Next(kind, Math.min(offered.getFirst().level(), Frenzy.open(log, kind)), true);
	}

	static void register() {
		RunRecord.init();
		PayloadTypeRegistry.clientboundPlay().register(OfferPayload.TYPE, OfferPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(PickPayload.TYPE, PickPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(PickPayload.TYPE, (payload, context) -> HuntTrip.next(context.player(), payload.pick(), payload.rest()));
	}

	/** What has been won, what is in the pot, what it would be after one more, what may come next, and how long there is to choose. */
	public record OfferPayload(int wins, int pot, int more, List<Next> nexts, int ticks) implements CustomPacketPayload {
		public static final Type<OfferPayload> TYPE = new Type<>(Mistinn.id("hunt_chain"));
		public static final StreamCodec<ByteBuf, OfferPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, OfferPayload::wins, ByteBufCodecs.VAR_INT, OfferPayload::pot, ByteBufCodecs.VAR_INT, OfferPayload::more,
			Next.STREAM_CODEC.apply(ByteBufCodecs.list(3)), OfferPayload::nexts, ByteBufCodecs.VAR_INT, OfferPayload::ticks, OfferPayload::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** The one picked of those offered, by its place, or anything else to go home; and whether they rest before it or go straight on. */
	public record PickPayload(int pick, boolean rest) implements CustomPacketPayload {
		public static final Type<PickPayload> TYPE = new Type<>(Mistinn.id("hunt_chain_pick"));
		public static final StreamCodec<ByteBuf, PickPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, PickPayload::pick, ByteBufCodecs.BOOL, PickPayload::rest, PickPayload::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** What is put before whoever chooses, so many ticks before the choice is made for them. */
	OfferPayload offered(final int ticks) {
		int even = this.nexts.stream().mapToInt(Next::level).min().orElse(0);
		return new OfferPayload(this.wins, this.pot(), whole(this.grown + grows(this.wins + 1, even)) + this.staked - this.paid, this.nexts, ticks);
	}
}
