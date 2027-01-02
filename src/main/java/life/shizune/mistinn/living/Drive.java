package life.shizune.mistinn.living;

/**
 * The going of a heavy creature: what it wants is one thing, and what its feet can give it is another. It gathers way
 * slowly, sheds it nearly as slowly, comes round in a curve no tighter than its pace allows, and overshoots.
 */
public final class Drive {
	private final Build build;
	/** How fast it is going ahead, in metres a second, and how fast it is coming round, in degrees a second. */
	public float speed;
	public float turning;
	/** How well its feet hold: 1 on firm ground, less on wet mud. */
	public float grip = 1.0F;
	/** How much quicker it comes round than on its feet: more than 1 on the wing, where there is nothing under it to turn upon. */
	public float nimble = 1.0F;
	/** Whether it is driven through the air by what it blows behind it: it loses no way by coming round, and comes round as hard as it can until it is all but there. */
	public boolean blown;

	public Drive(final Build build) {
		this.build = build;
	}

	/**
	 * Moves it on toward a pace and a facing, {@code off} being how many degrees it has still to come round. In {@code haste}
	 * it sheds way as hard as it can.
	 */
	public void step(final float want, final float off, final boolean haste, final float time) {
		float most = Math.min(want, this.build.most());
		// it does not walk hard away from where it is not yet facing
		most *= this.blown ? 1.0F : Math.clamp(1.25F - Math.abs(off) / 80.0F, 0.0F, 1.0F);
		float change = most - this.speed;
		float limit = (change > 0.0F ? this.build.gather() : haste ? this.build.haste() : this.build.shed()) * this.grip * time;
		this.speed += Math.clamp(change, -limit, limit);
		float quick = Math.clamp(this.speed / this.build.most(), 0.0F, 1.0F);
		float round = this.build.turnStill() + (this.build.turnFast() - this.build.turnStill()) * quick;
		round *= this.nimble;
		// it begins to straighten in time to stop on the mark, not past it
		float stops = (float) Math.sqrt(2.0F * this.build.turnGather() * this.nimble * Math.abs(off)) * 0.85F;
		float wants = Math.copySign(Math.min(Math.min(round, stops), Math.abs(off) * (this.blown ? 5.0F : 2.0F)), off);
		float pull = this.build.turnGather() * this.nimble * this.grip * time;
		this.turning += Math.clamp(wants - this.turning, -pull, pull);
	}

	/** Brought up short: what way it had is gone but for this share. */
	public void check(final float keeps) {
		this.speed *= keeps;
	}
}
