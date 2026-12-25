package life.shizune.mistinn.client.still;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.registry.MistinnBlocks;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * What the scene puts into the picture of the world and not into the world: the figures, the hand on the plain, and the
 * one who fights it ({@link StillActor}). The server knows of none of it.
 */
final class StillWorld {
	/** The hand on the plain: where its wrist is, which way its palm looks, how far it leans toward that and to the side. */
	record Hand(Vec3 at, float yaw, float lean, float roll, float size, HandModel.Grip grip) {
	}

	/** The hand as a take has it. */
	static Hand held(final StillTake.Moment now) {
		return new Hand(now.place("hand"), now.value("hand.yaw"), now.value("hand.lean"), now.value("hand.roll"), SIZE, new HandModel.Grip(now));
	}

	/** Whoever has the hand works it out for every frame, not every tick: it is too large not to be seen to stutter. */
	interface Held {
		@Nullable Hand at(float partial);
	}

	/** A part of the picture, worked out while the game takes the world's, and not changed after. */
	private record Shown(Vec3 at, float yaw, float[] pose, float size, boolean yours, boolean blank, int light) {
	}

	private static final Identifier BLANK = Mistinn.id("textures/entity/still_figure.png");
	private static final RenderType BLANKS = RenderTypes.entityCutout(BLANK);
	private static final RenderType HAND = RenderTypes.entityCutout(Mistinn.id("textures/entity/still_hand.png"));
	/** Past this the mist has them. */
	private static final double SEEN = 110.0 * 110.0;
	/** What a body tips and rolls about, that far up it. */
	private static final float PIVOT = 0.9F;
	private static final float DOT = 1.0F / 16.0F;
	/** How many times larger than drawn the hand is. */
	private static final float SIZE = 2.6F;

	private static final List<Figure> FIGURES = new ArrayList<>();
	private static List<Shown> shown = List.of();
	private static @Nullable Held hand;
	private static @Nullable Hand handShown;
	private static @Nullable FigureModel wide;
	private static @Nullable FigureModel slim;
	private static @Nullable HandModel fist;

	private StillWorld() {
	}

	static List<Figure> figures() {
		return FIGURES;
	}

	static void hand(final @Nullable Held to) {
		hand = to;
	}

	static void clear(final Minecraft mc) {
		FIGURES.clear();
		hand = null;
		StillActor.leave(mc);
	}

	static void extract(final LevelExtractionContext context) {
		float partial = context.deltaTracker().getGameTimeDeltaPartialTick(false);
		StillActor.shows(StillClient.time(partial));
		handShown = hand == null || !StillClient.plays() ? null : hand.at(partial);
		if (FIGURES.isEmpty()) {
			shown = List.of();
			return;
		}
		Vec3 eye = context.camera().position();
		List<Shown> next = new ArrayList<>(FIGURES.size());
		for (Figure figure : FIGURES) {
			if (figure.at.distanceToSqr(eye) > SEEN) {
				continue;
			}
			float[] pose = figure.pose(partial);
			Vec3 at = figure.place(pose, partial);
			int light = LightCoordsUtil.getLightCoords(context.level(), BlockPos.containing(at.x, at.y + 1.0, at.z));
			boolean blank = figure.blank || !figure.yours || Math.abs(pose[Motion.HEAD + 1]) > 40.0F;
			next.add(new Shown(at, Mth.rotLerp(partial, figure.yawWas, figure.yaw) + pose[Motion.YAW], pose, figure.size, figure.yours, blank, light));
		}
		shown = next;
	}

	static void submit(final LevelRenderContext context) {
		List<Shown> now = shown;
		Hand held = handShown;
		if (now.isEmpty() && held == null && !StillActor.here()) {
			return;
		}
		Minecraft mc = Minecraft.getInstance();
		if (wide == null || slim == null) {
			wide = new FigureModel(mc.getEntityModels().bakeLayer(ModelLayers.PLAYER));
			slim = new FigureModel(mc.getEntityModels().bakeLayer(ModelLayers.PLAYER_SLIM));
			fist = HandModel.load();
		}
		Vec3 eye = context.levelState().cameraRenderState.pos;
		PoseStack pose = context.poseStack();
		SubmitNodeCollector collector = context.submitNodeCollector();
		PlayerSkin skin = mc.player == null ? null : mc.player.getSkin();
		RenderType own = skin == null ? BLANKS : RenderTypes.entityCutout(skin.body().texturePath());
		FigureModel ownShape = skin != null && skin.model() == PlayerModelType.SLIM ? slim : wide;
		StillActor.loose(context, ownShape, own);
		for (Shown each : now) {
			pose.pushPose();
			pose.translate(each.at.x - eye.x, each.at.y - eye.y, each.at.z - eye.z);
			pose.scale(each.size, each.size, each.size);
			pose.rotate(Axis.YP.rotationDegrees(180.0F - each.yaw));
			pose.translate(0.0F, each.pose[Motion.Y] + each.pose[Motion.ROOT] + PIVOT, 0.0F);
			pose.rotate(Axis.ZP.rotationDegrees(-each.pose[Motion.ROLL]));
			pose.rotate(Axis.XP.rotationDegrees(-each.pose[Motion.PITCH]));
			pose.translate(0.0F, -PIVOT, 0.0F);
			pose.scale(-0.9375F, -0.9375F, 0.9375F);
			pose.translate(0.0F, -1.501F, 0.0F);
			FigureModel shape = each.yours ? ownShape : wide;
			collector.submitModel(shape, new FigureModel.Look(false, each.pose), pose, each.yours ? own : BLANKS, each.light, OverlayTexture.NO_OVERLAY, 0);
			collector.submitModel(each.blank ? wide : shape, new FigureModel.Look(true, each.pose), pose, each.blank ? BLANKS : own, each.light, OverlayTexture.NO_OVERLAY, 0);
			pose.popPose();
		}
		if (held != null && fist != null) {
			pose.pushPose();
			pose.translate(held.at.x - eye.x, held.at.y - eye.y, held.at.z - eye.z);
			pose.rotate(Axis.YP.rotationDegrees(180.0F - held.yaw));
			pose.rotate(Axis.XP.rotationDegrees(-held.lean));
			pose.rotate(Axis.ZP.rotationDegrees(held.roll));
			pose.scale(-held.size, -held.size, held.size);
			collector.submitModel(fist, held.grip, pose, HAND, LightCoordsUtil.pack(5, 12), OverlayTexture.NO_OVERLAY, 0);
			pose.popPose();
		}
	}

	/** Where a place on the hand is in the world: so many dots up from the wrist, and out from the palm. */
	static Vec3 on(final Hand hand, final float up, final float out) {
		double lean = hand.lean * Mth.DEG_TO_RAD;
		double y = (up * Math.cos(lean) - out * Math.sin(lean)) * DOT * hand.size;
		double ahead = (up * Math.sin(lean) + out * Math.cos(lean)) * DOT * hand.size;
		double yaw = hand.yaw * Mth.DEG_TO_RAD;
		return hand.at.add(-Math.sin(yaw) * ahead, y, Math.cos(yaw) * ahead);
	}

	/** Salt thrown up from around a place. */
	static void dust(final Vec3 at, final int many, final double wide, final double hard) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null) {
			return;
		}
		BlockParticleOption salt = new BlockParticleOption(ParticleTypes.BLOCK, MistinnBlocks.SALT_CRUST.defaultBlockState());
		for (int i = 0; i < many; i++) {
			double turn = mc.level.getRandom().nextDouble() * Math.PI * 2.0;
			double far = Math.sqrt(mc.level.getRandom().nextDouble()) * wide;
			mc.level.addParticle(salt, true, true, at.x + Math.cos(turn) * far, at.y + mc.level.getRandom().nextDouble() * 0.4, at.z + Math.sin(turn) * far,
				Math.cos(turn) * hard, hard * (0.6 + mc.level.getRandom().nextDouble()), Math.sin(turn) * hard);
		}
	}
}
