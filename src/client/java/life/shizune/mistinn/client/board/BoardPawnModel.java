package life.shizune.mistinn.client.board;

import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.board.BoardPawn;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * 鹽卒的模型: a pawn off a board, pressed from salt. A wide foot, a narrower skirt, a waisted body with a collar, and
 * a blunt head; no legs. Two short arms come off the body under the collar: the right carries a salt spike held
 * forward, the left a slab of a shield that only the heavy ones are given.
 * <p>
 * It has no legs to walk on, so it goes in small hops, leaning into each one. A blow is the spike arm drawn back
 * and driven out; the sling's is the same arm thrown over the head.
 */
public class BoardPawnModel extends EntityModel<BoardPawnState> {
	public static final ModelLayerLocation LAYER = new ModelLayerLocation(Mistinn.id("board_pawn"), "main");

	private final ModelPart foot;
	private final ModelPart body;
	private final ModelPart head;
	private final ModelPart armRight;
	private final ModelPart armLeft;
	private final ModelPart spike;
	private final ModelPart shield;

	public BoardPawnModel(final ModelPart root) {
		super(root);
		this.foot = root.getChild("foot");
		this.body = this.foot.getChild("body");
		this.head = this.body.getChild("head");
		this.armRight = this.body.getChild("arm_right");
		this.armLeft = this.body.getChild("arm_left");
		this.spike = this.armRight.getChild("spike");
		this.shield = this.armLeft.getChild("shield");
	}

	public static LayerDefinition definition() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition foot = root.addOrReplaceChild("foot", CubeListBuilder.create()
			.texOffs(0, 0).addBox(-4.0F, -3.0F, -4.0F, 8.0F, 3.0F, 8.0F)
			.texOffs(0, 11).addBox(-3.0F, -6.0F, -3.0F, 6.0F, 3.0F, 6.0F),
			PartPose.offset(0.0F, 24.0F, 0.0F));
		PartDefinition body = foot.addOrReplaceChild("body", CubeListBuilder.create()
			.texOffs(0, 20).addBox(-2.5F, -8.0F, -2.5F, 5.0F, 8.0F, 5.0F)
			.texOffs(24, 11).addBox(-3.5F, -9.0F, -3.5F, 7.0F, 1.0F, 7.0F),
			PartPose.offset(0.0F, -6.0F, 0.0F));
		body.addOrReplaceChild("head", CubeListBuilder.create()
			.texOffs(32, 0).addBox(-2.5F, -5.0F, -2.5F, 5.0F, 5.0F, 5.0F),
			PartPose.offset(0.0F, -9.0F, 0.0F));
		PartDefinition armRight = body.addOrReplaceChild("arm_right", CubeListBuilder.create()
			.texOffs(20, 20).addBox(-2.0F, 0.0F, -1.0F, 2.0F, 6.0F, 2.0F),
			PartPose.offset(-2.5F, -7.5F, 0.0F));
		armRight.addOrReplaceChild("spike", CubeListBuilder.create()
			.texOffs(0, 33).addBox(-1.5F, 4.5F, -10.0F, 1.0F, 1.0F, 12.0F),
			PartPose.ZERO);
		PartDefinition armLeft = body.addOrReplaceChild("arm_left", CubeListBuilder.create()
			.texOffs(28, 20).addBox(0.0F, 0.0F, -1.0F, 2.0F, 6.0F, 2.0F),
			PartPose.offset(2.5F, -7.5F, 0.0F));
		armLeft.addOrReplaceChild("shield", CubeListBuilder.create()
			.texOffs(26, 33).addBox(2.0F, -1.0F, -3.5F, 1.0F, 8.0F, 7.0F),
			PartPose.ZERO);
		return LayerDefinition.create(mesh, 64, 64);
	}

	@Override
	public void setupAnim(final BoardPawnState state) {
		super.setupAnim(state);
		this.shield.visible = state.kind == BoardPawn.Kind.HEAVY;
		this.spike.visible = state.kind != BoardPawn.Kind.SLING;
		float pace = Math.min(1.0F, state.walkAnimationSpeed);
		// no legs: it goes in hops, up on the first half of each and leaning the way it goes
		float hop = Math.abs(Mth.sin(state.walkAnimationPos * 0.9F)) * pace;
		this.foot.y -= hop * 2.5F;
		this.foot.xRot += hop * 0.12F;
		this.body.xRot += pace * 0.1F;
		this.head.yRot += state.yRot * Mth.DEG_TO_RAD * 0.6F;
		this.head.xRot += state.xRot * Mth.DEG_TO_RAD * 0.6F;
		float breath = Mth.sin(state.ageInTicks * 0.08F) * 0.03F;
		this.armRight.xRot += -0.5F + breath;
		this.armLeft.xRot += -0.2F - breath;
		this.armLeft.zRot -= 0.1F;
		if (state.blow > 0.0F) {
			float drive = Mth.sin(state.blow * Mth.PI);
			if (state.kind == BoardPawn.Kind.SLING) {
				this.armRight.xRot += -2.4F * drive;
				this.body.xRot += 0.15F * drive;
			} else {
				// back on the first third, out for the rest
				float back = Mth.sin(Math.min(1.0F, state.blow * 3.0F) * Mth.PI);
				this.armRight.xRot += 0.5F * back - 0.9F * drive;
				this.armRight.z -= 3.0F * drive;
				this.body.xRot += 0.2F * drive;
				this.body.yRot -= 0.25F * drive;
			}
		}
	}
}
