package life.shizune.mistinn.cunning;

import life.shizune.mistinn.stamina.RollService;
import life.shizune.mistinn.weapon.ParryService;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 魚鉤: the hook a creature's rod throws at a hunter, on a line from its hand. It flies a short arc and catches only the
 * hunter it was thrown at. Caught, the hunter feels the line go taut and, a breath later, is reeled in toward the
 * creature: about four blocks, a little off the ground, and no harm in it, not even from the fall. A roll in that breath, or the line taking a
 * raised shield or guard, and the hook comes away. A hook that has caught nothing is drawn back, and none outlives
 * the creature, the throw, or a load of the world.
 */
public class RodHook extends Projectile {
	/** Speed lost to the fall each tick, and kept through the air. */
	public static final double GRAVITY = 0.04;
	public static final double DRAG = 0.99;
	/** Ticks a caught hunter has to roll free before being reeled in. */
	public static final int TAUT = 6;
	/** How hard the reel pulls, across and up. */
	public static final double REEL = 0.65;
	public static final double LIFT = 0.35;
	/** How long a hook that catches nothing stays out, and how far the line reaches before it snaps. */
	public static final int LIFE = 40;
	public static final double LINE = 20.0;
	/** Reels so far (for tests). */
	public static int reels;

	private int age;
	private int target = -1;
	/** Ticks since it caught its hunter, or -1 while it is still flying. */
	private int caught = -1;

	public RodHook(final EntityType<? extends RodHook> type, final Level level) {
		super(type, level);
	}

	@Override
	protected void defineSynchedData(final SynchedEntityData.Builder builder) {
	}

	/** Throws the hook from the creature's hand at the hunter, to come down where they stand now. */
	public void cast(final Mob owner, final ServerPlayer hunter) {
		this.setOwner(owner);
		this.target = hunter.getId();
		Vec3 at = hunter.position().add(0.0, hunter.getBbHeight() * 0.5, 0.0);
		Vec3 d = at.subtract(this.position());
		int ticks = Math.max(6, (int) Math.ceil(d.horizontalDistance() / 1.1));
		// each tick the fall is taken before the move, and the drag after it; near enough for a short throw
		double vy = d.y / ticks + GRAVITY * (ticks + 1) / 2.0;
		this.setDeltaMovement(d.x / ticks, vy, d.z / ticks);
	}

	/** Whether the hook is fast in its hunter now. */
	public boolean caught() {
		return this.caught >= 0;
	}

	@Override
	public void tick() {
		super.tick();
		if (!(this.level() instanceof ServerLevel level)) {
			Vec3 velocity = this.getDeltaMovement();
			this.setPos(this.position().add(velocity));
			return;
		}
		Entity owner = this.getOwner();
		Entity found = level.getEntity(this.target);
		if (!(owner instanceof Mob mob) || !mob.isAlive() || !(found instanceof ServerPlayer hunter) || !hunter.isAlive()
			|| owner.distanceTo(this) > LINE || ++this.age > LIFE + TAUT) {
			this.discard();
			return;
		}
		if (this.caught >= 0) {
			this.hold(level, mob, hunter);
			return;
		}
		Vec3 velocity = this.getDeltaMovement().add(0.0, -GRAVITY, 0.0).scale(DRAG);
		this.setDeltaMovement(velocity);
		Vec3 from = this.position();
		Vec3 to = from.add(velocity);
		if (hunter.getBoundingBox().inflate(0.3).clip(from, to).isPresent() || hunter.getBoundingBox().inflate(0.3).contains(from)) {
			this.meet(level, hunter);
			return;
		}
		if (level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() != HitResult.Type.MISS
			|| this.age > LIFE) {
			// it caught nothing: drawn back
			this.discard();
			return;
		}
		this.setPos(to);
	}

	/** The hook reaches its hunter: it catches them, unless a guard takes it or a roll carries them past. */
	private void meet(final ServerLevel level, final ServerPlayer hunter) {
		if (RollService.dodging(hunter)) {
			// rolled under it: it flies on
			this.setPos(this.position().add(this.getDeltaMovement()));
			return;
		}
		if (hunter.isBlocking() || ParryService.guarding(hunter)) {
			level.playSound(null, hunter.getX(), hunter.getY(), hunter.getZ(), SoundEvents.SHIELD_BLOCK.value(), SoundSource.PLAYERS, 0.8F, 1.2F);
			this.discard();
			return;
		}
		this.caught = 0;
		this.setDeltaMovement(Vec3.ZERO);
		level.playSound(null, hunter.getX(), hunter.getY(), hunter.getZ(), SoundEvents.FISHING_BOBBER_SPLASH, SoundSource.HOSTILE, 0.6F, 1.6F);
	}

	/** Fast in its hunter: it rides with them, and when the line is taut it reels them in. */
	private void hold(final ServerLevel level, final Mob mob, final ServerPlayer hunter) {
		this.setPos(hunter.getX(), hunter.getY() + hunter.getBbHeight() * 0.5, hunter.getZ());
		if (RollService.dodging(hunter) || hunter.isBlocking() || ParryService.guarding(hunter)) {
			// a roll or a raised guard shakes the hook loose
			level.playSound(null, hunter.getX(), hunter.getY(), hunter.getZ(), SoundEvents.FISHING_BOBBER_RETRIEVE, SoundSource.HOSTILE, 0.8F, 1.4F);
			this.discard();
			return;
		}
		if (++this.caught < TAUT) {
			return;
		}
		Vec3 toward = mob.position().subtract(hunter.position()).multiply(1.0, 0.0, 1.0);
		if (toward.lengthSqr() > 1.0E-6) {
			Vec3 pull = toward.normalize().scale(REEL);
			hunter.setDeltaMovement(pull.x, LIFT, pull.z);
			hunter.syncVelocity = true;
			Rod.forgive(hunter);
		}
		reels++;
		mob.swing(net.minecraft.world.InteractionHand.OFF_HAND, net.minecraft.world.item.component.SwingAnimation.DEFAULT, false);
		level.playSound(null, mob.getX(), mob.getY(), mob.getZ(), SoundEvents.FISHING_BOBBER_RETRIEVE, SoundSource.HOSTILE, 1.0F, 0.8F);
		this.discard();
	}

	@Override
	public boolean hurtServer(final ServerLevel level, final DamageSource source, final float amount) {
		return false;
	}

	@Override
	public boolean shouldBeSaved() {
		// a throw does not outlast the world being put away
		return false;
	}

	/** The creature on the other end of the line, on either side. */
	public @Nullable Mob caster() {
		return this.getOwner() instanceof Mob mob ? mob : null;
	}
}
