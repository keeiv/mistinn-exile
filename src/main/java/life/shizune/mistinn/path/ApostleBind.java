package life.shizune.mistinn.path;

import life.shizune.mistinn.weapon.WeaponStyle;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 鎖刃, from the side of the one who does it: when it is tried, the tick the blades meet, standing in it, and what
 * each way it can go does to the two of them. What is asked of the hunter and how it is judged is {@link BladeBind}'s.
 */
public final class ApostleBind {
	/** The tick of {@link ApostleMove#BIND} the blades meet, and what they must be within for it: reach and arc. */
	public static final int CATCH = 12;
	public static final double REACH = 2.3;
	public static final float ARC = 70.0F;
	/** Ticks into a fight before it is first tried, and how near and far the hunter may stand for it to be. */
	public static final int FIRST = 160;
	public static final double NEAR = 1.2;
	public static final double FAR = 4.0;
	/** What the same cut takes from a hunter with nothing in hand to catch. */
	public static final float PLAIN = 8.0F;
	/** The tick the wrench's cut lands, the tick they are borne over, and how long they lie. */
	public static final int CUT_AT = 5;
	public static final int HEAVE_AT = 4;
	public static final int LAIN = 44;
	/** The share of their strength their sword arm must still put behind a blow for them to try it. */
	private static final float ARM = 0.8F;

	private final RustApostle self;
	private BladeBind.@Nullable Terms terms;
	private long ready;

	ApostleBind(final RustApostle self) {
		this.self = self;
	}

	/** Makes it one of the things they do in this fight, on these terms; null, and they never do. */
	void wake(final BladeBind.@Nullable Terms on) {
		this.terms = on;
		this.ready = this.self.level().getGameTime() + FIRST;
	}

	/** The fight begins now, whatever was shown before it: their first moments are theirs. */
	public void grace() {
		this.ready = this.self.level().getGameTime() + FIRST;
	}

	/** Test hook: ready to be tried now. */
	public void ready() {
		this.ready = 0L;
	}

	/** Whether they stand in it now. */
	public boolean holding() {
		return this.self.move() == ApostleMove.BIND_HOLD;
	}

	/** The move to begin it with, when it is time and the hunter has a blade out to catch; null otherwise. */
	@Nullable ApostleMove next(final ServerPlayer target) {
		long now = this.self.level().getGameTime();
		double distance = this.self.distanceTo(target);
		if (this.terms == null || now < this.ready || distance < NEAR || distance > FAR || this.self.flesh.hurt().power() < ARM
			|| WeaponStyle.of(target.getMainHandItem()) == null || !BladeBind.can(target)) {
			return null;
		}
		this.ready = now + this.terms.cooldown();
		return ApostleMove.BIND;
	}

	/** One tick of a move of this: true when another was begun in its place. */
	boolean run(final ServerLevel level, final @Nullable ServerPlayer target, final ApostleMove move, final int t, final Vec3 forward) {
		if (this.terms == null || target == null) {
			return false;
		}
		switch (move) {
			case BIND -> {
				this.shown(level, t);
				if (t != CATCH || !ApostleActs.covers(this.self, target, REACH, ARC, forward) || life.shizune.mistinn.stamina.RollService.dodging(target)) {
					return false;
				}
				// nothing in their hand to catch: it is only a cut
				if (WeaponStyle.of(target.getMainHandItem()) == null) {
					this.self.land(level, target, PLAIN, 0.4, 0.0);
				} else if (BladeBind.engage(target, this.self, this.terms)) {
					this.self.begin(ApostleMove.BIND_HOLD);
					return true;
				}
			}
			case BIND_HOLD -> {
				if (!BladeBind.holds(target, this.self)) {
					this.self.begin(ApostleMove.BACKSTEP);
					return true;
				}
				// edge on edge at arm's length: drawn in or pressed back to it, and no further
				Vec3 to = target.position().subtract(this.self.position()).multiply(1.0, 0.0, 1.0);
				// the step in carries them the rest of the way at once; after that they only keep the distance
				double most = t < 3 ? 0.6 : 0.2;
				double step = Mth.clamp(to.length() - BladeBind.GAP, -most, most);
				Vec3 toward = to.lengthSqr() < 1.0E-6 ? Vec3.ZERO : to.normalize().scale(step);
				this.self.setDeltaMovement(toward.x, Math.min(0.0, this.self.getDeltaMovement().y), toward.z);
				if (t % 9 == 4) {
					level.playSound(null, this.self.blockPosition(), SoundEvents.GRINDSTONE_USE, SoundSource.HOSTILE, 0.35F, 1.7F + this.self.getRandom().nextFloat() * 0.2F);
					Vec3 met = this.self.position().add(to.scale(0.5)).add(0.0, 1.3, 0.0);
					level.sendParticles(ParticleTypes.CRIT, met.x, met.y, met.z, 3, 0.05, 0.05, 0.05, 0.08);
				}
			}
			case BIND_CUT -> {
				if (t == CUT_AT && this.self.distanceToSqr(target) < BladeBind.BROKEN_OFF * BladeBind.BROKEN_OFF) {
					level.playSound(null, this.self.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 0.9F, 0.8F);
					this.self.land(level, target, this.terms.cut(), 0.4, 0.0);
				}
			}
			case BIND_HEAVE -> {
				if (t == HEAVE_AT && this.self.distanceToSqr(target) < BladeBind.BROKEN_OFF * BladeBind.BROKEN_OFF) {
					level.playSound(null, this.self.blockPosition(), SoundEvents.PLAYER_ATTACK_KNOCKBACK, SoundSource.HOSTILE, 1.0F, 0.7F);
					this.self.land(level, target, this.terms.heave(), 0.0, 0.0);
					// over backwards along the floor if they can be put there, only shoved off if they were only just up
					if (target.isAlive() && Floored.floor(target, this.self, LAIN, false)) {
						Floored.thrown(target, 0.45);
					} else if (target.isAlive()) {
						ApostleActs.sent(this.self, target, 1.2, 0.0);
					}
				}
			}
			default -> {
			}
		}
		return false;
	}

	/** The blade shown before the step: heard as it comes up, seen along its edge at the top, heard again as it comes down. */
	private void shown(final ServerLevel level, final int t) {
		if (t == 2) {
			level.playSound(null, this.self.blockPosition(), SoundEvents.TRIDENT_RETURN, SoundSource.HOSTILE, 0.9F, 0.7F);
		} else if (t == 6) {
			level.playSound(null, this.self.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.HOSTILE, 1.4F, 1.6F);
			Vec3 edge = this.self.position().add(0.0, 2.3, 0.0);
			level.sendParticles(ParticleTypes.ENCHANTED_HIT, edge.x, edge.y, edge.z, 8, 0.15, 0.2, 0.15, 0.02);
		} else if (t == 9) {
			level.playSound(null, this.self.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 0.8F, 0.6F);
		}
	}

	/** How it went, once: what they do about it. It is not tried again for a while, however it went. */
	void settled(final ServerLevel level, final ServerPlayer player, final int how) {
		if (this.terms != null) {
			this.ready = level.getGameTime() + this.terms.cooldown();
		}
		if (!this.holding()) {
			return;
		}
		switch (how) {
			case BladeBind.BROKEN -> {
				level.playSound(null, this.self.blockPosition(), SoundEvents.SHIELD_BLOCK.value(), SoundSource.PLAYERS, 1.0F, 1.6F);
				this.self.begin(ApostleMove.BIND_BROKEN);
			}
			case BladeBind.CUT -> this.self.begin(ApostleMove.BIND_CUT);
			case BladeBind.HEAVED -> this.self.begin(ApostleMove.BIND_HEAVE);
			default -> this.self.begin(ApostleMove.BACKSTEP);
		}
	}

	/** The hunter's own cut into the opening lands. */
	void countered(final ServerLevel level, final ServerPlayer player) {
		if (this.terms == null || this.self.move() != ApostleMove.BIND_BROKEN) {
			return;
		}
		level.playSound(null, this.self.blockPosition(), SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 1.0F, 0.9F);
		Vec3 at = this.self.position().add(0.0, 1.2, 0.0);
		level.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 12, 0.2, 0.3, 0.2, 0.3);
		this.self.hurtServer(level, this.self.damageSources().playerAttack(player), this.terms.counter());
	}
}
