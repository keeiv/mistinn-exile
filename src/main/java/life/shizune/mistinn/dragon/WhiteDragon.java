package life.shizune.mistinn.dragon;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import life.shizune.mistinn.body.Blows;
import life.shizune.mistinn.hunt.BeastPart;
import life.shizune.mistinn.hunt.Frenzy;
import life.shizune.mistinn.hunt.HuntRewards;
import life.shizune.mistinn.living.Body;
import life.shizune.mistinn.living.Build;
import life.shizune.mistinn.living.Channel;
import life.shizune.mistinn.living.Clip;
import life.shizune.mistinn.living.LivingBeast;
import life.shizune.mistinn.living.Skeleton;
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
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 米亞波雷斯: a white dragon crusted with salt, and the blue lamps it keeps about it on threads. It is met on the duel
 * ground and nowhere else. What it does is in {@link DragonMove}, what its body strikes in {@link DragonBlows}, what has been done to it in
 * {@link DragonWounds}, and its lamps are kept by {@link DragonFires}.
 */
public final class WhiteDragon extends LivingBeast {
	private static final EntityDataAccessor<Integer> DATA_PHASE = SynchedEntityData.defineId(WhiteDragon.class, EntityDataSerializers.INT);
	/** What each of its ten lamps is about, three bits each: see {@link #lampState}. Past those, whether a bite of somebody warms it. */
	private static final EntityDataAccessor<Integer> DATA_LAMPS = SynchedEntityData.defineId(WhiteDragon.class, EntityDataSerializers.INT);
	/** Past the bits for its quarters: whether the horn it has lost is the left one. */
	static final int LEFT_HORN = DragonQuarter.values().length;
	private static final int FED = 1 << DragonLamp.COUNT * 3;
	/** How long it lies once a leg has gone from under it, or once it has been brought out of the air. */
	private static final int LIES = 52;
	private static final int LIES_SHOT = 78;
	/** How long two blows of the same hand have to be apart to be told apart, as the game has it for all of them together. */
	private static final int GRACE = 10;

	/** The last blow of somebody's that landed on it. */
	private record Landed(int tick, float amount) {
	}

	private final DragonWounds wounds = new DragonWounds(this);
	private final DragonFeeling feels = new DragonFeeling(this);
	private final DragonFires fires = new DragonFires(this);
	private final DragonBlows blows = new DragonBlows(this);
	private final DragonNoise noise = new DragonNoise(this);
	private final DragonWill will = new DragonWill(this);
	private final Map<UUID, Landed> landed = new HashMap<>();
	private int @Nullable [] follows;
	private int @Nullable [] ties;
	/** The quarter a blow that came by a lamp is dealt to, while it is dealt, and whether it is told in full. */
	private @Nullable DragonQuarter meant;
	private boolean whole;
	private int lies = LIES;

	public WhiteDragon(final EntityType<? extends WhiteDragon> type, final Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Monster.createMonsterAttributes()
			.add(Attributes.MAX_HEALTH, 1200.0)
			.add(Attributes.ARMOR, 0.0)
			.add(Attributes.ATTACK_DAMAGE, 12.0)
			.add(Attributes.MOVEMENT_SPEED, 0.24)
			.add(Attributes.FOLLOW_RANGE, 96.0)
			.add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
			.add(Attributes.STEP_HEIGHT, 1.6);
	}

	@Override
	protected void defineSynchedData(final SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(DATA_PHASE, 0);
		builder.define(DATA_LAMPS, 0);
	}

	/** It goes by its own mind and nothing the game has for one. */
	@Override
	protected void registerGoals() {
	}

	// ── What it is made of ─────────────────────────────────────────

	@Override
	protected Build build() {
		return Build.DRAGON;
	}

	@Override
	protected String frame() {
		return "dragon";
	}

	@Override
	protected @Nullable Clip clip(final int move) {
		return DragonMove.of(move).clip;
	}

	@Override
	protected List<BeastPart> resting() {
		return DragonQuarter.PARTS;
	}

	@Override
	protected int[] follows(final Skeleton bones) {
		if (this.follows == null) {
			this.follows = DragonQuarter.bones(bones);
		}
		return this.follows;
	}

	@Override
	protected double length() {
		return 34.0;
	}

	/** It is only ever met on the duel ground, and there is nothing to be had of it. */
	@Override
	protected List<HuntRewards.Reward> rewards() {
		return List.of();
	}

	@Override
	public String hide() {
		return "white_dragon";
	}

	@Override
	public String paint() {
		return this.phase() == DragonPhase.DARK || this.phase() == DragonPhase.LAST ? "white_dragon_cold" : "white_dragon";
	}

	@Override
	public String glow() {
		return "white_dragon_glow";
	}

	@Override
	public void lamps(final float partial, final float[] into) {
		DragonLooks.lamps(this, partial, into);
	}

	@Override
	public long groups() {
		return DragonLooks.groups(this);
	}

	@Override
	public float reach() {
		return 27.0F;
	}

	@Override
	public float shade() {
		return 7.0F;
	}

	// ── What it is doing ───────────────────────────────────────────

	public DragonMove doing() {
		return DragonMove.of(this.move());
	}

	/** Sets it to a move from its beginning. */
	public void perform(final DragonMove move) {
		if (move == DragonMove.DROP || move == DragonMove.LAND || move == DragonMove.SHOT_LEFT || move == DragonMove.SHOT_RIGHT) {
			this.fires.flies();
		}
		this.setMove(move.ordinal());
		this.moveTimer = move.clip != null && move.clip.round ? this.lies : move.ticks();
	}

	/** What follows a move that has run its length. */
	private void after(final DragonMove was) {
		this.flying = was == DragonMove.TAKE_OFF || this.flying && was != DragonMove.DROP && was != DragonMove.LAND && !was.down()
			&& was != DragonMove.SHOT_LEFT && was != DragonMove.SHOT_RIGHT;
		switch (was) {
			case FALL_LEFT, SHOT_LEFT -> {
				this.lies = was == DragonMove.FALL_LEFT ? LIES : LIES_SHOT;
				this.perform(DragonMove.DOWN_LEFT);
			}
			case FALL_RIGHT, SHOT_RIGHT -> {
				this.lies = was == DragonMove.FALL_RIGHT ? LIES : LIES_SHOT;
				this.perform(DragonMove.DOWN_RIGHT);
			}
			case DOWN_LEFT -> this.perform(DragonMove.UP_LEFT);
			case DOWN_RIGHT -> this.perform(DragonMove.UP_RIGHT);
			default -> this.perform(DragonMove.NONE);
		}
	}

	public DragonPhase phase() {
		return DragonPhase.of(this.entityData.get(DATA_PHASE));
	}

	void phase(final DragonPhase phase) {
		this.entityData.set(DATA_PHASE, phase.ordinal());
	}

	/** Test hook: it is at this stretch of the fight, whatever its health says. */
	public void fate(final DragonPhase phase) {
		this.phase(phase);
	}

	/** Lights lamps about it until it has this many. */
	public void light(final int upTo) {
		if (this.level() instanceof ServerLevel level) {
			this.fires.light(level, upTo);
		}
	}

	/** Lets one of its lamps go at somebody; whether there was one there to let go. */
	public boolean sends(final DragonLamp lamp, final LivingEntity to) {
		return this.will.peril.send(lamp, to, 1.0);
	}

	/** Whether it is off the ground on its wings. */
	public boolean aloft() {
		return this.flying || this.doing() == DragonMove.TAKE_OFF && this.moment() > 1.0F;
	}

	public DragonFires fires() {
		return this.fires;
	}

	DragonWounds wounds() {
		return this.wounds;
	}

	// ── Each tick ──────────────────────────────────────────────────

	@Override
	protected void customServerAiStep(final ServerLevel level) {
		if (this.tickCount <= 1 || this.doing() != DragonMove.NONE) {
			// what turns it now is the move and not its feet
			this.heading = this.getYRot();
			this.pace = 0.0F;
		}
		this.fires.tick();
		if (this.doing() != DragonMove.NONE && --this.moveTimer <= 0) {
			this.after(this.doing());
		}
		this.will.tick(level);
	}

	DragonWill will() {
		return this.will;
	}

	/** Has it fight: how many ticks late it sees, how many moves ahead it looks, and how long it rests beside what is usual. */
	public void rouse(final int sight, final int ahead, final float rests) {
		this.will.mind.rouse(sight, ahead, rests);
	}

	/** What it means to do with its feet while no move has them. */
	void walks(final float fast, final float toward, final boolean hurry) {
		this.pace = fast;
		this.heading = toward;
		this.haste = hurry;
	}

	@Override
	protected float nimble() {
		return this.flying || this.pace > 4.0F ? super.nimble() : 1.45F;
	}

	/** How far what it does now carries it, and how far to the side and round, beside what it usually would. */
	void goes(final float ahead, final float round) {
		this.stride = ahead;
		this.swing = round;
	}

	@Override
	protected void fight(final ServerLevel level, final @Nullable LivingEntity target) {
		// its own mind has it, not the beasts'
	}

	@Override
	protected void carry(final Body now) {
		float low = this.isAlive() ? 1.0F : 0.0F;
		now.bearing[Channel.HEAD_Y.ordinal()] = DragonReach.LOW * low;
		now.bearing[Channel.HEAD_Z.ordinal()] = DragonReach.FORWARD * low;
		now.breaths = !this.isAlive() ? 3.0F : this.phase() == DragonPhase.LAST ? 22.0F : 12.0F + this.phase().ordinal() * 2.5F;
	}

	@Override
	protected void stepped(final Body now) {
		if (this.level().isClientSide()) {
			this.noise.step(now);
		}
	}

	@Override
	protected void swept(final ServerLevel level, final Body now) {
		this.blows.step(level, now);
	}

	void shaken(final float hard) {
		this.shakes(hard);
	}

	@Override
	public double felt() {
		return 64.0;
	}

	// ── Its lamps, where they hang ─────────────────────────────────

	/** Where a lamp's thread is made fast. */
	public Vec3 lampTied(final DragonLamp lamp) {
		if (this.ties == null) {
			this.ties = new int[DragonLamp.COUNT];
			for (DragonLamp each : DragonLamp.values()) {
				this.ties[each.ordinal()] = this.body().pose.bones.find(each.bone);
			}
		}
		return this.where(this.ties[lamp.ordinal()], lamp.tied);
	}

	/** Where a lamp would hang if nothing moved it. */
	Vec3 lampHome(final DragonLamp lamp, final int tick) {
		float yaw = this.getYRot() * Mth.DEG_TO_RAD;
		float scale = this.getScale();
		double sin = Mth.sin(yaw);
		double cos = Mth.cos(yaw);
		double beat = tick * 0.071 + lamp.ordinal() * 1.9;
		double x = lamp.off.x() + Math.sin(beat * 0.7) * 0.16;
		double y = lamp.off.y() + Math.sin(beat) * 0.2;
		double z = lamp.off.z() + Math.cos(beat * 0.6) * 0.16;
		return this.lampTied(lamp).add((x * cos - z * sin) * scale, y * scale, (x * sin + z * cos) * scale);
	}

	void tellLamps(final int told) {
		this.entityData.set(DATA_LAMPS, told | (this.will.deeds.fed() ? FED : 0));
	}

	/** Whether a bite of somebody warms it still. */
	public boolean fed() {
		return (this.entityData.get(DATA_LAMPS) & FED) != 0;
	}

	/** How long ago that went down its throat, in seconds, where it is seen; less than nothing if it has not. */
	float fedFor(final float partial) {
		return this.noise.fedFor(partial);
	}

	/** What a lamp of its is about: 0 none, 1 hanging, 2 swelling, 3 on its way, 4 on the ground, 5 in its teeth, 6 lying in wait. */
	public int lampState(final DragonLamp lamp) {
		return this.entityData.get(DATA_LAMPS) >> lamp.ordinal() * 3 & 7;
	}

	/** How many lamps are left to it, wherever they are. */
	public int lampsLeft() {
		int told = this.entityData.get(DATA_LAMPS);
		int count = 0;
		for (int i = 0; i < DragonLamp.COUNT; i++) {
			count += (told >> i * 3 & 7) == 0 ? 0 : 1;
		}
		return count;
	}

	/** The middle of whichever of its parts lies nearest to this way from here. */
	Vec3 nearestPart(final Vec3 from, final Vec3 way) {
		Vec3 best = this.position().add(0.0, 4.0, 0.0);
		double most = -2.0;
		for (AABB part : this.spread()) {
			double dot = part.getCenter().subtract(from).normalize().dot(way);
			if (dot > most) {
				most = dot;
				best = part.getCenter();
			}
		}
		return best;
	}

	/** Its last lamp is gone. */
	void emptied() {
		if (this.isAlive()) {
			this.will.turns.emptied();
		}
	}

	/** Somebody has struck a lamp back at it. */
	void turnedBack(final LivingEntity by, final DragonQuarter from) {
		this.will.mind.turnedBack(by, from);
	}

	/** Struck out of the air by its own lamps. */
	void shotDown(final DragonQuarter by) {
		this.perform(by == DragonQuarter.WING_RIGHT || by == DragonQuarter.FORE_RIGHT ? DragonMove.SHOT_RIGHT : DragonMove.SHOT_LEFT);
	}

	// ── What it does to others ─────────────────────────────────────

	/** Strikes somebody as hard as this, from here; whether they were hurt. */
	boolean strikes(final ServerLevel level, final LivingEntity victim, final float harm, final Vec3 from) {
		this.blowFrom = from;
		return this.hit(level, victim, harm);
	}

	/** Its weight, come down here, is felt by somebody as hard as this; whether they were hurt. */
	boolean crushes(final ServerLevel level, final LivingEntity victim, final float harm, final Vec3 at) {
		this.blowFrom = at;
		return Blows.hurt(level, victim, this.damageSources().mobAttack(this), harm * this.mark().power * Frenzy.power(this), true);
	}

	/** Something of its has hurt somebody. */
	void harmed(final LivingEntity victim) {
		this.will.mind.harmed(victim);
	}

	// ── What is done to it ─────────────────────────────────────────

	@Override
	protected float resist(final DamageSource source, final @Nullable BeastPart part) {
		return this.whole || part == null ? 1.0F : this.wounds.tells(DragonQuarter.of(part));
	}

	@Override
	protected @Nullable BeastPart struck(final DamageSource source) {
		if (this.meant != null) {
			for (BeastPart part : this.parts()) {
				if (DragonQuarter.of(part) == this.meant) {
					return part;
				}
			}
		}
		return super.struck(source);
	}

	DragonQuarter quarterAt(final Vec3 at) {
		BeastPart part = BeastPart.struck(this, this.size(), this.parts(), null, null, at);
		return part == null ? DragonQuarter.CHEST : DragonQuarter.of(part);
	}

	/**
	 * Each hand that strikes it has a grace of its own. The game keeps one for them all, and a flurry from one hunter would
	 * swallow whatever the one beside them does.
	 */
	@Override
	public boolean hurtServer(final ServerLevel level, final DamageSource source, final float amount) {
		Entity by = source.getEntity();
		UUID who = by == null ? this.getUUID() : by.getUUID();
		if (this.damageCooldownTime > GRACE) {
			Landed before = this.landed.get(who);
			if (before == null || this.tickCount - before.tick() >= GRACE) {
				this.damageCooldownTime = 0;
			} else {
				this.lastHurt = before.amount();
			}
		}
		boolean hurt = super.hurtServer(level, source, amount);
		if (hurt && !this.whole) {
			this.landed.put(who, new Landed(this.tickCount, this.lastHurt));
		}
		return hurt;
	}

	/** A blow that came to one of its lamps, dealt to the quarter the lamp is tied to. */
	public void struckAt(final ServerLevel level, final DamageSource source, final DragonQuarter quarter, final float amount) {
		this.meant = quarter;
		this.hurtServer(level, source, amount);
		this.meant = null;
	}

	/** Takes this share of its health for a lamp put out, or brought back to it, whatever else has just struck it. */
	void burnt(final ServerLevel level, final GhostFire fire, final @Nullable LivingEntity by, final DragonQuarter quarter, final float share) {
		int grace = this.damageCooldownTime;
		float last = this.lastHurt;
		this.meant = quarter;
		this.whole = true;
		Blows.again(level, this, this.damageSources().indirectMagic(fire, by), this.getMaxHealth() * share);
		this.whole = false;
		this.meant = null;
		this.damageCooldownTime = grace;
		this.lastHurt = last;
	}

	@Override
	protected void partBlow(final ServerLevel level, final BeastPart part, final float amount) {
		this.wounds.take(DragonQuarter.of(part), amount);
	}

	@Override
	protected void wounded(final ServerLevel level, final DamageSource source, final @Nullable BeastPart part, final float harm) {
		if (part != null && !(source.getEntity() instanceof ServerPlayer)) {
			this.wounds.take(DragonQuarter.of(part), harm);
		}
		if (source.getDirectEntity() != null) {
			this.feels.took(part, source.getDirectEntity().position(), harm);
		}
	}

	@Override
	public void reel() {
		if (this.isAlive() && !this.aloft() && !this.doing().suffered()) {
			this.perform(DragonMove.STAGGER);
		}
	}

	@Override
	public boolean reeling() {
		return this.doing().suffered();
	}

	DragonFeeling feels() {
		return this.feels;
	}

	void loses(final int bit) {
		this.lose(bit);
	}

	public boolean broken(final DragonQuarter quarter) {
		return super.broken(quarter.ordinal());
	}

	@Override
	public boolean broken(final String id) {
		for (DragonQuarter quarter : DragonQuarter.values()) {
			if (quarter.id.equals(id)) {
				return this.broken(quarter);
			}
		}
		return false;
	}

	boolean lostLeftHorn() {
		return super.broken(LEFT_HORN);
	}

	// ── The end of it ──────────────────────────────────────────────

	@Override
	public void die(final DamageSource source) {
		super.die(source);
		if (this.level() instanceof ServerLevel) {
			this.fires.allOut();
			if (!this.doing().down()) {
				this.perform(this.feels.struckLeft() ? DragonMove.FALL_LEFT : DragonMove.FALL_RIGHT);
			}
		}
	}

	/** It lies where it fell until the ground it fell on is cleared. */
	@Override
	protected void tickDeath() {
		this.deathTime++;
		DragonMove move = this.doing();
		if (!this.level().isClientSide() && (move == DragonMove.FALL_LEFT || move == DragonMove.FALL_RIGHT) && this.moment() * 20.0F >= move.ticks()) {
			this.perform(move == DragonMove.FALL_LEFT ? DragonMove.DOWN_LEFT : DragonMove.DOWN_RIGHT);
		}
	}

	// ── What it is not ─────────────────────────────────────────────

	/** It has a frame of its own on the screen, and none of the game's. */
	@Override
	public void startSeenByPlayer(final ServerPlayer player) {
	}

	@Override
	public boolean isInWall() {
		return false;
	}

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return null;
	}

	@Override
	protected @Nullable SoundEvent getHurtSound(final DamageSource source) {
		return null;
	}

	@Override
	protected @Nullable SoundEvent getDeathSound() {
		return null;
	}
}
