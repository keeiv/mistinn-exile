package life.shizune.mistinn.wild;

import life.shizune.mistinn.registry.MistinnBlocks;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/**
 * 沼蛭, the mire leech: a fat leech as long as a forearm that lies sunk in the fen's mire with only its ridged back
 * showing, like a fold of the mud. When a hunter wades into the mire near it, it ripples through the mud to them and
 * fastens on a leg: while it holds it draws a little blood every two seconds, and the hunter drags their feet. It lets go
 * when struck, when the hunter catches fire, when they have stood on dry ground a while (out of the mire it dries), or
 * when it has drunk its fill. It never leaves the mire after anyone: stepping out of it is the way to be rid of it.
 * Blood carries through the mire: a wader with a wound bleeding untied is felt from twice as far.
 */
public class MireLeech extends Monster {
	/** How far off, through the mire, it feels a hunter wading. */
	public static final double FEELS = 7.0;
	/** How far off it feels a wader who bleeds: the blood carries through the mire. */
	public static final double FEELS_BLOOD = 14.0;
	/** How near it must come to fasten on. */
	public static final double FASTENS = 1.3;
	/** How often it draws blood, and how much. */
	public static final int DRAWS = 40;
	public static final float DRAW = 1.0F;
	/** How long on dry ground before it dries and lets go, and the longest it holds on. */
	public static final int DRIES = 60;
	public static final int FILL = 600;
	/** How long, let go of, before it fastens on again. */
	private static final int SHAKEN = 80;
	/** How high up a hunter's shin it holds: on dry ground, and in the mire (where they stand ankle-deep). */
	private static final double CALF = 0.2;
	private static final double CALF_IN_MIRE = 0.45;
	/** How long a hunter may stand out of the mire before it gives them up. */
	private static final int GIVES_UP = 60;

	/** The entity id of the hunter it holds on to, or -1. */
	private static final EntityDataAccessor<Integer> DATA_HELD = SynchedEntityData.defineId(MireLeech.class, EntityDataSerializers.INT);
	/** Whether it lies sunk in the mire, still. */
	private static final EntityDataAccessor<Boolean> DATA_SUNK = SynchedEntityData.defineId(MireLeech.class, EntityDataSerializers.BOOLEAN);

	private int held;
	private int dry;
	private int shaken;
	private int away;
	private int still;

	public MireLeech(final EntityType<? extends MireLeech> type, final Level level) {
		super(type, level);
		this.xpReward = 2;
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Monster.createMonsterAttributes()
			.add(Attributes.MAX_HEALTH, 6.0)
			.add(Attributes.MOVEMENT_SPEED, 0.2)
			.add(Attributes.ATTACK_DAMAGE, 1.0)
			.add(Attributes.FOLLOW_RANGE, 12.0);
	}

	@Override
	protected void defineSynchedData(final SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(DATA_HELD, -1);
		builder.define(DATA_SUNK, true);
	}

	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(0, new FloatGoal(this));
	}

	/** The hunter it holds on to, if any. */
	public @Nullable Player holding() {
		int id = this.entityData.get(DATA_HELD);
		return id < 0 ? null : this.level().getEntity(id) instanceof Player player ? player : null;
	}

	/** Whether it lies sunk in the mire, only its back showing. */
	public boolean sunk() {
		return this.entityData.get(DATA_SUNK) && this.entityData.get(DATA_HELD) < 0;
	}

	@Override
	public void tick() {
		Player hunter = this.holding();
		if (hunter != null) {
			// on the front of the hunter's shin, a little to one side, where they see it looking down: above the mud's face
			// when they stand in the mire
			float angle = (hunter.yBodyRot + 35.0F) * Mth.DEG_TO_RAD;
			double up = hunter.level().getBlockState(hunter.blockPosition()).is(MistinnBlocks.FEN_MIRE) ? CALF_IN_MIRE : CALF;
			this.setPos(hunter.getX() - Mth.sin(angle) * 0.35, hunter.getY() + up, hunter.getZ() + Mth.cos(angle) * 0.35);
			this.setDeltaMovement(0.0, 0.0, 0.0);
			this.setYRot(hunter.yBodyRot + 90.0F);
			this.yBodyRot = this.getYRot();
		}
		this.noPhysics = hunter != null;
		this.setNoGravity(hunter != null);
		super.tick();
		if (this.level().isClientSide() && hunter == null && this.getDeltaMovement().horizontalDistanceSqr() > 1.0E-4 && this.random.nextInt(3) == 0) {
			// it ripples through the mud
			BlockState under = this.level().getBlockState(this.blockPosition());
			if (under.is(MistinnBlocks.FEN_MIRE)) {
				this.level().addParticle(new BlockParticleOption(ParticleTypes.BLOCK, under), this.getX(), this.getY() + 0.3, this.getZ(), 0.0, 0.05, 0.0);
			}
		}
	}

	@Override
	protected void customServerAiStep(final ServerLevel level) {
		super.customServerAiStep(level);
		if (this.shaken > 0) {
			this.shaken--;
		}
		Player hunter = this.holding();
		if (hunter != null) {
			this.hold(level, hunter);
			return;
		}
		if (this.entityData.get(DATA_HELD) >= 0) {
			// the hunter it held is gone from the world (respawned, gone through a portal, left)
			this.letGo(level);
		}
		Player target = this.getTarget() instanceof Player player ? player : null;
		if (target != null) {
			this.away = wading(target) ? 0 : this.away + 1;
			if (!target.isAlive() || this.away > GIVES_UP || this.distanceTo(target) > FEELS_BLOOD + 4.0 || !hunts(target)) {
				this.setTarget(null);
				this.getNavigation().stop();
			} else {
				if (this.tickCount % 10 == 0) {
					this.getNavigation().moveTo(target, 1.4);
				}
				if (this.shaken <= 0 && wading(target) && this.distanceTo(target) < FASTENS) {
					this.fasten(level, target);
				}
			}
		} else if (this.tickCount % 10 == 0 && this.shaken <= 0) {
			Player near = level.getNearestPlayer(this.getX(), this.getY(), this.getZ(), FEELS_BLOOD, p -> p instanceof Player player && hunts(player) && wading(player)
				&& this.distanceTo(player) <= (life.shizune.mistinn.body.WoundService.bleeding(player) ? FEELS_BLOOD : FEELS));
			if (near != null) {
				this.setTarget(near);
				this.away = 0;
			}
		}
		// still on the mire with nothing to go after, it sinks in
		boolean moving = this.getDeltaMovement().horizontalDistanceSqr() > 1.0E-4 || this.getTarget() != null;
		this.still = moving ? 0 : this.still + 1;
		this.entityData.set(DATA_SUNK, this.still > 40);
	}

	private static boolean hunts(final Player player) {
		return !player.isSpectator() && !player.isCreative() && !life.shizune.mistinn.team.DownService.isDown(player);
	}

	/** Whether a hunter stands in the mire. */
	private static boolean wading(final Player player) {
		BlockPos feet = player.blockPosition();
		return player.level().getBlockState(feet).is(MistinnBlocks.FEN_MIRE)
			|| player.level().getBlockState(feet.below()).is(MistinnBlocks.FEN_MIRE) && player.getY() - feet.getY() < 0.2;
	}

	/** It fastens on a hunter's leg. */
	private void fasten(final ServerLevel level, final Player hunter) {
		this.entityData.set(DATA_HELD, hunter.getId());
		this.held = 0;
		this.dry = 0;
		this.getNavigation().stop();
		level.playSound(null, hunter.getX(), hunter.getY(), hunter.getZ(), SoundEvents.SLIME_SQUISH_SMALL, this.getSoundSource(), 1.0F, 0.6F);
		if (hunter instanceof ServerPlayer player) {
			player.sendOverlayMessage(Component.translatable("message.mistinn.mire_leech.fastens").withStyle(ChatFormatting.RED));
		}
	}

	/** On a hunter's leg: it draws blood now and then, and lets go when struck off, burnt, dried out or full. */
	private void hold(final ServerLevel level, final Player hunter) {
		this.held++;
		this.dry = wading(hunter) || hunter.isInWater() ? 0 : this.dry + 1;
		if (!hunter.isAlive() || !hunts(hunter) || hunter.isOnFire() || this.dry >= DRIES || this.held >= FILL) {
			this.letGo(level);
			return;
		}
		hunter.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 30, 0, false, false, true));
		if (this.held % DRAWS == 0) {
			if (hunter.hurtServer(level, this.damageSources().mobAttack(this), DRAW)) {
				this.heal(DRAW);
				level.playSound(null, hunter.getX(), hunter.getY(), hunter.getZ(), SoundEvents.HONEY_DRINK.value(), this.getSoundSource(), 0.4F, 0.5F);
			}
		}
	}

	/** It drops off the hunter's leg, and is a while before it fastens on again. */
	public void letGo(final ServerLevel level) {
		Player hunter = this.holding();
		this.entityData.set(DATA_HELD, -1);
		this.shaken = SHAKEN;
		this.setTarget(null);
		if (hunter != null) {
			this.setPos(hunter.getX() + (this.random.nextDouble() - 0.5), hunter.getY() + 0.2, hunter.getZ() + (this.random.nextDouble() - 0.5));
			level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.SLIME_SQUISH_SMALL, this.getSoundSource(), 0.8F, 0.9F);
		}
	}

	@Override
	public boolean hurtServer(final ServerLevel level, final DamageSource source, final float amount) {
		boolean hurt = super.hurtServer(level, source, amount);
		if (hurt && this.holding() != null) {
			this.letGo(level);
		}
		return hurt;
	}

	@Override
	public boolean isPushable() {
		return this.holding() == null && super.isPushable();
	}

	@Override
	protected void doPush(final Entity entity) {
		if (this.holding() == null) {
			super.doPush(entity);
		}
	}

	@Override
	public boolean causeFallDamage(final double fallDistance, final float multiplier, final DamageSource source) {
		return false;
	}

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return null;
	}

	@Override
	protected SoundEvent getHurtSound(final DamageSource source) {
		return SoundEvents.SLIME_HURT_SMALL;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return SoundEvents.SLIME_DEATH_SMALL;
	}

	@Override
	public float getVoicePitch() {
		return 0.6F + this.random.nextFloat() * 0.2F;
	}

	@Override
	protected void addAdditionalSaveData(final ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putInt("Still", this.still);
	}

	@Override
	protected void readAdditionalSaveData(final ValueInput input) {
		super.readAdditionalSaveData(input);
		this.still = input.getIntOr("Still", 0);
	}

	/** It comes of itself only on the mire, and not in peace. */
	public static boolean checkSpawnRules(final EntityType<MireLeech> type, final ServerLevelAccessor level, final EntitySpawnReason reason, final BlockPos pos,
		final RandomSource random) {
		return level.getDifficulty() != Difficulty.PEACEFUL
			&& (level.getBlockState(pos).is(MistinnBlocks.FEN_MIRE) || level.getBlockState(pos.below()).is(MistinnBlocks.FEN_MIRE));
	}
}
