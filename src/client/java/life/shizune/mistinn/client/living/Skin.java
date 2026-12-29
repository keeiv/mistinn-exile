package life.shizune.mistinn.client.living;

import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;

/**
 * One creature's hide, as it was built: its points at rest in metres (+Z ahead, +Y up, +X to the creature's left), up to four
 * bones each point follows, and the four-cornered faces between them. Faces belong to groups, so that a horn or a plate can
 * be left off once it is broken, and each may be lit from within by one of the creature's own lamps.
 */
public record Skin(int points, float[] at, byte[] bones, float[] weights, int faces, int[] corners, float[] uv, byte[] group, byte[] lamp) {
	private static final int MAGIC = 0x46535333;

	/** Reads one written by the sculpting tools: counts, then each table in turn, big-endian. */
	public static Skin read(final InputStream from) throws IOException {
		DataInputStream in = new DataInputStream(from);
		if (in.readInt() != MAGIC) {
			throw new IOException("not a hide");
		}
		int points = in.readInt();
		int faces = in.readInt();
		float[] at = floats(in, points * 3);
		byte[] bones = new byte[points * 4];
		in.readFully(bones);
		float[] weights = floats(in, points * 4);
		int[] corners = new int[faces * 4];
		for (int i = 0; i < corners.length; i++) {
			corners[i] = in.readInt();
		}
		float[] uv = floats(in, faces * 8);
		byte[] group = new byte[faces];
		in.readFully(group);
		byte[] lamp = new byte[faces];
		in.readFully(lamp);
		return new Skin(points, at, bones, weights, faces, corners, uv, group, lamp);
	}

	private static float[] floats(final DataInputStream in, final int count) throws IOException {
		float[] read = new float[count];
		for (int i = 0; i < count; i++) {
			read[i] = in.readFloat();
		}
		return read;
	}
}
