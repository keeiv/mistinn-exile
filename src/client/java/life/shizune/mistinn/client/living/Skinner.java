package life.shizune.mistinn.client.living;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Lays a hide over its bones and hands it to the game. Every bone comes as twelve numbers, a three by four matrix by rows
 * from where it lay at rest to where it is now; each point is carried by the blend of the bones it follows. Every face is
 * lit flat, by the way it lies once it has been carried there, as the faces of all the world's creatures are.
 */
public final class Skinner {
	/** How many numbers a bone comes as. */
	public static final int BONE = 12;
	/** How far every face is taken to look up toward the light: a flank as tall as a house is not left as dark as a cow's. */
	private static final float LEAN = 0.35F;
	/** Faces lit by this lamp are the sails, which are not drawn right before the eyes of someone they have been folded over. */
	public static final int SAILS = 11;
	private static final float NEAR = 1.7F;

	private Skinner() {
	}

	/** Carries every point of the hide by its bones, into {@code at}. */
	public static void lay(final Skin skin, final float[] bones, final float[] at) {
		float[] rest = skin.at();
		byte[] follows = skin.bones();
		float[] weights = skin.weights();
		int points = skin.points();
		for (int i = 0; i < points; i++) {
			int p = i * 3;
			int w = i * 4;
			int b = (follows[w] & 0xFF) * BONE;
			float share = weights[w];
			float m00 = bones[b] * share;
			float m01 = bones[b + 1] * share;
			float m02 = bones[b + 2] * share;
			float m03 = bones[b + 3] * share;
			float m10 = bones[b + 4] * share;
			float m11 = bones[b + 5] * share;
			float m12 = bones[b + 6] * share;
			float m13 = bones[b + 7] * share;
			float m20 = bones[b + 8] * share;
			float m21 = bones[b + 9] * share;
			float m22 = bones[b + 10] * share;
			float m23 = bones[b + 11] * share;
			for (int k = 1; k < 4; k++) {
				share = weights[w + k];
				if (share <= 0.0F) {
					break;
				}
				b = (follows[w + k] & 0xFF) * BONE;
				m00 += bones[b] * share;
				m01 += bones[b + 1] * share;
				m02 += bones[b + 2] * share;
				m03 += bones[b + 3] * share;
				m10 += bones[b + 4] * share;
				m11 += bones[b + 5] * share;
				m12 += bones[b + 6] * share;
				m13 += bones[b + 7] * share;
				m20 += bones[b + 8] * share;
				m21 += bones[b + 9] * share;
				m22 += bones[b + 10] * share;
				m23 += bones[b + 11] * share;
			}
			float x = rest[p];
			float y = rest[p + 1];
			float z = rest[p + 2];
			at[p] = m00 * x + m01 * y + m02 * z + m03;
			at[p + 1] = m10 * x + m11 * y + m12 * z + m13;
			at[p + 2] = m20 * x + m21 * y + m22 * z + m23;
		}
	}

	/** Blends the light over each bone (block then sky, 0 to 240) over the hide, as the game packs it. */
	public static void light(final Skin skin, final float[] lamps, final int[] into) {
		byte[] follows = skin.bones();
		float[] weights = skin.weights();
		for (int i = 0; i < into.length; i++) {
			float block = 0.0F;
			float sky = 0.0F;
			for (int k = i * 4; k < i * 4 + 4 && weights[k] > 0.0F; k++) {
				int bone = (follows[k] & 0xFF) * 2;
				block += lamps[bone] * weights[k];
				sky += lamps[bone + 1] * weights[k];
			}
			into[i] = (int) block | (int) sky << 16;
		}
	}

	/** Draws a hide already laid: each point's own light, its paint toned down by this much, and only the groups of faces whose bit is set. */
	public static void draw(final Skin skin, final float[] at, final int[] light, final long groups, final int tone, final int overlay,
		final PoseStack.Pose pose, final VertexConsumer into) {
		Matrix4f turn = pose.pose();
		float a00 = turn.m00();
		float a01 = turn.m10();
		float a02 = turn.m20();
		float a03 = turn.m30();
		float a10 = turn.m01();
		float a11 = turn.m11();
		float a12 = turn.m21();
		float a13 = turn.m31();
		float a20 = turn.m02();
		float a21 = turn.m12();
		float a22 = turn.m22();
		float a23 = turn.m32();
		int[] corners = skin.corners();
		float[] uv = skin.uv();
		byte[] group = skin.group();
		byte[] lamp = skin.lamp();
		for (int f = 0; f < skin.faces(); f++) {
			if ((groups >> group[f] & 1L) == 0L || lamp[f] == SAILS && close(at, corners, f * 4, turn)) {
				continue;
			}
			int first = f * 4;
			int p0 = corners[first] * 3;
			int p1 = corners[first + 1] * 3;
			int p2 = corners[first + 2] * 3;
			int p3 = corners[first + 3] * 3;
			// across both diagonals, so that a face bent out of flat is still lit by the whole of it
			float ux = at[p2] - at[p0];
			float uy = at[p2 + 1] - at[p0 + 1];
			float uz = at[p2 + 2] - at[p0 + 2];
			float vx = at[p3] - at[p1];
			float vy = at[p3 + 1] - at[p1 + 1];
			float vz = at[p3 + 2] - at[p1 + 2];
			float lx = uy * vz - uz * vy;
			float ly = uz * vx - ux * vz;
			float lz = ux * vy - uy * vx;
			float length = (float) Math.sqrt(lx * lx + ly * ly + lz * lz);
			float over = length < 1.0E-9F ? 0.0F : 1.0F / length;
			lx *= over;
			ly = ly * over + LEAN;
			lz *= over;
			over = 1.0F / (float) Math.sqrt(Math.max(1.0E-6F, lx * lx + ly * ly + lz * lz));
			lx *= over;
			ly *= over;
			lz *= over;
			float nx = a00 * lx + a01 * ly + a02 * lz;
			float ny = a10 * lx + a11 * ly + a12 * lz;
			float nz = a20 * lx + a21 * ly + a22 * lz;
			for (int c = first; c < first + 4; c++) {
				int i = corners[c];
				int p = i * 3;
				float x = at[p];
				float y = at[p + 1];
				float z = at[p + 2];
				into.addVertex(a00 * x + a01 * y + a02 * z + a03, a10 * x + a11 * y + a12 * z + a13, a20 * x + a21 * y + a22 * z + a23, tone, uv[c * 2], uv[c * 2 + 1],
					overlay, light[i], nx, ny, nz);
			}
		}
	}

	/** Draws what shines on a hide already laid: only the faces that have a lamp, each as bright as its lamp burns. */
	public static void glow(final Skin skin, final float[] at, final float[] lamps, final long groups, final int overlay, final int light, final PoseStack.Pose pose,
		final VertexConsumer into) {
		Matrix4f turn = pose.pose();
		Vector3f point = new Vector3f();
		int[] corners = skin.corners();
		float[] uv = skin.uv();
		for (int f = 0; f < skin.faces(); f++) {
			int lamp = skin.lamp()[f];
			if (lamp == 0 || lamp >= lamps.length || lamps[lamp] < 0.02F || (groups >> skin.group()[f] & 1L) == 0L || lamp == SAILS && close(at, corners, f * 4, turn)) {
				continue;
			}
			int colour = (int) (Math.min(1.0F, lamps[lamp]) * 255.0F) << 24 | 0xFFFFFF;
			for (int c = f * 4; c < f * 4 + 4; c++) {
				int p = corners[c] * 3;
				turn.transformPosition(at[p], at[p + 1], at[p + 2], point);
				into.addVertex(point.x, point.y, point.z, colour, uv[c * 2], uv[c * 2 + 1], overlay, light, 0.0F, 1.0F, 0.0F);
			}
		}
	}

	/** Whether the middle of a face is right before the eyes. */
	private static boolean close(final float[] at, final int[] corners, final int first, final Matrix4f turn) {
		float x = 0.0F;
		float y = 0.0F;
		float z = 0.0F;
		for (int c = first; c < first + 4; c++) {
			x += at[corners[c] * 3] * 0.25F;
			y += at[corners[c] * 3 + 1] * 0.25F;
			z += at[corners[c] * 3 + 2] * 0.25F;
		}
		return turn.transformPosition(x, y, z, new Vector3f()).lengthSquared() < NEAR * NEAR;
	}
}
