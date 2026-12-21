package life.shizune.mistinn.client.skytow;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import life.shizune.mistinn.skytow.SilkArt;
import life.shizune.mistinn.weapon.HeavyService;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionContext;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** The wake behind a bug guiding a charged weapon. Its head reaches the mark when the blade does. */
record SilkTrace(Vec3[] points, int colour, float alpha) {
	private static final Vec3 UP = new Vec3(0.0, 1.0, 0.0);
	private static final int THREAD = 0x97F2DE;
	private static final int GOLD = 0xFFDB91;
	private static final int STEPS = 16;

	static List<SilkTrace> collect(final LevelExtractionContext context, final float partial, final List<SkytowLine.Strand> strands) {
		Map<Integer, SilkClient.Flight> flights = SilkClient.flights();
		if (flights.isEmpty()) {
			return List.of();
		}
		List<SilkTrace> trails = new ArrayList<>(flights.size() * 2);
		for (Map.Entry<Integer, SilkClient.Flight> entry : flights.entrySet()) {
			if (!(context.level().getEntity(entry.getKey()) instanceof Player hunter) || hunter.distanceToSqr(context.camera().position()) > 4096.0) {
				continue;
			}
			SilkClient.Flight flight = entry.getValue();
			float age = context.level().getGameTime() - flight.start() + partial;
			if (age <= 0.0F || age >= flight.art().shape().strikeTicks()) {
				continue;
			}
			Course course = new Course(hunter, flight.art(), partial);
			for (int bug = 0; bug < flight.art().bugs(); bug++) {
				course.fly(hunter, partial, age, bug == 0 ? 1 : -1, strands, trails);
			}
		}
		return trails;
	}

	void draw(final PoseStack.Pose pose, final VertexConsumer buffer, final Vec3 camera, final float width) {
		Vec3 from = this.points[0].subtract(camera);
		for (int i = 1; i < this.points.length; i++) {
			Vec3 to = this.points[i].subtract(camera);
			float s = (float) i / (this.points.length - 1);
			int tint = ((int) (this.alpha * s * 223.0F) << 24) | this.colour;
			SkytowLine.segment(pose, buffer, from, to, tint, width * (0.6F + 0.9F * s));
			from = to;
		}
	}

	/** The hunter's position and basis for this frame. A thrust follows the eye, the other weapons the feet. */
	private static final class Course {
		private final SilkArt art;
		private final Vec3 feet;
		private final Vec3 forward;
		private final Vec3 right;
		private final Vec3 eye;
		private final Vec3 look;
		private final double reach;

		private Course(final Player hunter, final SilkArt art, final float partial) {
			this.art = art;
			this.feet = hunter.getPosition(partial);
			this.forward = Vec3.directionFromRotation(0.0F, hunter.getYRot());
			this.right = this.forward.cross(UP);
			this.eye = hunter.getEyePosition(partial);
			this.look = hunter.getViewVector(partial);
			this.reach = art.shape().reach() + (art == SilkArt.BREAKER ? 0.0 : hunter.entityInteractionRange());
		}

		private void fly(final Player hunter, final float partial, final float age, final int side, final List<SkytowLine.Strand> strands, final List<SilkTrace> trails) {
			float contact = this.art.shape().landTicks();
			float end = switch (this.art) {
				case RETURN -> contact + HeavyService.FLURRY_GAP;
				case BREAKER, SHEAR -> contact + 2.0F;
				default -> contact;
			};
			float head = Mth.clamp(age / end, 0.0F, 1.0F);
			float tail = Mth.clamp((age - 4.5F) / end, 0.0F, 1.0F);
			float home = Mth.clamp((age - end - 1.0F) / 5.0F, 0.0F, 1.0F);
			if (home >= 1.0F) {
				return;
			}
			Vec3 tip = this.at(head, side);
			Vec3 hand = SkytowLine.hand(hunter, tip, partial, 0.0F);
			Vec3 bug = tip.lerp(hand, home * home);
			Vec3 direction = home > 0.0F ? hand.subtract(tip) : tip.subtract(this.at(Math.max(0.0, head - 0.04), side));
			int wings = ((int) (age * 2.0F) + (side < 0 ? 1 : 0)) & 1;
			float alpha = Math.min(1.0F, age) * (1.0F - home);
			strands.add(new SkytowLine.Strand(hand, bug, home * (1.0F - home), alpha, wings, direction));
			if (head > tail) {
				Vec3[] points = new Vec3[STEPS + 1];
				for (int i = 0; i < STEPS; i++) {
					points[i] = this.at(tail + (head - tail) * i / STEPS, side);
				}
				points[STEPS] = tip;
				trails.add(new SilkTrace(points, side > 0 ? THREAD : GOLD, alpha));
			}
		}

		private Vec3 at(final double t, final int side) {
			double arc = Math.sin(Math.PI * t);
			return switch (this.art) {
				// the edge sweeps past the eye at contact
				case SHEAR -> this.around(Math.toRadians(this.art.shape().arc()) * (0.64 - t), this.reach, 1.9 - t);
				// both bugs dive on the same spot from opposite shoulders
				case ANCHOR -> this.local(side * (0.18 + 1.5 * arc), 0.2 + 2.7 * (1.0 - t * t), this.reach * (0.18 + 0.82 * t));
				case PIERCE -> this.eye.add(this.look.scale(0.7 + (this.reach - 0.7) * t))
					.add(this.right.scale(Math.cos(t * Math.PI * 3.0) * 0.24 * arc)).add(0.0, -0.25 * (1.0 - t) - 0.19 * arc, 0.0);
				// over and back, climbing the outside of the first cut before crossing it
				case RETURN -> this.local(1.4 * Math.cos(t * Math.PI * 2.0), 1.22 + 0.82 * Math.cos(t * Math.PI * 3.0), 1.55 + Math.abs(Math.sin(t * Math.PI * 2.0)));
				case BREAKER -> this.around(side * t * Math.PI, 0.55 + (this.reach - 0.55) * Math.sqrt(t), 0.18 + 0.6 * (1.0 - t));
				case GATHER -> this.around(side * (1.44 - 1.14 * t), this.reach * (0.72 + 0.28 * arc), 0.7 + 0.85 * arc);
			};
		}

		private Vec3 around(final double angle, final double radius, final double height) {
			return this.local(Math.sin(angle) * radius, height, Math.cos(angle) * radius);
		}

		private Vec3 local(final double x, final double y, final double z) {
			return new Vec3(this.feet.x + this.forward.x * z + this.right.x * x, this.feet.y + y, this.feet.z + this.forward.z * z + this.right.z * x);
		}
	}
}
