package life.shizune.mistinn.rouge;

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
 * 豔妖龍: the third of the firstborn. So far there is no more of it than there is to be seen: a body that stands where it is
 * put, breathes, stirs in the air, and now and then opens everything it has and shuts it again. It wants nothing, goes
 * nowhere and does nothing to anybody, and nobody can do anything to it.
 */
public final class Rougeveil extends LivingBeast {
	/** The groups its hide's faces come in: all of them but the stubs, which are the third, the fifth and the eighth. */
	private static final long WHOLE = 0b1101101011L;
	/** The numbers its lamps have on the hide. */
	private static final int EYES = 1;
	private static final int MOUTH = 2;
	private static final int CREST = 3;
	private static final int THREAD = 4;
	private static final int MANTLE = 5;
	private static final int SLEEVE = 6;
	private static final int TAIL = 7;
	private static final int CLAWS = 8;
	/** Its one move, and how long it is between two of them, in ticks. */
	private static final int OPENING = 1;
	private static final int BETWEEN = 700;
	private static final Clip OPENS = new Clip("opens", 9.0F, false)
		.key(RougeDress.OPENS, 0, 0, 0.6, -0.08, 2.2, 1.0, 6.4, 1.0, 9.0, 0).key(Channel.BREATH, 0, 0, 0.8, 1.6, 2.2, 0.4, 6.4, 0.6, 9.0, 0)
		.key(Channel.HEAD_Y, 0, 0, 0.7, 0.5, 2.4, -1.3, 6.4, -1.2, 9.0, 0).key(Channel.HEAD_PITCH, 0, 0, 0.7, -4, 2.4, 12, 6.4, 11, 9.0, 0);

	private @Nullable RougeDress wears;

	public Rougeveil(final EntityType<? extends Rougeveil> type, final Level level) {
		super(type, level);
		this.setSilent(true);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Monster.createMonsterAttributes().add(Attributes.KNOCKBACK_RESISTANCE, 1.0).add(Attributes.STEP_HEIGHT, 1.6);
	}

	@Override
	protected void registerGoals() {
	}

	/** Opens everything it has, and shuts it again when it has been looked at. */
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
		return "rougeveil";
	}

	@Override
	protected @Nullable Clip clip(final int move) {
		return move == OPENING ? OPENS : null;
	}

	@Override
	protected void carry(final Body now) {
		now.breaths = 8.0F;
		now.bearing[Channel.TAIL_BALANCE.ordinal()] = 0.8F;
	}

	@Override
	protected List<BeastPart> resting() {
		return RougeFrame.PARTS;
	}

	@Override
	protected int[] follows(final Skeleton bones) {
		return RougeFrame.follows(bones);
	}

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
		return "rougeveil";
	}

	@Override
	public String glow() {
		return "rougeveil_glow";
	}

	@Override
	public void lamps(final float partial, final float[] into) {
		float now = this.tickCount + partial;
		float open = this.body() == null || this.wears == null ? 0.0F : this.wears.open();
		into[EYES] = 0.9F;
		into[MOUTH] = 0.2F + 0.5F * open;
		into[CREST] = ember(now, 0.0F, 0.22F, open);
		into[THREAD] = ember(now, 0.9F, 0.45F, open);
		into[MANTLE] = ember(now, 1.8F, 0.18F, open);
		into[SLEEVE] = ember(now, 2.4F, 0.25F, open);
		into[TAIL] = ember(now, 3.6F, 0.22F, open);
		into[CLAWS] = 0.35F;
	}

	/** What is in it glows low and slowly, each reach of it a little after the one before, and comes up as it opens. */
	private static float ember(final float now, final float later, final float low, final float open) {
		float beat = 0.5F + 0.5F * (float) Math.sin(now * 0.07F - later);
		return Math.clamp(low * (0.6F + 0.4F * beat) + (0.95F - low) * open * (0.82F + 0.18F * beat), 0.0F, 1.0F);
	}

	@Override
	public long groups() {
		return WHOLE;
	}

	@Override
	public float reach() {
		return 28.0F;
	}

	@Override
	public float shade() {
		return 3.4F;
	}
}
