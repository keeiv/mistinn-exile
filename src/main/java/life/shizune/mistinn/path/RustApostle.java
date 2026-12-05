package life.shizune.mistinn.path;

import java.util.EnumSet;
import java.util.Set;
import java.util.UUID;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.story.StoryService;
import life.shizune.mistinn.weapon.WeaponMaterial;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 3412．鏽錨使徒: hunter No. 3412 as they were when no one moved them: fully trained, with no strange thoughts and no
 * clumsy hands. They have walked the whole story to the Mist Inn and come up the highland on the tribe's word to put
 * down a stitched thing that walks; to them it is a day's work. They fight the way they were taught: in a stance,
 * never still, circling at the edge of reach; in when there is an opening, with a string of blows done with whichever
 * branch of the station's arms fits the distance (changed in the hand without a pause), and out again; a swing at
 * them is rolled from, stepped past, or turned aside and answered. What they do next they decide as a hunter does,
 * from what they see and what they have learned of the one in front of them ({@link ApostleMind}). Every move is a
 * piece of choreography timed to the tick ({@link ApostleMove}). They talk to themself the whole time about dinner
 * and the girl they mean to speak to.
 * The thirteenth cannot win: what reaches them is a tenth of a blow, they never fall below a floor of their strength,
 * and when enough is enough they finish it with a draw-cut it does not see.
 */
public class RustApostle extends PathfinderMob {
	/** What a blow takes from them, of what it would take; the least of their health a blow leaves; health back each second. */
	public static final float TAKEN = 0.1F;
	public static final float FLOOR = 0.15F;
	public static final float MENDS = 1.0F;
	/** Ticks of the fight before they finish it, and the share of the thirteenth's strength left at which they do. */
	public static final int FIGHT = 3000;
	public static final float SPENT = 0.3F;
	/** Ticks between their mutterings. */
	public static final int MUTTER = 240;
	/** How many things they say to themself, round and round. */
	public static final int MUTTERINGS = 13;
	/** How near they come before they draw. */
	public static final double DRAWS_AT = 13.0;

	/** The move being run, as its index plus one (0: none), and the game time it began, for the client. */
	private static final EntityDataAccessor<Byte> DATA_MOVE = SynchedEntityData.defineId(RustApostle.class, EntityDataSerializers.BYTE);
	private static final EntityDataAccessor<Integer> DATA_MOVE_START = SynchedEntityData.defineId(RustApostle.class, EntityDataSerializers.INT);
	/** How far the body is thrown by the move in hand: told to those who watch, who draw it on its way themselves. */
	public static final EntityDataAccessor<org.joml.Vector3fc> DATA_LUNGE = SynchedEntityData.defineId(RustApostle.class, EntityDataSerializers.VECTOR3);
	/** Where a lunge was thrown from, as those who watch saw it; null when none is on its way. */
	public @Nullable Vec3 lungeFrom;
	/** Whether the blade is out, for the client: before it they carry it low. */
	private static final EntityDataAccessor<Boolean> DATA_DRAWN = SynchedEntityData.defineId(RustApostle.class, EntityDataSerializers.BOOLEAN);
	/** Whether this is the Helm, hunter No. 0001, the epic's last opponent, rather than 3412 (on either side). */
	private static final EntityDataAccessor<Boolean> DATA_HELM = SynchedEntityData.defineId(RustApostle.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Integer> DATA_FELT = SynchedEntityData.defineId(RustApostle.class, EntityDataSerializers.INT);
	/** What a blow takes from the Helm, of what it would take; the Helm's strength; how much bigger the Helm stands. */
	public static final float HELM_TAKEN = 0.6F;
	public static final double HELM_HEALTH = 1000.0;
	public static final double HELM_SCALE = 1.15;
	/** How many things the Helm says as it fights. */
	public static final int HELM_MUTTERINGS = 8;
	/** What a blow takes from them in a practice fight, of what it would take, and how many things they say in one. */
	public static final float SPAR_TAKEN = 0.8F;
	public static final int SPAR_MUTTERINGS = 6;
	/** How far the Helm looks for a hunter to fight. */
	private static final double HELM_SEES = 48.0;

	private @Nullable ApostleMove move;
	private int moveTicks;
	/** The blow waiting on a change of arms. */
	private @Nullable ApostleMove queued;
	private float lockedYaw;
	private final ApostleMind mind = new ApostleMind(this);
	private int fightTicks;
	private boolean drawn;
	private boolean serious;
	private boolean finishing;
	private int nextMutter = MUTTER;
	private @Nullable UUID quarry;
	final ApostleTerms terms = new ApostleTerms();
	/** Their six parts, kept in a fight between equals. */
	public final ApostleBody flesh = new ApostleBody();
	public final ApostleMedic medic = new ApostleMedic(this);
	/** Ticks left before they are gone, once the work is done; -1 while it is not. */
	private int leaving = -1;
	private final ServerBossEvent bar = new ServerBossEvent(UUID.randomUUID(), Component.translatable("entity.mistinn.rust_apostle"),
		BossEvent.BossBarColor.WHITE, BossEvent.BossBarOverlay.PROGRESS);

	/** For tests: the branches they have struck with, the moves they have made, how many things they have said, their rolls and guards. */
	public final Set<WeaponStyle> struckWith = EnumSet.noneOf(WeaponStyle.class);
	public final Set<ApostleMove> done = EnumSet.noneOf(ApostleMove.class);
	public int muttered;
	public int rolled;
	public int guarded;

	public RustApostle(final EntityType<? extends RustApostle> type, final Level level) {
		super(type, level);
		this.setPersistenceRequired();
		this.xpReward = 0;
		this.arm(WeaponStyle.SLASH);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Monster.createMonsterAttributes()
			.add(Attributes.MAX_HEALTH, 400.0)
			.add(Attributes.MOVEMENT_SPEED, 0.33)
			.add(Attributes.FOLLOW_RANGE, 64.0)
			.add(Attributes.KNOCKBACK_RESISTANCE, 0.9)
			.add(Attributes.STEP_HEIGHT, 1.0);
	}

	@Override
	protected void defineSynchedData(final SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(DATA_MOVE, (byte) 0);
		builder.define(DATA_MOVE_START, 0);
		builder.define(DATA_LUNGE, new org.joml.Vector3f());
		builder.define(DATA_DRAWN, false);
		builder.define(DATA_HELM, false);
		builder.define(DATA_FELT, 0);
	}

	/** Whether this is the Helm (on either side). */
	public boolean helm() {
		return this.entityData.get(DATA_HELM);
	}

	/**
	 * Makes this the Helm: the first hunter, the anchor's voice, in the apostle's whole art and stronger, who means to win
	 * and can be brought down. It fights the nearest hunter, takes a part of each blow, and never lets anyone go.
	 */
	public void becomeHelm() {
		this.entityData.set(DATA_HELM, true);
		this.terms.fair(HELM_TAKEN, "epic_helm", HELM_MUTTERINGS, 0.5F);
		net.minecraft.world.entity.ai.attributes.AttributeInstance health = this.getAttribute(Attributes.MAX_HEALTH);
		if (health != null) {
			health.setBaseValue(HELM_HEALTH);
		}
		this.setHealth(this.getMaxHealth());
		net.minecraft.world.entity.ai.attributes.AttributeInstance scale = this.getAttribute(Attributes.SCALE);
		if (scale != null) {
			scale.setBaseValue(HELM_SCALE);
		}
		this.bar.setName(Component.translatable("entity.mistinn.helm"));
		this.bar.setColor(BossEvent.BossBarColor.RED);
	}

	@Override
	protected void addAdditionalSaveData(final net.minecraft.world.level.storage.ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putBoolean("helm", this.helm());
	}

	@Override
	protected void readAdditionalSaveData(final net.minecraft.world.level.storage.ValueInput input) {
		super.readAdditionalSaveData(input);
		if (input.getBooleanOr("helm", false)) {
			this.becomeHelm();
		}
	}

	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(0, new FloatGoal(this));
	}

	/** The move they are in (on either side), or null between moves. */
	public @Nullable ApostleMove move() {
		if (!this.level().isClientSide()) {
			return this.move;
		}
		int index = this.entityData.get(DATA_MOVE) - 1;
		return index >= 0 && index < ApostleMove.values().length ? ApostleMove.values()[index] : null;
	}

	private void draw() {
		this.drawn = true;
		this.entityData.set(DATA_DRAWN, true);
	}

	/** Whether the blade is out (on either side). */
	public boolean drawn() {
		return this.level().isClientSide() ? this.entityData.get(DATA_DRAWN) : this.drawn;
	}

	/** The game time the move began, as the client was told. */
	public int moveStart() {
		return this.entityData.get(DATA_MOVE_START);
	}

	/** Which of their wounds they feel, as the client was told ({@link ApostleBody#felt}). */
	public int felt() {
		return this.entityData.get(DATA_FELT);
	}

	@Override
	public void onSyncedDataUpdated(final EntityDataAccessor<?> key) {
		super.onSyncedDataUpdated(key);
		if (DATA_LUNGE.equals(key)) {
			this.lungeFrom = this.entityData.get(DATA_LUNGE).lengthSquared() > 0.0F ? this.position() : null;
		}
	}

	/** The branch in hand. */
	public @Nullable WeaponStyle held() {
		return WeaponStyle.of(this.getMainHandItem());
	}

	/** Takes the branch in hand: the best of the station's arms. */
	private void arm(final WeaponStyle branch) {
		java.util.Map<WeaponMaterial, net.minecraft.world.item.Item> weapons = MistinnItems.WEAPONS.get(branch);
		ItemStack weapon = weapons == null ? ItemStack.EMPTY : new ItemStack(weapons.get(WeaponMaterial.NETHERITE));
		this.setItemSlot(EquipmentSlot.MAINHAND, weapon);
		this.setDropChance(EquipmentSlot.MAINHAND, 0.0F);
	}

	/**
	 * Makes this a practice fight between equals, met in a hunter's own head: they take this share of a blow, can be
	 * brought down, turn earnest under this share of their health, say their own few things, and stand blade out.
	 */
	public void spar(final ServerPlayer hunter, final float share, final float earnest, final life.shizune.mistinn.hardship.Ferocity fierce) {
		this.terms.fair(share, "apostle_duel", SPAR_MUTTERINGS, earnest);
		this.mind.temper(fierce);
		this.flesh.wake(this);
		this.medic.wake(share);
		this.hunt(hunter);
		this.draw();
	}

	/** The thing they were sent for. */
	public void hunt(final ServerPlayer target) {
		this.quarry = target.getUUID();
	}

	/** Whether this is the thing they were sent for. */
	public boolean hunts(final net.minecraft.world.entity.player.Player player) {
		return player.getUUID().equals(this.quarry);
	}

	private @Nullable ServerPlayer quarry() {
		if (!(this.level() instanceof ServerLevel level)) {
			return null;
		}
		if (this.helm() && (this.quarry == null || !(level.getServer().getPlayerList().getPlayer(this.quarry) instanceof ServerPlayer kept)
			|| !kept.isAlive() || kept.isSpectator() || kept.distanceToSqr(this) > HELM_SEES * HELM_SEES)) {
			ServerPlayer nearest = level.getNearestPlayer(this.getX(), this.getY(), this.getZ(), HELM_SEES,
				p -> p instanceof ServerPlayer s && s.isAlive() && !s.isSpectator() && !s.isCreative()) instanceof ServerPlayer s ? s : null;
			this.quarry = nearest == null ? null : nearest.getUUID();
		}
		if (this.quarry == null) {
			return null;
		}
		return level.getServer().getPlayerList().getPlayer(this.quarry) instanceof ServerPlayer player && player.isAlive() && !player.isSpectator()
			? player : null;
	}

	// ── Taking blows ──────────────────────────────────────────────

	@Override
	public boolean hurtServer(final ServerLevel level, final DamageSource source, final float amount) {
		if (source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) {
			return super.hurtServer(level, source, amount);
		}
		// mid-roll, the blow passes through
		if (this.move != null && this.move.immune(this.moveTicks)) {
			return false;
		}
		// a raised guard turns a blow from in front aside, and they answer at once
		if (this.move == ApostleMove.GUARD && source.getEntity() instanceof ServerPlayer hitter && this.inFront(hitter)) {
			ApostleTerms.turnedAside(level, this, hitter);
			this.begin(ApostleMove.RIPOSTE);
			return false;
		}
		// on the Helm's terms or a practice fight's they can be brought down; sent for the thing they do not go down:
		// no blow takes them below a floor of their strength, whatever it does
		float room = this.terms.mortal ? Float.MAX_VALUE : this.getHealth() - this.getMaxHealth() * FLOOR;
		if (room <= 0.0F) {
			return false;
		}
		boolean hit = super.hurtServer(level, source, Math.min(amount * this.terms.taken, room));
		if (!this.terms.mortal && this.getHealth() < this.getMaxHealth() * FLOOR) {
			this.setHealth(this.getMaxHealth() * FLOOR);
		}
		if (!this.serious && this.isAlive() && this.getHealth() < this.getMaxHealth() * this.terms.earnest) {
			this.serious = true;
			this.say(this.terms.serious());
		}
		return hit;
	}

	@Override
	protected void actuallyHurt(final ServerLevel level, final DamageSource source, final float amount) {
		float before = this.getHealth();
		super.actuallyHurt(level, source, amount);
		// what the blow took from them is taken from the body, where it fell
		this.flesh.took(this, source, before - this.getHealth());
		this.medic.struck(before - this.getHealth());
	}

	@Override
	public boolean isInvulnerableTo(final ServerLevel level, final DamageSource source) {
		return source.is(net.minecraft.tags.DamageTypeTags.IS_FALL) || source.is(net.minecraft.tags.DamageTypeTags.IS_DROWNING) || super.isInvulnerableTo(level, source);
	}

	private boolean inFront(final LivingEntity other) {
		Vec3 look = Vec3.directionFromRotation(0.0F, this.getYRot());
		Vec3 to = other.position().subtract(this.position()).multiply(1.0, 0.0, 1.0);
		return to.lengthSqr() > 1.0E-6 && look.dot(to.normalize()) > 0.2;
	}

	// ── Each tick ─────────────────────────────────────────────────

	@Override
	protected void customServerAiStep(final ServerLevel level) {
		super.customServerAiStep(level);
		ServerPlayer target = this.quarry();
		this.flesh.tick(this, level.getGameTime());
		this.entityData.set(DATA_FELT, this.flesh.felt(level.getGameTime()));
		this.bar.setProgress(this.getHealth() / this.getMaxHealth());
		if (target == null) {
			// the work done: the move in hand finished, then home, walking (the Helm stays on its crown)
			if (this.helm()) {
				this.getNavigation().stop();
				if (this.move != null) {
					this.run(level, null);
				}
				return;
			}
			if (this.move != null) {
				this.run(level, null);
			} else if (this.leaving > 0) {
				if (this.getNavigation().isDone()) {
					Vec3 away = this.position().add(Vec3.directionFromRotation(0.0F, this.getYRot()).scale(24.0));
					this.getNavigation().moveTo(away.x, away.y, away.z, 0.9);
				}
				if (--this.leaving == 0) {
					this.discard();
				}
			} else {
				this.getNavigation().stop();
			}
			return;
		}
		this.fightTicks++;
		this.mind.watch(level, target, this.serious);
		if (this.drawn && --this.nextMutter <= 0) {
			this.nextMutter = MUTTER + this.random.nextInt(80);
			this.mutter();
		}
		if (this.fightTicks % 20 == 0 && !this.terms.mortal) {
			this.heal(MENDS);
		}
		this.getLookControl().setLookAt(target, 60.0F, 30.0F);
		// enough is enough
		if (!this.terms.mortal && this.drawn && !this.finishing && (this.fightTicks >= FIGHT || Thirteenth.spent(target))) {
			this.finishing = true;
			this.queued = null;
			this.say("apostle_finish");
			this.begin(ApostleMove.IAI);
		}
		if (this.move != null) {
			this.run(level, target);
			return;
		}
		double distance = this.distanceTo(target);
		this.face(target, 30.0F);
		if (!this.drawn) {
			// walked up calmly; at the edge of reach, the blade comes out
			if (distance <= DRAWS_AT) {
				this.draw();
				this.getNavigation().stop();
				this.begin(ApostleMove.DRAW);
			} else {
				this.getNavigation().moveTo(target, 0.95);
			}
			return;
		}
		// out of the way of a swing, a blow of their own, or the feet kept moving: as they read it
		ApostleMove next = this.mind.next(target, this.serious);
		if (next != null) {
			this.start(next);
		}
	}

	/** Begins a move, changing arms first if it is done with another branch. */
	private void start(final ApostleMove next) {
		if (next.style != null && next.style != this.held()) {
			this.queued = next;
			this.begin(ApostleMove.SWAP);
			return;
		}
		this.begin(next);
	}

	private void begin(final ApostleMove next) {
		this.move = next;
		this.moveTicks = 0;
		this.entityData.set(DATA_MOVE, (byte) (next.ordinal() + 1));
		this.entityData.set(DATA_MOVE_START, (int) this.level().getGameTime());
		this.entityData.set(DATA_LUNGE, new org.joml.Vector3f());
		this.lockedYaw = this.getYRot();
		this.getNavigation().stop();
		this.getMoveControl().strafe(0.0F, 0.0F);
		this.done.add(next);
		if (next.style != null) {
			this.arm(next.style);
		}
		this.mind.began(next, this.level().getGameTime());
		switch (next) {
			case ROLL_LEFT, ROLL_RIGHT -> this.rolled++;
			case GUARD -> this.guarded++;
			default -> {
			}
		}
	}

	/** Turns toward the thing, no faster than {@code step} degrees a tick. */
	private void face(final LivingEntity target, final float step) {
		float yaw = (float) Math.toDegrees(Math.atan2(-(target.getX() - this.getX()), target.getZ() - this.getZ()));
		this.hold(Mth.approachDegrees(this.getYRot(), yaw, step));
	}

	void hold(final float yaw) {
		this.setYRot(yaw);
		this.yBodyRot = yaw;
		this.yHeadRot = yaw;
	}

	/** One tick of the move in hand. */
	private void run(final ServerLevel level, final @Nullable ServerPlayer target) {
		ApostleMove current = this.move;
		int t = this.moveTicks;
		// until the move commits they follow the thing; after it, where they meant is where it goes
		if (t < current.lock && target != null) {
			this.face(target, 40.0F);
			this.lockedYaw = this.getYRot();
		} else {
			this.hold(this.lockedYaw);
		}
		Vec3 forward = Vec3.directionFromRotation(0.0F, this.lockedYaw);
		Vec3 right = new Vec3(-forward.z, 0.0, forward.x);
		for (ApostleMove.Impulse impulse : current.impulses) {
			if (impulse.tick() == t) {
				Vec3 push = forward.scale(impulse.forward()).add(right.scale(impulse.side()));
				this.setDeltaMovement(push.x, impulse.up() > 0.0 ? impulse.up() : this.getDeltaMovement().y, push.z);
				this.syncVelocity = true;
			}
		}
		if (this.medic.run(target, current, t, this.mind.seen())) {
			this.begin(ApostleMove.TREAT_BROKEN);
			return;
		}
		ApostleActs.sounds(level, this, current, t);
		if (current == ApostleMove.SWAP && t == ApostleMove.SWAP_AT && this.queued != null && this.queued.style != null) {
			this.arm(this.queued.style);
		} else if (current == ApostleMove.LEAP_CLEAVE) {
			ApostleActs.leap(level, this, target, t, forward);
		} else if (current == ApostleMove.IAI && target != null) {
			this.lockedYaw = ApostleActs.iai(level, this, target, t, this.lockedYaw);
		}
		for (ApostleMove.Hit hit : current.hits) {
			if (hit.tick() == t) {
				this.strike(level, target, hit, forward);
			}
		}
		if (++this.moveTicks >= current.length) {
			this.end(current);
		}
	}

	private void end(final ApostleMove finished) {
		this.move = null;
		this.entityData.set(DATA_MOVE, (byte) 0);
		if (this.queued != null && finished == ApostleMove.SWAP) {
			ApostleMove next = this.queued;
			this.queued = null;
			this.begin(next);
			return;
		}
		// on them again, out again, or a flick of the blade: by how the blow went
		ApostleMove tended = this.medic.then(finished, this.quarry());
		ApostleMove then = tended != null ? tended : this.mind.after(finished, this.serious, this.held() == WeaponStyle.SLASH);
		if (then != null) {
			this.begin(then);
		}
	}

	/** A blow lands, or misses: the sound and the cut in the air either way. */
	private void strike(final ServerLevel level, final @Nullable ServerPlayer target, final ApostleMove.Hit hit, final Vec3 forward) {
		WeaponStyle style = this.held();
		if (style != null && (this.move == null || !this.move.floors())) {
			this.struckWith.add(style);
			level.playSound(null, this.blockPosition(), style.swingSound(), SoundSource.HOSTILE, 1.0F, 0.95F + this.random.nextFloat() * 0.1F);
		}
		if (this.move == null || !this.move.floors()) {
			ApostleActs.sweep(level, this, hit.arc(), forward);
		}
		boolean found = target != null && ApostleActs.covers(this, target, hit.reach(), hit.arc(), forward)
			&& this.land(level, target, hit.damage(), hit.knockback(), hit.pull());
		this.mind.cut(found);
		if (found && this.move != null) {
			this.medic.landed(target, this.move, this.moveTicks);
		}
	}

	boolean land(final ServerLevel level, final ServerPlayer target, final float damage, final double knockback, final double pull) {
		boolean hurt = target.hurtServer(level, this.damageSources().mobAttack(this), damage * (this.serious ? 1.25F : 1.0F) * this.flesh.hurt().power());
		Vec3 away = target.position().subtract(this.position()).multiply(1.0, 0.0, 1.0);
		away = away.lengthSqr() < 1.0E-4 ? Vec3.directionFromRotation(0.0F, this.getYRot()) : away.normalize();
		if (knockback > 0.0) {
			target.setDeltaMovement(away.x * knockback, 0.3, away.z * knockback);
			target.syncVelocity = true;
		} else if (pull > 0.0) {
			target.setDeltaMovement(-away.x * pull, 0.1, -away.z * pull);
			target.syncVelocity = true;
		}
		return hurt;
	}

	// ── Words ─────────────────────────────────────────────────────

	/** One more thing they say to themself; all of them before any again. */
	private void mutter() {
		this.say(this.terms.mutter(this.random));
		this.muttered++;
	}

	/** Says a line, under the screen, to everyone near. */
	public void say(final String sequence) {
		if (this.level() instanceof ServerLevel level) {
			for (ServerPlayer player : level.getPlayers(p -> p.distanceToSqr(this) < 64.0 * 64.0)) {
				ServerPlayNetworking.send(player, new StoryService.LinesPayload(sequence, -1, ""));
			}
		}
	}

	// ── The bar ───────────────────────────────────────────────────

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
	public boolean removeWhenFarAway(final double distance) {
		return false;
	}

	/** The work is done: the move in hand finished, they turn for home and are gone in a while. */
	public void goHome() {
		this.quarry = null;
		this.leaving = 160;
		this.bar.removeAllPlayers();
	}

	/** Test hook: finish it now. */
	public void finishNow() {
		this.fightTicks = FIGHT;
		this.draw();
	}

	/** Test hook: run this move now, its arms taken up at once. */
	public void perform(final ApostleMove next) {
		this.draw();
		this.queued = null;
		this.begin(next);
	}

	/** Test hook: hold off choosing anything for a while. */
	public void rest(final int ticks) {
		this.mind.rest(ticks);
	}
}
