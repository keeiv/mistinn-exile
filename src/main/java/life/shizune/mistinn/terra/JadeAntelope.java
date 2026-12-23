package life.shizune.mistinn.terra;

import life.shizune.mistinn.registry.MistinnBlocks;
import life.shizune.mistinn.registry.MistinnEntities;
import life.shizune.mistinn.registry.MistinnItems;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/**
 * 玉角羚: the gentle grazer of Terra's valleys, a light antelope with two horns of jade crystal, kept in small herds on
 * the jade turf. Struck, it bolts, and the herd near it with it; so too when a land shark's fin comes near. It follows
 * a hunter holding jade grass, and two fed jade grass have a fawn. A wild herd is wary: it bolts from a hunter who comes
 * upright within a few steps, or runs at it from further off; one who comes crouched gets close. One fed by hand, or born
 * to a fed pair, minds hunters no more. Brought down it leaves its hide (leather) and meat:
 * what the highland gives those who live there.
 */
public class JadeAntelope extends Animal {
	/** How far the herd hears one of its own struck, and bolts with it. */
	public static final double HERD = 12.0;
	/** How near a land shark's fin comes before the herd bolts from it. */
	public static final double FIN = 6.0;
	/** How near a hunter comes before a wild herd bolts: running, walking upright, and crouched. */
	public static final double RUNNING = 14.0;
	public static final double UPRIGHT = 7.0;
	public static final double CROUCHED = 2.5;

	private boolean settled;

	public JadeAntelope(final EntityType<? extends JadeAntelope> type, final Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes()
			.add(Attributes.MAX_HEALTH, 12.0)
			.add(Attributes.MOVEMENT_SPEED, 0.27);
	}

	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(0, new FloatGoal(this));
		this.goalSelector.addGoal(1, new PanicGoal(this, 2.1) {
			@Override
			protected boolean shouldPanic() {
				// one of the herd struck is enough for all of them
				return super.shouldPanic() || JadeAntelope.this.getLastHurtByMob() != null;
			}
		});
		this.goalSelector.addGoal(2, new BreedGoal(this, 1.0));
		this.goalSelector.addGoal(3, new TemptGoal(this, 1.15, this::isFood, false));
		this.goalSelector.addGoal(4, new FollowParentGoal(this, 1.1));
		this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.9));
		this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 6.0F));
		this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
	}

	/** Jade grass: it follows a hunter holding it, and two fed it have a fawn. */
	@Override
	public boolean isFood(final ItemStack stack) {
		return stack.is(MistinnItems.JADE_GRASS);
	}

	@Override
	public @Nullable AgeableMob getBreedOffspring(final ServerLevel level, final AgeableMob other) {
		JadeAntelope fawn = MistinnEntities.JADE_ANTELOPE.create(level, EntitySpawnReason.BREEDING);
		if (fawn != null) {
			// born to a fed pair, it knows hunters from the first
			fawn.settled = true;
		}
		return fawn;
	}

	@Override
	public boolean hurtServer(final ServerLevel level, final DamageSource source, final float amount) {
		boolean hurt = super.hurtServer(level, source, amount);
		if (hurt && source.getEntity() instanceof LivingEntity attacker) {
			// the herd bolts with it
			for (JadeAntelope near : level.getEntitiesOfClass(JadeAntelope.class, this.getBoundingBox().inflate(HERD), a -> a != this && a.isAlive())) {
				near.setLastHurtByMob(attacker);
			}
		}
		return hurt;
	}

	@Override
	protected void customServerAiStep(final ServerLevel level) {
		super.customServerAiStep(level);
		if (this.tickCount % 10 != 0 || this.getLastHurtByMob() != null) {
			return;
		}
		LandShark fin = level.getNearestEntity(LandShark.class, net.minecraft.world.entity.ai.targeting.TargetingConditions.forNonCombat(), this,
			this.getX(), this.getY(), this.getZ(), this.getBoundingBox().inflate(FIN, 3.0, FIN));
		if (fin == null && !this.settled) {
			Player near = this.spooks(level);
			if (near != null) {
				// a hunter come too near, or running at them: the herd is off
				this.playSound(SoundEvents.GOAT_SCREAMING_AMBIENT, 0.6F, this.getVoicePitch() + 0.2F);
				for (JadeAntelope herd : level.getEntitiesOfClass(JadeAntelope.class, this.getBoundingBox().inflate(HERD), a -> a.isAlive() && !a.settled)) {
					herd.setLastHurtByMob(near);
				}
				return;
			}
		}
		if (fin != null) {
			// a fin in the turf: the herd is away from it all at once
			this.playSound(SoundEvents.GOAT_SCREAMING_AMBIENT, 0.8F, this.getVoicePitch());
			for (JadeAntelope near : level.getEntitiesOfClass(JadeAntelope.class, this.getBoundingBox().inflate(HERD), JadeAntelope::isAlive)) {
				near.setLastHurtByMob(fin);
			}
		}
	}

	/** The hunter who would put this one to flight, if any: near enough for how they come, and not holding its grass. */
	private @Nullable Player spooks(final ServerLevel level) {
		for (Player player : level.players()) {
			if (!player.isAlive() || player.isSpectator() || player.isCreative()
				|| this.isFood(player.getMainHandItem()) || this.isFood(player.getOffhandItem())) {
				continue;
			}
			double reach = player.isSprinting() ? RUNNING : player.isShiftKeyDown() ? CROUCHED : UPRIGHT;
			if (this.distanceTo(player) < reach) {
				return player;
			}
		}
		return null;
	}

	/** Whether it has been fed by hand, or born to a fed pair, and minds hunters no more. */
	public boolean isSettled() {
		return this.settled;
	}

	@Override
	public InteractionResult mobInteract(final Player player, final InteractionHand hand) {
		boolean food = this.isFood(player.getItemInHand(hand));
		InteractionResult result = super.mobInteract(player, hand);
		if (food && result.consumesAction()) {
			this.settled = true;
		}
		return result;
	}

	@Override
	protected void addAdditionalSaveData(final ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putBoolean("Settled", this.settled);
	}

	@Override
	protected void readAdditionalSaveData(final ValueInput input) {
		super.readAdditionalSaveData(input);
		this.settled = input.getBooleanOr("Settled", false);
	}

	/** Where one may come of itself: on jade turf (or any ground animals keep to), in the light. */
	public static boolean checkSpawnRules(final EntityType<JadeAntelope> type, final ServerLevelAccessor level, final EntitySpawnReason reason,
		final BlockPos pos, final RandomSource random) {
		BlockState below = level.getBlockState(pos.below());
		return (below.is(MistinnBlocks.JADE_TURF) || below.is(BlockTags.ANIMALS_SPAWNABLE_ON)) && level.getRawBrightness(pos, 0) > 8;
	}

	// ── The voice ─────────────────────────────────────────────────

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return SoundEvents.GOAT_AMBIENT;
	}

	@Override
	protected SoundEvent getHurtSound(final DamageSource source) {
		return SoundEvents.GOAT_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return SoundEvents.GOAT_DEATH;
	}

	@Override
	protected void playStepSound(final BlockPos pos, final BlockState state) {
		this.playSound(SoundEvents.GOAT_STEP, 0.15F, 1.2F);
	}

	@Override
	public float getVoicePitch() {
		return (this.isBaby() ? 1.6F : 1.3F) + this.random.nextFloat() * 0.1F;
	}
}
