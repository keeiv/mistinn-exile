package life.shizune.mistinn.client.still;

import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.Mth;

/**
 * The player's shape with none of a player's business: no armour, no swing, no one's settings. The head and the body are
 * drawn one at a time, so that a body in the hunter's own clothes can have a head with nothing on the front of it.
 */
final class FigureModel extends Model<FigureModel.Look> {
	/** How it is drawn this frame; {@code face} for the head alone, otherwise everything but the head. */
	record Look(boolean face, float head, float nod, float arm, float sway) {
	}

	private final ModelPart head;
	private final ModelPart body;
	private final ModelPart rightArm;
	private final ModelPart leftArm;
	private final ModelPart rightLeg;
	private final ModelPart leftLeg;

	FigureModel(final ModelPart root) {
		super(root, RenderTypes::entityCutout);
		this.head = root.getChild("head");
		this.body = root.getChild("body");
		this.rightArm = root.getChild("right_arm");
		this.leftArm = root.getChild("left_arm");
		this.rightLeg = root.getChild("right_leg");
		this.leftLeg = root.getChild("left_leg");
	}

	@Override
	public void setupAnim(final Look look) {
		super.setupAnim(look);
		this.head.visible = look.face;
		this.body.visible = !look.face;
		this.rightArm.visible = !look.face;
		this.leftArm.visible = !look.face;
		this.rightLeg.visible = !look.face;
		this.leftLeg.visible = !look.face;
		this.head.yRot = look.head * Mth.DEG_TO_RAD;
		this.head.xRot = look.nod * Mth.DEG_TO_RAD;
		// a little to one side: it has stood a long time
		this.head.zRot = look.sway * 0.12F;
		this.rightArm.xRot = -look.arm * 1.5F + look.sway * 0.04F;
		this.rightArm.zRot = 0.05F;
		this.leftArm.xRot = -look.sway * 0.05F;
		this.leftArm.zRot = -0.05F;
	}
}
