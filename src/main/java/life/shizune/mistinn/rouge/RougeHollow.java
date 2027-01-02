package life.shizune.mistinn.rouge;

import java.util.List;
import life.shizune.mistinn.hunt.BeastPart;
import life.shizune.mistinn.hunt.HuntRewards;
import life.shizune.mistinn.living.Body;
import life.shizune.mistinn.living.Build;
import life.shizune.mistinn.living.Carriage;
import life.shizune.mistinn.living.Clip;
import life.shizune.mistinn.living.Dress;
import life.shizune.mistinn.living.LivingBeast;
import life.shizune.mistinn.living.Skeleton;
import life.shizune.mistinn.registry.HuntEntities;
import life.shizune.mistinn.registry.RougeSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 空身: the look of the rougeveil and nothing in it. It begins on one thing, as it would itself, and is petals before that could
 * come to anything; and it is petals as well for whoever strikes it. It makes no sound and has no shadow, petals come off it all
 * the while, and its flower never lights.
 */
public final class RougeHollow extends LivingBeast {
	/** How long past what would have been its blow it is still there, in seconds. */
	private static final float STAYS = 0.1F;

	private @Nullable Rougeveil rouge;
	/** For how long it stands about and does as the other does, in ticks: nothing for one that begins on something of its own. */
	private int stands;

	public RougeHollow(final EntityType<? extends RougeHollow> type, final Level level) {
		super(type, level);
		this.setSilent(true);
	}

	/** One of them, here, about this, at somebody who is there; null if the world will not have it. */
	static @Nullable RougeHollow of(final Rougeveil rouge, final Vec3 from, final Vec3 at, final RougeMove move) {
		if (!(rouge.level() instanceof ServerLevel level)) {
			return null;
		}
		RougeHollow hollow = HuntEntities.ROUGE_HOLLOW.create(level, EntitySpawnReason.TRIGGERED);
		if (hollow == null) {
			return null;
		}
		hollow.rouge = rouge;
		hollow.settle(from, RougeSteps.yaw(from, at));
		if (!level.addFreshEntity(hollow)) {
			return null;
		}
		hollow.aimAt(at.add(0.0, 1.0, 0.0));
		hollow.setMove(move.ordinal());
		hollow.stride = move == RougeMove.NONE ? 1.0F : RougeThought.stride(move, at.subtract(from).horizontalDistance());
		RougeWill.petals(level, from.add(0.0, 4.0, 0.0), 80, 5.0);
		level.playSound(null, from.x, from.y, from.z, RougeSounds.PETALS, SoundSource.HOSTILE, 1.0F, 1.1F);
		return hollow;
	}

	@Override
	protected void registerGoals() {
	}

	public RougeMove doing() {
		return RougeMove.of(this.move());
	}

	/** It is one of several that stand about somebody, for so long. */
	void stands(final LivingEntity at, final int ticks) {
		this.stands = ticks;
		this.lookAt(at);
	}

	/** Whatever the other does it does as well. */
	void follows() {
		if (this.stands > 0 && this.rouge != null && this.doing() != this.rouge.doing() && this.rouge.doing().idle()) {
			this.setMove(this.rouge.doing().ordinal());
		}
	}

	/** Whether it has been there for as long as it is to be. */
	private boolean spent() {
		float[] when = this.doing().when();
		return this.stands > 0 ? this.tickCount > this.stands : when == null || this.moment() > when[0] + STAYS;
	}

	/** It is petals again. */
	void scatters() {
		if (this.level() instanceof ServerLevel level) {
			Vec3 at = this.where("chest");
			RougeWill.petals(level, at, 120, 6.0);
			level.playSound(null, at.x, at.y, at.z, RougeSounds.PETALS, SoundSource.HOSTILE, 1.0F, 0.9F);
		}
		this.discard();
	}

	@Override
	public void tick() {
		if (this.level() instanceof ServerLevel level) {
			this.bar.setVisible(false);
			if (this.rouge == null || this.rouge.isRemoved() || !this.rouge.isAlive() || this.spent()) {
				this.scatters();
				return;
			}
			if (this.tickCount % 2 == 0) {
				Vec3 at = this.where(this.tickCount % 4 == 0 ? "chest" : "pelvis");
				level.sendParticles(ParticleTypes.CHERRY_LEAVES, at.x, at.y + 1.5, at.z, 5, 1.6, 0.8, 1.6, 0.0);
				level.sendParticles(RougeFlowers.PALE, at.x, at.y, at.z, 4, 1.4, 1.0, 1.4, 0.01);
			}
		}
		super.tick();
	}

	/** Only a hunter's own hand finds out that there is nothing there. */
	@Override
	public boolean hurtServer(final ServerLevel level, final DamageSource source, final float amount) {
		if (source.getEntity() instanceof Player hunter && !this.isRemoved()) {
			this.scatters();
			if (this.stands > 0 && this.rouge != null) {
				this.rouge.will().errand().fooled(hunter, this.position());
			}
			return true;
		}
		return false;
	}

	// ── It is made as the other is ─────────────────────────────────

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
		return new RougeDress(bones);
	}

	@Override
	protected String frame() {
		return Rougeveil.KIND;
	}

	@Override
	protected @Nullable Clip clip(final int move) {
		return RougeMove.of(move).clip();
	}

	@Override
	protected void carry(final Body now) {
		RougeFrame.bears(now, 0.0F);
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

	// ── How it looks ───────────────────────────────────────────────

	@Override
	public String hide() {
		return Rougeveil.KIND;
	}

	@Override
	public String glow() {
		return Rougeveil.KIND + "_glow";
	}

	@Override
	public void lamps(final float partial, final float[] into) {
		java.util.Arrays.fill(into, 0.06F);
	}

	@Override
	public long groups() {
		return RougeLooks.WHOLE;
	}

	@Override
	public float reach() {
		return 28.0F;
	}

	/** Nothing falls from it. */
	@Override
	public float shade() {
		return 0.0F;
	}
}
