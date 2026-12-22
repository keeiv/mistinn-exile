package life.shizune.mistinn.client.gear;

import life.shizune.mistinn.Mistinn;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;

/**
 * The skytow case as it hangs on a belt, for whoever's model carries it: it pivots at its top loop, on the outside of the
 * left hip, sways with the step, and shows a light for each bug at home.
 */
public final class CaseShape {
	public static final Identifier TEXTURE = Mistinn.id("textures/entity/gear/skytow_case.png");
	private static final float SCALE = 0.235F;

	private final ModelPart loop;
	private final RigFit fit;

	/** The case in {@code body}, a body part baked from {@link GearLayer#CASE_LAYER}. */
	public CaseShape(final ModelPart body, final EntityRendererProvider.Context context) {
		this.loop = body.getChild("loop");
		this.fit = new RigFit(context.getEquipmentAssets());
	}

	/** Hangs it for this frame: over the rig worn, if one is, straight down though the body stoops by {@code stoop}, with this many lights. */
	public void hang(final HumanoidRenderState state, final @Nullable Integer rig, final float stoop, final int bugs) {
		this.fit.placeCase(this.loop, state, rig);
		this.loop.xScale = SCALE;
		this.loop.yScale = SCALE;
		this.loop.zScale = SCALE;
		float step = Mth.sin(state.walkAnimationPos * 0.6662F - 0.6F) * Math.min(1.0F, state.walkAnimationSpeed);
		this.loop.yRot = -0.65F;
		this.loop.zRot = -0.10F + step * 0.13F;
		this.loop.xRot = -0.16F - 0.20F * Math.abs(step) - stoop;
		this.loop.getChild("first").visible = bugs >= 1;
		this.loop.getChild("second").visible = bugs >= 2;
		this.loop.getChild("wild").visible = bugs >= 3;
	}
}
