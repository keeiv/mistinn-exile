package life.shizune.mistinn.comrade;

import java.util.List;

import life.shizune.mistinn.dragon.DragonOmen;
import life.shizune.mistinn.dragon.DragonQuarter;
import life.shizune.mistinn.dragon.WhiteDragon;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * An arrow off the bow of one of those who came along. It meets the dragon and the ground and nobody else. One that is lit
 * goes off where it strikes, or stays there, carried about by whatever it stuck in, until its turn comes.
 */
public final class ComradeArrow extends Entity {
	private static final EntityDataAccessor<Boolean> DATA_LIT = SynchedEntityData.defineId(ComradeArrow.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Boolean> DATA_STUCK = SynchedEntityData.defineId(ComradeArrow.class, EntityDataSerializers.BOOLEAN);
	/** Blocks a tick, and how much faster it falls each tick. */
	static final double FAST = 3.2;
	static final double FALLS = 0.03;
	private static final int LONGEST = 60;
	/** How long one that struck only the ground is left standing in it. */
	private static final int STANDS = 40;
	/** What one that stays does as it goes in, before it goes off. */
	private static final float PRICK = 1.0F;
	private @Nullable Comrade by;
	private float harm;
	/** The game time at which it goes off, for one that waits its turn; 0 for one that does not. */
	private long due;
	private int box = -1;
	private Vec3 off = Vec3.ZERO;
	private int stood;

	public ComradeArrow(final EntityType<? extends ComradeArrow> type, final Level level) {
		super(type, level);
	}

	/** Let go of: whose it is, which way it goes, what it does, and for one that waits, until when. */
	void looses(final Comrade by, final Vec3 from, final Vec3 way, final float harm, final boolean lit, final long due) {
		this.by = by;
		this.harm = harm;
		this.due = due;
		this.entityData.set(DATA_LIT, lit);
		this.setPos(from);
		this.setDeltaMovement(way.scale(FAST));
		this.turns();
		this.setOldPosAndRot();
	}

	@Override
	protected void defineSynchedData(final SynchedEntityData.Builder builder) {
		builder.define(DATA_LIT, false);
		builder.define(DATA_STUCK, false);
	}

	/** Whether there is something on it that will go off. */
	public boolean lit() {
		return this.entityData.get(DATA_LIT);
	}

	@Override
	public void tick() {
		super.tick();
		if (this.level() instanceof ServerLevel level) {
			this.goes(level);
		} else if (this.lit()) {
			Vec3 tail = this.position().subtract(this.getLookAngle().scale(0.4));
			this.level().addParticle(this.entityData.get(DATA_STUCK) ? ParticleTypes.SMALL_FLAME : ParticleTypes.SMOKE, tail.x, tail.y, tail.z, 0.0, 0.01, 0.0);
		}
	}

	private void goes(final ServerLevel level) {
		WhiteDragon dragon = this.by == null ? null : this.by.dragon();
		if (this.by == null || this.by.isRemoved() || this.tickCount > LONGEST + STANDS) {
			this.discard();
			return;
		}
		if (this.entityData.get(DATA_STUCK)) {
			this.stays(level, dragon);
			return;
		}
		Vec3 from = this.position();
		Vec3 to = from.add(this.getDeltaMovement());
		HitResult ground = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
		boolean wall = ground.getType() != HitResult.Type.MISS;
		Vec3 end = wall ? ground.getLocation() : to;
		Vec3 met = dragon == null ? null : dragon.crossed(from, end, 0.05);
		if (met != null) {
			this.setPos(met);
			this.strikes(level, dragon, met);
			return;
		}
		this.setPos(end);
		if (wall) {
			this.setDeltaMovement(Vec3.ZERO);
			this.entityData.set(DATA_STUCK, true);
			level.playSound(null, this.blockPosition(), SoundEvents.ARROW_HIT, SoundSource.NEUTRAL, 0.6F, 1.1F);
			if (this.lit() && this.due == 0L) {
				this.bursts(level);
			}
			return;
		}
		this.setDeltaMovement(this.getDeltaMovement().add(0.0, -FALLS, 0.0));
		this.turns();
		if (this.tickCount > LONGEST) {
			this.discard();
		}
	}

	private void strikes(final ServerLevel level, final WhiteDragon dragon, final Vec3 met) {
		List<DragonOmen.Spot> spots = DragonOmen.spots(dragon);
		this.box = ComradeActs.nearest(spots, met);
		level.playSound(null, met.x, met.y, met.z, SoundEvents.ARROW_HIT, SoundSource.NEUTRAL, 0.8F, 1.0F);
		if (this.due > level.getGameTime() + 1L) {
			this.off = met.subtract(spots.get(this.box).box().getCenter());
			this.setDeltaMovement(Vec3.ZERO);
			this.entityData.set(DATA_STUCK, true);
			ComradeActs.blow(level, this.by, dragon, spots.get(this.box).quarter(), this, PRICK * this.by.share());
			return;
		}
		boolean hurt = ComradeActs.blow(level, this.by, dragon, spots.get(this.box).quarter(), this, this.harm);
		this.opened(spots.get(this.box).quarter());
		this.by.mind.cut(hurt);
		if (this.lit()) {
			this.bursts(level);
		} else {
			level.sendParticles(ParticleTypes.CRIT, met.x, met.y, met.z, 4, 0.1, 0.1, 0.1, 0.15);
			this.discard();
		}
	}

	/** In whatever it struck, and goes where that goes. */
	private void stays(final ServerLevel level, final @Nullable WhiteDragon dragon) {
		if (this.box >= 0) {
			if (dragon == null) {
				this.discard();
				return;
			}
			DragonOmen.Spot spot = DragonOmen.spots(dragon).get(this.box);
			this.setPos(spot.box().getCenter().add(this.off));
			if (level.getGameTime() >= this.due) {
				this.by.mind.cut(ComradeActs.blow(level, this.by, dragon, spot.quarter(), this, this.harm));
				this.opened(spot.quarter());
				this.bursts(level);
			}
		} else if (this.due > 0L && level.getGameTime() >= this.due) {
			this.bursts(level);
		} else if (++this.stood > STANDS && this.due == 0L) {
			this.discard();
		}
	}

	/** One that goes off in a part of it leaves that open for the hunter for a while. */
	private void opened(final DragonQuarter quarter) {
		if (this.lit() && this.by.band() != null) {
			this.by.band().songs().opens(quarter);
		}
	}

	/** Gone off: to be seen and heard, and no harm to anybody but what it struck. */
	private void bursts(final ServerLevel level) {
		level.sendParticles(ParticleTypes.EXPLOSION, this.getX(), this.getY(), this.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
		level.sendParticles(ParticleTypes.FLAME, this.getX(), this.getY(), this.getZ(), 12, 0.2, 0.2, 0.2, 0.09);
		level.sendParticles(ParticleTypes.SMOKE, this.getX(), this.getY(), this.getZ(), 8, 0.3, 0.3, 0.3, 0.03);
		level.playSound(null, this.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.NEUTRAL, 0.45F, 1.5F + 0.1F * (this.getId() % 3));
		this.discard();
	}

	/** Its point the way it goes. */
	private void turns() {
		Vec3 way = this.getDeltaMovement();
		if (way.lengthSqr() > 1.0E-6) {
			this.setYRot(Comrade.yaw(way));
			this.setXRot((float) -(Mth.atan2(way.y, way.horizontalDistance()) * Mth.RAD_TO_DEG));
		}
	}

	@Override
	public boolean hurtServer(final ServerLevel level, final DamageSource source, final float amount) {
		return false;
	}

	@Override
	protected void readAdditionalSaveData(final ValueInput input) {
	}

	@Override
	protected void addAdditionalSaveData(final ValueOutput output) {
	}
}
