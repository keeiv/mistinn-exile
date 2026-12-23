package life.shizune.mistinn.hunt;

import java.util.List;
import life.shizune.mistinn.registry.HuntItems;
import life.shizune.mistinn.registry.HuntSounds;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 磨晶獸: a great burrowing beast of the deep caves, a pangolin grown to the size of a cart, that grinds ore in its
 * gizzard and wears what it swallowed as crystal grown out through its shell. It bulls through stone to reach a quarry,
 * swipes with its two great digging claws, dives into the ground and bursts up under its quarry's feet (the ground
 * shakes and cracks at the spot first), and curls into a ball to roll at a quarry farther off (stunned a while if the
 * roll ends against stone). Raging, it sprays crystal grit that slows.
 * <p>
 * Its claws break (and its swipe goes light), its shell breaks (and loses most of its armour), and its head breaks (and
 * the ground warns longer before it bursts up). Hammers crack its shell; shots and edges skate off it; curled, it takes
 * half of everything.
 */
public class Grindmaw extends GreatBeast {
	public static final int NONE = 0;
	public static final int SWIPE_WINDUP = 1;
	public static final int SWIPE = 2;
	public static final int BURROW = 3;
	public static final int UNDER = 4;
	public static final int EMERGE = 5;
	public static final int ROLL_WINDUP = 6;
	public static final int ROLL = 7;
	public static final int SPRAY_WINDUP = 8;
	public static final int SPRAY = 9;
	public static final int STUNNED = 10;
	public static final int ROAR = 11;

	public static final float SWIPE_DAMAGE = 11.0F;
	public static final float SWIPE_DAMAGE_BROKEN = 6.0F;
	public static final int BURROW_TIME = 20;
	public static final int UNDER_TIME = 50;
	public static final int WARN = 16;
	public static final int WARN_BROKEN = 26;
	public static final float EMERGE_DAMAGE = 14.0F;
	public static final double EMERGE_REACH = 3.0;
	public static final float ROLL_DAMAGE = 14.0F;
	public static final double ROLL_SPEED = 0.75;
	public static final int ROLL_TIME = 40;
	public static final double SPRAY_REACH = 7.0;
	public static final float SPRAY_DAMAGE = 4.0F;
	public static final int STUN = 60;
	public static final int ROAR_TIME = 30;
	/** How much armour a broken shell takes away. */
	public static final double SHELL_LOSS = 8.0;
	/** How hard a block it will grind through: nothing tougher than this. */
	public static final float GRINDS = 30.0F;

	private static final List<BeastPart> PARTS = List.of(
		new BeastPart("head", new Vec3(-0.61, 0.28, 0.94), new Vec3(0.61, 1.22, 2.34), 60.0F, List.of(
			new BeastPart.Drop(HuntItems.GRINDMAW_SHELL, 2, 1.0F))),
		new BeastPart("claws", new Vec3(-1.59, 0.0, 0.28), new Vec3(1.59, 1.13, 1.59), 65.0F, List.of(
			new BeastPart.Drop(HuntItems.GRINDMAW_SHELL, 2, 1.0F), new BeastPart.Drop(HuntItems.GRINDMAW_GIZZARD, 1, 0.4F))),
		new BeastPart("shell", new Vec3(-1.13, 0.7, -1.17), new Vec3(1.13, 2.63, 1.08), 110.0F, List.of(
			new BeastPart.Drop(HuntItems.GRINDMAW_GIZZARD, 1, 1.0F), new BeastPart.Drop(HuntItems.GRINDMAW_GEM, 1, 0.10F))),
		new BeastPart("body", new Vec3(-1.2, 0.0, -2.6), new Vec3(1.2, 1.5, 1.2), Float.MAX_VALUE, List.of()));
	private static final List<HuntRewards.Reward> REWARDS = List.of(
		new HuntRewards.Reward(HuntItems.GRINDMAW_SHELL, 2, 40),
		new HuntRewards.Reward(HuntItems.GRINDMAW_SHELL, 3, 15),
		new HuntRewards.Reward(HuntItems.GRINDMAW_GIZZARD, 1, 22),
		new HuntRewards.Reward(Items.DIAMOND, 1, 8),
		new HuntRewards.Reward(Items.AMETHYST_SHARD, 8, 8),
		new HuntRewards.Reward(Items.RAW_GOLD, 6, 4),
		new HuntRewards.Reward(HuntItems.GRINDMAW_GEM, 1, 3));

	private Vec3 rush = Vec3.ZERO;
	private @Nullable Vec3 spot;
	private boolean roared;
	/** Loaded from a save: it may have been under the ground, and comes up first. */
	private boolean surface;
	private boolean dug;

	public Grindmaw(final EntityType<? extends Grindmaw> type, final Level level) {
		super(type, level);
		this.xpReward = 150;
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Monster.createMonsterAttributes()
			.add(Attributes.MAX_HEALTH, 380.0)
			.add(Attributes.ARMOR, 16.0)
			.add(Attributes.ARMOR_TOUGHNESS, 4.0)
			.add(Attributes.ATTACK_DAMAGE, 11.0)
			.add(Attributes.MOVEMENT_SPEED, 0.22)
			.add(Attributes.FOLLOW_RANGE, 40.0)
			.add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
			.add(Attributes.STEP_HEIGHT, 1.1);
	}

	@Override
	public float tremor(final int move) {
		return switch (move) {
			case EMERGE -> 1.0F;
			case STUNNED -> 0.6F;
			case ROAR -> 0.5F;
			case BURROW -> 0.3F;
			default -> 0.0F;
		};
	}

	@Override
	protected List<BeastPart> parts() {
		return PARTS;
	}

	@Override
	protected double length() {
		return 5.0;
	}

	@Override
	protected List<HuntRewards.Reward> rewards() {
		return REWARDS;
	}

	/** Whether it is under the ground, out of reach. */
	public boolean buried() {
		return this.move() == UNDER || this.move() == BURROW && this.moveTimer < BURROW_TIME / 2;
	}

	@Override
	public boolean hurtServer(final ServerLevel level, final DamageSource source, final float amount) {
		if (this.buried() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
			return false;
		}
		return super.hurtServer(level, source, amount);
	}

	@Override
	protected float resist(final DamageSource source, final @Nullable BeastPart part) {
		float curled = this.move() == ROLL || this.move() == ROLL_WINDUP ? 0.5F : 1.0F;
		if (source.is(DamageTypeTags.IS_EXPLOSION)) {
			return 0.6F * curled;
		}
		boolean shell = part != null && part.id().equals("shell") && !this.broken("shell");
		if (source.is(DamageTypeTags.IS_PROJECTILE)) {
			return (shell ? 0.4F : 0.8F) * curled;
		}
		ItemStack weapon = source.getWeaponItem();
		WeaponStyle style = weapon == null ? null : WeaponStyle.of(weapon);
		if (shell) {
			return (style == WeaponStyle.SMASH ? 1.3F : style == WeaponStyle.CLEAVE ? 1.0F : 0.6F) * curled;
		}
		return curled;
	}

	@Override
	protected void broke(final ServerLevel level, final BeastPart part) {
		if (part.id().equals("shell")) {
			AttributeInstance armor = this.getAttribute(Attributes.ARMOR);
			if (armor != null) {
				armor.setBaseValue(Math.max(0.0, armor.getBaseValue() - SHELL_LOSS));
			}
		}
	}

	// ── The fight ──────────────────────────────────────────────────

	/** Whatever broke off its digging, it is a thing of flesh again, and out of the ground. */
	@Override
	public void tick() {
		super.tick();
		if (!this.level().isClientSide() && this.noPhysics && this.move() != BURROW && this.move() != UNDER) {
			this.noPhysics = false;
			this.setNoGravity(false);
			this.setInvisible(false);
			for (int i = 0; i < 6 && this.isInWall(); i++) {
				this.setPos(this.getX(), this.getY() + 0.5, this.getZ());
			}
		}
	}

	/** It starts under the ground, digging toward this hunter, and bursts up under them a while later. */
	@Override
	public void dig(final LivingEntity quarry) {
		this.setTarget(quarry);
		this.roared = true;
		this.dug = true;
		this.noPhysics = true;
		this.setNoGravity(true);
		this.setInvisible(true);
		this.begin(UNDER, UNDER_TIME * 2);
	}

	@Override
	protected void fight(final ServerLevel level, final @Nullable LivingEntity target) {
		if (this.surface) {
			this.surface = false;
			if (this.isInWall()) {
				this.emerge(level, this.position().add(0.0, 3.2, 0.0));
				return;
			}
		}
		if (this.horizontalCollision && !this.buried()) {
			this.grind(level, this.getBoundingBox().inflate(0.4, 0.0, 0.4).move(0.0, 0.3, 0.0));
		}
		int move = this.move();
		if (move != NONE) {
			this.runMove(level, move, target);
			return;
		}
		if (target == null) {
			this.roared = false;
			return;
		}
		if (!this.roared && !this.mind().introduced()) {
			this.roared = true;
			this.begin(ROAR, ROAR_TIME);
			this.playSound(HuntSounds.GRINDMAW_ROAR, 4.0F, 0.8F);
			return;
		}
		double d = this.distanceTo(target) - this.getBbWidth() * 0.5;
		this.getLookControl().setLookAt(target, 20.0F, 20.0F);
		if (--this.gap > 0 && !this.mind().cuts(target, 2.5)) {
			if (d > 2.5) {
				// it goes straight at its quarry, grinding through what is in the way
				this.getMoveControl().setWantedPosition(target.getX(), target.getY(), target.getZ(), 1.0);
			} else {
				this.face(target, 8.0F);
			}
			return;
		}
		float roll = this.random.nextFloat();
		if (d < 3.5) {
			if (this.angry() && roll < 0.3F) {
				this.begin(SPRAY_WINDUP, this.windup(18));
			} else if (roll < 0.75F) {
				this.begin(SWIPE_WINDUP, this.windup(16));
			} else {
				this.begin(BURROW, BURROW_TIME);
				this.playSound(HuntSounds.GRINDMAW_DIG, 3.0F, 0.8F);
			}
		} else if (d < 9.0) {
			if (this.angry() && roll < 0.25F) {
				this.begin(SPRAY_WINDUP, this.windup(18));
			} else if (roll < 0.6F) {
				this.begin(ROLL_WINDUP, this.windup(16));
			} else {
				this.begin(BURROW, BURROW_TIME);
				this.playSound(HuntSounds.GRINDMAW_DIG, 3.0F, 0.8F);
			}
		} else {
			this.begin(roll < 0.5F ? ROLL_WINDUP : BURROW, roll < 0.5F ? this.windup(16) : BURROW_TIME);
		}
	}

	private void runMove(final ServerLevel level, final int move, final @Nullable LivingEntity target) {
		this.moveTimer--;
		switch (move) {
			case ROAR -> {
				if (this.moveTimer == ROAR_TIME - 6) {
					for (Player hunter : level.getEntitiesOfClass(Player.class, this.getBoundingBox().inflate(12.0))) {
						hunter.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 30, 3));
					}
				}
				if (this.moveTimer <= 0) {
					this.end(10);
				}
			}
			case SWIPE_WINDUP, ROLL_WINDUP, SPRAY_WINDUP -> {
				if (target != null) {
					this.face(target, 6.0F);
				}
				if (this.moveTimer <= 0) {
					this.release(level, move);
				}
			}
			case SWIPE -> {
				if (this.moveTimer == 3) {
					this.strike(level, this.ahead(2.0, 0.6), 2.0 * this.size(), this.broken("claws") ? SWIPE_DAMAGE_BROKEN : SWIPE_DAMAGE, 1.4);
					this.playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 2.0F, 0.5F);
				}
				if (this.moveTimer <= 0) {
					this.end(30);
				}
			}
			case BURROW -> this.burrow(level);
			case UNDER -> this.under(level, target);
			case EMERGE -> {
				if (this.moveTimer <= 0) {
					this.end(40);
				}
			}
			case ROLL -> this.roll(level, target);
			case SPRAY -> this.spray(level);
			case STUNNED -> {
				if (this.tickCount % 6 == 0) {
					level.sendParticles(ParticleTypes.CRIT, this.getX(), this.getY() + this.getBbHeight() + 0.4, this.getZ(), 4, 0.6, 0.1, 0.6, 0.0);
				}
				if (this.moveTimer <= 0) {
					this.end(20);
				}
			}
			default -> this.end(20);
		}
	}

	private void release(final ServerLevel level, final int windup) {
		switch (windup) {
			case SWIPE_WINDUP -> this.begin(SWIPE, 8);
			case ROLL_WINDUP -> {
				this.begin(ROLL, ROLL_TIME);
				float yaw = this.getYRot() * Mth.DEG_TO_RAD;
				this.rush = new Vec3(-Mth.sin(yaw), 0.0, Mth.cos(yaw)).scale(ROLL_SPEED);
				this.playSound(SoundEvents.ARMADILLO_ROLL, 3.0F, 0.5F);
			}
			case SPRAY_WINDUP -> this.begin(SPRAY, 20);
			default -> this.end(20);
		}
	}

	/** Digging down: it sinks out of sight. */
	private void burrow(final ServerLevel level) {
		this.getNavigation().stop();
		this.noPhysics = true;
		this.setNoGravity(true);
		this.setDeltaMovement(Vec3.ZERO);
		this.setPos(this.getX(), this.getY() - 0.16, this.getZ());
		this.dust(level, this.position(), 8);
		if (this.moveTimer <= 0) {
			this.setInvisible(true);
			this.begin(UNDER, UNDER_TIME);
		}
	}

	/** Under the ground: it waits, then marks where its quarry stands, and the ground there shakes before it bursts up. */
	private void under(final ServerLevel level, final @Nullable LivingEntity target) {
		this.setDeltaMovement(Vec3.ZERO);
		int warn = this.broken("head") ? WARN_BROKEN : WARN;
		if (this.moveTimer == warn) {
			this.spot = target != null ? target.position() : this.position().add(0.0, 3.2, 0.0);
		}
		if (this.spot != null && this.moveTimer <= warn) {
			this.dust(level, this.spot, 6);
			if (this.moveTimer % 5 == 0) {
				level.playSound(null, this.spot.x, this.spot.y, this.spot.z, HuntSounds.GRINDMAW_DIG, SoundSource.HOSTILE, 2.0F, 0.6F);
			}
		}
		if (this.moveTimer <= 0) {
			this.emerge(level, this.spot != null ? this.spot : this.position().add(0.0, 3.2, 0.0));
		}
	}

	private void emerge(final ServerLevel level, final Vec3 at) {
		this.noPhysics = false;
		this.setNoGravity(false);
		this.setInvisible(false);
		this.setPos(at.x, at.y, at.z);
		this.grind(level, this.getBoundingBox());
		if (this.dug) {
			// its lair is where it came up, not the solid rock it came from
			this.dug = false;
			this.home = this.blockPosition();
		}
		this.begin(EMERGE, 16);
		this.spot = null;
		for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(EMERGE_REACH * this.size()),
			e -> e != this && e.isAlive() && !(e instanceof GreatBeast))) {
			if (this.hit(level, victim, EMERGE_DAMAGE)) {
				victim.push(0.0, 1.1, 0.0);
				victim.syncVelocity = true;
			}
		}
		this.dust(level, at, 60);
		level.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y + 0.5, at.z, 3, 1.0, 0.3, 1.0, 0.0);
		level.playSound(null, at.x, at.y, at.z, HuntSounds.GRINDMAW_EMERGE, SoundSource.HOSTILE, 4.0F, 0.8F);
	}

	private void roll(final ServerLevel level, final @Nullable LivingEntity target) {
		if (target != null && this.moveTimer > ROLL_TIME / 2) {
			// it leans a little toward its quarry early in the roll, then holds its line
			Vec3 want = target.position().subtract(this.position()).multiply(1.0, 0.0, 1.0);
			if (want.lengthSqr() > 1.0E-4) {
				this.rush = this.rush.scale(0.92).add(want.normalize().scale(ROLL_SPEED * 0.08)).normalize().scale(ROLL_SPEED);
			}
		}
		this.setDeltaMovement(this.rush.x, this.getDeltaMovement().y, this.rush.z);
		this.setYRot((float) (Mth.atan2(this.rush.z, this.rush.x) * Mth.RAD_TO_DEG) - 90.0F);
		this.yBodyRot = this.getYRot();
		for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(0.5),
			e -> e != this && e.isAlive() && !(e instanceof GreatBeast) && !this.struck.contains(e.getUUID()))) {
			this.struck.add(victim.getUUID());
			if (this.hit(level, victim, ROLL_DAMAGE)) {
				victim.push(this.rush.x * 2.2, 0.5, this.rush.z * 2.2);
				victim.syncVelocity = true;
			}
		}
		if (this.tickCount % 3 == 0) {
			this.dust(level, this.position(), 4);
		}
		if (this.horizontalCollision && this.moveTimer < ROLL_TIME - 4) {
			this.setDeltaMovement(Vec3.ZERO);
			this.begin(STUNNED, STUN);
			this.playSound(SoundEvents.ANVIL_LAND, 2.5F, 0.5F);
			return;
		}
		if (this.moveTimer <= 0) {
			this.setDeltaMovement(Vec3.ZERO);
			this.end(40);
		}
	}

	private void spray(final ServerLevel level) {
		Vec3 mouth = this.ahead(2.2, 0.8);
		float yaw = this.getYRot() * Mth.DEG_TO_RAD;
		Vec3 forward = new Vec3(-Mth.sin(yaw), 0.0, Mth.cos(yaw));
		double reach = SPRAY_REACH * this.size();
		BlockParticleOption grit = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.AMETHYST_BLOCK.defaultBlockState());
		for (int i = 0; i < 8; i++) {
			double along = this.random.nextDouble() * reach;
			Vec3 p = mouth.add(forward.scale(along)).add(this.random.nextGaussian() * along * 0.25, this.random.nextGaussian() * 0.3,
				this.random.nextGaussian() * along * 0.25);
			level.sendParticles(grit, p.x, p.y, p.z, 1, 0.0, 0.0, 0.0, 0.0);
		}
		if (this.moveTimer % 4 == 0) {
			level.playSound(null, mouth.x, mouth.y, mouth.z, SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.HOSTILE, 1.6F, 0.6F);
			for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(reach),
				e -> e != this && e.isAlive() && !(e instanceof GreatBeast))) {
				Vec3 to = victim.position().add(0.0, victim.getBbHeight() * 0.5, 0.0).subtract(mouth);
				double dist = to.length();
				if (dist <= reach && dist > 0.01 && to.normalize().dot(forward) > 0.8) {
					if (this.hit(level, victim, SPRAY_DAMAGE)) {
						victim.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 1));
					}
				}
			}
		}
		if (this.moveTimer <= 0) {
			this.end(45);
		}
	}

	/** Grinds away the stone in this box, if creatures may break blocks here: nothing too hard, nothing with contents. */
	private void grind(final ServerLevel level, final AABB box) {
		if (!level.getGameRules().get(GameRules.MOB_GRIEFING) || life.shizune.mistinn.duel.DuelService.practice(level)) {
			return;
		}
		boolean ground = false;
		for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(box.minX, box.minY + 0.2, box.minZ), BlockPos.containing(box.maxX, box.maxY, box.maxZ))) {
			BlockState state = level.getBlockState(pos);
			float hardness = state.getDestroySpeed(level, pos);
			if (state.isAir() || hardness < 0.0F || hardness >= GRINDS || state.hasBlockEntity() || !state.getFluidState().isEmpty()) {
				continue;
			}
			ground |= level.destroyBlock(pos, false, this);
		}
		if (ground && this.tickCount % 4 == 0) {
			this.playSound(HuntSounds.GRINDMAW_DIG, 1.6F, 0.9F);
		}
	}

	/** Dust and grit thrown up at a spot on the ground. */
	private void dust(final ServerLevel level, final Vec3 at, final int count) {
		BlockState under = level.getBlockState(BlockPos.containing(at.x, at.y - 0.5, at.z));
		if (under.isAir()) {
			under = Blocks.STONE.defaultBlockState();
		}
		level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, under), at.x, at.y + 0.1, at.z, count, 1.0, 0.1, 1.0, 0.15);
	}

	@Override
	protected void readAdditionalSaveData(final ValueInput input) {
		super.readAdditionalSaveData(input);
		// a beast saved under the ground comes back up where it was
		this.setNoGravity(false);
		this.setInvisible(false);
		this.surface = true;
	}

	@Override
	public boolean isPushable() {
		return !this.buried() && super.isPushable();
	}

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return this.buried() ? null : HuntSounds.GRINDMAW_AMBIENT;
	}

	@Override
	protected SoundEvent getHurtSound(final DamageSource source) {
		return HuntSounds.GRINDMAW_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return HuntSounds.GRINDMAW_DEATH;
	}

	@Override
	protected void playStepSound(final BlockPos pos, final BlockState state) {
		this.playSound(HuntSounds.GRINDMAW_STEP, 1.0F, 0.8F);
	}
}
