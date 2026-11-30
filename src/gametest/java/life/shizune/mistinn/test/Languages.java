package life.shizune.mistinn.test;

import java.util.List;
import net.minecraft.client.Minecraft;

/** Every language the mod is written in, as its resources hold them: the checks that text fits are run in each. */
final class Languages {
	private Languages() {
	}

	static List<String> codes(final Minecraft mc) {
		return mc.getResourceManager().listResources("lang", id -> id.getNamespace().equals(life.shizune.mistinn.Mistinn.MOD_ID)
			&& id.getPath().endsWith(".json")).keySet().stream()
			.map(id -> id.getPath().substring("lang/".length(), id.getPath().length() - ".json".length()))
			.sorted()
			.toList();
	}
}
