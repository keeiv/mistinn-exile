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
	/** How long nothing has come of what they do before it yawns. */
	private static final int DULL = 170;

	private final Thorncrown crown;
	private final ThornMind mind;
	private final ThornLie lie;
	private int yawned = -400;
	private int licked = -400;
	private @Nullable Vec3 place;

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

	/** Lies where it can see, and moves over if it is not let. */
	void tick(final GreatBeast prey, final List<ThornQuarry> hunters, final int told, final int lent) {
		int now = this.crown.tickCount;
		ThornMove doing = this.crown.doing();
		Vec3 feet = this.crown.position();
		boolean crowded = hunters.stream().anyMatch(each -> ThornQuarry.nearest(this.crown, each.who.position()).distanceTo(each.who.position()) < LETS_NEAR);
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
		if (doing == ThornMove.NONE) {
			this.crown.perform(ThornMove.WATCH);
		} else if (doing == ThornMove.WATCH && this.crown.moment() > 2.0F) {
			if (now - told > DULL && now - this.yawned > DULL * 2) {
				this.yawned = now;
				this.crown.perform(ThornMove.YAWN);
			} else if (now - this.licked > 260 && hunters.stream().anyMatch(each -> each.health() < 0.5F)) {
				// it has seen how that is going to end
				this.licked = now;
				this.crown.perform(ThornMove.LICK);
			}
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
