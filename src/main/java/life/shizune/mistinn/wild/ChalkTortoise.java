package life.shizune.mistinn.wild;

import java.util.EnumSet;
import life.shizune.mistinn.registry.MistinnBlocks;
import life.shizune.mistinn.registry.MistinnEntities;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.registry.MistinnSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * 堊背龜, the chalk tortoise: a slow, heavy tortoise of the ochre spires whose shell has grown up into a weathered stub of
 * banded chalk. It does not run. Struck, it draws in its head and legs and sits still as one more stone among the spires for a
 * while, its shell taking the worst of every blow, then puts them out again and plods on. It follows a hunter holding dry
 * tussock, and two fed dry tussock have a hatchling. It feels a dust storm coming before anyone can see it and draws in
 * until it has passed, so that a tortoise suddenly gone to stone is a warning.
 */
public class ChalkTortoise extends Animal {
	/** How long it stays drawn in after a blow, in ticks. */
	public static final int TUCK = 100;
	/** How much of a blow reaches it while it is drawn in. */
	public static final float SHELL = 0.35F;
	private static final EntityDataAccessor<Boolean> DATA_TUCKED = SynchedEntityData.defineId(ChalkTortoise.class, EntityDataSerializers.BOOLEAN);

	/** How long at a time it stays drawn in while a dust storm gathers or blows (kept up while it lasts). */
	public static final int STORM = 60;
	private int tucked;
	private float tuckO;
	private float tuck;

	public ChalkTortoise(final EntityType<? extends ChalkTortoise> type, final Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes()
			.add(Attributes.MAX_HEALTH, 30.0)
			.add(Attributes.ARMOR, 6.0)
			.add(Attributes.KNOCKBACK_RESISTANCE, 0.6)
			.add(Attributes.MOVEMENT_SPEED, 0.12);
	}

	@Override
	protected void defineSynchedData(final SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(DATA_TUCKED, false);
	}

	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(0, new FloatGoal(this));
		this.goalSelector.addGoal(1, new StayTucked());
		this.goalSelector.addGoal(2, new BreedGoal(this, 1.0));
		this.goalSelector.addGoal(3, new TemptGoal(this, 1.2, this::isFood, false));
		this.goalSelector.addGoal(4, new FollowParentGoal(this, 1.1));
		this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 1.0));
		this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 6.0F));
		this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
	}

	/** Dry tussock: it follows a hunter holding it, and two fed it have a hatchling. */
	@Override
	public boolean isFood(final ItemStack stack) {
		return stack.is(MistinnItems.DRY_TUSSOCK);
	}

	@Override
	public @Nullable AgeableMob getBreedOffspring(final ServerLevel level, final AgeableMob other) {
		return MistinnEntities.CHALK_TORTOISE.create(level, EntitySpawnReason.BREEDING);
	}

	// ── Drawing in ────────────────────────────────────────────────

	public boolean isTucked() {
		return this.entityData.get(DATA_TUCKED);
	}

	/** Draws in its head and legs for this long (0: puts them out again). */
	public void tuck(final int ticks) {
		if (ticks > 0 && !this.isTucked() && !this.level().isClientSide()) {
			this.playSound(MistinnSounds.CHALK_TORTOISE_TUCK, 0.9F, this.getVoicePitch());
		}
		this.tucked = ticks;
		this.entityData.set(DATA_TUCKED, ticks > 0);
		if (ticks > 0) {
			this.getNavigation().stop();
		}
	}

	/** How far drawn in, 0 out and about to 1 all the way in, between ticks. */
	public float tuck(final float partial) {
		return Mth.lerp(partial, this.tuckO, this.tuck);
	}

	@Override
	public boolean hurtServer(final ServerLevel level, final DamageSource source, final float amount) {
		// drawn in, the shell takes the worst of it, and a blow rings off chalk
		boolean shelled = this.isTucked();
		boolean hurt = super.hurtServer(level, source, shelled ? amount * SHELL : amount);
		if (hurt && shelled && source.getEntity() != null) {
			this.playSound(MistinnSounds.CHALK_TORTOISE_SHELL, 1.0F, 0.9F + this.random.nextFloat() * 0.2F);
			level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, MistinnBlocks.CHALK_STONE.defaultBlockState()),
				this.getX(), this.getY() + this.getBbHeight() * 0.45, this.getZ(), 10, 0.3, 0.2, 0.3, 0.12);
		}
		if (hurt && source.getEntity() != null && this.isAlive()) {
			this.tuck(TUCK);
		}
		return hurt;
	}

	@Override
	public void tick() {
		super.tick();
		// counted here, not in its thinking: drawn in, it does not think
		if (!this.level().isClientSide() && this.tucked > 0 && --this.tucked == 0) {
			this.tuck(0);
		}
		// it feels a dust storm coming before anyone sees it, and sits it out drawn in
		if (this.level() instanceof ServerLevel level && this.tickCount % 20 == 0 && this.isAlive()
			&& DustStorm.WEATHER.coming(level, this.getX(), this.getZ())) {
			if (this.isTucked()) {
				this.tucked = Math.max(this.tucked, STORM);
			} else {
				this.tuck(STORM);
			}
		}
		this.tuckO = this.tuck;
		this.tuck = Mth.approach(this.tuck, this.isTucked() ? 1.0F : 0.0F, 0.2F);
	}

	/** Where one may come of itself: on the spires' ochre grit (or any ground animals keep to), in the light. */
	public static boolean checkSpawnRules(final EntityType<ChalkTortoise> type, final ServerLevelAccessor level, final EntitySpawnReason reason,
		final BlockPos pos, final RandomSource random) {
		BlockState below = level.getBlockState(pos.below());
		return (below.is(MistinnBlocks.OCHRE_GRIT) || below.is(BlockTags.ANIMALS_SPAWNABLE_ON)) && level.getRawBrightness(pos, 0) > 8;
	}

	/** Drawn in, it sits still: no walking, no looking about, no hopping up. */
	private final class StayTucked extends Goal {
		StayTucked() {
			this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK, Goal.Flag.JUMP));
		}

		@Override
		public boolean canUse() {
			return ChalkTortoise.this.isTucked();
		}

		@Override
		public void start() {
			ChalkTortoise.this.getNavigation().stop();
		}

		@Override
		public void tick() {
			ChalkTortoise.this.getNavigation().stop();
		}
	}

	// ── The voice ─────────────────────────────────────────────────

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return this.isTucked() ? null : SoundEvents.TURTLE_AMBIENT_LAND;
	}

	@Override
	protected @Nullable SoundEvent getHurtSound(final DamageSource source) {
		// a blow on the drawn-in shell: its knock is the only sound
		return this.isTucked() && source.getEntity() != null ? null : SoundEvents.TURTLE_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return SoundEvents.TURTLE_DEATH;
	}

	@Override
	protected void playStepSound(final BlockPos pos, final BlockState state) {
		this.playSound(SoundEvents.TURTLE_SHAMBLE, 0.2F, 0.8F);
	}

	@Override
	public float getVoicePitch() {
		return (this.isBaby() ? 1.2F : 0.75F) + this.random.nextFloat() * 0.05F;
	}
}
