package life.shizune.mistinn.client.anim;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import life.shizune.mistinn.client.mixin.ModelPartAccessor;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.core.Direction;

/**
 * 屈膝: the game's legs are one straight box each. For a body that sits with them folded, a leg is cut in two at the knee, whatever it
 * is a leg of: skin, trousers or armour, each keeping its own picture. The halves are made once a model, hang on the leg as
 * parts of their own and stay out of sight until it bends.
 */
public final class LegBend {
	private static final String THIGH = "mistinn_thigh";
	private static final String SHIN = "mistinn_shin";
	private static final Set<Direction> CAP = EnumSet.of(Direction.UP);
	private static final Set<Direction> OPEN = EnumSet.complementOf(EnumSet.of(Direction.UP));

	private LegBend() {
	}

	/** Bends a leg at the knee, the foot going back, by this many radians. */
	public static void bend(final ModelPart leg, final float by) {
		half(leg, by);
		for (Map.Entry<String, ModelPart> worn : List.copyOf(children(leg).entrySet())) {
			if (!worn.getKey().equals(THIGH) && !worn.getKey().equals(SHIN)) {
				half(worn.getValue(), by);
			}
		}
	}

	/** A leg in one piece again, as the game has it. */
	public static void straighten(final ModelPart leg) {
		if (!whole(leg)) {
			return;
		}
		for (ModelPart worn : children(leg).values()) {
			whole(worn);
		}
	}

	private static boolean whole(final ModelPart part) {
		ModelPart shin = children(part).get(SHIN);
		if (shin == null || !shin.visible) {
			return false;
		}
		part.skipDraw = false;
		shin.visible = false;
		children(part).get(THIGH).visible = false;
		return true;
	}

	private static void half(final ModelPart part, final float by) {
		Map<String, ModelPart> children = children(part);
		if (!children.containsKey(SHIN)) {
			cut(part, children);
		}
		part.skipDraw = true;
		children.get(THIGH).visible = true;
		ModelPart shin = children.get(SHIN);
		shin.visible = true;
		shin.xRot = by;
	}

	private static void cut(final ModelPart part, final Map<String, ModelPart> children) {
		List<ModelPart.Cube> thigh = new ArrayList<>();
		List<ModelPart.Cube> shin = new ArrayList<>();
		float knee = 6.0F;
		for (ModelPart.Cube cube : ((ModelPartAccessor) (Object) part).mistinn$cubes()) {
			if (cube.polygons.length < Direction.values().length || cube.maxY - cube.minY < 2.0F) {
				thigh.add(cube);
				continue;
			}
			Box box = Box.of(cube);
			int half = Math.round((cube.maxY - cube.minY) / 2.0F);
			knee = cube.minY + half;
			// the cut ends are closed with a piece of the front, the sole keeps its own
			thigh.add(box.piece(0, 0, cube.minY, half, OPEN));
			thigh.add(box.piece(-box.deep(), half, cube.minY, half, CAP));
			shin.add(box.piece(0, half, 0.0F, half, OPEN));
			shin.add(box.piece(0, 0, 0.0F, half, CAP));
		}
		children.put(THIGH, new ModelPart(thigh, Map.of()));
		ModelPart lower = new ModelPart(shin, Map.of());
		lower.setPos(0.0F, knee, 0.0F);
		children.put(SHIN, lower);
	}

	private static Map<String, ModelPart> children(final ModelPart part) {
		return ((ModelPartAccessor) (Object) part).mistinn$children();
	}

	/** How a box was made, read back from its faces: where its picture begins, how large that is, and how far it is grown. */
	private record Box(ModelPart.Cube cube, int u, int v, float growX, float growY, float growZ, boolean mirror, float wide, float high) {
		static Box of(final ModelPart.Cube cube) {
			float width = cube.maxX - cube.minX;
			float height = cube.maxY - cube.minY;
			float[] top = span(cube.polygons[0]);
			float[] side = span(cube.polygons[2]);
			float wide = width / (top[1] - top[0]);
			float high = height / (side[3] - side[2]);
			float x = Float.MAX_VALUE;
			float y = Float.MAX_VALUE;
			float z = Float.MAX_VALUE;
			for (ModelPart.Polygon face : cube.polygons) {
				for (ModelPart.Vertex corner : face.vertices()) {
					x = Math.min(x, corner.x());
					y = Math.min(y, corner.y());
					z = Math.min(z, corner.z());
				}
			}
			// a mirrored box has its west side looking east
			boolean mirror = cube.polygons[2].normal().x() > 0.0F;
			return new Box(cube, Math.round(side[0] * wide), Math.round(top[2] * high), cube.minX - x, cube.minY - y, cube.minZ - z, mirror, wide, high);
		}

		private static float[] span(final ModelPart.Polygon face) {
			float[] span = {Float.MAX_VALUE, -Float.MAX_VALUE, Float.MAX_VALUE, -Float.MAX_VALUE};
			for (ModelPart.Vertex corner : face.vertices()) {
				span[0] = Math.min(span[0], corner.u());
				span[1] = Math.max(span[1], corner.u());
				span[2] = Math.min(span[2], corner.v());
				span[3] = Math.max(span[3], corner.v());
			}
			return span;
		}

		int deep() {
			return Math.round(this.cube.maxZ - this.cube.minZ);
		}

		ModelPart.Cube piece(final int du, final int dv, final float from, final int height, final Set<Direction> faces) {
			return new ModelPart.Cube(this.u + du, this.v + dv, this.cube.minX, from, this.cube.minZ, this.cube.maxX - this.cube.minX, height, this.cube.maxZ - this.cube.minZ,
				this.growX, this.growY, this.growZ, this.mirror, this.wide, this.high, faces);
		}
	}
}
