package life.shizune.mistinn.faction;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;

/** Fights for a square: two bands marching on one place before a hunter, and what comes of it. */
public final class Clashes {
	/** Ticks before a fight for a square is called off. */
	private static final int LONGEST = 2400;

	/** Two bands sent to one place for a square. */
	record Clash(int x, int z, Band attack, Band defence, long began) {
	}

	private static final List<Clash> CLASHES = new ArrayList<>();

	private Clashes() {
	}

	static void forget() {
		CLASHES.clear();
	}

	/** Each second: whether any of them is over. */
	static void tick(final ServerLevel level) {
		for (Clash clash : List.copyOf(CLASHES)) {
			judge(level, clash);
		}
	}

	/** An attack on {@code hold}, if a hunter is on it to see: two bands sent to one place. False when nobody is, or there is no room. */
	static boolean clash(final ServerLevel level, final Faction attack, final Hold hold) {
		for (ServerPlayer player : level.players()) {
			if (!player.isSpectator() && Hold.square(player.getX()) == hold.x() && Hold.square(player.getZ()) == hold.z()) {
				return Bands.may(level) && CLASHES.isEmpty() && clash(level, attack, hold, player);
			}
		}
		return false;
	}

	/** The same, before this hunter. */
	public static boolean clash(final ServerLevel level, final Faction attack, final Hold hold, final ServerPlayer witness) {
		BlockPos middle = BandGround.spot(level, witness, 24.0, 34.0, hold, attack);
		Faction defence = hold.owner().orElseThrow();
		if (middle == null || BandGround.keepsOff(level, middle, defence)) {
			return false;
		}
		// across the hunter's view of it, not over their head
		double dx = middle.getX() - witness.getX();
		double dz = middle.getZ() - witness.getZ();
		double out = Math.max(1.0, Math.hypot(dx, dz));
		BlockPos one = BandGround.ground(level, Mth.floor(middle.getX() - dz / out * 18.0), Mth.floor(middle.getZ() + dx / out * 18.0));
		BlockPos other = BandGround.ground(level, Mth.floor(middle.getX() + dz / out * 18.0), Mth.floor(middle.getZ() - dx / out * 18.0));
		if (one == null || other == null || BandGround.keepsOff(level, one, attack) || BandGround.keepsOff(level, other, defence)) {
			return false;
		}
		Band first = Bands.raised(level, attack, one, middle, 4);
		Band second = Bands.raised(level, defence, other, middle, hold.strength() >= 4 ? 4 : 3);
		Bands.heard(level, first, one);
		Bands.heard(level, second, other);
		Clash clash = new Clash(hold.x(), hold.z(), first, second, level.getGameTime());
		first.clash = clash;
		second.clash = clash;
		CLASHES.add(clash);
		for (ServerPlayer player : level.players()) {
			if (player.blockPosition().closerThan(middle, 96.0)) {
				player.sendSystemMessage(Component.translatable("message.mistinn.territory.clash", attack.title(), defence.title()));
			}
		}
		return true;
	}

	/** Whether a fight for a square is over, and what came of it. */
	private static void judge(final ServerLevel level, final Clash clash) {
		boolean attack = !clash.attack.people.isEmpty();
		boolean defence = !clash.defence.people.isEmpty();
		if (attack && defence && level.getGameTime() - clash.began < LONGEST) {
			return;
		}
		CLASHES.remove(clash);
		clash.attack.clash = null;
		clash.defence.clash = null;
		if (attack && !defence) {
			Territory.pressed(level, clash.x, clash.z, clash.attack.faction, 2);
		} else if (defence && !attack) {
			Hold hold = Territory.all(level).get(Hold.key(clash.x, clash.z));
			if (hold != null && hold.heldBy(clash.defence.faction)) {
				Territory.set(level, hold.firmer(1));
			}
			for (ServerPlayer player : level.players()) {
				if (Hold.square(player.getX()) == clash.x && Hold.square(player.getZ()) == clash.z) {
					player.sendSystemMessage(Component.translatable("message.mistinn.territory.held", clash.defence.faction.title(), clash.attack.faction.title()));
				}
			}
		}
	}
}
