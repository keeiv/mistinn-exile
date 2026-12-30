package life.shizune.mistinn.client.living;

import java.util.Arrays;
import life.shizune.mistinn.living.Skeleton;
import org.joml.Vector3f;

/**
 * Fits the white dragon's hide to what it rests against. Only the points drawn this frame move. The next
 * frame starts afresh from the bones, and neither the reach of a blow nor the path of a foot depends on the camera.
 */
public final class DragonHide {
	final Skin skin;
	private final Skeleton bones;
	private final long[] visible;
	private final int[] joint;
	private final float[] lift;
	private final float[] span;
	private final int[] wings;
	private final int[] loose;
	private final float[] hand;

	private record Guard(int bone, float radius, boolean neck) {
	}

	private final Guard[] guard;
	private final Vector3f centre = new Vector3f();
	private final Vector3f across = new Vector3f();

	public DragonHide(final Skin skin, final Skeleton bones) {
		this.bones = bones;
		this.skin = skin;
		this.visible = new long[skin.points()];
		this.joint = new int[skin.bones().length];
		this.lift = new float[bones.size()];
		this.span = new float[skin.points()];
		this.hand = new float[skin.points()];
		int[] outer = new int[skin.points()];
		int count = 0;
		int[] free = new int[skin.points()];
		int ends = 0;
		for (int i = 0; i < skin.faces() * 4; i++) {
			this.visible[skin.corners()[i]] |= 1L << skin.group()[i / 4];
		}
		int head = bones.find("head");
		int ring = bones.find("ring");
		for (int i = 0; i < this.joint.length; i++) {
			int j = Byte.toUnsignedInt(skin.bones()[i]);
			String name = bones.name(j);
			// the eye, the jaw and the horns move with the skull and the iron stays in its ring
			this.joint[i] = switch (name) {
				case "jaw", "eye_l", "eye_r", "lid_l", "lid_r" -> head;
				case "iron" -> ring;
				default -> j;
			};
			if (skin.weights()[i] > 0.0F && this.span[i / 4] == 0.0F && (name.startsWith("wing") || name.startsWith("thumb")
				|| name.startsWith("sail") || name.startsWith("rag") || name.length() > 1 && name.startsWith("f") && Character.isDigit(name.charAt(1)))) {
				int p = i / 4;
				float x = skin.at()[p * 3];
				this.span[p] = Math.copySign(Math.clamp((Math.abs(x) - 1.5F) / 3.2F, 0.0F, 1.0F), x);
				if (this.span[p] != 0.0F) {
					outer[count++] = p;
					float dx = Math.abs(x) - 9.6F;
					float dz = skin.at()[p * 3 + 2] - 3.2F;
					this.hand[p] = Math.clamp((9.5F - (float) Math.sqrt(dx * dx + dz * dz)) / 7.5F, 0.55F, 1.0F);
				}
			}
		}
		this.wings = Arrays.copyOf(outer, count);
		for (int i = 0; i < skin.points(); i++) {
			String name = bones.name(this.joint[i * 4]);
			if (this.span[i] != 0.0F || name.startsWith("tail") || name.equals("ring")) {
				free[ends++] = i;
			}
		}
		this.loose = Arrays.copyOf(free, ends);
		this.guard = new Guard[] {
			new Guard(bones.find("chest"), 1.96F, false),
			new Guard(bones.find("back2"), 1.88F, false),
			new Guard(bones.find("back1"), 1.56F, false),
			new Guard(bones.find("loin2"), 1.38F, false),
			new Guard(bones.find("loin1"), 1.34F, false),
			new Guard(bones.find("pelvis"), 1.42F, false),
			new Guard(head, 1.34F, true),
			new Guard(bones.find("neck1"), 0.88F, true),
			new Guard(bones.find("neck2"), 0.88F, true),
			new Guard(bones.find("neck3"), 0.88F, true),
			new Guard(bones.find("neck4"), 0.88F, true),
			new Guard(bones.find("neck5"), 0.88F, true),
			new Guard(bones.find("neck6"), 0.88F, true),
			new Guard(bones.find("neck7"), 0.88F, true),
			new Guard(bones.find("neck8"), 0.88F, true),
			new Guard(bones.find("arm_l"), 1.2F, false),
			new Guard(bones.find("arm_r"), 1.2F, false),
			new Guard(bones.find("elbow_l"), 0.96F, false),
			new Guard(bones.find("elbow_r"), 0.96F, false),
			new Guard(bones.find("thigh_l"), 1.45F, false),
			new Guard(bones.find("thigh_r"), 1.45F, false)
		};
	}

	/** Makes room for the ribs and neck, then lifts each part by as much as its lowest visible point needs. */
	public void fit(final float[] at, final float[] pose, final long groups, final float floor) {
		this.open(at, pose, groups);
		Arrays.fill(this.lift, 0.0F);
		boolean rests = false;
		for (int i = 0; i < this.visible.length; i++) {
			float under = floor + 0.01F - at[i * 3 + 1];
			if (under > 0.0F && (this.visible[i] & groups) != 0L) {
				rests = true;
				for (int k = i * 4; k < i * 4 + 4 && this.skin.weights()[k] > 0.0F; k++) {
					int j = this.joint[k];
					this.lift[j] = Math.max(this.lift[j], under);
				}
			}
		}
		if (!rests) {
			return;
		}
		// let the lift run a little way up a finger or along the tail before laying the hide back over it
		for (int j = this.lift.length - 1; j > 0; j--) {
			int parent = this.bones.parent(j);
			this.lift[parent] = Math.max(this.lift[parent], this.lift[j] * 0.5F);
		}
		for (int j = 1; j < this.lift.length; j++) {
			this.lift[j] = Math.max(this.lift[j], this.lift[this.bones.parent(j)] * 0.5F);
		}
		for (int i = 0; i < this.visible.length; i++) {
			float rise = 0.0F;
			for (int k = i * 4; k < i * 4 + 4 && this.skin.weights()[k] > 0.0F; k++) {
				rise += this.lift[this.joint[k]] * this.skin.weights()[k];
			}
			at[i * 3 + 1] += rise;
		}
	}

	/** Bends the trailing edges and tail around the near face of a pillar or its broken stump. */
	public void pillar(final float[] at, final float x, final float z, final float top, final float half) {
		float distance = Math.max(Math.abs(x), Math.abs(z));
		if (distance < half || distance > 29.0F + half) {
			return;
		}
		// at a corner both faces take the fold, so that changing sides does not turn it inside out
		float dx = Math.copySign(Math.clamp(Math.abs(x / distance) * 5.0F - 4.0F, 0.0F, 1.0F), -x);
		float dz = Math.copySign(Math.clamp(Math.abs(z / distance) * 5.0F - 4.0F, 0.0F, 1.0F), -z);
		for (int p : this.loose) {
			int j = p * 3;
			float u = at[j] - x;
			float v = at[j + 2] - z;
			float above = (at[j + 1] - top - 0.25F) / 1.75F;
			float off = Math.max(Math.abs(u), Math.abs(v)) - half;
			if (off >= 3.5F || above >= 1.0F) {
				continue;
			}
			// leave some thickness in the fold, and ease it away above and beyond the stone
			float share = (1.0F - smooth(Math.max(above, (off - 0.55F) / 2.95F))) * 0.9F;
			float edge = half * 1.28F + 0.1F;
			float a = u + dx * share * Math.max(0.0F, edge - Math.copySign(1.0F, dx) * u);
			float b = v + dz * share * Math.max(0.0F, edge - Math.copySign(1.0F, dz) * v);
			// guide a long tip round the nearer corner when it reaches past the far face
			float nearest = Math.max(Math.abs(a), Math.abs(b));
			float room = Math.max(0.0F, half + 0.06F - nearest) * (1.0F - smooth(above));
			float factor = 1.0F + room / Math.max(nearest, 0.001F);
			at[j] = x + a * factor;
			at[j + 2] = z + b * factor;
		}
	}

	private static float smooth(final float fraction) {
		float f = Math.clamp(fraction, 0.0F, 1.0F);
		return f * f * (3.0F - 2.0F * f);
	}

	private void open(final float[] at, final float[] pose, final long groups) {
		int chest = this.guard[0].bone * Skinner.BONE;
		this.across.set(pose[chest], pose[chest + 4], pose[chest + 8]);
		if (this.across.lengthSquared() < 0.001F) {
			return;
		}
		this.across.normalize();
		// keep room for the low wing as the chest rolls past the hips
		float clearance = 1.7F + smooth(Math.abs(this.across.y) * 2.5F) * 0.48F;
		float left = 0.0F;
		float right = 0.0F;
		float palmLeft = 0.0F;
		float palmRight = 0.0F;
		for (Guard part : this.guard) {
			int j = part.bone;
			Vector3f rest = this.bones.rest(j);
			int k = j * Skinner.BONE;
			this.centre.set(pose[k] * rest.x + pose[k + 1] * rest.y + pose[k + 2] * rest.z + pose[k + 3],
				pose[k + 4] * rest.x + pose[k + 5] * rest.y + pose[k + 6] * rest.z + pose[k + 7],
				pose[k + 8] * rest.x + pose[k + 9] * rest.y + pose[k + 10] * rest.z + pose[k + 11]);
			float radius = part.radius;
			for (int p : this.wings) {
				float side = this.span[p];
				if (Math.abs(side) < 0.5F || (this.visible[p] & groups) == 0L) {
					continue;
				}
				float square = this.centre.distanceSquared(at[p * 3], at[p * 3 + 1], at[p * 3 + 2]);
				if (part.neck && this.hand[p] > 0.95F && square < 16.0F) {
					// the hands can close in front of the face, but neither should pass through it
					float out = this.across.dot(at[p * 3] - this.centre.x, at[p * 3 + 1] - this.centre.y, at[p * 3 + 2] - this.centre.z);
					float near = Math.clamp(1.5F - (square - out * out) / (radius * radius * 3.0F), 0.0F, 1.0F);
					float room = near * Math.clamp(4.0F - (float) Math.sqrt(square), 0.0F, 1.0F) * (radius - (side > 0 ? out : -out));
					if (side > 0.0F) {
						palmLeft = Math.max(palmLeft, room);
					} else {
						palmRight = Math.max(palmRight, room);
					}
				}
				if (square < radius * radius) {
					float give = Math.min(1.5F, (radius - (float) Math.sqrt(square)) * clearance);
					if (side > 0.0F) {
						left = Math.max(left, give);
					} else {
						right = Math.max(right, give);
					}
				}
			}
		}
		if (left + right + palmLeft + palmRight > 0.0F) {
			for (int i : this.wings) {
				float offset = this.span[i] * (this.span[i] > 0.0F ? Math.max(left, palmLeft * this.hand[i]) : Math.max(right, palmRight * this.hand[i]));
				at[i * 3] += offset * this.across.x;
				at[i * 3 + 1] += offset * this.across.y;
				at[i * 3 + 2] += offset * this.across.z;
			}
		}
	}
}
