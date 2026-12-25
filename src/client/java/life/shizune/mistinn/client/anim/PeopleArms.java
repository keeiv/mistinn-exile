package life.shizune.mistinn.client.anim;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;

/**
 * The weapons of the people who are not hunters (the bandits, the station's patrol, the pirates, the tillers' guards), carried
 * and swung as a hunter carries and swings the same branch: {@link Carry} while nothing is being done with it, {@link Blow}
 * when it strikes.
 */
public final class PeopleArms {
	/** Ticks a swing takes to have the limbs from the windup before it. */
	private static final float TAKEN = 2.0F;

	private PeopleArms() {
	}

	/** Reads how the weapon is held now. {@code busy} is for hands that aim a gun or tend someone, which have a pose of their own. */
	public static void extract(final LivingEntity entity, final AvatarRenderState state, final float partialTicks, final boolean busy) {
		Blow blow = busy ? null : SwingChain.sample(entity, partialTicks);
		state.setData(Blow.KEY, blow);
		state.setData(Carry.KEY, busy ? null : Carry.sample(entity, state));
		state.setData(DrawPose.KEY, busy ? null : DrawPose.sample(entity, state));
		if (DrawPose.reaching(state)) {
			(state.mainArm == HumanoidArm.RIGHT ? state.rightHandItemState : state.leftHandItemState).clear();
		}
		if (blow != null) {
			float hips = blow.hips(state);
			state.bodyRot += hips;
			state.yRot -= hips;
		}
	}

	/** How much of a blow wound up is left in the limbs: all of it, until the swing it was raised for has them. */
	public static float raised(final LivingEntityRenderState state) {
		Blow blow = state.getData(Blow.KEY);
		return blow == null ? 1.0F : 1.0F - Blow.smooth(Mth.clamp(blow.tick() / TAKEN, 0.0F, 1.0F));
	}

	/** Carries the body over its feet through a blow. */
	public static void root(final AvatarRenderState state, final PoseStack pose, final float scale) {
		Blow blow = Blow.of(state);
		if (blow != null) {
			blow.root(state, pose, scale);
		}
	}
}
