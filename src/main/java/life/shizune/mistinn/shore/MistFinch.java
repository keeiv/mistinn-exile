package life.shizune.mistinn.shore;

import java.util.List;
import life.shizune.mistinn.bestiary.BestiaryService;
import life.shizune.mistinn.enemy.NoiseService;
import life.shizune.mistinn.registry.MistinnSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 霧雀: small grey birds that sit in the tops of the trees by day, a few together, and sing. They mind who comes under their
 * tree: a hunter running, a loud noise, and any hostile creature send the whole flock up at once, to come down in another tree
 * further off. So a flock that goes up by itself says something is walking there, and one a hunter puts up says the same of
 * the hunter: whatever hears the wings comes to look under the tree.
 *
 * <p>They stop singing before they go. A wood where no bird sings has something in it.
 */
public class MistFinch extends PathfinderMob {
	/** How near a hunter comes before they are off: running, walking and crouched. */
	public static final double RUN_REACH = 13.0;
	public static final double WALK_REACH = 6.0;
	public static final double CREEP_REACH = 1.5;
	/** How near anything hostile comes, and how far off it is when the singing stops. */
	public static final double FOE_REACH = 9.0;
	public static final double HUSH_REACH = 20.0;
	/** How far the wings of a flock are heard, and how far its birds keep together. */
	public static final double WINGS_HEARD = 13.0;
	public static final double FLOCK = 7.0;
	/** How far off they come down again. */
	private static final double NEAREST_TREE = 18.0;
	private static final double FURTHEST_TREE = 34.0;
	private static final int LONGEST_FLIGHT = 240;
	/** How long they mind nobody once they are down, but for one right upon them. */
	private static final int CALM = 60;
	private static final double SPEED = 0.42;

	private static final EntityDataAccessor<Boolean> FLYING = SynchedEntityData.defineId(MistFinch.class, EntityDataSerializers.BOOLEAN);

	/** The ticks until it goes up with the others; below nought for one that sits still. */
	private int off = -1;
	private int flight;
	private int calm;
	private int hop = 40;
	private Vec3 from = Vec3.ZERO;
	private @Nullable Vec3 down;

	public MistFinch(final EntityType<? extends MistFinch> type, final Level level) {
		super(type, level);
		this.xpReward = 0;
	}

	public static AttributeSupplier.Builder createAttributes() {
		return PathfinderMob.createMobAttributes()
			.add(Attributes.MAX_HEALTH, 2.0)
			.add(Attributes.MOVEMENT_SPEED, 0.1)
			.add(Attributes.FOLLOW_RANGE, RUN_REACH);
	}

	@Override
	protected void defineSynchedData(final SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(FLYING, false);
	}

	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, (float) RUN_REACH));
		this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
	}

	public boolean flying() {
		return this.entityData.get(FLYING);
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
		if (this.flying()) {
			return;
		}
		if (this.off >= 0 && this.off-- == 0) {
			this.up(level);
			return;
		}
		if (this.calm > 0) {
			this.calm--;
		}
		if (this.off < 0 && (this.tickCount + this.getId()) % 5 == 0) {
			this.watch(level);
		}
		if (this.off < 0 && this.onGround() && --this.hop <= 0) {
			this.hop = 30 + this.random.nextInt(90);
			this.hop(level);
		}
	}

	private void watch(final ServerLevel level) {
		for (Player hunter : level.players()) {
			double reach = this.calm > 0 ? Math.min(CREEP_REACH, reach(hunter)) : reach(hunter);
			if (reach > 0.0 && hunter.distanceToSqr(this) < reach * reach) {
				startle(level, this, hunter.position(), true);
				return;
			}
		}
		for (LivingEntity foe : level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(FOE_REACH), e -> e instanceof Enemy && e.isAlive())) {
			startle(level, this, foe.position(), false);
			return;
		}
	}

	/** A hop to a spot beside it that will bear it, or a turn where it sits. */
	private void hop(final ServerLevel level) {
		float angle = this.random.nextFloat() * Mth.TWO_PI;
		Vec3 way = new Vec3(Mth.cos(angle), 0.0, Mth.sin(angle));
		BlockPos next = BlockPos.containing(this.position().add(way.scale(0.9)));
		this.setYRot((float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90.0F);
		if (!level.getBlockState(next.below()).getCollisionShape(level, next.below()).isEmpty() && level.getBlockState(next).getCollisionShape(level, next).isEmpty()) {
			this.setDeltaMovement(way.x * 0.13, 0.22, way.z * 0.13);
			this.needsSync = true;
		}
	}

	/** The whole flock goes up from what startled it, one a moment after another; {@code hunter} says it was a hunter's doing. */
	public static void startle(final ServerLevel level, final MistFinch first, final Vec3 from, final boolean hunter) {
		if (first.flying() || first.off >= 0) {
			return;
		}
		List<MistFinch> flock = level.getEntitiesOfClass(MistFinch.class, first.getBoundingBox().inflate(FLOCK), f -> f.isAlive() && !f.flying() && f.off < 0);
		for (MistFinch finch : flock) {
			finch.off = finch == first ? 2 : 3 + finch.random.nextInt(7);
			finch.from = from;
		}
		level.playSound(null, first.getX(), first.getY(), first.getZ(), MistinnSounds.MIST_FINCH_ALARM, first.getSoundSource(), 1.0F, 0.95F + first.random.nextFloat() * 0.1F);
		level.playSound(null, first.getX(), first.getY(), first.getZ(), MistinnSounds.MIST_FINCH_WINGS, first.getSoundSource(),
			flock.size() > 1 ? 1.6F : 0.8F, 0.95F + first.random.nextFloat() * 0.1F);
		if (hunter) {
			NoiseService.hear(level, first.position(), WINGS_HEARD);
		}
		for (ServerPlayer near : level.getEntitiesOfClass(ServerPlayer.class, first.getBoundingBox().inflate(HUSH_REACH))) {
			BestiaryService.met(near, first);
		}
	}

	/** Every flock within earshot of a noise this loud goes up. */
	public static void hear(final ServerLevel level, final Vec3 at, final double radius) {
		for (MistFinch finch : level.getEntitiesOfClass(MistFinch.class, net.minecraft.world.phys.AABB.ofSize(at, radius * 2.0, radius * 2.0, radius * 2.0),
			f -> f.isAlive() && f.position().closerThan(at, radius))) {
			startle(level, finch, at, false);
		}
	}

	private void up(final ServerLevel level) {
		this.off = -1;
		this.flight = 0;
		this.down = this.tree(level);
		this.setNoGravity(true);
		this.noPhysics = true;
		this.entityData.set(FLYING, true);
		this.getNavigation().stop();
	}

	/** Where it comes down: a dry top some way off, on the far side of what startled it; null if there is none, and then it is gone. */
	private @Nullable Vec3 tree(final ServerLevel level) {
		Vec3 away = this.position().subtract(this.from).multiply(1.0, 0.0, 1.0);
		double heading = away.lengthSqr() < 1.0E-4 ? this.random.nextDouble() * Math.PI * 2.0 : Math.atan2(away.z, away.x);
		Vec3 best = null;
		for (int attempt = 0; attempt < 8; attempt++) {
			double angle = heading + (this.random.nextDouble() - 0.5) * 0.9;
			double far = NEAREST_TREE + this.random.nextDouble() * (FURTHEST_TREE - NEAREST_TREE);
			BlockPos column = BlockPos.containing(this.getX() + Math.cos(angle) * far, 0.0, this.getZ() + Math.sin(angle) * far);
			if (!level.isPositionEntityTicking(column)) {
				continue;
			}
			BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, column);
			if (!perch(level, top)) {
				continue;
			}
			Vec3 at = Vec3.atBottomCenterOf(top);
			if (level.getBlockState(top.below()).is(net.minecraft.tags.BlockTags.LEAVES)) {
				return at;
			}
			best = best == null ? at : best;
		}
		return best;
	}

	/** Whether one could sit here: something under it, and no water. */
	static boolean perch(final ServerLevel level, final BlockPos feet) {
		return level.getFluidState(feet.below()).isEmpty() && !level.getBlockState(feet.below()).getCollisionShape(level, feet.below()).isEmpty();
	}

	@Override
	public void aiStep() {
		super.aiStep();
		if (this.level().isClientSide() || !this.flying()) {
			return;
		}
		this.flight++;
		Vec3 aim = this.down == null ? this.position().add(this.position().subtract(this.from).multiply(1.0, 0.0, 1.0).normalize().scale(8.0)).add(0.0, 2.0, 0.0) : this.down;
		Vec3 left = aim.subtract(this.position());
		double along = left.horizontalDistance();
		// up steeply out of the tree, level over the others, and down in a slant
		double height = this.flight < 12 ? 0.3 : this.down == null ? 0.08 : Mth.clamp((left.y + Math.min(5.0, along * 0.45)) * 0.12, -0.3, 0.28);
		Vec3 way = new Vec3(left.x, 0.0, left.z).normalize().scale(Math.min(SPEED, 0.1 + along * 0.12)).add(0.0, height, 0.0);
		this.setDeltaMovement(this.getDeltaMovement().scale(0.75).add(way.scale(0.25)));
		if (this.getDeltaMovement().horizontalDistanceSqr() > 1.0E-4) {
			float yaw = (float) (Mth.atan2(this.getDeltaMovement().z, this.getDeltaMovement().x) * Mth.RAD_TO_DEG) - 90.0F;
			this.setYRot(yaw);
			this.yBodyRot = yaw;
			this.yHeadRot = yaw;
		}
		if (this.down != null && left.lengthSqr() < 0.6) {
			this.land();
		} else if (this.flight > LONGEST_FLIGHT || this.down == null && this.flight > LONGEST_FLIGHT / 2) {
			this.discard();
		}
	}

	private void land() {
		this.snapTo(this.down.x, this.down.y, this.down.z, this.getYRot(), 0.0F);
		this.setDeltaMovement(Vec3.ZERO);
		this.noPhysics = false;
		this.setNoGravity(false);
		this.entityData.set(FLYING, false);
		this.calm = CALM;
		this.down = null;
	}

	@Override
	public void travel(final Vec3 input) {
		if (this.flying()) {
			this.move(MoverType.SELF, this.getDeltaMovement());
			return;
		}
		super.travel(input);
	}

	@Override
	public boolean hurtServer(final ServerLevel level, final DamageSource source, final float amount) {
		boolean hurt = super.hurtServer(level, source, amount);
		if (hurt) {
			// one brought down puts up all the others
			Entity by = source.getEntity();
			for (MistFinch other : level.getEntitiesOfClass(MistFinch.class, this.getBoundingBox().inflate(FLOCK), f -> f.isAlive())) {
				startle(level, other, by != null ? by.position() : this.position(), by instanceof Player);
			}
		}
		return hurt;
	}

	/** It sings only by day, sitting, with nothing hostile anywhere near. */
	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		if (this.flying() || this.off >= 0 || !(this.level() instanceof ServerLevel level) || !level.isBrightOutside() || level.isRaining()
			|| !level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(HUSH_REACH), e -> e instanceof Enemy && e.isAlive()).isEmpty()) {
			return null;
		}
		return MistinnSounds.MIST_FINCH_SING;
	}

	@Override
	public int getAmbientSoundInterval() {
		return 160;
	}

	@Override
	protected SoundEvent getHurtSound(final DamageSource source) {
		return MistinnSounds.MIST_FINCH_HURT;
	}

	@Override
	protected @Nullable SoundEvent getDeathSound() {
		return MistinnSounds.MIST_FINCH_HURT;
	}

	@Override
	public float getVoicePitch() {
		return 0.94F + this.random.nextFloat() * 0.12F;
	}

	@Override
	public boolean causeFallDamage(final double distance, final float multiplier, final DamageSource source) {
		return false;
	}

	@Override
	protected void checkFallDamage(final double y, final boolean onGround, final BlockState state, final BlockPos pos) {
	}

	@Override
	public boolean isPushable() {
		return false;
	}

	@Override
	public boolean removeWhenFarAway(final double distance) {
		return distance > 72.0 * 72.0;
	}

	@Override
	protected void readAdditionalSaveData(final net.minecraft.world.level.storage.ValueInput input) {
		super.readAdditionalSaveData(input);
		// one put away in the middle of its flight comes down where it was
		this.setNoGravity(false);
	}
}
