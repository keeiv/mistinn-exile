package life.shizune.mistinn.comrade;

import life.shizune.mistinn.stamina.StaminaService;

/** 精力: the same as a hunter's, spent on the same things and got back at the same pace. */
final class ComradeBreath {
	private float left = StaminaService.MAX;
	private int waits;

	float left() {
		return this.left;
	}

	boolean has(final float price) {
		return this.left >= price;
	}

	void spend(final float price) {
		if (price > 0.0F) {
			this.left = Math.max(0.0F, this.left - price);
			this.waits = this.left <= 0.0F ? StaminaService.SPENT_DELAY : StaminaService.REGEN_DELAY;
		}
	}

	void give(final float more) {
		this.left = Math.min(StaminaService.MAX, this.left + more);
	}

	/** One tick of it: running takes of it, and standing gives it back, by as much as the chest still can. */
	void tick(final boolean runs, final float share) {
		if (runs) {
			this.spend(StaminaService.SPRINT);
		} else if (this.waits > 0) {
			this.waits--;
		} else {
			this.give(StaminaService.REGEN * share);
		}
	}
}
