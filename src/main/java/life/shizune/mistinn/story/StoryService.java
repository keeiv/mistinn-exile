package life.shizune.mistinn.story;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.keeper.RustWheel;
import life.shizune.mistinn.keeper.Snuffer;
import life.shizune.mistinn.keeper.SunkenBell;
import life.shizune.mistinn.net.Synced;
import life.shizune.mistinn.salt.SaltService;
import life.shizune.mistinn.world.Builder;
import life.shizune.mistinn.world.SaltWorks;
import life.shizune.mistinn.world.Structures;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import org.jspecify.annotations.Nullable;
import life.shizune.mistinn.world.Lighthouse;
import static life.shizune.mistinn.story.StoryGround.findCoast;
import static life.shizune.mistinn.story.StoryGround.findStationGround;
import static life.shizune.mistinn.story.StoryAnchor.achievement;
import static life.shizune.mistinn.story.StoryAnchor.burn;
import static life.shizune.mistinn.story.StoryAnchor.card;
import static life.shizune.mistinn.story.StoryAnchor.ending;
import static life.shizune.mistinn.story.StoryAnchor.ensureInn;
import static life.shizune.mistinn.story.StorySaltRoad.bellDown;
import static life.shizune.mistinn.story.StorySaltRoad.ensureRoad;
import static life.shizune.mistinn.story.StorySaltRoad.foundCairn;
import static life.shizune.mistinn.story.StorySaltRoad.heardTheBell;
import static life.shizune.mistinn.story.StorySaltRoad.nightOutside;
import static life.shizune.mistinn.story.StorySaltRoad.ring;
import static life.shizune.mistinn.story.StorySaltRoad.road;
import static life.shizune.mistinn.story.StorySaltWorks.ensureWorks;
import static life.shizune.mistinn.story.StorySaltWorks.wheelDown;
import static life.shizune.mistinn.story.StorySaltWorks.works;
import static life.shizune.mistinn.story.StoryCards.LAST_CARD;
import static life.shizune.mistinn.story.StoryCards.WAITING;
import static life.shizune.mistinn.story.StoryCards.cardWhenCalm;
import static life.shizune.mistinn.story.StoryCards.waitingCards;
import static life.shizune.mistinn.story.StoryObjectives.finishDelivery;
import static life.shizune.mistinn.story.StoryObjectives.keeperDown;
import static life.shizune.mistinn.story.StoryTargets.target;

/**
 * The story on the server: each hunter's objective, what completes it, and what is shown when it
 * does (story cards, radio calls, the scene over a fallen keeper). Only story worlds have any of
 * it; in free exploration this service does nothing.
 */
public final class StoryService {
	/** Each hunter's progress, sent to that hunter for the objective HUD, minimap and journal. */
	public static final AttachmentType<StoryProgress> PROGRESS = Synced.of(AttachmentRegistry.<StoryProgress>create(Mistinn.id("story"), builder -> builder
		.persistent(StoryProgress.CODEC)
		.syncWith(StoryProgress.STREAM_CODEC, AttachmentSyncPredicate.targetOnly())
		.copyOnDeath()), StoryProgress.STREAM_CODEC, Synced.Reach.SELF);

	/** The guaranteed places, kept on the overworld once built. */
	public static final AttachmentType<StoryPlaces> PLACES = AttachmentRegistry.<StoryPlaces>create(Mistinn.id("story_places"), builder -> builder
		.persistent(StoryPlaces.CODEC));
	/**
	 * Has the ground where the drop station may stand made while a hunter is still falling in, so it is ready when the
	 * places are built on landing instead of being made then and there; lets go by itself after a minute. Never saved.
	 */
	private static final net.minecraft.server.level.TicketType GROUND = net.minecraft.core.Registry.register(
		net.minecraft.core.registries.BuiltInRegistries.TICKET_TYPE, Mistinn.id("story_ground"),
		new net.minecraft.server.level.TicketType(1200L, net.minecraft.server.level.TicketType.FLAG_LOADING));

	/** The places of chapters 2 and 3, kept on the overworld once built. */
	public static final AttachmentType<StoryRoad> ROAD = AttachmentRegistry.<StoryRoad>create(Mistinn.id("story_road"), builder -> builder
		.persistent(StoryRoad.CODEC));

	/** The places of chapter 4, kept on the overworld once built. */
	public static final AttachmentType<StoryWorks> WORKS = AttachmentRegistry.<StoryWorks>create(Mistinn.id("story_works"), builder -> builder
		.persistent(StoryWorks.CODEC));

	/** The Mist Inn of chapter 5, kept on the overworld once built. */
	public static final AttachmentType<StoryInn> INN = AttachmentRegistry.<StoryInn>create(Mistinn.id("story_inn"), builder -> builder
		.persistent(StoryInn.CODEC));

	/** How the story of this world ended, once it has: the same for every hunter in it. */
	static final AttachmentType<StoryEnding> ENDING = AttachmentRegistry.<StoryEnding>create(Mistinn.id("story_ending"), builder -> builder
		.persistent(StoryEnding.CODEC));

	/** How far the team has come: the story is the team's, every hunter on the same objective. */
	private static final AttachmentType<StoryStep> TEAM_STEP = AttachmentRegistry.<StoryStep>create(Mistinn.id("story_team_step"), builder -> builder
		.persistent(Codec.STRING.xmap(StoryStep::byId, step -> step.id)));

	/** The last shared objective completed in the story world. */
	private static final AttachmentType<StoryStep> CHAPTER_PROGRESS = AttachmentRegistry.<StoryStep>create(Mistinn.id("story_chapter_progress"), builder -> builder
		.persistent(Codec.STRING.xmap(StoryStep::byId, step -> step.id)));

	/** How near counts as having reached a place, in blocks. */
	private static final double STATION_REACH = 7.0;
	private static final double LIGHTHOUSE_REACH = 28.0;
	private static final double LAMP_ROOM_REACH = 7.0;
	private static final double CAIRN_REACH = 6.0;
	private static final double BELL_STATION_REACH = 28.0;
	private static final double BELFRY_REACH = 7.0;
	private static final double POD_REACH = 8.0;
	private static final double WORKS_REACH = 28.0;
	/** Inside the wall of the wheel's yard, a little in from it. */
	private static final double YARD_REACH = SaltWorks.YARD - 1.0;
	/** How far inland from the drop station the salt works of the story is first looked for. */
	static final int WORKS_INLAND = 260;
	/** Where along the way from the fog-bell station to the salt works, as a share of it, the answering pod comes down. */
	static final double POD_AT = 0.35;
	/** Where along the way from the salt works to the fog-bell station, as a share of it, the Mist Inn stands. */
	static final double INN_AT = 0.3;
	/** How far from the drop station the fog-bell station of the story is first looked for, on the far side from the lighthouse. */
	static final int ROAD_LENGTH = 360;
	/** The fog-bell station stands at least this far from the lighthouse. */
	static final int APART = 96;
	/** Where along the road, as a share of it, its three cairns stand. */
	static final double[] CAIRN_AT = {0.3, 0.55, 0.8};
	/** The station's bell, as rung at every drop: the night toll and the answer are the same sound. */
	static final float DROP_BELL_PITCH = 0.6F;
	/** How far from spawn the guaranteed drop station stands. */
	static final int STATION_MIN = 150;
	static final int STATION_MAX = 240;
	/** Ticks after first joining before the opening card, so the world has drawn. */
	private static final int OPENING_DELAY = 60;
	/** A teammate this near sees a scene played where it happened; further off they hear its lines. */
	private static final double SCENE_REACH = 64.0;
	/** The hunters of the team: everyone in the world. A seam for tests, whose second hunter is not in the player list. */
	public static java.util.function.Function<MinecraftServer, List<ServerPlayer>> hunters = server -> server.getPlayerList().getPlayers();

	private StoryService() {
	}

	// ── Payloads ──────────────────────────────────────────────────

	/** Shows a full-screen story card. */
	public record CardPayload(String card) implements CustomPacketPayload {
		public static final Type<CardPayload> TYPE = new Type<>(Mistinn.id("story_card"));
		public static final StreamCodec<ByteBuf, CardPayload> CODEC = ByteBufCodecs.STRING_UTF8.map(CardPayload::new, CardPayload::card);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/**
	 * Plays a sequence of lines as subtitles. With a {@code focus} entity (not -1) it is an
	 * in-world scene: letterboxed, the view held on that entity. A card may follow it.
	 */
	public record LinesPayload(String sequence, int focus, String cardAfter) implements CustomPacketPayload {
		public static final Type<LinesPayload> TYPE = new Type<>(Mistinn.id("story_lines"));
		public static final StreamCodec<ByteBuf, LinesPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.STRING_UTF8, LinesPayload::sequence,
			ByteBufCodecs.VAR_INT, LinesPayload::focus,
			ByteBufCodecs.STRING_UTF8, LinesPayload::cardAfter,
			LinesPayload::new
		);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	public static void init() {
		PayloadTypeRegistry.clientboundPlay().register(CardPayload.TYPE, CardPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(LinesPayload.TYPE, LinesPayload.CODEC);
		// after the world mode is settled (WorldMode registers its own SERVER_STARTED first)
		ServerLifecycleEvents.SERVER_STARTED.register(StoryService::ensurePlaces);
		ServerPlayerEvents.JOIN.register(StoryService::join);
		ServerTickEvents.END_SERVER_TICK.register(StoryService::tick);
		// nothing still to come carries over into another world
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
			LATER.clear();
			WAITING.clear();
			LAST_CARD.clear();
			StoryScout.forget();
		});
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			if (entity instanceof Snuffer keeper) {
				keeperDown(keeper);
			} else if (entity instanceof SunkenBell bell) {
				bellDown(bell);
			} else if (entity instanceof RustWheel wheel) {
				wheelDown(wheel);
			}
		});
		// the great bell of the story's belfry, rung by hand at the end of chapter 3
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			if (level.isClientSide() || !(player instanceof ServerPlayer hunter) || hand != InteractionHand.MAIN_HAND) {
				return InteractionResult.PASS;
			}
			if (ring(hunter, hit.getBlockPos()) || burn(hunter, hit.getBlockPos(), hunter.getItemInHand(hand))) {
				return InteractionResult.SUCCESS;
			}
			return InteractionResult.PASS;
		});
	}

	public static boolean active(final @Nullable MinecraftServer server) {
		return server != null && WorldMode.of(server) == WorldMode.STORY;
	}

	public static @Nullable StoryProgress get(final ServerPlayer player) {
		return player.getAttached(PROGRESS);
	}

	static @Nullable StoryPlaces places(final MinecraftServer server) {
		return server.overworld().getAttached(PLACES);
	}

	// ── Progress ──────────────────────────────────────────────────

	private static void join(final ServerPlayer player) {
		MinecraftServer server = player.level().getServer();
		if (!active(server)) {
			return;
		}
		StoryProgress progress = get(player);
		if (progress == null) {
			player.setAttached(PROGRESS, StoryProgress.START);
		} else if (progress.step() == StoryStep.WAIT && !completed(server, StoryStep.RING)) {
			// waiting at the end of chapter 1 since before chapter 2 was written: the road opens now
			complete(server, StoryStep.DELIVER);
			ensureRoad(server);
			advance(player, StoryStep.LISTEN);
		} else if (progress.step() == StoryStep.WAIT && !completed(server, StoryStep.RUST_WHEEL)) {
			// waiting at the end of chapter 3 since before chapter 4 was written: the station answers now
			complete(server, StoryStep.DELIVER);
			ensureWorks(server);
			advance(player, StoryStep.POD);
		} else if (progress.step() == StoryStep.WAIT) {
			// waiting at the end of chapter 4 since before chapter 5 was written: the station is to be heard from now
			ensureInn(server);
			advance(player, StoryStep.CALL);
		} else if (progress.step().ordinal() > StoryStep.DELIVER.ordinal()) {
			complete(server, StoryStep.DELIVER);
		} else if (progress.step() == StoryStep.DELIVER) {
			complete(server, StoryStep.SNUFFER);
		}
		catchUp(player);
	}

	/**
	 * A hunter arrives where the team has gone on without them: they are brought to the team's
	 * objective. In a world from before the story was shared, the hunter furthest along sets it.
	 */
	public static void catchUp(final ServerPlayer player) {
		MinecraftServer server = player.level().getServer();
		StoryProgress progress = get(player);
		if (progress == null) {
			return;
		}
		StoryStep team = server.overworld().getAttached(TEAM_STEP);
		if (team == null || team.ordinal() <= progress.step().ordinal()) {
			server.overworld().setAttached(TEAM_STEP, progress.step());
			// this hunter is the furthest along: whoever is here and behind comes up to them
			for (ServerPlayer mate : hunters.apply(server)) {
				if (mate != player && get(mate) != null && get(mate).step().ordinal() < progress.step().ordinal()) {
					catchUp(mate);
				}
			}
			return;
		}
		// an ending reached while they were away comes to them as it came to the others, by the choice's own path
		StoryStep to = team.ordinal() >= StoryStep.ENDED.ordinal() && progress.step().ordinal() < StoryStep.ENDED.ordinal() ? StoryStep.CHOOSE : team;
		if (to.ordinal() <= progress.step().ordinal()) {
			return;
		}
		advance(player, to);
		player.sendSystemMessage(Component.translatable("message.mistinn.story.caught_up",
			Component.translatable("story.mistinn.step." + to.id)));
	}

	/**
	 * Moves the hunter who did it on to {@code next}, and the rest of the team with them: one
	 * objective for all. Returns the teammates it moved (those who were behind {@code next}).
	 */
	static List<ServerPlayer> advanceTeam(final ServerPlayer actor, final StoryStep next) {
		MinecraftServer server = actor.level().getServer();
		advance(actor, next);
		StoryStep team = server.overworld().getAttached(TEAM_STEP);
		if (team == null || team.ordinal() < next.ordinal()) {
			server.overworld().setAttached(TEAM_STEP, next);
		}
		List<ServerPlayer> moved = new ArrayList<>();
		for (ServerPlayer mate : hunters.apply(server)) {
			StoryProgress progress = get(mate);
			if (mate == actor || progress == null || progress.step().ordinal() >= next.ordinal()) {
				continue;
			}
			advance(mate, next);
			moved.add(mate);
		}
		return moved;
	}

	/** Whether a teammate is near enough to the one who did it to see the scene where it happened. */
	static boolean nearby(final ServerPlayer mate, final ServerPlayer actor) {
		return mate.level() == actor.level() && mate.distanceToSqr(actor) <= SCENE_REACH * SCENE_REACH;
	}

	/**
	 * Plays a sequence for the one who did it and for the teammates moved with them: those near see
	 * it as it is (the scene and the card after it), those far off hear the lines, and their card
	 * waits until they are out of a fight.
	 */
	static void play(final ServerPlayer actor, final List<ServerPlayer> team, final String sequence, final int focus, final String cardAfter) {
		play(actor, sequence, focus, cardAfter);
		for (ServerPlayer mate : team) {
			if (nearby(mate, actor)) {
				play(mate, sequence, focus, cardAfter);
			} else {
				play(mate, sequence, -1, "");
				if (!cardAfter.isEmpty()) {
					cardWhenCalm(mate, cardAfter);
				}
			}
		}
	}

	/** Where the team is in the story, or null before anyone has a place in it. */
	public static @Nullable StoryStep teamStep(final MinecraftServer server) {
		return server.overworld().getAttached(TEAM_STEP);
	}

	static boolean completed(final MinecraftServer server, final StoryStep step) {
		StoryStep last = server.overworld().getAttached(CHAPTER_PROGRESS);
		return last != null && last.ordinal() >= step.ordinal();
	}

	static void complete(final MinecraftServer server, final StoryStep step) {
		if (!completed(server, step)) {
			server.overworld().setAttached(CHAPTER_PROGRESS, step);
		}
	}

	/**
	 * A trainee is falling into a story world whose places are not built yet: the ground of the first ring of spots the
	 * drop station is looked for on (where it nearly always stands) is made now, off the server thread, so building the
	 * places on landing does not stop the world to make it.
	 */
	public static void readyGround(final MinecraftServer server) {
		ServerLevel level = server.overworld();
		if (level.hasAttached(PLACES)) {
			return;
		}
		BlockPos spawn = level.getRespawnData().pos();
		// the same draw findStationGround makes, so these are the spots it will try first
		float start = places(level).nextFloat() * (float) (Math.PI * 2.0);
		for (int i = 0; i < 12; i++) {
			double angle = start + i * Math.PI * 2.0 / 12.0;
			int x = spawn.getX() + (int) Math.round(Math.cos(angle) * STATION_MIN);
			int z = spawn.getZ() + (int) Math.round(Math.sin(angle) * STATION_MIN);
			level.getChunkSource().addTicketWithRadius(GROUND, new net.minecraft.world.level.ChunkPos(x >> 4, z >> 4), 1);
		}
	}

	/** A trainee has elected to begin the story in this world, with players already online. */
	public static void beginAfterTraining(final MinecraftServer server) {
		ensurePlaces(server);
		server.getPlayerList().getPlayers().forEach(StoryService::join);
	}

	private static void tick(final MinecraftServer server) {
		if (!active(server)) {
			return;
		}
		later();
		waitingCards(server);
		StoryScout.tick(server);
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			StoryProgress progress = get(player);
			if (progress == null) {
				continue;
			}
			if (!progress.opened() && player.tickCount >= OPENING_DELAY) {
				player.setAttached(PROGRESS, progress.open());
				ServerPlayNetworking.send(player, new CardPayload(StoryScript.DROP.id()));
				continue;
			}
			if (server.getTickCount() % 10 == 0) {
				check(server, player, progress);
			}
		}
	}

	/** The objectives completed by being somewhere or having something. */
	private static void check(final MinecraftServer server, final ServerPlayer player, final StoryProgress progress) {
		StoryPlaces places = places(server);
		switch (progress.step()) {
			case SALT -> {
				if (SaltService.get(player) >= StoryStep.SALT_GOAL) {
					advanceTeam(player, StoryStep.STATION);
				}
			}
			case STATION -> {
				if (places != null && near(player, places.station(), STATION_REACH)) {
					advanceTeam(player, StoryStep.RADIO);
				}
			}
			case LIGHTHOUSE -> {
				if (places != null && near(player, places.lighthouse(), LIGHTHOUSE_REACH)) {
					advanceTeam(player, StoryStep.BELL);
				}
			}
			case LAMP_ROOM -> {
				if (places != null && near(player, places.lampRoom(), LAMP_ROOM_REACH) && player.getY() >= places.lampRoom().getY() - 0.5) {
					advanceTeam(player, StoryStep.SNUFFER);
				}
			}
			case SNUFFER -> {
				if (completed(server, StoryStep.SNUFFER)) {
					advance(player, StoryStep.DELIVER);
				}
			}
			case DELIVER -> {
				if (player.isAlive() && completed(server, StoryStep.DELIVER)) {
					finishDelivery(player);
				}
			}
			case LISTEN -> {
				StoryRoad road = ensureRoad(server);
				if (road != null && nightOutside(player)) {
					heardTheBell(player, road);
				}
			}
			case CAIRN_1, CAIRN_2, CAIRN_3 -> {
				StoryRoad road = road(server);
				int cairn = StoryStep.CAIRNS.indexOf(progress.step());
				if (road != null && cairn < road.cairns().size() && near(player, road.cairns().get(cairn), CAIRN_REACH)) {
					foundCairn(player, cairn);
				}
			}
			case BELL_STATION -> {
				StoryRoad road = road(server);
				if (road != null && near(player, road.bellStation(), BELL_STATION_REACH)) {
					card(player, advanceTeam(player, StoryStep.BELL_REST), StoryScript.BELL_STATION.id());
				}
			}
			case BELFRY -> {
				StoryRoad road = road(server);
				if (road != null && near(player, road.belfry(), BELFRY_REACH) && player.getY() >= road.belfry().getY() - 0.5) {
					advanceTeam(player, StoryStep.SUNKEN_BELL);
				}
			}
			case SUNKEN_BELL -> {
				// it fell to someone else while this hunter was elsewhere
				if (completed(server, StoryStep.SUNKEN_BELL)) {
					advance(player, StoryStep.RING);
				}
			}
			case RING -> {
				if (completed(server, StoryStep.RING)) {
					ensureWorks(server);
					advance(player, StoryStep.POD);
					ServerPlayNetworking.send(player, new CardPayload(StoryScript.ANSWER.id()));
				}
			}
			case POD -> {
				StoryWorks works = ensureWorks(server);
				if (works != null && near(player, works.pod(), POD_REACH)) {
					play(player, advanceTeam(player, StoryStep.SALT_WORKS), StoryScript.SUPPLY_CALL, -1, StoryScript.SALT_WORKS.id());
				}
			}
			case SALT_WORKS -> {
				StoryWorks works = works(server);
				if (works != null && near(player, works.works(), WORKS_REACH)) {
					advanceTeam(player, StoryStep.WORKS_BELL);
				}
			}
			case YARD -> {
				StoryWorks works = works(server);
				if (works != null && near(player, works.works(), YARD_REACH) && Math.abs(player.getY() - works.works().getY()) <= 4.0) {
					advanceTeam(player, StoryStep.RUST_WHEEL);
				}
			}
			case RUST_WHEEL -> {
				// it stopped for someone else while this hunter was elsewhere
				if (completed(server, StoryStep.RUST_WHEEL)) {
					ensureInn(server);
					advance(player, StoryStep.CALL);
					ServerPlayNetworking.send(player, new CardPayload(StoryScript.STOPPED.id()));
				}
			}
			case CHOOSE -> {
				// another hunter chose for this world while this one was elsewhere: the same ending, the card alone
				StoryEnding ending = ending(server);
				if (ending != null) {
					advance(player, StoryStep.ENDED);
					life.shizune.mistinn.achievement.AchievementService.grant(player, achievement(ending));
					life.shizune.mistinn.ledger.LedgerService.tell(player, "ending." + ending.name().toLowerCase(java.util.Locale.ROOT), true);
					ServerPlayNetworking.send(player, new CardPayload(card(ending).id()));
					catchUp(player);
				}
			}
			default -> StoryDeep.check(server, player, progress);
		}
	}

	private static boolean near(final ServerPlayer player, final BlockPos place, final double reach) {
		double dx = player.getX() - (place.getX() + 0.5);
		double dz = player.getZ() - (place.getZ() + 0.5);
		return player.level() == player.level().getServer().overworld() && dx * dx + dz * dz <= reach * reach;
	}

	/** Moves a hunter on to {@code next}, pointing the minimap at its place. */
	public static void advance(final ServerPlayer player, final StoryStep next) {
		StoryProgress progress = get(player);
		if (progress == null) {
			return;
		}
		player.setAttached(PROGRESS, progress.at(next, target(player.level().getServer(), next)));
	}

	/** Sends a sequence of lines (and the card after it) and records it for the journal. */
	static void play(final ServerPlayer player, final String sequence, final int focus, final String cardAfter) {
		StoryProgress progress = get(player);
		if (progress != null) {
			player.setAttached(PROGRESS, progress.hear(sequence));
		}
		if (!player.hasDisconnected()) {
			ServerPlayNetworking.send(player, new LinesPayload(sequence, focus, cardAfter));
		}
	}

	// ── Later: steps the story takes a few ticks on ──────────────────

	/** Things the story does a little later: tolls spaced out, a card after them. */
	private record Later(int tick, Runnable run) {
	}

	private static final java.util.List<Later> LATER = new java.util.ArrayList<>();
	static int now;

	static void later(final int ticks, final Runnable run) {
		LATER.add(new Later(now + ticks, run));
	}

	static void later() {
		now++;
		for (int i = LATER.size() - 1; i >= 0; i--) {
			if (LATER.get(i).tick() <= now) {
				LATER.remove(i).run().run();
			}
		}
	}

	// ── The guaranteed places ────────────────────────────────────────

	/** In a new story world, builds the drop station and the lighthouse the story leads to. */
	private static void ensurePlaces(final MinecraftServer server) {
		ServerLevel level = server.overworld();
		if (!active(server) || level.hasAttached(PLACES)) {
			return;
		}
		BlockPos spawn = level.getRespawnData().pos();
		RandomSource random = places(level);

		BlockPos stationFloor = findStationGround(level, spawn, random);
		Builder station = new Builder(level, stationFloor, random);
		station.clear(-6, 1, -6, 6, 12, 6);
		Structures.station(station, Structures.Station.INTACT);
		BlockPos radio = stationFloor.offset(Structures.RADIO);

		BlockPos lighthouseFloor = findCoast(level, stationFloor);
		Builder tower = new Builder(level, lighthouseFloor, random);
		BlockPos lampRoom = Lighthouse.lighthouse(tower);

		level.setAttached(PLACES, new StoryPlaces(stationFloor, radio, lighthouseFloor, lampRoom));
		Mistinn.LOGGER.info("Story places: drop station {}, lighthouse {}", stationFloor, lighthouseFloor);
	}

	/** The draws that lay out a story world's places, the same for the same world. */
	static RandomSource places(final ServerLevel level) {
		return RandomSource.create(level.getSeed() ^ 0x53746F7279L);
	}
}
