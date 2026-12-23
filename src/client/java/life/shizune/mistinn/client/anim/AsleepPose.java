package life.shizune.mistinn.client.anim;

import life.shizune.mistinn.client.view.OwnBody;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;

/**
 * 睡著: a hunter in bed, seen from outside, breathes slowly, the head fallen a little to the side and a free hand on the
 * chest. A weapon or a tool lies along their side, under the hand, and does not stand up out of the blanket; anything
 * else is put away for the night.
 */
public final class AsleepPose {
	/** How far a hand on the chest is brought up and in (radians). */
	private static final float UP = -0.45F;
	private static final float IN = 0.62F;
	/** How far the working arm lies out from the side (radians). */
	private static final float OUT = 0.1F;
	private static final float FALLEN = 0.28F;
	/** The breath: how far the hand on the chest goes with it (radians), and its pace, a breath in some four seconds. */
	private static final float BREATH = 0.05F;
	private static final float PACE = Mth.TWO_PI / 80.0F;
	/** A weapon is turned in the hand until it points down the arm, and laid on its flat. */
	private static final float LAID = -Mth.HALF_PI;

	private AsleepPose() {
	}

	/** Whether this body is asleep in a bed, and drawn as others see it. */
	public static boolean of(final HumanoidRenderState state) {
		return state.hasPose(Pose.SLEEPING) && state.deathTime <= 0.0F && !Boolean.TRUE.equals(state.getData(OwnBody.KEY));
	}

	/** Whether a thing lies beside a sleeper: a weapon or a tool. */
	private static boolean laid(final ItemStack stack) {
		return WeaponStyle.of(stack) != null || DigPose.tool(stack) != null || stack.has(DataComponents.WEAPON);
	}

	/** Puts what they hold out of sight for the night: all but one weapon or tool, in the working hand. */
	public static void putAway(final HumanoidRenderState state) {
		if (!of(state)) {
			return;
		}
		if (state.mainArm != HumanoidArm.RIGHT || !laid(state.rightHandItemStack)) {
			state.rightHandItemState.clear();
			state.rightHandItemStack = ItemStack.EMPTY;
		}
		if (state.mainArm != HumanoidArm.LEFT || !laid(state.leftHandItemStack)) {
			state.leftHandItemState.clear();
			state.leftHandItemStack = ItemStack.EMPTY;
		}
	}

	/** Lays the arms and the head. */
	public static void limbs(final HumanoidRenderState state, final HumanoidModel<?> model) {
		if (!of(state)) {
			return;
		}
		float breath = BREATH * Mth.sin(state.ageInTicks * PACE);
		boolean right = state.mainArm == HumanoidArm.RIGHT;
		int out = right ? 1 : -1;
		(right ? model.rightArm : model.leftArm).setRotation(0.0F, 0.0F, out * OUT);
		(right ? model.leftArm : model.rightArm).setRotation(UP + breath, 0.0F, out * IN);
		model.head.zRot = FALLEN * 0.4F;
		model.head.yRot = FALLEN;
		model.head.xRot = breath * 0.4F;
	}

	/** How a weapon is turned to lie along the side. */
	public static Quaternionf grip() {
		return new Quaternionf().rotationX(LAID).rotateY(Mth.HALF_PI);
	}
}
