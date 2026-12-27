package life.shizune.mistinn.client.enemy;

import life.shizune.mistinn.enemy.EnemyRig;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

/**
 * 跛腳: from half its health down a creature favours one leg, the worse the closer it is to its end: that leg swings short
 * and stiff, the body drops and lurches over it each time it has to take the weight, and standing it is kept off the ground.
 * Those with a hand free hold their side. Which leg it is stays the same for as long as the creature lives.
 */
public final class Limp {
	/** Below this share of its health it begins, and at this share it is as bad as it gets. */
	public static final float BEGINS = 0.5F;
	private static final float WORST = 0.12F;
	private static final RenderStateDataKey<Hurt> KEY = RenderStateDataKey.create(() -> "mistinn:limp");
	private static final String[] SPIDER = {"middle_front_leg", "hind_leg"};

	/** How badly it limps, 0 to 1, and which side is the bad one: 1 for the left, -1 for the right. */
	private record Hurt(float worse, float side) {
	}

	private Limp() {
	}

	/** How badly one limps, from 0 for one that does not to 1. */
	public static float worse(final LivingEntity entity) {
		float left = entity.getHealth() / Math.max(1.0F, entity.getMaxHealth());
		return entity.isAlive() ? Mth.clamp((BEGINS - left) / (BEGINS - WORST), 0.0F, 1.0F) : 0.0F;
	}

	static void extract(final LivingEntity entity, final LivingEntityRenderState state) {
		float worse = worse(entity);
		state.setData(KEY, worse <= 0.0F || entity.isPassenger() ? null : new Hurt(0.45F + 0.55F * worse, (entity.getId() & 1) == 0 ? 1.0F : -1.0F));
	}

	/** On top of the walk as it is; {@code held} is how much of it something else has hold of (a blow drawn back, a stagger). */
	static void pose(final EnemyBones bones, final EnemyRig rig, final LivingEntityRenderState state, final boolean aggressive, final float walk, final float time, final float held) {
		Hurt hurt = state.getData(KEY);
		float much = hurt == null ? 0.0F : hurt.worse() * (1.0F - held);
		if (much <= 0.0F || state.isInWater) {
			return;
		}
		// the left leg is on the ground, going back under the body, while this is above 0, and the right one while it is below
		float carries = Mth.sin(state.walkAnimationPos * 0.6662F) * hurt.side();
		// a slow walk is as lame as a quick one
		float goes = Math.min(1.0F, walk * 2.4F);
		switch (rig) {
			case UNDEAD, HUSK, DROWNED, SKELETON, ILLAGER, PIGLIN, ENDERMAN -> onTwo(bones, rig, hurt.side(), much, carries, goes, time, aggressive);
			case RAVAGER, HOGLIN, MOUNT, QUADRUPED, CREEPER -> onFour(bones, hurt.side(), much, -carries, goes, time);
			case SPIDER -> onEight(bones, hurt.side(), much, goes, time);
			default -> {
			}
		}
	}

	/** How far down on the bad leg the body is: it drops onto it at once and is pushed up off it as fast as may be. */
	private static float drop(final float carries) {
		return carries <= 0.0F ? 0.0F : Mth.square(Mth.sin(Math.min(1.0F, carries) * Mth.HALF_PI));
	}

	private static String of(final float side, final String part) {
		return (side > 0.0F ? "left_" : "right_") + part;
	}

	private static void onTwo(final EnemyBones bones, final EnemyRig rig, final float side, final float much, final float carries, final float walk, final float time,
		final boolean aggressive) {
		float drop = drop(carries) * walk * much;
		float stands = (1.0F - walk) * much;
		ModelPart leg = bones.part(of(side, "leg"));
		if (leg != null) {
			leg.xRot = leg.xRot * (1.0F - 0.65F * much * walk) - 0.16F * stands;
			leg.zRot -= side * (0.12F * walk * much + 0.07F * stands);
			// kept off the ground, on the toes
			leg.y -= 0.7F * stands;
		}
		// over the bad leg while it carries, and off it, onto the good one, standing
		float roll = side * (0.30F * drop - 0.05F * walk * much - 0.08F * stands);
		bones.lean(0.15F * much + 0.08F * drop, roll, 2.0F * drop + 0.4F * stands * Mth.sin(time * 0.24F), 0.0F);
		bones.turn("body", 0.0F, side * 0.14F * drop, 0.0F);
		// it looks where it goes, and the head nods as the weight comes down
		bones.turn("head", -0.10F * much + 0.24F * drop, 0.0F, -roll * 0.55F);
		if (!aggressive && (rig == EnemyRig.PIGLIN || rig == EnemyRig.ILLAGER || rig == EnemyRig.SKELETON)) {
			bones.set(of(side, "arm"), -0.62F, side * 0.62F, 0.0F, 0.85F * much);
		} else {
			bones.turn(of(side, "arm"), 0.30F * drop + 0.10F * much, 0.0F, 0.0F);
			bones.turn(of(-side, "arm"), -0.10F * drop, 0.0F, side * 0.22F * drop);
		}
	}

	/** Lame in front: the head comes up as the bad foot lands, and goes down hard with the good one. */
	private static void onFour(final EnemyBones bones, final float side, final float much, final float carries, final float walk, final float time) {
		float drop = drop(carries) * walk * much;
		float other = drop(-carries) * walk * much;
		float stands = (1.0F - walk) * much;
		ModelPart leg = bones.part(of(side, "front_leg"));
		if (leg != null) {
			leg.xRot = leg.xRot * (1.0F - 0.65F * much * walk) - 0.24F * stands;
			leg.y -= 1.0F * stands;
		}
		bones.lean(0.09F * other - 0.03F * drop + 0.03F * much, side * (0.11F * drop - 0.05F * stands), 1.4F * drop + 0.3F * stands * Mth.sin(time * 0.2F), 0.0F);
		bones.turn("head", 0.24F * other - 0.20F * drop + 0.16F * much, 0.0F, -side * 0.08F * drop);
	}

	/** It has legs to spare: two on one side are drawn up and carried. */
	private static void onEight(final EnemyBones bones, final float side, final float much, final float walk, final float time) {
		float shiver = 0.05F * Mth.sin(time * 0.9F) * much;
		for (String name : SPIDER) {
			ModelPart leg = bones.part(of(side, name));
			if (leg != null) {
				leg.zRot = Mth.lerp(0.85F * much, leg.zRot, side * -0.32F + shiver);
				leg.yRot = Mth.lerp(0.6F * much, leg.yRot, side * 0.25F);
			}
		}
		bones.lean(0.06F * much, side * (0.17F * much + 0.06F * walk * much * Mth.sin(time * 0.7F)), 0.9F * much, 0.0F);
	}
}
