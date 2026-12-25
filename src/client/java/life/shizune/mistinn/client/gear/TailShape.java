package life.shizune.mistinn.client.gear;

import life.shizune.mistinn.Mistinn;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.resources.Identifier;

/**
 * The fox's tail as it is worn: a slim root at the back of the belt, a great puff of fur in one
 * even curve, and a blunt tip curling over; locks of fur lie across the seams. On it is what its first owner wore: a black
 * band with red chevrons, a white frill with red lines, two streamers from a buckle and a cassette player on a strap. How it
 * moves is {@link TailMotion}'s.
 */
final class TailShape {
	static final Identifier TEXTURE = Mistinn.id("textures/entity/gear/fox_tail.png");

	/**
	 * One box: its name, its size, where its faces are on the sheet, how far it bends up from the one before when nothing
	 * moves it, in degrees, and how far it stands in the one before, so that no bend opens a gap.
	 */
	record Joint(String name, int wide, int high, int u, int v, float bend, float into) {
	}

	static final Joint[] JOINTS = {
		new Joint("root", 3, 3, 48, 13, 48.0F, 0.0F),
		new Joint("neck", 5, 3, 28, 22, 16.0F, 1.0F),
		new Joint("low", 7, 5, 32, 0, 24.0F, 1.0F),
		new Joint("mid", 8, 5, 0, 0, 27.0F, 0.02F),
		new Joint("high", 7, 5, 0, 13, 32.0F, 0.02F),
		new Joint("tip", 5, 4, 28, 13, 34.0F, 0.02F),
		new Joint("end", 3, 3, 48, 19, 30.0F, 0.02F)
	};
	/** The joint the streamers are tied to, where the fur begins, and where the cassette player hangs. */
	static final int NECK = 1;
	static final int LOW = 2;
	static final int MID = 3;
	private static final int HIGH = 4;
	/** Where it leaves the body: the back of the belt, under a pack. */
	private static final float UP = 11.2F;
	private static final float BACK = 1.6F;

	private final ModelPart body;
	private final ModelPart[] joints = new ModelPart[JOINTS.length];
	/** What hangs and keeps pointing at the ground: the streamers, and the cassette player. */
	private final ModelPart ribbons;
	private final ModelPart player;

	/** The tail in {@code body}, a body part baked from {@link GearLayer#TAIL_LAYER}. */
	TailShape(final ModelPart body) {
		this.body = body;
		ModelPart part = body;
		for (int i = 0; i < JOINTS.length; i++) {
			part = part.getChild(JOINTS[i].name());
			this.joints[i] = part;
		}
		this.ribbons = this.joints[NECK].getChild("ribbons");
		this.player = this.joints[MID].getChild("player");
	}

	static LayerDefinition definition() {
		MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F);
		PartDefinition part = mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create(), PartPose.ZERO);
		float end = 0.0F;
		for (int i = 0; i < JOINTS.length; i++) {
			Joint joint = JOINTS[i];
			float half = joint.wide() / 2.0F;
			// the fur is hinged at its outer edge, so that the back of the curve is one surface and what overlaps is inside
			part = part.addOrReplaceChild(joint.name(), CubeListBuilder.create().texOffs(joint.u(), joint.v())
				.addBox(-half, 0.0F, i < LOW ? -half : 0.0F, joint.wide(), joint.high(), joint.wide()),
				i == 0 ? PartPose.offset(0.0F, UP, BACK) : PartPose.offset(0.0F, end - joint.into(), i == LOW ? -half : 0.0F));
			end = joint.high();
			switch (i) {
				case NECK -> {
					collar(part);
					streamers(part);
				}
				case MID -> {
					locks(part, 4.0F, 24, 0);
					player(part);
				}
				case HIGH -> locks(part, 3.5F, 40, 16);
				default -> {
				}
			}
		}
		return LayerDefinition.create(mesh, 64, 64);
	}

	/** Round the root: the black band with the red chevrons, and the white frill it holds. */
	private static void collar(final PartDefinition neck) {
		neck.addOrReplaceChild("band", CubeListBuilder.create().texOffs(32, 30).addBox(-3.0F, -0.4F, -3.0F, 6, 2, 6, new CubeDeformation(-0.1F)), PartPose.ZERO);
		neck.addOrReplaceChild("frill", CubeListBuilder.create().texOffs(0, 30).addBox(-4.0F, 1.2F, -4.0F, 8, 2, 8, new CubeDeformation(0.0F, -0.1F, 0.0F)), PartPose.ZERO);
	}

	/** Locks of fur that stand off the joint {@code out} from its middle, across the seam to the next: one on each side, and behind. */
	private static void locks(final PartDefinition joint, final float out, final int u, final int behind) {
		CubeDeformation thin = new CubeDeformation(-0.2F, 0.0F, 0.0F);
		joint.addOrReplaceChild("lock_left", CubeListBuilder.create().texOffs(u, 52).addBox(-0.5F, 0.0F, -1.5F, 1, 4, 3, thin),
			PartPose.offsetAndRotation(out - 0.55F, 1.4F, out - 0.8F, 0.0F, 0.0F, -0.15F));
		joint.addOrReplaceChild("lock_right", CubeListBuilder.create().texOffs(u + 8, 52).addBox(-0.5F, 0.0F, -1.5F, 1, 4, 3, thin),
			PartPose.offsetAndRotation(0.55F - out, 1.8F, out + 0.4F, 0.0F, 0.0F, 0.15F));
		CubeDeformation flat = new CubeDeformation(0.0F, 0.0F, -0.2F);
		if (behind == 0) {
			joint.addOrReplaceChild("lock_behind", CubeListBuilder.create().texOffs(0, 52).addBox(-1.5F, 0.0F, -0.5F, 3, 4, 1, flat),
				PartPose.offsetAndRotation(-1.8F, 1.0F, 0.3F, -0.17F, 0.0F, 0.1F));
			joint.addOrReplaceChild("lock_beside", CubeListBuilder.create().texOffs(8, 52).addBox(-1.5F, 0.0F, -0.5F, 3, 4, 1, flat),
				PartPose.offsetAndRotation(1.9F, 0.5F, 0.3F, -0.15F, 0.0F, -0.1F));
		} else {
			joint.addOrReplaceChild("lock_behind", CubeListBuilder.create().texOffs(behind, 52).addBox(-1.5F, 0.0F, -0.5F, 3, 4, 1, flat),
				PartPose.offsetAndRotation(0.4F, 0.9F, 0.3F, -0.17F, 0.0F, 0.0F));
		}
	}

	/** The steel buckle at the left of the band, and the two narrow streamers it holds, black with a red lining, one longer. */
	private static void streamers(final PartDefinition neck) {
		neck.addOrReplaceChild("buckle", CubeListBuilder.create().texOffs(12, 40).addBox(2.6F, -0.9F, -1.5F, 1, 3, 3, new CubeDeformation(0.05F)), PartPose.ZERO);
		CubeDeformation thin = new CubeDeformation(0.0F, 0.0F, -0.35F);
		PartDefinition ribbons = neck.addOrReplaceChild("ribbons", CubeListBuilder.create(), PartPose.offset(3.9F, 0.8F, -0.6F));
		ribbons.addOrReplaceChild("long", CubeListBuilder.create().texOffs(0, 40).addBox(-1.0F, 0.0F, -0.5F, 2, 9, 1, thin), PartPose.offsetAndRotation(0.2F, 0.0F, 0.7F, 0.1F, 0.9F, -0.14F));
		ribbons.addOrReplaceChild("short", CubeListBuilder.create().texOffs(6, 40).addBox(-1.0F, 0.0F, -0.5F, 2, 7, 1, thin), PartPose.offsetAndRotation(0.0F, 0.2F, -0.8F, -0.16F, 0.6F, -0.05F));
	}

	/** The cassette player on its short strap, at the right side. */
	private static void player(final PartDefinition mid) {
		PartDefinition player = mid.addOrReplaceChild("player", CubeListBuilder.create().texOffs(54, 40).addBox(-0.5F, 0.0F, -0.5F, 1, 3, 1, new CubeDeformation(-0.2F, 0.0F, -0.2F)),
			PartPose.offset(-4.5F, 1.4F, 3.0F));
		player.addOrReplaceChild("case", CubeListBuilder.create().texOffs(44, 40).addBox(-2.0F, 0.0F, -0.5F, 4, 3, 1, new CubeDeformation(0.05F)),
			PartPose.offsetAndRotation(-0.3F, 2.8F, 0.0F, 0.0F, 1.57F, 0.0F));
	}

	/** Sets it for this frame, though the body stoops by {@code stoop}. */
	void hang(final AvatarRenderState state, final float stoop) {
		TailMotion.Frame frame = state.getData(TailMotion.KEY);
		if (frame != null) {
			frame.tail().pose(this.joints, this.body, frame.partial(), stoop);
			frame.tail().dangle(this.ribbons, this.player, frame.partial());
		}
	}
}
