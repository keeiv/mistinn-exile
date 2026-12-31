package life.shizune.mistinn.dawn;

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
import life.shizune.mistinn.wits.Act;
import life.shizune.mistinn.wits.Sweep;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 光狼: what gets up out of a print when it is called: the shape of the dawnmane, all light, that does one thing and is gone.
 * It goes over the ground as the dawnmane does and strikes where it is seen to; and there is nothing of it to be struck.
 */
public final class DawnShade extends LivingBeast {
	/** How long after its last blow it is still there, in seconds. */
	private static final float FADES = 0.34F;
	/** How much of what the dawnmane's own blow does is in one of these. */
	private static final float WEIGHS = 0.62F;

	private @Nullable Dawnmane dawn;
	private final Sweep blows = new Sweep(this) {
		@Override
		protected Act doing() {
			return DawnShade.this.doing();
		}

		@Override
		protected boolean harms(final LivingEntity victim) {
			return DawnBlows.hurts(victim);
		}

		@Override
		protected boolean lacks(final String bone) {
			return false;
		}

		@Override
		protected float weighs() {
			return WEIGHS;
		}

		@Override
		protected boolean strikes(final ServerLevel level, final LivingEntity victim, final float harm, final Vec3 from, final boolean felt) {
			// what is all light has no weight to be felt through the ground
			return !felt && DawnShade.this.dawn != null && DawnShade.this.dawn.strikes(level, victim, harm, from, false);
		}

		@Override
		protected void came(final ServerLevel level, final Vec3 at) {
		}

		@Override
		protected void harmed(final LivingEntity victim) {
			if (DawnShade.this.dawn != null) {
				DawnShade.this.dawn.harmed(victim);
			}
		}
	};

	public DawnShade(final EntityType<? extends DawnShade> type, final Level level) {
		super(type, level);
		this.setSilent(true);
	}

	/** One of them, up out of this print, about this, at somebody who is to be there; null if the world will not have it. */
	static @Nullable DawnShade up(final Dawnmane dawn, final Vec3 from, final Vec3 at, final DawnMove move, final float stride) {
		if (!(dawn.level() instanceof ServerLevel level)) {
			return null;
		}
		DawnShade shade = HuntEntities.DAWN_SHADE.create(level, EntitySpawnReason.TRIGGERED);
		if (shade == null) {
			return null;
		}
		shade.dawn = dawn;
		shade.settle(from, (float) (net.minecraft.util.Mth.atan2(from.x - at.x, at.z - from.z) * net.minecraft.util.Mth.RAD_TO_DEG));
		if (!level.addFreshEntity(shade)) {
			return null;
		}
		shade.aimAt(at.add(0.0, 1.0, 0.0));
		shade.setMove(move.ordinal());
		shade.stride = stride;
		level.playSound(null, from.x, from.y, from.z, DawnSay.LEAPS.sound, SoundSource.HOSTILE, 1.0F, 1.0F);
		return shade;
	}

	@Override
	protected void registerGoals() {
	}

	public DawnMove doing() {
		return DawnMove.of(this.move());
	}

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
		return "dawnmane";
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
	public void tick() {
		if (this.level() instanceof ServerLevel level) {
			this.bar.setVisible(false);
			float[] when = this.doing().when();
			if (this.dawn == null || this.dawn.isRemoved() || !this.dawn.isAlive() || when == null || this.moment() > when[1] + FADES) {
				Vec3 at = this.where("chest");
				level.sendParticles(DawnPrint.LIGHT, at.x, at.y, at.z, 60, 2.0, 1.6, 2.0, 0.05);
				this.discard();
				return;
			}
		}
		super.tick();
	}

	@Override
	protected void carry(final Body now) {
		DawnFrame.bears(now, 1.0F, 0.9F, true);
	}

	@Override
	protected void swept(final ServerLevel level, final Body now) {
		this.blows.step(level, now);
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

	/** There is nothing there. */
	@Override
	public boolean hurtServer(final ServerLevel level, final DamageSource source, final float amount) {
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
	public boolean isInWall() {
		return false;
	}

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return null;
	}

	// ── How it looks ───────────────────────────────────────────────

	@Override
	public String hide() {
		return "dawnmane";
	}

	@Override
	public String paint() {
		return "dawnmane_light";
	}

	@Override
	public String glow() {
		return "dawnmane_light_glow";
	}

	@Override
	public void lamps(final float partial, final float[] into) {
		float lit = Math.clamp((this.tickCount + partial) / 6.0F, 0.1F, 1.0F) * 0.75F;
		java.util.Arrays.fill(into, lit);
	}

	@Override
	public long groups() {
		return DawnLooks.WHOLE;
	}

	@Override
	public float reach() {
		return 22.0F;
	}

	@Override
	public float shade() {
		return 0.0F;
	}
}
