package life.shizune.mistinn.client.still;

import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.client.anim.Clip;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

/**
 * Everything that moves in a part of the scene, worked out beforehand and read back here: 3412 to every joint, the blade
 * in the hand and out of it, the hand on the plain to every finger. It is cut into clips one after the other
 * ({@code anim/still/<name>_1.json}, ...), and all of its places are told from the middle of the plain.
 */
final class StillTake {
	private final List<Clip> clips = new ArrayList<>();
	private final float each;

	private StillTake(final String name) {
		Clip next = Clip.find("still/" + name + "_1");
		while (next != null) {
			this.clips.add(next);
			next = Clip.find("still/" + name + "_" + (this.clips.size() + 1));
		}
		if (this.clips.isEmpty()) {
			throw new IllegalStateException("anim/still/" + name + "_1.json is missing");
		}
		this.each = this.clips.getFirst().number("length", 1.0F);
	}

	static StillTake of(final String name) {
		return new StillTake(name);
	}

	/** One moment of it. */
	Moment at(final float tick) {
		int i = Mth.clamp((int) (tick / this.each), 0, this.clips.size() - 1);
		return new Moment(this.clips.get(i), tick - i * this.each, this.each);
	}

	/** Which clip, and how far into it in ticks. */
	record Moment(Clip clip, float tick, float length) {
		float p() {
			return Mth.clamp(this.tick / this.length, 0.0F, 1.0F);
		}

		float value(final String track) {
			return this.clip.at(track, this.p());
		}

		/** In the clip's degrees made radians. */
		float turn(final String track) {
			return this.clip.rad(track, this.p());
		}

		boolean on(final String track) {
			return this.value(track) > 0.5F;
		}

		/** A place on the plain. */
		Vec3 place(final String group) {
			return StillClient.origin().add(this.value(group + ".x"), this.value(group + ".y"), this.value(group + ".z"));
		}

		/** A way and how far along it, whose three parts are told apart from another's by the letter before them. */
		Vec3 way(final String group, final String which) {
			return new Vec3(this.value(group + "." + which + "x"), this.value(group + "." + which + "y"), this.value(group + "." + which + "z"));
		}

		/** The way a thing is turned that is nobody's. */
		Quaternionf turned(final String group) {
			return new Quaternionf(this.value(group + ".qx"), this.value(group + ".qy"), this.value(group + ".qz"), this.value(group + ".qw")).normalize();
		}
	}
}
