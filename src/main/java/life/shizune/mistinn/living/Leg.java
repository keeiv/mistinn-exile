package life.shizune.mistinn.living;

/** One foot, and what it is about: down and bearing, or on its way from one place to the next. */
public final class Leg {
	/** Whether it is a forefoot, and which side it is on: 1 for the left, -1 for the right. */
	public final boolean fore;
	public final int side;
	/** Where the sole is in the world, and how the ground lies under it. */
	public double x;
	public double y;
	public double z;
	/** How high the ground is there. */
	double floor;
	/** Where it left the ground, and where it is to come down. */
	double fromX;
	double fromY;
	double fromZ;
	double toX;
	double toY;
	double toZ;
	/** Highest thing between the two. */
	double over;
	/** How far through its swing it is, 0 to 1, how long that swing takes, and whether it is swinging at all. */
	public float swing;
	float swingTime = 0.6F;
	/** Meant to have been lifted already, but waiting for the others to bear without it. */
	boolean due;
	/** Its turn to be lifted has come round since it came down. */
	boolean owed;
	/** Where in its own round it was last. */
	float was;
	/** Giving up its weight before it is moved from standing, and for how long it has been. */
	float giving;
	/** How far its bones are stretched to keep to where it is, 1 for not at all. */
	public float strain = 1.0F;
	/** The heel's own weight, so that it is peeled from the ground rather than snatched. */
	private final Weight peel = new Weight(3.4F, 0.9F);
	public boolean down = true;
	/** How long it has been down, and how far through its time down it is. */
	float borne;
	public float stance;
	/** How much of the body's weight it bears (all four come to 1), and how the heel is raised, in radians. */
	public float load;
	float loadGoing;
	public float heel;
	/** Which way it points in the world, in radians; it points there until it is lifted. */
	public float facing;
	private float fromFacing;
	/** Hurt: how much of its share it still takes, and how high a move of the body's own has it held (0 for not at all). */
	public float sound = 1.0F;
	/** Set on the one step in which it came down, to how hard it came. */
	public float struck;
	/** The brief compression after contact, separate from the weight a planted foot continues to bear. */
	final Weight compression = new Weight(2.45F, 0.55F);
	/** Held up by the body for a move, and where, from its place under the body. */
	public float held;
	float heldX;
	float heldY;
	float heldZ;
	/** How far it hangs from the trunk instead of standing, and where it hangs, in the world. */
	public float loose;
	double hangX;
	double hangY;
	double hangZ;
	/** How far it came down on the last step of hanging. */
	double falls;
	/** How far off the ground its middle is, lying on its side. */
	float lying;
	/** What was left between where it stood and where it was to be when it left the ground. */
	double offX;
	double offZ;
	/** How far it goes for a place in the world rather than for its own, and where that is. */
	float aim;
	double aimX;
	double aimZ;

	Leg(final boolean fore, final int side) {
		this.fore = fore;
		this.side = side;
	}

	void put(final double x, final double y, final double z) {
		this.x = x;
		this.y = y;
		this.z = z;
		this.toX = x;
		this.toY = y;
		this.toZ = z;
		this.down = true;
		this.swing = 0.0F;
		this.due = false;
		this.owed = false;
		this.giving = 0.0F;
	}

	/** Turned in the air toward where the body will be facing. */
	void turn(final float toward) {
		this.facing = this.fromFacing + Gait.wrap(toward - this.fromFacing) * ease(Math.min(1.0F, this.swing * 1.15F));
	}

	void peel(final float want, final float time) {
		this.heel = this.peel.toward(want, time);
	}

	/** Leaves the ground for somewhere. */
	void lift(final float time) {
		this.fromX = this.x;
		this.fromY = this.y;
		this.fromZ = this.z;
		this.fromFacing = this.facing;
		this.down = false;
		this.due = false;
		this.owed = false;
		this.giving = 0.0F;
		this.swing = 0.0F;
		this.swingTime = time;
		this.over = this.y;
	}

	/** Even from rest to rest, without a jerk at either end. */
	static float ease(final float t) {
		return t * t * t * (t * (t * 6.0F - 15.0F) + 10.0F);
	}
}
