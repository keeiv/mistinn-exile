package life.shizune.mistinn.path;

import life.shizune.mistinn.boss.PlayerAction;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * When {@link RustApostle} takes a gap the other has left: across the ground while a flash has them blind, out of the
 * smoke once they are read again, or in under a weapon that is out with the quick blow already in hand. Whether the
 * ground there will carry them is {@link ApostleApproach}'s to say; how they walk while they wait, {@link ApostleFeet}'s.
 */
final class ApostleGaps {
	/** How fast they go across the ground while the other is blind, as the walk is told it. */
	private static final double FLASH_PACE = 1.65;

	private final RustApostle self;
	private final ApostleApproach approach;
	private final ApostleFeet feet;

	ApostleGaps(final RustApostle self, final ApostleApproach approach, final ApostleFeet feet) {
		this.self = self;
		this.approach = approach;
		this.feet = feet;
	}

	/** Fills the gap on foot while the flash lasts, then cuts with the weapon already in hand. */
	@Nullable ApostleMove afterFlash(final ServerPlayer target, final ApostleChoice.Situation s, final Vec3 gap, final double closing) {
		double distance = gap.horizontalDistance();
		if (Math.abs(gap.y) <= 1.2 && s.action() != PlayerAction.ROLL && this.approach.feet(gap, Math.clamp(distance - 1.0, 0.5, 2.5))) {
			ApostleMove quick = this.inHand(distance);
			if (quick != null && this.self.eyes.flashLeft() > ApostleChoice.first(quick)) {
				return quick;
			}
			if (distance <= 12.0 && this.self.eyes.flashLeft() > 9.0 + Math.max(0.0, distance - 2.6) / 0.25) {
				this.self.getNavigation().moveTo(target, FLASH_PACE);
				return null;
			}
		}
		this.watchFromHere(target, s, gap);
		return null;
	}

	/** Keep reading the opening, staying on this footing if the way ahead has no safe step. */
	void watchFromHere(final ServerPlayer target, final ApostleChoice.Situation s, final Vec3 gap) {
		if (this.approach.feet(gap, 1.0)) {
			this.feet.walk(target, s);
		} else {
			this.self.getNavigation().stop();
			this.self.getMoveControl().strafe(0.0F, 0.0F);
		}
	}

	/** After a fresh read, take a gap only if the other is open or the strike is quick enough to beat their answer. */
	@Nullable ApostleMove afterSmoke(final ApostleChoice.Situation s, final Vec3 gap, final double closing) {
		if (!safeOpening(s)) {
			return null;
		}
		double distance = gap.horizontalDistance();
		boolean exposed = !s.facing() || s.open() || s.action() == PlayerAction.TREAT || s.stamina() < ApostleChoice.WINDED;
		if (exposed && distance >= 2.8 && distance <= 4.4 && Math.abs(gap.y) <= 0.75 && this.approach.feet(gap, 2.8)) {
			return ApostleMove.BARGE;
		}
		if (distance >= 4.5 && this.willing(ApostleMove.SPEAR_LUNGE, gap, closing)) {
			if (exposed || distance > s.reach() + 2.0 && this.self.held() == WeaponStyle.THRUST) {
				return ApostleMove.SPEAR_LUNGE;
			}
		}
		if (exposed && distance >= 6.0 && this.willing(ApostleMove.LEAP_CLEAVE, gap, closing)) {
			return ApostleMove.LEAP_CLEAVE;
		}
		return exposed && Math.abs(gap.y) <= 1.2 && this.approach.feet(gap, 0.5) ? this.inHand(distance) : null;
	}

	static boolean safeOpening(final ApostleChoice.Situation s) {
		return !s.ready() && ApostleChoice.threat(s) < ApostleChoice.ALARM && s.action() != PlayerAction.ROLL;
	}

	/** Takes the time to get a different weapon out into account before starting its wind-up. */
	boolean willing(final ApostleMove move, final Vec3 gap, final double closing) {
		int delay = move.lock + (this.self.held() == move.style ? 0 : ApostleMove.SWAP.length);
		return this.approach.willing(move, gap, closing, delay);
	}

	/**
	 * Gone in under a weapon that is out: the quick blow that needs no change of arms and reaches from here, or null
	 * while there is still ground to cover. The long sword's cut away or its two on one line, the blade's own cross, the short blades' dance, or the butt of whatever
	 * is in hand.
	 */
	@Nullable ApostleMove inHand(final double distance) {
		WeaponStyle held = this.self.held();
		if (held == WeaponStyle.DRAW && distance <= 3.8) {
			return distance <= 2.2 ? ApostleMove.FADE_CUT : ApostleMove.SWALLOW_CUT;
		}
		if (held == WeaponStyle.SLASH && distance <= 3.8) {
			return ApostleMove.CROSS_CUT;
		}
		if (held == WeaponStyle.FLURRY && distance <= 3.4) {
			return ApostleMove.DAGGER_DANCE;
		}
		return distance <= ApostleChoice.INSIDE ? ApostleMove.HILT_CHECK : null;
	}
}
