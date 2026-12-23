package life.shizune.mistinn.faction;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import life.shizune.mistinn.registry.MistinnItems;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.Prediction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.behavior.BehaviorUtils;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/**
 * Fights for a square: two bands marching on one place where a hunter can see it, and what comes of it. The factions' own moves send
 * some ({@link Territory}); but those are spread over all the land that is known, so each hunter out in the open is besides sure to see
 * one every so often, between two who have ground round about. While it lasts the two sides have eyes for each other first. A hunter
 * who helps the village's or the station's side to win is thanked for it.
 */
public final class Clashes {
	/** Ticks before a fight for a square is called off. */
	private static final int LONGEST = 2400;
	/** Ticks between two askings whether a hunter is due to see one, the quiet after one, and how long after it another is sure. */
	private static final int ASKED = 200;
	private static final int QUIET = 4800;
	private static final int SURE = 36000;
	/** How far off it is fought: near enough to see, and further where a hunter has their home. */
	private static final double NEAR = 24.0;
	private static final double FAR = 40.0;
	private static final double FROM_HOME = 84.0;
	/** How far apart the two sides come in, and how far off another fight must be not to be the same one. */
	private static final double APART = 18.0;
	private static final double SAME = 160.0;
	/** How far off those who fought beside them are still thanked. */
	private static final double THANKED = 48.0;

	/** Two bands sent to one place for a square, and the hunters who have struck at each. */
	record Clash(int x, int z, Band attack, Band defence, long began, Set<UUID> forAttack, Set<UUID> forDefence) {
		Band other(final Band band) {
			return band == this.attack ? this.defence : this.attack;
		}
	}

	private static final List<Clash> CLASHES = new ArrayList<>();
	/** When each hunter last had one before them. */
	private static final Map<UUID, Long> SEEN = new HashMap<>();

	private Clashes() {
	}

	static void register() {
		ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, base, taken, blocked) -> {
			if (!CLASHES.isEmpty() && entity instanceof Mob mob && source.getEntity() instanceof ServerPlayer hunter) {
				struck(mob, hunter);
			}
		});
		// the blow that kills is not told of above
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			if (!CLASHES.isEmpty() && entity instanceof Mob mob && source.getEntity() instanceof ServerPlayer hunter) {
				struck(mob, hunter);
			}
		});
	}

	static void forget() {
		CLASHES.clear();
		SEEN.clear();
	}

	static void gone(final UUID hunter) {
		SEEN.remove(hunter);
	}

	/** A hunter has struck one of a side: they are with the other now, and not with this one. */
	private static void struck(final Mob mob, final ServerPlayer hunter) {
		Band band = Bands.of(mob);
		if (band == null || band.clash == null) {
			return;
		}
		boolean attacker = band == band.clash.attack();
		(attacker ? band.clash.forDefence() : band.clash.forAttack()).add(hunter.getUUID());
		(attacker ? band.clash.forAttack() : band.clash.forDefence()).remove(hunter.getUUID());
	}

	/** Whom one of a band in a fight for a square is there to fight: the nearest of the other side, unless they cannot get at each other. */
	static @Nullable LivingEntity foe(final Mob mob) {
		Band band = CLASHES.isEmpty() ? null : Bands.of(mob);
		if (band == null || band.clash == null || band.beaten || band.staring >= Band.STARES) {
			return null;
		}
		Band other = band.clash.other(band);
		return other.beaten ? null : other.people.stream().filter(LivingEntity::isAlive).min(Comparator.comparingDouble(mob::distanceToSqr)).orElse(null);
	}

	/** Each second: whether any of them is over, and whether some hunter is due to see another. */
	static void tick(final ServerLevel level) {
		for (Clash clash : List.copyOf(CLASHES)) {
			judge(level, clash);
		}
		if (level.getServer().getTickCount() % ASKED != 0) {
			return;
		}
		long now = level.getGameTime();
		for (ServerPlayer player : List.copyOf(level.players())) {
			if (!player.isSpectator()) {
				long since = now - SEEN.computeIfAbsent(player.getUUID(), id -> now);
				if (level.getRandom().nextFloat() < (since - QUIET) / (float) SURE) {
					stage(level, player);
				}
			}
		}
	}

	/** An attack on {@code hold}, if a hunter is on it to see: two bands sent to one place. False when nobody is, or there is no room. */
	static boolean clash(final ServerLevel level, final Faction attack, final Hold hold) {
		for (ServerPlayer player : level.players()) {
			if (!player.isSpectator() && Hold.square(player.getX()) == hold.x() && Hold.square(player.getZ()) == hold.z()) {
				return Bands.may(level) && !about(player.blockPosition()) && clash(level, attack, hold, player);
			}
		}
		return false;
	}

	/** Whether one is being fought near here already. */
	private static boolean about(final BlockPos at) {
		return CLASHES.stream().anyMatch(clash -> clash.attack().bound.closerThan(at, SAME) || clash.defence().bound.closerThan(at, SAME));
	}

	/** The same, before this hunter. */
	public static boolean clash(final ServerLevel level, final Faction attack, final Hold hold, final ServerPlayer witness) {
		return march(level, attack, hold.owner().orElseThrow(), BandGround.spot(level, witness, NEAR, FAR, hold, attack), witness);
	}

	/**
	 * A fight before this hunter, wherever they are in the open: over the square it falls on if somebody holds it, by one who has ground
	 * beside it; else between any two round about, or anyone at all come from further off. Whether there was room for one.
	 */
	public static boolean stage(final ServerLevel level, final ServerPlayer witness) {
		if (!Bands.may(level) || about(witness.blockPosition())) {
			return false;
		}
		RandomSource random = level.getRandom();
		List<Faction> round = Comings.round(level, witness, List.of());
		for (int i = 0; i < 6; i++) {
			Faction any = round.isEmpty() ? Faction.values()[random.nextInt(Faction.values().length)] : round.get(random.nextInt(round.size()));
			BlockPos middle = BandGround.spot(level, witness, NEAR, i < 3 ? FAR : FROM_HOME, null, any);
			if (middle == null) {
				continue;
			}
			Hold hold = Territory.at(level, middle.getX(), middle.getZ());
			Faction defence = hold == null ? any : hold.owner().orElse(any);
			List<Faction> foes = round.stream().filter(defence::hostile).toList();
			if (foes.isEmpty()) {
				foes = List.of(Faction.values()).stream().filter(defence::hostile).toList();
			}
			if (march(level, foes.get(random.nextInt(foes.size())), defence, middle, witness)) {
				return true;
			}
		}
		return false;
	}

	private static boolean march(final ServerLevel level, final Faction attack, final Faction defence, final @Nullable BlockPos middle, final ServerPlayer witness) {
		if (middle == null || BandGround.keepsOff(level, middle, attack) || BandGround.keepsOff(level, middle, defence)) {
			return false;
		}
		// across the hunter's view of it, not over their head; aslant if the ground does not allow that
		double across = Math.atan2(middle.getZ() - witness.getZ(), middle.getX() - witness.getX()) + Math.PI / 2.0;
		for (double turn : new double[] {0.0, 0.5, -0.5}) {
			BlockPos one = side(level, middle, across + turn, attack);
			BlockPos other = side(level, middle, across + turn + Math.PI, defence);
			if (one != null && other != null) {
				begin(level, attack, defence, middle, one, other);
				return true;
			}
		}
		return false;
	}

	/** Where one side comes in, or null if it could not stand there. */
	private static @Nullable BlockPos side(final ServerLevel level, final BlockPos middle, final double angle, final Faction faction) {
		BlockPos at = BandGround.ground(level, Mth.floor(middle.getX() + Math.cos(angle) * APART), Mth.floor(middle.getZ() + Math.sin(angle) * APART));
		return at == null || Math.abs(at.getY() - middle.getY()) > 12 || BandGround.keepsOff(level, at, faction) ? null : at;
	}

	private static void begin(final ServerLevel level, final Faction attack, final Faction defence, final BlockPos middle, final BlockPos one, final BlockPos other) {
		int x = Hold.square(middle.getX());
		int z = Hold.square(middle.getZ());
		Hold hold = Territory.all(level).get(Hold.key(x, z));
		boolean theirs = hold != null && hold.heldBy(defence);
		Band first = Bands.raised(level, attack, one, middle, 4);
		Band second = Bands.raised(level, defence, other, middle, theirs && hold.strength() >= 4 ? 4 : 3);
		Clash clash = new Clash(x, z, first, second, level.getGameTime(), new HashSet<>(), new HashSet<>());
		first.clash = clash;
		second.clash = clash;
		CLASHES.add(clash);
		Bands.heard(level, first, one);
		Bands.heard(level, second, other);
		for (ServerPlayer player : level.players()) {
			if (player.blockPosition().closerThan(middle, 96.0)) {
				SEEN.put(player.getUUID(), level.getGameTime());
				player.sendSystemMessage(Component.translatable(theirs ? "message.mistinn.territory.clash" : "message.mistinn.territory.met", attack.title(), defence.title()));
			}
		}
	}

	/** Whether a fight for a square is over, and what came of it. */
	private static void judge(final ServerLevel level, final Clash clash) {
		boolean attack = clash.attack.stands();
		boolean defence = clash.defence.stands();
		if (attack && defence && level.getGameTime() - clash.began < LONGEST) {
			return;
		}
		CLASHES.remove(clash);
		clash.attack.clash = null;
		clash.defence.clash = null;
		if (attack == defence) {
			// called off, or nobody left to have it
			return;
		}
		Band won = attack ? clash.attack : clash.defence;
		Hold hold = Territory.all(level).get(Hold.key(clash.x, clash.z));
		if (hold != null && hold.heldBy(won.faction)) {
			Territory.set(level, hold.firmer(1));
			for (ServerPlayer player : level.players()) {
				if (Hold.square(player.getX()) == clash.x && Hold.square(player.getZ()) == clash.z) {
					player.sendSystemMessage(Component.translatable("message.mistinn.territory.held", won.faction.title(), clash.other(won).faction.title()));
				}
			}
		} else {
			Territory.pressed(level, clash.x, clash.z, won.faction, 2);
		}
		if (won.faction.kind()) {
			(attack ? clash.forAttack : clash.forDefence).forEach(hunter -> thank(level, won, hunter));
		}
	}

	/** One of the side a hunter fought beside hands them something for it. */
	private static void thank(final ServerLevel level, final Band won, final UUID hunter) {
		if (!(level.getPlayerByUUID(hunter) instanceof ServerPlayer player) || !player.isAlive()) {
			return;
		}
		Mob one = won.people.stream().filter(mob -> mob.isAlive() && mob.distanceTo(player) < THANKED).min(Comparator.comparingDouble(mob -> mob.distanceToSqr(player))).orElse(null);
		if (one == null) {
			return;
		}
		boolean village = won.faction == Faction.VILLAGE;
		List<ItemStack> given = village ? List.of(new ItemStack(Items.EMERALD, 2 + level.getRandom().nextInt(3)), new ItemStack(Items.BREAD, 3))
			: List.of(new ItemStack(MistinnItems.TOURNIQUET), new ItemStack(MistinnItems.SPLINT));
		one.getLookControl().setLookAt(player);
		// near them it is thrown over; from further off it goes straight into their pack
		given.forEach(stack -> {
			if (one.distanceTo(player) < 8.0F) {
				BehaviorUtils.throwItem(one, stack, player.position());
			} else {
				player.getInventory().placeItemBackInInventory(stack, Prediction.SERVER_ONLY);
			}
		});
		player.sendSystemMessage(Component.translatable(village ? "message.mistinn.territory.thanks.village" : "message.mistinn.territory.thanks.station"));
	}
}
