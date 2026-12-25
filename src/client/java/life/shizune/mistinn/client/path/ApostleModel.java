package life.shizune.mistinn.client.path;

import java.util.List;
import life.shizune.mistinn.client.anim.WeaponSwings;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.util.Mth;

/**
 * The player's shape (its layer, sleeves and all), moved by 3412's choreography ({@link ApostleRenderState#pose()}): the weapon arm, the other hand
 * (closed on the grip of a two-handed branch while the grip track says so), the torso's turn and lean and the legs'
 * step, the way a hunter's own blows are posed; and the head. The legs walk underneath whatever the stance holds.
 */
public class ApostleModel extends HumanoidModel<ApostleRenderState> {
	private static final float D = Mth.DEG_TO_RAD;

	public ApostleModel(final ModelPart root) {
		super(root);
	}

	@Override
	public void setupAnim(final ApostleRenderState apostle) {
		super.setupAnim(apostle);
		if (!apostle.posed) {
			this.shoulder(apostle);
			return;
		}
		float[] a = apostle.arms;
		float bodyY = a[6] * D;
		this.body.yRot = bodyY;
		this.body.xRot += a[7] * D;
		this.body.zRot = apostle.limbs[2] * D;
		// the shoulders ride on the turning torso
		this.rightArm.z = Mth.sin(bodyY) * 5.0F * apostle.ageScale;
		this.rightArm.x = -Mth.cos(bodyY) * 5.0F * apostle.ageScale;
		this.leftArm.z = -Mth.sin(bodyY) * 5.0F * apostle.ageScale;
		this.leftArm.x = Mth.cos(bodyY) * 5.0F * apostle.ageScale;
		this.rightArm.xRot = a[0] * D;
		this.rightArm.yRot = a[1] * D + bodyY;
		this.rightArm.zRot = a[2] * D;
		this.leftArm.xRot = a[3] * D;
		this.leftArm.yRot = a[4] * D + bodyY;
		this.leftArm.zRot = a[5] * D;
		this.shoulder(apostle);
		if (apostle.twoHanded) {
			WeaponSwings.grip(this, this.rightArm, this.leftArm, 1, Mth.clamp(a[ApostleRenderState.GRIP], 0.0F, 1.0F));
		}
		if (apostle.reaching > 0.0F) {
			// the arm hangs down +y; turned back by x and round by y it points along the line
			float down = Mth.clamp(apostle.reach.y, -1.0F, 1.0F);
			this.leftArm.xRot = toward(apostle.reaching, this.leftArm.xRot, (float) -Math.acos(down));
			this.leftArm.yRot = toward(apostle.reaching, this.leftArm.yRot, (float) Math.atan2(-apostle.reach.x, -apostle.reach.z));
			this.leftArm.zRot *= 1.0F - apostle.reaching;
		}
		// a leg that is felt is not swung as far
		this.leftLeg.xRot *= 1.0F - 0.5F * apostle.wounds[life.shizune.mistinn.body.BodyPart.LEFT_LEG.ordinal()];
		this.rightLeg.xRot *= 1.0F - 0.5F * apostle.wounds[life.shizune.mistinn.body.BodyPart.RIGHT_LEG.ordinal()];
		// the left leg steps into the blow, the right braces
		this.leftLeg.xRot += a[8] * D;
		this.rightLeg.xRot += a[9] * D;
		this.rightLeg.zRot = apostle.limbs[3] * D;
		this.leftLeg.zRot = apostle.limbs[4] * D;
		this.rightLeg.yRot = apostle.limbs[6] * D;
		this.leftLeg.yRot = apostle.limbs[7] * D;
		this.head.xRot += apostle.limbs[0] * D;
		this.head.yRot += apostle.limbs[1] * D;
		this.head.zRot = apostle.limbs[5] * D;
		// the torso leans about the hips, not the neck: the neck, and the head and shoulders on it, go where that puts
		// them, and the legs stay under the body
		float[] neck = hips(this.body.xRot, this.body.yRot, this.body.zRot);
		for (ModelPart part : List.of(this.body, this.head, this.rightArm, this.leftArm)) {
			part.x += neck[0] * apostle.ageScale;
			part.y += neck[1] * apostle.ageScale;
			part.z += neck[2] * apostle.ageScale;
		}
	}

	/** From one angle toward another by the short way round (radians). */
	private static float toward(final float by, final float from, final float to) {
		return from + by * Mth.wrapDegrees((to - from) / D) * D;
	}

	/** How far the neck is carried, in pixels, when a torso twelve high turns about its hips by these angles (radians). */
	public static float[] hips(final float x, final float y, final float z) {
		float x1 = -12.0F * Mth.sin(x) * Mth.sin(y);
		float y1 = -12.0F * Mth.cos(x);
		float z1 = -12.0F * Mth.sin(x) * Mth.cos(y);
		return new float[] {x1 * Mth.cos(z) - y1 * Mth.sin(z), 12.0F + x1 * Mth.sin(z) + y1 * Mth.cos(z), z1};
	}

	/** What the weapon arm's shoulder gives for the hand to be where it has to be. */
	private void shoulder(final ApostleRenderState apostle) {
		this.rightArm.x += apostle.limbs[ApostleRenderState.SHOULDER] * apostle.ageScale;
		this.rightArm.y += apostle.limbs[ApostleRenderState.SHOULDER + 1] * apostle.ageScale;
		this.rightArm.z += apostle.limbs[ApostleRenderState.SHOULDER + 2] * apostle.ageScale;
	}
}
