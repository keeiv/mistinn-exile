package life.shizune.mistinn.wild;

import life.shizune.mistinn.registry.MistinnBlocks;
import life.shizune.mistinn.registry.MistinnEntities;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.registry.MistinnSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * 燈背蟾, the lantern toad: a squat warty toad of the lantern fens with a stalk on its back that bends over its head and
 * hangs a sac of the fen's glowing moss, so that at night the toads show among the reeds as small teal lamps moving low
 * over the peat. It keeps to the wet ground and does not mind the dark; struck, it scrambles away. It follows a hunter
 * holding lantern moss, and two fed lantern moss have a toadlet. It keeps well away from a lantern lurker, so that a pool
 * the toads have left is one to be wary of.
 */
public class LanternToad extends Animal {
	/** How far it keeps from a lantern lurker. */
	public static final float SHUNS = 8.0F;

	public LanternToad(final EntityType<? extends LanternToad> type, final Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes()
			.add(Attributes.MAX_HEALTH, 8.0)
			.add(Attributes.MOVEMENT_SPEED, 0.2);
	}

	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(0, new FloatGoal(this));
		this.goalSelector.addGoal(1, new PanicGoal(this, 1.7));
		// it keeps well away from a lurker's pool: where the toads are gone, something waits in the water
		this.goalSelector.addGoal(1, new AvoidEntityGoal<>(this, LanternLurker.class, SHUNS, 1.0, 1.3));
		this.goalSelector.addGoal(2, new BreedGoal(this, 1.0));
		this.goalSelector.addGoal(3, new TemptGoal(this, 1.1, this::isFood, false));
		this.goalSelector.addGoal(4, new FollowParentGoal(this, 1.1));
		this.goalSelector.addGoal(5, new RandomStrollGoal(this, 0.9));
		this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 5.0F));
		this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
	}

	/** Lantern moss: it follows a hunter holding it, and two fed it have a toadlet. */
	@Override
	public boolean isFood(final ItemStack stack) {
		return stack.is(MistinnItems.LANTERN_MOSS);
	}

	@Override
	public @Nullable AgeableMob getBreedOffspring(final ServerLevel level, final AgeableMob other) {
		return MistinnEntities.LANTERN_TOAD.create(level, EntitySpawnReason.BREEDING);
	}

	/** Where one may come of itself: on the fen's peat or moss (or any ground animals keep to), light or dark. */
	public static boolean checkSpawnRules(final EntityType<LanternToad> type, final ServerLevelAccessor level, final EntitySpawnReason reason,
		final BlockPos pos, final RandomSource random) {
		BlockState below = level.getBlockState(pos.below());
		return below.is(MistinnBlocks.FEN_PEAT) || level.getBlockState(pos).is(MistinnBlocks.LANTERN_MOSS) || below.is(MistinnBlocks.LANTERN_MOSS)
			|| below.is(BlockTags.ANIMALS_SPAWNABLE_ON);
	}

	// ── The voice ─────────────────────────────────────────────────

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return MistinnSounds.LANTERN_TOAD_AMBIENT;
	}

	@Override
	protected SoundEvent getHurtSound(final DamageSource source) {
		return MistinnSounds.LANTERN_TOAD_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return MistinnSounds.LANTERN_TOAD_DEATH;
	}

	@Override
	protected void playStepSound(final BlockPos pos, final BlockState state) {
		this.playSound(SoundEvents.FROG_STEP, 0.15F, 1.0F);
	}

	@Override
	public float getVoicePitch() {
		// its own voice is already low; a toadlet's is higher
		return (this.isBaby() ? 1.4F : 0.95F) + this.random.nextFloat() * 0.1F;
	}
}
