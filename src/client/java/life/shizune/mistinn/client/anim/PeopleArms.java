package life.shizune.mistinn.client.anim;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.LivingEntity;

/**
 * The weapons of the people who are not hunters (the bandits, the station's patrol, the pirates, the tillers' guards), carried
 * and swung as a hunter carries and swings the same branch: {@link Carry} while nothing is being done with it, {@link Blow}
 * when it strikes.
 */
public final class PeopleArms {
	private PeopleArms() {
	}

	/** Reads how the weapon is held now. {@code busy} is for hands that aim a gun or tend someone, which have a pose of their own. */
	public static void extract(final LivingEntity entity, final AvatarRenderState state, final float partialTicks, final boolean busy) {
		Blow blow = busy ? null : SwingChain.sample(entity, partialTicks);
		state.setData(Blow.KEY, blow);
		state.setData(Carry.KEY, busy ? null : Carry.sample(entity, state));
		if (blow != null) {
			float hips = blow.hips(state);
			state.bodyRot += hips;
			state.yRot -= hips;
		}
	}

	/** Carries the body over its feet through a blow. */
	public static void root(final AvatarRenderState state, final PoseStack pose, final float scale) {
		Blow blow = Blow.of(state);
		if (blow != null) {
			blow.root(state, pose, scale);
		}
	}
}
