package life.shizune.mistinn.client.gear;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import life.shizune.mistinn.forge.MountedGoggles;
import life.shizune.mistinn.gear.Gear;
import life.shizune.mistinn.gear.StandGear;
import life.shizune.mistinn.registry.MistinnItems;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.object.armorstand.ArmorStandArmorModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.ArmorStandRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import org.jspecify.annotations.Nullable;

/** What hangs on an armour stand beside its armour ({@link StandGear}), in the same shapes as on a hunter, still and to the stand's own pose. */
public class StandGearLayer extends RenderLayer<ArmorStandRenderState, ArmorStandArmorModel> {
	private static final RenderStateDataKey<StandGear.Look> KEY = RenderStateDataKey.create(() -> "mistinn:stand_gear");
	/** A stand's head stands a pixel lower than a body's, which these are shaped on. */
	private static final float LOWER = 1.0F;

	private final Face mask;
	private final Face goggles;
	private final Face nightVision;
	private final Face mouthPlate;
	private final Trunk backpack;
	private final Trunk rig;

	public StandGearLayer(final RenderLayerParent<ArmorStandRenderState, ArmorStandArmorModel> parent, final EntityRendererProvider.Context context) {
		super(parent);
		this.mask = new Face(context.bakeLayer(MaskLayer.LAYER));
		this.goggles = new Face(context.bakeLayer(MaskLayer.GOGGLES));
		this.nightVision = new Face(context.bakeLayer(MaskLayer.NIGHT_VISION));
		this.mouthPlate = new Face(context.bakeLayer(MaskLayer.MOUTH_PLATE));
		this.backpack = new Trunk(context.bakeLayer(GearLayer.LAYER), "backpack_", Gear.BACKPACKS.size(), null);
		this.rig = new Trunk(context.bakeLayer(GearLayer.RIG_LAYER), "rig_", Gear.RIGS.size(), new RigFit(context.getEquipmentAssets()));
	}

	/** Notes what a stand has on it, as the frame is gathered. Goggles lashed to its helmet are seen as they are on a hunter's. */
	public static void see(final ArmorStand stand, final ArmorStandRenderState state) {
		StandGear.Look look = stand.isSmall() ? StandGear.Look.NONE : stand.getAttachedOrElse(StandGear.LOOK, StandGear.Look.NONE);
		if (look.mask() < 0 && !stand.isSmall() && !MountedGoggles.of(stand.getItemBySlot(EquipmentSlot.HEAD)).isEmpty()) {
			look = new StandGear.Look(MaskLayer.NIGHT_VISION_OFF, look.mouth(), look.rig(), look.backpack());
		}
		state.setData(KEY, look.equals(StandGear.Look.NONE) ? null : look);
	}

	@Override
	public void submit(final PoseStack pose, final SubmitNodeCollector collector, final int light, final ArmorStandRenderState state, final float yRot, final float xRot) {
		StandGear.Look look = state.getData(KEY);
		if (look == null) {
			return;
		}
		this.trunk(this.backpack, MistinnItems.BACKPACKS, look.backpack(), pose, collector, light, state);
		this.trunk(this.rig, MistinnItems.RIGS, look.rig(), pose, collector, light, state);
		this.face(look.mask(), pose, collector, light, state);
		this.face(look.mouth(), pose, collector, light, state);
	}

	private void trunk(final Trunk model, final List<net.minecraft.world.item.Item> kinds, final int index, final PoseStack pose, final SubmitNodeCollector collector,
		final int light, final ArmorStandRenderState state) {
		Identifier sheet = GearLayer.texture(kinds, index);
		if (sheet != null) {
			coloredCutoutModelCopyLayerRender(model, sheet, pose, collector, light, state, -1, 2);
		}
	}

	private void face(final int worn, final PoseStack pose, final SubmitNodeCollector collector, final int light, final ArmorStandRenderState state) {
		Identifier sheet = MaskLayer.texture(worn);
		if (sheet != null) {
			Face model = switch (worn) {
				case MaskLayer.DETECTOR -> this.goggles;
				case MaskLayer.NIGHT_VISION_OFF, MaskLayer.NIGHT_VISION_ON -> this.nightVision;
				case MaskLayer.MOUTH -> this.mouthPlate;
				default -> this.mask;
			};
			coloredCutoutModelCopyLayerRender(model, sheet, pose, collector, light, state, -1, 2);
		}
	}

	/** A head with one piece over its face. */
	private static final class Face extends ArmorStandArmorModel {
		Face(final ModelPart root) {
			super(root);
			this.hat.visible = false;
			this.body.visible = false;
			limbless(this);
		}

		@Override
		public void setupAnim(final ArmorStandRenderState state) {
			super.setupAnim(state);
			this.head.y += LOWER;
		}
	}

	/** A trunk with one backpack or one rig on it: which is decided as it is drawn, after the frame is gathered. */
	private static final class Trunk extends ArmorStandArmorModel {
		private final ModelPart[] kinds;
		private final @Nullable RigFit fit;

		Trunk(final ModelPart root, final String kind, final int count, final @Nullable RigFit fit) {
			super(root);
			this.fit = fit;
			this.kinds = new ModelPart[count];
			for (int k = 0; k < count; k++) {
				this.kinds[k] = this.body.getChild(kind + k);
			}
			this.head.visible = false;
			limbless(this);
		}

		@Override
		public void setupAnim(final ArmorStandRenderState state) {
			super.setupAnim(state);
			StandGear.Look look = state.getData(KEY);
			int worn = look == null ? -1 : this.fit == null ? look.backpack() : look.rig();
			for (int k = 0; k < this.kinds.length; k++) {
				this.kinds[k].visible = k == worn;
			}
			if (this.fit != null && worn >= 0 && worn < this.kinds.length) {
				this.fit.fit(this.kinds[worn], state);
			}
		}
	}

	private static void limbless(final ArmorStandArmorModel model) {
		model.rightArm.visible = false;
		model.leftArm.visible = false;
		model.rightLeg.visible = false;
		model.leftLeg.visible = false;
	}
}
