package life.shizune.mistinn.board;

import java.util.List;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 鹽卒: the small pieces, pressed a handful at a time and sent down a road. A pawn knows one thing: its road. It
 * walks it bend by bend toward the other side's heart and fights whatever of the other side it meets on the way,
 * nearest first, and goes on when that is done. It does not leave its road for anything.
 */
public class BoardPawn extends PathfinderMob implements BoardUnit {
	/** The three sorts: one that closes, one that throws, and a heavy one that comes with every third handful. */
	public enum Kind {
		FOOT(24.0, 3.0, 0.0, 2.2, 22),
		SLING(16.0, 4.0, 0.0, 9.0, 34),
		HEAVY(60.0, 6.0, 6.0, 2.4, 30);

		public final double life;
		public final double blow;
		public final double armour;
		public final double reach;
		public final int rest;

		Kind(final double life, final double blow, final double armour, final double reach, final int rest) {
			this.life = life;
			this.blow = blow;
			this.armour = armour;
			this.reach = reach;
			this.rest = rest;
		}
	}

	/** How far a pawn sees something to fight, and how far it will be led off its road after it. */
	public static final double SIGHT = 8.0;
	public static final double LEASH = 7.0;

	private static final EntityDataAccessor<Byte> DATA_SIDE = SynchedEntityData.defineId(BoardPawn.class, EntityDataSerializers.BYTE);
	private static final EntityDataAccessor<Byte> DATA_KIND = SynchedEntityData.defineId(BoardPawn.class, EntityDataSerializers.BYTE);

	private int road;
	private int bend = 1;
	private int rest;
	private int looked;
	private @Nullable LivingEntity foe;

	public BoardPawn(final EntityType<? extends BoardPawn> type, final Level level) {
		super(type, level);
		this.setPersistenceRequired();
	}

	public static AttributeSupplier.Builder createAttributes() {
		return PathfinderMob.createMobAttributes()
			.add(Attributes.MAX_HEALTH, 24.0)
			.add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
			.add(Attributes.ATTACK_DAMAGE, 3.0)
			.add(Attributes.MOVEMENT_SPEED, 0.27)
			.add(Attributes.FOLLOW_RANGE, 16.0);
	}

	@Override
	protected void defineSynchedData(final SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(DATA_SIDE, (byte) 0);
		builder.define(DATA_KIND, (byte) 0);
	}

	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(0, new FloatGoal(this));
	}

	/** Makes it one side's pawn of one sort on one road, a little stronger for every few minutes the game has run. */
	public void become(final Board.Side side, final Kind kind, final int road, final double grown) {
		this.entityData.set(DATA_SIDE, (byte) side.ordinal());
		this.entityData.set(DATA_KIND, (byte) kind.ordinal());
		this.road = road;
		this.getAttribute(Attributes.MAX_HEALTH).setBaseValue(kind.life * grown);
		this.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(kind.blow * grown);
		this.getAttribute(Attributes.ARMOR).setBaseValue(kind.armour);
		this.setHealth(this.getMaxHealth());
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

	/** For tests: its road walked to the end, as a pawn that has just come through the other side's gate. */
	void walked() {
		this.bend = BoardGround.ROADS.get(this.road).from(this.side()).size() - 1;
	}

	// ── Each tick ────────────────────────────────────────────────

	@Override
	protected void customServerAiStep(final ServerLevel level) {
		super.customServerAiStep(level);
		if (!BoardPlay.playing()) {
			return;
		}
		if (this.rest > 0) {
			this.rest--;
		}
		List<Vec3> bends = BoardGround.ROADS.get(this.road).from(this.side());
		if (--this.looked <= 0 || this.foe == null || !this.foe.isAlive()) {
			this.looked = 8;
			this.foe = BoardPlay.nearest(this, this.side().other(), SIGHT, other -> !(other instanceof BoardPost post) || BoardPlay.open(post));
			// held to its road while it walks one; past the last bend it is in their court, where the road has ended
			if (this.foe != null && this.bend < bends.size() - 1 && BoardRoutes.off(BoardGround.ROADS.get(this.road), this.foe.position()) > LEASH) {
				this.foe = null;
			}
		}
		Kind kind = this.kind();
		if (this.foe != null) {
			double reach = kind.reach + this.foe.getBbWidth() * 0.5;
			this.getLookControl().setLookAt(this.foe, 30.0F, 30.0F);
			if (this.distanceToSqr(this.foe) > reach * reach) {
				this.getMoveControl().setWantedPosition(this.foe.getX(), this.foe.getY(), this.foe.getZ(), 1.0);
			} else if (this.rest <= 0) {
				this.rest = kind.rest;
				this.swing(InteractionHand.MAIN_HAND, net.minecraft.world.item.component.SwingAnimation.DEFAULT, true);
				if (kind == Kind.SLING) {
					BoardPlay.bolt(level, this.getEyePosition(), this.foe.getBoundingBox().getCenter(), this.side());
					level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.SNOWBALL_THROW, SoundSource.HOSTILE, 0.5F, 1.2F);
				}
				this.foe.hurtServer(level, this.damageSources().mobAttack(this), (float) this.getAttributeValue(Attributes.ATTACK_DAMAGE));
			}
			return;
		}
		while (this.bend < bends.size() - 1 && this.position().distanceToSqr(bends.get(this.bend)) < 9.0) {
			this.bend++;
		}
		Vec3 next = this.bend >= bends.size() - 1 ? Vec3.atBottomCenterOf(BoardGround.heart(this.side().other())) : bends.get(this.bend);
		this.getMoveControl().setWantedPosition(next.x, next.y, next.z, 1.0);
	}

	/** A game does not outlast the world it is played in, so nothing of it is kept with the board's ground. */
	@Override
	public boolean shouldBeSaved() {
		return false;
	}

	@Override
	public boolean hurtServer(final ServerLevel level, final DamageSource source, final float amount) {
		if (BoardUnit.of(source.getEntity()) == this.side()) {
			return false;
		}
		// every blow from the other side counts in full, as it does on a hunter's place: none is lost to the one just
		// before it (a wall or a fire keeps the game's own pace)
		if (BoardUnit.foes(this, source.getEntity())) {
			this.damageCooldownTime = 0;
		}
		return super.hurtServer(level, source, amount * BoardSkill.ward(this));
	}

	@Override
	public boolean canBeAffected(final net.minecraft.world.effect.MobEffectInstance effect) {
		return false;
	}

	@Override
	protected boolean shouldDropLoot(final ServerLevel level) {
		return false;
	}

	@Override
	protected int getBaseExperienceReward(final ServerLevel level) {
		return 0;
	}

	@Override
	public boolean removeWhenFarAway(final double distance) {
		return false;
	}

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return null;
	}

	@Override
	protected SoundEvent getHurtSound(final DamageSource source) {
		return SoundEvents.CALCITE_HIT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return SoundEvents.CALCITE_BREAK;
	}

	/** Whether a hunter's blow just now would be the one that fells it. */
	public boolean lastBlow(final ServerPlayer player) {
		return this.getHealth() <= player.getAttributeValue(Attributes.ATTACK_DAMAGE);
	}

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
		this.road = Math.floorMod(input.getIntOr("road", 0), BoardGround.ROADS.size());
	}
}
