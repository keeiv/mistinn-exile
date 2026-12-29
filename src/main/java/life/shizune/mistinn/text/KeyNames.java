package life.shizune.mistinn.text;

import java.util.Arrays;
import java.util.Map;
import java.util.stream.Stream;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/**
 * The lines that tell a hunter which key to press. Each names the key it is on for that hunter, who may have moved it,
 * and not the letter it was once given.
 */
public final class KeyNames {
	private static final String RESCUE = "key.mistinn.rescue";
	private static final String DRAG = "key.mistinn.drag";
	private static final String WHEEL = "key.mistinn.quick_use";
	private static final String MAP = "key.mistinn.map";
	private static final String CHART = "key.mistinn.skill_chart";
	private static final String ZOOM = "key.mistinn.minimap_zoom";
	private static final String JOURNAL = "key.mistinn.journal";
	private static final String ADVANCEMENTS = "key.advancements";

	/** Each line with keys in it, and the keys in the order of its places, after whatever else it is told. */
	public static final Map<String, String[]> LINES = Map.ofEntries(
		line("settings.mistinn.developer.tooltip", "key.mistinn.thoughts"),
		line("notice.mistinn.heading", "key.chat"),
		line("notice.mistinn.downed", RESCUE, DRAG),
		line("notice.mistinn.quick", WHEEL, "key.mistinn.guide"),
		line("notice.mistinn.controls", WHEEL, "key.swapOffhand", "key.drop"),
		line("notice.mistinn.pings", "key.mistinn.ping"),
		line("notice.mistinn.terra", MAP, ZOOM),
		line("notice.mistinn.achievement_tabs", ADVANCEMENTS),
		line("notice.mistinn.lining", CHART),
		line("message.mistinn.down.fell", RESCUE, DRAG),
		line("message.mistinn.down.fell_second", RESCUE, DRAG),
		line("hud.mistinn.down.wait", RESCUE, DRAG),
		line("staff.mistinn.quartermaster.grid.0", "key.inventory"),
		line("staff.mistinn.quartermaster.grid.1", "key.drop"),
		line("staff.mistinn.archivist.achievements.0", ADVANCEMENTS),
		line("staff.mistinn.archivist.map.0", ZOOM, MAP),
		line("staff.mistinn.archivist.map.1", JOURNAL),
		line("epic.mistinn.step.fog_wall.hint", MAP),
		line("item.mistinn.hunter_guide.page.9", ZOOM, MAP),
		line("item.mistinn.hunter_guide.page.10", CHART),
		line("item.mistinn.hunter_guide.page.38", MAP),
		line("item.mistinn.hunter_guide.page.54", "key.mistinn.parry"),
		line("item.mistinn.hunter_guide.page.62.epic", MAP),
		line("item.mistinn.hunter_guide.page.64", "key.mistinn.skytow"),
		line("item.mistinn.hunter_guide.page.77", "key.mistinn.parry", "key.sneak"),
		line("item.mistinn.hunter_guide.page.89", "key.mistinn.ping"),
		line("tooltip.mistinn.bow.step", "key.mistinn.roll"),
		line("tooltip.mistinn.bow.volley", "key.attack"),
		line("tooltip.mistinn.bow.leap", "key.mistinn.skytow"),
		line("tooltip.mistinn.bow.string", "key.mistinn.parry"),
		line("tooltip.mistinn.flow.steps", "key.mistinn.parry"),
		line("tooltip.mistinn.flow.sheathe", "key.sneak"));

	private KeyNames() {
	}

	private static Map.Entry<String, String[]> line(final String text, final String... keys) {
		return Map.entry(text, keys);
	}

	/** This line, told {@code first} and then the names of its keys. */
	public static MutableComponent say(final String text, final Object... first) {
		Stream<Object> keys = Arrays.stream(LINES.getOrDefault(text, new String[0])).map(Component::keybind);
		return Component.translatable(text, Stream.concat(Arrays.stream(first), keys).toArray());
	}
}
