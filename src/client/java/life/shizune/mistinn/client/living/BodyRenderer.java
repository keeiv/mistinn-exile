package life.shizune.mistinn.client.living;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Map;
import java.util.WeakHashMap;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.dragon.DragonPlace;
import life.shizune.mistinn.dragon.WhiteDragon;
import life.shizune.mistinn.duel.Duel;
import life.shizune.mistinn.duel.DuelGround;
import life.shizune.mistinn.living.Embodied;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/**
 * Draws a creature as one hide over living bones. The hide is laid while the frame is being gathered, once for each time it
 * is asked for, and only copied out when it is drawn. A creature this large stands in more than one light at a time, so the
 * light is taken where each bone is and blended over the hide as the bones are.
 */
public final class BodyRenderer<T extends LivingEntity & Embodied> extends EntityRenderer<T, BodyRenderState> {
	/** The most lamps a creature may have. */
	private static final int LAMPS = 16;
	/** What share of the way to the light now over a bone the light on it goes in a frame, so that it never jumps. */
	private static final float SETTLE = 0.12F;
	/** What one on a page is toned down by: a page is lit so hard that whatever is pale loses every line in it. */
	private static final int PICTURED = 0xFFC4CAD0;

	/** What is kept of a creature from frame to frame, so that nothing is made anew for each. */
	static final class Laid {
		static final Laid NONE = new Laid(0, 0);
		final float[] bones;
		final float[] lamps;
		final float[] at;
		final int[] light;
		/** How brightly it burns, lamp by lamp. */
		final float[] burns = new float[LAMPS];
		private boolean lit;
		private @Nullable DragonHide dragon;

		Laid(final int bones, final int points) {
			this.bones = new float[bones * Skinner.BONE];
			this.lamps = new float[bones * 2];
			this.at = new float[points * 3];
			this.light = new int[points];
		}
	}

	private final Map<T, Laid> laid = new WeakHashMap<>();

	public BodyRenderer(final EntityRendererProvider.Context context) {
		super(context);
		this.shadowStrength = 0.7F;
	}

	@Override
	public BodyRenderState createRenderState() {
		return new BodyRenderState();
	}

	@Override
	public void extractRenderState(final T entity, final BodyRenderState state, final float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		Skin skin = Skins.of(entity.hide());
		state.skin = skin;
		state.paint = entity.paint();
		state.glow = entity.glow();
		if (skin == null) {
			return;
		}
		Laid kept = this.laid.get(entity);
		if (kept == null || kept.at.length != skin.at().length) {
			kept = new Laid(entity.boneCount(), skin.points());
			this.laid.put(entity, kept);
		}
		state.laid = kept;
		state.groups = entity.groups();
		state.scale = entity.getScale();
		state.shade = entity.shade();
		state.tone = entity.pictured() ? PICTURED : -1;
		try {
			entity.bones(partialTicks, kept.bones);
			this.light(entity, state, kept);
			Skinner.lay(skin, kept.bones, kept.at);
			if (entity instanceof WhiteDragon dragon && !entity.pictured() && state.scale > 0.0F) {
				if (kept.dragon == null || kept.dragon.skin != skin) {
					kept.dragon = new DragonHide(skin, dragon.body().pose.bones);
				}
				fit(dragon, state, kept, kept.dragon);
			}
			Skinner.light(skin, kept.lamps, kept.light);
			entity.lamps(partialTicks, kept.burns);
		} catch (RuntimeException e) {
			// a creature left undrawn for a frame is better than the game brought down
			Mistinn.LOGGER.error("{} could not be laid over its bones", entity.hide(), e);
			state.skin = null;
		}
	}

	private static void fit(final WhiteDragon dragon, final BodyRenderState state, final Laid kept, final DragonHide hide) {
		if (!dragon.level().dimension().equals(DuelGround.KEY)) {
			hide.fit(kept.at, kept.bones, state.groups, dragon.onGround() ? 0.0F : Float.NEGATIVE_INFINITY);
			return;
		}
		BlockPos origin = Duel.WHITE_DRAGON.origin;
		float floor = (float) (origin.getY() + 1 - state.y) / state.scale;
		hide.fit(kept.at, kept.bones, state.groups, floor);
		for (int i = 0; i < DragonPlace.pillars(); i++) {
			BlockPos foot = origin.offset(DragonPlace.foot(i));
			float x = (float) (foot.getX() + 0.5 - state.x) / state.scale;
			float z = (float) (foot.getZ() + 0.5 - state.z) / state.scale;
			if (x * x + z * z > 1024.0F) {
				continue;
			}
			boolean broken = DragonPlace.felled(dragon.level(), origin, i);
			float height = broken ? DragonPlace.STUMP + 1 : DragonPlace.TALL;
			hide.pillar(kept.at, x, z, floor + height / state.scale, 1.5F / state.scale);
		}
	}

	private void light(final T entity, final BodyRenderState state, final Laid kept) {
		for (int bone = 0; bone < kept.lamps.length / 2; bone++) {
			int b = bone * Skinner.BONE;
			BlockPos at = BlockPos.containing(state.x + kept.bones[b + 3] * state.scale, state.y + Math.max(0.5, kept.bones[b + 7] * state.scale), state.z + kept.bones[b + 11] * state.scale);
			int over = entity.pictured() ? LightCoordsUtil.FULL_BRIGHT : LightCoordsUtil.getLightCoords(entity.level(), at);
			float share = kept.lit ? SETTLE : 1.0F;
			kept.lamps[bone * 2] += (LightCoordsUtil.smoothBlock(over) - kept.lamps[bone * 2]) * share;
			kept.lamps[bone * 2 + 1] += (LightCoordsUtil.smoothSky(over) - kept.lamps[bone * 2 + 1]) * share;
		}
		kept.lit = true;
	}

	@Override
	public void submit(final BodyRenderState state, final PoseStack poseStack, final SubmitNodeCollector collector, final CameraRenderState camera) {
		super.submit(state, poseStack, collector, camera);
		Skin skin = state.skin;
		if (skin == null || state.isInvisible) {
			return;
		}
		Laid kept = state.laid;
		long groups = state.groups;
		RenderType type = RenderTypes.entityCutoutCull(Mistinn.id("textures/entity/" + state.paint + ".png"));
		poseStack.pushPose();
		poseStack.scale(state.scale, state.scale, state.scale);
		collector.submitCustomGeometry(poseStack, type, (pose, into) -> Skinner.draw(skin, kept.at, kept.light, groups, state.tone, OverlayTexture.NO_OVERLAY, pose, into));
		if (state.glow != null) {
			collector.submitCustomGeometry(poseStack, RenderTypes.eyes(Mistinn.id("textures/entity/" + state.glow + ".png")),
				(pose, into) -> Skinner.glow(skin, kept.at, kept.burns, groups, OverlayTexture.NO_OVERLAY, LightCoordsUtil.FULL_BRIGHT, pose, into));
		}
		poseStack.popPose();
	}

	@Override
	protected float getShadowRadius(final BodyRenderState state) {
		return state.shade;
	}

	@Override
	protected AABB getBoundingBoxForCulling(final T entity, final float partialTicks) {
		return super.getBoundingBoxForCulling(entity, partialTicks).inflate(entity.reach(), entity.reach() * 0.6, entity.reach());
	}
}
