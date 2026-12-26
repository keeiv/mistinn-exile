package life.shizune.mistinn.client.enemy;

import java.util.function.Function;
import life.shizune.mistinn.client.anim.Clip;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;

/** The parts of one creature's model by name, and what can be done to them on top of the pose the game gave them. */
final class EnemyBones {
	final ModelPart root;
	private final Function<String, ModelPart> find;

	EnemyBones(final Model<?> model) {
		this.root = model.root();
		this.find = this.root.createPartLookup();
	}

	@Nullable ModelPart part(final String name) {
		return this.find.apply(name);
	}

	void turn(final String name, final float x, final float y, final float z) {
		ModelPart part = this.part(name);
		if (part != null) {
			part.xRot += x;
			part.yRot += y;
			part.zRot += z;
		}
	}

	void set(final String name, final float x, final float y, final float z, final float weight) {
		ModelPart part = this.part(name);
		if (part != null) {
			part.setRotation(Mth.lerp(weight, part.xRot, x), Mth.lerp(weight, part.yRot, y), Mth.lerp(weight, part.zRot, z));
		}
	}

	void shift(final String name, final float x, final float y, final float z) {
		ModelPart part = this.part(name);
		if (part != null) {
			part.x += x;
			part.y += y;
			part.z += z;
		}
	}

	void lean(final float pitch, final float roll, final float height, final float reach) {
		this.root.xRot += pitch;
		this.root.zRot += roll;
		// the tilt's origin stays near the feet, in vanilla model pixels
		float foot = Math.max(0.0F, 24.0F - this.root.getInitialPose().y());
		this.root.x += foot * Mth.sin(roll);
		this.root.y += height + foot * (1.0F - Mth.cos(pitch) * Mth.cos(roll));
		this.root.z -= reach + foot * Mth.sin(pitch);
	}

	/**
	 * Adds a clip on top of the current pose, scaled by {@code weight}: {@code bones.<part>_x|y|z} in degrees,
	 * {@code root.pitch|roll|yaw} in degrees and {@code root.x|y|z} in blocks (right, up, forward).
	 */
	void clip(final Clip clip, final float p, final float weight, final float size, final float own) {
		if (weight <= 0.0F) {
			return;
		}
		// "pose" tracks replace a part's rotation outright (as far as the clip owns the pose): a finisher cannot
		// build on vanilla's stance, which differs by creature and by mood
		if (own > 0.0F) {
			for (String track : clip.tracks("pose")) {
				int split = track.lastIndexOf('_');
				ModelPart part = split <= 0 ? null : this.part(track.substring(0, split));
				if (part == null) {
					continue;
				}
				float value = clip.rad("pose." + track, p);
				switch (track.charAt(split + 1)) {
					case 'x' -> part.xRot = Mth.lerp(own, part.xRot, value);
					case 'y' -> part.yRot = Mth.lerp(own, part.yRot, value);
					case 'z' -> part.zRot = Mth.lerp(own, part.zRot, value);
					default -> { }
				}
			}
		}
		for (String track : clip.tracks("bones")) {
			int split = track.lastIndexOf('_');
			if (split <= 0) {
				continue;
			}
			float value = clip.rad("bones." + track, p) * weight;
			String part = track.substring(0, split);
			switch (track.charAt(split + 1)) {
				case 'x' -> this.turn(part, value, 0, 0);
				case 'y' -> this.turn(part, 0, value, 0);
				case 'z' -> this.turn(part, 0, 0, value);
				default -> { }
			}
		}
		this.root.yRot += clip.rad("root.yaw", p) * weight;
		// model space: forward is -z, up is -y, the creature's right is -x
		// model units are scaled with the body when it is drawn larger, so world blocks shrink by the size
		float unit = 16.0F * weight / size;
		this.root.x -= clip.at("root.x", p) * unit;
		// "y_scaled" lifts by a share of the creature's own size (cube mobs of any size rest on the same surface)
		this.lean(clip.rad("root.pitch", p) * weight, clip.rad("root.roll", p) * weight,
			-(clip.at("root.y", p) + clip.at("root.y_scaled", p) * size) * unit, clip.at("root.z", p) * unit);
		float squash = clip.at("root.squash", p) * weight;
		if (squash != 0.0F) {
			this.squash(squash);
		}
	}

	void squash(final float amount) {
		this.root.yScale *= 1.0F + amount;
		this.root.xScale *= 1.0F - amount * 0.48F;
		this.root.zScale *= 1.0F - amount * 0.48F;
		this.root.y -= Math.max(0.0F, 24.0F - this.root.getInitialPose().y()) * amount;
	}
}
