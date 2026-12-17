package life.shizune.mistinn.client.hunt;

import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.hunt.HuntBeast;
import life.shizune.mistinn.hunt.Longscale;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

import static life.shizune.mistinn.client.hunt.CinderbackModel.fall;
import static life.shizune.mistinn.client.hunt.CinderbackModel.rise;

/**
 * 長鱗類的模型: the body of the dunecoil and its kin. A serpent of eight segments, each hung from the one in front: a
 * wedge of a head with a frill of horn plates, tall dorsal fins on the middle four segments, and a tail ending in a flat
 * spade. The boxes between the GENERATED markers come from the longscale's model spec together with its 512x256 texture
 * layout; do not edit them by hand.
 * <p>
 * It moves in waves that run from the head to the tail. Every move shows its windup: the head drawn back in an S before
 * it strikes, the body bent hard one way before it swings round, the frill spread before it sprays, and before it dives
 * the head rises and then plunges, the body following it down segment by segment. Coming up, the head bursts out first and
 * stands high before it falls. A broken head loses its frill, torn fins fall away, a cut tail loses its last segment.
 */
public class LongscaleModel extends EntityModel<GreatBeastRenderState> {
	public static final ModelLayerLocation LAYER = new ModelLayerLocation(Mistinn.id("longscale"), "main");

	/** How far under the ground it sinks when it dives, in model units. */
	private static final float DEPTH = 22.0F;
	/** How long each segment is, in model units. */
	private static final float SEGMENT = 15.0F;

	private final ModelPart root;
	private final ModelPart head;
	private final ModelPart jaw;
	private final ModelPart frill;
	private final ModelPart[] segments = new ModelPart[8];
	private final ModelPart[] fins = new ModelPart[4];

	public LongscaleModel(final ModelPart root) {
		super(root);
		this.root = root;
		ModelPart at = root;
		for (int i = 0; i < this.segments.length; i++) {
			at = at.getChild("seg_" + (i + 1));
			this.segments[i] = at;
		}
		this.head = this.segments[0].getChild("head");
		this.jaw = this.head.getChild("jaw");
		this.frill = this.head.getChild("frill");
		for (int i = 0; i < this.fins.length; i++) {
			this.fins[i] = this.segments[i + 1].getChild("fin_" + (i + 2));
		}
	}

	/** The longscale's boxes and their place on the texture. */
	public static LayerDefinition createBodyLayer() {
		// BEGIN GENERATED LAYER
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition seg1 = root.addOrReplaceChild("seg_1", CubeListBuilder.create()
			// body_1
			.texOffs(118, 0).addBox(-6.0F, -6.0F, 0.0F, 12.0F, 12.0F, 16.0F)
			// belly_1
			.texOffs(276, 30).addBox(-4.5F, 5.75F, 2.0F, 9.0F, 1.0F, 12.0F, new CubeDeformation(0.02F)),
			PartPose.offsetAndRotation(0.0F, 18.0F, -24.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition head = seg1.addOrReplaceChild("head", CubeListBuilder.create()
			// skull
			.texOffs(232, 0).addBox(-6.0F, -5.0F, -16.0F, 12.0F, 10.0F, 17.0F)
			// snout
			.texOffs(198, 30).addBox(-4.5F, -2.25F, -23.0F, 9.0F, 7.0F, 7.0F)
			// brow_l
			.texOffs(402, 30).addBox(-6.75F, -5.75F, -14.0F, 4.0F, 3.0F, 8.0F)
			// brow_r
			.texOffs(427, 30).addBox(2.75F, -5.75F, -14.0F, 4.0F, 3.0F, 8.0F)
			// teeth_l
			.texOffs(478, 30).addBox(-4.5F, 4.5F, -22.75F, 2.0F, 1.0F, 9.0F, new CubeDeformation(0.02F))
			// teeth_r
			.texOffs(0, 53).addBox(2.5F, 4.5F, -22.75F, 2.0F, 1.0F, 9.0F, new CubeDeformation(0.02F)),
			PartPose.offsetAndRotation(0.0F, -1.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		head.addOrReplaceChild("jaw", CubeListBuilder.create()
			// jaw_box
			.texOffs(444, 0).addBox(-5.5F, 1.5F, -17.0F, 11.0F, 3.0F, 19.0F),
			PartPose.offsetAndRotation(0.0F, 2.5F, -5.0F, 0.0F, 0.0F, 0.0F));
		head.addOrReplaceChild("frill", CubeListBuilder.create()
			// frill_l
			.texOffs(360, 30).addBox(-13.0F, -7.0F, -1.0F, 8.0F, 11.0F, 2.0F)
			// frill_r
			.texOffs(381, 30).addBox(5.0F, -7.0F, -1.0F, 8.0F, 11.0F, 2.0F)
			// frill_top
			.texOffs(23, 53).addBox(-5.0F, -9.0F, -1.0F, 10.0F, 7.0F, 2.0F)
			// horn_l
			.texOffs(452, 30).addBox(-10.0F, -12.0F, 0.0F, 2.0F, 7.0F, 4.0F)
			// horn_r
			.texOffs(465, 30).addBox(8.0F, -12.0F, 0.0F, 2.0F, 7.0F, 4.0F),
			PartPose.offsetAndRotation(0.0F, -3.0F, -2.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition seg2 = seg1.addOrReplaceChild("seg_2", CubeListBuilder.create()
			// body_2
			.texOffs(0, 0).addBox(-6.5F, -6.75F, 0.0F, 13.0F, 13.0F, 16.0F),
			PartPose.offsetAndRotation(0.0F, 0.0F, 15.0F, 0.0F, 0.0F, 0.0F));
		seg2.addOrReplaceChild("fin_2", CubeListBuilder.create()
			// fin_box_2
			.texOffs(68, 30).addBox(-0.5F, -8.25F, 2.0F, 1.0F, 8.0F, 12.0F),
			PartPose.offsetAndRotation(0.0F, -6.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition seg3 = seg2.addOrReplaceChild("seg_3", CubeListBuilder.create()
			// body_3
			.texOffs(59, 0).addBox(-6.5F, -6.75F, 0.0F, 13.0F, 13.0F, 16.0F)
			// belly_3
			.texOffs(231, 30).addBox(-5.0F, 5.75F, 2.0F, 10.0F, 1.0F, 12.0F, new CubeDeformation(0.02F)),
			PartPose.offsetAndRotation(0.0F, 0.0F, 15.0F, 0.0F, 0.0F, 0.0F));
		seg3.addOrReplaceChild("fin_3", CubeListBuilder.create()
			// fin_box_3
			.texOffs(0, 30).addBox(-0.5F, -10.25F, 2.0F, 1.0F, 10.0F, 12.0F),
			PartPose.offsetAndRotation(0.0F, -6.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition seg4 = seg3.addOrReplaceChild("seg_4", CubeListBuilder.create()
			// body_4
			.texOffs(175, 0).addBox(-6.0F, -6.0F, 0.0F, 12.0F, 12.0F, 16.0F),
			PartPose.offsetAndRotation(0.0F, 0.0F, 15.0F, 0.0F, 0.0F, 0.0F));
		seg4.addOrReplaceChild("fin_4", CubeListBuilder.create()
			// fin_box_4
			.texOffs(95, 30).addBox(-0.5F, -8.0F, 2.0F, 1.0F, 8.0F, 12.0F),
			PartPose.offsetAndRotation(0.0F, -6.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition seg5 = seg4.addOrReplaceChild("seg_5", CubeListBuilder.create()
			// body_5
			.texOffs(291, 0).addBox(-5.5F, -5.0F, 0.0F, 11.0F, 11.0F, 16.0F)
			// belly_5
			.texOffs(319, 30).addBox(-4.0F, 5.75F, 2.0F, 8.0F, 1.0F, 12.0F, new CubeDeformation(0.02F)),
			PartPose.offsetAndRotation(0.0F, 0.0F, 15.0F, 0.0F, 0.0F, 0.0F));
		seg5.addOrReplaceChild("fin_5", CubeListBuilder.create()
			// fin_box_5
			.texOffs(122, 30).addBox(-0.5F, -6.0F, 2.0F, 1.0F, 6.0F, 12.0F),
			PartPose.offsetAndRotation(0.0F, -5.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition seg6 = seg5.addOrReplaceChild("seg_6", CubeListBuilder.create()
			// body_6
			.texOffs(346, 0).addBox(-4.5F, -4.25F, 0.0F, 9.0F, 10.0F, 16.0F),
			PartPose.offsetAndRotation(0.0F, 0.5F, 15.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition seg7 = seg6.addOrReplaceChild("seg_7", CubeListBuilder.create()
			// body_7
			.texOffs(397, 0).addBox(-3.5F, -3.0F, 0.0F, 7.0F, 8.0F, 16.0F),
			PartPose.offsetAndRotation(0.0F, 0.5F, 15.0F, 0.0F, 0.0F, 0.0F));
		seg7.addOrReplaceChild("seg_8", CubeListBuilder.create()
			// body_8
			.texOffs(27, 30).addBox(-2.5F, -2.0F, 0.0F, 5.0F, 6.0F, 15.0F)
			// spade
			.texOffs(149, 30).addBox(-6.0F, 0.75F, 13.0F, 12.0F, 2.0F, 12.0F),
			PartPose.offsetAndRotation(0.0F, 1.0F, 15.0F, 0.0F, 0.0F, 0.0F));
		return LayerDefinition.create(mesh, 512, 256);
		// END GENERATED LAYER
	}

	@Override
	public void setupAnim(final GreatBeastRenderState state) {
		super.setupAnim(state);
		this.frill.visible = !state.broken[0];
		for (ModelPart fin : this.fins) {
			fin.visible = !state.broken[1];
		}
		this.segments[7].visible = !state.broken[2];
		float age = state.ageInTicks;
		float t = state.moveAge;
		if (state.sleeping) {
			this.coil(1.0F);
			this.head.xRot += 0.2F;
			this.root.y += Mth.sin(age * 0.045F) * 0.3F;
			return;
		}
		// the waves: faster and deeper as it moves, never quite still
		float speed = Math.min(1.0F, state.walkAnimationSpeed * 1.2F);
		float phase = state.walkAnimationPos * 0.5F + age * 0.05F;
		this.wave(phase, 0.08F + speed * 0.22F);
		this.head.yRot += Mth.clamp(state.yRot, -60.0F, 60.0F) * Mth.DEG_TO_RAD * 0.6F;
		this.head.xRot += state.xRot * Mth.DEG_TO_RAD * 0.4F;
		this.head.xRot -= 0.1F;
		if (state.angry) {
			// raging: the head held up, the frill spread, the jaw working
			this.raise(0.3F);
			this.frill.xRot -= 0.3F;
			this.jaw.xRot += 0.15F + Mth.sin(age * 0.6F) * 0.08F;
		}
		this.pose(state.move, t, age);
		if (state.entrance != null) {
			this.head.yRot += state.joint("joints.head_y");
			this.frill.zRot += state.joint("joints.frill_z");
			this.jaw.xRot += state.joint("joints.jaw_x");
			this.segments[0].yRot += state.joint("joints.segments_0_y");
			this.segments[1].yRot += state.joint("joints.segments_1_y");
			this.segments[2].yRot += state.joint("joints.segments_2_y");
			this.segments[3].yRot += state.joint("joints.segments_3_y");
			this.segments[4].yRot += state.joint("joints.segments_4_y");
			this.segments[5].yRot += state.joint("joints.segments_5_y");
			this.segments[6].yRot += state.joint("joints.segments_6_y");
			this.segments[7].yRot += state.joint("joints.segments_7_y");
			this.fins[0].zRot += state.joint("joints.fins_0_z");
			this.fins[1].zRot += state.joint("joints.fins_1_z");
			this.fins[2].zRot += state.joint("joints.fins_2_z");
			this.fins[3].zRot += state.joint("joints.fins_3_z");
		}
	}

	/** A wave along the body at this phase, each segment a little behind the one in front. */
	private void wave(final float phase, final float depth) {
		for (int i = 0; i < this.segments.length; i++) {
			this.segments[i].yRot += Mth.sin(phase - i * 0.7F) * depth;
		}
		this.head.yRot -= Mth.sin(phase + 0.7F) * depth * 0.6F;
	}

	/** The body bent round in a loose coil by this much. */
	private void coil(final float by) {
		for (int i = 1; i < this.segments.length; i++) {
			this.segments[i].yRot += by * 0.55F;
		}
		this.segments[0].yRot -= by * 0.4F;
	}

	/**
	 * The front of the body reared up off the ground by this much, the third segment staying down: the second rises from
	 * it and the first from the second, steeper, with the head held level at the top.
	 */
	private void raise(final float by) {
		float first = Mth.clamp(by * 0.95F, -0.4F, 1.35F);
		float second = Mth.clamp(by * 0.5F, -0.2F, 0.8F);
		this.segments[0].xRot -= first;
		this.segments[1].xRot -= second - first;
		this.segments[2].xRot += second;
		this.segments[0].z += SEGMENT * 2.0F - SEGMENT * (Mth.cos(first) + Mth.cos(second));
		this.segments[0].y -= SEGMENT * (Mth.sin(first) + Mth.sin(second));
		this.head.xRot += first * 0.75F;
	}

	private void pose(final int move, final float t, final float age) {
		switch (move) {
			case HuntBeast.ROAR -> {
				float up = rise(t, 8.0F) * fall(t, HuntBeast.ROAR_TIME - 8.0F, 8.0F);
				float shake = Mth.sin(age * 1.8F) * 0.04F * up;
				this.raise(up * 1.2F);
				this.frill.xRot -= up * 0.5F;
				this.jaw.xRot += up * 1.0F;
				this.head.zRot += shake;
				this.segments[7].yRot += shake * 6.0F;
			}
			case HuntBeast.STUNNED -> {
				float down = rise(t, 6.0F) * fall(t, 70.0F, 10.0F);
				this.head.xRot += down * 0.3F;
				this.head.zRot += down * (0.4F + Mth.sin(age * 0.3F) * 0.2F);
				this.jaw.xRot += down * 0.5F;
				this.coil(down * 0.3F);
			}
			case Longscale.BITE -> {
				// drawn back in an S, then the head flung forward along the ground
				float draw = rise(t, Longscale.BITE_AT - 2.0F) * (1.0F - rise(t - Longscale.BITE_AT + 2.0F, 2.0F));
				float strike = rise(t - Longscale.BITE_AT + 2.0F, 2.0F) * fall(t, Longscale.BITE_AT + 4.0F, 6.0F);
				this.raise(draw * 0.9F);
				this.segments[0].yRot += draw * 0.4F;
				this.segments[1].yRot -= draw * 0.7F;
				this.segments[2].yRot += draw * 0.5F;
				this.segments[0].z -= strike * 6.0F;
				this.segments[0].xRot += strike * 0.25F;
				this.head.xRot -= strike * 0.2F;
				this.jaw.xRot += draw * 0.8F + strike * 0.4F;
				this.frill.xRot -= draw * 0.3F;
			}
			case Longscale.SWEEP -> {
				// the body bent hard one way, then the whole length swung round the other
				float bend = rise(t, Longscale.SWEEP_FROM - 2.0F) * (1.0F - rise(t - Longscale.SWEEP_FROM, 3.0F));
				float swing = rise(t - Longscale.SWEEP_FROM, Longscale.SWEEP_TO - Longscale.SWEEP_FROM)
					* fall(t, Longscale.SWEEP_TO + 2.0F, 8.0F);
				for (int i = 1; i < this.segments.length; i++) {
					this.segments[i].yRot -= bend * 0.3F - swing * 0.35F;
				}
				this.segments[0].yRot += bend * 0.3F - swing * 0.2F;
				this.head.yRot += bend * 0.3F;
				this.raise(bend * 0.4F);
				this.jaw.xRot += swing * 0.5F;
			}
			case Longscale.SPRAY -> {
				float rear = rise(t, Longscale.SPRAY_FROM) * fall(t, Longscale.SPRAY_TIME - 6.0F, 6.0F);
				this.raise(rear * 0.8F);
				this.frill.xRot -= rear * 0.6F;
				this.jaw.xRot += rear * 1.1F;
				this.head.xRot += rear * 0.15F;
			}
			case Longscale.BURROW -> this.burrow(t, Longscale.BURROW_UP, Longscale.BURROW_TIME);
			case Longscale.ERUPT -> {
				float sink = rise(t, Longscale.BURROW_UNDER);
				float shown = 0.0F;
				for (int up : Longscale.ERUPT_UP) {
					shown = Math.max(shown, rise(t - up, 2.0F) * fall(t, up + Longscale.ERUPT_SHOWN - 3.0F, 3.0F));
				}
				this.root.y += DEPTH * sink * (1.0F - shown);
				this.raise(shown * 1.6F);
				this.jaw.xRot += shown * 1.0F;
				this.frill.xRot -= shown * 0.5F;
			}
			default -> {
			}
		}
	}

	/** The head rises and plunges, the body sinking after it; under; then the head bursts up high and falls back down. */
	private void burrow(final float t, final float up, final float time) {
		float lift = rise(t, 4.0F) * (1.0F - rise(t - 4.0F, 3.0F));
		float sink = rise(t - 4.0F, Longscale.BURROW_UNDER - 4.0F) * (1.0F - rise(t - up, 2.0F));
		float burst = rise(t - up, 2.0F) * fall(t, up + 6.0F, time - up - 8.0F);
		this.raise(lift * 0.8F - sink * 0.6F + burst * 1.8F);
		this.root.y += DEPTH * sink;
		for (int i = 1; i < this.segments.length; i++) {
			this.segments[i].xRot -= sink * 0.08F;
		}
		this.jaw.xRot += burst * 1.1F;
		this.frill.xRot -= burst * 0.6F;
	}
}
