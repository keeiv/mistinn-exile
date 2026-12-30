package life.shizune.mistinn.dragon;

import life.shizune.mistinn.living.Body;
import life.shizune.mistinn.living.Channel;
import life.shizune.mistinn.living.Clip;
import org.jspecify.annotations.Nullable;

/** Everything the white dragon may be doing, by the number it is told by. A new one goes at the end. */
public enum DragonMove {
	NONE(null),
	BITES(DragonGround.BITES), SIDE_BITE_LEFT(DragonGround.SIDE_BITE_LEFT), SIDE_BITE_RIGHT(DragonGround.SIDE_BITE_RIGHT),
	CLAW_LEFT(DragonGround.CLAW_LEFT), CLAW_RIGHT(DragonGround.CLAW_RIGHT), STAMP_LEFT(DragonGround.STAMP_LEFT), STAMP_RIGHT(DragonGround.STAMP_RIGHT),
	TOSS(DragonGround.TOSS), KICK_LEFT(DragonGround.KICK_LEFT), KICK_RIGHT(DragonGround.KICK_RIGHT),
	LOOK_BACK_LEFT(DragonGround.LOOK_BACK_LEFT), LOOK_BACK_RIGHT(DragonGround.LOOK_BACK_RIGHT), BELLY(DragonGround.BELLY),
	CHARGE(DragonGreat.CHARGE), TAIL_ROUND_LEFT(DragonGreat.TAIL_ROUND_LEFT), TAIL_ROUND_RIGHT(DragonGreat.TAIL_ROUND_RIGHT), TAIL_DOWN(DragonGreat.TAIL_DOWN),
	WING_DRAG_LEFT(DragonGreat.WING_DRAG_LEFT), WING_DRAG_RIGHT(DragonGreat.WING_DRAG_RIGHT), BREATH_LINE(DragonGreat.BREATH_LINE), REAR_FALL(DragonGreat.REAR_FALL),
	SIDESTEP_LEFT(DragonGreat.SIDESTEP_LEFT), SIDESTEP_RIGHT(DragonGreat.SIDESTEP_RIGHT), BACKSTEP(DragonGreat.BACKSTEP), LEAP_BACK(DragonGreat.LEAP_BACK),
	SHAKE(DragonGreat.SHAKE),
	BOW(DragonRites.BOW), BOW_CLAWS(DragonRites.BOW_CLAWS), LIGHT_LEFT(DragonRites.LIGHT_LEFT), LIGHT_RIGHT(DragonRites.LIGHT_RIGHT), GATE(DragonRites.GATE),
	ROAR(DragonRites.ROAR), CRY(DragonRites.CRY),
	TAKE_LAMP(DragonRites.TAKE_LAMP), SLING_LEFT(DragonRites.SLING_LEFT), SLING_RIGHT(DragonRites.SLING_RIGHT), DRAW_IN(DragonRites.DRAW_IN),
	BLOW_OUT(DragonRites.BLOW_OUT), SEND_LEFT(DragonRites.SEND_LEFT), SEND_RIGHT(DragonRites.SEND_RIGHT),
	TAKE_OFF(DragonWings.TAKE_OFF), SWOOP(DragonWings.SWOOP), HANG_BEAT(DragonWings.HANG_BEAT), DROP(DragonWings.DROP), LAND(DragonWings.LAND),
	AIR_SEND(DragonWings.AIR_SEND), SHOT_LEFT(DragonWings.SHOT_LEFT), SHOT_RIGHT(DragonWings.SHOT_RIGHT),
	FLINCH_HEAD(DragonFeels.FLINCH_HEAD), FLINCH_LEFT(DragonFeels.FLINCH_LEFT), FLINCH_RIGHT(DragonFeels.FLINCH_RIGHT), FLINCH_BACK(DragonFeels.FLINCH_BACK),
	STAGGER(DragonFeels.STAGGER), HORN_LEFT(DragonFeels.HORN_LEFT), HORN_RIGHT(DragonFeels.HORN_RIGHT), WING_LEFT(DragonFeels.WING_LEFT),
	WING_RIGHT(DragonFeels.WING_RIGHT), CHEST(DragonFeels.CHEST), TAIL(DragonFeels.TAIL), LEG_LEFT(DragonFeels.LEG_LEFT), LEG_RIGHT(DragonFeels.LEG_RIGHT),
	FALL_LEFT(DragonFeels.FALL_LEFT), FALL_RIGHT(DragonFeels.FALL_RIGHT), DOWN_LEFT(DragonFeels.DOWN_LEFT), DOWN_RIGHT(DragonFeels.DOWN_RIGHT),
	UP_LEFT(DragonFeels.UP_LEFT), UP_RIGHT(DragonFeels.UP_RIGHT), EMPTY(DragonFeels.EMPTY), GUTTER(DragonFeels.GUTTER), WALL(DragonFeels.WALL),
	SLIP_LEFT(DragonFeels.SLIP_LEFT), SLIP_RIGHT(DragonFeels.SLIP_RIGHT),
	LOOK_LEFT(DragonEase.LOOK_LEFT), LOOK_RIGHT(DragonEase.LOOK_RIGHT), SNIFF(DragonEase.SNIFF), TILT_LEFT(DragonEase.TILT_LEFT), TILT_RIGHT(DragonEase.TILT_RIGHT),
	COUNT(DragonEase.COUNT), SHELTER_LEFT(DragonEase.SHELTER_LEFT), SHELTER_RIGHT(DragonEase.SHELTER_RIGHT), WAVER_LEFT(DragonEase.WAVER_LEFT),
	WAVER_RIGHT(DragonEase.WAVER_RIGHT), SNORT(DragonEase.SNORT), GROWL(DragonEase.GROWL), SETTLE(DragonEase.SETTLE), PAW_LEFT(DragonEase.PAW_LEFT),
	PAW_RIGHT(DragonEase.PAW_RIGHT), SWALLOW(DragonEase.SWALLOW),
	LAIN(DragonShown.LAIN), TAIL_AWAY(DragonShown.TAIL_AWAY), WAKES(DragonShown.WAKES), LOOMS(DragonShown.LOOMS), KINDLES(DragonShown.KINDLES), PEERS(DragonShown.PEERS),
	DIES(DragonShown.DIES), STILL_LEFT(DragonShown.STILL_LEFT), STILL_RIGHT(DragonShown.STILL_RIGHT), COILED(DragonShown.COILED);

	private static final DragonMove[] ALL = values();
	public final @Nullable Clip clip;

	DragonMove(final @Nullable Clip clip) {
		this.clip = clip;
	}

	public static DragonMove of(final int number) {
		return number >= 0 && number < ALL.length ? ALL[number] : NONE;
	}

	/** How long it takes, in ticks. */
	public int ticks() {
		return this.clip == null ? 0 : Math.round(this.clip.length * 20.0F);
	}

	/** The same thing done to the other side; itself if it has no sides. */
	public DragonMove other() {
		String name = this.name();
		return name.endsWith("_LEFT") ? valueOf(name.substring(0, name.length() - 4) + "RIGHT") : name.endsWith("_RIGHT") ? valueOf(name.substring(0, name.length() - 5) + "LEFT") : this;
	}

	/** This, or the same to the other side, whichever is done to its left ({@code left}) or its right. */
	public DragonMove side(final boolean left) {
		return this.name().endsWith("_LEFT") == left ? this : this.other();
	}

	/** Whether it is done to it rather than by it: struck, down, getting up again. */
	public boolean suffered() {
		return this.ordinal() >= SHOT_LEFT.ordinal() && this.ordinal() <= SLIP_RIGHT.ordinal();
	}

	/** Whether it is only looking about, or passing the time: nothing is lost if it leaves off. */
	public boolean idle() {
		return this == NONE || this.ordinal() >= LOOK_LEFT.ordinal() && this.ordinal() <= SWALLOW.ordinal();
	}

	/** Whether it is only for a scene, or for its end: nothing it would ever do of itself in a fight. */
	public boolean staged() {
		return this.ordinal() >= LAIN.ordinal();
	}

	/** Keeps the head low through the last fall, until it comes to rest. */
	void carryHead(final Body now, final boolean alive) {
		float low = alive || this == DIES || this == STAGGER ? 1.0F : 0.0F;
		now.bearing[Channel.HEAD_Y.ordinal()] = DragonReach.LOW * low;
		now.bearing[Channel.HEAD_Z.ordinal()] = DragonReach.FORWARD * low;
	}

	/** Whether any part of this move has to meet a hunter where it is seen to land. */
	public boolean strikes() {
		return !DragonStrikes.swings(this).isEmpty() || !DragonStrikes.falls(this).isEmpty();
	}

	/** Whether it lies on its side. */
	public boolean down() {
		return this == FALL_LEFT || this == FALL_RIGHT || this == DOWN_LEFT || this == DOWN_RIGHT || this == EMPTY || this == DIES || this == STILL_LEFT || this == STILL_RIGHT;
	}
}
