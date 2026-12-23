package life.shizune.mistinn.client.anim;

import life.shizune.mistinn.weapon.WeaponStyle;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;

/**
 * 伏身: how a weapon lies in the fist of a body stretched out. One who swims or crawls keeps it flat and pointed ahead,
 * whatever the arm does, and one who glides lets it trail beside the legs; the game would have it stand straight up out of
 * the one and hang straight down from the other.
 */
public final class Lying {
	/** How far a weapon ahead, and one trailed, is turned outward from the body's own line (radians). */
	private static final float AHEAD_OUT = 0.2F;
	private static final float TRAILED_OUT = 0.12F;
	/** How the hand holds what it holds, to the arm it is on. */
	private static final Quaternionf HAND = new Quaternionf().rotationX(-Mth.HALF_PI).rotateY(Mth.PI);

	private Lying() {
	}

	/** How {@code stack} is turned in the fist: from {@code held}, as it is carried standing, to how it lies, as far as the body is down. */
	public static Quaternionf grip(final HumanoidRenderState state, final HumanoidModel<?> model, final ItemStack stack, final Quaternionf held) {
		float down = down(state);
		if (down <= 0.0F || WeaponStyle.of(stack) == null) {
			return held;
		}
		int side = state.mainArm == HumanoidArm.RIGHT ? 1 : -1;
		ModelPart arm = side > 0 ? model.rightArm : model.leftArm;
		// the way the arm would be turned for the weapon to lie so in an unturned fist
		Quaternionf lies = state.isFallFlying ? new Quaternionf().rotationZ(side * TRAILED_OUT).rotateX(Mth.HALF_PI)
			: new Quaternionf().rotationZ(-side * AHEAD_OUT).rotateX(-Mth.HALF_PI).rotateZ(Mth.HALF_PI);
		Quaternionf turn = new Quaternionf(HAND).conjugate().mul(new Quaternionf().rotationZYX(arm.zRot, arm.yRot, arm.xRot).conjugate()).mul(lies).mul(HAND);
		return new Quaternionf(held).slerp(turn, down);
	}

	/** How far the body is down, 0 to 1. */
	private static float down(final HumanoidRenderState state) {
		if (state.isFallFlying) {
			return state instanceof AvatarRenderState hunter ? hunter.fallFlyingScale() : 1.0F;
		}
		return state.isUsingItem ? 0.0F : Mth.clamp(state.swimAmount, 0.0F, 1.0F);
	}
}
