package life.shizune.mistinn.client.still;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.client.anim.EffectVertex;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * How fast 3412 goes at the end of a line, made to be seen: what is left in the air behind them, the wind going by,
 * the silk drawn tight, and the wake of the bug as it shoots out. All of it is worked out from where the clip has them.
 */
final class StillRush {
	private static final RenderType GLOW = RenderTypes.entityTranslucentEmissive(Mistinn.id("textures/effect/rift_glow.png"));
	private static final int SILK = 0xEFE9D8;
	private static final int WIND = 0xDCE4EC;
	/** How fast, in blocks a tick, it begins to be seen, and from where on it is all there. */
	private static final float SLOW = 0.45F;
	private static final float FAST = 1.5F;
	/** How long the air keeps what went through it, in ticks. */
	private static final float KEPT = 5.0F;
	private static final int STEPS = 14;
	/** How many lines of wind there are about them, and how long each is there. */
	private static final int WINDS = 26;
	private static final float BLOWS = 4.0F;
	/** The middle of the body, over its feet. */
	private static final double MIDDLE = 0.9;

	private StillRush() {
	}

	private static Vec3 middle(final StillTake take, final float t) {
		return take.at(t).place("path").add(0.0, MIDDLE, 0.0);
	}

	/** How they go at a moment: the way, and how far in a tick. */
	private static Vec3 going(final StillTake take, final float t) {
		return middle(take, t + 0.5F).subtract(middle(take, t - 0.5F));
	}

	/** How much of a rush there is at a moment, 0 to 1. */
	static float rush(final StillTake take, final float t) {
		return Track.ease(Track.part((float) going(take, t).length(), SLOW, FAST));
	}

	/** Draws the air about them. */
	static void air(final SubmitNodeCollector collector, final Vec3 eye, final StillTake take, final float t) {
		float now = rush(take, t);
		if (now <= 0.0F && rush(take, t - KEPT) <= 0.0F && rush(take, t - KEPT * 0.5F) <= 0.0F) {
			return;
		}
		collector.submitCustomGeometry(new PoseStack(), GLOW, (pose, buffer) -> {
			trail(pose, buffer, eye, take, t);
			wind(pose, buffer, eye, take, t);
		});
	}

	/** Three lines drawn out behind them, from the shoulders, the hips and the heels. */
	private static void trail(final PoseStack.Pose pose, final VertexConsumer buffer, final Vec3 eye, final StillTake take, final float t) {
		for (int line = 0; line < 3; line++) {
			double up = line == 0 ? 0.45 : line == 1 ? 0.0 : -0.5;
			double out = line == 1 ? -0.3 : 0.22;
			Vec3 last = null;
			float lastSeen = 0.0F;
			for (int i = 0; i <= STEPS; i++) {
				float at = t - KEPT * i / STEPS;
				Vec3 way = going(take, at);
				Vec3 side = new Vec3(-way.z, 0.0, way.x);
				side = side.lengthSqr() < 1.0E-4 ? Vec3.ZERO : side.normalize().scale(out);
				Vec3 here = middle(take, at).add(side).add(0.0, up, 0.0);
				float left = 1.0F - (float) i / STEPS;
				float seen = rush(take, at) * left * left * (line == 1 ? 0.5F : 0.34F);
				if (last != null) {
					strip(pose, buffer, eye, last, here, 0.075 * (left + 0.1), WIND, lastSeen, seen);
				}
				last = here;
				lastSeen = seen;
			}
		}
	}

	/** Short lines all about their way, that stand in the air while they go by. */
	private static void wind(final PoseStack.Pose pose, final VertexConsumer buffer, final Vec3 eye, final StillTake take, final float t) {
		for (int i = 0; i < WINDS; i++) {
			float begun = t + (float) i / WINDS * BLOWS;
			int beat = Mth.floor(begun / BLOWS);
			float age = begun - beat * BLOWS;
			float from = t - age;
			float rush = rush(take, from + 1.0F);
			if (rush <= 0.05F) {
				continue;
			}
			int seed = beat * 97 + i * 13;
			Vec3 way = going(take, from + 1.0F);
			Vec3 ahead = way.normalize();
			Vec3 across = ahead.cross(Math.abs(ahead.y) > 0.9 ? new Vec3(1.0, 0.0, 0.0) : new Vec3(0.0, 1.0, 0.0)).normalize();
			Vec3 over = across.cross(ahead);
			double turn = Track.chance(seed) * Math.PI * 2.0;
			double far = 0.7 + Track.chance(seed + 1) * 2.3;
			Vec3 at = middle(take, from + 1.0F).add(ahead.scale(1.5 + Track.chance(seed + 2) * 4.0))
				.add(across.scale(Math.cos(turn) * far)).add(over.scale(Math.sin(turn) * far)).subtract(way.scale(age * 0.35));
			float seen = rush * Mth.sin(age / BLOWS * Mth.PI) * (0.25F + 0.4F * Track.chance(seed + 3));
			double length = 0.8 + rush * (1.2 + Track.chance(seed + 4) * 1.6);
			strip(pose, buffer, eye, at, at.subtract(ahead.scale(length)), 0.02 + 0.012 * far / 3.0, WIND, seen, 0.0F);
		}
	}

	/** The silk with the whole of a body's weight on it, and the bug's own wake while it is still on its way out. */
	static void taut(final SubmitNodeCollector collector, final Vec3 eye, final Vec3 hand, final Vec3 bug, final float seen, final float flying) {
		collector.submitCustomGeometry(new PoseStack(), GLOW, (pose, buffer) -> {
			strip(pose, buffer, eye, hand, bug, 0.022, SILK, seen * 0.9F, seen * 0.9F);
			if (flying > 0.0F) {
				strip(pose, buffer, eye, bug, bug.lerp(hand, 0.6), 0.13, SILK, flying * 0.8F, 0.0F);
			}
		});
	}

	/** A flat piece between two places, turned to the eye. */
	private static void strip(final PoseStack.Pose pose, final VertexConsumer buffer, final Vec3 eye, final Vec3 a, final Vec3 b, final double half,
		final int tone, final float seenA, final float seenB) {
		int from = (int) (Mth.clamp(seenA, 0.0F, 1.0F) * 255.0F);
		int to = (int) (Mth.clamp(seenB, 0.0F, 1.0F) * 255.0F);
		Vec3 near = a.subtract(eye);
		Vec3 far = b.subtract(eye);
		Vec3 wide = far.subtract(near).cross(near.add(far));
		if (from + to == 0 || wide.lengthSqr() < 1.0E-8) {
			return;
		}
		wide = wide.normalize().scale(half);
		int first = from << 24 | tone;
		int second = to << 24 | tone;
		EffectVertex.put(pose, buffer, near.add(wide), first, 0.5F, 0.0F);
		EffectVertex.put(pose, buffer, far.add(wide), second, 0.5F, 0.0F);
		EffectVertex.put(pose, buffer, far.subtract(wide), second, 0.5F, 1.0F);
		EffectVertex.put(pose, buffer, near.subtract(wide), first, 0.5F, 1.0F);
		EffectVertex.put(pose, buffer, near.subtract(wide), first, 0.5F, 1.0F);
		EffectVertex.put(pose, buffer, far.subtract(wide), second, 0.5F, 1.0F);
		EffectVertex.put(pose, buffer, far.add(wide), second, 0.5F, 0.0F);
		EffectVertex.put(pose, buffer, near.add(wide), first, 0.5F, 0.0F);
	}
}
