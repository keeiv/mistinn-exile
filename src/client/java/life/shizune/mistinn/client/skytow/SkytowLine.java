package life.shizune.mistinn.client.skytow;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.client.anim.EffectVertex;
import life.shizune.mistinn.client.bow.BowLeapClient;
import life.shizune.mistinn.skytow.SkytowService;
import life.shizune.mistinn.skytow.SkytowSnares;
import net.fabricmc.fabric.api.client.rendering.v1.FabricRenderState;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The silk and the bug, as everyone near sees them: the bug darts out from the hand, hangs where it bit into the air
 * with its wings going, and the line runs taut back to the hand while it pulls; then the line sags and the bug comes
 * home along it. A catch sends the bug straight up and the line hangs the hunter from it.
 */
public final class SkytowLine {
	private static final RenderStateDataKey<Drawing> STRANDS = RenderStateDataKey.create(() -> "Mistinn skytow line");
	private static final Drawing EMPTY = new Drawing(List.of(), null, List.of());
	private static final RenderType BUG = RenderTypes.entityTranslucentEmissive(Mistinn.id("textures/entity/skytow_bug.png"));
	private static final Vec3 UP = new Vec3(0.0, 1.0, 0.0);
	/** Points along each line. */
	private static final int STEPS = 12;
	/** The silk: near white, a little warm. */
	private static final int SILK = 0xEFE9D8;
	/** How big the bug is drawn, in blocks. */
	private static final double BUG_SIZE = 0.42;
	/** Ticks the bug takes to fly from the hand to where it bites. */
	private static final float OUT_TICKS = 2.0F;

	/** One line to draw: from the hand to the bug, how far it sags, how much of it is left, and the bug's wing beat. */
	public record Strand(Vec3 hand, Vec3 bug, double sag, float alpha, int frame, Vec3 flight) {
	}

	/** Taut or slack silk visible to everyone, and a dashed sight for this hunter alone. */
	private record Drawing(List<Strand> strands, SkytowSnares.@Nullable Span sight, List<SilkTrace> trails) {
	}

	private SkytowLine() {
	}

	public static void extract(final LevelExtractionContext context) {
		FabricRenderState frame = (FabricRenderState) context.levelState();
		Map<Integer, SkytowClient.Tow> tows = SkytowClient.all();
		Map<Integer, SkytowClient.Snare> snares = SkytowClient.snares();
		SkytowSnares.Span sight = SkytowClient.sight();
		if (tows.isEmpty() && snares.isEmpty() && SilkClient.flights().isEmpty()) {
			frame.setData(STRANDS, sight == null ? EMPTY : new Drawing(List.of(), sight, List.of()));
			return;
		}
		float partial = context.deltaTracker().getGameTimeDeltaPartialTick(false);
		List<Strand> strands = new ArrayList<>(tows.size() + 2 * snares.size());
		// a line strung low: taut, with a bug holding each end, their wings out of step
		int wings = (int) (System.nanoTime() / 100_000_000L) & 1;
		for (SkytowClient.Snare snare : snares.values()) {
			if (snare.a().distanceToSqr(context.camera().position()) > 4096.0) {
				continue;
			}
			strands.add(new Strand(snare.a(), snare.b(), 0.0, 1.0F, wings, snare.b().subtract(snare.a())));
			strands.add(new Strand(snare.a(), snare.a(), 0.0, 1.0F, 1 - wings, snare.a().subtract(snare.b())));
		}
		for (Map.Entry<Integer, SkytowClient.Tow> entry : tows.entrySet()) {
			Entity entity = context.level().getEntity(entry.getKey());
			if (!(entity instanceof LivingEntity player) || player.distanceToSqr(context.camera().position()) > 4096.0) {
				continue;
			}
			strands.add(strand(player, entry.getValue(), partial));
		}
		List<SilkTrace> trails = SilkTrace.collect(context, partial, strands);
		frame.setData(STRANDS, new Drawing(strands, sight, trails));
	}

	private static Strand strand(final LivingEntity player, final SkytowClient.Tow tow, final float partial) {
		float t = tow.ticks();
		Vec3 anchor = tow.at();
		SkytowPose.State pose = SkytowPose.sample(player, partial);
		Vec3 hand = hand(player, anchor, partial, pose != null ? SkytowPose.lean(pose) : 0.0F);
		Vec3 bug;
		double sag;
		float alpha = 1.0F;
		int pulled = tow.pulled();
		int length = tow.length();
		if (tow.kind() == SkytowService.Kind.SNAP) {
			// cut: the bug is torn off outward with the line, whose near end leaves the hand and whips after it
			float s = Mth.clamp(t / length, 0.0F, 1.0F);
			Vec3 out = anchor.subtract(hand);
			out = out.lengthSqr() < 1.0E-6 ? UP : out.normalize();
			bug = anchor.add(out.scale(3.0 * s)).add(0.0, 1.2 * s, 0.0);
			Vec3 end = hand.lerp(bug, 0.75 * s);
			sag = end.distanceTo(bug) * 0.3 * Math.sin(Math.min(1.0F, s * 2.0F) * Math.PI);
			return new Strand(end, bug, sag, 1.0F - s, (int) (t * 2.0F) & 1, out);
		}
		if (t < OUT_TICKS) {
			bug = hand.lerp(anchor, t / OUT_TICKS);
			sag = 0.0;
		} else if (t < pulled) {
			bug = anchor;
			sag = 0.0;
		} else {
			float s = Mth.clamp((t - pulled) / (length - pulled), 0.0F, 1.0F);
			// slack: the bug lets go and comes home down its own line
			bug = tow.kind() == SkytowService.Kind.CATCH ? anchor.add(0.0, 1.5 * s, 0.0) : anchor.lerp(hand, s);
			// the slack line hangs by a part of its own length, never to the ground under a short one
			sag = hand.distanceTo(bug) * (0.16 * Math.sin(s * Math.PI) + 0.04 * s);
			alpha = 1.0F - s;
		}
		int wings = (int) (t * 2.0F) & 1;
		return new Strand(hand, bug, sag, alpha, wings, anchor.subtract(hand));
	}

	/**
	 * Where the line leaves the hunter: the hand reaching toward the bug from a shoulder tipped as far as the body leans
	 * ({@code lean}, degrees), or, through their own eyes, low at the side of the view.
	 */
	static Vec3 hand(final LivingEntity player, final Vec3 toward, final float partial, final float lean) {
		Minecraft mc = Minecraft.getInstance();
		int side = SkytowPose.rightHand(player) ? 1 : -1;
		if (BowLeapClient.sample(player) != null) {
			// from the belt, both hands being on the bow; to their own eyes it runs up past the side of the view
			float turn = Mth.lerp(partial, player.yBodyRotO, player.yBodyRot) * Mth.DEG_TO_RAD;
			boolean own = player == mc.player && mc.options.getCameraType().isFirstPerson();
			return player.getPosition(partial).add(new Vec3(Mth.cos(turn), 0.0, Mth.sin(turn)).scale(own ? 0.55 : 0.28)).add(0.0, 0.95 * player.getScale(), 0.0);
		}
		if (player == mc.player && mc.options.getCameraType().isFirstPerson()) {
			Vec3 eye = player.getEyePosition(partial);
			Vec3 look = player.getViewVector(partial);
			Vec3 right = look.cross(UP);
			right = right.lengthSqr() < 1.0E-6 ? new Vec3(1.0, 0.0, 0.0) : right.normalize();
			Vec3 up = right.cross(look).normalize();
			return eye.add(look.scale(0.55)).add(right.scale(0.32 * side)).add(up.scale(-0.3));
		}
		float yaw = Mth.lerp(partial, player.yBodyRotO, player.yBodyRot) * Mth.DEG_TO_RAD;
		Vec3 right = new Vec3(-Mth.cos(yaw), 0.0, -Mth.sin(yaw));
		float scale = player.getScale();
		Vec3 pivot = player.getPosition(partial).add(0.0, SkytowPose.PIVOT * scale, 0.0);
		Vec3 flat = new Vec3(toward.x - pivot.x, 0.0, toward.z - pivot.z);
		flat = flat.lengthSqr() < 1.0E-6 ? Vec3.ZERO : flat.normalize();
		// the shoulder stands above the hips; tipped forward along the line with the body
		double above = (1.38 - SkytowPose.PIVOT) * scale;
		float tip = lean * Mth.DEG_TO_RAD;
		Vec3 shoulder = pivot.add(right.scale(0.36 * side * scale)).add(0.0, above * Mth.cos(tip), 0.0).add(flat.scale(above * Mth.sin(tip)));
		Vec3 reach = toward.subtract(shoulder);
		return reach.lengthSqr() < 1.0E-4 ? shoulder : shoulder.add(reach.normalize().scale(0.66 * scale));
	}

	public static void submit(final LevelRenderContext context) {
		Drawing drawing = ((FabricRenderState) context.levelState()).getData(STRANDS);
		if (drawing == null || drawing == EMPTY) {
			return;
		}
		List<Strand> strands = drawing.strands();
		Vec3 camera = context.levelState().cameraRenderState.pos;
		float width = Minecraft.getInstance().gameRenderer.gameRenderState().windowRenderState.appropriateLineWidth;
		context.submitNodeCollector().submitCustomGeometry(context.poseStack(), RenderTypes.lines(), (pose, buffer) -> {
			if (drawing.sight() != null) {
				sight(pose, buffer, camera, drawing.sight(), width);
			}
			for (SilkTrace trail : drawing.trails()) {
				trail.draw(pose, buffer, camera, width);
			}
			for (Strand strand : strands) {
				line(pose, buffer, camera, strand, width);
			}
		});
		if (strands.isEmpty()) {
			return;
		}
		context.submitNodeCollector().submitCustomGeometry(context.poseStack(), BUG, (pose, buffer) -> {
			for (Strand strand : strands) {
				bug(pose, buffer, camera, strand);
			}
		});
	}

	/** One strand and its bug drawn by whoever holds the other end of it, seen from {@code camera}, with nothing turned or moved under it. */
	public static void one(final net.minecraft.client.renderer.SubmitNodeCollector collector, final Vec3 camera, final Strand strand) {
		float width = Minecraft.getInstance().gameRenderer.gameRenderState().windowRenderState.appropriateLineWidth;
		PoseStack still = new PoseStack();
		collector.submitCustomGeometry(still, RenderTypes.lines(), (pose, buffer) -> line(pose, buffer, camera, strand, width));
		collector.submitCustomGeometry(still, BUG, (pose, buffer) -> bug(pose, buffer, camera, strand));
	}

	private static Vec3 along(final Strand strand, final float a) {
		return strand.hand().lerp(strand.bug(), a).subtract(0.0, strand.sag() * 4.0 * a * (1.0F - a), 0.0);
	}

	private static void line(final PoseStack.Pose pose, final VertexConsumer buffer, final Vec3 camera, final Strand strand, final float width) {
		int color = ((int) (strand.alpha() * 230.0F) << 24) | SILK;
		if (strand.hand() == strand.bug()) {
			return;
		}
		Vec3 from = strand.hand().subtract(camera);
		if (strand.sag() == 0.0) {
			segment(pose, buffer, from, strand.bug().subtract(camera), color, width);
			return;
		}
		for (int i = 1; i <= STEPS; i++) {
			Vec3 to = along(strand, (float) i / STEPS).subtract(camera);
			segment(pose, buffer, from, to, color, width);
			from = to;
		}
	}

	/** A dashed line at knee height with an open eye where the far bug will bite. */
	private static void sight(final PoseStack.Pose pose, final VertexConsumer buffer, final Vec3 camera, final SkytowSnares.Span span, final float width) {
		Vec3 a = span.a().subtract(camera);
		Vec3 b = span.b().subtract(camera);
		int count = (int) Math.ceil(a.distanceTo(b) * 3.0);
		for (int i = 0; i < count; i++) {
			segment(pose, buffer, a.lerp(b, (double) i / count), a.lerp(b, (i + 0.54) / count), 0xBD96E7DF, width);
		}
		Vec3 across = UP.cross(b.subtract(a)).normalize().scale(0.12);
		Vec3 left = b.subtract(across);
		Vec3 right = b.add(across);
		Vec3 top = b.add(0.0, 0.12, 0.0);
		Vec3 bottom = b.add(0.0, -0.12, 0.0);
		segment(pose, buffer, left, top, 0xF696E7DF, width);
		segment(pose, buffer, top, right, 0xF696E7DF, width);
		segment(pose, buffer, right, bottom, 0xF696E7DF, width);
		segment(pose, buffer, bottom, left, 0xF696E7DF, width);
	}

	static void segment(final PoseStack.Pose pose, final VertexConsumer buffer, final Vec3 from, final Vec3 to, final int color, final float width) {
		Vec3 normal = to.subtract(from).normalize();
		if (normal == Vec3.ZERO) {
			return;
		}
		buffer.addVertex(pose, (float) from.x, (float) from.y, (float) from.z).setColor(color)
			.setNormal(pose, (float) normal.x, (float) normal.y, (float) normal.z).setLineWidth(width);
		buffer.addVertex(pose, (float) to.x, (float) to.y, (float) to.z).setColor(color)
			.setNormal(pose, (float) normal.x, (float) normal.y, (float) normal.z).setLineWidth(width);
	}

	/** The bug, turned to face the eye and the right way round for where it flies; two frames of its wings. */
	private static void bug(final PoseStack.Pose pose, final VertexConsumer buffer, final Vec3 camera, final Strand strand) {
		Vec3 c = strand.bug().subtract(camera);
		Vec3 toEye = c.scale(-1.0);
		toEye = toEye.lengthSqr() < 1.0E-6 ? new Vec3(0.0, 0.0, 1.0) : toEye.normalize();
		Vec3 right = UP.cross(toEye);
		right = right.lengthSqr() < 1.0E-6 ? new Vec3(1.0, 0.0, 0.0) : right.normalize();
		Vec3 up = toEye.cross(right).normalize();
		double half = BUG_SIZE / 2.0;
		Vec3 across = right.scale(half);
		Vec3 high = up.scale(half);
		// the sprite flies toward its right: mirrored when the bug heads left across the view
		boolean flip = strand.flight().dot(right) < 0.0;
		float u0 = flip ? 1.0F : 0.0F;
		float u1 = flip ? 0.0F : 1.0F;
		float v0 = strand.frame() * 0.5F;
		float v1 = v0 + 0.5F;
		int color = ((int) (Math.max(0.15F, strand.alpha()) * 255.0F) << 24) | 0xFFFFFF;
		EffectVertex.put(pose, buffer, c.subtract(across).add(high), color, u0, v0);
		EffectVertex.put(pose, buffer, c.subtract(across).subtract(high), color, u0, v1);
		EffectVertex.put(pose, buffer, c.add(across).subtract(high), color, u1, v1);
		EffectVertex.put(pose, buffer, c.add(across).add(high), color, u1, v0);
		EffectVertex.put(pose, buffer, c.add(across).add(high), color, u1, v0);
		EffectVertex.put(pose, buffer, c.add(across).subtract(high), color, u1, v1);
		EffectVertex.put(pose, buffer, c.subtract(across).subtract(high), color, u0, v1);
		EffectVertex.put(pose, buffer, c.subtract(across).add(high), color, u0, v0);
	}
}
