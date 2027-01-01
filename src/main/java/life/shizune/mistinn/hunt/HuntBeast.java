package life.shizune.mistinn.hunt;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import life.shizune.mistinn.registry.HuntSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A great beast built on one of the shared bodies, whose kind ({@link BeastKind}) says how big and strong it is, what it
 * carries and what it leaves. What every such beast does alike is here: on first seeing a quarry it stops and roars, and
 * hunters near are pinned where they stand; between moves it closes in straight, shouldering through leaves and brush; a
 * rush that ends against stone leaves it dazed; its breath, its slams and its charged blows carry its element. What each
 * body does besides, its own moves, its body says ({@link #choose}, {@link #act}).
 */
public abstract class HuntBeast extends GreatBeast {
	public static final int ROAR = 1;
	public static final int STUNNED = 2;
	/** Each body numbers its own moves from here. */
	public static final int FIRST = 10;
	public static final int ROAR_TIME = 40;
	public static final int STUN_TIME = 80;
	/** How far its roar pins hunters, beyond its own length. */
	public static final double ROAR_REACH = 10.0;

	private static final Map<BeastKind, List<BeastPart>> SHAPES = new java.util.concurrent.ConcurrentHashMap<>();
	private static final Map<BeastKind, List<HuntRewards.Reward>> TABLES = new java.util.concurrent.ConcurrentHashMap<>();
	/** How far a tick at most it backs away from someone too near for the blow it is drawing back. */
	private static final double BACKING = 0.5;

	protected boolean roared;
	protected Vec3 rush = Vec3.ZERO;
	private final Headway headway = new Headway(this);

	protected HuntBeast(final EntityType<? extends HuntBeast> type, final Level level) {
		super(type, level);
		this.xpReward = (int) (this.beastKind().health() / 4.0);
	}

	/** Its kind. */
	public BeastKind beastKind() {
		return Objects.requireNonNull(HuntKinds.of(this.getType()), "not in the table");
	}

	/** Its strength, from its kind. */
	public static AttributeSupplier.Builder attributes(final BeastKind kind) {
		return Monster.createMonsterAttributes()
			.add(Attributes.MAX_HEALTH, kind.health())
			.add(Attributes.ARMOR, kind.armor())
			.add(Attributes.ATTACK_DAMAGE, 14.0 * kind.power())
			.add(Attributes.MOVEMENT_SPEED, kind.speed())
			.add(Attributes.FOLLOW_RANGE, 64.0)
			.add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
			.add(Attributes.STEP_HEIGHT, Math.max(1.6, kind.height() * 0.45));
	}

	// ── What it is made of ─────────────────────────────────────────

	@Override
	protected List<BeastPart> parts() {
		return SHAPES.computeIfAbsent(this.beastKind(), this::shape);
	}

	/** Its parts and what each drops, for this kind (one body's boxes, its kind's drops). */
	protected abstract List<BeastPart> shape(BeastKind kind);

	/** How a blow of this source lands on this part, 1 for full: where its body is weak to blades or hammers. */
	protected abstract float weakness(String part, DamageSource source);

	@Override
	protected double length() {
		return this.beastKind().length();
	}

	@Override
	protected List<HuntRewards.Reward> rewards() {
		return TABLES.computeIfAbsent(this.beastKind(), HuntBeast::table);
	}

	@Override
	protected String partKey(final BeastPart part) {
		return "hunt.mistinn.part." + part.id();
	}

	@Override
	protected float resist(final DamageSource source, final @Nullable BeastPart part) {
		BeastKind kind = this.beastKind();
		if (kind.element().own(source) || kind.second() != null && kind.second().own(source)) {
			return 0.2F;
		}
		if (source.is(DamageTypeTags.IS_EXPLOSION)) {
			return 0.6F;
		}
		return part == null ? 1.0F : this.weakness(part.id(), source);
	}

	@Override
	public boolean fireImmune() {
		return this.beastKind().fireproof() || super.fireImmune();
	}

	@Override
	public boolean canFreeze() {
		return !this.beastKind().frostproof() && super.canFreeze();
	}

	/** What a hunter's share is drawn from: its hide most often, its trophy less, its gem seldom, and a little of the world's. */
	private static List<HuntRewards.Reward> table(final BeastKind kind) {
		List<HuntRewards.Reward> table = new ArrayList<>();
		table.add(new HuntRewards.Reward(kind.hideItem(), 2, 40));
		table.add(new HuntRewards.Reward(kind.hideItem(), 3, 15));
		table.add(new HuntRewards.Reward(kind.trophyItem(), 1, 22));
		Item gem = kind.gemItem();
		table.add(new HuntRewards.Reward(gem != null ? gem : kind.trophyItem(), 1, gem != null ? 4 : 3));
		table.add(worldly(kind.element()));
		table.add(new HuntRewards.Reward(Items.NETHERITE_SCRAP, 1, kind.rank() == BeastKind.Rank.ELDER ? 6 : 2));
		return List.copyOf(table);
	}

	/** Something of the world its element is akin to. */
	private static HuntRewards.Reward worldly(final BeastElement element) {
		return switch (element) {
			case FIRE -> new HuntRewards.Reward(Items.BLAZE_ROD, 4, 10);
			case ICE -> new HuntRewards.Reward(Items.BLUE_ICE, 4, 10);
			case THUNDER -> new HuntRewards.Reward(Items.COPPER_INGOT, 12, 10);
			case WATER -> new HuntRewards.Reward(Items.PRISMARINE_CRYSTALS, 6, 10);
			case POISON -> new HuntRewards.Reward(Items.FERMENTED_SPIDER_EYE, 4, 10);
			case PARALYSIS -> new HuntRewards.Reward(Items.GLOWSTONE_DUST, 12, 10);
			case SLEEP -> new HuntRewards.Reward(Items.PHANTOM_MEMBRANE, 3, 10);
			case BLAST -> new HuntRewards.Reward(Items.GUNPOWDER, 12, 10);
			case MIST -> new HuntRewards.Reward(Items.ENDER_PEARL, 3, 10);
			case EARTH -> new HuntRewards.Reward(Items.GOLD_INGOT, 6, 10);
		};
	}

	// ── The fight ──────────────────────────────────────────────────

	@Override
	protected void fight(final ServerLevel level, final @Nullable LivingEntity target) {
		int move = this.move();
		if (move == ROAR) {
			this.roaring(level);
			return;
		}
		if (move == STUNNED) {
			this.dazed(level);
			return;
		}
		if (move == Headway.CLIMB) {
			this.headway.climb(level);
			return;
		}
		if (move != 0) {
			if (this.feintable(move) && this.mind().feints()) {
				// the blow is taken back: nothing of it is left, and the next comes as the hunter's roll ends
				this.reset();
				this.setMove(0);
				this.gap = BeastRead.FEINT_REST;
				return;
			}
			this.moveTimer--;
			this.act(level, move, target);
			return;
		}
		if (target == null) {
			this.roared = false;
			Stroll.now(this, 24);
			return;
		}
		if (!this.roared && !this.mind().introduced()) {
			this.roared = true;
			this.roar();
			return;
		}
		double d = this.distanceTo(target) - this.getBbWidth() * 0.5;
		this.getLookControl().setLookAt(target, 30.0F, 30.0F);
		boolean above = this.headway.above(target);
		if (--this.gap > 0 && !this.mind().cuts(target, this.close())) {
			if (d > this.close() || above) {
				this.headway.toward(level, target, () -> this.steer(level, target.position(), 1.0));
			} else {
				this.getNavigation().stop();
				this.face(target, 6.0F);
			}
			return;
		}
		if (above || d > this.close() && this.headway.goingRound()) {
			this.headway.toward(level, target, () -> this.steer(level, target.position(), 1.0));
			return;
		}
		this.getNavigation().stop();
		this.mind().pick(this.random, () -> this.choose(level, target, d), this::reset);
	}

	/** A move its mind is only turning over is not begun, and makes no sound. */
	@Override
	protected void begin(final int move, final int time) {
		if (!this.mind().tries(move)) {
			super.begin(move, time);
		}
	}

	@Override
	public void playSound(final SoundEvent sound, final float volume, final float pitch) {
		if (!this.mind().trying()) {
			super.playSound(sound, volume, pitch);
		}
	}

	/** How near it likes its quarry before it stops closing in, in blocks from its side. */
	protected double close() {
		return 3.0 * this.size();
	}

	/** Whether a move of its own can be taken back once begun: none can, but the blows a kind throws from where it stands. */
	protected boolean feintable(final int move) {
		return false;
	}

	/** Its next move, against a quarry this far off (from its side). */
	protected abstract void choose(ServerLevel level, LivingEntity target, double distance);

	/** One tick of its own move under way ({@link #moveTimer} already counted down). */
	protected abstract void act(ServerLevel level, int move, @Nullable LivingEntity target);

	/** It stops, rears and roars; hunters near are pinned where they stand. */
	protected void roar() {
		this.begin(ROAR, ROAR_TIME);
		this.playSound(this.voice("roar"), 6.0F, this.getVoicePitch());
	}

	private void roaring(final ServerLevel level) {
		this.moveTimer--;
		if (this.moveTimer == ROAR_TIME - 10) {
			double reach = ROAR_REACH + this.measured();
			for (Player hunter : level.getEntitiesOfClass(Player.class, this.getBoundingBox().inflate(reach))) {
				hunter.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 4));
			}
			Vec3 mouth = this.ahead(this.length() * 0.45, this.getBbHeight() / this.size() * 0.8);
			level.sendParticles(ParticleTypes.SONIC_BOOM, mouth.x, mouth.y, mouth.z, 1, 0.0, 0.0, 0.0, 0.0);
		}
		if (this.moveTimer <= 0) {
			this.end(14);
		}
	}

	/** Into a wall at full tilt: it staggers, dazed, open to blows. */
	protected void stun(final ServerLevel level) {
		this.setDeltaMovement(Vec3.ZERO);
		this.begin(STUNNED, STUN_TIME);
		this.playSound(SoundEvents.ANVIL_LAND, 3.0F, 0.4F);
		Vec3 at = this.ahead(this.length() * 0.45, this.getBbHeight() / this.size() * 0.5);
		level.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y, at.z, 3, 0.8, 0.8, 0.8, 0.0);
		this.dust(level, at, 40);
	}

	private void dazed(final ServerLevel level) {
		this.moveTimer--;
		if (this.tickCount % 6 == 0) {
			level.sendParticles(ParticleTypes.CRIT, this.getX(), this.getY() + this.getBbHeight() + 0.5, this.getZ(), 5, 0.8, 0.1, 0.8, 0.0);
		}
		if (this.moveTimer <= 0) {
			this.end(20);
		}
	}

	@Override
	public float tremor(final int move, final int age) {
		if (move == ROAR || move == STUNNED) {
			return age == 0 ? (move == ROAR ? 0.6F : 0.9F) : 0.0F;
		}
		return this.shake(move, age);
	}

	/** How hard the ground shakes on this tick of one of its own moves. */
	protected float shake(final int move, final int age) {
		return 0.0F;
	}

	/** Starts one of its moves at once, as if it had chosen it (the client game test poses it this way). */
	public void perform(final int move) {
		this.reset();
		if (move == 0) {
			this.setMove(0);
		} else if (move == ROAR) {
			this.roar();
		} else {
			this.begin(move, this.lasting(move));
		}
	}

	/** Clears whatever a move left half done (a run of charges, say) before another is begun by hand. */
	protected void reset() {
	}

	/** How long one of its own moves takes, in ticks. */
	public abstract int lasting(int move);

	/** Its moves worth seeing, each at the tick it shows most, as pairs of move and tick: only those this kind makes. */
	public abstract int[][] showing();

	/** Its heaviest moves, for strips of frames that judge their weight and speed. */
	public abstract int[] heaviest();

	/**
	 * Brought up from the deep at a quarry: it bursts out of the rock a little way off at the quarry's own depth,
	 * tearing open a hollow its size (nothing too hard, nothing with contents, no water) and roaring. Where creatures may
	 * not break blocks it comes only if there is already room for it there, and otherwise not at all.
	 */
	@Override
	public void dig(final LivingEntity quarry) {
		if (!(this.level() instanceof ServerLevel level)) {
			return;
		}
		Vec3 away = this.position().subtract(quarry.position()).multiply(1.0, 0.0, 1.0);
		away = away.lengthSqr() < 1.0E-4 ? new Vec3(1.0, 0.0, 0.0) : away.normalize();
		Vec3 at = quarry.position().add(away.scale(8.0 + this.getBbWidth()));
		this.snapTo(at.x, Math.floor(quarry.getY()), at.z, this.getYRot(), 0.0F);
		AABB box = this.getBoundingBox();
		if (level.getGameRules().get(GameRules.MOB_GRIEFING) && !life.shizune.mistinn.duel.DuelService.practice(level)) {
			Iterable<BlockPos> hollow = BlockPos.betweenClosed(BlockPos.containing(box.minX, box.minY, box.minZ), BlockPos.containing(box.maxX, box.maxY, box.maxZ));
			// looked over first: rock it cannot get through is not left half torn open
			for (BlockPos pos : hollow) {
				if (!tears(level, pos) && !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) {
					this.discard();
					return;
				}
			}
			for (BlockPos pos : hollow) {
				if (tears(level, pos)) {
					level.destroyBlock(pos, false, this);
				}
			}
		}
		if (!level.noCollision(this, this.getBoundingBox())) {
			this.discard();
			return;
		}
		this.dust(level, this.position(), 80);
		level.sendParticles(ParticleTypes.EXPLOSION, this.getX(), this.getY() + 1.0, this.getZ(), 4, this.getBbWidth() * 0.4, 1.0, this.getBbWidth() * 0.4, 0.0);
		this.setTarget(quarry);
		this.roared = true;
		this.roar();
	}

	// ── Moving ─────────────────────────────────────────────────────

	/** Heads straight for a point, shouldering through leaves and brush on the way. */
	protected void steer(final ServerLevel level, final Vec3 at, final double speed) {
		this.getMoveControl().setWantedPosition(at.x, at.y, at.z, speed);
		this.trample(level);
	}

	/** Leaves, brush, flowers and snow in front of it go down under it, if creatures may break blocks here. */
	protected void trample(final ServerLevel level) {
		if (this.tickCount % 2 != 0 || !level.getGameRules().get(GameRules.MOB_GRIEFING) || life.shizune.mistinn.duel.DuelService.practice(level)) {
			return;
		}
		Vec3 front = this.ahead(this.length() * 0.35, 0.0);
		double half = this.getBbWidth() * 0.6;
		AABB box = new AABB(front.x - half, this.getY(), front.z - half, front.x + half, this.getY() + this.getBbHeight(), front.z + half);
		for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(box.minX, box.minY, box.minZ), BlockPos.containing(box.maxX, box.maxY, box.maxZ))) {
			BlockState state = level.getBlockState(pos);
			if (state.is(BlockTags.LEAVES) || state.is(Blocks.SNOW) || state.canBeReplaced() && state.getFluidState().isEmpty() && !state.isAir()) {
				level.destroyBlock(pos, false, this);
			}
		}
	}

	/**
	 * One tick of a rush along {@link #rush}: whoever it runs into is struck once and thrown, what is in front goes down,
	 * and a rush that meets a wall ends in a daze (after its first few ticks). Whether it stopped against a wall.
	 */
	protected boolean rushing(final ServerLevel level, final float damage, final double throwing, final int began) {
		return this.rushing(level, damage, throwing, began, true);
	}

	/** As {@link #rushing(ServerLevel, float, double, int)}, but turned to face the way it goes only if {@code turn}: a crab runs sideways. */
	protected boolean rushing(final ServerLevel level, final float damage, final double throwing, final int began, final boolean turn) {
		this.setDeltaMovement(this.rush.x, this.getDeltaMovement().y, this.rush.z);
		if (turn) {
			this.setYRot((float) (Mth.atan2(this.rush.z, this.rush.x) * Mth.RAD_TO_DEG) - 90.0F);
			this.yBodyRot = this.getYRot();
		}
		for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(0.8),
			e -> e != this && e.isAlive() && !(e instanceof GreatBeast) && !this.struck.contains(e.getUUID()))) {
			this.struck.add(victim.getUUID());
			if (this.hit(level, victim, damage)) {
				victim.push(this.rush.x * throwing, 0.7, this.rush.z * throwing);
				victim.syncVelocity = true;
			}
		}
		this.trample(level);
		if (this.tickCount % 3 == 0) {
			this.playSound(this.voice("step"), 2.5F, this.getVoicePitch());
			this.dust(level, this.position(), 12);
		}
		if (this.horizontalCollision && this.moveTimer < began - 5) {
			this.stun(level);
			return true;
		}
		return false;
	}

	/** Sets a rush straight ahead at this speed. */
	protected void aim(final double speed) {
		float yaw = this.getYRot() * Mth.DEG_TO_RAD;
		this.rush = this.mind().rush(new Vec3(-Mth.sin(yaw), 0.0, Mth.cos(yaw)), this.getTarget()).scale(speed);
	}

	// ── Its element ────────────────────────────────────────────────

	/** Leaves its element on a victim at this strength (and its second element, if it has one, at half). */
	protected void afflict(final ServerLevel level, final LivingEntity victim, final float strength) {
		BeastKind kind = this.beastKind();
		kind.element().afflict(level, victim, this, strength);
		if (kind.second() != null) {
			kind.second().afflict(level, victim, this, strength * 0.5F);
		}
	}

	/** A shockwave from a point on the ground: struck, thrown, and its element on each caught. How many were. */
	protected int ring(final ServerLevel level, final Vec3 centre, final double reach, final float damage, final double shove, final float strength) {
		int hit = 0;
		for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, new AABB(centre, centre).inflate(reach, 3.0, reach),
			e -> e != this && e.isAlive() && !(e instanceof GreatBeast) && e.position().distanceTo(centre) <= reach + e.getBbWidth())) {
			if (this.hit(level, victim, damage)) {
				Vec3 away = victim.position().subtract(centre).multiply(1.0, 0.0, 1.0);
				away = away.lengthSqr() < 1.0E-4 ? Vec3.ZERO : away.normalize().scale(shove);
				victim.push(away.x, 0.5 + shove * 0.2, away.z);
				victim.syncVelocity = true;
				this.afflict(level, victim, strength);
				hit++;
			}
		}
		for (int i = 0; i < 24; i++) {
			double a = i * Mth.TWO_PI / 24.0;
			Vec3 at = centre.add(Math.cos(a) * reach * 0.8, 0.2, Math.sin(a) * reach * 0.8);
			this.dust(level, at, 4);
			this.beastKind().element().trail(level, at, 1, 0.3);
		}
		return hit;
	}

	/**
	 * Breath or spray in a cone from its mouth along {@code forward}: each caught within {@code reach} and inside the cone
	 * (its cosine {@code cos}) is struck and takes its element. Particles fill the cone as it goes.
	 */
	protected void cone(final ServerLevel level, final Vec3 mouth, final Vec3 forward, final double reach, final double cos, final float damage,
		final float strength) {
		Vec3 dir = forward.normalize();
		BeastElement element = this.beastKind().element();
		for (int i = 0; i < 8; i++) {
			double along = this.random.nextDouble() * reach;
			Vec3 p = mouth.add(dir.scale(along)).add(this.random.nextGaussian() * along * 0.22, this.random.nextGaussian() * along * 0.12,
				this.random.nextGaussian() * along * 0.22);
			element.trail(level, p, 1, 0.1);
		}
		for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, new AABB(mouth, mouth).inflate(reach),
			e -> e != this && e.isAlive() && !(e instanceof GreatBeast))) {
			Vec3 to = victim.position().add(0.0, victim.getBbHeight() * 0.5, 0.0).subtract(mouth);
			double dist = to.length();
			if (dist <= reach && dist > 0.01 && to.normalize().dot(dir) > cos && this.hit(level, victim, damage)) {
				this.afflict(level, victim, strength);
			}
		}
	}

	/** Where one of its boulders came down: a burst of what it was made of, and a ring of its element. */
	public void landed(final ServerLevel level, final Vec3 at, final BlockState block, final float damage, final double reach) {
		if (block.isAir()) {
			this.beastKind().element().trail(level, at.add(0.0, 0.5, 0.0), 40, reach * 0.4);
		} else {
			level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, block), at.x, at.y + 0.3, at.z, 60, reach * 0.4, 0.4, reach * 0.4, 0.3);
		}
		level.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y + 0.5, at.z, 2, reach * 0.3, 0.3, reach * 0.3, 0.0);
		level.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE.value(), net.minecraft.sounds.SoundSource.HOSTILE, 2.5F, 0.6F);
		this.ring(level, at, reach, damage, 1.4, 0.8F);
	}

	/** Dust and grit thrown up at a spot on the ground. */
	protected void dust(final ServerLevel level, final Vec3 at, final int count) {
		BlockState under = level.getBlockState(BlockPos.containing(at.x, at.y - 0.5, at.z));
		if (under.isAir()) {
			under = Blocks.STONE.defaultBlockState();
		}
		level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, under), at.x, at.y + 0.1, at.z, count, 1.0, 0.2, 1.0, 0.2);
	}

	/**
	 * With its quarry nearer in than a blow lands, it backs away from them as it draws that blow back. How far out the blow
	 * lands is for a beast of ordinary size.
	 */
	protected void makeRoom(final LivingEntity target, final double out) {
		double wanting = out * this.size() - target.position().subtract(this.position()).horizontalDistance();
		if (wanting > 0.5 && this.onGround()) {
			Vec3 back = this.forward().scale(-Math.min(BACKING, wanting * 0.5));
			this.setDeltaMovement(back.x, this.getDeltaMovement().y, back.z);
		}
	}

	/** Its forward line, flat. */
	protected Vec3 forward() {
		float yaw = this.getYRot() * Mth.DEG_TO_RAD;
		return new Vec3(-Mth.sin(yaw), 0.0, Mth.cos(yaw));
	}

	// ── Its voice ──────────────────────────────────────────────────

	/** One of its body's voices. */
	protected SoundEvent voice(final String what) {
		return HuntSounds.body(this.beastKind().skeleton, what);
	}

	@Override
	public float getVoicePitch() {
		return super.getVoicePitch() * this.beastKind().rank().voice;
	}

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return this.voice("ambient");
	}

	@Override
	protected SoundEvent getHurtSound(final DamageSource source) {
		return this.voice("hurt");
	}

	@Override
	protected SoundEvent getDeathSound() {
		return this.voice("death");
	}

	@Override
	protected float getSoundVolume() {
		return 3.0F;
	}

	@Override
	protected void playStepSound(final BlockPos pos, final BlockState state) {
		this.playSound(this.voice("step"), 2.0F, this.getVoicePitch());
	}

	/** Whether it can tear this block out: nothing too hard, nothing with contents, no water. */
	private static boolean tears(final ServerLevel level, final BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		float hardness = state.getDestroySpeed(level, pos);
		return !state.isAir() && hardness >= 0.0F && hardness < 50.0F && !state.hasBlockEntity() && state.getFluidState().isEmpty();
	}

	@Override
	protected void updateWalkAnimation(final float distance) {
		super.updateWalkAnimation(Headway.stride(this, distance));
	}

	/** They leap, dive and drop from cliffs as part of the fight: none of them is hurt by it. */
	@Override
	public boolean causeFallDamage(final double distance, final float multiplier, final DamageSource source) {
		return false;
	}
}
