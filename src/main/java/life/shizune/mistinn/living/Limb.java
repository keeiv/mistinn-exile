package life.shizune.mistinn.living;

import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * A leg, from the joint it hangs by to the sole. The foot is where it is; the bones between are laid to reach it: the last
 * long bone leans with the leg and with the heel, and the two above it bend at the one joint in the way that joint bends.
 */
final class Limb {
	/** The nearest the ankle comes to the joint the leg hangs by, however deep it is folded. */
	private static final float CLOSEST = 0.95F;
	/** How far under the joint the leg hangs by the ankle is kept, on a body brought down over its feet. */
	private static final float UNDER = 0.4F;
	/** How far the way a joint points may swing round the leg in a sixtieth of a second, in radians. */
	private static final float SWINGS = 0.13F;
	/** How near the ground the middle of the upper joint comes. */
	private static final float STOUT = 0.5F;
	/** About the middle of what the upper and the lower joint bend through, from their rest, in radians. */
	private static final float UPPER_BENT = -1.2F;
	private static final float LOWER_BENT = 2.2F;
	private final Skeleton bones;
	private final int hip;
	private final int knee;
	private final int ankle;
	private final int hoof;
	private final int kneeHalf;
	private final int ankleHalf;
	private final float upper;
	private final float lower;
	/** From the hoof's joint up to the ankle at rest, and from the hoof's joint to the sole's fore edge. */
	private final Vector3f cannon;
	private final float high;
	private final Quaternionf upperRest;
	private final Quaternionf lowerRest;
	private final Quaternionf cannonRest;
	private final Vector3f bends = new Vector3f();
	private final boolean fore;
	private final int side;
	private final Vector3f a = new Vector3f();
	private final Vector3f b = new Vector3f();
	private final Vector3f c = new Vector3f();
	private final Quaternionf q = new Quaternionf();
	private final Quaternionf r = new Quaternionf();
	/** Which way the upper joint pointed last, to the trunk it hangs from; nothing before the first laying. */
	private final Vector3f points = new Vector3f();
	/** Whether a forefoot is out ahead, with the last bone of its leg lying back from it. */
	private boolean back;
	private final Weight lays = new Weight(3.0F, 1.0F);
	/** How far the last bone is laid over to keep the ankle off the joint above it. */
	private final Weight over = new Weight(6.0F, 1.0F);
	/** How far its bones had to give to reach its foot on the last laying, 1 for not at all. */
	float strain = 1.0F;
	/** How high the ground is under its foot, from the creature's feet. */
	float floor;
	/** Whether its foot is off the ground: only then does it change how it is to be folded. */
	boolean lifted;

	Limb(final Skeleton bones, final boolean fore, final String side) {
		this.bones = bones;
		this.fore = fore;
		this.side = "l".equals(side) ? 1 : -1;
		this.hip = bones.find((fore ? "arm_" : "thigh_") + side);
		this.knee = bones.find((fore ? "fore_" : "shin_") + side);
		this.ankle = bones.find((fore ? "hand_" : "hock_") + side);
		this.hoof = bones.find((fore ? "hoof1_" : "hoof2_") + side);
		this.kneeHalf = bones.find((fore ? "elbow_" : "knee_") + side);
		this.ankleHalf = bones.find((fore ? "wrist_" : "ankle_") + side);
		Vector3f h = bones.rest(this.hip);
		Vector3f k = bones.rest(this.knee);
		Vector3f n = bones.rest(this.ankle);
		Vector3f f = bones.rest(this.hoof);
		this.upper = h.distance(k);
		this.lower = k.distance(n);
		this.cannon = new Vector3f(n).sub(f);
		this.high = f.y;
		// what the joints bend about: a knee points ahead, an elbow behind
		this.bends.set(fore ? 1.0F : -1.0F, 0.0F, 0.0F);
		this.upperRest = laid(new Vector3f(k).sub(h), this.bends, new Quaternionf());
		this.lowerRest = laid(new Vector3f(n).sub(k), this.bends, new Quaternionf());
		this.lays.put(fore ? 1.0F : -1.0F);
		this.cannonRest = laid(new Vector3f(f).sub(n), this.bends, new Quaternionf());
	}

	/** From the joint it hangs by to the sole, drawn out straight. */
	float whole() {
		return this.upper + this.lower + this.cannon.length() + this.high;
	}

	/** The turn that lays a bone along one way, square to the way its joints bend about. */
	private static Quaternionf laid(final Vector3f along, final Vector3f about, final Quaternionf into) {
		Vector3f y = new Vector3f(along).normalize();
		Vector3f x = new Vector3f(y).mul(-y.dot(about)).add(about).normalize();
		Vector3f z = new Vector3f(x).cross(y);
		return into.setFromNormalized(new Matrix3f(x, y, z));
	}

	/**
	 * Lays the leg to a sole at this place (from the creature's feet), the foot turned this way about the upright and its heel
	 * raised this much. {@code body} is how the trunk it hangs from is turned, and {@code up} what turns the world's upright to
	 * the leg's own: nothing for one that stands, and the trunk's for one that hangs from it.
	 */
	void lay(final Pose pose, final Vector3f sole, final float yaw, final float heel, final Quaternionf body, final Quaternionf up, final float fold, final float time) {
		pose.carry(this.hip);
		Vector3f hipAt = pose.at[this.hip];
		// raised by the heel the foot turns about the fore edge of it
		float edge = 1.25F * this.high;
		this.q.set(up).rotateY(-yaw).rotateX(heel);
		this.a.set(0.0F, this.high, -edge).rotate(this.q);
		this.b.set(0.0F, 0.0F, edge).rotateY(-yaw).rotate(up);
		Vector3f hoofAt = this.c.set(sole).add(this.a).add(this.b);
		pose.way[this.hoof].set(this.q);
		// the last long bone leans as the leg does, and is raised with the heel
		this.a.set(hipAt).sub(hoofAt).rotate(this.r.set(up).conjugate()).rotateY(yaw);
		float lean = (float) Math.atan2(this.a.z, Math.max(0.5F, this.a.y));
		float reach = this.a.length();
		float full = this.upper + this.lower + this.cannon.length();
		float bent = Math.clamp(1.0F - reach / full, 0.0F, 0.6F);
		// drawn out straight, it lies along the leg
		float straight = Math.clamp((reach / full - 0.84F) / 0.16F, 0.0F, 1.0F);
		straight = straight * straight * (3.0F - 2.0F * straight);
		// a forefoot set down well out ahead has its last bone lying back from it, as a dog's has that bows
		if (this.fore && this.lifted) {
			this.back = this.a.z < (this.back ? -0.7F : -1.3F);
		}
		float way = this.fore && !this.back ? 1.0F : -1.0F;
		float pitch = lean * (0.72F + 0.28F * straight) + heel * 0.62F + (this.fore ? 0.35F : -0.55F) * bent * 1.6F + fold * this.lays.toward(way, time) * (this.fore ? 1.35F : 0.35F);
		pitch += this.over.toward(Body.wrap(this.kept(this.flat(pitch, this.a.y, way), reach, way, (float) Math.atan2(this.a.z, this.a.y)) - pitch), time);
		this.q.set(up).rotateY(-yaw).rotateX(pitch);
		Vector3f ankleAt = this.b.set(this.cannon).rotate(this.q).add(hoofAt);
		// and the two above it reach from the hip to there
		this.a.set(ankleAt).sub(hipAt);
		float far = this.a.length();
		// close to straight the joint would snap open: the bones are let give a little instead, more the further it is asked
		float both = this.upper + this.lower;
		float nearly = both * 0.94F;
		float room = both - nearly;
		float reached = far > nearly ? nearly + room * (1.0F - (float) Math.exp((nearly - far) / room)) : far;
		this.strain = far / reached;
		float upper = this.upper * this.strain;
		float lower = this.lower * this.strain;
		Vector3f along = new Vector3f(this.a).normalize();
		// the joint bends in the plane the leg swings in, whichever way the leg itself lies in it
		Vector3f toward = new Vector3f(1.0F, 0.0F, 0.0F).rotate(body).cross(along).mul(this.fore ? 1.0F : -1.0F);
		// drawn up close and out to the side there is hardly such a plane, and what there is swings about
		float sure = toward.length();
		toward.normalize();
		// folded deep under a body that lies on it, the joint goes out to the side rather than into the ground
		float deep = Gait.smooth(far / both, 0.5F, 0.2F) * (this.fore ? 0.35F : 1.05F);
		if (deep > 0.0F) {
			toward.rotateAxis(deep * this.side * (this.fore ? 1.0F : -1.0F), along.x, along.y, along.z).normalize();
		}
		float down = (upper * upper - lower * lower + far * far) / (2.0F * far);
		float out = (float) Math.sqrt(Math.max(0.0F, upper * upper - down * down));
		this.swing(toward, along, body, sure);
		this.clear(toward, along, this.floor + STOUT - hipAt.y - along.y * down, out);
		this.points.set(toward).rotate(new Quaternionf(body).conjugate());
		Vector3f kneeAt = new Vector3f(hipAt).add(new Vector3f(along).mul(down)).add(new Vector3f(toward).mul(out));
		this.give(pose, this.knee);
		this.give(pose, this.kneeHalf);
		this.give(pose, this.ankle);
		this.give(pose, this.ankleHalf);
		Vector3f across = new Vector3f(along).cross(toward);
		this.r.set(this.upperRest).conjugate();
		pose.face(this.hip, laid(new Vector3f(kneeAt).sub(hipAt), across, this.q).mul(this.r));
		this.r.set(this.lowerRest).conjugate();
		pose.face(this.knee, laid(new Vector3f(ankleAt).sub(kneeAt), across, this.q).mul(this.r));
		this.r.set(this.cannonRest).conjugate();
		Quaternionf hoofWay = new Quaternionf(pose.way[this.hoof]);
		pose.carry(this.ankle);
		Vector3f cannonWay = new Vector3f(hoofAt).sub(pose.at[this.ankle]);
		pose.face(this.ankle, laid(cannonWay, across, this.q).mul(this.r));
		pose.face(this.hoof, hoofWay);
		// the flesh over a bent joint goes halfway with each side of it
		this.half(pose, this.kneeHalf, this.hip, this.knee, across, UPPER_BENT);
		this.half(pose, this.ankleHalf, this.knee, this.ankle, across, LOWER_BENT);
	}

	/** Brings the way the joint points round the leg by as little as keeps the joint from going into the ground. */
	private void clear(final Vector3f toward, final Vector3f along, final float need, final float out) {
		Vector3f round = new Vector3f(along).cross(toward);
		float most = (float) Math.hypot(toward.y, round.y) * out;
		if (most < 0.05F || toward.y * out >= need) {
			return;
		}
		float highest = (float) Math.atan2(round.y, toward.y);
		float within = (float) Math.acos(Math.clamp(need / most, -1.0F, 1.0F));
		toward.rotateAxis(Math.copySign(Math.max(0.0F, Math.abs(highest) - within), highest), along.x, along.y, along.z).normalize();
	}

	/** Lets the way the joint points come round no faster than a joint can, and slower the less sure the leg is of it. */
	private void swing(final Vector3f toward, final Vector3f along, final Quaternionf body, final float sure) {
		if (this.points.lengthSquared() > 0.5F) {
			Vector3f was = new Vector3f(this.points).rotate(body);
			was.sub(new Vector3f(along).mul(was.dot(along)));
			if (was.lengthSquared() > 1.0E-4F) {
				was.normalize();
				float round = (float) Math.atan2(new Vector3f(was).cross(toward).dot(along), was.dot(toward));
				float most = SWINGS * Math.clamp(sure * 1.8F, 0.12F, 1.0F);
				toward.set(was).rotateAxis(Math.clamp(round, -most, most), along.x, along.y, along.z).normalize();
			}
		}
	}

	/**
	 * Turns a joint halfway between the bones on either side of it, about the way the joint bends. Folded past a half turn
	 * there are two such ways, and it is the one nearer to {@code middle}, how it is commonly bent.
	 */
	private void half(final Pose pose, final int joint, final int above, final int below, final Vector3f across, final float middle) {
		Quaternionf between = new Quaternionf(pose.way[below]).mul(new Quaternionf(pose.way[above]).conjugate());
		float round = (float) (Math.PI * 2.0);
		float bend = 2.0F * (float) Math.atan2(between.x * across.x + between.y * across.y + between.z * across.z, between.w);
		bend += round * Math.round((middle - bend) / round);
		Quaternionf rest = new Quaternionf().rotationAxis(-bend, across).mul(between);
		Quaternionf way = new Quaternionf().rotationAxis(bend * 0.5F, across).mul(new Quaternionf().slerp(rest, 0.5F)).mul(pose.way[above]);
		pose.face(joint, way);
	}

	/** Brought down close over its foot, the last bone is laid along the ground rather than stood up past the joint the leg hangs by. */
	private float flat(final float pitch, final float height, final float way) {
		float own = (float) Math.atan2(this.cannon.z, this.cannon.y);
		float room = (height - UNDER) / this.cannon.length();
		// with room to spare it may lean the other way, the further the more there is
		float least = room > 1.0F ? (1.0F - room) * 4.0F : (float) Math.acos(Math.max(0.0F, room));
		return way * (pitch + own) >= least ? pitch : way * least - own;
	}

	/**
	 * Folded deep, the ankle must not come up through the joint the leg hangs by, or the bones above it would turn over in
	 * an instant: the last bone is laid over ahead of the leg, or for a hind leg behind it, as far as keeps the two apart.
	 */
	private float kept(final float pitch, final float reach, final float way, final float lean) {
		float last = this.cannon.length();
		float own = (float) Math.atan2(this.cannon.z, this.cannon.y);
		float near = last + CLOSEST;
		float least;
		if (reach >= near) {
			least = -1.4F * (reach - near) / 0.8F;
		} else {
			least = (float) Math.acos(Math.clamp((last * last + reach * reach - CLOSEST * CLOSEST) / (2.0F * last * Math.max(reach, 0.05F)), -1.0F, 1.0F));
		}
		float past = way * (pitch + own - lean);
		return past >= least ? pitch : lean - own + way * least;
	}

	private void give(final Pose pose, final int joint) {
		pose.shift[joint].set(this.bones.rest(joint)).sub(this.bones.rest(this.bones.parent(joint))).mul(this.strain - 1.0F);
	}

	int hoof() {
		return this.hoof;
	}

	int hip() {
		return this.hip;
	}

	int knee() {
		return this.knee;
	}

	Skeleton bones() {
		return this.bones;
	}
}
