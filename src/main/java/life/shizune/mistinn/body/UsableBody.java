package life.shizune.mistinn.body;

import life.shizune.mistinn.medical.TreatmentService;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;

/**
 * 能用的身體: the hunter's body as they can use it now, which is what every move asks: rolling, sliding, swinging hard,
 * breathing, holding a line. A lost limb is not there, whatever dulls the pain; an iron one is worth half a whole one; a bone
 * broken with no splint to hold it is as good as dead. Painkillers hide all the rest: numb, whatever is still on the body
 * works as if whole, and the body pays for it at every roll ({@link TreatmentService#NUMB_STRAIN}). What the body has left,
 * and what there is to treat, is {@link BodyService#get} and {@link WoundService#broken} as ever.
 */
public final class UsableBody {
	private UsableBody() {
	}

	/** Works on both sides: what it reads is synced to the hunter it belongs to. */
	public static Body of(final Player player) {
		Body body = IronLimbs.standing(player);
		int missing = LostLimbs.missing(player);
		int iron = IronLimbs.mask(player);
		boolean numb = TreatmentService.numb(player);
		for (BodyPart part : BodyPart.values()) {
			if (LostLimbs.lost(missing, part)) {
				body = body.with(part, 0.0F);
			} else if (LostLimbs.lost(iron, part)) {
				continue;
			} else if (numb) {
				body = body.with(part, BodyService.max(player));
			} else if (WoundService.broken(player, part)) {
				body = body.with(part, 0.0F);
			}
		}
		return body;
	}

	/** How whole a part is to use, 0 to 1. */
	public static float share(final Player player, final Body usable, final BodyPart part) {
		return Math.min(1.0F, usable.get(part) / BodyService.max(player));
	}

	/** Whether the hunter can put a weapon to use, to strike hard or to guard: the hand that holds it is there, and one arm at least works. */
	public static boolean swings(final Player player) {
		Body body = of(player);
		return !LostLimbs.handLost(player, InteractionHand.MAIN_HAND) && !(body.destroyed(BodyPart.LEFT_ARM) && body.destroyed(BodyPart.RIGHT_ARM));
	}

	/** Whether there is something to feel: a part dead or missing, or a bone with nothing to hold it. Iron feels nothing. */
	public static boolean hurts(final Player player) {
		Body body = BodyService.get(player);
		int iron = IronLimbs.mask(player);
		for (BodyPart part : BodyPart.values()) {
			if (!LostLimbs.lost(iron, part) && (body.destroyed(part) || WoundService.broken(player, part))) {
				return true;
			}
		}
		return false;
	}
}
