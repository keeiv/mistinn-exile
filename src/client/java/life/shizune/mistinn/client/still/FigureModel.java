package life.shizune.mistinn.client.still;

import life.shizune.mistinn.client.path.ApostleModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * The player's shape with none of a player's business: no armour, no swing, no one's settings. The head and the body are
 * drawn one at a time, so that a body in the hunter's own clothes can have a head with nothing on the front of it.
 */
final class FigureModel extends Model<FigureModel.Look> {
	/** How it is drawn this frame, every joint of it as {@link Motion} lays it out; {@code face} for the head alone, otherwise everything but the head. */
	record Look(boolean face, float[] pose) {
		/** A right arm and nothing else, about its own shoulder. */
		static final Look ARM = new Look(false, new float[0]);
	}

	private static final float SHOULDER = 5.0F;
	private static final float HIP = 1.9F;
	private static final float TRUNK = 12.0F;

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
		if (look == Look.ARM) {
			for (ModelPart part : new ModelPart[] {this.head, this.body, this.leftArm, this.rightLeg, this.leftLeg}) {
				part.visible = false;
			}
			this.rightArm.visible = true;
			this.rightArm.setPos(0.0F, 0.0F, 0.0F);
			this.rightArm.setRotation(0.0F, 0.0F, 0.0F);
			return;
		}
		this.head.visible = look.face;
		for (ModelPart part : new ModelPart[] {this.body, this.rightArm, this.leftArm, this.rightLeg, this.leftLeg}) {
			part.visible = !look.face;
		}
		float[] pose = look.pose;
		turn(this.body, pose, Motion.BODY);
		turn(this.head, pose, Motion.HEAD);
		turn(this.rightLeg, pose, Motion.RIGHT_LEG);
		turn(this.leftLeg, pose, Motion.LEFT_LEG);
		this.rightLeg.setPos(-HIP, TRUNK + pose[Motion.RIGHT_LEG + 3], 0.0F);
		this.leftLeg.setPos(HIP, TRUNK + pose[Motion.LEFT_LEG + 3], 0.0F);
		// the trunk leans about the hips, and takes the neck and the shoulders with it
		float[] neck = ApostleModel.hips(this.body.xRot, this.body.yRot, this.body.zRot);
		float across = Mth.cos(this.body.yRot) * SHOULDER;
		float ahead = Mth.sin(this.body.yRot) * SHOULDER;
		this.body.setPos(neck[0], neck[1], neck[2]);
		this.head.setPos(neck[0], neck[1], neck[2]);
		arm(this.rightArm, pose, Motion.RIGHT_ARM);
		arm(this.leftArm, pose, Motion.LEFT_ARM);
		this.rightArm.setPos(neck[0] - across + pose[Motion.RIGHT_OFF], neck[1] + 2.0F + pose[Motion.RIGHT_OFF + 1], neck[2] + ahead + pose[Motion.RIGHT_OFF + 2]);
		this.leftArm.setPos(neck[0] + across + pose[Motion.LEFT_OFF], neck[1] + 2.0F + pose[Motion.LEFT_OFF + 1], neck[2] - ahead + pose[Motion.LEFT_OFF + 2]);
	}

	private static void turn(final ModelPart part, final float[] pose, final int from) {
		part.setRotation(pose[from] * Mth.DEG_TO_RAD, pose[from + 1] * Mth.DEG_TO_RAD, pose[from + 2] * Mth.DEG_TO_RAD);
	}

	private static void arm(final ModelPart part, final float[] pose, final int from) {
		Vector3f turned = new Quaternionf(pose[from], pose[from + 1], pose[from + 2], pose[from + 3]).normalize().getEulerAnglesZYX(new Vector3f());
		part.setRotation(turned.x, turned.y, turned.z);
	}
}
