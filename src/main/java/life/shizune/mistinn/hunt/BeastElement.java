package life.shizune.mistinn.hunt;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * What a great beast's breath, spit, slams and charged blows carry beyond the blow itself. Each leaves its mark on
 * whoever it catches ({@link #afflict}): fire burns, ice freezes, thunder strikes, water knocks a hunter off their feet
 * and slows them, poison sickens, paralysis locks every limb a moment, sleep drags the eyes shut, blast goes off a
 * moment after it lands, mist takes the sight, earth throws a hunter up off the ground. Each has its own trail in the air
 * ({@link #trail}) and its own sound as it goes off.
 */
public enum BeastElement {
	FIRE(ParticleTypes.FLAME, new DustParticleOptions(0xFF6A1A, 1.4F), SoundEvents.FIRECHARGE_USE),
	ICE(ParticleTypes.SNOWFLAKE, new DustParticleOptions(0xBFEFFF, 1.4F), SoundEvents.GLASS_BREAK),
	THUNDER(ParticleTypes.ELECTRIC_SPARK, new DustParticleOptions(0xFFF27A, 1.3F), SoundEvents.TRIDENT_THUNDER.value()),
	WATER(ParticleTypes.SPLASH, new DustParticleOptions(0x3F8FE0, 1.4F), SoundEvents.GENERIC_SPLASH),
	POISON(ParticleTypes.SPORE_BLOSSOM_AIR, new DustParticleOptions(0x8A3FBF, 1.4F), SoundEvents.BREWING_STAND_BREW),
	PARALYSIS(ParticleTypes.WAX_ON, new DustParticleOptions(0xE6D64A, 1.2F), SoundEvents.BEEHIVE_WORK),
	SLEEP(ParticleTypes.END_ROD, new DustParticleOptions(0x9FB8FF, 1.2F), SoundEvents.AMETHYST_BLOCK_CHIME),
	BLAST(ParticleTypes.SMALL_FLAME, new DustParticleOptions(0xFFB347, 1.5F), SoundEvents.GENERIC_EXPLODE.value()),
	MIST(ParticleTypes.LARGE_SMOKE, new DustParticleOptions(0x6E7480, 1.8F), SoundEvents.ELYTRA_FLYING),
	EARTH(ParticleTypes.CAMPFIRE_COSY_SMOKE, new DustParticleOptions(0x8C6B45, 1.6F), SoundEvents.ROOTED_DIRT_BREAK);

	/** How long a hunter stays paralysed, asleep or blinded at full strength. */
	public static final int LOCK = 40;
	public static final int DROWSE = 80;
	public static final int BLIND = 60;

	private final ParticleOptions spark;
	private final ParticleOptions dust;
	private final SoundEvent sound;

	BeastElement(final ParticleOptions spark, final ParticleOptions dust, final SoundEvent sound) {
		this.spark = spark;
		this.dust = dust;
		this.sound = sound;
	}

	/** Its id, for its words. */
	public String id() {
		return this.name().toLowerCase(java.util.Locale.ROOT);
	}

	/**
	 * Leaves this element's mark on a victim caught by it, at a strength from 0 to 1 (a full breath is 1, a brush with a
	 * trail a little). What they wear may be lined against it ({@link HideLining}). The beast who carried it is {@code by}, for a
	 * blow that comes after (blast, thunder).
	 */
	public void afflict(final ServerLevel level, final LivingEntity victim, final GreatBeast by, final float full) {
		float through = HideLining.through(victim, this);
		float strength = full * through;
		if (through < 1.0F && strength < HideLining.SHRUGGED) {
			return;
		}
		HuntLog.caught(by, victim);
		int time = Math.max(10, Math.round(strength * 100));
		switch (this) {
			case FIRE -> victim.igniteForSeconds(Math.max(2.0F * through, strength * 6.0F));
			case ICE -> {
				life.shizune.mistinn.body.Chill.further(victim, Math.round(strength * 140), victim.getTicksRequiredToFreeze() * 3);
				victim.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, time, 1));
			}
			case THUNDER -> {
				LightningBolt bolt = EntityTypes.LIGHTNING_BOLT.create(level, EntitySpawnReason.TRIGGERED);
				if (bolt != null && strength >= 0.6F) {
					bolt.snapTo(victim.position());
					bolt.setVisualOnly(true);
					level.addFreshEntity(bolt);
				}
				life.shizune.mistinn.body.Blows.again(level, victim, level.damageSources().lightningBolt(), 3.0F * strength);
				victim.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, time / 3, 2));
			}
			case WATER -> {
				victim.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, time, 1));
				victim.addEffect(new MobEffectInstance(MobEffects.MINING_FATIGUE, time, 1));
				victim.extinguishFire();
			}
			case POISON -> victim.addEffect(new MobEffectInstance(MobEffects.POISON, time, strength >= 0.8F ? 1 : 0));
			case PARALYSIS -> {
				if (victim instanceof net.minecraft.server.level.ServerPlayer hunter && Hirari.takes(hunter)) {
					return;
				}
				int lock = Math.round(LOCK * strength);
				victim.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, lock, 9));
				BeastLocks.set(victim, lock);
				victim.addEffect(new MobEffectInstance(MobEffects.MINING_FATIGUE, lock, 4));
			}
			case SLEEP -> {
				int drowse = Math.round(DROWSE * strength);
				victim.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, drowse, 3));
				victim.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, drowse / 2, 0));
			}
			case BLAST -> BeastBlasts.set(level, victim, by, 6.0F * strength);
			case MIST -> victim.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, Math.round(BLIND * strength), 0));
			case EARTH -> {
				victim.push(0.0, 0.6 * strength, 0.0);
				victim.syncVelocity = true;
				victim.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, time / 2, 1));
			}
			default -> {
			}
		}
	}

	/** Whether a blow from this source is of this element (a beast is hardly hurt by its own). */
	public boolean own(final DamageSource source) {
		return switch (this) {
			case FIRE, BLAST -> source.is(DamageTypeTags.IS_FIRE);
			case ICE -> source.is(DamageTypeTags.IS_FREEZING);
			case THUNDER -> source.is(DamageTypeTags.IS_LIGHTNING);
			case WATER -> source.is(DamageTypeTags.IS_DROWNING);
			default -> false;
		};
	}

	/** Puts a puff of this element's trail in the air at a point. */
	public void trail(final ServerLevel level, final Vec3 at, final int count, final double spread) {
		level.sendParticles(this.spark, at.x, at.y, at.z, count, spread, spread * 0.5, spread, 0.02);
		level.sendParticles(this.dust, at.x, at.y, at.z, count, spread, spread * 0.5, spread, 0.0);
	}

	/** Its sound going off at a point. */
	public void sound(final ServerLevel level, final Vec3 at, final float volume) {
		level.playSound(null, at.x, at.y, at.z, this.sound, SoundSource.HOSTILE, volume, 0.7F);
	}

	/** The particle of its trail. */
	public ParticleOptions spark() {
		return this.spark;
	}
}
