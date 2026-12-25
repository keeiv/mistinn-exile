package life.shizune.mistinn.path;

import life.shizune.mistinn.weapon.WeaponStyle;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 太刀: what the long sword has {@link RustApostle} do besides cut. Put away before a fight is over it is no rest but a
 * question: whoever strikes at them while they are down over the sheathed blade is cut before the blow arrives, whoever
 * comes near is cut when they feel like it, and one who does neither is gone to. A swing seen coming is let past by a
 * hand's breadth and answered through the place it left. Kept apart from the hunter, as the other arts are.
 */
final class ApostleTachi {
	/** The ticks of 納刀 at which the blade is home, and at which they are down and set. */
	static final int HOME = 10;
	private static final int SET = 14;
	/** Set, how long at least and at most they let one who stands near them wonder. */
	private static final int WAITS = 18;
	private static final int WAITS_ON = 16;
	private static final double NEAR = 3.3;
	/** How far off one who strikes at them can still be answered. */
	private static final double ANSWERS = 5.5;
	/** Ticks between one blow let past and the next, and how often one that could be is. */
	private static final int LETS_PAST_EVERY = 70;
	private static final float LETS_PAST = 0.45F;
	/** How often a string that has been thrown whole ends with the blade put away. */
	private static final float PUTS_AWAY = 0.4F;
	/** How far ahead the floor has to go on for the body to be thrown at all, and how hard it is thrown when it does not. */
	private static final double FLOOR = 2.5;
	private static final double SHORT = 0.15;

	private final RustApostle self;
	private final ApostleApproach ground;
	private long letPast = -LETS_PAST_EVERY;
	private int waits;

	ApostleTachi(final RustApostle self) {
		this.self = self;
		this.ground = new ApostleApproach(self);
	}

	/** Whether a blow that reached them found the blade at rest in its scabbard: it is met, and what follows is the answer. */
	boolean met(final ServerLevel level, final DamageSource source) {
		if (this.self.move() != ApostleMove.STILL || this.self.moveTicks < HOME || !(source.getEntity() instanceof ServerPlayer hitter)
			|| !ApostleTerms.inFront(this.self, hitter)) {
			return false;
		}
		boolean close = source.getDirectEntity() == hitter && this.self.distanceTo(hitter) <= ANSWERS;
		Vec3 at = this.self.getEyePosition().add(this.self.getForward().multiply(1.0, 0.0, 1.0).scale(0.7));
		level.playSound(null, this.self.blockPosition(), SoundEvents.TRIDENT_HIT, SoundSource.HOSTILE, 0.9F, 1.7F);
		level.sendParticles(ParticleTypes.CRIT, at.x, at.y - 0.6, at.z, 12, 0.15, 0.15, 0.15, 0.4);
		if (close) {
			this.self.begin(ApostleMove.IAI_CUT);
		}
		return true;
	}

	/** One tick of the blade at rest: true when they have done with waiting. */
	boolean run(final @Nullable ServerPlayer target, final ApostleMove move, final int t) {
		if (move == ApostleMove.FORESIGHT && t == 0) {
			this.letPast = this.self.level().getGameTime();
		}
		if (move != ApostleMove.STILL || target == null) {
			return false;
		}
		if (t == 0) {
			this.waits = WAITS + this.self.getRandom().nextInt(WAITS_ON);
		}
		ApostleChoice.Situation s = this.self.mind.seen();
		boolean near = this.self.distanceTo(target) <= NEAR && (s == null || s.action() != life.shizune.mistinn.boss.PlayerAction.ROLL);
		if (Floored.is(target) || t < Math.max(SET, this.waits) || !near && t < move.length - 1) {
			return false;
		}
		this.self.begin(ApostleMove.IAI_CUT);
		return true;
	}

	/** Whether the swing that is coming is let past and cut through, and not run from. */
	boolean foresees(final ApostleChoice.Answer answer, final boolean room) {
		boolean out = answer == ApostleChoice.Answer.ROLL || answer == ApostleChoice.Answer.OUT || answer == ApostleChoice.Answer.STEP;
		return out && room && this.self.held() == WeaponStyle.DRAW && this.self.flesh.hurt().allows(ApostleMove.FORESIGHT)
			&& this.self.level().getGameTime() - this.letPast >= LETS_PAST_EVERY && this.self.getRandom().nextFloat() < LETS_PAST;
	}

	/** What follows a string thrown to its end, when nothing else is meant to: now and then the blade is put away over it. */
	@Nullable ApostleMove then(final ApostleMove finished, final @Nullable ApostleMove meant) {
		ServerPlayer target = this.self.quarry();
		RandomSource random = this.self.getRandom();
		boolean string = finished == ApostleMove.SPIRIT_STRING || finished == ApostleMove.SWALLOW_CUT;
		if (meant != null || !string || this.self.moveTicks < finished.length || target == null || Floored.is(target) || this.self.eyes.blind()
			|| random.nextFloat() >= PUTS_AWAY || ApostleChoice.fit(ApostleMove.STILL, this.self.distanceTo(target)) <= 0.0) {
			return meant;
		}
		return ApostleMove.STILL;
	}

	/** How hard they are thrown, of what the gap asks: hardly at all toward a wall or the end of the floor. */
	double thrown(final ApostleMove move, final Vec3 gap, final double hard) {
		boolean goes = move == ApostleMove.IAI_CUT || move == ApostleMove.HELM_FALL;
		return goes && !this.ground.feet(gap, Math.clamp(gap.horizontalDistance() - 1.5, 0.5, FLOOR)) ? SHORT : hard;
	}

	/** The sounds of the long sword that are not its cuts, and the dust where it comes down; true where they stand in place of a move's own. */
	boolean sounds(final ServerLevel level, final ApostleMove move, final int t) {
		if (this.self.held() != WeaponStyle.DRAW) {
			return false;
		}
		switch (move) {
			case DRAW -> {
				if (t == 9) {
					this.click(level, 0.7F, 1.8F);
				}
				if (t == 16) {
					this.leaves(level);
				}
				return true;
			}
			case STILL -> {
				if (t == 4) {
					level.playSound(null, this.self.blockPosition(), SoundEvents.TRIDENT_RETURN, SoundSource.HOSTILE, 0.6F, 1.3F);
				}
				if (t == HOME) {
					this.click(level, 1.0F, 1.5F);
				}
			}
			case IAI_CUT -> {
				if (t == 1) {
					this.click(level, 0.8F, 1.9F);
				}
				if (t == 4) {
					this.leaves(level);
				}
			}
			case SPIRIT_STRING -> {
				if (t == 37) {
					this.dust(level, 0.0, 26, 1.3);
				}
			}
			case HELM_FALL -> {
				if (t == 15) {
					level.playSound(null, this.self.blockPosition(), SoundEvents.BREEZE_JUMP, SoundSource.HOSTILE, 0.8F, 0.9F);
				}
				if (t == 32) {
					level.playSound(null, this.self.blockPosition(), SoundEvents.MACE_SMASH_GROUND, SoundSource.HOSTILE, 0.9F, 1.3F);
					this.dust(level, 1.8, 30, 0.5);
				}
			}
			case TOW_WHEEL -> {
				if (t == 29) {
					this.leaves(level);
				}
				if (t == 42) {
					level.playSound(null, this.self.blockPosition(), SoundEvents.TRIDENT_RIPTIDE_2.value(), SoundSource.HOSTILE, 0.8F, 1.2F);
				}
				if (t == 45 || t == 51) {
					this.dust(level, 0.0, t == 45 ? 18 : 40, t == 45 ? 1.1 : 2.2);
				}
			}
			case TOW_PASS, TOW_RETURN -> {
				if (t == ApostleSilk.beat(move).pull() + 1) {
					this.leaves(level);
				}
				if (t == ApostleSilk.beat(move).land()) {
					this.dust(level, 0.6, 14, 0.4);
				}
			}
			case FORESIGHT -> {
				if (t == 1) {
					level.playSound(null, this.self.blockPosition(), SoundEvents.PLAYER_ATTACK_NODAMAGE, SoundSource.HOSTILE, 0.8F, 1.7F);
				}
			}
			default -> {
			}
		}
		return false;
	}

	private void click(final ServerLevel level, final float volume, final float pitch) {
		level.playSound(null, this.self.blockPosition(), SoundEvents.ARMOR_EQUIP_IRON.value(), SoundSource.HOSTILE, volume, pitch);
	}

	private void leaves(final ServerLevel level) {
		level.playSound(null, this.self.blockPosition(), SoundEvents.TRIDENT_RIPTIDE_1.value(), SoundSource.HOSTILE, 0.5F, 1.9F);
	}

	/** What the floor is made of, thrown up {@code ahead} of them. */
	private void dust(final ServerLevel level, final double ahead, final int much, final double wide) {
		BlockPos under = this.self.blockPosition().below();
		BlockState floor = level.getBlockState(under);
		if (!floor.isAir()) {
			Vec3 at = this.self.position().add(Vec3.directionFromRotation(0.0F, this.self.getYRot()).scale(ahead));
			level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, floor), at.x, at.y + 0.05, at.z, much, wide, 0.02, wide, 0.14);
		}
	}
}
