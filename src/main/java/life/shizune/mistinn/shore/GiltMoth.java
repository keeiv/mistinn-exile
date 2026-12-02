package life.shizune.mistinn.shore;

import life.shizune.mistinn.bestiary.BestiaryService;
import life.shizune.mistinn.gear.CarriedLight;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 鎏金燈蛾: a big dusk moth of the gilded shore, only ever met round a hunter of the gilded edition. It is drawn to
 * carried light: a hunter with a lantern or a torch in hand finds it out of the mist, circling their head, and now and
 * then it brushes them and leaves them dusted in its gold, shining in the fog for anything that hunts there to see. In
 * the dark, with nothing lit, it only drifts. It does no harm by itself and one blow brings it down; its wing dust is
 * kept and thrown to show where the fog's creatures are.
 */
public class GiltMoth extends Monster {
	/** How far off it notices a carried light. */
	public static final double DRAWN = 24.0;
	/** How close it must come to a hunter's face to dust them. */
	public static final double BRUSH = 1.4;
	/** How long a hunter shines once dusted, and how long before it can dust again. */
	public static final int DUSTED_TICKS = 120;
	public static final int DUST_EVERY = 100;
	private static final DustParticleOptions GOLD = new DustParticleOptions(0xFFD36A, 0.8F);

	private @Nullable BlockPos home;
	private int dustCooldown;
	private float circle;

	public GiltMoth(final EntityType<? extends GiltMoth> type, final Level level) {
		super(type, level);
		this.setNoGravity(true);
		this.xpReward = 1;
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Monster.createMonsterAttributes()
			.add(Attributes.MAX_HEALTH, 4.0)
			.add(Attributes.FLYING_SPEED, 0.6)
			.add(Attributes.MOVEMENT_SPEED, 0.3)
			.add(Attributes.FOLLOW_RANGE, DRAWN);
	}

	/** The hunter it is drawn to: the nearest one carrying light, in reach and not out of play; or none. */
	public @Nullable Player drawnTo() {
		Player best = null;
		double bestDistance = DRAWN * DRAWN;
		for (Player player : this.level().players()) {
			if (player.isSpectator() || player.isCreative() || CarriedLight.bright(player) <= 0) {
				continue;
			}
			double distance = player.distanceToSqr(this);
			if (distance < bestDistance) {
				best = player;
				bestDistance = distance;
			}
		}
		return best;
	}

	@Override
	protected void customServerAiStep(final ServerLevel level) {
		super.customServerAiStep(level);
		if (this.home == null) {
			this.home = this.blockPosition();
		}
		if (this.dustCooldown > 0) {
			this.dustCooldown--;
		}
		Player light = this.drawnTo();
		Vec3 goal;
		if (light != null) {
			// round and round the light, about the height of the hunter's head
			this.circle += 0.12F;
			double radius = 1.2 + 0.4 * Mth.sin(this.tickCount * 0.07F);
			goal = new Vec3(light.getX() + Mth.cos(this.circle) * radius, light.getEyeY() + 0.2 + 0.3 * Mth.sin(this.tickCount * 0.11F),
				light.getZ() + Mth.sin(this.circle) * radius);
			if (this.dustCooldown == 0 && this.position().distanceTo(light.getEyePosition()) < BRUSH) {
				this.dust(level, light);
			}
		} else {
			// a slow drift round where it came up, a little above the ground
			if (this.tickCount % 60 == 0 || this.getDeltaMovement().lengthSqr() < 1.0E-4) {
				this.circle = this.random.nextFloat() * Mth.TWO_PI;
			}
			goal = new Vec3(this.home.getX() + 0.5 + Mth.cos(this.circle) * 3.0, this.home.getY() + 1.6 + 0.5 * Mth.sin(this.tickCount * 0.05F),
				this.home.getZ() + 0.5 + Mth.sin(this.circle) * 3.0);
		}
		Vec3 to = goal.subtract(this.position());
		Vec3 pull = to.lengthSqr() > 1.0E-4 ? to.normalize().scale(0.045) : Vec3.ZERO;
		// a moth's flight: pulled toward where it wants to be, and always a little unsteady
		Vec3 flutter = new Vec3((this.random.nextFloat() - 0.5F) * 0.03, (this.random.nextFloat() - 0.5F) * 0.03, (this.random.nextFloat() - 0.5F) * 0.03);
		Vec3 move = this.getDeltaMovement().scale(0.88).add(pull).add(flutter);
		double cap = light != null ? 0.32 : 0.14;
		if (move.length() > cap) {
			move = move.normalize().scale(cap);
		}
		this.setDeltaMovement(move);
		if (move.horizontalDistanceSqr() > 1.0E-4) {
			float yaw = (float) (Mth.atan2(move.z, move.x) * Mth.RAD_TO_DEG) - 90.0F;
			this.setYRot(yaw);
			this.yBodyRot = yaw;
			this.yHeadRot = yaw;
		}
	}

	/** It brushes a hunter and leaves them dusted gold: they shine in the fog for a while. */
	public void dust(final ServerLevel level, final Player hunter) {
		hunter.addEffect(new MobEffectInstance(MobEffects.GLOWING, DUSTED_TICKS, 0, false, true), this);
		this.dustCooldown = DUST_EVERY;
		level.sendParticles(GOLD, hunter.getX(), hunter.getY() + 1.4, hunter.getZ(), 14, 0.35, 0.5, 0.35, 0.01);
		level.playSound(null, hunter.getX(), hunter.getY() + 1.4, hunter.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, this.getSoundSource(), 0.6F, 1.6F);
		if (hunter instanceof ServerPlayer player) {
			BestiaryService.met(player, this);
			life.shizune.mistinn.achievement.AchievementService.grant(player, life.shizune.mistinn.achievement.Achievement.GILT_DUSTED);
		}
	}

	@Override
	public void aiStep() {
		super.aiStep();
		if (this.level() instanceof ServerLevel level && this.tickCount % 8 == 0) {
			level.sendParticles(GOLD, this.getX(), this.getY() + 0.2, this.getZ(), 1, 0.15, 0.05, 0.15, 0.0);
		}
	}

	@Override
	public void travel(final Vec3 input) {
		this.move(net.minecraft.world.entity.MoverType.SELF, this.getDeltaMovement());
	}

	@Override
	public boolean causeFallDamage(final double distance, final float multiplier, final DamageSource source) {
		return false;
	}

	@Override
	protected void checkFallDamage(final double y, final boolean onGround, final BlockState state, final BlockPos pos) {
	}

	@Override
	public boolean isPushable() {
		return false;
	}

	@Override
	protected void doPush(final net.minecraft.world.entity.Entity entity) {
	}

	@Override
	public boolean removeWhenFarAway(final double distance) {
		return distance > 64.0 * 64.0;
	}

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return null;
	}

	@Override
	protected SoundEvent getHurtSound(final DamageSource source) {
		return SoundEvents.BAT_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return SoundEvents.BAT_DEATH;
	}

	@Override
	protected float getSoundVolume() {
		return 0.4F;
	}

	@Override
	public float getVoicePitch() {
		return 1.4F + this.random.nextFloat() * 0.2F;
	}

	@Override
	protected void playStepSound(final BlockPos pos, final BlockState state) {
	}

	/** Never a hunter's foe by sight: it is drawn to their light, not their blood. */
	@Override
	public boolean canAttack(final net.minecraft.world.entity.LivingEntity target) {
		return false;
	}

	/** The moth's wings beat this fast now, for the model: quicker when it is drawn to a light. */
	public float beat() {
		return this.getDeltaMovement().length() > 0.15 ? 1.0F : 0.6F;
	}
}
