package life.shizune.mistinn.enemy;

import life.shizune.mistinn.keeper.RustWheel;
import life.shizune.mistinn.keeper.Snuffer;
import life.shizune.mistinn.keeper.SunkenBell;
import life.shizune.mistinn.rift.RiftChild;
import life.shizune.mistinn.rift.RiftHerald;
import life.shizune.mistinn.terra.CrystalDrake;
import life.shizune.mistinn.terra.CrystalElder;
import life.shizune.mistinn.terra.GateSentry;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 大型生物的死: a great creature does not tip over and vanish in a second as a chicken does. It takes its time, each in its
 * own way (the models pose it by {@code deathTime}): the drake and the elder drop out of the air and lie with their wings
 * slack, the gate sentry loses its power and kneels, the herald sinks down and comes apart in ash, and the rift takes its
 * child back. The Snuffer dies on its knees, leaning on its staff; the bell is pulled over by its own weight and tolls once
 * more; the wheel goes over on its side, and the man chained to it with it. What it leaves and who is thanked for it is settled the moment it dies, as ever.
 */
public final class GreatDeath {
	public static final int ELDER = 74;
	public static final int DRAKE = 44;
	public static final int SENTRY = 60;
	public static final int HERALD = 60;
	public static final int CHILD = 64;
	public static final int SNUFFER = 76;
	public static final int BELL = 72;
	public static final int WHEEL = 72;
	/** The keepers' deaths are clips ({@code death}), played this far and held: the last ticks of one hand the body back. */
	public static final int SNUFFER_POSED = 60;
	public static final int KEEPER_POSED = 56;
	/** When the Snuffer's knees go, and its flame; when the bell meets the floor, and when the wheel does. */
	public static final int SNUFFER_DOWN = 28;
	public static final int SNUFFER_OUT = 50;
	public static final int BELL_DOWN = 34;
	public static final int WHEEL_DOWN = 36;
	/** When the sentry's knees meet the ground, when the herald's do, and when the rift begins to draw its child in. */
	public static final int SENTRY_DOWN = 22;
	public static final int HERALD_DOWN = 20;
	/** When the ring over the herald's head breaks. */
	public static final int HERALD_RING = 10;
	public static final int CHILD_TAKEN = 34;
	/** A drake's death waits here until the ground has it, however high up it was killed. */
	public static final int LANDS = 12;

	private GreatDeath() {
	}

	/** How many ticks this creature takes to die; 0 for one that dies as any other. */
	public static int length(final LivingEntity entity) {
		return switch (entity) {
			case CrystalElder elder -> ELDER;
			case CrystalDrake drake -> DRAKE;
			case GateSentry sentry -> SENTRY;
			case RiftHerald herald -> HERALD;
			case RiftChild child -> CHILD;
			case Snuffer snuffer -> SNUFFER;
			case SunkenBell bell -> BELL;
			case RustWheel wheel -> WHEEL;
			default -> 0;
		};
	}

	/** One tick of dying, in place of vanilla's. Returns whether this creature dies its own death. */
	public static boolean tick(final LivingEntity entity) {
		int length = length(entity);
		if (length == 0) {
			return false;
		}
		if (entity.deathTime == LANDS && entity instanceof CrystalDrake && !entity.onGround() && !entity.isInWater() && !entity.isInLava()) {
			return true;
		}
		entity.deathTime++;
		if (!(entity.level() instanceof ServerLevel level) || entity.isRemoved()) {
			return true;
		}
		if (entity.deathTime >= length && staged(level, entity)) {
			return true;
		}
		if (entity.deathTime >= length) {
			end(level, entity);
			level.broadcastEntityEvent(entity, (byte) 60);
			entity.remove(Entity.RemovalReason.KILLED);
			return true;
		}
		heard(level, entity, entity.deathTime);
		return true;
	}

	/** Whether a keeper still lies there for its scene, in a world of the story: its last words are said over it. */
	private static boolean staged(final ServerLevel level, final LivingEntity entity) {
		return (entity instanceof SunkenBell || entity instanceof RustWheel) && entity.deathTime < Snuffer.STORY_DEATH_TICKS
			&& life.shizune.mistinn.story.StoryService.active(level.getServer());
	}

	/** What is heard and thrown up on one tick of its dying. */
	public static void heard(final ServerLevel level, final LivingEntity entity, final int t) {
		switch (entity) {
			case CrystalDrake drake -> {
				if (t == 1) {
					// nothing holds it up any more
					drake.setNoGravity(false);
				}
				if (t == LANDS + 1) {
					boolean elder = drake instanceof CrystalElder;
					sound(level, entity, SoundEvents.MACE_SMASH_GROUND_HEAVY, elder ? 2.4F : 1.2F, elder ? 0.6F : 0.9F);
					dust(level, entity, elder ? 70 : 26);
				}
				if (t % 9 == 0) {
					sound(level, entity, SoundEvents.AMETHYST_CLUSTER_BREAK, 1.6F, 0.5F + t * 0.006F);
					motes(level, entity, ParticleTypes.END_ROD, 10, 0.03);
				}
			}
			case GateSentry sentry -> {
				if (t == 4) {
					sound(level, entity, SoundEvents.BEACON_DEACTIVATE, 1.6F, 0.6F);
				} else if (t == SENTRY_DOWN) {
					sound(level, entity, SoundEvents.ANVIL_LAND, 0.9F, 0.5F);
					sound(level, entity, SoundEvents.MACE_SMASH_GROUND_HEAVY, 1.4F, 0.7F);
					dust(level, entity, 40);
				}
				if (t > SENTRY_DOWN && t % 5 == 0) {
					motes(level, entity, ParticleTypes.CLOUD, 4, 0.02);
				}
			}
			case RiftHerald herald -> {
				if (t == HERALD_RING) {
					sound(level, entity, SoundEvents.AMETHYST_BLOCK_BREAK, 1.6F, 0.5F);
					BlockParticleOption shard = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.REDSTONE_BLOCK.defaultBlockState());
					level.sendParticles(shard, entity.getX(), entity.getY(0.85), entity.getZ(), 40, 0.45, 0.1, 0.45, 0.1);
				} else if (t == HERALD_DOWN) {
					sound(level, entity, SoundEvents.SOUL_SAND_BREAK, 1.4F, 0.6F);
				}
				if (t > HERALD_DOWN) {
					motes(level, entity, ParticleTypes.WHITE_ASH, 6 + (t - HERALD_DOWN) / 2, 0.02);
				}
			}
			case RiftChild child -> {
				if (t == 8 || t == 18) {
					// what it hung by gives, a strand at a time
					sound(level, entity, SoundEvents.CHAIN_BREAK, 1.8F, 0.5F);
				} else if (t == CHILD_TAKEN) {
					sound(level, entity, SoundEvents.WARDEN_SONIC_CHARGE, 2.0F, 0.7F);
				}
			}
			case Snuffer snuffer -> {
				if (t == SNUFFER_DOWN) {
					sound(level, entity, SoundEvents.CHAIN_HIT, 1.4F, 0.5F);
					sound(level, entity, SoundEvents.MACE_SMASH_GROUND, 0.8F, 0.7F);
				} else if (t == SNUFFER_OUT) {
					sound(level, entity, SoundEvents.CANDLE_EXTINGUISH, 1.8F, 0.6F);
					level.sendParticles(ParticleTypes.SMOKE, entity.getX(), entity.getY(0.6), entity.getZ(), 12, 0.15, 0.1, 0.15, 0.01);
				}
			}
			case SunkenBell bell -> {
				if (t == BELL_DOWN) {
					// the last toll
					sound(level, entity, SoundEvents.BELL_BLOCK, 3.0F, 0.5F);
					sound(level, entity, SoundEvents.BELL_RESONATE, 2.0F, 0.5F);
					sound(level, entity, SoundEvents.MACE_SMASH_GROUND_HEAVY, 1.6F, 0.6F);
					dust(level, entity, 50);
				}
			}
			case RustWheel wheel -> {
				if (t == 12 || t == 20) {
					sound(level, entity, SoundEvents.CHAIN_PLACE, 1.6F, 0.5F);
				} else if (t == WHEEL_DOWN) {
					sound(level, entity, SoundEvents.ANVIL_LAND, 1.4F, 0.5F);
					sound(level, entity, SoundEvents.MACE_SMASH_GROUND_HEAVY, 2.2F, 0.6F);
					dust(level, entity, 90);
				} else if (t == WHEEL_DOWN + 7) {
					sound(level, entity, SoundEvents.ANVIL_LAND, 0.6F, 0.7F);
				}
			}
			default -> {
			}
		}
	}

	private static void end(final ServerLevel level, final LivingEntity entity) {
		switch (entity) {
			case CrystalDrake drake -> {
				sound(level, entity, SoundEvents.AMETHYST_BLOCK_BREAK, 2.0F, 0.45F);
				motes(level, entity, ParticleTypes.END_ROD, 50, 0.12);
			}
			case GateSentry sentry -> {
				sound(level, entity, SoundEvents.COPPER_BREAK, 1.8F, 0.6F);
				motes(level, entity, ParticleTypes.CLOUD, 30, 0.08);
			}
			case RiftHerald herald -> {
				sound(level, entity, SoundEvents.SOUL_SAND_BREAK, 1.6F, 0.4F);
				motes(level, entity, ParticleTypes.LARGE_SMOKE, 36, 0.03);
				motes(level, entity, ParticleTypes.ASH, 120, 0.06);
			}
			case RiftChild child -> sound(level, entity, SoundEvents.PORTAL_TRAVEL, 0.35F, 1.7F);
			default -> {
			}
		}
	}

	private static void sound(final ServerLevel level, final LivingEntity entity, final SoundEvent sound, final float volume, final float pitch) {
		level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), sound, SoundSource.HOSTILE, volume, pitch);
	}

	/** What it lands on, thrown up round it. */
	private static void dust(final ServerLevel level, final LivingEntity entity, final int count) {
		BlockState ground = level.getBlockState(entity.getOnPos());
		if (!ground.isAir()) {
			double wide = entity.getBbWidth() * 0.5;
			level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), entity.getX(), entity.getY() + 0.1, entity.getZ(), count, wide, 0.05, wide, 0.15);
		}
	}

	private static void motes(final ServerLevel level, final LivingEntity entity, final ParticleOptions mote, final int count, final double speed) {
		level.sendParticles(mote, entity.getX(), entity.getY(0.35), entity.getZ(), count, entity.getBbWidth() * 0.4, entity.getBbHeight() * 0.25, entity.getBbWidth() * 0.4, speed);
	}
}
