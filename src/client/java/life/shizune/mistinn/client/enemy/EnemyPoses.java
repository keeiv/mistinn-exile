package life.shizune.mistinn.client.enemy;

import life.shizune.mistinn.enemy.EnemyRig;
import net.minecraft.util.Mth;

/** How each kind of body carries itself, laid over the pose the game gave it: its walk, its breath, a jerk of the head, a blow that rocks it back. */
final class EnemyPoses {
	private static final String[] SPIDER_LEFT = {"left_hind_leg", "left_middle_hind_leg", "left_middle_front_leg", "left_front_leg"};
	private static final String[] SPIDER_RIGHT = {"right_hind_leg", "right_middle_hind_leg", "right_middle_front_leg", "right_front_leg"};
	private static final String[] WINGS_LEFT = {"left_wing", "left_wing_base", "left_wing_tip"};
	private static final String[] WINGS_RIGHT = {"right_wing", "right_wing_base", "right_wing_tip"};

	private EnemyPoses() {
	}

	/**
	 * Rocked back by a heavy blow: the whole body leans back and toward the side it was pushed, the
	 * head is thrown back and the arms fling out. Every rig shares it; four-legged ones lean less.
	 */
	static void rock(final EnemyBones b, final EnemyRig rig, final float amount, final float side) {
		boolean upright = switch (rig) {
			case UNDEAD, HUSK, DROWNED, SKELETON, ILLAGER, PIGLIN, ENDERMAN, CREAKING, WARDEN -> true;
			default -> false;
		};
		// tilted, the heel and the outer edge of a sole dip: the body rides up on them instead; a long,
		// wide body on many legs only rears up, front off the ground, and does not tip to a side
		if (upright) {
			b.lean(-0.30F * amount, 0.10F * side * amount, -1.6F * amount, 0.0F);
		} else {
			b.lean(-0.12F * amount, 0.0F, -2.4F * amount, 0.0F);
		}
		b.turn("head", -0.50F * amount, 0.0F, 0.12F * side * amount);
		b.turn("body", -0.10F * amount, 0.0F, 0.0F);
		b.turn("right_arm", 0.35F * amount, 0.0F, 0.75F * amount);
		b.turn("left_arm", 0.35F * amount, 0.0F, -0.75F * amount);
		b.turn("arms", -0.30F * amount, 0.0F, 0.0F);
		if (!upright) {
			// the forelegs come off the ground a little as the weight goes back
			b.turn("right_front_leg", -0.30F * amount, 0.0F, 0.0F);
			b.turn("left_front_leg", -0.30F * amount, 0.0F, 0.0F);
		}
	}

	static void humanoid(final EnemyBones b, final EnemyMotion.Sample m, final boolean swimming, final float time,
		final float walk, final float gait, final float breath, final float hit) {
		float weight = switch (m.rig()) {
			case UNDEAD -> 1.0F;
			case HUSK -> 1.30F;
			case DROWNED -> 0.80F;
			case SKELETON -> 0.64F;
			case ILLAGER -> 0.86F;
			case PIGLIN -> 1.20F;
			case ENDERMAN -> 0.50F;
			case CREAKING -> 1.38F;
			case WARDEN -> 1.50F;
			default -> 1.0F;
		};
		float limp = (m.rig() == EnemyRig.HUSK || m.rig() == EnemyRig.UNDEAD ? 0.12F * walk : 0.0F) * (1.0F + 0.6F * m.hunting());
		float grip = m.aggressive() ? 0.07F : 0.0F;
		if (m.rig() == EnemyRig.DROWNED && swimming) {
			b.lean(0.055F * Mth.sin(time * 0.30F), 0.08F * Mth.sin(time * 0.19F), 0.5F * breath, 0.0F);
			b.turn("left_arm", 0.15F * Mth.sin(time * 0.31F), 0, 0.07F);
			b.turn("right_arm", -0.15F * Mth.sin(time * 0.31F), 0, -0.07F);
			return;
		}
		float forward = (0.025F + walk * 0.12F) * weight + hit * 0.16F;
		float lurch = gait * (0.09F + limp) * weight;
		b.lean(forward, lurch, breath * (0.23F + 0.32F * walk) * weight, 0.0F);
		b.turn("head", -forward * 0.58F + 0.042F * breath, 0.07F * gait, -lurch * 0.62F);
		b.turn("body", 0.025F * breath, -gait * 0.08F * weight, lurch * 0.37F);
		b.turn("left_arm", gait * 0.18F * weight - grip + 0.055F * breath, -0.03F * gait, -0.055F - walk * 0.10F);
		b.turn("right_arm", -gait * 0.19F * weight - hit * 0.19F, 0.03F * gait, 0.066F + walk * 0.09F);
		b.turn("arms", 0.06F * breath + 0.08F * walk, -0.06F * gait, -0.04F * gait);
		b.turn("left_leg", -gait * (0.15F + limp), 0.045F * walk, 0.045F * walk);
		b.turn("right_leg", gait * 0.15F, -0.028F * walk, -0.041F * walk);
		if (m.rig() == EnemyRig.WARDEN) {
			b.turn("left_tendril", breath * 0.20F, 0, gait * 0.22F);
			b.turn("right_tendril", -breath * 0.17F, 0, -gait * 0.19F);
			b.turn("left_ribcage", 0, 0.08F + 0.07F * breath, 0);
			b.turn("right_ribcage", 0, -0.08F - 0.07F * breath, 0);
		}
		if (m.rig() == EnemyRig.CREAKING) {
			b.turn("upper_body", 0.045F * Mth.sin(time * 0.32F) * walk, 0.13F * gait, 0.14F * gait);
		}
	}

	static void creeper(final EnemyBones b, final float time, final float walk, final float step, final float gait, final float breath) {
		b.lean(0.09F * walk, 0.080F * gait, -0.62F * walk * Math.abs(gait) + 0.22F * breath, 0);
		b.turn("head", -0.10F * walk + 0.055F * Mth.sin(time * 0.19F), 0.08F * gait, -0.14F * gait);
		b.turn("body", 0.04F * breath, -0.10F * gait, 0.055F * gait);
		footfalls(b, walk, step, 0.22F);
	}

	static void spider(final EnemyBones b, final float time, final float walk, final float step, final float hit) {
		b.lean(-0.07F * walk + 0.19F * hit, 0.05F * Mth.sin(step) * walk, -0.9F * walk - 0.25F * Mth.sin(time * 0.22F), 0);
		b.turn("head", -0.14F * hit + 0.08F * Mth.sin(time * 0.31F), 0.080F * Mth.sin(time * 0.14F), 0);
		b.turn("body1", -0.095F * walk, 0.08F * Mth.sin(step) * walk, -0.04F * Mth.sin(step) * walk);
		for (int i = 0; i < SPIDER_LEFT.length; i++) {
			float phase = step * 1.7F + i * 1.55F;
			float scuttle = 0.16F * walk * Mth.sin(phase);
			float lift = 0.24F * walk * Math.max(0, Mth.cos(phase));
			b.turn(SPIDER_LEFT[i], -0.04F * walk, scuttle, -lift);
			b.turn(SPIDER_RIGHT[i], -0.04F * walk, scuttle, 0.24F * walk * Math.max(0, -Mth.cos(phase)));
		}
	}

	static void quadruped(final EnemyBones b, final EnemyRig rig, final float walk, final float step,
		final float gait, final float breath, final float hit) {
		float heavy = rig == EnemyRig.RAVAGER ? 1.45F : rig == EnemyRig.HOGLIN ? 1.19F : 0.85F;
		b.lean((0.11F * walk + 0.16F * hit) * heavy, gait * 0.09F * heavy, 0.40F * breath - Math.abs(gait) * heavy, 0.0F);
		b.turn("body", 0.055F * breath, -0.065F * gait, 0.042F * gait);
		b.turn("neck", -0.09F * walk + 0.065F * breath, 0.075F * gait, -0.07F * gait);
		b.turn("head", -0.083F * walk - 0.17F * hit, -0.085F * gait, -0.04F * gait);
		b.turn("mouth", 0.18F * hit, 0, 0);
		b.turn("left_ear", 0.055F * breath, 0.11F * gait, -0.09F * gait);
		b.turn("right_ear", -0.055F * breath, 0.11F * gait, -0.08F * gait);
		b.turn("tail", 0.07F * breath, 0.11F * gait, 0.09F * gait);
		footfalls(b, walk, step, 0.19F * heavy);
	}

	static void footfalls(final EnemyBones b, final float walk, final float step, final float swing) {
		float left = Mth.sin(step) * walk;
		float right = Mth.cos(step + 1.0F) * walk;
		b.turn("left_front_leg", left * swing, 0, -0.055F * walk);
		b.turn("right_hind_leg", left * swing, 0, 0.070F * walk);
		b.turn("right_front_leg", right * swing, 0, 0.055F * walk);
		b.turn("left_hind_leg", right * swing, 0, -0.070F * walk);
	}

	static void gel(final EnemyBones b, final float time, final boolean grounded, final float fall) {
		float pulse = Mth.sin(time * 0.41F);
		float stretch = grounded ? -0.06F + 0.035F * pulse : 0.11F + Mth.clamp(fall, -0.17F, 0.28F) * 0.24F;
		b.squash(stretch);
		b.lean(0.04F * pulse, 0.06F * Mth.sin(time * 0.18F), 0.0F, 0);
		b.turn("inside_cube", 0.04F * pulse, 0.10F * Mth.sin(time * 0.29F), 0.035F * pulse);
		b.turn("left_eye", -0.045F * pulse, 0.04F * pulse, 0);
		b.turn("right_eye", -0.045F * pulse, 0.04F * pulse, 0);
	}

	static void vermin(final EnemyBones b, final float time, final float walk, final float step) {
		b.lean(-0.04F, Mth.sin(time * 0.30F) * (0.05F + 0.09F * walk), 0.2F * Mth.sin(time * 0.51F), 0);
		for (int i = 0; i < 7; i++) {
			float wave = time * 0.21F + step * 0.6F - i * 0.77F;
			b.turn("segment" + i, Mth.cos(wave) * 0.07F, Mth.sin(wave) * 0.13F, 0);
		}
	}

	static void ghast(final EnemyBones b, final float time, final float walk) {
		b.lean(0.065F * Mth.sin(time * 0.12F), 0.075F * Mth.cos(time * 0.09F), 1.05F * Mth.sin(time * 0.115F), 0);
		for (int i = 0; i < 9; i++) {
			float wave = time * 0.14F - i * 0.7F;
			b.turn("tentacle" + i, 0.14F * Mth.sin(wave) + walk * 0.11F, 0.06F * Mth.cos(wave), 0.15F * Mth.cos(wave));
		}
	}

	static void winged(final EnemyBones b, final EnemyRig rig, final float time, final float walk, final float hit, final float fall) {
		float speed = rig == EnemyRig.BEE ? 1.45F : rig == EnemyRig.VEX ? 0.76F : 0.39F;
		float flap = Mth.sin(time * speed);
		float bank = Mth.sin(time * 0.17F) * (0.10F + 0.09F * walk);
		b.lean(-Mth.clamp(fall, -0.8F, 0.8F) * 0.28F + hit * 0.16F, bank,
			0.65F * Mth.cos(time * speed) + 0.50F * Mth.sin(time * 0.13F), 0);
		b.turn("head", 0.095F * flap, 0, -bank * 0.65F);
		for (int i = 0; i < WINGS_LEFT.length; i++) {
			b.turn(WINGS_LEFT[i], 0.06F * flap, 0.09F * flap, 0.14F * flap + 0.04F);
			b.turn(WINGS_RIGHT[i], 0.06F * flap, -0.09F * flap, -0.14F * flap - 0.04F);
		}
		b.turn("tail_base", -0.10F * flap, bank, 0);
		b.turn("tail_tip", 0.12F * flap, -bank, 0);
		b.turn("right_arm", -0.22F * hit, 0.06F * flap, 0);
		b.turn("left_arm", 0.13F * hit, -0.06F * flap, 0);
	}

	static void floating(final EnemyBones b, final EnemyRig rig, final float time, final float gait, final float breath) {
		b.lean(0.055F * breath, 0.065F * Mth.sin(time * 0.137F), (rig == EnemyRig.SHULKER ? 0.0F : 0.68F) * breath, 0);
		b.turn("head", -0.06F * breath, 0.07F * gait, 0.055F * breath);
		switch (rig) {
			case BLAZE -> {
				for (int i = 0; i < 12; i++) {
					float orbit = time * 0.21F + i * 0.93F;
					b.turn("part" + i, 0.24F * Mth.sin(orbit), 0.13F * Mth.cos(orbit), 0.15F * Mth.sin(orbit));
					b.shift("part" + i, 0, 0.45F * Mth.cos(orbit), 0);
				}
			}
			case BREEZE -> {
				b.turn("wind_body", 0.06F * breath, 0.20F * Mth.sin(time * 0.18F), 0.055F * gait);
				b.turn("rods", 0.08F * breath, -0.17F * Mth.sin(time * 0.185F), -0.08F * breath);
				b.turn("eyes", 0.06F * breath, 0.045F * gait, 0);
			}
			case WITHER -> {
				b.turn("ribcage", -0.12F * breath, 0.05F * gait, -0.08F * breath);
				b.turn("tail", 0.13F * breath, 0.055F * gait, 0.05F * breath);
				b.turn("center_head", 0.045F * breath, 0, -0.05F * breath);
				b.turn("left_head", 0.08F * Mth.sin(time * 0.22F), 0.075F * breath, -0.08F * breath);
				b.turn("right_head", 0.08F * Mth.sin(time * 0.22F + 2.0F), -0.075F * breath, 0.08F * breath);
			}
			case SHULKER -> {
				b.turn("head", 0.11F * breath, 0, -0.095F * breath);
				b.shift("lid", 0, -0.20F * (1 + breath), 0);
			}
			default -> { }
		}
	}

	static void aquatic(final EnemyBones b, final EnemyRig rig, final float time, final float walk, final float gait) {
		float sway = Mth.sin(time * (rig == EnemyRig.GUARDIAN ? 0.22F : 0.14F));
		b.lean(0.065F * sway, 0.11F * sway * (0.36F + walk), 0.52F * sway, 0);
		b.turn("eye", 0.065F * gait, 0.12F * gait, 0);
		for (int i = 0; i < 3; i++) {
			b.turn("tail" + i, 0.06F * Mth.cos(time * 0.19F - i), 0.12F * Mth.sin(time * 0.25F - i), 0);
		}
		b.turn("shell", 0.045F * sway, 0, -0.08F * sway);
		b.turn("tentacles", 0.12F * sway, 0.075F * gait, 0);
	}

	static void dragon(final EnemyBones b, final float time) {
		float breath = Mth.sin(time * 0.18F);
		b.turn("body", 0.043F * breath, 0.0F, 0.055F * Mth.sin(time * 0.13F));
		b.turn("left_wing_tip", 0.038F * breath, 0.08F * breath, 0.15F * breath);
		b.turn("right_wing_tip", 0.038F * breath, -0.08F * breath, -0.15F * breath);
		b.turn("left_front_foot", 0.06F * breath, 0, -0.035F);
		b.turn("right_front_foot", 0.06F * breath, 0, 0.035F);
		b.turn("jaw", 0.035F * (1.0F + breath), 0, 0);
	}

	static void twitch(final EnemyBones b, final EnemyMotion.Twitch twitch) {
		float a = twitch.amount();
		float side = twitch.side();
		switch (twitch.kind()) {
			case 1 -> b.turn("head", 0.25F * a, side * a, side * 0.5F * a);
			case 2 -> {
				b.turn(side > 0 ? "right_arm" : "left_arm", -0.8F * a, 0, side * 0.4F * a);
				b.turn("body", 0, side * 0.25F * a, side * 0.15F * a);
			}
			case 3 -> {
				b.lean(0.15F * a, side * 0.25F * a, 1.2F * a, 0);
				b.turn(side > 0 ? "right_leg" : "left_leg", 0.6F * a, 0, 0);
			}
			default -> { }
		}
	}
}
