package life.shizune.mistinn.star;

import java.util.List;
import life.shizune.mistinn.body.Blows;
import life.shizune.mistinn.hunt.BeastPart;
import life.shizune.mistinn.hunt.HuntRewards;
import life.shizune.mistinn.living.Body;
import life.shizune.mistinn.living.Build;
import life.shizune.mistinn.living.Carriage;
import life.shizune.mistinn.living.Clip;
import life.shizune.mistinn.living.Dress;
import life.shizune.mistinn.living.Hands;
import life.shizune.mistinn.living.LivingBeast;
import life.shizune.mistinn.living.Skeleton;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 星氣龍: the fourth of the firstborn. Of the others one goes by what a thing costs, one by where everybody stands and one by
 * what somebody believes; this one goes by when. What it does is in {@link StarMove}, what its body strikes in {@link StarBlows},
 * what has been done to it in {@link StarWounds}, how it goes along on its jets in {@link StarPilot}, and what it is after in
 * {@link StarWill}. Nobody meets it yet: it is there when it is called and not before.
 */
public final class Starwake extends LivingBeast {
	/** The name what is learned of a hunter is kept under, and its bones and its hide. */
	static final String KIND = "starwake";
	/** How much there is in it to burn, and over that whether it has begun on somebody. */
	private static final EntityDataAccessor<Integer> DATA_SHOWS = SynchedEntityData.defineId(Starwake.class, EntityDataSerializers.INT);
	private static final int GAS = 0x3;
	private static final int MINDING = 1 << 2;
	/** How long it lies once it has been brought down, once it has been brought down out of the air, and where it has died, in ticks. */
	private static final int LIES = 84;
	private static final int LIES_SHOT = 100;
	private static final int LINGERS = 600;
	private static final float HURRIES = 3.2F;
	/** How far into what it does out of the sky it goes through whatever is in the way of that, in seconds. */
	private static final float FALLS_THROUGH = 0.52F;
	/** How far under water its feet are once it is under it, and how fast it comes up again, in metres a tick. */
	private static final double SUNK = 0.6;
	private static final double SURFACES = 0.34;

	private final StarWounds wounds = new StarWounds(this);
	private final StarBlows blows = new StarBlows(this);
	private final StarNoise noise = new StarNoise(this);
	private final StarWill will = new StarWill(this);
	private @Nullable StarDress wears;
	private int lies = LIES;
	private boolean dives;

	public Starwake(final EntityType<? extends Starwake> type, final Level level) {
		super(type, level);
		this.xpReward = 600;
		this.plunges = true;
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Monster.createMonsterAttributes()
			.add(Attributes.MAX_HEALTH, 900.0)
			.add(Attributes.ARMOR, 9.0)
			.add(Attributes.ATTACK_DAMAGE, 16.0)
			.add(Attributes.MOVEMENT_SPEED, 0.34)
			.add(Attributes.FOLLOW_RANGE, 72.0)
			.add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
			.add(Attributes.STEP_HEIGHT, 1.6);
	}

	@Override
	protected void defineSynchedData(final SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(DATA_SHOWS, StarWill.MOST);
	}

	/** It goes by its own mind and nothing the game has for one. */
	@Override
	protected void registerGoals() {
	}

	// ── What it is made of ─────────────────────────────────────────

	@Override
	protected Build build() {
		return StarFrame.BUILD;
	}

	@Override
	protected Carriage carriage() {
		return StarFrame.HOLDS;
	}

	@Override
	protected Dress dress(final Skeleton bones) {
		this.wears = new StarDress(bones);
		return this.wears;
	}

	@Override
	protected String frame() {
		return KIND;
	}

	@Override
	protected @Nullable Clip clip(final int move) {
		return StarMove.of(move).clip();
	}

	@Override
	protected List<BeastPart> resting() {
		return StarPart.PARTS;
	}

	@Override
	protected int[] follows(final Skeleton bones) {
		return StarPart.bones(bones);
	}

	@Override
	protected Hands made() {
		return StarPart.hands(this);
	}

	/** There is one of it, and it is the size it is. */
	@Override
	public void setSize(final float size) {
	}

	@Override
	protected double length() {
		return 41.0;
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
		StarLooks.lamps(this, partial, into);
	}

	@Override
	public long groups() {
		return StarLooks.groups(this);
	}

	@Override
	public float reach() {
		return 30.0F;
	}

	@Override
	public float shade() {
		return this.gone() ? 0.0F : 3.6F;
	}

	// ── What there is to be seen of it ─────────────────────────────

	/** How much there is in it to burn. */
	public int gas() {
		return this.entityData.get(DATA_SHOWS) & GAS;
	}

	/** Whether it has begun on somebody. */
	public boolean minding() {
		return (this.entityData.get(DATA_SHOWS) & MINDING) != 0;
	}

	/** Whether it is so far up just now that there is no more of it than a light in the sky. */
	public boolean gone() {
		return this.doing() == StarMove.GONE;
	}

	@Nullable StarDress wears() {
		return this.wears;
	}

	// ── What it is doing ───────────────────────────────────────────

	public StarMove doing() {
		return StarMove.of(this.move());
	}

	/** Sets it to a move from its beginning. */
	public void perform(final StarMove move) {
		this.setMove(move.ordinal());
		// how far up and down it goes is drawn as it is, from wherever that begins
		this.rises = 1.0F;
		this.dives &= move == StarMove.DROP || move == StarMove.VENT;
		if (move != StarMove.NONE) {
			this.drive().check(0.0F);
		}
		this.flying = move.winged() || this.flying && (move == StarMove.NONE || move.stays() || move == StarMove.GONE);
		this.moveTimer = move == StarMove.DOWN_LEFT || move == StarMove.DOWN_RIGHT ? this.lies : move.round() ? Integer.MAX_VALUE : move.ticks();
	}

	/** Water bears it as the ground does, unless it means to go through that, or is under it already. */
	@Override
	protected float borne() {
		return this.dives || this.sunk() ? Float.NEGATIVE_INFINITY : Float.POSITIVE_INFINITY;
	}

	private boolean sunk() {
		return this.level().getFluidState(BlockPos.containing(this.getX(), this.getY() + SUNK, this.getZ())).is(FluidTags.WATER);
	}

	/** What it does next goes through the top of the water, and as far down as there is any. */
	void dives() {
		this.dives = true;
	}

	/** It does not stay down there: it is borne up again as soon as it does nothing else. */
	@Override
	protected double sinks(final float by) {
		return this.sunk() && this.doing().idle() ? SURFACES : super.sinks(by);
	}

	/** What follows a move that has run its length. */
	private void after(final StarMove was) {
		this.lies = was == StarMove.SHOT_LEFT || was == StarMove.SHOT_RIGHT ? LIES_SHOT : LIES;
		float leaves = was.stays() ? was.leaves() * this.stride : 0.0F;
		this.flying = was.stays();
		this.perform(was.next());
		if (leaves > 0.0F && was != StarMove.ASCEND) {
			// it goes on as fast as that has left it going
			this.drive().speed = Math.min(leaves, StarPilot.FAST);
			this.pace = this.drive().speed;
			this.heading = this.getYRot();
		}
	}

	/** Whether it is off the ground of its own accord. */
	public boolean aloft() {
		return this.flying;
	}

	/** It is off the ground from here on, as if it had gone up of itself. */
	void soars() {
		this.flying = true;
		this.keeps = StarMove.LOW;
	}

	/** What it means to do with its feet, or in the air, while no move has it. */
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

	/** It comes about to face this way in the middle of what it does. */
	void looksFor(final float toward) {
		this.heading = toward;
	}

	/** How high over the ground right under it it is to be. */
	void keepsTo(final float high) {
		this.keeps = high;
	}

	/** How far what it does now carries it beside what it usually would. */
	void goes(final float ahead) {
		this.stride = ahead;
	}

	/** It goes on to here, up where nothing is in its way. */
	void crosses(final Vec3 to) {
		Vec3 way = to.subtract(this.position());
		if (way.horizontalDistanceSqr() > 1.0E-4) {
			this.setYRot((float) (Mth.atan2(-way.x, way.z) * Mth.RAD_TO_DEG));
			this.heading = this.getYRot();
		}
		this.setPos(to);
	}

	/** How fast it was going when it last ran into something, asked once. */
	float ranInto() {
		float fast = this.crashed;
		this.crashed = 0.0F;
		return fast;
	}

	@Override
	protected float nimble() {
		return this.flying ? StarPilot.NIMBLE : 1.9F;
	}

	@Override
	protected double climbs(final float off) {
		return this.gone() ? 0.0 : Math.clamp(off * 0.16, -0.5, 0.75);
	}

	StarWounds wounds() {
		return this.wounds;
	}

	StarWill will() {
		return this.will;
	}

	// ── Each tick ──────────────────────────────────────────────────

	@Override
	public void tick() {
		this.noPhysics = this.gone() || this.doing() == StarMove.COMET && this.moment() < FALLS_THROUGH;
		super.tick();
	}

	@Override
	protected void customServerAiStep(final ServerLevel level) {
		this.drive().blown = this.flying;
		if (this.tickCount <= 1 || this.doing() != StarMove.NONE) {
			// what turns it now is the move and not its feet
			this.heading = this.getYRot();
			this.pace = 0.0F;
		}
		if (this.doing() != StarMove.NONE && --this.moveTimer <= 0) {
			this.after(this.doing());
		}
		super.customServerAiStep(level);
		this.entityData.set(DATA_SHOWS, this.will.gas() | (this.getTarget() == null ? 0 : MINDING));
		this.bar.setVisible(this.minding());
	}

	/** It has nowhere to go to sleep it off, and has never been seen to try. */
	@Override
	protected boolean limps() {
		return false;
	}

	@Override
	protected void fight(final ServerLevel level, final @Nullable LivingEntity target) {
		this.will.tick(level);
	}

	@Override
	protected void carry(final Body now) {
		StarFrame.bears(now);
		StarFrame.flies(now, now.airborne && this.isAlive() && !this.doing().down() ? 1.0F : 0.0F);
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
		return 44.0;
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
		if (this.gone() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
			return false;
		}
		return super.hurtServer(level, source, amount);
	}

	@Override
	protected float resist(final DamageSource source, final @Nullable BeastPart part) {
		return part == null ? 1.0F : this.wounds.tells(StarPart.of(part));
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
	public void breaks(final StarPart part) {
		this.wounds.breaks(part, this.where(switch (part) {
			case TAIL -> "tail8";
			case LEFT_BLADES -> "lance2a_l";
			case RIGHT_BLADES -> "lance2a_r";
			case BREAST, BODY -> "chest";
			default -> "head";
		}));
	}

	void loses(final StarPart part) {
		this.lose(part.ordinal());
	}

	public boolean broken(final StarPart part) {
		return super.broken(part.ordinal());
	}

	@Override
	public boolean broken(final String id) {
		return this.broken(StarPart.named(id));
	}

	@Override
	public void reel() {
		if (this.isAlive() && !this.gone() && !this.doing().suffered()) {
			this.wounds.turnedAside();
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
		this.entityData.set(DATA_SHOWS, 0);
		if (this.level() instanceof ServerLevel && !this.doing().down()) {
			this.perform(this.high() > 1.0F ? StarMove.SHOT_LEFT : StarMove.DIES);
		}
	}

	/** It lies where it lay down, for as long as anybody would want to stand there; and then what it was made of goes back up. */
	@Override
	protected void tickDeath() {
		this.deathTime++;
		if (!(this.level() instanceof ServerLevel level)) {
			return;
		}
		this.flying = false;
		if (this.doing() != StarMove.DIES && !this.doing().round() && this.moment() * 20.0F >= this.doing().ticks()) {
			this.perform(this.doing().side(true) == this.doing() ? StarMove.DOWN_LEFT : StarMove.DOWN_RIGHT);
		}
		if (this.deathTime >= StarMove.DIES.ticks() + LINGERS) {
			StarWill.motes(level, this.position().add(0.0, 2.0, 0.0), 320, 13.0);
			this.remove(RemovalReason.KILLED);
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
