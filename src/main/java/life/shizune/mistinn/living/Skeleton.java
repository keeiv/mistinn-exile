package life.shizune.mistinn.living;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.joml.Vector3f;

/** The joints of a creature as they lie at rest, each after the one it hangs from. */
public final class Skeleton {
	private final String[] names;
	private final int[] parents;
	private final Vector3f[] rest;

	private Skeleton(final List<String> names, final List<Integer> parents, final List<Vector3f> rest) {
		this.names = names.toArray(String[]::new);
		this.parents = parents.stream().mapToInt(Integer::intValue).toArray();
		this.rest = rest.toArray(Vector3f[]::new);
	}

	/** Reads one from the mod's own files. */
	public static Skeleton of(final String name) {
		String path = "/data/mistinn/bodies/" + name + ".bones";
		try (InputStream in = Skeleton.class.getResourceAsStream(path)) {
			if (in == null) {
				throw new IllegalStateException("no bones at " + path);
			}
			return read(new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8)));
		} catch (IOException e) {
			throw new IllegalStateException("bones unreadable at " + path, e);
		}
	}

	private static Skeleton read(final BufferedReader lines) throws IOException {
		List<String> names = new ArrayList<>();
		List<Integer> parents = new ArrayList<>();
		List<Vector3f> rest = new ArrayList<>();
		for (String line = lines.readLine(); line != null; line = lines.readLine()) {
			if (line.isBlank() || line.startsWith("#")) {
				continue;
			}
			String[] word = line.trim().split("\\s+");
			int parent = names.indexOf(word[1]);
			if (parent < 0 && !names.isEmpty()) {
				throw new IOException(word[0] + " hangs from " + word[1] + ", which is not above it");
			}
			names.add(word[0]);
			parents.add(parent);
			rest.add(new Vector3f(Float.parseFloat(word[2]), Float.parseFloat(word[3]), Float.parseFloat(word[4])));
		}
		return new Skeleton(names, parents, rest);
	}

	public int size() {
		return this.names.length;
	}

	/** The place of a joint by its name. */
	public int find(final String name) {
		for (int i = 0; i < this.names.length; i++) {
			if (this.names[i].equals(name)) {
				return i;
			}
		}
		throw new IllegalArgumentException("no joint called " + name);
	}

	public boolean has(final String name) {
		return List.of(this.names).contains(name);
	}

	public String name(final int joint) {
		return this.names[joint];
	}

	/** The joint this one hangs from; below nothing for the first. */
	public int parent(final int joint) {
		return this.parents[joint];
	}

	/** Where a joint lies at rest. */
	public Vector3f rest(final int joint) {
		return this.rest[joint];
	}
}
