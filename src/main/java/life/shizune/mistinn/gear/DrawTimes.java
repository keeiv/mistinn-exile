package life.shizune.mistinn.gear;

import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.body.FeltWounds;
import life.shizune.mistinn.body.LostLimbs;
import life.shizune.mistinn.gear.Hung.Place;
import life.shizune.mistinn.weapon.Weapons;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;

/**
 * 拔與收要多久: how long it takes to get a thing off the body and hold it true, and to hang it up again, in ticks. What is heavy takes longer than what
 * is light, and what is behind the shoulder longer than what is at the hip; a hurt arm is slow at all of it.
 *
 * @param reach until the hand is at the grip
 * @param out from there until the thing is held as it should be, and can be used
 * @param away from being held until it hangs in its place again
 */
public record DrawTimes(float reach, float out, float away) {
	/** How much longer an arm that is badly hurt takes, and one that is broken or has given out. */
	private static final float HURT = 0.25F;
	private static final float BROKEN = 0.75F;
	/** The other hand steadies a scabbard, or takes half the weight. */
	private static final float NO_HELP = 0.3F;
	/** Hanging it up again goes quicker than getting it out, all but finding the place. */
	private static final float AWAY = 0.7F;
	private static final float FIND = 1.5F;

	/** The times for this hunter and this thing in that place. */
	public static DrawTimes of(final LivingEntity hunter, final ItemStack stack, final Place place) {
		boolean behind = place == Place.BACK || place == Place.BACK_OFF || place == Place.OUTSIDE;
		float out = out(stack);
		float slow = slow(hunter, place == Place.SCABBARD || out >= 8.0F);
		return new DrawTimes((behind ? 3.0F : 2.0F) * slow, out * slow, (out * AWAY + FIND) * slow);
	}

	private static float out(final ItemStack stack) {
		Weapons.Profile profile = Weapons.profile(stack);
		if (profile == null) {
			return stack.getItem() instanceof BowItem ? 4.0F : 5.0F;
		}
		return switch (profile.style()) {
			case FLURRY -> 4.0F;
			case SLASH -> 5.0F;
			case THRUST -> 6.0F;
			case DRAW -> 10.0F;
			default -> 8.0F;
		};
	}

	/** How many times as long the arms of this hunter take, 1 for sound ones. What painkillers hide does not slow them. */
	public static float slow(final LivingEntity hunter, final boolean both) {
		return 1.0F + pain(hunter, hunter.getMainArm()) + (both ? helpless(hunter, hunter.getMainArm().getOpposite()) : 0.0F);
	}

	/** How much an arm's pain adds. */
	public static float pain(final LivingEntity hunter, final HumanoidArm side) {
		int felt = hunter.getAttachedOrElse(FeltWounds.FELT, 0);
		int part = LostLimbs.arm(side).ordinal();
		return (felt >> part + FeltWounds.OUT & 1) != 0 ? BROKEN : (felt >> part & 1) != 0 ? HURT : 0.0F;
	}

	private static float helpless(final LivingEntity hunter, final HumanoidArm side) {
		BodyPart part = LostLimbs.arm(side);
		boolean gone = hunter instanceof Player player && LostLimbs.lost(LostLimbs.mask(player), part);
		return gone || pain(hunter, side) >= BROKEN ? NO_HELP : 0.0F;
	}
}
