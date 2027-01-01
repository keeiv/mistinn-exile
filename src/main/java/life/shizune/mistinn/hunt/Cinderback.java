package life.shizune.mistinn.hunt;

import java.util.List;
import life.shizune.mistinn.boss.MoveRunner;
import life.shizune.mistinn.registry.HuntItems;
import life.shizune.mistinn.registry.HuntSounds;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 燼脊獸: a great four-legged brute of the badlands and the salt embers, built low and heavy, with coal smouldering
 * under the plates down its spine. It bites what is close, sweeps its clubbed tail all round it, charges a quarry that
 * keeps its distance (and stands stunned a while if the charge ends against stone), and spews a cone of embers ahead.
 * Raging, it lets its back go: the vents blow and everything round it burns.
 * <p>
 * Its head breaks (and its spew reaches less far), its back plates break (and it can no longer let them go), and its
 * tail can be cut away (and its sweep reaches less far). Hammers ring on its head; blades bite its tail; shots and
 * edges glance off its plates. Fire does nothing to it.
 */
public class Cinderback extends GreatBeast {
	public static final int NONE = 0;
	public static final int BITE_WINDUP = 1;
	public static final int BITE = 2;
	public static final int SWEEP_WINDUP = 3;
	public static final int SWEEP = 4;
	public static final int CHARGE_WINDUP = 5;
	public static final int CHARGE = 6;
	public static final int SPEW_WINDUP = 7;
	public static final int SPEW = 8;
	public static final int ERUPT_WINDUP = 9;
	public static final int ERUPT = 10;
	public static final int STUNNED = 11;
	public static final int ROAR = 12;

	public static final float BITE_DAMAGE = 12.0F;
	public static final float SWEEP_DAMAGE = 12.0F;
	public static final double SWEEP_REACH = 6.0;
	public static final double SWEEP_REACH_CUT = 4.0;
	public static final float CHARGE_DAMAGE = 16.0F;
	public static final double CHARGE_SPEED = 0.85;
	public static final int CHARGE_TIME = 32;
	public static final double SPEW_REACH = 8.0;
	public static final double SPEW_REACH_BROKEN = 5.0;
	public static final float SPEW_DAMAGE = 3.0F;
	public static final double ERUPT_REACH = 5.0;
	public static final float ERUPT_DAMAGE = 10.0F;
	public static final int STUN = 70;
	/** How long it rears and bellows on first seeing a quarry, and how far the bellow stuns. */
	public static final int ROAR_TIME = 30;
	public static final double ROAR_REACH = 14.0;

	private static final DustParticleOptions EMBER = new DustParticleOptions(0xFF6A1A, 1.4F);
	private static final List<BeastPart> PARTS = List.of(
		new BeastPart("head", new Vec3(-0.75, 0.75, 1.59), new Vec3(0.75, 2.06, 3.09), 75.0F, List.of(
			new BeastPart.Drop(HuntItems.CINDER_SCALE, 2, 1.0F), new BeastPart.Drop(HuntItems.CINDER_HEART, 1, 0.5F))),
		new BeastPart("back", new Vec3(-0.75, 1.97, -0.94), new Vec3(0.75, 2.72, 1.03), 95.0F, List.of(
			new BeastPart.Drop(HuntItems.CINDER_HEART, 1, 1.0F), new BeastPart.Drop(HuntItems.CINDER_GEM, 1, 0.10F))),
		new BeastPart("tail", new Vec3(-0.56, 1.03, -4.41), new Vec3(0.56, 1.97, -1.88), 85.0F, List.of(
			new BeastPart.Drop(HuntItems.CINDER_SCALE, 3, 1.0F), new BeastPart.Drop(HuntItems.CINDER_GEM, 1, 0.08F))),
		new BeastPart("body", new Vec3(-1.31, 0.0, -1.88), new Vec3(1.31, 2.25, 1.5), Float.MAX_VALUE, List.of()));
	private static final List<HuntRewards.Reward> REWARDS = List.of(
		new HuntRewards.Reward(HuntItems.CINDER_SCALE, 2, 40),
		new HuntRewards.Reward(HuntItems.CINDER_SCALE, 3, 15),
		new HuntRewards.Reward(HuntItems.CINDER_HEART, 1, 22),
		new HuntRewards.Reward(Items.GOLD_INGOT, 6, 10),
		new HuntRewards.Reward(Items.COAL_BLOCK, 4, 8),
		new HuntRewards.Reward(HuntItems.CINDER_GEM, 1, 3),
		new HuntRewards.Reward(Items.NETHERITE_SCRAP, 1, 2));

	private Vec3 rush = Vec3.ZERO;
	private final BeastWay way = new BeastWay();
	private final Headway headway = new Headway(this);
	private boolean roared;

	public Cinderback(final EntityType<? extends Cinderback> type, final Level level) {
		super(type, level);
		this.xpReward = 150;
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Monster.createMonsterAttributes()
			.add(Attributes.MAX_HEALTH, 420.0)
			.add(Attributes.ARMOR, 12.0)
			.add(Attributes.ATTACK_DAMAGE, 12.0)
			.add(Attributes.MOVEMENT_SPEED, 0.24)
			.add(Attributes.FOLLOW_RANGE, 48.0)
			.add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
			.add(Attributes.STEP_HEIGHT, 1.6);
	}

	@Override
	public float tremor(final int move) {
		return switch (move) {
			case ERUPT -> 1.0F;
			case STUNNED -> 0.7F;
			case ROAR -> 0.5F;
			default -> 0.0F;
		};
	}

	@Override
	protected List<BeastPart> parts() {
		return PARTS;
	}

	@Override
	protected double length() {
		return 7.4;
	}

	@Override
	protected List<HuntRewards.Reward> rewards() {
		return REWARDS;
	}

	@Override
	protected float resist(final DamageSource source, final @Nullable BeastPart part) {
		if (source.is(DamageTypeTags.IS_EXPLOSION)) {
			return 0.5F;
		}
		boolean plates = part != null && part.id().equals("back");
		if (source.is(DamageTypeTags.IS_PROJECTILE)) {
			return plates ? 0.4F : 0.7F;
		}
		ItemStack weapon = source.getWeaponItem();
		WeaponStyle style = weapon == null ? null : WeaponStyle.of(weapon);
		if (part != null && part.id().equals("head") && style == WeaponStyle.SMASH) {
			return 1.25F;
		}
		if (part != null && part.id().equals("tail") && (style == WeaponStyle.SLASH || style == WeaponStyle.CLEAVE || style == WeaponStyle.REAP || style == WeaponStyle.DRAW)) {
			return 1.2F;
		}
		return plates && style != WeaponStyle.SMASH ? 0.7F : 1.0F;
	}

	@Override
	protected void broke(final ServerLevel level, final BeastPart part) {
		if (part.id().equals("tail")) {
			this.playSound(SoundEvents.SLIME_SQUISH, 2.0F, 0.4F);
		}
	}

	// ── The fight ──────────────────────────────────────────────────

	@Override
	protected void updateWalkAnimation(final float distance) {
		super.updateWalkAnimation(Headway.stride(this, distance));
	}

	@Override
	protected void fight(final ServerLevel level, final @Nullable LivingEntity target) {
		int move = this.move();
		if (move == Headway.CLIMB) {
			this.headway.climb(level);
			return;
		}
		if (move != NONE) {
			this.runMove(level, move, target);
			return;
		}
		if (target == null) {
			this.roared = false;
			Stroll.now(this, 20);
			return;
		}
		if (!this.roared && !this.mind().introduced()) {
			this.roared = true;
			this.begin(ROAR, ROAR_TIME);
			this.playSound(HuntSounds.CINDERBACK_ROAR, 4.0F, 0.8F);
			return;
		}
		double d = this.distanceTo(target) - this.getBbWidth() * 0.5;
		this.getLookControl().setLookAt(target, 20.0F, 20.0F);
		boolean getting = this.headway.above(target) || d > 3.0 && this.headway.goingRound();
		if (getting || --this.gap > 0 && !this.mind().cuts(target, 3.0)) {
			if (getting || d > 3.0) {
				this.headway.toward(level, target, () -> this.way.toward(this, target.position(), 1.0));
			} else {
				this.getNavigation().stop();
				this.face(target, 8.0F);
			}
			return;
		}
		this.getNavigation().stop();
		float roll = this.random.nextFloat();
		if (d < 4.0) {
			if (this.angry() && !this.broken("back") && roll < 0.3F) {
				this.begin(ERUPT_WINDUP, this.windup(26));
			} else if (roll < 0.65F) {
				this.begin(BITE_WINDUP, this.windup(14));
			} else {
				this.begin(SWEEP_WINDUP, this.windup(18));
			}
		} else if (d < 10.0 && roll < 0.55F) {
			this.begin(SPEW_WINDUP, this.windup(20));
		} else {
			this.begin(CHARGE_WINDUP, this.windup(22));
		}
	}

	private void runMove(final ServerLevel level, final int move, final @Nullable LivingEntity target) {
		this.moveTimer--;
		switch (move) {
			case ROAR -> {
				if (this.moveTimer == ROAR_TIME - 6) {
					for (Player hunter : level.getEntitiesOfClass(Player.class, this.getBoundingBox().inflate(ROAR_REACH))) {
						hunter.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 30, 3));
					}
				}
				if (this.moveTimer <= 0) {
					this.end(10);
				}
			}
			case BITE_WINDUP, SWEEP_WINDUP, SPEW_WINDUP, ERUPT_WINDUP, CHARGE_WINDUP -> {
				if (target != null) {
					this.face(target, move == CHARGE_WINDUP ? 10.0F : 5.0F);
				}
				if (move == ERUPT_WINDUP || move == SPEW_WINDUP) {
					Vec3 at = move == ERUPT_WINDUP ? this.ahead(0.0, 2.6) : this.ahead(2.9, 1.5);
					level.sendParticles(ParticleTypes.LARGE_SMOKE, at.x, at.y, at.z, 3, 0.5, 0.2, 0.5, 0.01);
					level.sendParticles(EMBER, at.x, at.y, at.z, 4, 0.5, 0.2, 0.5, 0.0);
				}
				if (this.moveTimer <= 0) {
					this.release(level, move);
				}
			}
			case BITE -> {
				if (this.moveTimer == 3) {
					this.strike(level, this.ahead(3.3, 1.2), 1.8 * this.size(), BITE_DAMAGE, 1.0);
					this.playSound(SoundEvents.RAVAGER_ATTACK, 2.0F, 0.6F);
				}
				if (this.moveTimer <= 0) {
					this.end(30);
				}
			}
			case SWEEP -> {
				float turn = 360.0F / 10.0F;
				this.setYRot(this.getYRot() + turn);
				this.yBodyRot = this.getYRot();
				if (this.moveTimer == 5) {
					double reach = (this.broken("tail") ? SWEEP_REACH_CUT : SWEEP_REACH) * this.size();
					this.strike(level, this.position().add(0.0, 1.0, 0.0), reach, SWEEP_DAMAGE, 1.8);
					this.playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 3.0F, 0.4F);
				}
				if (this.moveTimer <= 0) {
					this.end(40);
				}
			}
			case CHARGE -> this.charge(level);
			case SPEW -> this.spew(level);
			case ERUPT -> {
				if (this.moveTimer <= 0) {
					this.end(50);
				}
			}
			case STUNNED -> {
				if (this.tickCount % 6 == 0) {
					level.sendParticles(ParticleTypes.CRIT, this.getX(), this.getY() + this.getBbHeight() + 0.4, this.getZ(), 4, 0.6, 0.1, 0.6, 0.0);
				}
				if (this.moveTimer <= 0) {
					this.end(20);
				}
			}
			default -> this.end(20);
		}
	}

	/** A windup ends: the move it wound up for begins. */
	private void release(final ServerLevel level, final int windup) {
		switch (windup) {
			case BITE_WINDUP -> this.begin(BITE, 8);
			case SWEEP_WINDUP -> this.begin(SWEEP, 10);
			case SPEW_WINDUP -> {
				this.begin(SPEW, 30);
				this.playSound(HuntSounds.CINDERBACK_SPEW, 3.0F, 0.8F);
			}
			case CHARGE_WINDUP -> {
				this.begin(CHARGE, CHARGE_TIME);
				float yaw = this.getYRot() * Mth.DEG_TO_RAD;
				this.rush = new Vec3(-Mth.sin(yaw), 0.0, Mth.cos(yaw)).scale(CHARGE_SPEED);
				this.playSound(SoundEvents.RAVAGER_ROAR, 3.0F, 0.7F);
			}
			case ERUPT_WINDUP -> {
				this.begin(ERUPT, 16);
				double reach = ERUPT_REACH * this.size();
				this.strike(level, this.position().add(0.0, 1.0, 0.0), reach, ERUPT_DAMAGE, 1.4);
				for (LivingEntity burnt : level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(reach),
					e -> e != this && !(e instanceof GreatBeast) && !(e instanceof Player player && !MoveRunner.reaches(player)))) {
					// only those the blast has just hurt, not one who rolled through it or stood clear
					DamageSource last = burnt.getLastDamageSource();
					if (burnt.hurtTime > 0 && burnt.hurtTime == burnt.hurtDuration && last != null && last.getEntity() == this) {
						HideLining.burn(burnt, 5.0F);
					}
				}
				level.sendParticles(ParticleTypes.LAVA, this.getX(), this.getY() + 2.6, this.getZ(), 40, 1.2, 0.4, 1.2, 0.0);
				level.sendParticles(ParticleTypes.FLAME, this.getX(), this.getY() + 1.0, this.getZ(), 120, reach * 0.5, 0.4, reach * 0.5, 0.05);
				level.sendParticles(ParticleTypes.EXPLOSION, this.getX(), this.getY() + 1.5, this.getZ(), 4, 1.5, 0.5, 1.5, 0.0);
				level.playSound(null, this.getX(), this.getY(), this.getZ(), HuntSounds.CINDERBACK_ERUPT, SoundSource.HOSTILE, 4.0F, 0.8F);
			}
			default -> this.end(20);
		}
	}

	private void charge(final ServerLevel level) {
		this.setDeltaMovement(this.rush.x, this.getDeltaMovement().y, this.rush.z);
		for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(0.6),
			e -> e != this && e.isAlive() && !(e instanceof GreatBeast) && !this.struck.contains(e.getUUID()))) {
			this.struck.add(victim.getUUID());
			if (this.hit(level, victim, CHARGE_DAMAGE)) {
				victim.push(this.rush.x * 2.4, 0.6, this.rush.z * 2.4);
				victim.syncVelocity = true;
			}
		}
		if (this.tickCount % 4 == 0) {
			this.playSound(HuntSounds.CINDERBACK_STEP, 2.0F, 0.8F);
			BlockState under = level.getBlockState(this.blockPosition().below());
			level.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, under), this.getX(), this.getY() + 0.2,
				this.getZ(), 10, 1.0, 0.1, 1.0, 0.1);
		}
		if (this.horizontalCollision && this.moveTimer < CHARGE_TIME - 4) {
			// into a wall: it staggers, dazed, open to blows
			this.setDeltaMovement(Vec3.ZERO);
			this.begin(STUNNED, STUN);
			this.playSound(SoundEvents.ANVIL_LAND, 2.5F, 0.4F);
			BlockPos at = BlockPos.containing(this.ahead(2.0, 1.0));
			level.sendParticles(ParticleTypes.EXPLOSION, at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5, 2, 0.5, 0.5, 0.5, 0.0);
			return;
		}
		if (this.moveTimer <= 0) {
			this.setDeltaMovement(Vec3.ZERO);
			this.end(40);
		}
	}

	private void spew(final ServerLevel level) {
		double reach = (this.broken("head") ? SPEW_REACH_BROKEN : SPEW_REACH) * this.size();
		Vec3 mouth = this.ahead(3.0, 1.3);
		float yaw = this.getYRot() * Mth.DEG_TO_RAD;
		Vec3 forward = new Vec3(-Mth.sin(yaw), -0.08, Mth.cos(yaw));
		for (int i = 0; i < 6; i++) {
			double along = this.random.nextDouble() * reach;
			Vec3 p = mouth.add(forward.scale(along)).add(this.random.nextGaussian() * along * 0.25, this.random.nextGaussian() * 0.3,
				this.random.nextGaussian() * along * 0.25);
			level.sendParticles(ParticleTypes.FLAME, p.x, p.y, p.z, 1, 0.0, 0.0, 0.0, 0.0);
			level.sendParticles(EMBER, p.x, p.y, p.z, 1, 0.1, 0.1, 0.1, 0.0);
		}
		if (this.moveTimer % 3 == 0) {
			for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(reach),
				e -> e != this && e.isAlive() && !(e instanceof GreatBeast))) {
				Vec3 to = victim.position().add(0.0, victim.getBbHeight() * 0.5, 0.0).subtract(mouth);
				double dist = to.length();
				if (dist <= reach && dist > 0.01 && to.normalize().dot(forward.normalize()) > 0.82) {
					if (this.hit(level, victim, SPEW_DAMAGE)) {
						HideLining.burn(victim, 4.0F);
					}
				}
			}
		}
		if (this.moveTimer <= 0) {
			this.end(45);
		}
	}

	@Override
	public boolean fireImmune() {
		return true;
	}

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return HuntSounds.CINDERBACK_AMBIENT;
	}

	@Override
	protected SoundEvent getHurtSound(final DamageSource source) {
		return HuntSounds.CINDERBACK_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return HuntSounds.CINDERBACK_DEATH;
	}

	@Override
	protected void playStepSound(final BlockPos pos, final BlockState state) {
		this.playSound(HuntSounds.CINDERBACK_STEP, 1.2F, 0.8F);
	}

	@Override
	public void aiStep() {
		super.aiStep();
		// the vents smoulder, and glow brighter in a rage
		if (this.level().isClientSide() && !this.broken("back") && this.random.nextInt(this.angry() ? 2 : 6) == 0) {
			Vec3 at = this.ahead(this.random.nextDouble() * 1.6 - 0.8, 2.6);
			this.level().addParticle(this.angry() ? ParticleTypes.FLAME : ParticleTypes.SMOKE, at.x, at.y, at.z, 0.0, 0.04, 0.0);
		}
	}
}
