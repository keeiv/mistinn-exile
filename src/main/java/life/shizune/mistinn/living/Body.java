package life.shizune.mistinn.living;

import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * A living body: feet that hold the ground, a trunk borne on them or on its wings, a spine that passes along whatever
 * either end does, a neck that carries the head where it is wanted, and a tail that comes after. It is given only where the
 * creature is, which way it faces, what it looks at and what move it is making; everything else follows. The same body is
 * kept on both sides, so what is seen to strike is what strikes.
 */
public final class Body {
	private static final float RAD = (float) Math.PI / 180.0F;
	private static final String[] SPINE = {"loin1", "loin2", "back1", "back2", "chest"};
	private static final String[] NECK = {"neck1", "neck2", "neck3", "neck4", "neck5", "neck6", "neck7", "neck8"};
	private static final String[] TAIL = {"tail1", "tail2", "tail3", "tail4", "tail5", "tail6", "tail7", "tail8", "tail9", "tail10", "tail11", "tail12"};
	/** Of how far the chest is reared up, the share the pelvis goes. */
	private static final float HIPS_REAR = 0.72F;
	/** The middle of its trunk, about which it lies over in the air. */
	private static final Vector3f MIDDLE = new Vector3f(0.0F, 5.5F, -0.4F);
	/** Where its head is held from the root of its neck: on its feet, running, reared up, and flying. */
	private static final Vector3f STANDING = new Vector3f(0.0F, 3.7F, 5.6F);
	private static final Vector3f RUNNING = new Vector3f(0.0F, 1.7F, 7.3F);
	private static final Vector3f REARED = new Vector3f(0.0F, 4.2F, 5.4F);
	private static final Vector3f FLYING = new Vector3f(0.0F, 0.9F, 7.9F);
	/** How it is let come to rest where it has just been put: so many steps, each so long. */
	private static final int SETTLES = 90;
	private static final float SETTLE = 1.0F / 60.0F;
	/** Where its mouth is from the joint of its head. */
	private static final Vector3f MOUTH = new Vector3f(0.0F, -0.3F, 2.3F);
	/** Where its feet hang from the joints of the legs: a forefoot reared, tucked up, and put out; a hind foot trailed, and put out. */
	private static final Vector3f FORE_REARED = new Vector3f(0.15F, -3.2F, 1.1F);
	private static final Vector3f FORE_TUCKED = new Vector3f(0.1F, -2.3F, -0.9F);
	private static final Vector3f FORE_OUT = new Vector3f(0.2F, -3.9F, 1.2F);
	private static final Vector3f HIND_TRAILED = new Vector3f(0.2F, -1.6F, -3.6F);
	private static final Vector3f HIND_OUT = new Vector3f(0.2F, -4.2F, 0.7F);
	/** How its wings lie on the ground when no move asks for them. */
	private static final Wing.Laid FOLDED = new Wing.Laid(62.0F, 0.0F, -12.0F, 0.92F, 0.0F);

	public final Pose pose;
	public final Gait gait;
	public final Playing playing = new Playing();
	/** Extra give at each footfall for the drawn body, kept out of the reach of a blow. */
	public boolean followThrough;
	/** How it carries itself when it is making no move: wary, weary, at its ease. Taken up slowly. */
	public final float[] bearing = new float[Channel.COUNT];
	private final Weight[] carried = new Weight[Channel.COUNT];
	private final float[] asked = new float[Channel.COUNT];
	private final Build build;
	private final Ground ground;
	private final Trunk trunk;
	private final Flight flight = new Flight();
	private final Gaze gaze = new Gaze();
	private final Neck neck;
	private final Dangle tail;
	private final Wing[] wings;
	/** What hangs from it: the strips of sail along its wings, and the piece of iron in its ring, which is the last. */
	private final Hung[] hung;
	private final Claw[] claws = {new Claw(1), new Claw(-1)};
	private final Flesh flesh;
	private final Keel keel;
	private final Limb[] limbs;
	private final int pelvis;
	private final int chest;
	private final int head;
	private final int jaw;
	private final int[] spine = new int[SPINE.length];
	private final int[] blades;
	private final int[] toes;
	/** How far ahead of the chest a forefoot stands at rest. */
	private final float foreRest;
	/** Where it is and which way it faces, and how that is changing. */
	public double x;
	public double y;
	public double z;
	public float yaw;
	private final Weight ahead = new Weight(3.2F, 1.0F);
	private final Weight left = new Weight(3.2F, 1.0F);
	private final Weight climb = new Weight(2.6F, 1.0F);
	private final Weight turning = new Weight(2.4F, 1.0F);
	private final Weight gathering = new Weight(2.0F, 1.0F);
	private float lastAhead;
	/** Whether it is off the ground on its wings, how high its feet are over the ground, and how hard it is made to beat them. */
	public boolean airborne;
	public float above;
	public float flaps;
	private final Weight aloft = new Weight(1.1F, 1.0F);
	/** Breaths it takes in a minute. */
	public float breaths = 11.0F;
	private float breath;
	/** What it looks at and what it aims a move at, in the world, and how much it cares for the first. */
	private final double[] looks = new double[3];
	private float eager;
	private final double[] aims = new double[3];
	private final Weight[] aimed = {new Weight(1.6F, 1.0F), new Weight(1.6F, 1.0F), new Weight(1.6F, 1.0F)};
	private boolean aiming;
	/** How high the root of its neck is carried, without every jolt of the feet. */
	private final Weight nape = new Weight(1.4F, 0.8F);
	private final Weight[] toe = {new Weight(4.0F, 0.9F), new Weight(4.0F, 0.9F), new Weight(4.0F, 0.9F), new Weight(4.0F, 0.9F)};
	/** How far its hips are swung to one side by its steps, in degrees. */
	private float swings;
	private boolean stood;
	/** Whether its move is held where it is while all the rest of it goes on. */
	private boolean waits;
	private final double[] origin = new double[3];
	private final Quaternionf flat = new Quaternionf();
	private final Quaternionf lies = new Quaternionf();
	private final Quaternionf upright = new Quaternionf();
	private final Quaternionf hips = new Quaternionf();
	private final Quaternionf ribs = new Quaternionf();
	private final Quaternionf attitude = new Quaternionf();
	private final Vector3f low = new Vector3f();
	private final Vector3f found = new Vector3f();

	public Body(final Skeleton bones, final Build build, final Ground ground) {
		this.pose = new Pose(bones);
		this.build = build;
		this.ground = ground;
		this.gait = new Gait(build, ground);
		this.pelvis = bones.find("pelvis");
		for (int i = 0; i < SPINE.length; i++) {
			this.spine[i] = bones.find(SPINE[i]);
		}
		this.chest = bones.find("chest");
		this.head = bones.find("head");
		this.jaw = bones.find("jaw");
		this.blades = new int[] {bones.find("blade_l"), bones.find("blade_r")};
		this.toes = new int[] {bones.find("toes2_l"), bones.find("toes1_l"), bones.find("toes2_r"), bones.find("toes1_r")};
		this.foreRest = build.foreAhead() - bones.rest(this.chest).z;
		this.limbs = new Limb[] {new Limb(bones, false, "l"), new Limb(bones, true, "l"), new Limb(bones, false, "r"), new Limb(bones, true, "r")};
		float[] reach = {this.limbs[0].whole(), this.limbs[1].whole()};
		float[] hangs = {bones.rest(this.pelvis).y - bones.rest(this.limbs[0].hip()).y, bones.rest(this.chest).y - bones.rest(this.limbs[1].hip()).y};
		this.trunk = new Trunk(build, reach, hangs);
		this.neck = new Neck(bones, this.head, NECK);
		this.tail = new Dangle(bones, 1.5F, 0.3F, 0.32F, new float[] {0.55F, 0.22F, 1.15F}, bones.rest(bones.find("ring")), TAIL);
		this.wings = new Wing[] {new Wing(bones, "l"), new Wing(bones, "r")};
		this.hung = Hung.all(bones);
		this.flesh = new Flesh(bones);
		this.keel = new Keel(build.breast(), build.belly());
		for (int c = 0; c < this.carried.length; c++) {
			this.carried[c] = new Weight(0.42F, 1.0F);
		}
		this.nape.put(bones.rest(this.neck.root()).y);
	}

	/** Puts it at a place, standing squarely, whatever it was doing. */
	public void stand(final double x, final double y, final double z, final float yaw) {
		this.x = x;
		this.y = y;
		this.z = z;
		this.yaw = yaw;
		this.gait.stand(x, y, z, yaw);
		this.trunk.put(y, this.gait);
		this.ahead.put(0.0F);
		this.left.put(0.0F);
		this.climb.put(0.0F);
		this.turning.put(0.0F);
		this.gathering.put(0.0F);
		this.lastAhead = 0.0F;
		this.aloft.put(this.airborne ? 1.0F : 0.0F);
		this.nape.put(this.pose.bones.rest(this.neck.root()).y);
		this.aiming = false;
		this.tail.put();
		this.stood = true;
	}

	/** It has been here a while, however lately it was put here: whatever hangs from it hangs still, and its move has not gone on for that. */
	public void settle() {
		this.waits = true;
		for (int i = 0; i < SETTLES; i++) {
			this.step(this.x, this.y, this.z, this.yaw, SETTLE);
		}
		this.waits = false;
	}

	/** What it looks at, in the world, and how much it cares: 0 for nothing in particular. */
	public void look(final double x, final double y, final double z, final float eager) {
		this.looks[0] = x;
		this.looks[1] = y;
		this.looks[2] = z;
		this.eager = eager;
	}

	/** What the head, the feet and the claws go for when a move has them go for something. It is followed no faster than so much weight can be turned. */
	public void aim(final double x, final double y, final double z) {
		this.aims[0] = x;
		this.aims[1] = y;
		this.aims[2] = z;
	}

	double aimedX() {
		return this.x + this.aimed[0].at;
	}

	double aimedZ() {
		return this.z + this.aimed[2].at;
	}

	/** Begins a move of the body, part of the way through it. */
	public void play(final @Nullable Clip clip, final float moment) {
		this.playing.begin(clip, moment, clip == null ? 0.55F : 0.34F);
	}

	/**
	 * A blow lands on it: from its left or right (-1 to 1, the way it is driven), from ahead or behind, on its fore or hind
	 * end, and how hard, 1 for one that would stagger it. What gives is what a body that heavy has to give.
	 */
	public void struck(final float left, final float ahead, final boolean fore, final float hard) {
		this.trunk.struck(left, ahead, fore, hard);
		this.gaze.flinch(left * hard, fore ? hard * 0.4F : 0.0F);
		this.flesh.wince(hard);
	}

	/** Where a point of it that lies here at rest is now, in the world, if it follows this joint. */
	public Vector3f point(final int joint, final Vector3f rest, final Vector3f into) {
		return this.pose.point(joint, rest, into).add((float) this.x, (float) this.y, (float) this.z);
	}

	/** Where it is and how it holds itself, for someone looking for a fault. */
	public String report() {
		Vector3f fore = this.pose.at[this.chest];
		Vector3f hind = this.pose.at[this.pelvis];
		String line = String.format("x %.2f y %.2f yaw %.2f speed %.2f fore %.2f hind %.2f aloft %.2f legs", this.x, this.y, this.yaw, this.ahead.at, fore.y, hind.y, this.aloft.at);
		StringBuilder all = new StringBuilder(line);
		for (Leg leg : this.gait.legs) {
			all.append(String.format(" %s%.2f,%.2f", leg.down ? "_" : "^", leg.x - this.x, leg.y - this.y));
		}
		return all.toString();
	}

	/** How fast it is going ahead, in metres a second. */
	public float speed() {
		return this.ahead.at;
	}

	/** How hard it is gathering way, or shedding it, in metres a second each second. */
	public float gathering() {
		return this.gathering.at;
	}

	/** How hard the iron in its ring has just struck it, 0 for not at all. */
	public float clink() {
		return this.hung[this.hung.length - 1].knock;
	}

	/** How far it is borne by its wings: 0 on its feet, 1 in the air. */
	public float aloft() {
		return this.aloft.at;
	}

	/** Whether its wings have just begun a stroke down, and how hard they are working. */
	public boolean beats() {
		return this.flight.beats();
	}

	public float effort() {
		return this.flight.effort;
	}

	/** How fast the end of its tail is going, in metres a second. */
	public float whip() {
		return this.tail.whip;
	}

	/** How full of breath it is, 0 to 1. */
	public float full() {
		return this.flesh.full;
	}

	/** Whether the claw of a wing came down on this step, and how hard: 0 for the left. */
	public float clawed(final int side) {
		return this.claws[side].struck;
	}

	/** What a move asks of a channel at this moment, with how it carries itself. */
	public float ask(final Channel channel) {
		return this.asked[channel.ordinal()];
	}

	/** Moves it on, to where the creature now is and the way it now faces (radians, as the game turns). */
	public void step(final double toX, final double toY, final double toZ, final float toYaw, final float time) {
		if (!this.stood || Math.abs(toX - this.x) + Math.abs(toZ - this.z) > 8.0) {
			this.stand(toX, toY, toZ, toYaw);
			this.settle();
		}
		float turned = Gait.wrap(toYaw - this.yaw);
		double movedX = toX - this.x;
		double movedY = toY - this.y;
		double movedZ = toZ - this.z;
		float up = Math.clamp(this.aloft.toward(this.airborne ? 1.0F : 0.0F, time), 0.0F, 1.0F);
		this.trunk.raise((float) movedY * (1.0F - up));
		this.nape.at -= (float) movedY * (1.0F - up);
		this.x = toX;
		this.y = toY;
		this.z = toZ;
		this.yaw = toYaw;
		float cos = (float) Math.cos(this.yaw);
		float sin = (float) Math.sin(this.yaw);
		this.ahead.toward((float) (-movedX * sin + movedZ * cos) / time, time);
		this.left.toward((float) (movedX * cos + movedZ * sin) / time, time);
		this.climb.toward((float) movedY / time, time);
		this.turning.toward(turned / time, time);
		this.gathering.toward((this.ahead.at - this.lastAhead) / time, time);
		this.lastAhead = this.ahead.at;
		this.follow(movedX, movedY, movedZ, time);
		float[] moves = this.playing.step(this.waits ? 0.0F : time);
		for (int c = 0; c < this.asked.length; c++) {
			this.asked[c] = moves[c] + this.carried[c].toward(this.bearing[c], time);
		}
		this.flight.aloft = up;
		this.flight.step(this.ahead.at, this.climb.at, this.turning.at, this.above, this.flaps, time);
		this.feet(up);
		Gait.Way way = new Gait.Way(this.x, this.z, this.yaw, this.ahead.at * (1.0F - up), this.left.at * (1.0F - up), this.turning.at * (1.0F - up),
			this.gathering.at * (1.0F - up), this.followThrough);
		this.gait.step(way, this.y, time);
		float worked = (float) Math.hypot(way.ahead(), way.left()) + Math.abs(way.turning()) * this.build.about();
		this.trunk.step(this.gait, way, this.y, worked, up, this.asked, time);
		this.compose(up, time);
	}

	/** The place a move is aimed at is kept from its own feet, and moved on as they are. */
	private void follow(final double movedX, final double movedY, final double movedZ, final float time) {
		float toX = (float) (this.aims[0] - this.x);
		float toY = (float) (this.aims[1] - this.y);
		float toZ = (float) (this.aims[2] - this.z);
		if (!this.aiming) {
			this.aiming = true;
			this.aimed[0].put(toX);
			this.aimed[1].put(toY);
			this.aimed[2].put(toZ);
			return;
		}
		this.aimed[0].at -= (float) movedX;
		this.aimed[1].at -= (float) movedY;
		this.aimed[2].at -= (float) movedZ;
		this.aimed[0].toward(toX, time);
		this.aimed[1].toward(toY, time);
		this.aimed[2].toward(toZ, time);
	}

	/** Tells each foot what a move wants of it, and where it hangs if it is not to stand. */
	private void feet(final float up) {
		float reared = Gait.smooth(this.ask(Channel.REAR), 9.0F, 24.0F);
		float flies = Gait.smooth(up, 0.0F, 1.0F);
		float out = this.flight.reaching;
		for (int i = 0; i < 4; i++) {
			Leg leg = this.gait.legs[i];
			int c = Channel.foot(i);
			leg.heldX = this.asked[c];
			leg.heldY = this.asked[c + 1];
			leg.heldZ = this.asked[c + 2];
			leg.held = this.asked[c + 3] < 0.02F ? 0.0F : this.asked[c + 3];
			leg.loose = Math.clamp(Math.max(this.asked[c + 4], leg.fore ? Math.max(flies, reared) : flies), 0.0F, 1.0F);
			leg.aim = Math.clamp(this.asked[c + 5], 0.0F, 1.0F);
			leg.aimX = this.aimedX();
			leg.aimZ = this.aimedZ();
			// a foot lying on its side is as far off the ground as half its width
			leg.lying = 0.65F * Math.abs((float) Math.sin(this.ask(Channel.TOPPLE) * RAD));
			if (leg.loose <= 0.0F) {
				continue;
			}
			Vector3f hangs = this.low;
			if (leg.fore) {
				hangs.set(FORE_TUCKED).lerp(FORE_OUT, out);
				hangs.lerp(FORE_REARED, 1.0F - flies);
			} else {
				hangs.set(HIND_TRAILED).lerp(HIND_OUT, Math.max(out, 1.0F - flies));
			}
			hangs.x = hangs.x * leg.side + leg.heldX;
			hangs.y += leg.heldY;
			hangs.z += leg.heldZ;
			// reared up they hang partly as the chest is turned and partly straight down
			Quaternionf from = new Quaternionf(this.flat).slerp(leg.fore ? this.ribs : this.hips, 0.5F + 0.5F * flies);
			hangs.rotate(from).add(this.pose.at[this.limbs[i].hip()]);
			leg.hangX = this.x + hangs.x;
			leg.hangY = this.y + hangs.y;
			leg.hangZ = this.z + hangs.z;
		}
	}

	private void compose(final float up, final float time) {
		Pose pose = this.pose;
		pose.clear();
		Skeleton bones = pose.bones;
		pose.carry(0);
		this.origin[0] = this.x;
		this.origin[1] = this.y;
		this.origin[2] = this.z;
		float rear = this.ask(Channel.REAR);
		float stands = (1.0F - up) * (1.0F - Math.clamp(rear / 26.0F, 0.0F, 1.0F));
		float long1 = bones.rest(this.chest).z - bones.rest(this.pelvis).z;
		float rise = bones.rest(this.chest).y - bones.rest(this.pelvis).y;
		float slope = (float) Math.asin(Math.clamp((this.trunk.chestHigh.at - this.trunk.pelvisHigh.at - rise) / long1, -0.7F, 0.7F)) * stands;
		float bend = (float) Math.atan2(this.trunk.chestSide.at - this.trunk.pelvisSide.at, long1);
		this.swings = bend / RAD + this.trunk.pelvisYaw.at;
		float over = this.ask(Channel.TOPPLE) * RAD;
		// running, the back is bent and drawn out again with every bound
		float runs = this.gait.run * (1.0F - up);
		float flex = runs * 7.0F * (float) Math.sin(this.gait.beat * Math.PI * 2.0);
		// and is highest between the forefeet leaving and the hind feet coming down
		float bound = runs * 0.28F * (float) Math.cos((this.gait.beat - 0.95) * Math.PI * 2.0);
		this.flat.rotationY(-this.yaw);
		this.flight.attitude(this.attitude);
		this.lies.set(this.flat).rotateZ(over).mul(this.attitude);
		this.hips.set(this.lies)
			.rotateY(bend + (this.trunk.pelvisYaw.at + this.ask(Channel.PELVIS_YAW)) * RAD)
			.rotateX(-slope + (this.trunk.pitch.at * 0.5F + this.ask(Channel.PELVIS_PITCH) - rear * HIPS_REAR + flex) * RAD)
			.rotateZ((this.trunk.pelvisRoll.at + this.ask(Channel.PELVIS_ROLL)) * RAD);
		this.ribs.set(this.lies)
			.rotateY(bend + (this.trunk.chestYaw.at + this.gaze.chestYaw() + this.ask(Channel.CHEST_YAW)) * RAD)
			.rotateX(-slope + (this.trunk.pitch.at + this.ask(Channel.CHEST_PITCH) - rear - flex) * RAD)
			.rotateZ((this.trunk.chestRoll.at + this.ask(Channel.CHEST_ROLL)) * RAD);
		// the pelvis is put so that the middle of the trunk, not either end, keeps to where the creature is
		float leans = (float) Math.sin(rear * RAD);
		Vector3f at = pose.at[this.pelvis].set(0.0F, 0.0F, bones.rest(this.pelvis).z)
			.rotateY(bend + (this.trunk.pelvisYaw.at + this.trunk.chestYaw.at) * 0.25F * RAD)
			.add((this.trunk.pelvisSide.at + this.trunk.chestSide.at) * 0.5F, this.trunk.pelvisHigh.at + this.flight.lift() + bound - 0.35F * leans, this.trunk.surge.at - 0.9F * leans);
		at.sub(MIDDLE).rotate(this.attitude).add(MIDDLE).rotate(this.flat);
		this.topple(at, over);
		this.back(at);
		if (this.keel.hold(pose, this.pelvis, this.chest, at, this.hips, this.ribs, this.ground, this.origin)) {
			this.back(at);
		}
		this.breath += time * this.breaths / 60.0F;
		this.flesh.step(this, this.breath, 1.0F + this.ask(Channel.BREATH), this.ask(Channel.CAGE), time);
		this.neckAndHead(up, rear, time);
		for (int i = 0; i < 4; i++) {
			this.leg(i, over, time);
		}
		for (int side = 0; side < 2; side++) {
			this.wing(side, up, time);
		}
		this.tail(up, rear, time);
		for (Hung hangs : this.hung) {
			hangs.step(this.pose, this.origin, this.ground, time);
		}
		pose.carry();
	}

	/** Lays the joints of its back from the pelvis, which is at a place, to the chest. */
	private void back(final Vector3f at) {
		Pose pose = this.pose;
		pose.at[this.pelvis].set(at);
		pose.way[this.pelvis].set(this.hips);
		pose.turn[this.pelvis].set(this.hips);
		pose.shift[this.pelvis].set(at).sub(pose.bones.rest(this.pelvis));
		Quaternionf along = new Quaternionf(this.hips).conjugate().mul(this.ribs);
		Quaternionf each = new Quaternionf().slerp(along, 1.0F / this.spine.length);
		for (int joint : this.spine) {
			pose.turn[joint].set(each);
			pose.carry(joint);
		}
	}

	/** Gone over, it lies on the outer edge of the feet of that side rather than turning about its middle. */
	private void topple(final Vector3f at, final float over) {
		if (over != 0.0F) {
			float edge = Math.copySign(this.build.hindWide(), -over);
			at.rotateY(this.yaw).sub(edge, 0.0F, 0.0F).rotateZ(over).add(edge, 0.0F, 0.0F).rotateY(-this.yaw);
		}
	}

	private void neckAndHead(final float up, final float rear, final float time) {
		Pose pose = this.pose;
		int root = this.neck.root();
		pose.carry(root);
		Vector3f from = pose.at[root];
		if (Math.abs(this.nape.at - from.y) > 2.5F) {
			this.nape.at = from.y + Math.copySign(2.5F, this.nape.at - from.y);
		}
		// the head does not go up and down with every step: the neck takes it up
		float steady = this.nape.toward(from.y, time);
		float free = 1.0F - Math.clamp(this.ask(Channel.INTENT), 0.0F, 1.0F);
		Vector3f seen = this.found.set((float) (this.looks[0] - this.x), (float) (this.looks[1] - this.y), (float) (this.looks[2] - this.z));
		this.gaze.step(this.flat, pose.at[this.head], seen, this.eager * free, time);
		float reared = Math.clamp(rear / 45.0F, 0.0F, 1.0F);
		Vector3f to = new Vector3f(STANDING).lerp(RUNNING, this.gait.run).lerp(REARED, reared).lerp(FLYING, up);
		to.rotateY(this.gaze.neckYaw() * RAD).add(this.ask(Channel.HEAD_X), this.ask(Channel.HEAD_Y), this.ask(Channel.HEAD_Z));
		Quaternionf half = new Quaternionf().slerp(this.attitude, 0.5F);
		to.rotate(half).rotate(this.flat).add(from.x, steady, from.z);
		float yaw = this.gaze.headYaw();
		float pitch = this.gaze.headPitch();
		float aims = Math.clamp(this.ask(Channel.HEAD_AIM), 0.0F, 1.0F);
		Vector3f mark = new Vector3f(this.aimed[0].at, this.aimed[1].at, this.aimed[2].at);
		if (aims > 0.0F) {
			// going for something, the head points the way it goes
			Vector3f toward = new Vector3f(mark).sub(from).rotateY(this.yaw);
			float share = aims * 0.85F;
			yaw += (Math.clamp((float) Math.toDegrees(Math.atan2(toward.x, toward.z)), -110.0F, 110.0F) - yaw) * share;
			pitch += (Math.clamp((float) Math.toDegrees(-Math.atan2(toward.y, Math.hypot(toward.x, toward.z))), -40.0F, 58.0F) - pitch) * share;
		}
		Quaternionf headWay = new Quaternionf(this.flat).mul(half).rotateY((yaw + this.ask(Channel.HEAD_YAW)) * RAD)
			.rotateX((pitch + this.ask(Channel.HEAD_PITCH)) * RAD).rotateZ(this.ask(Channel.HEAD_ROLL) * RAD);
		if (aims > 0.0F) {
			to.lerp(mark.sub(new Vector3f(MOUTH).rotate(headWay)), aims);
		}
		Vector3f out = new Vector3f(0.0F, 0.80F, 0.60F).rotate(this.ribs).mul(0.75F).add(new Vector3f(to).sub(from).normalize().mul(0.35F));
		Vector3f across = new Vector3f(1.0F, 0.0F, 0.0F).rotate(this.flat);
		float bowX = this.ask(Channel.BOW_X);
		float bowY = this.ask(Channel.BOW_Y);
		pose.turn[this.jaw].rotationX(this.ask(Channel.JAW) * RAD);
		this.neck.lay(pose, to, headWay, out, across, bowX, bowY, this.origin, time);
		// what the head would be driven into holds it up: the neck gives, not the ground
		for (int i = 0; i < 2; i++) {
			float under = i == 0 ? Keel.soft(this.under()) : this.under();
			if (under <= 0.0F) {
				break;
			}
			to.y += under;
			this.neck.lay(pose, to, headWay, out, across, bowX, bowY, this.origin, 0.0F);
		}
		this.flesh.face(pose, this.gaze.eyeYaw(), this.gaze.eyePitch(), this.ask(Channel.LIDS), time);
	}

	/** How far the lowest of its head is under the ground there. */
	private float under() {
		float most = -9.0F;
		this.pose.carry(this.jaw);
		for (float[] corner : this.build.chin()) {
			Vector3f at = this.pose.point(corner[3] > 0.0F ? this.jaw : this.head, this.low.set(corner[0], corner[1], corner[2]), this.found);
			double top = this.ground.top(this.x + at.x, this.z + at.z, this.y + 2.2);
			most = Math.max(most, (float) (top + 0.03 - this.y - at.y));
		}
		return most;
	}

	private void leg(final int i, final float over, final float time) {
		Leg foot = this.gait.legs[i];
		Pose pose = this.pose;
		Quaternionf trunkWay = foot.fore ? this.ribs : this.hips;
		Vector3f sole = new Vector3f((float) (foot.x - this.x), (float) (foot.y - this.y), (float) (foot.z - this.z));
		// a foot that hangs is already where the trunk has it
		this.topple(sole, over * (1.0F - foot.loose));
		float give = Math.clamp(foot.compression.at, -0.04F, 0.19F) * (1.0F - foot.loose);
		if (foot.fore) {
			// the shoulder blade slides on the ribs: back and down as the foot goes ahead, and up as the weight comes on it
			int blade = this.blades[foot.side > 0 ? 0 : 1];
			Vector3f from = new Vector3f(sole).sub(pose.at[this.chest]).rotate(new Quaternionf(trunkWay).conjugate());
			float reach = Math.clamp((from.z - this.foreRest) / this.build.leg(), -0.5F, 0.5F);
			pose.turn[blade].rotationX(-reach * 0.42F);
			pose.shift[blade].set(0.0F, (foot.load / this.build.foreShare() - 0.5F) * (this.followThrough ? 0.24F : 0.18F) + give, reach * 0.22F - give * 0.35F);
			pose.carry(blade);
		}
		float fold = this.ask(foot.fore ? Channel.KNEEL : Channel.SIT);
		// a leg that hangs goes over with the trunk, and one that stands does not
		this.upright.rotationY(-this.yaw).rotateZ(over * foot.loose).rotateY(this.yaw);
		foot.floor = this.ground.top(foot.x, foot.z, foot.y + 1.6);
		this.limbs[i].floor = (float) (foot.floor - this.y);
		this.limbs[i].lifted = !foot.down;
		this.limbs[i].lay(pose, sole, foot.facing, foot.heel, trunkWay, this.upright, fold, time);
		foot.strain = this.limbs[i].strain;
		float press = Math.clamp(foot.load * 2.0F, 0.0F, 1.4F);
		if (this.followThrough) {
			// the upper leg bunches across the bone without moving the planted foot
			float bunch = 0.58F * give + 0.06F * (press - 0.5F);
			pose.swell[this.limbs[i].hip()].set(1.0F + bunch, 1.0F - bunch * 0.55F, 1.0F + bunch * 0.2F);
		}
		int paw = this.limbs[i].hoof();
		pose.swell[paw].set(1.0F + 0.07F * press, 1.0F - 0.08F * press, 1.0F + 0.07F * press);
		// the toes lie on the ground until the foot is off it, and then hang
		float hangs = this.toe[i].toward(foot.down ? 0.0F : 0.12F + foot.heel * 0.75F, time);
		pose.carry(this.toes[i]);
		// and the ground bends them back as the heel comes up off it
		hangs = Math.min(hangs, (float) Math.asin(Math.clamp((this.y + pose.at[this.toes[i]].y - foot.floor - 0.34F) / 1.75F, -0.7F, 1.0F)));
		pose.face(this.toes[i], new Quaternionf().rotationY(-foot.facing).rotateX(hangs));
	}

	private void wing(final int side, final float up, final float time) {
		Wing wing = this.wings[side];
		int c = Channel.wing(side);
		float s = side == 0 ? 1.0F : -1.0F;
		Wing.Laid air = this.flight.laid((int) s);
		float held = Math.clamp(this.asked[c + 8], 0.0F, 1.0F);
		// as a shoulder drops, the wing on it lags above it until the weight settles
		float lag = this.gait.legs[1 + 2 * side].compression.at * (1.0F - up) * (1.0F - held);
		Wing.Laid laid = new Wing.Laid(FOLDED.raise() + (air.raise() - FOLDED.raise()) * up + this.asked[c] + lag * 13.0F,
			FOLDED.sweep() + (air.sweep() - FOLDED.sweep()) * up + this.asked[c + 1],
			FOLDED.twist() + (air.twist() - FOLDED.twist()) * up + this.asked[c + 2],
			Math.clamp(FOLDED.fold() + (air.fold() - FOLDED.fold()) * up + this.asked[c + 3], 0.0F, 1.0F),
			air.fan() * up + this.asked[c + 4]);
		this.pose.carry(wing.shoulder());
		Vector3f to = this.found.zero();
		if (held > 0.002F) {
			to = this.claws[side].step(this, this.ground, this.asked, c + 5, this.pose.at[wing.shoulder()], wing.reach(), time);
		} else {
			held = 0.0F;
			this.claws[side].free();
		}
		wing.lay(this.pose, laid, this.ribs, this.flat, to, held, up * 0.9F, this.origin, time);
	}

	private void tail(final float up, final float rear, final float time) {
		// it is not swung about by every step of the hips: its root gives the other way, as a tail does that is there to balance
		float yaw = this.ask(Channel.TAIL_YAW) + this.swings * 0.8F;
		// held out for balance, it follows the hips up and down without tipping as far as the back
		float nose = (float) Math.toDegrees(Math.asin(Math.clamp(this.found.set(0.0F, 0.0F, 1.0F).rotate(this.hips).y, -1.0F, 1.0F)));
		float balance = Math.clamp(this.ask(Channel.TAIL_BALANCE), 0.0F, 1.0F);
		float pitch = this.ask(Channel.TAIL_PITCH) + nose * (balance + (0.8F - balance) * up);
		float curlYaw = this.ask(Channel.CURL_YAW);
		float curlPitch = this.ask(Channel.CURL_PITCH);
		for (int i = 0; i < TAIL.length; i++) {
			// the root turns over its first three joints, and is brought back up from under a trunk that has reared
			float share = i < 3 ? 1.0F / 3.0F : 0.0F;
			float back = i < 4 ? rear * HIPS_REAR * 0.25F : 0.0F;
			this.pose.turn[this.tail.joint(i)].rotationY(-(yaw * share + curlYaw) * RAD).rotateX((pitch * share + back + curlPitch) * RAD);
		}
		float held = Math.clamp(0.46F + this.ask(Channel.TAIL_HELD), 0.0F, 1.0F);
		this.tail.step(this.pose, this.origin, this.ground, held, time);
	}
}
