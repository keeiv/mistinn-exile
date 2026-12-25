package life.shizune.mistinn.client.still;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import life.shizune.mistinn.Mistinn;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.Mth;

/**
 * The hand on the plain, made of those who stood there: a wrist, a palm and five fingers of three joints. Its shape is
 * read from {@code geometry/still_hand.json}, the way it was built; its palm looks the way a body's face does.
 */
final class HandModel extends Model<HandModel.Grip> {
	static final String[] FINGERS = {"index", "middle", "ring", "little"};

	/**
	 * How it is held this frame: how far each finger is bent (0 straight, 1 shut), the thumb the same, how far the fingers
	 * are spread, how much of the first finger there is, and how far the wrist is bent toward the palm in degrees.
	 */
	record Grip(float index, float middle, float ring, float little, float thumb, float spread, float first, float wrist) {
	}

	private final ModelPart palm;
	private final ModelPart[][] fingers = new ModelPart[FINGERS.length][3];
	private final ModelPart[] thumb = new ModelPart[2];

	private HandModel(final ModelPart root, final Map<String, ModelPart> parts) {
		super(root, RenderTypes::entityCutout);
		this.palm = parts.get("palm");
		for (int i = 0; i < FINGERS.length; i++) {
			for (int joint = 0; joint < 3; joint++) {
				this.fingers[i][joint] = parts.get(FINGERS[i] + "_" + (joint + 1));
			}
		}
		this.thumb[0] = parts.get("thumb_1");
		this.thumb[1] = parts.get("thumb_2");
	}

	static HandModel load() {
		try (Reader in = new InputStreamReader(HandModel.class.getResourceAsStream("/assets/" + Mistinn.MOD_ID + "/geometry/still_hand.json"), StandardCharsets.UTF_8)) {
			JsonObject file = JsonParser.parseReader(in).getAsJsonObject();
			JsonArray size = file.getAsJsonArray("texture");
			MeshDefinition mesh = new MeshDefinition();
			Map<String, PartDefinition> made = new HashMap<>();
			Map<String, String> above = new HashMap<>();
			for (Map.Entry<String, JsonElement> entry : file.getAsJsonObject("parts").entrySet()) {
				JsonObject part = entry.getValue().getAsJsonObject();
				String parent = part.has("parent") && !part.get("parent").isJsonNull() ? part.get("parent").getAsString() : "";
				CubeListBuilder boxes = CubeListBuilder.create();
				for (JsonElement each : part.getAsJsonArray("boxes")) {
					JsonObject box = each.getAsJsonObject();
					float[] from = numbers(box.getAsJsonArray("from"));
					float[] wide = numbers(box.getAsJsonArray("size"));
					float[] uv = numbers(box.getAsJsonArray("uv"));
					boxes.texOffs((int) uv[0], (int) uv[1]).addBox(from[0], from[1], from[2], wide[0], wide[1], wide[2], new CubeDeformation(box.get("inflate").getAsFloat()));
				}
				float[] pivot = numbers(part.getAsJsonArray("pivot"));
				PartDefinition under = parent.isEmpty() ? mesh.getRoot() : made.get(parent);
				made.put(entry.getKey(), under.addOrReplaceChild(entry.getKey(), boxes, PartPose.offset(pivot[0], pivot[1], pivot[2])));
				above.put(entry.getKey(), parent);
			}
			ModelPart root = LayerDefinition.create(mesh, size.get(0).getAsInt(), size.get(1).getAsInt()).bakeRoot();
			Map<String, ModelPart> parts = new HashMap<>();
			// a part's own parent is always written before it
			for (String name : file.getAsJsonObject("parts").keySet()) {
				String parent = above.get(name);
				parts.put(name, (parent.isEmpty() ? root : parts.get(parent)).getChild(name));
			}
			return new HandModel(root, parts);
		} catch (final IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private static float[] numbers(final JsonArray from) {
		float[] out = new float[from.size()];
		for (int i = 0; i < out.length; i++) {
			out[i] = from.get(i).getAsFloat();
		}
		return out;
	}

	@Override
	public void setupAnim(final Grip grip) {
		super.setupAnim(grip);
		this.palm.xRot = grip.wrist * Mth.DEG_TO_RAD;
		float[] bent = {grip.index, grip.middle, grip.ring, grip.little};
		for (int i = 0; i < FINGERS.length; i++) {
			this.fingers[i][0].xRot = bent[i] * 1.35F;
			this.fingers[i][1].xRot = bent[i] * 1.65F;
			this.fingers[i][2].xRot = bent[i] * 1.15F;
			this.fingers[i][0].zRot = (i - 1.5F) * 0.16F * grip.spread * (this.fingers[0][0].x < this.fingers[3][0].x ? 1.0F : -1.0F);
			boolean there = i > 0 || grip.first > 0.02F;
			this.fingers[i][0].visible = there;
			float whole = i > 0 ? 1.0F : Math.max(0.02F, grip.first);
			this.fingers[i][0].xScale = whole;
			this.fingers[i][0].yScale = whole;
			this.fingers[i][0].zScale = whole;
		}
		float side = this.thumb[0].x < 0.0F ? 1.0F : -1.0F;
		this.thumb[0].yRot = side * grip.thumb * 0.9F;
		this.thumb[0].zRot = side * (0.35F * grip.thumb - 0.2F * grip.spread);
		this.thumb[1].zRot = side * grip.thumb * 0.8F;
	}
}
