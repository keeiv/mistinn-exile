package life.shizune.mistinn.rouge;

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
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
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
 * 豔妖龍: the third of the firstborn. Of the other two one goes by what a thing costs and the other by where everybody stands;
 * this one goes by what somebody thinks it is going to do. What it does is in {@link RougeMove}, what its body strikes in
 * {@link RougeBlows}, what has been done to it in {@link RougeWounds}, how many of its tails are open in {@link RougeTails}, and
 * what it is after in {@link RougeWill}. Like the others it is met by its letter, or as it walks in on a hunt ({@link RougeErrand}).
 */
public final class Rougeveil extends LivingBeast implements Firstborn {
	/** The name what is learned of a hunter is kept under, and its bones and its hide. */
	static final String KIND = "rougeveil";
	/** How many of its tails are open, and over that what else there is to be seen of what it means. */
	private static final EntityDataAccessor<Integer> DATA_SHOWS = SynchedEntityData.defineId(Rougeveil.class, EntityDataSerializers.INT);
	private static final int TAILS = 0xF;
	private static final int OPEN = 1 << 4;
	private static final int MEANS = 1 << 5;
	private static final int DOUBTS = 1 << 6;
	private static final int MINDING = 1 << 7;
	/** How long it lies once it has been brought down, and where it has died, in ticks. */
	private static final int LIES = 84;
	private static final int LINGERS = 600;
	private static final float HURRIES = 3.2F;

	/** The share of its health a visitor does not stay to lose. */
	private static final float STAYS_FOR = 0.75F;

	private final Summons summons = new Summons(this, STAYS_FOR, false);
	private final RougeWounds wounds = new RougeWounds(this);
	private final RougeBlows blows = new RougeBlows(this);
	private final RougeNoise noise = new RougeNoise(this);
	private final RougeWill will = new RougeWill(this);
	private @Nullable RougeDress wears;

	public Rougeveil(final EntityType<? extends Rougeveil> type, final Level level) {
		super(type, level);
		this.xpReward = 600;
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Monster.createMonsterAttributes()
			.add(Attributes.MAX_HEALTH, 920.0)
			.add(Attributes.ARMOR, 8.0)
			.add(Attributes.ATTACK_DAMAGE, 16.0)
			.add(Attributes.MOVEMENT_SPEED, 0.34)
			.add(Attributes.FOLLOW_RANGE, 72.0)
			.add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
			.add(Attributes.STEP_HEIGHT, 1.6);
	}

	@Override
	protected void defineSynchedData(final SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(DATA_SHOWS, 2);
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
		return HuntItems.UNFADING_BLOOM;
	}

	@Override
	public void awaits() {
		this.will.alone().sings();
	}

	@Override
	public void visits(final GreatBeast quarry, final boolean again) {
		this.summons.visits();
		this.will.errand().after(quarry);
	}

	/** Found as often as it likes it has not been driven anywhere. */
	@Override
	public String parting() {
		return this.will.errand().pleased() ? "pleased" : Firstborn.super.parting();
	}

	// ── What it is made of ─────────────────────────────────────────

	@Override
	protected Build build() {
		return RougeFrame.BUILD;
	}

	@Override
	protected Carriage carriage() {
		return RougeFrame.HOLDS;
	}

	@Override
	protected Dress dress(final Skeleton bones) {
		this.wears = new RougeDress(bones);
		return this.wears;
	}

	@Override
	protected String frame() {
		return KIND;
	}

	@Override
	protected @Nullable Clip clip(final int move) {
		return RougeMove.of(move).clip();
	}

	@Override
	protected List<BeastPart> resting() {
		return RougePart.PARTS;
	}

	@Override
	protected int[] follows(final Skeleton bones) {
		return RougePart.bones(bones);
	}

	@Override
	protected Hands made() {
		return RougePart.hands(this);
	}

	/** There is one of it, and it is the size it is. */
	@Override
	public void setSize(final float size) {
	}

	@Override
	protected double length() {
		return 40.0;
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
		RougeLooks.lamps(this, partial, into);
	}

	@Override
	public long groups() {
		return RougeLooks.groups(this);
	}

	@Override
	public float reach() {
		return 28.0F;
	}

	/** Water bears it as the ground does. */
	@Override
	protected float borne() {
		return Float.POSITIVE_INFINITY;
	}

	@Override
	public float shade() {
		return this.veiled() ? 0.0F : 3.4F;
	}

	// ── What there is to be seen of what it means ──────────────────

	private boolean shows(final int what) {
		return (this.entityData.get(DATA_SHOWS) & what) != 0;
	}

	/** How many of its tails are open. */
	public int lit() {
		return this.entityData.get(DATA_SHOWS) & TAILS;
	}

	/** Whether all of it stands open. */
	public boolean open() {
		return this.shows(OPEN);
	}

	/** Whether its flower is lit: what it is doing now is what it will do, and nothing about it changes any more. */
	public boolean means() {
		return this.shows(MEANS);
	}

	/** Whether what it is doing may still become something else. */
	public boolean doubts() {
		return this.shows(DOUBTS);
	}

	/** Whether it has begun on somebody. */
	public boolean minding() {
		return this.shows(MINDING);
	}

	/** How far what it wears stands open, 0 to 1. */
	float opened() {
		return this.body() == null || this.wears == null ? 0.0F : this.wears.open();
	}

	/** Whether there is no more of it than petals just now. */
	public boolean veiled() {
		RougeMove doing = this.doing();
		return doing == RougeMove.VEIL && this.moment() >= RougeWill.GOES && this.moment() < RougeWill.COMES || doing == RougeMove.LEAVE && this.moment() > 2.55F;
	}

	private int shown() {
		RougeMove doing = this.doing();
		boolean means = this.will.mind().meant(doing, this.moment());
		boolean doubts = !means && (doing.fork() > 0.0F || doing == RougeMove.BALK || doing == RougeMove.SCATTER);
		return this.will.tails().lit() | (this.will.tails().open() ? OPEN : 0) | (means ? MEANS : 0) | (doubts ? DOUBTS : 0) | (this.getTarget() == null ? 0 : MINDING);
	}

	// ── What it is doing ───────────────────────────────────────────

	public RougeMove doing() {
		return RougeMove.of(this.move());
	}

	/** Sets it to a move from its beginning. */
	public void perform(final RougeMove move) {
		this.setMove(move.ordinal());
		this.moveTimer = move == RougeMove.DOWN_LEFT || move == RougeMove.DOWN_RIGHT ? LIES : move.round() ? Integer.MAX_VALUE : move.ticks();
	}

	/** Whether it is on its way out. */
	boolean leaving() {
		return this.doing() == RougeMove.LEAVE;
	}

	/** Takes itself off, whatever it was about. */
	public void leave() {
		if (!this.leaving() && this.isAlive()) {
			this.setTarget(null);
			this.lookAt(null);
			this.will.over(false);
			this.perform(RougeMove.LEAVE);
		}
	}

	/** What it means to do with its feet while no move has them. */
	void walks(final float fast, final float toward, final boolean hurry) {
		this.pace = fast;
		this.heading = toward;
		this.haste = hurry;
	}

	/** Comes round to face this way before it goes on, and hurries over it. */
	void comesRound(final float toward) {
		// its feet slow down for the end of a turn in good time; there is none of that here
		this.walks(0.0F, this.getYRot() + Mth.wrapDegrees(toward - this.getYRot()) * HURRIES, true);
	}

	/** How far what it does now carries it beside what it usually would. */
	void goes(final float ahead) {
		this.stride = ahead;
	}

	/** It is somewhere else, and faces this way; nobody sees it go. */
	void comesUp(final Vec3 at, final float yaw) {
		this.snapTo(at.x, at.y, at.z, yaw, 0.0F);
		this.setYHeadRot(yaw);
		this.setYBodyRot(yaw);
		this.heading = yaw;
		this.setDeltaMovement(Vec3.ZERO);
	}

	@Override
	protected float nimble() {
		return this.doing() == RougeMove.BALK ? 5.0F : 1.9F;
	}

	RougeWounds wounds() {
		return this.wounds;
	}

	RougeWill will() {
		return this.will;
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
		if (this.tickCount <= 1 || this.doing() != RougeMove.NONE && this.doing() != RougeMove.BALK) {
			// what turns it now is the move and not its feet
			this.heading = this.getYRot();
			this.pace = 0.0F;
		}
		if (this.doing() != RougeMove.NONE && --this.moveTimer <= 0) {
			this.perform(this.doing().next());
		}
		super.customServerAiStep(level);
		this.entityData.set(DATA_SHOWS, this.shown());
		this.bar.setVisible(this.minding());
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
		RougeFrame.bears(now, this.open() ? 0.85F : 0.0F);
		// drawn together while it may still be something else, and as wide as it goes once it is meant
		now.bearing[RougeDress.CREST.ordinal()] = this.means() ? 1.3F : this.doubts() ? -1.1F : 0.0F;
		if (this.wears != null) {
			this.wears.lit(this.lit());
		}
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
		return 40.0;
	}

	void sounds(final SoundEvent what, final float pitch) {
		if (!this.isSilent()) {
			Vec3 at = this.where("head");
			this.level().playSound(null, at.x, at.y, at.z, what, SoundSource.HOSTILE, 1.0F, pitch);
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
		this.will.harmed(victim);
	}

	@Override
	public boolean hurtServer(final ServerLevel level, final DamageSource source, final float amount) {
		if (this.veiled() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
			// a blade goes through petals
			return false;
		}
		return !this.summons.bars(source) && !this.leaving() && super.hurtServer(level, source, this.summons.weighs(source, amount));
	}

	@Override
	public void setHealth(final float health) {
		// the game sets it once before any of this is made
		super.setHealth(this.summons == null ? health : this.summons.leaves(health));
	}

	@Override
	protected float resist(final DamageSource source, final @Nullable BeastPart part) {
		return part == null ? 1.0F : this.wounds.tells(RougePart.of(part));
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
	public void breaks(final RougePart part) {
		this.wounds.breaks(part, this.where(switch (part) {
			case TAIL -> "tail8";
			case LEFT_ARM -> "arm_l";
			case RIGHT_ARM -> "arm_r";
			case MANTLE, BODY -> "chest";
			default -> "head";
		}));
	}

	void loses(final RougePart part) {
		this.lose(part.ordinal());
	}

	public boolean broken(final RougePart part) {
		return super.broken(part.ordinal());
	}

	@Override
	public boolean broken(final String id) {
		return this.broken(RougePart.named(id));
	}

	@Override
	public void reel() {
		if (this.isAlive() && !this.leaving() && !this.veiled() && !this.doing().suffered()) {
			this.perform(RougeMove.STAGGER);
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
		this.will.tails().falls();
		this.entityData.set(DATA_SHOWS, 0);
		if (this.level() instanceof ServerLevel && !this.doing().down()) {
			this.perform(RougeMove.DIES);
		}
	}

	/** It lies where it lay down, for as long as anybody would want to stand there, and is petals after that. */
	@Override
	protected void tickDeath() {
		this.deathTime++;
		if (!(this.level() instanceof ServerLevel level)) {
			return;
		}
		if (this.doing() != RougeMove.DIES && this.moment() * 20.0F >= this.doing().ticks()) {
			this.perform(this.doing() == RougeMove.FALL_RIGHT ? RougeMove.DOWN_RIGHT : RougeMove.DOWN_LEFT);
		}
		if (this.deathTime >= RougeMove.DIES.ticks() + LINGERS) {
			RougeWill.petals(level, this.position().add(0.0, 2.0, 0.0), 260, 12.0);
			this.remove(RemovalReason.KILLED);
		}
	}

	@Override
	public void remove(final RemovalReason reason) {
		super.remove(reason);
		if (this.level() instanceof ServerLevel) {
			this.will.hollows().scatter();
		}
	}

	// ── What it is not ─────────────────────────────────────────────

	@Override
	public boolean shouldBeSaved() {
		return false;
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
