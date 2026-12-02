package life.shizune.mistinn.keeper;

import life.shizune.mistinn.boss.BossMove;
import life.shizune.mistinn.boss.HitShape;
import life.shizune.mistinn.boss.MoveRunner;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import static life.shizune.mistinn.keeper.SnufferMoves.AMBUSH_APPEARS;
import static life.shizune.mistinn.keeper.SnufferMoves.CLUTCH;
import static life.shizune.mistinn.keeper.SnufferMoves.THROW;

/** What the Snuffer's moves do when they land: the grab, the ambush from the mist, the leap and its wave, the chain hook. */
public final class SnufferStrikes {
	private SnufferStrikes() {
	}

	/** Catches the target in reach at {@link SnufferMoves#CLUTCH}, holds them up before it, and slams them down at {@link SnufferMoves#THROW}; lets go of anyone gone. */
	static void grab(final MoveRunner.Context context) {
		int tick = context.tick();
		BossMove.Strike strike = context.move().strikes().getFirst();
		if (tick == CLUTCH) {
			if (context.target instanceof ServerPlayer player && player.isAlive() && strike.shape().hits(context.boss, player)) {
				context.note("held", player);
				context.level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_ATTACK_KNOCKBACK, SoundSource.HOSTILE, 1.2F, 0.6F);
			}
			return;
		}
		ServerPlayer held = context.note("held");
		if (held == null || tick < CLUTCH || tick > THROW) {
			return;
		}
		// dead, gone elsewhere, or no longer a hunter: let go
		if (!held.isAlive() || held.level() != context.level || held.isSpectator() || held.isCreative() || held.distanceTo(context.boss) > 5.0) {
			context.note("held", null);
			return;
		}
		Vec3 facing = HitShape.facing(context.boss);
		Vec3 front = context.boss.position().add(facing.scale(1.4));
		if (tick < THROW) {
			double lift = 0.6 + (tick - CLUTCH) * 0.09;
			held.teleportTo(context.level, front.x, context.boss.getY() + lift, front.z, java.util.Set.of(), held.getYRot(), held.getXRot(), false);
			held.setDeltaMovement(Vec3.ZERO);
			held.syncVelocity = true;
			return;
		}
		held.teleportTo(context.level, front.x, context.boss.getY(), front.z, java.util.Set.of(), held.getYRot(), held.getXRot(), false);
		context.strikeOne(held, strike);
		held.setDeltaMovement(0.0, 0.25, 0.0);
		held.syncVelocity = true;
		context.level.playSound(null, held.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 0.6F, 1.6F);
		context.level.sendParticles(ParticleTypes.WHITE_ASH, held.getX(), held.getY() + 0.1, held.getZ(), 40, 0.8, 0.1, 0.8, 0.05);
		context.note("held", null);
	}

	/** Gone at tick 4; at {@link SnufferMoves#AMBUSH_APPEARS}, behind the hunter (or as near behind as the room allows), facing them. */
	static void ambush(final MoveRunner.Context context) {
		int tick = context.tick();
		Mob boss = context.boss;
		if (tick == 4) {
			boss.setInvisible(true);
			context.level.sendParticles(ParticleTypes.LARGE_SMOKE, boss.getX(), boss.getY() + 1.2, boss.getZ(), 30, 0.4, 0.8, 0.4, 0.02);
		} else if (tick == AMBUSH_APPEARS) {
			if (context.target != null) {
				Vec3 behind = behind(context);
				boss.teleportTo(behind.x, behind.y, behind.z);
				Vec3 to = context.target.position().subtract(behind);
				float yaw = (float) Math.toDegrees(Math.atan2(-to.x, to.z));
				boss.setYRot(yaw);
				boss.setYHeadRot(yaw);
				boss.setYBodyRot(yaw);
			}
			boss.setInvisible(false);
			context.level.sendParticles(ParticleTypes.LARGE_SMOKE, boss.getX(), boss.getY() + 1.2, boss.getZ(), 30, 0.4, 0.8, 0.4, 0.02);
			context.level.playSound(null, boss.blockPosition(), SoundEvents.BELL_RESONATE, SoundSource.HOSTILE, 1.2F, 0.6F);
		} else if (tick == 24) {
			boss.swing(InteractionHand.MAIN_HAND, boss.getMainHandItem().getAttackAnimation(), true);
		}
	}

	/** A spot two blocks behind the hunter, as they face, with room to stand; failing that, beside them, then where it is. */
	private static Vec3 behind(final MoveRunner.Context context) {
		LivingEntity target = context.target;
		Vec3 look = Vec3.directionFromRotation(0.0F, target.getYRot());
		for (double degrees : new double[] {0.0, 45.0, -45.0, 90.0, -90.0, 135.0, -135.0, 180.0}) {
			double angle = Math.toRadians(degrees);
			Vec3 back = new Vec3(-look.x * Math.cos(angle) + look.z * Math.sin(angle), 0.0, -look.z * Math.cos(angle) - look.x * Math.sin(angle));
			Vec3 at = target.position().add(back.scale(2.2));
			if (context.level.noCollision(context.boss, context.boss.getBoundingBox().move(at.subtract(context.boss.position())))
				&& !context.level.noCollision(context.boss, context.boss.getBoundingBox().move(at.subtract(context.boss.position())).move(0.0, -0.5, 0.0))) {
				return at;
			}
		}
		return context.boss.position();
	}

	/** Salt grains rise where the leap will come down. */
	static void saltWhereItWillLand(final ServerLevel level, final Mob boss, final @Nullable LivingEntity target, final int tick) {
		if (target != null) {
			level.sendParticles(ParticleTypes.WHITE_ASH, target.getX(), target.getY() + 0.1, target.getZ(), 12, 1.6, 0.05, 1.6, 0.0);
		}
	}

	/**
	 * The leap at tick 20, at the target (no further than eight blocks); in the air through 30, held there until it
	 * comes down; the landing strikes. A hang keeps it at the top of the leap that many ticks first, the pole raised,
	 * until a roll is spent; a wave sends the salt bursting out along the floor six ticks after it lands.
	 */
	static BossMove.Script leap(final int hang, final boolean wave) {
		return context -> {
			int tick = context.tick();
			if (tick == 20) {
				Vec3 to = context.target == null ? Vec3.ZERO : context.target.position().subtract(context.boss.position());
				Vec3 flat = new Vec3(to.x, 0, to.z);
				double reach = Math.min(flat.length(), 8.0) / 8.0;
				Vec3 push = flat.lengthSqr() < 1.0E-4 ? Vec3.ZERO : flat.normalize().scale(0.9 * reach);
				context.boss.setDeltaMovement(push.x, 0.75, push.z);
				context.boss.needsSync = true;
				context.note("air", 0);
				context.note("hang", hang);
				return;
			}
			Integer air = context.note("air");
			if (air != null && tick >= 20 && tick <= 30) {
				air++;
				context.note("air", air);
				Integer hanging = context.note("hang");
				if (hanging != null && hanging > 0 && air > 3 && context.boss.getDeltaMovement().y <= 0.05) {
					// it hangs at the top of the leap, the pole raised, and waits
					context.boss.setNoGravity(hanging > 1);
					context.boss.setDeltaMovement(context.boss.getDeltaMovement().multiply(0.2, 0.0, 0.2));
					context.boss.needsSync = true;
					context.note("hang", hanging - 1);
					if (hanging % 6 == 0) {
						context.level.playSound(null, context.boss.blockPosition(), SoundEvents.CHAIN_STEP, SoundSource.HOSTILE, 1.0F, 0.5F);
					}
					context.hold();
					return;
				}
				boolean landed = air > 2 && context.boss.onGround();
				if (landed || air > 60 + hang) {
					context.boss.setNoGravity(false);
					land(context);
					context.note("air", null);
					context.skipTo(30);
				} else if (tick == 30) {
					context.hold();
				}
				return;
			}
			if (wave && tick == 36) {
				wave(context);
			}
		};
	}

	/** The salt bursts outward along the floor: whoever stands on it in the ring beyond the landing loses their footing. */
	private static void wave(final MoveRunner.Context context) {
		ServerLevel level = context.level;
		Mob boss = context.boss;
		BossMove.Strike strike = context.move().strikes().get(1);
		for (int i = 0; i < 48; i++) {
			double angle = i * Math.PI * 2.0 / 48.0;
			for (double r = 5.0; r <= 8.5; r += 1.75) {
				level.sendParticles(ParticleTypes.WHITE_ASH, boss.getX() + Math.cos(angle) * r, boss.getY() + 0.1, boss.getZ() + Math.sin(angle) * r, 3, 0.2, 0.05, 0.2, 0.02);
			}
		}
		level.playSound(null, boss.blockPosition(), SoundEvents.GRAVEL_BREAK, SoundSource.HOSTILE, 1.6F, 0.5F);
		for (Player player : level.getEntitiesOfClass(Player.class, boss.getBoundingBox().inflate(9.0, 1.5, 9.0))) {
			if (player.position().subtract(boss.position()).horizontalDistance() > 4.5 && strike.shape().hits(boss, player)) {
				context.strikeOne(player, strike);
				player.setDeltaMovement(player.getDeltaMovement().add(0, 0.3, 0));
				player.syncVelocity = true;
			}
		}
	}

	private static void land(final MoveRunner.Context context) {
		ServerLevel level = context.level;
		Mob boss = context.boss;
		level.playSound(null, boss.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1.0F, 1.4F);
		level.sendParticles(ParticleTypes.WHITE_ASH, boss.getX(), boss.getY() + 0.1, boss.getZ(), 80, 2.5, 0.1, 2.5, 0.05);
		level.sendParticles(ParticleTypes.EXPLOSION, boss.getX(), boss.getY() + 0.2, boss.getZ(), 1, 0, 0, 0, 0);
		BossMove.Strike strike = context.move().strikes().getFirst();
		for (Player player : level.getEntitiesOfClass(Player.class, boss.getBoundingBox().inflate(6.0, 1.5, 6.0))) {
			if (strike.shape().hits(boss, player)) {
				context.strikeOne(player, strike);
				player.setDeltaMovement(player.getDeltaMovement().add(0, 0.35, 0));
				player.syncVelocity = true;
			}
		}
	}

	/** The throw at tick 14 drags the target in; ten ticks later the pole strikes the face, if they are still there. */
	static void hook(final MoveRunner.Context context) {
		int tick = context.tick();
		if (tick == 14) {
			pull(context, 1.6);
		} else if (tick == 24) {
			ServerPlayer player = hooked(context, 4.0);
			context.note("hooked", null);
			if (player != null) {
				context.boss.swing(InteractionHand.MAIN_HAND, context.boss.getMainHandItem().getAttackAnimation(), true);
				context.strikeOne(player, context.move().strikes().getFirst());
			}
		}
	}

	/** Throws the hook at the target (in sight and within 12.5 blocks) and yanks them in, no faster than {@code speed}. */
	static void pull(final MoveRunner.Context context, final double speed) {
		if (!(context.target instanceof ServerPlayer player) || context.boss.distanceTo(player) > 12.5 || !context.boss.hasLineOfSight(player)) {
			return;
		}
		Vec3 pull = context.boss.position().subtract(player.position());
		Vec3 flat = new Vec3(pull.x, 0, pull.z);
		if (flat.lengthSqr() > 1.0E-4) {
			Vec3 drag = flat.normalize().scale(Math.min(speed, 0.25 * flat.length()));
			player.setDeltaMovement(drag.x, 0.3, drag.z);
			player.syncVelocity = true;
		}
		context.level.playSound(null, player.blockPosition(), SoundEvents.CHAIN_BREAK, SoundSource.HOSTILE, 1.5F, 0.8F);
		context.note("hooked", player);
	}

	/** The hooked hunter, if they are still alive, still here, and within {@code reach}; a hunter gone is let go. */
	static @Nullable ServerPlayer hooked(final MoveRunner.Context context, final double reach) {
		ServerPlayer player = context.note("hooked");
		if (player == null || !player.isAlive() || player.level() != context.level || context.boss.distanceTo(player) > reach) {
			return null;
		}
		return player;
	}
}
