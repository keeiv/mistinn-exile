package life.shizune.mistinn.hunt;

import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A boulder (or a lump of ice, a clot of magma, a snowball as big as a hunter) torn up and thrown by a great beast. It
 * flies in a high arc to where its quarry stood, and the ground there is marked as it comes, so a hunter who watches the
 * sky has time to move. Where it lands it bursts: whoever is near is struck and thrown and takes the thrower's element.
 * It never leaves a hole or a block behind.
 */
public class Boulder extends Entity {
	private static final EntityDataAccessor<Integer> DATA_BLOCK = SynchedEntityData.defineId(Boulder.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Float> DATA_SCALE = SynchedEntityData.defineId(Boulder.class, EntityDataSerializers.FLOAT);
	/** How hard it falls, blocks a tick each tick. */
	public static final double GRAVITY = 0.06;
	/** The longest it flies before it bursts wherever it is. */
	public static final int LONGEST = 120;
	private static final DustParticleOptions MARK = new DustParticleOptions(0xD03020, 1.6F);

	private @Nullable UUID thrower;
	private Vec3 landing = Vec3.ZERO;
	private float damage;
	private double reach;

	public Boulder(final EntityType<? extends Boulder> type, final Level level) {
		super(type, level);
		this.noPhysics = false;
	}

	/** Throws one from a point at a spot on the ground, landing in about this many ticks. */
	public static @Nullable Boulder hurl(final ServerLevel level, final HuntBeast by, final Vec3 from, final Vec3 at, final BlockState block, final float scale,
		final float damage, final double reach, final int ticks) {
		Boulder boulder = life.shizune.mistinn.registry.HuntEntities.BOULDER.create(level, net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
		if (boulder == null) {
			return null;
		}
		boulder.snapTo(from.x, from.y, from.z, 0.0F, 0.0F);
		boulder.entityData.set(DATA_BLOCK, Block.getId(block));
		boulder.entityData.set(DATA_SCALE, scale);
		boulder.thrower = by.getUUID();
		boulder.landing = at;
		boulder.damage = damage;
		boulder.reach = reach;
		double t = Math.max(6, ticks);
		Vec3 d = at.subtract(from);
		boulder.setDeltaMovement(d.x / t, (d.y + 0.5 * GRAVITY * t * t) / t, d.z / t);
		level.addFreshEntity(boulder);
		return boulder;
	}

	@Override
	protected void defineSynchedData(final SynchedEntityData.Builder builder) {
		builder.define(DATA_BLOCK, Block.getId(Blocks.STONE.defaultBlockState()));
		builder.define(DATA_SCALE, 1.5F);
	}

	/** What it is made of, as it is drawn. */
	public BlockState block() {
		return Block.stateById(this.entityData.get(DATA_BLOCK));
	}

	/** How big it is drawn, in blocks across. */
	public float scale() {
		return this.entityData.get(DATA_SCALE);
	}

	@Override
	public void tick() {
		super.tick();
		Vec3 v = this.getDeltaMovement();
		this.setDeltaMovement(v.x, v.y - GRAVITY, v.z);
		this.move(MoverType.SELF, this.getDeltaMovement());
		if (!(this.level() instanceof ServerLevel level)) {
			return;
		}
		if (this.tickCount % 2 == 0) {
			// the spot it will come down on, marked so a hunter can see it coming
			for (int i = 0; i < 10; i++) {
				double a = i * Math.PI * 2.0 / 10.0 + this.tickCount * 0.1;
				level.sendParticles(MARK, this.landing.x + Math.cos(a) * this.reach * 0.7, this.landing.y + 0.15, this.landing.z + Math.sin(a) * this.reach * 0.7,
					1, 0.0, 0.0, 0.0, 0.0);
			}
		}
		boolean struck = !level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(this.scale() * 0.4),
			e -> e.isAlive() && !(e instanceof GreatBeast)).isEmpty();
		if (this.onGround() || this.horizontalCollision || this.verticalCollision || struck || this.tickCount > LONGEST || this.isInWater()) {
			this.burst(level);
		}
	}

	private void burst(final ServerLevel level) {
		Vec3 at = this.position();
		if (this.thrower != null && level.getEntity(this.thrower) instanceof HuntBeast beast && beast.isAlive()) {
			beast.landed(level, at, this.block(), this.damage, this.reach);
		}
		this.discard();
	}

	@Override
	public boolean hurtServer(final ServerLevel level, final DamageSource source, final float amount) {
		return false;
	}

	@Override
	public boolean isPickable() {
		return false;
	}

	@Override
	protected void readAdditionalSaveData(final ValueInput input) {
		// a boulder in the air when the world was left is gone when it comes back
		this.discard();
	}

	@Override
	protected void addAdditionalSaveData(final ValueOutput output) {
	}

	/** Where it is aimed, for the client game test. */
	public BlockPos aimedAt() {
		return BlockPos.containing(this.landing);
	}
}
