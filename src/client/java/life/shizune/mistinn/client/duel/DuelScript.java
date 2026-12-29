package life.shizune.mistinn.client.duel;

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
import java.util.concurrent.ConcurrentHashMap;
import life.shizune.mistinn.Mistinn;

/**
 * 分鏡表: what an opening does beside its clips, read from {@code assets/mistinn/anim/duel/<id>/script.json}:
 * how long it runs, when the hunter's blade is drawn and what they carried let go, the sounds and puffs of smoke on their
 * ticks, and the words that come up. Written by the same take that bakes the clips, so every time agrees.
 */
public final class DuelScript {
	/** Something that happens on one tick: a sound, or a puff, at one of the opening's places. */
	public record Cue(int tick, String kind, String what, String at, float volume, float pitch) {
	}

	/** Words on screen between two ticks: the pretext's caption, or the other's name. */
	public record Card(int from, int to, String key, String style) {
	}

	private static final DuelScript EMPTY = new DuelScript(1, 0, 0, false, "mistinn:lamp_oil", List.of(), List.of(), List.of(), false, false);
	private static final Map<String, DuelScript> CACHE = new ConcurrentHashMap<>();

	public final int length;
	/** The tick the blade is in the hunter's hand from, and the tick what they carried leaves the other hand. */
	public final int draw;
	public final int drop;
	/** Whether the hunter draws the way their weapon is drawn ({@link DuelDraw}), rather than in a blow of the opening's own. */
	public final boolean draws;
	/** What the hunter carries in the other hand until then: an item's id. */
	public final String carry;
	public final List<Cue> cues;
	public final List<Card> cards;
	/** The ticks on which the view cuts: the camera does not glide across them. */
	public final List<Integer> cuts;
	/** Whether the other goes through it by itself, in the world, and whether the hunter only lies where they are put. */
	public final boolean itself;
	public final boolean lies;

	private DuelScript(final int length, final int draw, final int drop, final boolean draws, final String carry, final List<Cue> cues, final List<Card> cards,
		final List<Integer> cuts, final boolean itself, final boolean lies) {
		this.length = length;
		this.draw = draw;
		this.drop = drop;
		this.draws = draws;
		this.carry = carry;
		this.cues = cues;
		this.cards = cards;
		this.cuts = cuts;
		this.itself = itself;
		this.lies = lies;
	}

	public static DuelScript get(final String id) {
		return CACHE.computeIfAbsent(id, DuelScript::load);
	}

	private static DuelScript load(final String id) {
		String path = "/assets/mistinn/anim/duel/" + id + "/script.json";
		try (InputStream in = DuelScript.class.getResourceAsStream(path)) {
			if (in == null) {
				Mistinn.LOGGER.error("Missing opening script {}", path);
				return EMPTY;
			}
			try (Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
				JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
				List<Cue> cues = new ArrayList<>();
				for (JsonElement each : array(json, "cues")) {
					JsonObject cue = each.getAsJsonObject();
					cues.add(new Cue(cue.get("tick").getAsInt(), cue.get("kind").getAsString(), cue.get("what").getAsString(), cue.get("at").getAsString(),
						cue.has("volume") ? cue.get("volume").getAsFloat() : 1.0F, cue.has("pitch") ? cue.get("pitch").getAsFloat() : 1.0F));
				}
				List<Card> cards = new ArrayList<>();
				for (JsonElement each : array(json, "cards")) {
					JsonObject card = each.getAsJsonObject();
					cards.add(new Card(card.get("from").getAsInt(), card.get("to").getAsInt(), card.get("key").getAsString(), card.get("style").getAsString()));
				}
				List<Integer> cuts = new ArrayList<>();
				for (JsonElement each : array(json, "cuts")) {
					cuts.add(each.getAsInt());
				}
				return new DuelScript(json.get("length").getAsInt(), json.get("draw").getAsInt(), json.get("drop").getAsInt(), flag(json, "draws"),
					json.has("carry") ? json.get("carry").getAsString() : EMPTY.carry, List.copyOf(cues), List.copyOf(cards), List.copyOf(cuts),
					flag(json, "itself"), flag(json, "lies"));
			}
		} catch (IOException | RuntimeException e) {
			Mistinn.LOGGER.error("Broken opening script {}", path, e);
			return EMPTY;
		}
	}

	private static boolean flag(final JsonObject json, final String name) {
		return json.has(name) && json.get(name).getAsBoolean();
	}

	private static JsonArray array(final JsonObject json, final String name) {
		return json.has(name) ? json.getAsJsonArray(name) : new JsonArray();
	}
}
