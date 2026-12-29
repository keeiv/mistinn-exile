package life.shizune.mistinn.comrade;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import life.shizune.mistinn.Mistinn;
import net.minecraft.util.Mth;

/**
 * What of a take is no matter of how it looks: how long it lasts, and the ground it goes over, tick by tick. It is read out
 * of the very file the body is posed by, so that the feet and the ground never disagree.
 */
final class ComradeTake {
	private static final ComradeTake NONE = new ComradeTake(1.0F, new float[1], new float[1], new float[1], new int[1]);
	private static final Map<String, ComradeTake> ALL = new ConcurrentHashMap<>();
	/** How high up the feet have left the ground, and are not only going over it. */
	private static final float OFF = 0.3F;
	/** How long it is, in ticks. */
	final float length;
	private final float[] ahead;
	private final float[] aside;
	private final float[] up;
	private final int[] hold;

	private ComradeTake(final float length, final float[] ahead, final float[] aside, final float[] up, final int[] hold) {
		this.length = length;
		this.ahead = ahead;
		this.aside = aside;
		this.up = up;
		this.hold = hold;
	}

	static ComradeTake of(final String clip) {
		return ALL.computeIfAbsent(clip, ComradeTake::read);
	}

	/** How far forward it has gone by this tick of it. */
	double ahead(final float tick) {
		return at(this.ahead, tick);
	}

	/** How far to their right it has gone by this tick of it. */
	double aside(final float tick) {
		return at(this.aside, tick);
	}

	/** How far off the ground it has them. */
	double up(final float tick) {
		return at(this.up, tick);
	}

	/** Which of those they brought is in the hand at this tick, -1 for none of them. */
	int held(final int tick) {
		return this.hold[Math.clamp(tick, 0, this.hold.length - 1)];
	}

	/** From which tick on there is always something in the hand, and never any air under them. */
	int settled() {
		for (int tick = this.hold.length - 1; tick >= 0; tick--) {
			if (this.hold[tick] < 0 || this.up[Math.min(tick, this.up.length - 1)] > OFF) {
				return tick + 1;
			}
		}
		return 0;
	}

	private static double at(final float[] track, final float tick) {
		float to = Math.clamp(tick, 0.0F, track.length - 1.0F);
		int low = Math.min((int) to, track.length - 1);
		return Mth.lerp(to - low, track[low], track[Math.min(low + 1, track.length - 1)]);
	}

	private static ComradeTake read(final String clip) {
		try (InputStream in = ComradeTake.class.getResourceAsStream("/assets/mistinn/anim/" + clip + ".json")) {
			if (in == null) {
				return NONE;
			}
			JsonObject take = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
			float length = take.get("length").getAsFloat();
			JsonArray keys = take.getAsJsonArray("keys");
			float[] item = ticks(keys, take, "hold", "item", length);
			int[] hold = new int[item.length];
			for (int i = 0; i < hold.length; i++) {
				// from one to another there is nothing between
				hold[i] = (int) Math.floor(item[i] + 1.0E-3F);
			}
			return new ComradeTake(length, ticks(keys, take, "way", "z", length), ticks(keys, take, "way", "x", length), ticks(keys, take, "root", "y", length), hold);
		} catch (IOException | RuntimeException e) {
			Mistinn.LOGGER.error("No telling where {} goes", clip, e);
			return NONE;
		}
	}

	/** A track told by its keys, told by ticks; nothing at all for one it has not got. */
	private static float[] ticks(final JsonArray keys, final JsonObject take, final String group, final String track, final float length) {
		float[] out = new float[(int) length + 1];
		if (!take.has(group) || !take.getAsJsonObject(group).has(track)) {
			return out;
		}
		JsonArray values = take.getAsJsonObject(group).getAsJsonArray(track);
		int key = 0;
		for (int tick = 0; tick < out.length; tick++) {
			while (key < keys.size() - 2 && keys.get(key + 1).getAsFloat() * length < tick) {
				key++;
			}
			float from = keys.get(key).getAsFloat() * length;
			float to = keys.get(key + 1).getAsFloat() * length;
			out[tick] = Mth.lerp(Math.clamp((tick - from) / Math.max(1.0E-3F, to - from), 0.0F, 1.0F), values.get(key).getAsFloat(), values.get(key + 1).getAsFloat());
		}
		return out;
	}
}
