package life.shizune.mistinn.hunt;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 大型魔物: a great beast hunted for its parts. Each is born its own size, and a hunter may be lucky enough to meet one
 * of the largest or smallest ever seen (a gold crown). Its parts ({@link BeastPart}) take blows apart from its life: a
 * part struck hard enough breaks, drops what it was made of, and takes something from the beast's fighting, and the beast
 * flies into a rage. Raging (or worn under {@link #ANGRY_AT} of its strength) it winds its moves up faster. Worn under
 * {@link #LIMP_AT} it limps back to its lair to sleep it off; a sleeping beast takes the first blow twice over. Brought
 * down, every hunter who did a fair share of the work ({@link #SHARE}) is paid from its reward table, into their pack.
 */
public abstract class GreatBeast extends Monster {
	private static final EntityDataAccessor<Integer> DATA_MOVE = SynchedEntityData.defineId(GreatBeast.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> DATA_BROKEN = SynchedEntityData.defineId(GreatBeast.class, EntityDataSerializers.INT);
	static final EntityDataAccessor<Boolean> DATA_ANGRY = SynchedEntityData.defineId(GreatBeast.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Boolean> DATA_SLEEP = SynchedEntityData.defineId(GreatBeast.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Boolean> DATA_LIMP = SynchedEntityData.defineId(GreatBeast.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Integer> DATA_MARK = SynchedEntityData.defineId(GreatBeast.class, EntityDataSerializers.INT);

	/** Under this share of its strength it rages for good; under this it limps home. */
	public static final float ANGRY_AT = 0.6F;
	public static final float LIMP_AT = 0.2F;
	/** How long a rage from a broken part lasts. */
	public static final int RAGE_TIME = 600;
	/** Raging, its windups take this share of their time. */
	public static final float RAGE_HASTE = 0.75F;
	/** Sleeping it heals back to this share of its strength, a point every {@link #SLEEP_HEAL_EVERY} ticks. */
	public static final float WAKES_AT = 0.35F;
	public static final int SLEEP_HEAL_EVERY = 30;
	/** The least share of the work that earns a hunter the rewards. */
	public static final float SHARE = 0.05F;
	/** The sizes it may be born, and where the gold crowns begin. */
	public static final float SMALLEST = 0.88F;
	public static final float LARGEST = 1.22F;
	public static final float GOLD_LARGE = 1.18F;
	public static final float GOLD_SMALL = 0.90F;

	private static final net.minecraft.core.particles.DustParticleOptions EYES = new net.minecraft.core.particles.DustParticleOptions(0xE0202A, 1.2F);

	private final ServerBossEvent bar = new ServerBossEvent(UUID.randomUUID(), this.getDisplayName(), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.NOTCHED_12);
	private final Map<UUID, Float> dealt = new HashMap<>();
	private float[] wear;
	protected @Nullable BlockPos home;
	private int rage;
	/** Whether a blow has woken it since it last lay down: it goes home to sleep once, and then it fights to the end. */
	private boolean roused;
	private final BeastLimp limp = new BeastLimp();
	private boolean firstBlowAsleep;
	protected int moveTimer;
	protected int gap = 40;
	/** Who the present move has already struck, so a sweep or a rush lands on each only once. */
	protected final Set<UUID> struck = new HashSet<>();
	private int moveBegan;
	/** Its health just before the blow now landing, so the blow that kills it still counts to whoever struck it. */
	private float blowBefore;
	/** What it makes of a hunter, if it is 歷戰. */
	private final BeastMind mind = new BeastMind(this);

	protected GreatBeast(final EntityType<? extends GreatBeast> type, final Level level) {
		super(type, level);
		this.setPersistenceRequired();
		this.wear = new float[this.parts().size()];
	}

	/** The parts that can be broken, in a fixed order (the order is how the broken ones are told). */
	protected abstract List<BeastPart> parts();

	/** How a blow lands, by what struck it and where: 1 for full. */
	protected abstract float resist(DamageSource source, @Nullable BeastPart part);

	/** The fight itself, each tick while it is awake and not limping home. */
	protected abstract void fight(ServerLevel level, @Nullable LivingEntity target);

	/** Its length nose to tail at its ordinary size, in blocks, for the size a hunter is told. */
	protected abstract double length();

	/** What a hunter's share of the hunt is paid from. */
	protected abstract List<HuntRewards.Reward> rewards();

	/** Called once a part breaks, for what the beast loses by it. */
	protected void broke(final ServerLevel level, final BeastPart part) {
	}

	@Override
	protected void defineSynchedData(final SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(DATA_MOVE, 0);
		builder.define(DATA_BROKEN, 0);
		builder.define(DATA_ANGRY, false);
		builder.define(DATA_SLEEP, false);
		builder.define(DATA_LIMP, false);
		builder.define(DATA_MARK, 0);
	}

	@Override
	protected void registerGoals() {
		this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
		this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
	}

	@Override
	public @Nullable SpawnGroupData finalizeSpawn(final ServerLevelAccessor level, final DifficultyInstance difficulty, final EntitySpawnReason reason,
		final @Nullable SpawnGroupData data) {
		// most are near the middle; one in many is a giant or a runt
		float roll = (level.getRandom().nextFloat() + level.getRandom().nextFloat()) * 0.5F;
		this.setSize(SMALLEST + (LARGEST - SMALLEST) * roll);
		if (level.getRandom().nextInt(30) == 0) {
			this.setSize(level.getRandom().nextBoolean() ? GOLD_LARGE + level.getRandom().nextFloat() * (LARGEST - GOLD_LARGE)
				: SMALLEST + level.getRandom().nextFloat() * (GOLD_SMALL - SMALLEST));
		}
		return super.finalizeSpawn(level, difficulty, reason, data);
	}

	/** Sets how big it is (1 is its ordinary size). */
	public void setSize(final float size) {
		AttributeInstance scale = this.getAttribute(Attributes.SCALE);
		if (scale != null) {
			scale.setBaseValue(size);
		}
	}

	/** How big it is (1 is its ordinary size). */
	public float size() {
		return this.getScale();
	}

	// ── State, seen on both sides ──────────────────────────────────

	/** What it is doing now, as its kind numbers its moves (0 is nothing). */
	public int move() {
		return this.entityData.get(DATA_MOVE);
	}

	protected void setMove(final int move) {
		this.entityData.set(DATA_MOVE, move);
	}

	/** How long the present move has gone on, in ticks, as this side saw it begin. */
	public float moveAge(final float partialTicks) {
		return this.tickCount - this.moveBegan + partialTicks;
	}

	@Override
	public void onSyncedDataUpdated(final EntityDataAccessor<?> key) {
		super.onSyncedDataUpdated(key);
		if (DATA_MOVE.equals(key)) {
			this.moveBegan = this.tickCount;
		}
	}

	/** What it makes of a hunter: nothing, unless it is 歷戰. */
	public BeastMind mind() {
		return this.mind;
	}

	/** Whether the part at this place in its kind's list is broken. */
	public boolean broken(final int index) {
		return (this.entityData.get(DATA_BROKEN) >> index & 1) != 0;
	}

	/** Whether the part with this id is broken. */
	public boolean broken(final String id) {
		List<BeastPart> parts = this.parts();
		for (int i = 0; i < parts.size(); i++) {
			if (parts.get(i).id().equals(id)) {
				return (this.entityData.get(DATA_BROKEN) >> i & 1) != 0;
			}
		}
		return false;
	}

	/** Raging now (a mistbitten beast always is). */
	public boolean angry() {
		return this.entityData.get(DATA_ANGRY) || this.mark() == BeastMark.MISTBITTEN;
	}

	/** What this one has been through. */
	public BeastMark mark() {
		return BeastMark.of(this.entityData.get(DATA_MARK));
	}

	/** Marks it with what it has been through, once, as it comes into the world: its strength follows. */
	public void setMark(final BeastMark mark) {
		this.entityData.set(DATA_MARK, mark.ordinal());
		AttributeInstance health = this.getAttribute(Attributes.MAX_HEALTH);
		if (health != null) {
			health.setBaseValue(health.getBaseValue() * mark.health);
			this.setHealth(this.getMaxHealth());
		}
		this.named();
	}

	private void named() {
		this.bar.setName(this.getDisplayName());
		this.bar.setColor(this.mark() == BeastMark.MISTBITTEN ? BossEvent.BossBarColor.PURPLE
			: this.mark() == BeastMark.VETERAN ? BossEvent.BossBarColor.YELLOW : BossEvent.BossBarColor.RED);
	}

	@Override
	protected Component getTypeName() {
		BeastMark mark = this.mark();
		return mark == BeastMark.NONE ? super.getTypeName() : Component.translatable("hunt.mistinn.mark." + mark.id(), super.getTypeName());
	}

	/** Every part that can be struck, in its kind's order (for blows reaching past its box). */
	public List<BeastPart> boxes() {
		return this.parts();
	}

	public boolean sleeping() {
		return this.entityData.get(DATA_SLEEP);
	}

	public boolean limping() {
		return this.entityData.get(DATA_LIMP);
	}

	/** A windup of this many ticks, quicker in a rage. */
	protected int windup(final int ticks) {
		return this.angry() ? Math.round(ticks * RAGE_HASTE) : ticks;
	}

	/** Begins a move that runs this many ticks; nothing has been struck by it yet. */
	protected void begin(final int move, final int time) {
		this.setMove(move);
		this.moveTimer = time;
		this.struck.clear();
		this.mind.began(move, time);
	}

	/** Ends the move, and rests this long before the next (a third less in a rage). */
	protected void end(final int rest) {
		this.setMove(0);
		int waits = this.mind.rest(Math.round(rest * this.mark().rest), this.random.nextFloat());
		this.gap = this.angry() ? waits * 2 / 3 : waits;
	}

	/** Strikes one victim with its own blow, made harder by what it has been through; whether it landed. */
	protected boolean hit(final ServerLevel level, final LivingEntity victim, final float damage) {
		return victim.hurtServer(level, this.damageSources().mobAttack(this), damage * this.mark().power);
	}

	/** Turns toward the target, at most this many degrees a tick. */
	protected void face(final LivingEntity target, final float most) {
		Vec3 at = this.mind.aimAt(target);
		float want = (float) (Mth.atan2(at.z - this.getZ(), at.x - this.getX()) * Mth.RAD_TO_DEG) - 90.0F + (this.move() == 0 ? this.mind.guardTurn() : 0.0F);
		float yaw = Mth.approachDegrees(this.getYRot(), want, most);
		this.setYRot(yaw);
		this.yBodyRot = yaw;
		this.yHeadRot = yaw;
	}

	/** Brought up through the rock at a quarry (a digging kind starts under the ground); others simply turn on it. */
	public void dig(final LivingEntity quarry) {
		this.setTarget(quarry);
	}

	/** How hard the ground shakes on this tick of a move (its age, in ticks): by default once, as it begins. */
	public float tremor(final int move, final int age) {
		return age == 0 ? this.tremor(move) : 0.0F;
	}

	/** How hard the ground shakes as this move begins, 0 to 1 (seen on the client). */
	public float tremor(final int move) {
		return 0.0F;
	}

	/** How far off its blows are felt, in blocks: farther for a bigger beast. */
	public double felt() {
		return Math.max(16.0, this.measured() * 2.5);
	}

	// ── Blows ──────────────────────────────────────────────────────

	@Override
	public boolean hurtServer(final ServerLevel level, final DamageSource source, final float amount) {
		Entity by = source.getEntity();
		BeastPart part = this.struck(source);
		float landed = amount * this.resist(source, part);
		if (this.sleeping()) {
			landed *= 2.0F;
			this.roused = true;
			this.wake(level);
		}
		float before = this.getHealth();
		this.blowBefore = before;
		boolean hurt = super.hurtServer(level, source, landed);
		if (!hurt) {
			return false;
		}
		float done = before - this.getHealth();
		// the killing blow is counted in die(), which runs inside the blow, before this
		if (by instanceof ServerPlayer hunter && this.isAlive()) {
			this.dealt.merge(hunter.getUUID(), done, Float::sum);
			if (part != null) {
				this.partBlow(level, part, landed);
			}
		}
		if (this.getHealth() < this.getMaxHealth() * ANGRY_AT) {
			this.entityData.set(DATA_ANGRY, true);
		}
		return true;
	}

	/** Which part a blow from this source lands on. */
	private @Nullable BeastPart struck(final DamageSource source) {
		Entity direct = source.getDirectEntity();
		Entity by = source.getEntity();
		Vec3 at = direct != null ? direct.position().add(0.0, direct.getBbHeight() * 0.5, 0.0) : this.position();
		if (direct != null && direct == by && by instanceof LivingEntity striker) {
			return BeastPart.struck(this, this.size(), this.parts(), striker.getEyePosition(), striker.getLookAngle(), at);
		}
		return BeastPart.struck(this, this.size(), this.parts(), null, null, at);
	}

	/** A blow that bites twice into whatever part the hunter is looking at (a liberated blade's burst). */
	public void breakHarder(final ServerPlayer hunter, final float amount) {
		if (this.level() instanceof ServerLevel level) {
			BeastPart part = BeastPart.struck(this, this.size(), this.parts(), hunter.getEyePosition(), hunter.getLookAngle(), hunter.position());
			if (part != null) {
				this.partBlow(level, part, amount);
			}
		}
	}

	private void partBlow(final ServerLevel level, final BeastPart part, final float amount) {
		int index = this.parts().indexOf(part);
		if (index < 0 || (this.entityData.get(DATA_BROKEN) >> index & 1) != 0) {
			return;
		}
		this.wear[index] += amount;
		this.mind.worn(index, this.wear[index] / part.toughness());
		if (this.wear[index] >= part.toughness()) {
			this.breakPart(level, index);
		}
	}

	/** Breaks a part: it drops what it was made of, the beast rages, and every hunter near is told. */
	public void breakPart(final ServerLevel level, final int index) {
		BeastPart part = this.parts().get(index);
		this.entityData.set(DATA_BROKEN, this.entityData.get(DATA_BROKEN) | 1 << index);
		Vec3 at = part.centre(this, this.size());
		for (BeastPart.Drop drop : part.drops()) {
			if (this.random.nextFloat() < drop.chance() && !life.shizune.mistinn.duel.DuelService.practice(level)) {
				net.minecraft.world.entity.item.ItemEntity item = new net.minecraft.world.entity.item.ItemEntity(level, at.x, at.y, at.z, new ItemStack(drop.item(), drop.count()));
				item.setDefaultPickUpDelay();
				level.addFreshEntity(item);
			}
		}
		level.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y, at.z, 2, 0.3, 0.3, 0.3, 0.0);
		level.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 30, 0.6, 0.6, 0.6, 0.4);
		level.playSound(null, at.x, at.y, at.z, SoundEvents.ANVIL_DESTROY, SoundSource.HOSTILE, 1.4F, 0.6F);
		level.playSound(null, at.x, at.y, at.z, SoundEvents.SHIELD_BREAK.value(), SoundSource.HOSTILE, 1.6F, 0.5F);
		Component said = Component.translatable("message.mistinn.hunt.part_broken", this.getDisplayName(),
			Component.translatable(this.partKey(part))).withStyle(ChatFormatting.GOLD);
		for (ServerPlayer hunter : level.getEntitiesOfClass(ServerPlayer.class, this.getBoundingBox().inflate(48.0))) {
			hunter.sendOverlayMessage(said);
		}
		this.rage = RAGE_TIME;
		this.entityData.set(DATA_ANGRY, true);
		this.broke(level, part);
	}

	/** The words naming one of its parts. */
	protected String partKey(final BeastPart part) {
		return "hunt.mistinn." + this.kind() + ".part." + part.id();
	}

	/** The last part of its id, for its words. */
	public String kind() {
		return EntityType.getKey(this.getType()).getPath();
	}

	// ── Each tick ──────────────────────────────────────────────────

	@Override
	protected void customServerAiStep(final ServerLevel level) {
		super.customServerAiStep(level);
		if (this.home == null) {
			this.home = this.blockPosition();
		}
		this.bar.setProgress(this.getHealth() / this.getMaxHealth());
		if (this.rage > 0 && --this.rage == 0 && this.getHealth() >= this.getMaxHealth() * ANGRY_AT) {
			this.entityData.set(DATA_ANGRY, false);
		}
		LivingEntity target = this.getTarget();
		if (target != null && (!target.isAlive() || target.isSpectator() || target instanceof Player player && (player.isCreative()))) {
			this.setTarget(null);
			target = null;
		}
		if (this.sleeping()) {
			this.getNavigation().stop();
			if (this.tickCount % SLEEP_HEAL_EVERY == 0) {
				this.heal(1.0F);
			}
			if (this.getHealth() >= this.getMaxHealth() * WAKES_AT) {
				this.wake(level);
			}
			return;
		}
		life.shizune.mistinn.team.PartyScale.hunted(this, level, target);
		if (this.roused && this.getHealth() >= this.getMaxHealth() * WAKES_AT) {
			this.roused = false;
		}
		if (!this.limping() && this.getHealth() < this.getMaxHealth() * LIMP_AT && !this.roused && !this.mind.standsLast()) {
			this.entityData.set(DATA_LIMP, true);
			this.setMove(0);
			this.playSound(SoundEvents.RAVAGER_STUNNED, 2.0F, 0.6F);
		}
		if (this.limping()) {
			// worn down, it limps back to its lair and lies down there
			this.setMove(0);
			if (this.limp.there(level, this, this.home == null ? this.blockPosition() : this.home)) {
				this.entityData.set(DATA_LIMP, false);
				this.firstBlowAsleep = true;
				this.entityData.set(DATA_SLEEP, true);
				this.setTarget(null);
				this.playSound(SoundEvents.RAVAGER_AMBIENT, 1.0F, 0.4F);
			}
			return;
		}
		this.mind.tick(level, target);
		this.fight(level, target);
	}

	private void wake(final ServerLevel level) {
		if (!this.sleeping()) {
			return;
		}
		this.entityData.set(DATA_SLEEP, false);
		this.firstBlowAsleep = false;
		this.rage = RAGE_TIME;
		this.entityData.set(DATA_ANGRY, true);
		this.playSound(SoundEvents.RAVAGER_ROAR, 3.0F, 0.6F);
	}

	/** Whether it is still asleep from its last limp home (for the client game test). */
	public boolean sleptOff() {
		return this.firstBlowAsleep;
	}

	/** Strikes every living thing but itself within {@code reach} of a point: this much harm, and a shove away from it. */
	protected int strike(final ServerLevel level, final Vec3 centre, final double reach, final float damage, final double shove) {
		int hit = 0;
		for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(centre, centre).inflate(reach),
			e -> e != this && e.isAlive() && !(e instanceof GreatBeast) && e.position().distanceTo(centre) <= reach + e.getBbWidth())) {
			if (this.hit(level, victim, damage)) {
				Vec3 away = victim.position().subtract(centre).multiply(1.0, 0.0, 1.0);
				away = away.lengthSqr() < 1.0E-4 ? Vec3.ZERO : away.normalize().scale(shove);
				victim.push(away.x, Math.min(0.6, shove * 0.4), away.z);
				victim.syncVelocity = true;
				hit++;
			}
		}
		return hit;
	}

	/** A point ahead of it by this many blocks (at its size), at this height. */
	protected Vec3 ahead(final double forward, final double up) {
		return BeastPart.toWorld(this, new Vec3(0.0, up * this.size(), forward * this.size()));
	}

	// ── Death and the rewards ──────────────────────────────────────

	@Override
	public void die(final DamageSource source) {
		if (source.getEntity() instanceof ServerPlayer hunter) {
			this.dealt.merge(hunter.getUUID(), this.blowBefore, Float::sum);
		}
		super.die(source);
		this.mind.died();
		this.bar.removeAllPlayers();
		if (this.level() instanceof ServerLevel level) {
			HuntRewards.pay(level, this, this.dealt, this.getMaxHealth() * SHARE);
		}
	}

	@Override
	public void startSeenByPlayer(final ServerPlayer player) {
		super.startSeenByPlayer(player);
		this.bar.addPlayer(player);
	}

	@Override
	public void stopSeenByPlayer(final ServerPlayer player) {
		super.stopSeenByPlayer(player);
		this.bar.removePlayer(player);
	}

	@Override
	public void remove(final RemovalReason reason) {
		super.remove(reason);
		this.bar.removeAllPlayers();
	}

	@Override
	public boolean removeWhenFarAway(final double distance) {
		return false;
	}

	@Override
	public void aiStep() {
		super.aiStep();
		// a mistbitten beast trails dark mist, and its eyes burn red through it
		if (this.level().isClientSide() && this.mark() == BeastMark.MISTBITTEN && this.random.nextInt(2) == 0) {
			double spread = this.getBbWidth() * 0.6;
			this.level().addParticle(ParticleTypes.LARGE_SMOKE, this.getRandomX(spread), this.getRandomY(), this.getRandomZ(spread), 0.0, 0.02, 0.0);
			Vec3 eyes = this.ahead(this.length() * 0.45, this.getBbHeight() / this.size() * 0.8);
			this.level().addParticle(EYES, eyes.x, eyes.y, eyes.z, 0.0, 0.0, 0.0);
		}
	}

	/** Its length nose to tail now, in blocks (a block taken as a metre). */
	public double measured() {
		return this.length() * this.size();
	}

	/** Which crown its size earns: "gold_large", "gold_small", or null. */
	public @Nullable String crown() {
		float size = this.size();
		return size >= GOLD_LARGE ? "gold_large" : size <= GOLD_SMALL ? "gold_small" : null;
	}

	@Override
	protected void addAdditionalSaveData(final ValueOutput output) {
		super.addAdditionalSaveData(output);
		if (this.home != null) {
			output.putLong("home", this.home.asLong());
		}
		output.putInt("broken", this.entityData.get(DATA_BROKEN));
		output.putBoolean("limping", this.limping());
		output.putBoolean("sleeping", this.sleeping());
		output.putBoolean("roused", this.roused);
		output.putInt("mark", this.entityData.get(DATA_MARK));
		output.store("dealt", HuntRewards.SHARES, this.dealt);
		for (int i = 0; i < this.wear.length; i++) {
			output.putFloat("wear_" + i, this.wear[i]);
		}
	}

	@Override
	protected void readAdditionalSaveData(final ValueInput input) {
		super.readAdditionalSaveData(input);
		long home = input.getLongOr("home", Long.MIN_VALUE);
		this.home = home == Long.MIN_VALUE ? null : BlockPos.of(home);
		this.entityData.set(DATA_BROKEN, input.getIntOr("broken", 0));
		this.entityData.set(DATA_LIMP, input.getBooleanOr("limping", false));
		input.read("dealt", HuntRewards.SHARES).ifPresent(this.dealt::putAll);
		this.entityData.set(DATA_SLEEP, input.getBooleanOr("sleeping", false));
		this.roused = input.getBooleanOr("roused", false);
		this.entityData.set(DATA_ANGRY, this.getHealth() < this.getMaxHealth() * ANGRY_AT);
		this.entityData.set(DATA_MARK, input.getIntOr("mark", 0));
		this.named();
		this.wear = new float[this.parts().size()];
		for (int i = 0; i < this.wear.length; i++) {
			this.wear[i] = input.getFloatOr("wear_" + i, 0.0F);
		}
	}
}
