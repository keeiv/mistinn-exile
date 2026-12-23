package life.shizune.mistinn.faction;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.net.Synced;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jspecify.annotations.Nullable;

/**
 * 營地: what a faction has standing on its ground when nobody of it is walking by. About a third of the squares the bandits, the
 * 窳民 or the station hold have a camp on them, put up while a hunter is still too far off to see it done. Three or four of its people
 * keep it, and what they have is in the barrel. Driven off, they leave the fire to go out; whoever holds the ground some days later
 * moves in again.
 */
public final class Camps {
	/** Ticks between two looks round each hunter. */
	private static final int ASKED = 100;
	/** One square in how many has a camp, for those who keep them. */
	private static final int ONE_IN = 3;
	/** How far from every hunter it is put up, how far out it is looked for, and how many places are tried at a time. */
	private static final double UNSEEN = 64.0;
	private static final double OUT = 128.0;
	private static final int TRIES = 48;
	/** How far one camp keeps from the next, on whosever ground. */
	private static final double APART = 80.0;
	/** Ticks hunters have spent on ground before it counts as somebody's own, and is not camped on. */
	private static final long LIVED_ON = 12000L;
	/** How near a hunter must be for its people to be about, and ticks before a camp that was cleared is moved into again. */
	private static final double KEPT = 72.0;
	private static final long EMPTY = 72000L;
	/** How far from their fire its people may have got after somebody, and how near a hunter none of them is put down. */
	private static final double STRAYS = 56.0;
	private static final double BESIDE = 8.0;

	public static final AttachmentType<List<Camp>> BOOK = AttachmentRegistry.<List<Camp>>create(Mistinn.id("camps"), builder -> builder
		.persistent(Camp.CODEC.listOf()));
	/** The camps as every client sees them: for the map. */
	public static final AttachmentType<List<Camp>> VIEW = Synced.of(AttachmentRegistry.<List<Camp>>create(Mistinn.id("camp_view"), builder -> builder
		.syncWith(Camp.STREAM_CODEC.apply(ByteBufCodecs.list()), AttachmentSyncPredicate.all())), Camp.STREAM_CODEC.apply(ByteBufCodecs.list()), Synced.Reach.ALL);

	private Camps() {
	}

	public static void register() {
		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			if (!all(server.overworld()).isEmpty()) {
				server.overworld().setAttached(VIEW, standing(all(server.overworld())));
			}
		});
	}

	public static List<Camp> all(final ServerLevel level) {
		return level.getAttachedOrElse(BOOK, List.<Camp>of());
	}

	/** Those of them that are camps still. */
	private static List<Camp> standing(final List<Camp> all) {
		return all.stream().filter(camp -> !camp.gone()).toList();
	}

	private static void keep(final ServerLevel level, final List<Camp> all) {
		if (!all.equals(all(level))) {
			level.setAttached(BOOK, List.copyOf(all));
			level.setAttached(VIEW, standing(all));
		}
	}

	/** The camp whose people one found here may be, chasing somebody or at home: the nearest that is kept, or null. */
	static @Nullable Camp at(final ServerLevel level, final BlockPos at) {
		return all(level).stream().filter(camp -> camp.kept() && camp.fire().closerThan(at, STRAYS)).min(Comparator.comparingDouble(camp -> camp.fire().distSqr(at))).orElse(null);
	}

	// ── Each few seconds ──────────────────────────────────────────

	static void tick(final ServerLevel level) {
		if (level.getServer().getTickCount() % ASKED != 0 || !Bands.may(level)) {
			return;
		}
		Map<Long, Hold> land = Territory.all(level);
		List<Camp> all = new ArrayList<>(all(level));
		for (ServerPlayer player : level.players()) {
			if (!player.isSpectator()) {
				found(level, player, land, all);
			}
		}
		all.replaceAll(camp -> seen(level, camp, land));
		// one whose fire has been broken up is a camp no longer, but it is remembered: nobody puts up the next one beside it
		all.replaceAll(camp -> !camp.gone() && level.isLoaded(camp.fire()) && !CampPlans.stands(level, camp) ? camp.broken() : camp);
		keep(level, all);
	}

	/** Whether this square has a camp on it, as the seed has it. */
	static boolean chosen(final ServerLevel level, final Hold hold) {
		RandomSource dice = RandomSource.create(level.getSeed() ^ hold.x() * 668265263L ^ hold.z() * 374761393L);
		dice.nextInt();
		return dice.nextInt(ONE_IN) == 0;
	}

	/** Puts up a camp on some square near this hunter that is to have one and has none yet, if there is room out of their sight. */
	private static void found(final ServerLevel level, final ServerPlayer player, final Map<Long, Hold> land, final List<Camp> all) {
		RandomSource random = level.getRandom();
		for (int i = 0; i < TRIES; i++) {
			double angle = random.nextDouble() * Math.PI * 2.0;
			double out = UNSEEN + random.nextDouble() * (OUT - UNSEEN);
			int x = (int) Math.floor(player.getX() + Math.cos(angle) * out);
			int z = (int) Math.floor(player.getZ() + Math.sin(angle) * out);
			Hold hold = land.get(Hold.key(Hold.square(x), Hold.square(z)));
			if (hold == null || hold.owner().isEmpty() || !CampPlans.camps(hold.owner().get()) || !chosen(level, hold)
				|| all.stream().anyMatch(camp -> Hold.square(camp.fire().getX()) == hold.x() && Hold.square(camp.fire().getZ()) == hold.z()
					|| Math.hypot(camp.fire().getX() - x, camp.fire().getZ() - z) < APART)) {
				continue;
			}
			Camp camp = put(level, x, z, hold.owner().get());
			if (camp != null) {
				all.add(camp);
				return;
			}
		}
	}

	/** Puts up a camp with its fire in this column, if there is room and nobody to see it done. */
	private static @Nullable Camp put(final ServerLevel level, final int x, final int z, final Faction whose) {
		if (!level.hasChunk(x >> 4, z >> 4) || level.getChunk(x >> 4, z >> 4).getInhabitedTime() > LIVED_ON) {
			return null;
		}
		BlockPos fire = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z), z);
		if (level.getNearestPlayer(x, fire.getY(), z, UNSEEN - 4.0, false) != null || BandGround.keepsOff(level, fire, whose)
			|| Villages.at(level, x, z, UNSEEN) != null || !CampPlans.room(level, fire)) {
			return null;
		}
		return build(level, fire, whose);
	}

	private static Camp build(final ServerLevel level, final BlockPos fire, final Faction whose) {
		Camp camp = new Camp(fire, whose, Camp.KEPT);
		CampPlans.build(level, camp, level.getRandom().nextInt(4));
		return camp;
	}

	/** Test hook: a camp of these put up here and now, whoever is looking. */
	public static Camp pitch(final ServerLevel level, final BlockPos fire, final Faction whose) {
		Camp camp = build(level, fire, whose);
		List<Camp> all = new ArrayList<>(all(level));
		all.add(camp);
		keep(level, all);
		return camp;
	}

	/** A camp with a hunter coming near it: its people are about it, or whoever holds the ground by now has moved in. */
	private static Camp seen(final ServerLevel level, final Camp camp, final Map<Long, Hold> land) {
		if (camp.gone() || level.getNearestPlayer(camp.fire().getX(), camp.fire().getY(), camp.fire().getZ(), KEPT, false) == null || !CampPlans.stands(level, camp)) {
			return camp;
		}
		if (camp.kept()) {
			people(level, camp);
			return camp;
		}
		Hold hold = land.get(Hold.key(Hold.square(camp.fire().getX()), Hold.square(camp.fire().getZ())));
		Faction now = hold == null ? null : hold.owner().orElse(null);
		if (now == null || !CampPlans.camps(now) || level.getGameTime() - camp.cleared() < EMPTY || BandGround.keepsOff(level, camp.fire(), now)
			|| level.getNearestPlayer(camp.fire().getX(), camp.fire().getY(), camp.fire().getZ(), KEPT / 2.0, false) != null) {
			return camp;
		}
		Camp taken = camp.taken(now);
		CampPlans.light(level, taken, true);
		CampPlans.restock(level, taken);
		people(level, taken);
		return taken;
	}

	private static void people(final ServerLevel level, final Camp camp) {
		if (Bands.posted(camp)) {
			return;
		}
		for (int i = 0; i < 12; i++) {
			BlockPos at = camp.somewhere(level);
			if (at != null && level.getNearestPlayer(at.getX(), at.getY(), at.getZ(), BESIDE, false) == null) {
				Bands.raised(level, camp.whose(), at, at, 3 + level.getRandom().nextInt(2)).posted(camp);
				return;
			}
		}
	}

	/** Its people are dead or run off: the fire goes out, and it stays empty for some days. */
	static void cleared(final ServerLevel level, final Camp camp) {
		List<Camp> all = new ArrayList<>(all(level));
		all.replaceAll(known -> known.same(camp) ? known.cleared(level.getGameTime()) : known);
		keep(level, all);
		if (level.isLoaded(camp.fire())) {
			CampPlans.light(level, camp, false);
		}
		for (ServerPlayer player : level.players()) {
			if (player.blockPosition().closerThan(camp.fire(), KEPT)) {
				player.sendSystemMessage(Component.translatable("message.mistinn.camp.cleared", camp.whose().title()));
			}
		}
	}
}
