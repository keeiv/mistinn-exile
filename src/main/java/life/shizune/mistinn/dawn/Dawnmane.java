package life.shizune.mistinn.dawn;

import java.util.List;
import life.shizune.mistinn.body.Blows;
import life.shizune.mistinn.hunt.BeastPart;
import life.shizune.mistinn.hunt.Firstborn;
import life.shizune.mistinn.hunt.GreatBeast;
import life.shizune.mistinn.hunt.HuntRewards;
import life.shizune.mistinn.hunt.Summons;
import life.shizune.mistinn.living.Body;
import life.shizune.mistinn.living.Build;
import life.shizune.mistinn.living.Carriage;
import life.shizune.mistinn.living.Clip;
import life.shizune.mistinn.living.Dress;
import life.shizune.mistinn.living.Hands;
import life.shizune.mistinn.living.LivingBeast;
import life.shizune.mistinn.living.Skeleton;
import life.shizune.mistinn.registry.HuntItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 煌龍狼, of the 祖龍種, which were here before any other beast was what it is. It hunts as a pack does, and there is one of it:
 * where the others would stand, stand the prints that it has left alight. What it does is in {@link DawnMove}, what its body
 * strikes in {@link DawnBlows}, what has been done to it in {@link DawnWounds}, the light in it in {@link DawnEmbers}, and what
 * it is after in {@link DawnWill}.
 */
public final class Dawnmane extends LivingBeast implements Firstborn {
	/** The name what is learned of a hunter is kept under. */
	static final String KIND = "dawnmane";
	/** How much light there is in it, and over that whether it has its mind on anybody. */
	private static final EntityDataAccessor<Integer> DATA_LIGHT = SynchedEntityData.defineId(Dawnmane.class, EntityDataSerializers.INT);
	private static final int MINDING = 1 << 8;
	/** How high up in the water it stands. */
	private static final EntityDataAccessor<Float> DATA_BORNE = SynchedEntityData.defineId(Dawnmane.class, EntityDataSerializers.FLOAT);
	/** The share of its health a visitor does not stay to lose. */
	private static final float STAYS_FOR = 0.75F;
	/** How long it lies once it has been brought down, in ticks. */
	private static final int LIES = 80;
	/** How long it lies where it has died, and is then no more than light. */
	private static final int LINGERS = 600;

	private final Summons summons = new Summons(this, STAYS_FOR, false);
	private final DawnWounds wounds = new DawnWounds(this);
	private final DawnEmbers embers = new DawnEmbers(this);
	private final DawnBlows blows = new DawnBlows(this);
	private final DawnNoise noise = new DawnNoise(this);
	private final DawnWill will = new DawnWill(this);
	private @Nullable Vec3 wasAt;

	public Dawnmane(final EntityType<? extends Dawnmane> type, final Level level) {
		super(type, level);
		this.xpReward = 600;
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Monster.createMonsterAttributes()
			.add(Attributes.MAX_HEALTH, 1040.0)
			.add(Attributes.ARMOR, 14.0)
			.add(Attributes.ATTACK_DAMAGE, 18.0)
			.add(Attributes.MOVEMENT_SPEED, 0.34)
			.add(Attributes.FOLLOW_RANGE, 72.0)
			.add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
			.add(Attributes.STEP_HEIGHT, 1.6);
	}

	@Override
	protected void defineSynchedData(final SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(DATA_LIGHT, 8);
		builder.define(DATA_BORNE, Float.POSITIVE_INFINITY);
	}

	/** It goes by its own mind and nothing the game has for one. */
	@Override
	protected void registerGoals() {
	}

	// ── Who it is here for ─────────────────────────────────────────

	@Override
	public GreatBeast beast() {
		return this;
	}

	@Override
	public Summons summons() {
		return this.summons;
	}

	@Override
	public Item keepsake() {
		return HuntItems.AZURE_BLOOM;
	}

	@Override
	public void awaits() {
		this.will.alone().calls();
	}

	@Override
	public void visits(final GreatBeast quarry, final boolean again) {
		this.summons.visits();
		this.will.errand().after(quarry);
	}

	// ── What it is made of ─────────────────────────────────────────

	@Override
	protected Build build() {
		return DawnFrame.BUILD;
	}

	@Override
	protected Carriage carriage() {
		return DawnFrame.HOLDS;
	}

	@Override
	protected Dress dress(final Skeleton bones) {
		return new DawnDress(bones);
	}

	@Override
	protected String frame() {
		return KIND;
	}

	@Override
	protected @Nullable Clip clip(final int move) {
		return DawnMove.of(move).clip();
	}

	@Override
	protected List<BeastPart> resting() {
		return DawnPart.PARTS;
	}

	@Override
	protected int[] follows(final Skeleton bones) {
		return DawnPart.bones(bones);
	}

	@Override
	protected Hands made() {
		return DawnPart.hands(this);
	}

	/** There is one of it, and it is the size it is. */
	@Override
	public void setSize(final float size) {
	}

	@Override
	protected double length() {
		return 29.0;
	}

	@Override
	protected List<HuntRewards.Reward> rewards() {
		return List.of();
	}

	@Override
	public String hide() {
		return KIND;
	}

	@Override
	public String glow() {
		return KIND + "_glow";
	}

	@Override
	public void lamps(final float partial, final float[] into) {
		DawnLooks.lamps(this, partial, into);
	}

	@Override
	public long groups() {
		return DawnLooks.groups(this);
	}

	@Override
	public float reach() {
		return 22.0F;
	}

	@Override
	public float shade() {
		return 5.4F;
	}

	// ── The light in it ────────────────────────────────────────────

	DawnEmbers embers() {
		return this.embers;
	}

	/** How much of it there is, in reaches of its body: six is all it can hold. */
	public float light() {
		return DawnEmbers.held(this.entityData.get(DATA_LIGHT));
	}

	/** Whether it is alight. */
	public boolean burning() {
		return DawnEmbers.burning(this.entityData.get(DATA_LIGHT));
	}

	/** Whether it has begun on somebody. */
	public boolean minding() {
		return (this.entityData.get(DATA_LIGHT) & MINDING) != 0;
	}

	/** Whether the ring over its head is closed. */
	boolean closed() {
		return DawnLooks.closed(this, this.doing(), this.moment());
	}

	/** Water bears it as the ground does, unless it has gone down through that after somebody. */
	@Override
	protected float borne() {
		return this.entityData.get(DATA_BORNE);
	}

	/** It is at this height that water bears it from now on. */
	void bears(final float height) {
		this.entityData.set(DATA_BORNE, height);
	}

	@Override
	protected double sinks(final float by) {
		double up = this.will.deep().rises();
		return Double.isNaN(up) ? super.sinks(by) : up;
	}

	@Override
	public boolean canBreatheUnderwater() {
		return true;
	}

	/** Which of its forepaws still leave a print: bit 0 for the left, bit 1 for the right. */
	int paws() {
		return (this.broken(DawnPart.LEFT_ARM) ? 0 : 1) | (this.broken(DawnPart.RIGHT_ARM) ? 0 : 2);
	}

	// ── What it is doing ───────────────────────────────────────────

	public DawnMove doing() {
		return DawnMove.of(this.move());
	}

	/** Sets it to a move from its beginning. */
	public void perform(final DawnMove move) {
		this.flying = false;
		this.plunges = this.borne() < 0.0F && Float.isInfinite(this.borne());
		if (move != DawnMove.RETURN) {
			this.will.prints().quiet();
		}
		this.setMove(move.ordinal());
		this.moveTimer = move == DawnMove.DOWN_LEFT || move == DawnMove.DOWN_RIGHT ? LIES : move.round() ? Integer.MAX_VALUE : move.ticks();
	}

	/** What follows a move that has run its length. */
	private void after(final DawnMove was) {
		boolean stoops = was == DawnMove.TREAD || was == DawnMove.DAYBREAK_RISE;
		if (stoops) {
			// how far down it comes goes by what there is to stop it
			this.will.deep().stoops(this.will.mind().foe());
		}
		this.perform(was.next());
		if (stoops) {
			this.will.stoops(this.doing());
		}
	}

	/** Whether it is on its way out. */
	boolean leaving() {
		return this.doing() == DawnMove.LEAVE;
	}

	/** Has it begin on whoever is there, without going about them first. */
	public void turns() {
		this.will.alone().turns();
	}

	@Override
	public void leave() {
		if (!this.leaving() && this.isAlive()) {
			this.setTarget(null);
			this.lookAt(null);
			this.will.over(false);
			this.perform(DawnMove.LEAVE);
		}
	}

	/** What it means to do with its feet while no move has them. */
	void walks(final float fast, final float toward, final boolean hurry) {
		this.pace = fast;
		this.heading = toward;
		this.haste = hurry;
	}

	/** How far what it does now carries it beside what it usually would, and how far round. */
	void goes(final float ahead, final float round) {
		this.stride = ahead;
		this.swing = round;
	}

	/** How fast it was going when it last ran into something, asked once. */
	float ranInto() {
		float fast = this.crashed;
		this.crashed = 0.0F;
		return fast;
	}

	@Override
	protected float nimble() {
		return this.pace > 6.0F ? 1.2F : 2.0F;
	}

	DawnWounds wounds() {
		return this.wounds;
	}

	DawnWill will() {
		return this.will;
	}

	DawnPrints prints() {
		return this.will.prints();
	}

	// ── Each tick ──────────────────────────────────────────────────

	@Override
	public void tick() {
		if (this.level() instanceof ServerLevel && this.leaving() && this.moment() > this.doing().clip().length - 0.15F) {
			this.discard();
			return;
		}
		if (this.level() instanceof ServerLevel && this.visiting() && this.repulsed()) {
			this.leave();
		}
		super.tick();
	}

	@Override
	protected void customServerAiStep(final ServerLevel level) {
		boolean steers = this.doing() == DawnMove.NONE || this.doing() == DawnMove.TREAD || this.doing() == DawnMove.DAYBREAK_RISE;
		if (this.tickCount <= 1 || !steers) {
			// what turns it now is the move and not its feet
			this.heading = this.getYRot();
			this.pace = 0.0F;
		}
		if (this.doing() != DawnMove.NONE && --this.moveTimer <= 0) {
			this.after(this.doing());
		}
		Vec3 at = this.position();
		this.embers.tick(this.wasAt == null || this.doing().suffered() ? 0.0 : at.subtract(this.wasAt).horizontalDistance() / this.getScale());
		this.wasAt = at;
		this.entityData.set(DATA_LIGHT, this.embers.told() | (this.getTarget() == null ? 0 : MINDING));
		this.bar.setVisible(this.minding());
		super.customServerAiStep(level);
	}

	/** It has nowhere to go to sleep it off, and has never been seen to try. */
	@Override
	protected boolean limps() {
		return false;
	}

	@Override
	protected void fight(final ServerLevel level, final @Nullable LivingEntity target) {
		if (!this.leaving()) {
			this.will.tick(level);
		}
	}

	@Override
	protected void carry(final Body now) {
		DawnLooks.bears(this, now, this.minding());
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
		return 56.0;
	}

	void sounds(final DawnSay what, final float pitch) {
		if (!this.isSilent()) {
			Vec3 at = this.where("chest");
			this.level().playSound(null, at.x, at.y, at.z, what.sound, SoundSource.HOSTILE, 1.0F, pitch);
		}
	}

	// ── What it does to others, and what is done to it ─────────────

	/** Strikes somebody as hard as this, from here; whether they were hurt. */
	boolean strikes(final ServerLevel level, final LivingEntity victim, final float harm, final Vec3 from, final boolean felt) {
		this.blowFrom = from;
		return felt ? Blows.hurt(level, victim, this.damageSources().mobAttack(this), harm, true) : this.hit(level, victim, harm);
	}

	/** Something of its has hurt somebody. */
	void harmed(final LivingEntity victim) {
		this.embers.landed();
		this.will.harmed(victim);
	}

	@Override
	public boolean hurtServer(final ServerLevel level, final DamageSource source, final float amount) {
		return !this.summons.bars(source) && !this.leaving() && super.hurtServer(level, source, this.summons.weighs(source, amount));
	}

	@Override
	public void setHealth(final float health) {
		// the game sets it once before any of this is made
		super.setHealth(this.summons == null ? health : this.summons.leaves(health));
	}

	@Override
	protected float resist(final DamageSource source, final @Nullable BeastPart part) {
		return part == null ? 1.0F : this.wounds.tells(DawnPart.of(part));
	}

	/** Its parts go by its own count of what has been done to them. */
	@Override
	protected void partBlow(final ServerLevel level, final BeastPart part, final float amount) {
	}

	@Override
	protected void wounded(final ServerLevel level, final DamageSource source, final @Nullable BeastPart part, final float harm) {
		this.wounds.struck(source, part, harm);
		this.will.wounded(source, harm);
	}

	/** Breaks one of its parts. */
	public void breaks(final DawnPart part) {
		this.wounds.breaks(part, this.where(switch (part) {
			case TAIL -> "blade";
			case LEFT_ARM -> "arm_l";
			case RIGHT_ARM -> "arm_r";
			case BODY -> "chest";
			default -> "head";
		}));
	}

	void loses(final DawnPart part) {
		this.lose(part.ordinal());
	}

	public boolean broken(final DawnPart part) {
		return super.broken(part.ordinal());
	}

	@Override
	public boolean broken(final String id) {
		return this.broken(DawnPart.named(id));
	}

	@Override
	public void reel() {
		if (this.isAlive() && !this.leaving() && !this.doing().high() && !this.doing().suffered()) {
			this.perform(DawnMove.STAGGER);
		}
	}

	@Override
	public boolean reeling() {
		return this.doing().suffered();
	}

	// ── The end of it ──────────────────────────────────────────────

	@Override
	public void die(final DamageSource source) {
		super.die(source);
		this.will.over(true);
		this.embers.gutter();
		if (this.level() instanceof ServerLevel && !this.doing().down()) {
			this.perform(DawnMove.DIES);
		}
	}

	/** It lies where it lay down for as long as anybody would want to stand there, and then what light was left in it goes up. */
	@Override
	protected void tickDeath() {
		this.deathTime++;
		if (!(this.level() instanceof ServerLevel level)) {
			return;
		}
		if (this.doing() != DawnMove.DIES && this.moment() * 20.0F >= this.doing().ticks()) {
			this.perform(this.doing() == DawnMove.FALL_RIGHT ? DawnMove.DOWN_RIGHT : DawnMove.DOWN_LEFT);
		}
		if (this.deathTime >= DawnMove.DIES.ticks() + LINGERS) {
			level.sendParticles(DawnPrint.LIGHT, this.getX(), this.getY() + 2.0, this.getZ(), 160, 4.0, 1.2, 6.0, 0.05);
			level.sendParticles(ParticleTypes.END_ROD, this.getX(), this.getY() + 2.0, this.getZ(), 60, 3.0, 1.0, 5.0, 0.03);
			this.remove(RemovalReason.KILLED);
		}
	}

	@Override
	public void remove(final RemovalReason reason) {
		super.remove(reason);
		if (this.level() instanceof ServerLevel level) {
			this.will.prints().crumble(level);
		}
	}

	// ── What it is not ─────────────────────────────────────────────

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
