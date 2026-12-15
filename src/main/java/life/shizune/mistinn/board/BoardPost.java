package life.shizune.mistinn.board;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * What stands on the board and does not move: the posts along each road, the two that guard a side's court, and the
 * heart itself, the lamp or the bell. What is seen of one is built of blocks; this is the part of it that can be
 * struck. A post lights on whatever of the other side comes within its reach: pawns first, and a piece only when
 * no pawn stands nearer, unless that piece has just struck one of the post's own side under it. A road's inner
 * post cannot be touched while its outer one stands, and a heart not until one road lies open all the way to it.
 */
public class BoardPost extends Mob implements BoardUnit {
	/** What a post is: the first on a road, the second, one of a court's two, or the heart. */
	public enum Kind {
		OUTER(340.0F),
		INNER(420.0F),
		GUARD(420.0F),
		HEART(760.0F);

		public final float life;

		Kind(final float life) {
			this.life = life;
		}
	}

	/** How far a post reaches, how long between two of its bolts, and how long it shows a piece it has turned on before the first. */
	public static final double REACH = 10.5;
	public static final int REST = 24;
	public static final int WARN = 14;
	/** What a bolt takes from a pawn, from a piece the first time, and how much more each time after. */
	public static final float ON_PAWN = 15.0F;
	public static final float ON_PIECE = 8.0F;
	public static final float MORE = 3.5F;

	private static final EntityDataAccessor<Byte> DATA_SIDE = SynchedEntityData.defineId(BoardPost.class, EntityDataSerializers.BYTE);
	private static final EntityDataAccessor<Byte> DATA_KIND = SynchedEntityData.defineId(BoardPost.class, EntityDataSerializers.BYTE);

	/** Which road it stands on, or -1 for a court's. */
	private int road = -1;
	private int rest;
	private int streak;
	private @Nullable LivingEntity aim;

	public BoardPost(final EntityType<? extends BoardPost> type, final Level level) {
		super(type, level);
		this.setNoAi(true);
		this.setNoGravity(true);
		this.setPersistenceRequired();
		this.setSilent(false);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 340.0).add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
	}

	@Override
	protected void defineSynchedData(final SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(DATA_SIDE, (byte) 0);
		builder.define(DATA_KIND, (byte) 0);
	}

	/** Makes it one side's post of one kind, whole. */
	public void become(final Board.Side side, final Kind kind, final int road) {
		this.entityData.set(DATA_SIDE, (byte) side.ordinal());
		this.entityData.set(DATA_KIND, (byte) kind.ordinal());
		this.road = road;
		this.getAttribute(Attributes.MAX_HEALTH).setBaseValue(kind.life);
		this.setHealth(kind.life);
		String name = "entity.mistinn.board_post." + kind.name().toLowerCase(java.util.Locale.ROOT);
		this.setCustomName((kind == Kind.HEART ? Component.translatable(name + "." + side.id) : Component.translatable(name, side.title())).withColor(side.colour));
		this.setCustomNameVisible(true);
	}

	@Override
	public Board.Side side() {
		return Board.Side.byIndex(this.entityData.get(DATA_SIDE));
	}

	public Kind kind() {
		return Kind.values()[Math.floorMod(this.entityData.get(DATA_KIND), Kind.values().length)];
	}

	public int road() {
		return this.road;
	}

	// ── It stands ────────────────────────────────────────────────

	@Override
	public boolean isPushable() {
		return false;
	}

	@Override
	protected void doPush(final Entity other) {
	}

	@Override
	public void push(final double x, final double y, final double z) {
	}

	@Override
	public boolean canBeAffected(final net.minecraft.world.effect.MobEffectInstance effect) {
		return false;
	}

	@Override
	public boolean fireImmune() {
		return true;
	}

	@Override
	protected boolean shouldDropLoot(final ServerLevel level) {
		return false;
	}

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return null;
	}

	@Override
	protected SoundEvent getHurtSound(final DamageSource source) {
		return SoundEvents.DEEPSLATE_BRICKS_HIT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return SoundEvents.DEEPSLATE_BRICKS_BREAK;
	}

	/** A game does not outlast the world it is played in, so nothing of it is kept with the board's ground. */
	@Override
	public boolean shouldBeSaved() {
		return false;
	}

	@Override
	public boolean hurtServer(final ServerLevel level, final DamageSource source, final float amount) {
		if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
			return super.hurtServer(level, source, amount);
		}
		if (!BoardUnit.foes(this, source.getEntity()) || !BoardPlay.open(this)) {
			return false;
		}
		// a pawn chips at it; a piece with no pawn of its own under the post hardly marks it
		float taken = source.getEntity() instanceof BoardPawn ? amount * 0.6F
			: BoardPlay.pawnsNear(this, this.side().other(), REACH) > 0 ? amount : amount * (this.kind() == Kind.HEART ? 0.6F : 0.25F);
		// every blow on the board counts in full, as it does on a hunter's place: none is lost to the one just before it
		this.damageCooldownTime = 0;
		boolean hurt = super.hurtServer(level, source, taken * BoardPlay.wear());
		if (hurt) {
			BoardPlay.struck(this, source.getEntity());
		}
		return hurt;
	}

	// ── It lights on what comes near ─────────────────────────────

	@Override
	public void tick() {
		super.tick();
		this.setDeltaMovement(Vec3.ZERO);
		if (this.level() instanceof ServerLevel level && this.isAlive() && this.kind() != Kind.HEART && BoardPlay.playing()) {
			this.watch(level);
		}
	}

	private boolean within(final @Nullable LivingEntity other) {
		return other != null && other.isAlive() && BoardUnit.foes(this, other) && other.distanceToSqr(this) <= REACH * REACH
			&& !(other instanceof ServerPlayer player && BoardService.pressed(player));
	}

	private void watch(final ServerLevel level) {
		if (this.rest > 0) {
			this.rest--;
		}
		LivingEntity called = BoardPlay.calledOn(this, REACH);
		if (called != null && called != this.aim && !(this.aim instanceof BoardPiece) && !(this.aim instanceof ServerPlayer)) {
			this.turnOn(level, called);
		}
		if (!this.within(this.aim)) {
			LivingEntity next = BoardPlay.nearest(this, this.side().other(), REACH, foe -> foe instanceof BoardPawn);
			if (next == null) {
				next = BoardPlay.nearest(this, this.side().other(), REACH, foe -> foe instanceof BoardPiece || foe instanceof ServerPlayer);
			}
			if (next == null) {
				this.aim = null;
				this.streak = 0;
				return;
			}
			this.turnOn(level, next);
		}
		if (this.rest > 0 || this.aim == null) {
			return;
		}
		this.rest = REST;
		boolean pawn = this.aim instanceof BoardPawn;
		float bolt = pawn ? ON_PAWN : ON_PIECE + MORE * this.streak;
		if (!pawn) {
			this.streak = Math.min(this.streak + 1, 6);
		}
		Vec3 from = this.position().add(0.0, this.getBbHeight() - 0.4, 0.0);
		Vec3 to = this.aim.getBoundingBox().getCenter();
		BoardPlay.bolt(level, from, to, this.side());
		level.playSound(null, from.x, from.y, from.z, this.side() == Board.Side.LAMP ? SoundEvents.BLAZE_SHOOT : SoundEvents.BELL_BLOCK, SoundSource.HOSTILE, 0.7F, 1.3F);
		this.aim.hurtServer(level, this.damageSources().mobAttack(this), bolt);
	}

	private void turnOn(final ServerLevel level, final LivingEntity next) {
		this.aim = next;
		this.streak = 0;
		if (next instanceof BoardPiece || next instanceof ServerPlayer) {
			// a piece is shown the post has turned on it before the first bolt: time to step back out
			this.rest = Math.max(this.rest, WARN);
			level.playSound(null, this.getX(), this.getY() + 3.0, this.getZ(), SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.HOSTILE, 1.4F, 0.6F);
			level.sendParticles(ParticleTypes.ELECTRIC_SPARK, next.getX(), next.getY() + next.getBbHeight() + 0.4, next.getZ(), 6, 0.2, 0.1, 0.2, 0.0);
		}
	}

	/** What it has turned on, for whoever weighs walking under it. */
	public @Nullable LivingEntity aim() {
		return this.within(this.aim) ? this.aim : null;
	}

	// ── Saving ───────────────────────────────────────────────────

	@Override
	protected void addAdditionalSaveData(final ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putInt("side", this.side().ordinal());
		output.putInt("kind", this.kind().ordinal());
		output.putInt("road", this.road);
	}

	@Override
	protected void readAdditionalSaveData(final ValueInput input) {
		super.readAdditionalSaveData(input);
		this.entityData.set(DATA_SIDE, (byte) input.getIntOr("side", 0));
		this.entityData.set(DATA_KIND, (byte) input.getIntOr("kind", 0));
		this.road = input.getIntOr("road", -1);
	}
}
