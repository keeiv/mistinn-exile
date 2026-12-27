package life.shizune.mistinn.wendrake;

import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.registry.MistinnSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/** What a wendrake is as a body: what it shows of itself to those who see it, its voice, and what it has of a horse and has not. */
abstract class Runner extends AbstractHorse {
	public static final TagKey<Item> FOOD = TagKey.create(Registries.ITEM, Mistinn.id("wendrake_food"));
	/** What it does once, for those who see it: cries out, takes food, puts its head to its hunter's shoulder. */
	public static final byte CRIES = 70;
	public static final byte PECKS = 71;
	public static final byte GREETS = 72;
	/** How long it can hold its breath. */
	private static final int BREATH = 1200;

	private static final EntityDataAccessor<Integer> MODE = SynchedEntityData.defineId(Wendrake.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> COAT = SynchedEntityData.defineId(Wendrake.class, EntityDataSerializers.INT);
	private static final int SLEEPING = 1;
	private static final int RESTING = 2;
	private static final int DOWNED = 4;
	private static final int CLAWS = 8;
	private static final int WINGS = 16;
	private static final int LOOSE = 32;
	private static final int CARRYING = 64;

	Runner(final EntityType<? extends Runner> type, final Level level) {
		super(type, level);
	}

	@Override
	protected void defineSynchedData(final SynchedEntityData.Builder entityData) {
		super.defineSynchedData(entityData);
		entityData.define(MODE, 0);
		entityData.define(COAT, 0);
	}

	boolean mode(final int flag) {
		return (this.entityData.get(MODE) & flag) != 0;
	}

	void mode(final int flag, final boolean on) {
		int now = this.entityData.get(MODE);
		this.entityData.set(MODE, on ? now | flag : now & ~flag);
	}

	/** Which of its kinds' three coats it has: mist grey, ochre, salt white. */
	public int coat() {
		return this.entityData.get(COAT);
	}

	public void setCoat(final int coat) {
		this.entityData.set(COAT, coat);
	}

	public boolean isDowned() {
		return this.mode(DOWNED);
	}

	void setDowned(final boolean on) {
		this.mode(DOWNED, on);
	}

	public boolean isAsleep() {
		return this.mode(SLEEPING);
	}

	void setSleeping(final boolean on) {
		this.mode(SLEEPING, on);
	}

	public boolean isResting() {
		return this.mode(RESTING);
	}

	void setResting(final boolean on) {
		this.mode(RESTING, on);
	}

	/** Whether it goes by itself with a rider on its back who has let go of the reins. */
	public boolean isLoose() {
		return this.mode(LOOSE);
	}

	void setLoose(final boolean on) {
		this.mode(LOOSE, on);
	}

	/** Whether it has its hunter by the collar. */
	public boolean isCarrying() {
		return this.mode(CARRYING);
	}

	void setCarrying(final boolean on) {
		this.mode(CARRYING, on);
	}

	boolean showsWings() {
		return this.mode(WINGS);
	}

	boolean showsClaws() {
		return this.mode(CLAWS);
	}

	void showWings(final boolean on) {
		this.mode(WINGS, on);
	}

	void showClaws(final boolean on) {
		this.mode(CLAWS, on);
	}

	void cry(final SoundEvent sound, final float loud) {
		this.level().broadcastEntityEvent(this, CRIES);
		this.level().playSound(null, this.getX(), this.getEyeY(), this.getZ(), sound, this.getSoundSource(), loud, 0.94F + this.random.nextFloat() * 0.12F);
	}

	@Override
	public int getMaxAirSupply() {
		return BREATH;
	}

	/** It rides up in a rising column as anything does, and is too light to be drawn down by a falling one. */
	@Override
	public void onInsideBubbleColumn(final boolean dragDown) {
		if (!dragDown) {
			super.onInsideBubbleColumn(false);
		}
	}

	@Override
	public void onAboveBubbleColumn(final boolean dragDown, final BlockPos pos) {
		if (!dragDown) {
			super.onAboveBubbleColumn(false, pos);
		}
	}

	@Override
	public int getMaxFallDistance() {
		return 7;
	}

	/** No holding down a key to leap: it goes when the rider says so ({@link Gait}). */
	@Override
	public boolean canJump() {
		return false;
	}

	@Override
	public boolean isFood(final ItemStack itemStack) {
		return itemStack.is(FOOD);
	}

	/** Two bags to its saddle, each of a few pockets. */
	@Override
	public int getInventoryColumns() {
		return 3;
	}

	/** Neither puts its head down to graze nor rears: a horse stands still for both. */
	@Override
	public boolean canEatGrass() {
		return false;
	}

	@Override
	protected boolean canPerformRearing() {
		return false;
	}

	@Override
	public boolean canMate(final Animal partner) {
		return false;
	}

	/** How much way it has on, 0 to 1. */
	abstract float way();

	// ── The voice ─────────────────────────────────────────────────

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return this.isAsleep() || this.isDowned() ? MistinnSounds.WENDRAKE_BREATH : MistinnSounds.WENDRAKE_AMBIENT;
	}

	@Override
	protected SoundEvent getHurtSound(final DamageSource source) {
		return MistinnSounds.WENDRAKE_HURT;
	}

	@Override
	protected @Nullable SoundEvent getDeathSound() {
		return MistinnSounds.WENDRAKE_HURT;
	}

	@Override
	protected void playStepSound(final BlockPos pos, final BlockState state) {
		if (state.liquid()) {
			return;
		}
		float loud = 0.12F + 0.16F * Math.min(1.0F, this.way() + (this.isVehicle() ? 0.3F : 0.0F));
		this.playSound(MistinnSounds.WENDRAKE_STEP, loud, 0.92F + this.random.nextFloat() * 0.16F);
		this.playSound(state.getSoundType().getStepSound(), state.getSoundType().getVolume() * 0.12F, state.getSoundType().getPitch());
	}
}
