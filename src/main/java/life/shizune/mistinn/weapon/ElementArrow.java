package life.shizune.mistinn.weapon;

import life.shizune.mistinn.hunt.BeastAilment;
import life.shizune.mistinn.registry.MistinnEntities;
import life.shizune.mistinn.registry.MistinnItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * An arrow with a head of its own: the blast arrow's charge goes off where it strikes (it breaks no block); the frost
 * arrow's ice freezes what it strikes, slow and shivering; the shock arrow's copper jolts what it strikes, and a jolted
 * hand lets go of its weapon ({@link Shock#disarm}). Two more are tipped with what the shore gives: the gilt arrow's
 * moth dust leaves what it strikes shining through the mist, so it cannot be lost in the fog; the chime arrow's bell
 * shard rings where it lands, and what hunts by ear and is not yet on a hunter goes to look there instead. And three are
 * steeped in something ({@link BeastAilment}): a great beast takes a little of it with every shot, lesser creatures all of it at once.
 */
public class ElementArrow extends AbstractArrow {
	/** What its head is. */
	public enum Kind {
		BLAST("blast_arrow"), FROST("frost_arrow"), SHOCK("shock_arrow"), GILT("gilt_arrow"), CHIME("chime_arrow"),
		VENOM("venom_arrow", BeastAilment.POISON), NUMB("numb_arrow", BeastAilment.PARALYSIS), SLUMBER("slumber_arrow", BeastAilment.SLEEP);

		public final String id;
		/** What it is steeped in, or null for a head that does its work in one go. */
		public final @Nullable BeastAilment steeped;

		Kind(final String id) {
			this(id, null);
		}

		Kind(final String id, final @Nullable BeastAilment steeped) {
			this.id = id;
			this.steeped = steeped;
		}

		public EntityType<ElementArrow> type() {
			return switch (this) {
				case BLAST -> MistinnEntities.BLAST_ARROW;
				case FROST -> MistinnEntities.FROST_ARROW;
				case SHOCK -> MistinnEntities.SHOCK_ARROW;
				case GILT -> MistinnEntities.GILT_ARROW;
				case CHIME -> MistinnEntities.CHIME_ARROW;
				case VENOM -> MistinnEntities.VENOM_ARROW;
				case NUMB -> MistinnEntities.NUMB_ARROW;
				case SLUMBER -> MistinnEntities.SLUMBER_ARROW;
			};
		}

		/** Whether a skeleton may carry these (the shore's heads come only from the shore's creatures). */
		public boolean skeletons() {
			return this == BLAST || this == FROST || this == SHOCK;
		}

		/** The kind an arrow's entity type stands for. */
		public static Kind of(final EntityType<?> type) {
			for (Kind kind : values()) {
				if (kind.type() == type) {
					return kind;
				}
			}
			return BLAST;
		}

		public Item item() {
			return switch (this) {
				case BLAST -> MistinnItems.BLAST_ARROW;
				case FROST -> MistinnItems.FROST_ARROW;
				case SHOCK -> MistinnItems.SHOCK_ARROW;
				case GILT -> MistinnItems.GILT_ARROW;
				case CHIME -> MistinnItems.CHIME_ARROW;
				case VENOM -> MistinnItems.VENOM_ARROW;
				case NUMB -> MistinnItems.NUMB_ARROW;
				case SLUMBER -> MistinnItems.SLUMBER_ARROW;
			};
		}
	}

	/** How wide the blast is (it breaks no block). */
	public static final float BLAST = 1.8F;
	/** How long the frost holds one, slowed, and how long it keeps them shivering. */
	public static final int FROST_SLOW = 80;
	public static final int FROST_FREEZE = 80;
	/** What the shock adds to the arrow's own hurt. */
	public static final float SHOCK = 2.0F;
	/** What a blast does on top to one frozen stiff, which shatters (and thaws); and how much more a current hurts one. */
	public static final float SHATTER = 3.0F;
	public static final float FROZEN_SHOCK = 1.5F;
	/** How long the gilt arrow's dust leaves what it strikes shining. */
	public static final int GILT_GLOW = 600;
	/** How far the chime arrow's ring carries from where it lands. */
	public static final double CHIME_RUNG = 24.0;
	/** How many creatures one ring must draw for the hunter who loosed it to have drawn them off. */
	public static final int CHIME_LURED = 3;

	/** What shines with a gilt arrow's dust, until when: brought down meanwhile, it was a lit quarry. */
	private static final java.util.Map<LivingEntity, Long> GILDED = new java.util.WeakHashMap<>();

	/** Who is frozen, until when (the world's freezing thaws one at once out of powder snow: this keeps them shivering). */
	private static final java.util.Map<LivingEntity, Long> FROZEN = new java.util.WeakHashMap<>();

	public static void register() {
		net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			Long until = GILDED.remove(entity);
			if (until != null && entity.level().getGameTime() <= until && source.getEntity() instanceof net.minecraft.server.level.ServerPlayer hunter) {
				life.shizune.mistinn.achievement.AchievementService.grant(hunter, life.shizune.mistinn.achievement.Achievement.GILT_MARKED);
			}
		});
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (FROZEN.isEmpty()) {
				return;
			}
			java.util.Iterator<java.util.Map.Entry<LivingEntity, Long>> it = FROZEN.entrySet().iterator();
			while (it.hasNext()) {
				java.util.Map.Entry<LivingEntity, Long> entry = it.next();
				LivingEntity living = entry.getKey();
				if (!living.isAlive() || living.level().getGameTime() > entry.getValue()) {
					it.remove();
				} else {
					life.shizune.mistinn.body.Chill.to(living, living.getTicksRequiredToFreeze() + 20);
				}
			}
		});
	}

	/** Whether one is held frozen by a frost arrow now. */
	public static boolean frozen(final LivingEntity living) {
		Long until = FROZEN.get(living);
		return until != null && living.level().getGameTime() <= until;
	}

	/** Whether its shard has rung already (it rings once, not again where it is picked up and loosed anew). */
	private boolean rung;

	public ElementArrow(final EntityType<? extends ElementArrow> type, final Level level, final Kind kind) {
		super(type, level);
	}

	public ElementArrow(final Kind kind, final LivingEntity shooter, final Level level, final ItemStack ammo, final @Nullable ItemStack weapon) {
		super(kind.type(), shooter, level, ammo, weapon);
	}

	/** Its head, as its entity type says (known even while it is still being made). */
	public Kind kind() {
		return Kind.of(this.getType());
	}

	@Override
	protected ItemStack getDefaultPickupItem() {
		return new ItemStack(this.kind().item());
	}

	@Override
	protected void onHitEntity(final EntityHitResult result) {
		super.onHitEntity(result);
		// still in the air: rolled past or knocked aside, so its head bit no one (a charge goes off all the same)
		boolean missed = result.getEntity() instanceof net.minecraft.world.entity.player.Player && !this.isRemoved() && this.getPierceLevel() == 0;
		if (this.level() instanceof ServerLevel level && (!missed || this.kind() == Kind.BLAST)) {
			this.struck(level, result.getEntity());
		}
	}

	/** What its head does to what it struck. */
	public void struck(final ServerLevel level, final Entity hit) {
		switch (this.kind()) {
			case BLAST -> {
				boolean stiff = hit instanceof LivingEntity living && frozen(living);
				this.blast(level, this.position());
				if (stiff) {
					this.shatter(level, (LivingEntity) hit);
				}
			}
			case FROST -> {
				if (hit instanceof LivingEntity living) {
					this.frost(level, living);
				}
			}
			case SHOCK -> {
				if (hit instanceof LivingEntity living) {
					this.shock(level, living);
				}
			}
			case GILT -> {
				if (hit instanceof LivingEntity living) {
					this.gild(level, living);
				}
			}
			case CHIME -> this.chime(level, hit.position());
			case VENOM, NUMB, SLUMBER -> {
				if (hit instanceof LivingEntity living) {
					ArrowSteep.into(level, living, this, this.kind().steeped);
				}
			}
		}
	}

	@Override
	protected void onHitBlock(final BlockHitResult result) {
		super.onHitBlock(result);
		if (!(this.level() instanceof ServerLevel level)) {
			return;
		}
		Vec3 at = result.getLocation();
		switch (this.kind()) {
			case BLAST -> this.blast(level, at);
			case FROST -> level.sendParticles(ParticleTypes.SNOWFLAKE, at.x, at.y, at.z, 14, 0.25, 0.25, 0.25, 0.02);
			case SHOCK -> level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 12, 0.2, 0.2, 0.2, 0.1);
			case GILT -> level.sendParticles(new net.minecraft.core.particles.DustParticleOptions(0xF2C14E, 1.0F), at.x, at.y, at.z, 10, 0.2, 0.2, 0.2, 0.0);
			case CHIME -> this.chime(level, at);
			case VENOM, NUMB, SLUMBER -> this.kind().steeped.element().trail(level, at, 6, 0.15);
		}
	}

	/** The charge goes off: it hurts and throws whatever is near, and breaks no block. */
	private void blast(final ServerLevel level, final Vec3 at) {
		level.explode(this, at.x, at.y, at.z, BLAST, Level.ExplosionInteraction.NONE);
		this.discard();
	}

	private void frost(final ServerLevel level, final LivingEntity living) {
		living.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, FROST_SLOW, 3), this.getEffectSource());
		if (life.shizune.mistinn.body.Chill.to(living, living.getTicksRequiredToFreeze() + 20)) {
			FROZEN.put(living, level.getGameTime() + FROST_FREEZE);
		}
		level.sendParticles(ParticleTypes.SNOWFLAKE, living.getX(), living.getY(0.6), living.getZ(), 24, 0.35, 0.5, 0.35, 0.03);
		level.playSound(null, living.getX(), living.getY(), living.getZ(), SoundEvents.GLASS_BREAK, SoundSource.NEUTRAL, 0.8F, 1.6F);
	}

	/** Frozen stiff, it shatters under the blast: hurt the more, and thawed. */
	private void shatter(final ServerLevel level, final LivingEntity living) {
		FROZEN.remove(living);
		living.setTicksFrozen(0);
		living.removeEffect(MobEffects.SLOWNESS);
		life.shizune.mistinn.body.Blows.again(level, living, level.damageSources().indirectMagic(this, this.getOwner()), SHATTER);
		level.sendParticles(ParticleTypes.ITEM_SNOWBALL, living.getX(), living.getY(0.6), living.getZ(), 30, 0.4, 0.5, 0.4, 0.15);
		level.playSound(null, living.getX(), living.getY(), living.getZ(), SoundEvents.GLASS_BREAK, SoundSource.NEUTRAL, 1.2F, 0.7F);
	}

	/** The moth's dust: it shines through the mist for a good while, to anyone looking. */
	private void gild(final ServerLevel level, final LivingEntity living) {
		living.addEffect(new MobEffectInstance(MobEffects.GLOWING, GILT_GLOW, 0), this.getEffectSource());
		GILDED.put(living, level.getGameTime() + GILT_GLOW);
		level.sendParticles(new net.minecraft.core.particles.DustParticleOptions(0xF2C14E, 1.0F), living.getX(), living.getY(0.6), living.getZ(), 18, 0.35, 0.5, 0.35, 0.0);
		level.playSound(null, living.getX(), living.getY(), living.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 0.8F, 1.4F);
	}

	/** The shard rings where it lands; what hunts by ear and has no one to chase yet comes to look there. */
	private void chime(final ServerLevel level, final Vec3 at) {
		if (this.rung) {
			return;
		}
		this.rung = true;
		level.playSound(null, at.x, at.y, at.z, SoundEvents.BELL_BLOCK, SoundSource.NEUTRAL, 1.2F, 1.5F);
		level.sendParticles(ParticleTypes.SNOWFLAKE, at.x, at.y, at.z, 16, 0.3, 0.3, 0.3, 0.04);
		int lured = life.shizune.mistinn.enemy.NoiseService.hear(level, at, CHIME_RUNG);
		if (lured >= CHIME_LURED && this.getOwner() instanceof net.minecraft.server.level.ServerPlayer hunter) {
			life.shizune.mistinn.achievement.AchievementService.grant(hunter, life.shizune.mistinn.achievement.Achievement.CHIME_LURE);
		}
	}

	private void shock(final ServerLevel level, final LivingEntity living) {
		// ice carries a current: one frozen stiff takes it the harder
		life.shizune.mistinn.body.Blows.again(level, living, level.damageSources().indirectMagic(this, this.getOwner()), frozen(living) ? SHOCK * FROZEN_SHOCK : SHOCK);
		Shock.jolt(level, living);
	}
}
