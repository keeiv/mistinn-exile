package life.shizune.mistinn.thorn;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import life.shizune.mistinn.body.Blows;
import life.shizune.mistinn.hunt.BeastPart;
import life.shizune.mistinn.hunt.GreatBeast;
import life.shizune.mistinn.hunt.HuntRewards;
import life.shizune.mistinn.hunt.ThornLetter;
import life.shizune.mistinn.living.Body;
import life.shizune.mistinn.living.Build;
import life.shizune.mistinn.living.Carriage;
import life.shizune.mistinn.living.Clip;
import life.shizune.mistinn.living.Dress;
import life.shizune.mistinn.living.Hands;
import life.shizune.mistinn.living.LivingBeast;
import life.shizune.mistinn.living.Skeleton;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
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
 * 追獵棘冕龍: what comes for other great beasts, and buries them. It is told of in a letter, and until the letter has been
 * opened it comes and goes as it likes, and cannot be brought down. What it does is in {@link ThornMove}, what its body
 * strikes in {@link ThornBlows}, what has been done to it in {@link ThornWounds}, and what it is after in {@link ThornWill}.
 */
public final class Thorncrown extends LivingBeast {
	/** An uninvited one leaves by itself after this many ticks. */
	public static final int STAY = 90 * 20;
	/** The share of its health a visitor does not stay to lose. */
	static final float STAYS_FOR = 0.7F;
	/** How each of its six places stands, three bits to each: how far grown, and whether it has gone hard. */
	private static final EntityDataAccessor<Integer> DATA_THORNS = SynchedEntityData.defineId(Thorncrown.class, EntityDataSerializers.INT);
	private static final int WHOLE = 0b011011011011011011;
	/** And over those, whether it has its mind on anybody. */
	private static final int MINDING = 1 << 20;
	/** How far under the water its feet are as it swims. */
	private static final double DRAWS = 3.4;
	/** How long it lies once it has been brought down. */
	private static final int LIES = 84;

	private final ThornWounds wounds = new ThornWounds(this);
	private final ThornBlows blows = new ThornBlows(this);
	private final ThornNoise noise = new ThornNoise(this);
	private final ThornWill will = new ThornWill(this);
	private @Nullable ThornDress dress;
	private boolean visiting = true;
	private Set<UUID> signatories = Set.of();
	private boolean driven;
	private boolean shrugs;
	private boolean swims;

	public Thorncrown(final EntityType<? extends Thorncrown> type, final Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Monster.createMonsterAttributes()
			.add(Attributes.MAX_HEALTH, 960.0)
			.add(Attributes.ARMOR, 14.0)
			.add(Attributes.ATTACK_DAMAGE, 18.0)
			.add(Attributes.MOVEMENT_SPEED, 0.3)
			.add(Attributes.FOLLOW_RANGE, 64.0)
			.add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
			.add(Attributes.STEP_HEIGHT, 1.6);
	}

	@Override
	protected void defineSynchedData(final SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(DATA_THORNS, WHOLE);
	}

	/** It goes by its own mind and nothing the game has for one. */
	@Override
	protected void registerGoals() {
	}

	// ── Who it is here for ─────────────────────────────────────────

	/** Only a hunt opened by the letter can commission a kill. */
	public void commission(final List<ServerPlayer> party) {
		this.signatories = party.stream().map(ServerPlayer::getUUID).collect(Collectors.toUnmodifiableSet());
		this.visiting = false;
		this.xpReward = 600;
	}

	public boolean signed(final UUID hunter) {
		return this.signatories.contains(hunter);
	}

	/** Whether nobody has sent for it. */
	public boolean visiting() {
		return this.visiting;
	}

	/** Whether it has been made to leave, and has not merely had enough. */
	public boolean repulsed() {
		return this.driven;
	}

	/** What it has come for, when nobody has sent for it. */
	public ThornErrand errand() {
		return this.will.errand();
	}

	/** Whether it takes any notice of a hunter: of whoever sent for it, or of everybody if nobody has. */
	boolean minds(final ServerPlayer hunter) {
		return this.visiting || this.signed(hunter.getUUID());
	}

	/** Whether it is on its way out. */
	boolean leaving() {
		return this.doing() == ThornMove.WITHDRAW;
	}

	/** Takes itself off, whatever it was about. */
	public void leave() {
		if (!this.leaving()) {
			this.setTarget(null);
			this.lookAt(null);
			this.will.over(this.driven);
			this.perform(ThornMove.WITHDRAW);
		}
	}

	// ── What it is made of ─────────────────────────────────────────

	@Override
	protected Build build() {
		return ThornFrame.BUILD;
	}

	@Override
	protected Carriage carriage() {
		return ThornFrame.HOLDS;
	}

	@Override
	protected Dress dress(final Skeleton bones) {
		this.dress = new ThornDress(bones);
		return this.dress;
	}

	@Override
	protected String frame() {
		return "thorncrown";
	}

	@Override
	protected @Nullable Clip clip(final int move) {
		return ThornMove.of(move).clip;
	}

	@Override
	protected List<BeastPart> resting() {
		return ThornPart.PARTS;
	}

	@Override
	protected int[] follows(final Skeleton bones) {
		return ThornPart.bones(bones);
	}

	@Override
	protected Hands made() {
		return ThornPart.hands(this);
	}

	/** There is one of it, and it is the size it is. */
	@Override
	public void setSize(final float size) {
	}

	@Override
	protected double length() {
		return 33.5;
	}

	@Override
	protected List<HuntRewards.Reward> rewards() {
		return List.of();
	}

	@Override
	public String hide() {
		return ThornLetter.KIND;
	}

	@Override
	public String glow() {
		return this.hide() + "_glow";
	}

	@Override
	public void lamps(final float partial, final float[] into) {
		ThornLooks.lamps(this, partial, into);
	}

	@Override
	public long groups() {
		return ThornLooks.groups(this);
	}

	@Override
	public float reach() {
		return 23.0F;
	}

	@Override
	public float shade() {
		return 6.0F;
	}

	// ── What it is doing ───────────────────────────────────────────

	public ThornMove doing() {
		return ThornMove.of(this.move());
	}

	/** Sets it to a move from its beginning. */
	public void perform(final ThornMove move) {
		boolean borne = this.flying;
		// what it does in the water it does from where it lies, however deep that is: only what falls falls the whole way
		this.flying = borne && !move.swum();
		this.setMove(move.ordinal());
		this.flying = borne;
		this.moveTimer = move == ThornMove.DOWN_LEFT || move == ThornMove.DOWN_RIGHT ? LIES : move.round() ? Integer.MAX_VALUE : move.ticks();
	}

	/** What follows a move that has run its length. */
	private void after(final ThornMove was) {
		this.flying = was == ThornMove.SOAR || this.swims;
		this.perform(was.next());
		if (was == ThornMove.SOAR) {
			this.will.stoops();
		}
	}

	/** Whether it is off the ground of its own accord. */
	public boolean aloft() {
		return this.flying && !this.swims || (this.doing() == ThornMove.SOAR || this.doing() == ThornMove.STOOP) && this.high() > 1.5F;
	}

	/** Whether it is in water too deep to stand in. */
	public boolean swims() {
		return this.swims;
	}

	/** Takes to the water, keeps its back out of it, and climbs out where there is something to climb. */
	private void wades() {
		boolean deep = this.will.lie().deep(this.position());
		if (deep != this.swims && !this.aloft() && this.doing().idle()) {
			this.swims = deep;
			this.flying = deep;
		}
		if (this.swims) {
			double top = this.will.lie().surface(this.position());
			this.keeps = this.high() + (float) (top + (this.horizontalCollision ? 1.2 : -DRAWS) - this.getY());
		}
		if (this.swims && this.doing() == ThornMove.NONE) {
			this.perform(ThornMove.SWIM);
		} else if (!this.swims && this.doing() == ThornMove.SWIM) {
			this.perform(ThornMove.NONE);
		}
	}

	/** What it means to do with its feet while no move has them. */
	void walks(final float fast, final float toward, final boolean hurry) {
		this.pace = fast;
		this.heading = toward;
		this.haste = hurry;
	}

	/** How far what it does now carries it, and how far to the side and round, beside what it usually would. */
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
		return this.pace > 5.0F ? 1.0F : 1.5F;
	}

	ThornWounds wounds() {
		return this.wounds;
	}

	ThornWill will() {
		return this.will;
	}

	// ── Each tick ──────────────────────────────────────────────────

	@Override
	public void tick() {
		if (this.level() instanceof ServerLevel && this.isAlive()) {
			if (this.visiting && (this.driven || this.tickCount >= STAY && !this.errand().stays())) {
				this.leave();
			}
			if (this.leaving() && this.moment() > ThornMove.WITHDRAW.clip.length - 0.15F) {
				this.discard();
				return;
			}
		}
		super.tick();
		if (this.level() instanceof ServerLevel level) {
			if (this.tickCount % 5 == 0) {
				this.will.ears().tick(level);
				this.bar.setVisible(this.will.ears().now() != ThornScore.NEAR);
			}
			this.will.load().tick();
		}
	}

	@Override
	public void remove(final RemovalReason reason) {
		super.remove(reason);
		if (this.level() instanceof ServerLevel level) {
			this.will.ears().still(level);
			this.will.load().drops();
		}
	}

	/** It is not found again where it was last seen. */
	@Override
	public boolean shouldBeSaved() {
		return false;
	}

	@Override
	protected void customServerAiStep(final ServerLevel level) {
		this.wades();
		boolean steers = this.doing() == ThornMove.NONE || this.doing() == ThornMove.SWIM || this.doing() == ThornMove.SOAR && this.moment() > 1.2F;
		if (this.tickCount <= 1 || !steers) {
			// what turns it now is the move and not its feet
			this.heading = this.getYRot();
			this.pace = 0.0F;
		}
		if (this.doing() != ThornMove.NONE && --this.moveTimer <= 0) {
			this.after(this.doing());
		}
		this.wounds.tick();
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
		int told = this.entityData.get(DATA_THORNS);
		ThornLooks.bears(this, now, this.dress, told, (told & MINDING) != 0);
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

	// ── Its thorns ─────────────────────────────────────────────────

	void tellThorns(final int told) {
		this.entityData.set(DATA_THORNS, told | (this.getTarget() == null ? 0 : MINDING));
	}

	/** Whether the thorns there have gone black. */
	public boolean hard(final ThornQuarter quarter) {
		return (this.entityData.get(DATA_THORNS) >> quarter.ordinal() * 3 & 4) != 0;
	}

	/** In how many places they have. */
	public int hardened() {
		int count = 0;
		for (ThornQuarter quarter : ThornQuarter.values()) {
			count += this.hard(quarter) ? 1 : 0;
		}
		return count;
	}

	/** Something of its has gone to pieces here. */
	void splinters(final Vec3 at, final boolean black) {
		if (this.level() instanceof ServerLevel level) {
			ThornShards.fly(level, at, black);
			level.playSound(null, at.x, at.y, at.z, (black ? ThornSay.SHATTERS : ThornSay.SPLINTERS).sound, SoundSource.HOSTILE, 1.0F, 1.0F);
		}
	}

	void sounds(final ThornSay what, final float pitch) {
		if (!this.isSilent()) {
			Vec3 at = this.where("chest");
			this.level().playSound(null, at.x, at.y, at.z, what.sound, SoundSource.HOSTILE, 1.0F, pitch);
		}
	}

	// ── What it does to others ─────────────────────────────────────

	/** Whether what this bone is part of has been broken off it. */
	boolean lacks(final String bone) {
		return bone.equals("club") ? this.broken(ThornPart.TAIL) : (bone.startsWith("ray") || bone.startsWith("bough2")) && this.broken(bone.endsWith("_l") ? ThornPart.LEFT : ThornPart.RIGHT);
	}

	/** Strikes somebody as hard as this, from here; whether they were hurt. */
	boolean strikes(final ServerLevel level, final LivingEntity victim, final float harm, final Vec3 from) {
		this.blowFrom = from;
		return victim instanceof GreatBeast ? victim.hurtServer(level, new ThornBlow(this, from, false), harm * ThornBlows.BUTCHERS) : this.hit(level, victim, harm);
	}

	/** Its weight, come down here, is felt by somebody as hard as this; whether they were hurt. */
	boolean crushes(final ServerLevel level, final LivingEntity victim, final float harm, final Vec3 at) {
		this.blowFrom = at;
		if (victim instanceof GreatBeast) {
			return victim.hurtServer(level, new ThornBlow(this, at, true), harm * ThornBlows.BUTCHERS);
		}
		return Blows.hurt(level, victim, this.damageSources().mobAttack(this), harm, true);
	}

	/** A weight of its has just come down here. */
	void came(final ServerLevel level, final ThornMove move, final Vec3 at) {
		this.will.came(level, move, at);
	}

	/** Something of its has hurt somebody. */
	void harmed(final LivingEntity victim) {
		this.will.harmed(victim);
	}

	// ── What is done to it ─────────────────────────────────────────

	@Override
	public boolean hurtServer(final ServerLevel level, final DamageSource source, final float amount) {
		if (!this.visiting && source.getEntity() instanceof ServerPlayer player && !this.signed(player.getUUID())) {
			return false;
		}
		// what a beast does to it is little, and never what makes it leave
		this.shrugs = source.getEntity() instanceof GreatBeast;
		return !this.leaving() && super.hurtServer(level, source, this.shrugs ? amount * 0.25F : amount);
	}

	@Override
	public void setHealth(final float health) {
		// intercept the final amount after armour and effects, before death, loot or kill triggers
		if (this.visiting && !this.level().isClientSide() && health <= this.getMaxHealth() * STAYS_FOR) {
			this.driven |= !this.shrugs;
			super.setHealth(this.getMaxHealth() * STAYS_FOR + (this.shrugs ? 1.0F : 0.0F));
			return;
		}
		super.setHealth(health);
	}

	@Override
	protected float resist(final DamageSource source, final @Nullable BeastPart part) {
		return part == null ? 1.0F : this.wounds.tells(ThornPart.of(part));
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
	public void breaks(final ThornPart part) {
		this.wounds.breaks(part, this.where(part == ThornPart.TAIL ? "club" : part == ThornPart.HEAD ? "head" : part == ThornPart.LEFT ? "bough2_l" : "bough2_r"));
	}

	void loses(final ThornPart part) {
		this.lose(part.ordinal());
	}

	public boolean broken(final ThornPart part) {
		return super.broken(part.ordinal());
	}

	@Override
	public boolean broken(final String id) {
		return this.broken(ThornPart.named(id));
	}

	@Override
	public void reel() {
		if (this.isAlive() && !this.leaving() && !this.aloft() && !this.doing().suffered()) {
			this.perform(ThornMove.STAGGER);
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
		if (this.level() instanceof ServerLevel && !this.doing().down()) {
			this.perform(ThornMove.DIES);
		}
	}

	/** It lies where it fell for as long as anybody would want to stand there, and then the mist has it. */
	@Override
	protected void tickDeath() {
		this.deathTime++;
		if (!(this.level() instanceof ServerLevel level)) {
			return;
		}
		if (this.doing() != ThornMove.DIES && this.moment() * 20.0F >= this.doing().ticks()) {
			this.perform(this.doing() == ThornMove.FALL_RIGHT ? ThornMove.DOWN_RIGHT : ThornMove.DOWN_LEFT);
		}
		if (this.deathTime >= ThornMove.DIES.ticks() + 600) {
			level.sendParticles(ParticleTypes.POOF, this.getX(), this.getY() + 2.0, this.getZ(), 120, 4.0, 1.2, 6.0, 0.05);
			this.remove(RemovalReason.KILLED);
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
