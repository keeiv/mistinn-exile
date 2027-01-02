package life.shizune.mistinn.star;

import java.util.List;
import life.shizune.mistinn.hunt.BeastPart;
import life.shizune.mistinn.hunt.HuntRewards;
import life.shizune.mistinn.living.Body;
import life.shizune.mistinn.living.Build;
import life.shizune.mistinn.living.Carriage;
import life.shizune.mistinn.living.Channel;
import life.shizune.mistinn.living.Clip;
import life.shizune.mistinn.living.Dress;
import life.shizune.mistinn.living.LivingBeast;
import life.shizune.mistinn.living.Skeleton;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * 星氣龍: the fourth of the firstborn. So far there is no more of it than there is to be seen: a body that stands where it is put
 * and breathes, and now and then draws a deep breath, throws both its arms wide and shows the night on them, and folds them
 * again. It wants nothing, goes nowhere and does nothing to anybody, and nobody can do anything to it.
 */
public final class Starwake extends LivingBeast {
	/** The groups its hide's faces come in, but for what is left of a thing once it is broken off, and what it breathes out behind it. */
	private static final long WHOLE = 0b1101010101011L;
	/** The numbers its lamps have on the hide. */
	private static final int EYES = 1;
	private static final int MOUTH = 2;
	private static final int CROWN = 3;
	private static final int LEFT_SLITS = 4;
	private static final int RIGHT_SLITS = 5;
	private static final int NIGHT = 6;
	private static final int HEART = 7;
	private static final int GILLS = 8;
	private static final int TAIL = 9;
	/** Its one move, and how long it is between two of them, in ticks. */
	private static final int OPENING = 1;
	private static final int BETWEEN = 700;
	private static final Clip OPENS = new Clip("opens", 9.5F, false)
		.key(StarDress.OPENS, 0, 0, 1.0, -0.08, 2.1, 1.0, 6.8, 1.0, 9.0, 0).key(Channel.CAGE, 0, 0, 0.9, 0.6, 2.1, 1.0, 6.8, 0.9, 8.8, 0)
		.key(Channel.BREATH, 0, 0, 0.9, 2.2, 2.3, 0.6, 6.8, 0.5, 9.5, 0).key(Channel.JAW, 0, 0, 1.2, 2, 2.2, 15, 3.6, 7, 6.6, 6, 8.2, 0)
		.key(Channel.RISE, 0, 0, 1.0, -0.35, 2.3, 0.45, 6.8, 0.35, 9.3, 0).key(Channel.CHEST_PITCH, 0, 0, 1.0, 2, 2.3, -5, 6.8, -4, 9.3, 0)
		.key(Channel.HEAD_Y, 0, 0, 1.0, -0.7, 2.4, 2.0, 6.8, 1.8, 9.4, 0).key(Channel.HEAD_Z, 0, 0, 1.0, -0.5, 2.4, -0.9, 6.8, -0.9, 9.4, 0)
		.key(Channel.HEAD_PITCH, 0, 0, 1.0, 6, 2.4, 8, 6.8, 9, 9.4, 0).key(Channel.TAIL_PITCH, 0, 0, 2.4, 5, 6.8, 4, 9.4, 0);

	private @Nullable StarDress wears;

	public Starwake(final EntityType<? extends Starwake> type, final Level level) {
		super(type, level);
		this.setSilent(true);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Monster.createMonsterAttributes().add(Attributes.KNOCKBACK_RESISTANCE, 1.0).add(Attributes.STEP_HEIGHT, 1.6);
	}

	@Override
	protected void registerGoals() {
	}

	/** Throws its arms wide, and folds them again when they have been looked at. */
	public void opens() {
		this.setMove(OPENING);
	}

	@Override
	public void tick() {
		if (!this.level().isClientSide()) {
			this.bar.setVisible(false);
			if (this.tickCount <= 1) {
				this.heading = this.getYRot();
			}
			if (this.move() == OPENING && this.moment() > OPENS.length) {
				this.setMove(0);
			} else if (this.tickCount % BETWEEN == 0) {
				this.opens();
			}
		}
		super.tick();
	}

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
		return "starwake";
	}

	@Override
	protected @Nullable Clip clip(final int move) {
		return move == OPENING ? OPENS : null;
	}

	@Override
	protected void carry(final Body now) {
		now.breaths = 7.0F;
		now.bearing[Channel.TAIL_BALANCE.ordinal()] = 0.8F;
	}

	@Override
	protected List<BeastPart> resting() {
		return StarFrame.PARTS;
	}

	@Override
	protected int[] follows(final Skeleton bones) {
		return StarFrame.follows(bones);
	}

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
	protected void fight(final ServerLevel level, final @Nullable LivingEntity target) {
	}

	@Override
	protected boolean limps() {
		return false;
	}

	@Override
	protected float resist(final DamageSource source, final @Nullable BeastPart part) {
		return 0.0F;
	}

	/** Nothing touches it but what takes a thing out of the world altogether. */
	@Override
	public boolean hurtServer(final ServerLevel level, final DamageSource source, final float amount) {
		if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
			this.discard();
			return true;
		}
		return false;
	}

	@Override
	public boolean canBeHitByProjectile() {
		return false;
	}

	@Override
	public boolean shouldBeSaved() {
		return false;
	}

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return null;
	}

	// ── How it looks ───────────────────────────────────────────────

	@Override
	public String hide() {
		return "starwake";
	}

	@Override
	public String glow() {
		return "starwake_glow";
	}

	@Override
	public void lamps(final float partial, final float[] into) {
		float now = this.tickCount + partial;
		float open = this.body() == null || this.wears == null ? 0.0F : this.wears.open();
		float drawn = this.wears == null ? 0.0F : this.wears.drawn();
		into[EYES] = 1.0F;
		into[MOUTH] = 0.15F + 0.5F * open;
		into[CROWN] = ember(now, 0.0F, 0.15F, open);
		into[NIGHT] = ember(now, 2.1F, 0.62F, open);
		into[LEFT_SLITS] = ember(now, 1.4F, 0.45F, open);
		into[RIGHT_SLITS] = ember(now, 1.9F, 0.45F, open);
		into[HEART] = ember(now, 0.0F, 0.55F, drawn);
		into[GILLS] = ember(now, 0.7F, 0.40F, drawn);
		into[TAIL] = ember(now, 3.0F, 0.55F, open);
	}

	/** What is in it comes and goes slowly, its breast first and the end of its tail last, and comes up as it opens. */
	private static float ember(final float now, final float later, final float low, final float open) {
		float beat = 0.5F + 0.5F * (float) Math.sin(now * 0.06F - later);
		return Math.clamp(low * (0.75F + 0.25F * beat) + (1.0F - low) * open * (0.86F + 0.14F * beat), 0.0F, 1.0F);
	}

	@Override
	public long groups() {
		return WHOLE;
	}

	@Override
	public float reach() {
		return 30.0F;
	}

	@Override
	public float shade() {
		return 3.6F;
	}
}
