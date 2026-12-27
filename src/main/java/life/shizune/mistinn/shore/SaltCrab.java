package life.shizune.mistinn.shore;

import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.bestiary.BestiaryService;
import life.shizune.mistinn.food.StationFood;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.registry.MistinnSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Prediction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 鹽蟹: a small crab of the beaches, with salt grown on its back. It goes sideways, runs from whoever walks up on it and digs
 * itself into the sand until they have gone, with only its eyes out. A hunter who creeps up crouched can pick one up with a bare
 * hand, from any side but the front, where the claws are; one that has dug itself in comes up with a shovel.
 */
public class SaltCrab extends PathfinderMob {
	/** What it can dig itself into. */
	public static final TagKey<Block> DIGS = TagKey.create(Registries.BLOCK, Mistinn.id("crabs_dig"));
	/** How near a hunter comes before it runs: running, walking and crouched; and how near anything hostile does. */
	public static final double RUN_REACH = 9.0;
	public static final double WALK_REACH = 5.5;
	public static final double CREEP_REACH = 0.9;
	public static final double FOE_REACH = 5.0;
	/** How long it runs before it digs, how long it stays down at the least, and how near nobody may be when it comes up. */
	private static final int RUNS = 26;
	private static final int STAYS = 160;
	private static final double CLEAR = 7.0;
	/** What a pinch costs a hand, and how far round to the side of its front the claws reach (the cosine). */
	private static final float PINCH = 1.0F;
	private static final double CLAWS = 0.35;

	private static final EntityDataAccessor<Boolean> BURIED = SynchedEntityData.defineId(SaltCrab.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDimensions DUG_IN = EntityDimensions.fixed(0.5F, 0.12F).withEyeHeight(0.1F);

	/** How long it has been running from something; nought for one that is easy. */
	private int running;
	private int down;
	private Vec3 from = Vec3.ZERO;

	public SaltCrab(final EntityType<? extends SaltCrab> type, final Level level) {
		super(type, level);
		this.xpReward = 1;
	}

	public static AttributeSupplier.Builder createAttributes() {
		return PathfinderMob.createMobAttributes()
			.add(Attributes.MAX_HEALTH, 4.0)
			.add(Attributes.MOVEMENT_SPEED, 0.2)
			.add(Attributes.ARMOR, 4.0)
			.add(Attributes.FOLLOW_RANGE, RUN_REACH);
	}

	@Override
	protected void defineSynchedData(final SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(BURIED, false);
	}

	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.7, 0.0F) {
			@Override
			public boolean canUse() {
				return SaltCrab.this.easy() && super.canUse();
			}

			@Override
			public boolean canContinueToUse() {
				return SaltCrab.this.easy() && super.canContinueToUse();
			}
		});
		this.goalSelector.addGoal(7, new RandomLookAroundGoal(this) {
			@Override
			public boolean canUse() {
				return SaltCrab.this.easy() && super.canUse();
			}
		});
	}

	public boolean buried() {
		return this.entityData.get(BURIED);
	}

	/** Whether it is about its own business: neither running nor dug in. */
	private boolean easy() {
		return this.running == 0 && !this.buried();
	}

	/** How far off it minds this hunter, as they move now; 0 for one it does not. */
	public static double reach(final Player hunter) {
		if (hunter.isSpectator() || hunter.isCreative()) {
			return 0.0;
		}
		return hunter.isCrouching() ? CREEP_REACH : hunter.isSprinting() ? RUN_REACH : WALK_REACH;
	}

	@Override
	protected void customServerAiStep(final ServerLevel level) {
		super.customServerAiStep(level);
		if (this.buried()) {
			this.lie(level);
			return;
		}
		if (this.running > 0) {
			this.run(level);
			return;
		}
		if ((this.tickCount + this.getId()) % 4 == 0) {
			Vec3 near = this.near(level);
			if (near != null) {
				this.scare(near);
			}
		}
	}

	/** Where whoever is too near it stands, or null. */
	private @Nullable Vec3 near(final ServerLevel level) {
		for (Player hunter : level.players()) {
			double reach = reach(hunter);
			if (reach > 0.0 && hunter.distanceToSqr(this) < reach * reach) {
				return hunter.position();
			}
		}
		for (LivingEntity foe : level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(FOE_REACH), e -> e instanceof Enemy && e.isAlive())) {
			return foe.position();
		}
		return null;
	}

	/** It runs from here, and digs itself in a moment later. */
	public void scare(final Vec3 where) {
		this.from = where;
		if (this.easy()) {
			this.running = 1;
			this.getNavigation().stop();
		}
	}

	private void run(final ServerLevel level) {
		this.running++;
		if (this.running % 10 == 2) {
			this.playSound(MistinnSounds.SALT_CRAB_SCUTTLE, 0.7F, 0.95F + this.random.nextFloat() * 0.1F);
		}
		if (this.running >= RUNS && this.onGround() && this.dig(level)) {
			return;
		}
		if (this.getNavigation().isDone()) {
			Vec3 away = DefaultRandomPos.getPosAway(this, 9, 3, this.from);
			if (away == null || !this.getNavigation().moveTo(away.x, away.y, away.z, 2.1)) {
				// nowhere to run: down at once
				if (this.onGround()) {
					this.dig(level);
				}
			}
		}
		if (this.running > RUNS * 4) {
			this.running = 0;
		}
	}

	/** Digs itself in where it stands, if the ground lets it; whether it did. */
	public boolean dig(final ServerLevel level) {
		BlockState ground = level.getBlockState(this.getOnPos());
		if (!ground.is(DIGS) || this.isInWater()) {
			return false;
		}
		this.running = 0;
		this.down = STAYS + this.random.nextInt(STAYS);
		this.getNavigation().stop();
		this.setDeltaMovement(Vec3.ZERO);
		this.entityData.set(BURIED, true);
		this.throwUp(level, ground);
		return true;
	}

	private void throwUp(final ServerLevel level, final BlockState ground) {
		this.playSound(MistinnSounds.SALT_CRAB_DIG, 0.8F, 0.95F + this.random.nextFloat() * 0.1F);
		level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), this.getX(), this.getY() + 0.1, this.getZ(), 14, 0.2, 0.05, 0.2, 0.05);
	}

	private void lie(final ServerLevel level) {
		this.setDeltaMovement(0.0, this.getDeltaMovement().y, 0.0);
		boolean loose = !level.getBlockState(this.getOnPos()).is(DIGS);
		if (--this.down > 0 && !loose) {
			return;
		}
		if (loose || !level.hasNearbyAlivePlayer(this.getX(), this.getY(), this.getZ(), CLEAR) && this.near(level) == null) {
			this.entityData.set(BURIED, false);
			this.throwUp(level, level.getBlockState(this.getOnPos()));
		} else {
			this.down = 20;
		}
	}

	/** A loud noise sends every crab that hears it into the sand. */
	public static void hear(final ServerLevel level, final Vec3 at, final double radius) {
		for (SaltCrab crab : level.getEntitiesOfClass(SaltCrab.class, AABB.ofSize(at, radius * 2.0, radius * 2.0, radius * 2.0), c -> c.isAlive() && c.position().closerThan(at, radius))) {
			if (!crab.buried() && !(crab.onGround() && crab.dig(level))) {
				crab.scare(at);
			}
		}
	}

	@Override
	protected InteractionResult mobInteract(final Player player, final InteractionHand hand) {
		ItemStack held = player.getItemInHand(hand);
		boolean shovel = held.is(ItemTags.SHOVELS);
		if (!this.isAlive() || (this.buried() ? !shovel : !held.isEmpty() || hand != InteractionHand.MAIN_HAND)) {
			return super.mobInteract(player, hand);
		}
		if (!(this.level() instanceof ServerLevel level)) {
			return InteractionResult.SUCCESS;
		}
		if (this.buried()) {
			this.throwUp(level, level.getBlockState(this.getOnPos()));
			held.hurtAndBreak(1, player, hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
		} else if (this.facing(player.position())) {
			this.playSound(MistinnSounds.SALT_CRAB_SNAP, 1.0F, 0.95F + this.random.nextFloat() * 0.1F);
			player.hurtServer(level, this.damageSources().mobAttack(this), PINCH);
			this.scare(player.position());
			return InteractionResult.SUCCESS_SERVER;
		}
		if (player instanceof ServerPlayer hunter) {
			BestiaryService.met(hunter, this);
		}
		ItemStack caught = new ItemStack(caught());
		player.playSound(MistinnSounds.SALT_CRAB_SCUTTLE, 0.8F, 1.1F);
		this.playSound(MistinnSounds.SALT_CRAB_SCUTTLE, 0.8F, 1.1F);
		this.discard();
		player.getInventory().placeItemBackInInventory(caught, Prediction.SERVER_ONLY);
		return InteractionResult.SUCCESS_SERVER;
	}

	/** What it is once somebody has it. */
	static Item caught() {
		return MistinnItems.FOODS.get(StationFood.SALT_CRAB);
	}

	/** Whether its claws are towards a place: the front of it, as it stands. */
	public boolean facing(final Vec3 place) {
		Vec3 to = place.subtract(this.position()).multiply(1.0, 0.0, 1.0).normalize();
		return Vec3.directionFromRotation(0.0F, this.yBodyRot).dot(to) > CLAWS;
	}

	@Override
	public boolean hurtServer(final ServerLevel level, final DamageSource source, final float amount) {
		boolean hurt = super.hurtServer(level, source, amount);
		if (hurt && this.isAlive()) {
			if (this.buried()) {
				this.entityData.set(BURIED, false);
				this.throwUp(level, level.getBlockState(this.getOnPos()));
			}
			this.scare(source.getSourcePosition() == null ? this.position() : source.getSourcePosition());
		}
		return hurt;
	}

	@Override
	public void onSyncedDataUpdated(final EntityDataAccessor<?> key) {
		super.onSyncedDataUpdated(key);
		if (BURIED.equals(key)) {
			this.refreshDimensions();
		}
	}

	@Override
	protected EntityDimensions getDefaultDimensions(final Pose pose) {
		return this.buried() ? DUG_IN : super.getDefaultDimensions(pose);
	}

	@Override
	public boolean isPushable() {
		return !this.buried() && super.isPushable();
	}

	@Override
	public boolean removeWhenFarAway(final double distance) {
		return distance > 64.0 * 64.0;
	}

	@Override
	protected void playStepSound(final BlockPos pos, final BlockState state) {
		// too light to be heard walking
	}

	@Override
	protected SoundEvent getHurtSound(final DamageSource source) {
		return MistinnSounds.SALT_CRAB_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return MistinnSounds.SALT_CRAB_HURT;
	}
}
