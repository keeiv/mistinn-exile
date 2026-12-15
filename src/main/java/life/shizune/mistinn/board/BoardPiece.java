package life.shizune.mistinn.board;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * One of the board's own pieces: a place at the board ({@link BoardSlot}) with nobody sat at it, played by the
 * board. It is drawn as a person, in a coat of its side's colour. What it does from one moment to the next is its
 * own mind's ({@link BoardMind}); where it is sent is its side's ({@link BoardDirector}). One that falls is gone,
 * and its place is pressed again after a while as strong as it was. It is never written down: a piece is only ever
 * part of a game being played.
 */
public class BoardPiece extends PathfinderMob implements BoardUnit {
	private static final EntityDataAccessor<Byte> DATA_SIDE = SynchedEntityData.defineId(BoardPiece.class, EntityDataSerializers.BYTE);
	private static final EntityDataAccessor<Byte> DATA_KIND = SynchedEntityData.defineId(BoardPiece.class, EntityDataSerializers.BYTE);
	private static final EntityDataAccessor<Byte> DATA_GROWN = SynchedEntityData.defineId(BoardPiece.class, EntityDataSerializers.BYTE);
	private static final EntityDataAccessor<Boolean> DATA_AIMING = SynchedEntityData.defineId(BoardPiece.class, EntityDataSerializers.BOOLEAN);

	private @Nullable BoardSlot slot;
	private @Nullable BoardMind mind;

	public BoardPiece(final EntityType<? extends BoardPiece> type, final Level level) {
		super(type, level);
		this.setPersistenceRequired();
	}

	public static AttributeSupplier.Builder createAttributes() {
		return PathfinderMob.createMobAttributes()
			.add(Attributes.MAX_HEALTH, 60.0)
			// a blow costs life, not ground, as on a hunter's place
			.add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
			.add(Attributes.ATTACK_DAMAGE, 5.0)
			.add(Attributes.MOVEMENT_SPEED, 0.3)
			.add(Attributes.FOLLOW_RANGE, 32.0)
			.add(Attributes.STEP_HEIGHT, 1.0);
	}

	@Override
	protected void defineSynchedData(final SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(DATA_SIDE, (byte) 0);
		builder.define(DATA_KIND, (byte) 0);
		builder.define(DATA_GROWN, (byte) 1);
		builder.define(DATA_AIMING, false);
	}

	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(0, new FloatGoal(this));
	}

	/** Makes it the piece of a place: that place's side and kind, as strong as the place has become, whole. */
	public void become(final BoardSlot place) {
		this.slot = place;
		this.mind = new BoardMind(this, place);
		BoardSlot.Kind kind = place.kind;
		this.entityData.set(DATA_SIDE, (byte) place.side.ordinal());
		this.entityData.set(DATA_KIND, (byte) kind.ordinal());
		this.getAttribute(Attributes.MAX_HEALTH).setBaseValue(kind.life);
		this.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(kind.blow);
		this.getAttribute(Attributes.ARMOR).setBaseValue(kind.armour);
		this.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(kind.pace);
		this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(BoardKind.weapon(kind)));
		if (kind == BoardSlot.Kind.SHIELD) {
			this.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
		}
		ItemStack coat = new ItemStack(Items.LEATHER_CHESTPLATE);
		coat.set(DataComponents.DYED_COLOR, new DyedItemColor(place.side.colour));
		this.setItemSlot(EquipmentSlot.CHEST, coat);
		ItemStack cap = new ItemStack(Items.LEATHER_HELMET);
		cap.set(DataComponents.DYED_COLOR, new DyedItemColor(place.side.colour));
		this.setItemSlot(EquipmentSlot.HEAD, cap);
		for (EquipmentSlot worn : EquipmentSlot.values()) {
			this.setDropChance(worn, 0.0F);
		}
		this.setHealth(this.getMaxHealth());
		this.refit();
		this.setHealth(this.getMaxHealth());
	}

	/** Brings its body in line with what its place has become. */
	public void refit() {
		if (this.slot == null) {
			return;
		}
		this.slot.fit(this, true);
		this.entityData.set(DATA_GROWN, (byte) this.slot.grown);
		this.setCustomName(Component.translatable("entity.mistinn.board_piece." + this.slot.kind.id, this.slot.grown).withColor(this.slot.side.colour));
		this.setCustomNameVisible(true);
	}

	@Override
	public Board.Side side() {
		return Board.Side.byIndex(this.entityData.get(DATA_SIDE));
	}

	public BoardSlot.Kind kind() {
		return BoardSlot.Kind.byIndex(this.entityData.get(DATA_KIND));
	}

	public int grown() {
		return this.entityData.get(DATA_GROWN);
	}

	public boolean aiming() {
		return this.entityData.get(DATA_AIMING);
	}

	void aiming(final boolean aiming) {
		this.entityData.set(DATA_AIMING, aiming);
	}

	public @Nullable BoardSlot slot() {
		return this.slot;
	}

	@Nullable BoardMind mind() {
		return this.mind;
	}

	@Override
	protected void customServerAiStep(final ServerLevel level) {
		super.customServerAiStep(level);
		if (this.slot == null || this.mind == null || !BoardPlay.playing()) {
			// a piece with no game to be part of: a world opened on a board left set
			this.discard();
			return;
		}
		this.mind.tick(level);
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
		boolean hurt = super.hurtServer(level, source, amount * BoardSkill.ward(this));
		if (hurt) {
			BoardPlay.struck(this, source.getEntity());
			if (this.mind != null) {
				this.mind.hurt(source.getEntity());
			}
		}
		return hurt;
	}

	@Override
	public boolean shouldBeSaved() {
		return false;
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
}
