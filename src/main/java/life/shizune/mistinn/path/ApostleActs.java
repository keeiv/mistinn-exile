package life.shizune.mistinn.path;

import life.shizune.mistinn.registry.MistinnParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * What only one of {@link RustApostle}'s moves does, at the ticks {@link ApostleMove} names: the sounds of the arms
 * being drawn, changed and wiped, the leap's arc, the draw-cut's step through and its falling, and the cut a blow
 * leaves in the air. Kept apart from the hunter so that what they are and what a move looks like can each be read
 * alone.
 */
public final class ApostleActs {
	/** How far past them the draw-cut carries, and the most it may drop on the far side. */
	private static final double IAI_PAST = 2.4;
	private static final double IAI_DROP = 3.0;

	/** How far above or below them the other may stand and still be found by a blow, in blocks. */
	static final double HIGH = 2.5;

	private ApostleActs() {
	}

	/** The sounds of the moves that are not blows: the arms changed, drawn, wiped. */
	static void sounds(final ServerLevel level, final RustApostle self, final ApostleMove move, final int t) {
		if (self.arms.sword.sounds(level, move, t)) {
			return;
		}
		switch (move) {
			case SWAP -> {
				if (t == 1) {
					level.playSound(null, self.blockPosition(), SoundEvents.ARMOR_EQUIP_CHAIN.value(), SoundSource.HOSTILE, 0.7F, 1.4F);
				}
				if (t == ApostleMove.SWAP_AT) {
					level.playSound(null, self.blockPosition(), SoundEvents.PLAYER_ATTACK_NODAMAGE, SoundSource.HOSTILE, 0.8F, 1.6F);
				}
			}
			case DRAW -> {
				if (t == 2) {
					level.playSound(null, self.blockPosition(), SoundEvents.TRIDENT_RETURN, SoundSource.HOSTILE, 0.7F, 1.6F);
				}
				if (t == 8 || t == 14) {
					level.playSound(null, self.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 0.45F, 1.8F);
				}
				if (t == 24) {
					level.playSound(null, self.blockPosition(), SoundEvents.ARMOR_EQUIP_NETHERITE.value(), SoundSource.HOSTILE, 0.8F, 1.2F);
				}
			}
			case FLICK -> {
				if (t == 6) {
					level.playSound(null, self.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 0.5F, 2.0F);
				}
			}
			case LET_GO -> {
				if (t == 2) {
					// the weight that was to go stamped into the floor: heard, and the floor's dust thrown up
					BlockPos under = self.blockPosition().below();
					BlockState floor = level.getBlockState(under);
					level.playSound(null, self.blockPosition(), floor.getSoundType().getStepSound(), SoundSource.HOSTILE, 1.4F, 0.6F);
					level.playSound(null, self.blockPosition(), SoundEvents.ARMOR_EQUIP_CHAIN.value(), SoundSource.HOSTILE, 0.6F, 0.7F);
					if (!floor.isAir()) {
						Vec3 front = Vec3.directionFromRotation(0.0F, self.getYRot()).scale(0.6);
						level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, floor), self.getX() + front.x, self.getY() + 0.05, self.getZ() + front.z,
							14, 0.3, 0.02, 0.3, 0.12);
					}
				}
			}
			default -> {
			}
		}
	}

	/** The cut a blow leaves in the air: a sweep in front, or all round for a turn. */
	static void sweep(final ServerLevel level, final RustApostle self, final float arc, final Vec3 forward) {
		int sweeps = arc >= 360.0F ? 6 : 2;
		for (int i = 0; i < sweeps; i++) {
			float angle = arc >= 360.0F ? i * 60.0F : (i - 0.5F) * 30.0F;
			Vec3 dir = forward.yRot((float) Math.toRadians(angle));
			level.sendParticles(MistinnParticles.sweep(self.getMainHandItem()), self.getX() + dir.x * 1.7, self.getY() + 1.0, self.getZ() + dir.z * 1.7, 1, 0.0, 0.0, 0.0, 0.0);
		}
	}

	/** Whether a blow reaching this far and this wide about the facing finds the other. */
	static boolean covers(final RustApostle self, final LivingEntity target, final double reach, final float arc, final Vec3 forward) {
		Vec3 to = target.position().subtract(self.position()).multiply(1.0, 0.0, 1.0);
		double distance = to.length() - target.getBbWidth() / 2.0;
		if (distance > reach || Math.abs(target.getY() - self.getY()) > HIGH) {
			return false;
		}
		if (arc >= 360.0F || to.length() < 0.8) {
			return true;
		}
		return to.normalize().dot(forward) >= Math.cos(Math.toRadians(arc / 2.0));
	}

	/**
	 * One tick of what throws the body: forward, to the side and up at the ticks the move names, a move that carries
	 * them at the other thrown as hard as the gap asks ({@link ApostleChoice#drive}). True when a move that crosses
	 * ground is broken off as it was about to commit, the other no longer where it could find them.
	 */
	static boolean thrown(final RustApostle self, final ApostleMove move, final int t, final @Nullable ServerPlayer target, final Vec3 forward) {
		Vec3 gap = target == null ? Vec3.ZERO : target.position().subtract(self.position());
		double leapTravel = target != null && move == ApostleMove.LEAP_CLEAVE && t == move.lock ? leapTravel(gap, target.getKnownMovement(), forward) : 0.0;
		if (target != null && self.mind.letsGo(move, t, gap, forward, leapTravel)) {
			return true;
		}
		Vec3 right = new Vec3(-forward.z, 0.0, forward.x);
		for (ApostleMove.Impulse impulse : move.impulses) {
			if (impulse.tick() == t) {
				double hard = target == null ? 1.0 : self.arms.sword.thrown(move, gap, ApostleChoice.drive(move, gap.multiply(1.0, 0.0, 1.0).dot(forward)));
				Vec3 push = forward.scale(impulse.forward() * hard).add(right.scale(impulse.side()));
				self.setDeltaMovement(push.x, impulse.up() > 0.0 ? impulse.up() : self.getDeltaMovement().y, push.z);
				self.syncVelocity = true;
			}
		}
		return false;
	}

	/** What the air leaves of a body's going each tick. */
	private static final double AIR = 0.91;
	/** They are down a few ticks before the cut, and the floor takes the rest of the going: thrown this much harder for it, as measured. */
	private static final double LANDS_EARLY = 1.3;
	/** Ticks of the other's own going the leap is aimed ahead by: most of its time in the air. */
	private static final double LEAP_LEADS = 9.0;

	/** Where the bound is aimed, used by both the check of the landing and the push off the floor. */
	static double leapTravel(final Vec3 gap, final Vec3 movement, final Vec3 forward) {
		Vec3 lead = gap.add(movement.scale(LEAP_LEADS)).multiply(1.0, 0.0, 1.0);
		return Math.clamp(lead.dot(forward) - 1.6, 0.0, 7.4);
	}

	/** 大劍・飛び込み: off the ground toward the thing in one long low bound, and down through it. */
	static void leap(final ServerLevel level, final RustApostle self, final @Nullable ServerPlayer target, final int t, final Vec3 forward) {
		if (t == 2) {
			level.playSound(null, self.blockPosition(), SoundEvents.ARMOR_EQUIP_NETHERITE.value(), SoundSource.HOSTILE, 0.8F, 0.7F);
		}
		if (t == ApostleMove.LEAP_OFF && target != null) {
			// at where they will be when it comes down, as they are going now: one who only walks back is still under it
			double reach = leapTravel(target.position().subtract(self.position()), target.getKnownMovement(), forward);
			// the air takes a little of the going each tick: thrown hard enough that what is left adds up to the gap
			int ticks = ApostleMove.LEAP_DOWN - ApostleMove.LEAP_OFF;
			Vec3 run = forward.scale(reach * LANDS_EARLY * (1.0 - AIR) / (1.0 - Math.pow(AIR, ticks)));
			self.setDeltaMovement(run.x, 0.56, run.z);
			self.syncVelocity = true;
			level.playSound(null, self.blockPosition(), SoundEvents.BREEZE_JUMP, SoundSource.HOSTILE, 1.0F, 0.8F);
			level.sendParticles(ParticleTypes.CLOUD, self.getX(), self.getY() + 0.1, self.getZ(), 10, 0.3, 0.05, 0.3, 0.02);
		}
		if (t == ApostleMove.LEAP_DOWN + 2) {
			level.playSound(null, self.blockPosition(), SoundEvents.MACE_SMASH_GROUND, SoundSource.HOSTILE, 1.0F, 1.1F);
			Vec3 at = self.position().add(forward.scale(1.8));
			level.sendParticles(ParticleTypes.CLOUD, at.x, at.y + 0.1, at.z, 18, 0.7, 0.05, 0.7, 0.04);
		}
	}

	/**
	 * 居合: still and low, then through and past; a breath; it falls. Returns the way they face from here on: turned
	 * the way the cut carried them once they are through, as they were before it.
	 */
	static float iai(final ServerLevel level, final RustApostle self, final ServerPlayer target, final int t, final float facing) {
		float yaw = facing;
		if (t == 1) {
			level.playSound(null, self.blockPosition(), SoundEvents.TRIDENT_RETURN, SoundSource.HOSTILE, 0.8F, 0.6F);
		}
		if (t == 20) {
			level.playSound(null, self.blockPosition(), SoundEvents.ARMOR_EQUIP_NETHERITE.value(), SoundSource.HOSTILE, 0.6F, 0.6F);
		}
		if (t == ApostleMove.IAI_THROUGH) {
			// through the thing and past it, already turned the way the cut carried them
			Vec3 from = self.position();
			Vec3 dir = target.position().subtract(from).multiply(1.0, 0.0, 1.0);
			dir = dir.lengthSqr() < 1.0E-4 ? Vec3.directionFromRotation(0.0F, self.getYRot()) : dir.normalize();
			Vec3 past = through(level, self, target.position(), dir);
			for (int i = 0; i <= 10; i++) {
				Vec3 p = from.lerp(past, i / 10.0);
				level.sendParticles(MistinnParticles.sweep(self.getMainHandItem()), p.x, p.y + 1.1, p.z, 1, 0.0, 0.0, 0.0, 0.0);
				level.sendParticles(ParticleTypes.CLOUD, p.x, p.y + 0.6, p.z, 2, 0.1, 0.2, 0.1, 0.01);
			}
			self.teleportTo(past.x, past.y, past.z);
			yaw = (float) Math.toDegrees(Math.atan2(-dir.x, dir.z));
			self.hold(yaw);
			level.playSound(null, target.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 1.4F, 0.6F);
			level.playSound(null, target.blockPosition(), SoundEvents.TRIDENT_RIPTIDE_3.value(), SoundSource.HOSTILE, 0.9F, 1.4F);
		}
		if (t == ApostleMove.IAI_FALLS && self.terms.mortal) {
			// between those who can both fall the draw-cut is a blow like the rest: a hard one
			self.land(level, target, 26.0F, 1.2, 0.0);
		} else if (t == ApostleMove.IAI_FALLS) {
			// no thing walks on after this
			level.playSound(null, self.blockPosition(), SoundEvents.ARMOR_EQUIP_IRON.value(), SoundSource.HOSTILE, 1.0F, 1.5F);
			Thirteenth.finishing(target);
			target.hurtServer(level, self.damageSources().mobAttack(self), 4000.0F);
			if (target.isAlive()) {
				target.kill(level);
			}
		}
		return yaw;
	}

	/**
	 * Where a cut through someone at {@code at} carries the one who makes it: as far past them as there is room to stand, a
	 * step up or down allowed, never into a wall and never out over a drop; with nowhere past them, it stops short in front.
	 */
	public static Vec3 through(final ServerLevel level, final net.minecraft.world.entity.Entity self, final Vec3 at, final Vec3 dir) {
		for (double past = IAI_PAST; past > 0.7; past -= 0.4) {
			for (int step : new int[] {0, 1, -1}) {
				Vec3 spot = at.add(dir.x * past, step, dir.z * past);
				net.minecraft.world.phys.AABB body = self.getBoundingBox().move(spot.subtract(self.position()));
				// room for the body, and something under it within a short fall
				if (level.noCollision(self, body) && !level.noCollision(self, body.expandTowards(0.0, -IAI_DROP, 0.0))) {
					return spot;
				}
			}
		}
		return at.subtract(dir.x * 1.2, 0.0, dir.z * 1.2);
	}

	/** Made greater than a hunter: this much health, all of it there, and this many times the size. */
	static void grown(final RustApostle self, final double health, final double scale) {
		net.minecraft.world.entity.ai.attributes.AttributeInstance most = self.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH);
		if (most != null) {
			most.setBaseValue(health);
		}
		self.setHealth(self.getMaxHealth());
		self.arms.gird();
		net.minecraft.world.entity.ai.attributes.AttributeInstance size = self.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.SCALE);
		if (size != null) {
			size.setBaseValue(scale);
		}
	}

	/** Says a line, under the screen, to everyone near. */
	static void say(final RustApostle self, final String sequence) {
		if (self.level() instanceof net.minecraft.server.level.ServerLevel level) {
			for (net.minecraft.server.level.ServerPlayer player : level.getPlayers(p -> p.distanceToSqr(self) < 64.0 * 64.0)) {
				net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(player, new life.shizune.mistinn.story.StoryService.LinesPayload(sequence, -1, ""));
			}
		}
	}

	/** What a blow that has landed does to where the other stands: sent back from them, or drawn in toward them. */
	static void sent(final RustApostle self, final net.minecraft.server.level.ServerPlayer target, final double knockback, final double pull) {
		net.minecraft.world.phys.Vec3 away = target.position().subtract(self.position()).multiply(1.0, 0.0, 1.0);
		away = away.lengthSqr() < 1.0E-4 ? net.minecraft.world.phys.Vec3.directionFromRotation(0.0F, self.getYRot()) : away.normalize();
		if (knockback > 0.0) {
			target.setDeltaMovement(away.x * knockback, 0.3, away.z * knockback);
			target.syncVelocity = true;
		} else if (pull > 0.0) {
			target.setDeltaMovement(-away.x * pull, 0.1, -away.z * pull);
			target.syncVelocity = true;
		}
	}

	/** A blow lands, or misses: the sound and the cut in the air either way. */
	static void strike(final ServerLevel level, final RustApostle self, final @Nullable ServerPlayer target, final ApostleMove.Hit hit, final Vec3 forward) {
		ApostleMove move = self.move();
		life.shizune.mistinn.weapon.WeaponStyle style = self.held();
		if (style != null && (move == null || !move.floors())) {
			self.struckWith.add(style);
			level.playSound(null, self.blockPosition(), style.swingSound(), SoundSource.HOSTILE, 1.0F, 0.95F + self.getRandom().nextFloat() * 0.1F);
		}
		if (move == null || !move.floors()) {
			sweep(level, self, hit.arc(), forward);
		}
		boolean sweep = self.eyes.sweepsSmoke(level, move, hit, forward);
		boolean found = !sweep && target != null && self.eyes.canStrike(level, target) && covers(self, target, hit.reach(), hit.arc(), forward)
			&& self.land(level, target, hit.damage(), hit.knockback(), hit.pull());
		self.mind.cut(found);
		if (found && move != null) {
			self.medic.landed(target, move, self.moveTicks);
		}
	}
}
