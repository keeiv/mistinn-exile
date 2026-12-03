package life.shizune.mistinn.client.gear;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.resources.model.EquipmentAssetManager;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.Equippable;

/**
 * 貼身: how a chest rig sits on its wearer. Bare, it lies right on the shirt; over a chestplate it is
 * let out to sit on the plate instead of sinking into it. Each rig is drawn on one of two shells (the
 * body itself or the chestplate's surface) and is stretched about the middle of the chest from that
 * shell to the one it is worn on, so its straps, belts and pouches stay joined either way.
 */
final class RigFit {
	/** The middle of the chest the rig is let out from, in model pixels below the neck. */
	private static final float MIDDLE = 6.0F;
	/** Half the shirt's width, depth and height above the middle, with the jacket over it and a breath of room. */
	private static final float[] BARE = {4.3F, 2.3F, 6.3F};
	/** The same for a chestplate, which stands one pixel off the body, and a hair beyond it. */
	private static final float[] ARMOUR = {5.05F, 3.05F, 7.05F};
	/** The body's own half width, depth and height above the middle. */
	private static final float[] BODY = {4.0F, 2.0F, 6.0F};
	/** The chestplate's surface. */
	private static final float[] PLATE = {5.0F, 3.0F, 7.0F};

	private final EquipmentAssetManager assets;

	RigFit(final EquipmentAssetManager assets) {
		this.assets = assets;
	}

	/**
	 * Lets the rig out or in for what the wearer has on. {@code onPlate} says which shell the rig was
	 * drawn on: the chestplate's surface, or the body.
	 */
	void fit(final ModelPart rig, final HumanoidRenderState state, final boolean onPlate) {
		float[] from = onPlate ? PLATE : BODY;
		float[] to = this.armoured(state.chestEquipment) ? ARMOUR : BARE;
		rig.xScale = to[0] / from[0];
		rig.zScale = to[1] / from[1];
		rig.yScale = to[2] / from[2];
		// the part turns about the neck: move it so the stretch is about the middle of the chest
		rig.y = MIDDLE * (1.0F - rig.yScale);
	}

	/** Whether a chestplate is drawn on the body: what the armour layer draws, and only one with a shape on the body (not wings). */
	private boolean armoured(final ItemStack chest) {
		if (chest.isEmpty() || !HumanoidArmorLayer.shouldRender(chest, EquipmentSlot.CHEST)) {
			return false;
		}
		Equippable equippable = chest.get(DataComponents.EQUIPPABLE);
		return equippable != null && equippable.assetId()
			.map(id -> !this.assets.get(id).getLayers(EquipmentClientInfo.LayerType.HUMANOID).isEmpty())
			.orElse(false);
	}
}
