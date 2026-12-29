package life.shizune.mistinn.wendrake;

import java.util.UUID;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.registry.MistinnSounds;
import life.shizune.mistinn.weapon.bow.BowDraw;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.ClimbOnTopOfPowderSnowGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 曳風龍: a tall two-legged runner of the open country with two long plumes to its tail, that lie along the wind. It winds a
 * hunter who comes down on it with the wind behind them and is gone; one who comes up the wind, low and slow and with
 * food in hand, it lets near. It carries one hunter and no other. It never lets them go: parted from them, by their death
 * or by the length of a day's ride, it comes back to them on its own two feet, however far that is ({@link Homeward}).
 */
public class Wendrake extends Runner {
	/** How high it goes up a face by its claws before it has to have ground under it again. */
	public static final double CLIMBS = 24.0;
	/** How deep it sits in the water, how hard the water lifts it when it is deeper, and how long it can hold its breath. */
	private static final double DRAUGHT = 1.15;
	private static final double LIFT = 0.045;
	/** How often it has to be fed before it lets a hunter up on it, and how long between. */
	static final int FEEDS = 3;
	private static final int CHEWS = 50;
	/** A blow this hard on either of them has the rider off. */
	private static final float UNSEATS = 6.0F;

	private final Gait gait = new Gait(this);
	private final Fallen fallen = new Fallen(this);
	/** How its body lies under its rider as it is drawn, for those who draw it: aside, up and ahead, in blocks. */
	public float @Nullable [] seat;
	/** What it has been seen to do since it was last asked, by those who draw it. */
	private byte does;
	/** When it last leapt under a rider. */
	int leapt;
	private Trail trail = new Trail();
	private Homeward homeward;
	private Heed.Called called;
	private Errand errand;
	private boolean coming;
	private int turn;
	private int fed;
	private int chewing;
	private @Nullable UUID knows;
	private double scaleTo = Double.MAX_VALUE;
	private @Nullable BlockPos lastSeen;
	private @Nullable BlockPos mourns;
	private @Nullable GlobalPos ground;

	public Wendrake(final EntityType<? extends Wendrake> type, final Level level) {
		super(type, level);
		this.setPathfindingMalus(PathType.WATER, 1.0F);
		this.getNavigation().setCanFloat(true);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes()
			.add(Attributes.MAX_HEALTH, 40.0)
			.add(Attributes.MOVEMENT_SPEED, 0.26)
			.add(Attributes.JUMP_STRENGTH, 0.75)
			.add(Attributes.STEP_HEIGHT, 1.1)
			.add(Attributes.FOLLOW_RANGE, 48.0)
			.add(Attributes.WATER_MOVEMENT_EFFICIENCY, 0.85)
			.add(Attributes.SAFE_FALL_DISTANCE, 12.0)
			.add(Attributes.FALL_DAMAGE_MULTIPLIER, 0.5);
	}

	@Override
	protected void registerGoals() {
		this.homeward = new Homeward(this);
		this.called = new Heed.Called(this);
		this.errand = new Errand(this);
		this.goalSelector.addGoal(0, new Wild.Bolting(this));
		this.goalSelector.addGoal(0, this.errand);
		this.goalSelector.addGoal(0, new ClimbOnTopOfPowderSnowGoal(this, this.level()));
		this.goalSelector.addGoal(1, new Heed.Dragging(this));
		this.goalSelector.addGoal(2, this.homeward);
		this.goalSelector.addGoal(3, this.called);
		this.goalSelector.addGoal(4, new PanicGoal(this, 1.7));
		this.goalSelector.addGoal(5, new Wild.Shy(this));
		this.goalSelector.addGoal(6, new Heed.Watching(this));
		this.goalSelector.addGoal(8, new WaterAvoidingRandomStrollGoal(this, 0.75));
		this.goalSelector.addGoal(9, new LookAtPlayerGoal(this, Player.class, 10.0F));
		this.goalSelector.addGoal(10, new RandomLookAroundGoal(this));
	}

	// ── What it is about ──────────────────────────────────────────

	/** The hunter it is with, if they are in the world. */
	public @Nullable ServerPlayer hunter() {
		return this.getOwnerReference() != null && this.level() instanceof ServerLevel level
			? level.getServer().getPlayerList().getPlayer(this.getOwnerReference().getUUID()) : null;
	}

	public boolean isOwnedBy(final Entity who) {
		return this.getOwnerReference() != null && this.getOwnerReference().getUUID().equals(who.getUUID());
	}

	public boolean isComing() {
		return this.coming;
	}

	void setComing(final boolean on) {
		this.coming = on;
	}

	/** Whether the one who sees it here is the one who rides it, and has it from their own hands. */
	private boolean inHand() {
		return this.level().isClientSide() && this.getControllingPassenger() instanceof Player rider && rider.isLocalPlayer();
	}

	public boolean isGliding() {
		return this.inHand() ? this.gait.gliding() : this.showsWings();
	}

	public boolean isClimbing() {
		return this.inHand() ? this.gait.clinging() : this.showsClaws();
	}

	@Override
	float way() {
		return this.gait.way();
	}

	public Gait gait() {
		return this.gait;
	}

	void claws(final boolean on) {
		if (!on) {
			this.scaleTo = Double.MAX_VALUE;
		}
		this.showClaws(on);
	}

	/** Up the face it is before, by its claws, as high as {@code to}, and there it holds on. */
	void scale(final double to) {
		this.scaleTo = to;
		this.claws(true);
	}

	public Trail trail() {
		return this.trail;
	}

	int turn() {
		return this.turn;
	}

	void setTurn(final int to) {
		this.turn = to;
	}

	@Nullable BlockPos lastSeen() {
		return this.lastSeen;
	}

	void mourn(final BlockPos fell) {
		this.mourns = fell;
	}

	@Nullable BlockPos mourns() {
		return this.mourns;
	}

	/** The last firm ground it stood on. */
	GlobalPos ground() {
		return this.ground != null ? this.ground : GlobalPos.of(this.level().dimension(), this.blockPosition());
	}

	public Homeward homeward() {
		return this.homeward;
	}

	Errand errand() {
		return this.errand;
	}

	Fallen fallen() {
		return this.fallen;
	}

	/** What it is about on its way home, for those who look on. */
	public String stageName() {
		return this.homeward.stage().name();
	}

	@Override
	public void handleEntityEvent(final byte id) {
		if (id == CRIES || id == PECKS || id == GREETS) {
			this.does = id;
		} else {
			super.handleEntityEvent(id);
		}
	}

	public byte does() {
		byte did = this.does;
		this.does = 0;
		return did;
	}

	// ── With its hunter, and away from them ───────────────────────

	/** It has heard the whistle, near enough to run to it. */
	void whistled() {
		this.called.whistle();
	}

	/** This is where it stays about until it is wanted. */
	void settle(final BlockPos where) {
		this.setHomeTo(where, 14);
	}

	void setOut(final @Nullable BlockPos fell) {
		this.coming = true;
		this.clearHome();
		this.homeward.setOut(fell);
		this.mourns = null;
	}

	/** With its hunter again, after so long a way and so many nights. */
	void arrived(final ServerPlayer hunter, final double covered, final int nights) {
		this.coming = false;
		this.getNavigation().stop();
		this.claws(false);
		this.setSleeping(false);
		this.setResting(false);
		this.settle(this.blockPosition());
		Keeping.note(hunter, this);
		Return.greets(this, hunter, covered, nights);
	}

	/** It is {@code hunter}'s from now on. */
	public void joins(final ServerPlayer hunter) {
		this.setOwner(hunter);
		this.setTamed(true);
		this.knows = null;
		this.lastSeen = hunter.blockPosition();
		this.setPersistenceRequired();
		Keeping.take(hunter, this);
	}

	/** It is nobody's any more, and stays wild of them all for a while. */
	void goes() {
		this.setOwner(null);
		this.setTamed(false);
		this.fed = 0;
		this.knows = null;
		this.coming = false;
		this.trail.clear();
		this.clearHome();
	}

	SimpleContainer bags() {
		return this.inventory;
	}

	/** One it has borne its first run with: it is theirs. */
	void takesTo(final ServerPlayer rider) {
		this.joins(rider);
		Bond.made(this, rider);
	}

	/** Whether it has taken food from this one's hand, or is theirs, and minds them no more. */
	boolean knows(final Entity who) {
		return this.isOwnedBy(who) || Wild.same(this.knows, who);
	}

	/** The rider is off: thrown, or knocked out of the saddle. */
	void throwOff(final ServerPlayer rider, final boolean own) {
		rider.stopRiding();
		Vec3 aside = Vec3.directionFromRotation(0.0F, this.getYRot() + (this.random.nextBoolean() ? 90.0F : -90.0F));
		rider.setDeltaMovement(aside.x * 0.45, 0.35, aside.z * 0.45);
		rider.syncVelocity = true;
		if (own) {
			this.fed = FEEDS - 1;
			this.cry(MistinnSounds.WENDRAKE_ALARM, 1.0F);
			Bond.thrown(rider);
		}
	}

	@Override
	public void tick() {
		super.tick();
		this.gait.feel();
		if (this.level() instanceof ServerLevel level && this.isAlive()) {
			this.chewing = Math.max(0, this.chewing - 1);
			this.fallen.tick(level);
			if (this.isVehicle() && this.getFirstPassenger() instanceof ServerPlayer rider) {
				Ridden.tick(this, rider, level);
			}
			if (this.isTamed()) {
				this.keep(level);
			}
		}
	}

	private void keep(final ServerLevel level) {
		if (this.onGround() && !this.isInWater() && !this.isInLava() && this.tickCount % 5 == 0) {
			this.ground = GlobalPos.of(level.dimension(), this.blockPosition());
		}
		if (this.tickCount % 10 != 0) {
			return;
		}
		ServerPlayer hunter = this.hunter();
		if (hunter == null) {
			return;
		}
		Kept kept = Keeping.of(hunter);
		if (kept == null || !kept.id().equals(this.getUUID()) || kept.turn() > this.turn) {
			// it was lost, and has been found again since, or let go of: this is not it any more
			this.discard();
			return;
		}
		if (kept.coming() && !this.coming) {
			this.setOut(this.mourns);
		}
		if (hunter.level() == level) {
			this.lastSeen = hunter.blockPosition();
			if (!this.coming && this.distanceTo(hunter) < 32.0F) {
				this.trail.tread(level.dimension(), this.blockPosition());
			}
		}
		if (this.tickCount % Keeping.NOTES == 0) {
			Keeping.note(hunter, this);
		}
	}

	// ── How it goes ───────────────────────────────────────────────

	@Override
	public void travel(final Vec3 input) {
		super.travel(input);
		if (this.isInWater() && !this.isDowned() && this.getFluidHeight(FluidTags.WATER) > DRAUGHT) {
			this.addDeltaMovement(new Vec3(0.0, LIFT, 0.0));
		}
		if (this.getControllingPassenger() instanceof Player) {
			this.gait.carried();
		} else if (!this.showsClaws() || this.scaleTo == Double.MAX_VALUE || !this.gait.climb(this.scaleTo)) {
			this.gait.alight();
		}
	}

	@Override
	protected void tickRidden(final Player controller, final Vec3 riddenInput) {
		super.tickRidden(controller, riddenInput);
		if (this.isLocalInstanceAuthoritative()) {
			this.gait.ridden(controller);
		}
	}

	@Override
	protected Vec3 getRiddenInput(final Player controller, final Vec3 selfInput) {
		float forward = controller.zza;
		return new Vec3(BowDraw.drawing(controller) ? 0.0 : controller.xxa * 0.3F, 0.0, forward <= 0.0F ? forward * 0.25F : forward);
	}

	@Override
	protected Vec2 getRiddenRotation(final LivingEntity controller) {
		return this.gait.heading(controller, super.getRiddenRotation(controller));
	}

	@Override
	protected float getRiddenSpeed(final Player controller) {
		return super.getRiddenSpeed(controller) * (1.0F + Gait.GAINS * this.gait.way());
	}

	@Override
	public @Nullable LivingEntity getControllingPassenger() {
		return this.isLoose() || !this.isTamed() ? null : super.getControllingPassenger();
	}

	/** It sits its rider where its back is as it is drawn, for those who draw it. */
	@Override
	protected Vec3 getPassengerAttachmentPoint(final Entity passenger, final EntityDimensions dimensions, final float scale) {
		Vec3 back = super.getPassengerAttachmentPoint(passenger, dimensions, scale);
		return this.seat == null || !this.level().isClientSide() ? back
			: back.add(new Vec3(this.seat[0], this.seat[1], this.seat[2]).yRot(-this.yBodyRot * (float) (Math.PI / 180.0)));
	}

	// ── What befalls it ───────────────────────────────────────────

	@Override
	public boolean isImmobile() {
		return this.isDowned() || super.isImmobile();
	}

	@Override
	public boolean causeFallDamage(final double fallDistance, final float damageModifier, final DamageSource damageSource) {
		// by itself it knows where it can come down
		return this.isVehicle() && super.causeFallDamage(fallDistance, damageModifier, damageSource);
	}

	@Override
	public boolean hurtServer(final ServerLevel level, final DamageSource source, final float damage) {
		if (!source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
			&& (this.isDowned() || this.isTamed() && source.getEntity() != null && this.isOwnedBy(source.getEntity()))) {
			return false;
		}
		Entity rider = this.getFirstPassenger();
		boolean hurt = super.hurtServer(level, source, damage);
		if (hurt && damage >= UNSEATS * 1.5F && rider instanceof ServerPlayer hunter && !source.is(DamageTypeTags.IS_FALL)) {
			this.throwOff(hunter, false);
		}
		return hurt;
	}

	/** A blow on the one who rides it: a hard one has them out of the saddle. */
	static void struck(final ServerPlayer rider, final DamageSource source, final float taken) {
		if (taken >= UNSEATS && source.getEntity() != null && rider.getVehicle() instanceof Wendrake self) {
			self.throwOff(rider, false);
		}
	}

	/** One that is somebody's is beaten down, but it does not die of it; only what is meant to end it does. */
	@Override
	public void die(final DamageSource source) {
		if (this.isTamed() && !source.is(DamageTypes.GENERIC_KILL) && this.level() instanceof ServerLevel level) {
			this.fallen.down(level);
			return;
		}
		if (this.isTamed() && this.hunter() != null) {
			Keeping.forget(this.hunter());
		}
		super.die(source);
	}

	/** Out of the bottom of the world: it is lost, and comes from the last ground it stood on. */
	@Override
	protected void onBelowWorld() {
		if (!this.isTamed() || !(this.level() instanceof ServerLevel)) {
			super.onBelowWorld();
			return;
		}
		ServerPlayer hunter = this.hunter();
		if (hunter != null) {
			Keeping.lost(hunter, this);
		}
		this.ejectPassengers();
		this.discard();
	}

	// ── By hand ───────────────────────────────────────────────────

	@Override
	public InteractionResult mobInteract(final Player player, final InteractionHand hand) {
		ItemStack held = player.getItemInHand(hand);
		if (this.isDowned() || this.isFood(held)) {
			return this.isFood(held) ? this.feed(player, held) : InteractionResult.PASS;
		}
		if (this.isTamed()) {
			if (!this.isOwnedBy(player) && !this.isVehicle()) {
				Bond.refuses(this, player);
				return InteractionResult.SUCCESS;
			}
			if (held.is(MistinnItems.QUILL_WHISTLE) && player.isSecondaryUseActive()) {
				return held.interactLivingEntity(player, this, hand);
			}
			return super.mobInteract(player, hand);
		}
		if (!held.isEmpty() || this.isVehicle() || player.isSecondaryUseActive()) {
			return InteractionResult.PASS;
		}
		if (player instanceof ServerPlayer hunter) {
			this.mountedWild(hunter);
		}
		return InteractionResult.SUCCESS;
	}

	private void mountedWild(final ServerPlayer hunter) {
		if (Keeping.of(hunter) != null) {
			Bond.hasOne(this, hunter);
		} else if (!Wild.same(this.knows, hunter) || this.fed < FEEDS) {
			Bond.notYet(this, hunter);
		} else {
			this.getNavigation().stop();
			this.setSleeping(false);
			hunter.setYRot(this.getYRot());
			hunter.startRiding(this);
		}
	}

	private InteractionResult feed(final Player player, final ItemStack held) {
		if (this.chewing > 0 || this.isVehicle()) {
			return InteractionResult.PASS;
		}
		if (!(this.level() instanceof ServerLevel level)) {
			return InteractionResult.SUCCESS;
		}
		boolean tame = this.isTamed();
		if (tame && !this.isDowned() && this.getHealth() >= this.getMaxHealth() || !tame && Wild.same(this.knows, player) && this.fed >= FEEDS) {
			return InteractionResult.PASS;
		}
		held.consume(1, player);
		this.chewing = CHEWS;
		level.broadcastEntityEvent(this, PECKS);
		this.playSound(MistinnSounds.WENDRAKE_EAT, 0.8F, 0.95F + this.random.nextFloat() * 0.1F);
		if (this.isDowned()) {
			this.fallen.fed(level);
			return InteractionResult.SUCCESS_SERVER;
		}
		this.heal(8.0F);
		if (!tame && player instanceof ServerPlayer hunter) {
			this.fed = Wild.same(this.knows, player) ? this.fed + 1 : 1;
			this.knows = player.getUUID();
			this.setPersistenceRequired();
			this.settle(this.blockPosition());
			Bond.fed(this, hunter, this.fed);
		}
		return InteractionResult.SUCCESS_SERVER;
	}

	@Override
	public @Nullable SpawnGroupData finalizeSpawn(final ServerLevelAccessor level, final DifficultyInstance difficulty, final EntitySpawnReason spawnReason,
		final @Nullable SpawnGroupData groupData) {
		this.setCoat(Math.max(0, WendrakeSpawner.coat(level.getBiome(this.blockPosition()), level.getRandom())));
		return super.finalizeSpawn(level, difficulty, spawnReason, groupData);
	}

	/** One that has taken food from somebody, or is somebody's, stays. */
	@Override
	public boolean removeWhenFarAway(final double distSqr) {
		return !this.isTamed() && this.knows == null && !this.hasCustomName();
	}

	// ── Kept ──────────────────────────────────────────────────────

	@Override
	protected void addAdditionalSaveData(final ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.store("Trail", Trail.CODEC, this.trail);
		output.putInt("Coat", this.coat());
		output.putInt("Fed", this.fed);
		output.storeNullable("Knows", UUIDUtil.CODEC, this.knows);
		output.putBoolean("Coming", this.coming);
		output.putInt("Turn", this.turn);
		output.storeNullable("LastSeen", BlockPos.CODEC, this.lastSeen);
		output.storeNullable("Mourns", BlockPos.CODEC, this.mourns);
		output.storeNullable("Ground", GlobalPos.CODEC, this.ground);
		this.fallen.save(output);
		this.homeward.save(output.child("Homeward"));
		Bags.save(this.inventory, output);
	}

	@Override
	protected void readAdditionalSaveData(final ValueInput input) {
		super.readAdditionalSaveData(input);
		this.trail = input.read("Trail", Trail.CODEC).orElseGet(Trail::new);
		this.setCoat(input.getIntOr("Coat", 0));
		this.fed = input.getIntOr("Fed", 0);
		this.knows = input.read("Knows", UUIDUtil.CODEC).orElse(null);
		this.coming = input.getBooleanOr("Coming", false);
		this.turn = input.getIntOr("Turn", 0);
		this.lastSeen = input.read("LastSeen", BlockPos.CODEC).orElse(null);
		this.mourns = input.read("Mourns", BlockPos.CODEC).orElse(null);
		this.ground = input.read("Ground", GlobalPos.CODEC).orElse(null);
		this.fallen.load(input);
		this.homeward.load(input.childOrEmpty("Homeward"));
		Bags.load(this.inventory, input);
	}
}
