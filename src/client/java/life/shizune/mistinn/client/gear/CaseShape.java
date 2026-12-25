package life.shizune.mistinn.client.gear;

import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.client.flow.ScabbardShape;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.HumanoidArm;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;

/**
 * The skytow case as it hangs on a belt, for whoever's model carries it: it pivots at its top loop, on the outside of the
 * left hip, sways with the step, and shows a light for each bug at home.
 */
public final class CaseShape {
	public static final Identifier TEXTURE = Mistinn.id("textures/entity/gear/skytow_case.png");
	private static final float SCALE = 0.235F;
	/** How far round it is turned to show its lights beside the leg, hung on a scabbard. */
	private static final float FACE_OUT = -1.35F;

	private final ModelPart loop;
	private final RigFit fit;

	/** The case in {@code body}, a body part baked from {@link GearLayer#CASE_LAYER}. */
	public CaseShape(final ModelPart body, final EntityRendererProvider.Context context) {
		this.loop = body.getChild("loop");
		this.fit = new RigFit(context.getEquipmentAssets());
	}

	/** Hangs it for this frame: from the scabbard, if one is worn, else over the rig, straight down though the body stoops by {@code stoop}, with this many lights. */
	public void hang(final HumanoidRenderState state, final @Nullable Integer rig, final float stoop, final int bugs, final ScabbardShape.@Nullable Worn scabbard) {
		int side = state.mainArm == HumanoidArm.RIGHT ? 1 : -1;
		if (scabbard == null) {
			this.fit.placeCase(this.loop, state, rig);
		} else {
			// a scabbard at the hip has the case hung on it, on whichever side that is
			Vector3f hook = ScabbardShape.hook(scabbard, side, state.isCrouching).mul(16.0F);
			this.loop.setPos(hook.x, hook.y, hook.z);
		}
		this.loop.xScale = SCALE;
		this.loop.yScale = SCALE;
		this.loop.zScale = SCALE;
		float step = Mth.sin(state.walkAnimationPos * 0.6662F - 0.6F) * Math.min(1.0F, state.walkAnimationSpeed);
		if (scabbard == null) {
			this.loop.yRot = -0.65F;
			this.loop.zRot = -0.10F + step * 0.13F;
			this.loop.xRot = -0.16F - 0.20F * Math.abs(step) - stoop;
		} else {
			// straight down first, however the body stoops, then its face out from the leg, then the swing of the step
			Vector3f turned = new Quaternionf().rotationX(-stoop + step * 0.13F).rotateY(side * FACE_OUT).rotateX(-0.12F - 0.10F * Math.abs(step)).getEulerAnglesZYX(new Vector3f());
			this.loop.setRotation(turned.x, turned.y, turned.z);
		}
		this.loop.getChild("first").visible = bugs >= 1;
		this.loop.getChild("second").visible = bugs >= 2;
		this.loop.getChild("wild").visible = bugs >= 3;
	}
}
