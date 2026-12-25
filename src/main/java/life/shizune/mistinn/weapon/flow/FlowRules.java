package life.shizune.mistinn.weapon.flow;

import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.body.LostLimbs;
import life.shizune.mistinn.body.UsableBody;
import life.shizune.mistinn.enemy.ExecutionService;
import life.shizune.mistinn.path.Floored;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/**
 * 搓招的規矩: which move follows which, and from when. The hunter's own game asks this before it plays a move and the server
 * asks it again before it counts, so neither shows what the other would not.
 */
public final class FlowRules {
	/** What a blow read needs in the scabbard. */
	public static final float READS = FlowMove.FORESIGHT.spirit;
	/** Ticks between two steps out of a blow's way, sheathing or reading. */
	public static final int REST = 24;
	/** When each kind of move may cut a plain swing short. */
	private static final int LIGHT_READ = 4;
	private static final int LIGHT_STEP = 6;
	private static final int LIGHT_SPIRIT = 8;

	private FlowRules() {
	}

	/** Whether this is a long sword's hunter, for whom these keys mean moves. */
	public static boolean wields(final Player hunter) {
		return WeaponStyle.of(hunter.getMainHandItem()) == WeaponStyle.DRAW;
	}

	/** Whether the hunter has a long sword in hand and no scabbard to it: there is no spirit in it, and none of what comes out of one. */
	public static boolean bare(final Player hunter) {
		return wields(hunter) && Scabbards.metal(hunter) == null;
	}

	/** The spirit cut the use key gives out of {@code now}, with what has come of it. */
	public static FlowMove slash(final @Nullable Flow now) {
		if (now == null) {
			return FlowMove.SPIRIT_1;
		}
		return switch (now.move) {
			case SPIRIT_1 -> FlowMove.SPIRIT_2;
			case SPIRIT_2 -> FlowMove.SPIRIT_3;
			case SPIRIT_3 -> FlowMove.WHIRL;
			case FADE -> now.hit ? FlowMove.SPIRIT_2 : FlowMove.SPIRIT_1;
			case FORESIGHT -> now.answered() ? FlowMove.WHIRL : FlowMove.SPIRIT_1;
			case IAI_SPIRIT -> now.met >= 0L ? FlowMove.SPIRIT_3 : FlowMove.SPIRIT_1;
			case SHEATHE, BACKSTEP -> FlowMove.IAI_SPIRIT;
			default -> FlowMove.SPIRIT_1;
		};
	}

	/** The tick of {@code from} at which {@code to} may take over, or -1 where it never does: that waits for the end. */
	public static int opens(final Flow from, final FlowMove to) {
		boolean light = from.move == FlowMove.LIGHT;
		int next = from.move.beat.next();
		int struck = from.move.beat.land() + 1;
		return switch (to) {
			case LIGHT -> light ? 0 : from.move.sheathes() ? -1 : next;
			case SPIRIT_1, SPIRIT_2, SPIRIT_3, WHIRL -> from.move.sheathes() || slash(from) != to ? -1 : light ? LIGHT_SPIRIT : next;
			case FALTER -> from.move.sheathes() ? -1 : light ? LIGHT_SPIRIT : next;
			case FADE, THRUST -> from.move.sheathes() ? -1 : light ? LIGHT_STEP : next;
			case SHEATHE -> from.move.sheathes() ? -1 : light ? LIGHT_STEP : next;
			case FORESIGHT, BACKSTEP -> switch (from.move) {
				case LIGHT -> LIGHT_READ;
				case SPIRIT_1, SPIRIT_2, SPIRIT_3, FADE -> struck;
				case SHEATHE, BACKSTEP -> -1;
				default -> next;
			};
			case IAI, IAI_SPIRIT, SILK_FALL -> from.move.sheathes() ? next : -1;
			case FALL -> from.move == FlowMove.THRUST && from.hit ? struck : -1;
		};
	}

	/** Whether {@code to} may begin now, a clock {@code slack} ticks out allowed for; with nothing under way only what a hunter can begin from standing. */
	public static boolean may(final @Nullable Flow from, final FlowMove to, final long now, final int slack) {
		if (from != null && from.age(now) < from.move.lasts() + slack) {
			int opens = opens(from, to);
			if (opens >= 0 && from.age(now) + slack >= opens) {
				return true;
			}
		}
		// the end of one move and the first tick of standing are the same to a clock that is out
		boolean over = from == null || from.age(now) + slack >= from.move.lasts();
		return over && (to == FlowMove.LIGHT || to == FlowMove.SPIRIT_1 || to == FlowMove.FALTER || to == FlowMove.BACKSTEP || to == FlowMove.FADE);
	}

	/** Whether it may ever follow what is under way, so that a key pressed early for it is worth keeping. */
	public static boolean follows(final @Nullable Flow from, final FlowMove to) {
		return from == null || opens(from, to) >= 0 || !from.move.sheathes();
	}

	/** What comes of the move this hunter asks for: a bare blade falters where there would be a spirit cut, and cuts going away where the hunter would step. */
	public static FlowMove settle(final Player hunter, final FlowMove asked) {
		if (!bare(hunter)) {
			return settle(asked, Spirit.of(hunter));
		}
		return switch (asked) {
			case SPIRIT_1, SPIRIT_2, SPIRIT_3, WHIRL -> FlowMove.FALTER;
			case FORESIGHT, BACKSTEP, THRUST -> FlowMove.FADE;
			default -> asked;
		};
	}

	/** A spirit cut with too little spirit behind it falters, and with none to read a blow by the hunter only steps back from it. */
	public static FlowMove settle(final FlowMove asked, final Spirit spirit) {
		if (asked == FlowMove.FORESIGHT && spirit.gauge() < READS) {
			return FlowMove.BACKSTEP;
		}
		boolean paid = asked == FlowMove.SPIRIT_1 || asked == FlowMove.SPIRIT_2 || asked == FlowMove.SPIRIT_3 || asked == FlowMove.WHIRL;
		return paid && spirit.gauge() < asked.spirit ? FlowMove.FALTER : asked;
	}

	/** Whether the hunter's body and what it stands in allow the move at all. */
	public static boolean able(final Player hunter, final FlowMove move) {
		if (!wields(hunter) || !move.bare() && bare(hunter) || hunter.isSpectator() || hunter.isDeadOrDying() || hunter.isPassenger() || hunter.isFallFlying() || hunter.isSwimming()
			|| Floored.bound(hunter) || ExecutionService.gripped(hunter) || !UsableBody.swings(hunter)) {
			return false;
		}
		return switch (move) {
			case LIGHT, SPIRIT_1, SPIRIT_2, SPIRIT_3, WHIRL, FALTER -> true;
			case FALL -> !hunter.isInWater() && bothArms(hunter);
			case SHEATHE, IAI, IAI_SPIRIT, THRUST, SILK_FALL -> !hunter.isInWater() && hunter.onGround() && bothArms(hunter);
			case FADE, FORESIGHT, BACKSTEP -> hunter.onGround();
		};
	}

	/** Whether there is a hand for the scabbard as well as one for the hilt. */
	public static boolean bothArms(final Player hunter) {
		return LostLimbs.arms(hunter) == 0 && !UsableBody.of(hunter).destroyed(BodyPart.LEFT_ARM) && !UsableBody.of(hunter).destroyed(BodyPart.RIGHT_ARM);
	}
}
