package life.shizune.mistinn.reactor;

import java.util.List;
import life.shizune.mistinn.udasru.UdasruPlaces;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * Whether a reactor may be lit, as the old pocket worlds asked it: the frame must be right, the tower must have room
 * between the world's floor and its sky, the one who lights it must stand by it and level with it, and every hunter
 * near must be close enough to be inside the hall when it closes. Besides those: not in the nether, which is already
 * there; not in creative, where the old reactor too said all it would say and did nothing; and never by a place where
 * people live. Lighting takes two taps a few seconds apart, the first saying what is about to happen.
 */
public final class NetherReactor {
	/** The one who lights it stands within this far of the core. */
	public static final double REACH = 5.0;
	/** Any hunter nearer than {@link #AROUND} must be within {@link #CLOSE}, or the hall would close on them outside it. */
	public static final double CLOSE = 12.0;
	public static final double AROUND = 64.0;
	/** The second tap must come within this many ticks of the first. */
	public static final int CONFIRM = 100;

	private NetherReactor() {
	}

	/** Why this reactor may not be lit by this hunter now, as a message key's last part, or null if it may. */
	public static @Nullable String refusal(final ServerLevel level, final BlockPos core, final ServerPlayer player) {
		if (level.dimension() == Level.NETHER) {
			return "nether";
		}
		if (!ReactorPattern.holds(level, core)) {
			return "pattern";
		}
		if (core.getY() + ReactorSpire.FLOOR <= level.getMinY()) {
			return "higher";
		}
		if (core.getY() + ReactorSpire.TOP >= level.getMaxY()) {
			return "lower";
		}
		double flat = Math.hypot(player.getX() - (core.getX() + 0.5), player.getZ() - (core.getZ() + 0.5));
		int feet = player.getBlockY();
		if (flat > REACH || feet < core.getY() - 1 || feet > core.getY()) {
			return "level";
		}
		for (ServerPlayer other : level.players()) {
			if (other.isSpectator()) {
				continue;
			}
			double d = Math.sqrt(other.distanceToSqr(core.getX() + 0.5, core.getY(), core.getZ() + 0.5));
			if (d < AROUND && d > CLOSE) {
				return "players";
			}
		}
		if (settled(level, core)) {
			return "settled";
		}
		return null;
	}

	/** Whether this spot is in Udasru close by a town, the capital, the inn, a bell or a tower, where no reactor may burn. */
	public static boolean settled(final ServerLevel level, final BlockPos at) {
		if (level.dimension() != Level.OVERWORLD || !level.getBiome(at).unwrapKey().map(key -> key.identifier().getPath().startsWith("udasru"))
			.orElse(false)) {
			return false;
		}
		if (near(at, UdasruPlaces.CAPITAL, UdasruPlaces.CAPITAL_RADIUS + 40) || near(at, UdasruPlaces.MIST_INN, 160)) {
			return true;
		}
		for (BlockPos town : List.of(UdasruPlaces.SALT_TOWN, UdasruPlaces.BELL_PORT, UdasruPlaces.WOODS_VILLAGE, UdasruPlaces.FROST_GATE,
			UdasruPlaces.FORGE_TOWN)) {
			if (near(at, town, 100)) {
				return true;
			}
		}
		for (UdasruPlaces.GreatBell bell : UdasruPlaces.GreatBell.values()) {
			if (Math.hypot(at.getX() - bell.x, at.getZ() - bell.z) < 80) {
				return true;
			}
		}
		for (UdasruPlaces.Tower tower : UdasruPlaces.Tower.values()) {
			if (Math.hypot(at.getX() - tower.x, at.getZ() - tower.z) < 50) {
				return true;
			}
		}
		return false;
	}

	private static boolean near(final BlockPos at, final BlockPos place, final double distance) {
		return Math.hypot(at.getX() - place.getX(), at.getZ() - place.getZ()) < distance;
	}

	/** Says a reactor message to one hunter. */
	public static void tell(final ServerPlayer player, final String key, final ChatFormatting colour) {
		player.sendSystemMessage(Component.translatable("message.mistinn.reactor." + key).withStyle(colour));
	}

	/** Says a reactor message to these hunters. */
	public static void tell(final List<ServerPlayer> players, final String key, final ChatFormatting colour) {
		for (ServerPlayer player : players) {
			tell(player, key, colour);
		}
	}
}
