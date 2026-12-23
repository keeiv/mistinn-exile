package life.shizune.mistinn.faction;

import java.util.EnumSet;
import java.util.List;
import life.shizune.mistinn.enemy.Voiced;
import life.shizune.mistinn.naval.GunShot;
import life.shizune.mistinn.path.RustApostle;
import life.shizune.mistinn.registry.MistinnSounds;
import life.shizune.mistinn.team.DownService;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The factions' own people, in the player model: the village's militia and the station's patrol, who raise a hand to a hunter only when
 * struck, and the bandits ({@link Bandit}), who need no reason. Some fight with a blade, some shoot: a bow, or the lookout's long gun.
 */
public class FactionFighter extends PathfinderMob implements Voiced {
	/** How long they take over a shot and between shots, how far they shoot, and how near is too near to. */
	public static final int AIM = 26;
	public static final int RELOAD = 46;
	public static final int RELOAD_GUN = 80;
	public static final double RANGE = 20.0;
	public static final double TOO_NEAR = 4.0;
	/** Ticks after a hunter's last blow that the kind ones let it go. */
	public static final int FORGIVES = 160;

	private static final EntityDataAccessor<Byte> DATA_LOOK = SynchedEntityData.defineId(FactionFighter.class, EntityDataSerializers.BYTE);
	private static final EntityDataAccessor<Boolean> DATA_AIMING = SynchedEntityData.defineId(FactionFighter.class, EntityDataSerializers.BOOLEAN);

	private int reload;
	/** When they were last struck; the game's own count starts over when it forgets who it was. */
	private int struckAt;

	public FactionFighter(final EntityType<? extends FactionFighter> type, final Level level) {
		super(type, level);
		this.getNavigation().setCanOpenDoors(true);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return PathfinderMob.createMobAttributes()
			.add(Attributes.MAX_HEALTH, 24.0)
			.add(Attributes.ATTACK_DAMAGE, 2.0)
			.add(Attributes.MOVEMENT_SPEED, 0.29)
			.add(Attributes.FOLLOW_RANGE, 28.0)
			.add(Attributes.ARMOR, 2.0);
	}

	/** The station's people are better kept: harder to bring down, and harder hitting. */
	public static AttributeSupplier.Builder createPatrolAttributes() {
		return createAttributes().add(Attributes.MAX_HEALTH, 34.0).add(Attributes.ATTACK_DAMAGE, 3.0).add(Attributes.ARMOR, 6.0);
	}

	@Override
	protected void defineSynchedData(final SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(DATA_LOOK, (byte) FactionLook.of(Faction.of(this.getType())).getFirst().ordinal());
		builder.define(DATA_AIMING, false);
	}

	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(0, new FloatGoal(this));
		this.goalSelector.addGoal(1, new OpenDoorGoal(this, true));
		this.goalSelector.addGoal(1, new StationAid.AidGoal(this));
		this.goalSelector.addGoal(2, new ShootGoal(this));
		this.goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.15, false));
		this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.7));
		this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 10.0F));
		this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
		// a stray cut of 3412．鏽錨使徒's is let go by the bandits; the kind ones answer it
		this.targetSelector.addGoal(1, new StruckGoal(this).setAlertOthers());
	}

	// ── Who they are ──────────────────────────────────────────────

	public Faction faction() {
		return Faction.of(this.getType());
	}

	public FactionLook look() {
		return FactionLook.byIndex(this.entityData.get(DATA_LOOK));
	}

	/** Whether they are taking aim. */
	public boolean aiming() {
		return this.entityData.get(DATA_AIMING);
	}

	/** Gives them their looks, and what goes with them. */
	public void become(final FactionLook look) {
		this.entityData.set(DATA_LOOK, (byte) look.ordinal());
		this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(look.weapon()));
		for (EquipmentSlot slot : EquipmentSlot.values()) {
			this.setDropChance(slot, 0.0F);
		}
	}

	@Override
	public @Nullable SpawnGroupData finalizeSpawn(final ServerLevelAccessor level, final DifficultyInstance difficulty, final EntitySpawnReason reason,
		final @Nullable SpawnGroupData group) {
		List<FactionLook> looks = FactionLook.of(this.faction());
		this.become(looks.get(this.random.nextInt(looks.size())));
		return super.finalizeSpawn(level, difficulty, reason, group);
	}

	@Override
	protected boolean considersEntityAsAlly(final Entity other) {
		Faction theirs = Faction.of(other);
		return theirs != null && !this.faction().hostile(theirs) || super.considersEntityAsAlly(other);
	}

	// ── Each tick ─────────────────────────────────────────────────

	@Override
	protected void customServerAiStep(final ServerLevel level) {
		super.customServerAiStep(level);
		if (this.reload > 0) {
			this.reload--;
		}
		if (this instanceof Bandit && level.getDifficulty() == Difficulty.PEACEFUL) {
			this.discard();
			return;
		}
		if (this.forgives(this.getTarget())) {
			this.setTarget(null);
		}
	}

	@Override
	public void setLastHurtByMob(final @Nullable LivingEntity by) {
		super.setLastHurtByMob(by);
		if (by != null) {
			this.struckAt = this.tickCount;
		}
	}

	@Override
	public boolean canAttack(final LivingEntity target) {
		return super.canAttack(target) && !Bands.astray(this, target);
	}

	/** Whether the kind ones have done with this one: a hunter struck back at long enough, or down. A lesson, not a killing. */
	boolean forgives(final @Nullable LivingEntity target) {
		return this.faction().kind() && target instanceof Player player && (DownService.isDown(player) || this.tickCount - this.struckAt > FORGIVES);
	}

	// ── The voice ─────────────────────────────────────────────────

	/** Whether this one speaks as the villagers do: the militia are villagers, and sound like them. */
	private boolean villager() {
		return this.faction() == Faction.VILLAGE;
	}

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		// a militiaman murmurs as a villager does at rest, and grumbles once there is a fight on
		if (!this.villager()) {
			return null;
		}
		return this.isAggressive() ? SoundEvents.VILLAGER_NO : SoundEvents.VILLAGER_AMBIENT;
	}

	private SoundEvent voice(final SoundEvent man, final SoundEvent woman, final SoundEvent masked) {
		return switch (this.look().voice) {
			case MAN -> man;
			case WOMAN -> woman;
			case MASKED -> masked;
		};
	}

	@Override
	protected SoundEvent getHurtSound(final DamageSource source) {
		return this.villager() ? SoundEvents.VILLAGER_HURT : this.voice(MistinnSounds.VOICE_MALE_HURT, MistinnSounds.VOICE_FEMALE_HURT, SoundEvents.PLAYER_HURT);
	}

	@Override
	protected SoundEvent getDeathSound() {
		return this.villager() ? SoundEvents.VILLAGER_DEATH : this.voice(MistinnSounds.VOICE_MALE_DEATH, MistinnSounds.VOICE_FEMALE_DEATH, SoundEvents.PLAYER_DEATH);
	}

	@Override
	public SoundEvent windupCry() {
		return this.villager() ? SoundEvents.VILLAGER_NO : this.voice(MistinnSounds.VOICE_MALE_EFFORT, MistinnSounds.VOICE_FEMALE_EFFORT, SoundEvents.PLAYER_ATTACK_NODAMAGE);
	}

	// ── Saving ────────────────────────────────────────────────────

	@Override
	protected void addAdditionalSaveData(final ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putString("look", this.look().id);
	}

	@Override
	protected void readAdditionalSaveData(final ValueInput input) {
		super.readAdditionalSaveData(input);
		String id = input.getStringOr("look", "");
		for (FactionLook look : FactionLook.of(this.faction())) {
			if (look.id.equals(id)) {
				this.entityData.set(DATA_LOOK, (byte) look.ordinal());
			}
		}
	}

	/** Back at whoever struck, the others with them, for as long as it is not forgiven. */
	private static final class StruckGoal extends HurtByTargetGoal {
		private final FactionFighter self;

		StruckGoal(final FactionFighter self) {
			super(self, Faction.of(self.getType()).kind() ? new Class<?>[0] : new Class<?>[] {RustApostle.class});
			this.self = self;
		}

		@Override
		public boolean canContinueToUse() {
			return !this.self.forgives(this.targetMob) && super.canContinueToUse();
		}

		/** Called to by one who was struck: a grudge from now, as if struck themselves. */
		@Override
		protected void alertOther(final Mob other, final LivingEntity by) {
			if (other instanceof FactionFighter comrade) {
				comrade.struckAt = comrade.tickCount;
			}
			super.alertOther(other, by);
		}
	}

	/** Aim, loose, and wait: never with a hunter or a friend in the line of it. */
	static final class ShootGoal extends Goal {
		private final FactionFighter self;
		private int aim;

		ShootGoal(final FactionFighter self) {
			this.self = self;
			this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
		}

		private boolean fit() {
			LivingEntity target = this.self.getTarget();
			if (target == null || !target.isAlive() || this.self.look().arms == FactionLook.Arms.BLADE) {
				return false;
			}
			double distance = this.self.distanceTo(target);
			return distance >= TOO_NEAR && distance <= RANGE && this.self.getSensing().hasLineOfSight(target);
		}

		private boolean clear(final LivingEntity target) {
			Vec3 from = this.self.getEyePosition();
			Vec3 to = target.getEyePosition();
			return this.self.level().getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(1.0), other -> other != this.self && other != target
				&& other.isAlive() && (other instanceof Player || this.self.isAlliedTo(other)) && other.getBoundingBox().inflate(0.5).clip(from, to).isPresent()).isEmpty();
		}

		@Override
		public boolean canUse() {
			return this.self.reload <= 0 && this.fit();
		}

		@Override
		public boolean canContinueToUse() {
			return this.aim < AIM && this.fit();
		}

		@Override
		public void start() {
			this.aim = 0;
			this.self.getNavigation().stop();
			this.self.entityData.set(DATA_AIMING, true);
			if (this.self.look().arms == FactionLook.Arms.GUN) {
				this.self.level().playSound(null, this.self.getX(), this.self.getY(), this.self.getZ(), SoundEvents.CROSSBOW_LOADING_END.value(), SoundSource.NEUTRAL, 1.2F, 0.7F);
			}
		}

		@Override
		public void stop() {
			this.self.entityData.set(DATA_AIMING, false);
		}

		@Override
		public boolean requiresUpdateEveryTick() {
			return true;
		}

		@Override
		public void tick() {
			LivingEntity target = this.self.getTarget();
			if (target == null) {
				return;
			}
			this.self.getLookControl().setLookAt(target, 60.0F, 60.0F);
			this.self.getNavigation().stop();
			if (++this.aim < AIM || !(this.self.level() instanceof ServerLevel level)) {
				return;
			}
			if (!this.clear(target)) {
				this.self.reload = 10;
				return;
			}
			Vec3 from = this.self.getEyePosition().add(0.0, -0.1, 0.0);
			Vec3 at = target.getBoundingBox().getCenter().add(0.0, target.getBbHeight() * 0.1, 0.0);
			if (this.self.look().arms == FactionLook.Arms.GUN) {
				this.self.reload = RELOAD_GUN;
				GunShot.fire(level, this.self, from.add(this.self.getViewVector(1.0F).scale(0.7)), at, 9.0F, 0.02, RANGE + 6.0);
				return;
			}
			this.self.reload = RELOAD;
			Arrow arrow = new Arrow(level, this.self, new ItemStack(Items.ARROW), this.self.getMainHandItem());
			Vec3 to = at.subtract(arrow.position());
			arrow.setBaseDamage(1.8);
			arrow.shoot(to.x, to.y + to.horizontalDistance() * 0.15, to.z, 1.7F, 5.0F);
			level.addFreshEntity(arrow);
			level.playSound(null, from.x, from.y, from.z, SoundEvents.SKELETON_SHOOT, SoundSource.NEUTRAL, 1.0F, 0.9F + this.self.getRandom().nextFloat() * 0.2F);
		}
	}
}
