package life.shizune.mistinn.client.gear;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;

/**
 * 胸掛模型: the chest rigs modelled in Blockbench, read from {@code assets/mistinn/geometry/rig/}. Each file
 * is the rig's boxes as exported from its model, already in the game's model space (y down from the
 * neck, the wearer's right toward -x), in parts: {@code main} for the rig itself and {@code over} for
 * what runs up over the shoulders. A modelled rig is drawn on the body and let out over a chestplate.
 */
final class RigShapes {
	private static final String FOLDER = "/assets/mistinn/geometry/rig/";

	private RigShapes() {
	}

	/** The rig's modelled shape, if it has one: the parsed file, or null for a rig still built in code. */
	static @Nullable JsonObject read(final String name) {
		InputStream in = RigShapes.class.getResourceAsStream(FOLDER + name + ".json");
		if (in == null) {
			return null;
		}
		try (Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
			return JsonParser.parseReader(reader).getAsJsonObject();
		} catch (IOException | RuntimeException e) {
			throw new IllegalStateException("chest rig model " + name + " cannot be read", e);
		}
	}

	/** Builds the modelled rig's parts under the given rig part. */
	static void build(final PartDefinition rig, final JsonObject shape) {
		for (Map.Entry<String, JsonElement> part : shape.getAsJsonObject("parts").entrySet()) {
			CubeListBuilder cubes = CubeListBuilder.create();
			List<JsonObject> turned = new ArrayList<>();
			for (JsonElement element : part.getValue().getAsJsonArray()) {
				JsonObject box = element.getAsJsonObject();
				if (box.has("rotation")) {
					turned.add(box);
				} else {
					add(cubes, box, 0.0F, 0.0F, 0.0F);
				}
			}
			PartDefinition built = rig.addOrReplaceChild(part.getKey(), cubes, PartPose.ZERO);
			for (JsonObject box : turned) {
				// a turned box gets a part of its own, turned about its pivot
				JsonArray pivot = box.getAsJsonArray("pivot");
				JsonArray rotation = box.getAsJsonArray("rotation");
				float px = pivot.get(0).getAsFloat();
				float py = pivot.get(1).getAsFloat();
				float pz = pivot.get(2).getAsFloat();
				built.addOrReplaceChild(box.get("name").getAsString(), add(CubeListBuilder.create(), box, px, py, pz), PartPose.offsetAndRotation(px, py, pz,
					rotation.get(0).getAsFloat() * Mth.DEG_TO_RAD, rotation.get(1).getAsFloat() * Mth.DEG_TO_RAD, rotation.get(2).getAsFloat() * Mth.DEG_TO_RAD));
			}
		}
	}

	/** Adds one box, placed relative to the given point. */
	private static CubeListBuilder add(final CubeListBuilder cubes, final JsonObject box, final float x, final float y, final float z) {
		JsonArray from = box.getAsJsonArray("from");
		JsonArray size = box.getAsJsonArray("size");
		JsonArray uv = box.getAsJsonArray("uv");
		float inflate = box.has("inflate") ? box.get("inflate").getAsFloat() : 0.0F;
		return cubes.texOffs(uv.get(0).getAsInt(), uv.get(1).getAsInt()).addBox(from.get(0).getAsFloat() - x, from.get(1).getAsFloat() - y, from.get(2).getAsFloat() - z,
			size.get(0).getAsFloat(), size.get(1).getAsFloat(), size.get(2).getAsFloat(), new CubeDeformation(inflate));
	}
}
