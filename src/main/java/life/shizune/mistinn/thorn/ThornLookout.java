package life.shizune.mistinn.thorn;

import java.util.List;
import life.shizune.mistinn.boss.PlayerAction;
import life.shizune.mistinn.hunt.GreatBeast;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** 旁觀: how it lies off to one side of somebody else's hunt and looks on, and what it lets them see of what it thinks of them. */
final class ThornLookout {
	/** How far from a beast it lies down, and how near a hunter may come to it there. */
	private static final double LOOKS_FROM = 21.0;
	private static final double LETS_NEAR = 9.0;
	/** How near the beast may come to it there and how far it may go, before it looks for another place. */
	private static final double TOO_NEAR = 13.0;
	private static final double TOO_FAR = 34.0;
	/** How long it is before a beast that it has struck is let have its mind on the hunters again. */
	private static final int LETS_BE = 130;
	/** How long nothing has come of what they do before it yawns, and how long after that before it puts its chin down. */
	private static final int DULL = 170;
	private static final int DULLER = 130;
	/** How long it has to have lain there before getting up is worth a stretch. */
	private static final int STIFF = 240;
	/** For how long the place still itches where somebody has cut at it, and how long it is before it does the other things again. */
	private static final int ITCHES = 600;
	private static final int WAGS_AGAIN = 150;
	private static final int TILTS_AGAIN = 260;
	private static final int LICKS_AGAIN = 420;

	private final Thorncrown crown;
	private final ThornMind mind;
	private final ThornLie lie;
	private int yawned = -400;
	private int licked = -LICKS_AGAIN;
	private int rested = -DULL * 4;
	private int wagged = -WAGS_AGAIN;
	private int tilted = -TILTS_AGAIN;
	private int bitten = -ITCHES;
	private boolean left;
	private int lain;
	private @Nullable Vec3 place;
	/** The place it has been round once already. */
	private @Nullable Vec3 trodden;

	ThornLookout(final Thorncrown crown, final ThornMind mind, final ThornLie lie) {
		this.crown = crown;
		this.mind = mind;
		this.lie = lie;
	}

	/** Has it on its feet, if it was lying down. */
	static void up(final Thorncrown crown) {
		if (crown.doing().lies()) {
			crown.perform(ThornMove.NONE);
		}
	}

	/** Lies where it can see, and moves over if it is not let; {@code soon} once there is not much left of the beast. */
	void tick(final GreatBeast prey, final List<ThornQuarry> hunters, final int told, final int lent, final boolean soon) {
		int now = this.crown.tickCount;
		Vec3 feet = this.crown.position();
		boolean crowded = hunters.stream().anyMatch(each -> ThornQuarry.nearest(this.crown, each.who.position()).distanceTo(each.who.position()) < LETS_NEAR);
		if (this.crown.doing() == ThornMove.SETTLES) {
			if (!crowded) {
				// it goes the whole way round, whatever there is to see meanwhile
				return;
			}
			this.crown.perform(ThornMove.NONE);
		}
		ThornMove doing = this.crown.doing();
		double away = this.place == null ? 0.0 : prey.position().distanceTo(this.place);
		if (this.place == null || now % 20 == 0 && (away < TOO_NEAR || away > TOO_FAR || crowded)) {
			this.place = this.looksFrom(prey, hunters);
		}
		if (prey.getTarget() == this.crown && now - lent > LETS_BE) {
			// it has slipped away from it, and leaves them to each other
			prey.setTarget(ThornButcher.nearest(prey, hunters));
		}
		double off = this.place.subtract(feet).horizontalDistance();
		float toward = ThornWill.toward(this.crown, prey.position());
		if (off > (doing.lies() ? 6.0 : 3.0)) {
			if (doing.lies() && !crowded && now - this.lain > STIFF) {
				this.crown.perform(ThornMove.STRETCH);
				return;
			}
			up(this.crown);
			this.crown.lookAt(prey);
			this.mind.steps().makes(this.place, (float) Math.clamp(off * 0.7, 3.0, 8.0), false);
			return;
		}
		if (Math.abs(toward) > (doing.lies() ? 62.0F : 14.0F)) {
			up(this.crown);
			this.crown.walks(0.0F, this.crown.getYRot() + toward, false);
			return;
		}
		this.crown.walks(0.0F, this.crown.getYRot(), false);
		this.stares(prey, hunters);
		if (doing == ThornMove.NONE && this.crown.waters().drips(true)) {
			// nothing lies down wet
			this.crown.perform(ThornMove.DRIES);
		} else if (doing == ThornMove.NONE) {
			this.crown.perform(this.place.equals(this.trodden) ? ThornMove.WATCH : ThornMove.SETTLES);
			this.trodden = this.place;
			this.lain = now;
		} else if (soon && doing != ThornMove.WAG && now - this.wagged > WAGS_AGAIN) {
			// whatever it was at, dinner is what it looks up for
			this.wagged = now;
			this.crown.perform(ThornMove.WAG);
		} else if (doing == ThornMove.WATCH && this.crown.moment() > 2.0F) {
			this.passes(hunters, now, now - told);
		}
	}

	/** Something to do while it waits, if how things stand puts it in mind of anything. */
	private void passes(final List<ThornQuarry> hunters, final int now, final int dull) {
		if (now - this.bitten < ITCHES) {
			this.bitten = now - ITCHES;
			this.crown.perform(ThornMove.SCRATCH_LEFT.side(this.left));
		} else if (now - this.tilted > TILTS_AGAIN && hunters.stream().anyMatch(each -> each.does(PlayerAction.TREAT))) {
			// they are wrapping themselves up, and there is a beast right there
			this.tilted = now;
			this.crown.perform(ThornMove.TILT);
		} else if (dull > DULL && now - this.yawned > DULL * 3) {
			this.yawned = now;
			this.crown.perform(ThornMove.YAWN);
		} else if (now - this.licked > LICKS_AGAIN && hunters.stream().anyMatch(each -> each.health() < 0.5F)) {
			// it has seen how that is going to end
			this.licked = now;
			this.crown.perform(ThornMove.LICK);
		} else if (dull > DULL && now - this.yawned > DULLER && now - this.rested > DULL * 3) {
			this.rested = now;
			this.crown.perform(ThornMove.CHIN);
		}
	}

	/** It watches the beast; but a hunter who has gone off to be healed it watches more. */
	private void stares(final GreatBeast prey, final List<ThornQuarry> hunters) {
		LivingEntity at = prey;
		for (ThornQuarry each : hunters) {
			if (each.does(PlayerAction.TREAT)) {
				at = each.who;
			}
		}
		this.crown.lookAt(at);
	}

	/** Out of the way of whoever has struck it, with no more trouble than that takes. */
	void shies() {
		this.place = null;
		ThornQuarry foe = this.mind.foe();
		float from = foe == null ? 0.0F : ThornWill.toward(this.crown, foe.who.position());
		this.bitten = this.crown.tickCount;
		this.left = from < 0.0F;
		ThornMove way = Math.abs(from) < 50.0F ? ThornMove.BACKSTEP : from < 0.0F ? ThornMove.SIDESTEP_RIGHT : ThornMove.SIDESTEP_LEFT;
		double aside = way == ThornMove.SIDESTEP_LEFT ? 6.8 : way == ThornMove.SIDESTEP_RIGHT ? -6.8 : 0.0;
		if (this.lie.lands(ThornSight.world(this.crown.position(), this.crown.getYRot(), aside, way == ThornMove.BACKSTEP ? -9.0 : 0.0))) {
			this.crown.perform(way);
			this.crown.goes(1.0F, 1.0F);
		}
	}

	/** The best place about the beast to lie and look: away from the hunters, high up, and not far to go. */
	private Vec3 looksFrom(final GreatBeast prey, final List<ThornQuarry> hunters) {
		Vec3 middle = prey.position();
		Vec3 best = this.crown.position();
		double most = -Double.MAX_VALUE;
		for (int i = 0; i < 16; i++) {
			Vec3 at = middle.add(Vec3.directionFromRotation(0.0F, i * 22.5F).scale(LOOKS_FROM + prey.getBbWidth() * 0.5));
			float top = this.lie.top(at.x, at.z, middle.y);
			if (Float.isNaN(top) || !this.lie.lands(at.with(Direction.Axis.Y, top))) {
				continue;
			}
			Vec3 there = at.with(Direction.Axis.Y, top);
			double alone = 24.0;
			for (ThornQuarry each : hunters) {
				alone = Math.min(alone, each.who.position().distanceTo(there));
			}
			double worth = alone + (top - middle.y) * 0.9 - there.distanceTo(this.crown.position()) * 0.35;
			if (worth > most) {
				most = worth;
				best = there;
			}
		}
		return best;
	}
}
