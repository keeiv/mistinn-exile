package life.shizune.mistinn.home;

import life.shizune.mistinn.registry.HomeEntities;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;

/**
 * 練習樁: straw and sacking on a stake, to hit. It takes any blow and is none the worse for it; what the blow was worth is told to
 * whoever struck it ({@link PracticeRounds}). It is alive only as far as a weapon is concerned: nothing hunts it, it gives nothing,
 * and it goes nowhere. Whoever crouches and reaches for it with an empty hand takes it up again.
 */
public class PracticePost extends LivingEntity {
	/** How long it rocks after a blow, in ticks. */
	public static final int ROCKS = 24;
	/** A blow of this much rocks it as far as it goes. */
	private static final float HARDEST = 20.0F;
	/** Counts the blows, so that two alike are still two; which way the last came from, in degrees; and how far it rocks it, 0 to 1. */
	private static final EntityDataAccessor<Integer> BLOWS = SynchedEntityData.defineId(PracticePost.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Float> FROM = SynchedEntityData.defineId(PracticePost.class, EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Float> FORCE = SynchedEntityData.defineId(PracticePost.class, EntityDataSerializers.FLOAT);

	/** On the client: when the last blow was seen. */
	private int struckAt = -ROCKS;

	public PracticePost(final EntityType<? extends PracticePost> type, final Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return LivingEntity.createLivingAttributes().add(Attributes.KNOCKBACK_RESISTANCE, 1.0).add(Attributes.STEP_HEIGHT, 0.0);
	}

	@Override
	protected void defineSynchedData(final SynchedEntityData.Builder entityData) {
		super.defineSynchedData(entityData);
		entityData.define(BLOWS, 0);
		entityData.define(FROM, 0.0F);
		entityData.define(FORCE, 0.0F);
	}

	@Override
	public void onSyncedDataUpdated(final EntityDataAccessor<?> accessor) {
		super.onSyncedDataUpdated(accessor);
		if (BLOWS.equals(accessor)) {
			this.struckAt = this.tickCount;
		}
	}

	@Override
	public boolean hurtServer(final ServerLevel level, final DamageSource source, final float damage) {
		if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
			this.discard();
			return true;
		}
		return super.hurtServer(level, source, damage);
	}

	/** Weighed as any body's would be, and then only told: no health is lost. */
	@Override
	protected void actuallyHurt(final ServerLevel level, final DamageSource source, final float damage) {
		float dealt = this.getDamageAfterMagicAbsorb(source, this.getDamageAfterArmorAbsorb(source, damage));
		if (dealt <= 0.0F || this.isInvulnerableTo(level, source)) {
			return;
		}
		Vec3 at = source.getSourcePosition();
		if (at != null) {
			this.entityData.set(FROM, (float) (Mth.atan2(at.z - this.getZ(), at.x - this.getX()) * Mth.RAD_TO_DEG));
			this.entityData.set(FORCE, 0.25F + 0.75F * Math.min(1.0F, dealt / HARDEST));
			this.entityData.set(BLOWS, this.entityData.get(BLOWS) + 1);
		}
		PracticeRounds.struck(this, source, dealt);
		this.gameEvent(GameEvent.ENTITY_DAMAGE);
	}

	/** How far it leans at this moment, -1 to 1: over with the blow, back past upright, and still again. */
	public float lean(final float partialTicks) {
		float since = this.tickCount - this.struckAt + partialTicks;
		if (since < 0.0F || since >= ROCKS) {
			return 0.0F;
		}
		float dies = 1.0F - since / ROCKS;
		return Mth.sin(Math.min(since, 1.5F) / 1.5F * Mth.HALF_PI) * Mth.cos(Math.max(0.0F, since - 1.5F) * 0.62F) * dies * dies * this.entityData.get(FORCE);
	}

	/** Which way the last blow came from, in degrees. */
	public float from() {
		return this.entityData.get(FROM);
	}

	@Override
	public InteractionResult interact(final Player player, final InteractionHand hand, final Vec3 location) {
		if (!player.isShiftKeyDown() || !player.getItemInHand(hand).isEmpty() || player.isSpectator()) {
			return super.interact(player, hand, location);
		}
		if (this.level() instanceof ServerLevel level) {
			ItemStack post = this.getPickResult();
			if (this.hasCustomName()) {
				post.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, this.getCustomName());
			}
			player.setItemInHand(hand, post);
			level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ARMOR_STAND_BREAK, this.getSoundSource(), 0.7F, 1.1F);
			this.discard();
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public ItemStack getPickResult() {
		return new ItemStack(HomeEntities.PRACTICE_POST_ITEM);
	}

	/** It is staked down: what would throw or drag a body does not move it, though it falls when the ground goes. */
	@Override
	public void setDeltaMovement(final Vec3 movement) {
		super.setDeltaMovement(new Vec3(0.0, Math.min(movement.y, 0.0), 0.0));
	}

	@Override
	public boolean causeFallDamage(final double distance, final float modifier, final DamageSource source) {
		return false;
	}

	@Override
	public boolean isPushable() {
		return false;
	}

	@Override
	protected void doPush(final Entity entity) {
	}

	@Override
	public boolean attackable() {
		return false;
	}

	@Override
	public boolean canBeSeenAsEnemy() {
		return false;
	}

	@Override
	public boolean canBreatheUnderwater() {
		return true;
	}

	@Override
	public HumanoidArm getMainArm() {
		return HumanoidArm.RIGHT;
	}

	@Override
	protected SoundEvent getHurtSound(final DamageSource source) {
		return SoundEvents.ARMOR_STAND_HIT;
	}
}
