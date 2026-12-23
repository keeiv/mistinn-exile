package life.shizune.mistinn.client.view;

import it.unimi.dsi.fastutil.ints.Int2IntMap;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntSet;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.client.enemy.Pressure;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Breath in the cold. Where it is cold enough to snow, and anywhere cool once night falls, whatever breathes is seen to:
 * a small white puff at the mouth every few seconds, drifting forward and up and gone. The hunter's own comes quicker
 * while they run, and quicker still while they are hunted ({@link Pressure}); a creature's quickens as it runs. The dead
 * that walk breathe not at all, nor do the mist's things, the rift's or the crystal's ({@link #BREATHLESS}), so a figure in
 * the snow with no breath about it is one to be wary of. Under water, or
 * with the head under anything wet, there is none.
 *
 * <p>Only seen: nothing is sent or kept. Each living thing near the camera is looked at once a tick, a few dozen at most,
 * and the motes are the game's own particles, so the particle setting thins them as it does every other.
 */
public final class Breath {
	/** How far from the camera breath is drawn, and for how many at most. */
	private static final double REACH = 24.0;
	private static final int MOST = 32;
	/** Ticks between breaths: at rest, running, and the quickest the hunter's can come when hunted hard. */
	private static final int AT_REST = 64;
	private static final int RUNNING = 30;
	private static final int QUICKEST = 18;
	/** How many ticks a breath out lasts. */
	private static final int OUT = 4;
	/** A breath is a few motes of pale mist, small enough not to hide a face. */
	private static final DustParticleOptions MIST = new DustParticleOptions(0xE6ECF0, 0.55F);
	/** Below this biome warmth, a cool night shows breath too. */
	private static final float COOL = 0.45F;

	/**
	 * What does not breathe, besides the dead that walk: the keepers, the mist's servants, the rift's things, the crystal
	 * beasts and the machines, and the game's own golems, blazes, slimes and the like.
	 */
	public static final TagKey<EntityType<?>> BREATHLESS = TagKey.create(Registries.ENTITY_TYPE, Mistinn.id("breathless"));
	/** Each breather's ticks until their next breath, by the entity's number. */
	private static final Int2IntMap NEXT = new Int2IntOpenHashMap();
	/** Who has been seen to breathe since the count was last cleared, for tests. */
	private static final IntSet SEEN = new IntOpenHashSet();
	private static int puffs;

	private Breath() {
	}

	/** The dead that jerk as they stand. The mist's own have motions of their own, and one of them lying still must not give itself away. */
	public static boolean restless(final LivingEntity entity) {
		return entity.is(EntityTypeTags.UNDEAD) && !entity.is(BREATHLESS);
	}

	/** How many puffs have been made since the game started. */
	public static int puffs() {
		return puffs;
	}

	/** Whether this creature has been seen to breathe since {@link #forget()}. */
	public static boolean seen(final Entity entity) {
		return SEEN.contains(entity.getId());
	}

	/** Forgets who has been seen to breathe. */
	public static void forget() {
		SEEN.clear();
	}

	/** Each tick: every breather near the camera a tick closer to their next breath, and a puff for those breathing out. */
	public static void tick(final Minecraft mc) {
		ClientLevel level = mc.level;
		if (level == null || mc.isPaused()) {
			if (level == null) {
				NEXT.clear();
			}
			return;
		}
		Camera camera = mc.gameRenderer.mainCamera();
		Vec3 eye = camera.position();
		int looked = 0;
		IntSet near = new IntOpenHashSet();
		for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, new AABB(eye, eye).inflate(REACH), Breath::breathes)) {
			if (looked++ >= MOST) {
				break;
			}
			int id = entity.getId();
			near.add(id);
			if (!cold(level, BlockPos.containing(entity.getEyePosition()))) {
				NEXT.remove(id);
				continue;
			}
			int left = NEXT.getOrDefault(id, entity.getRandom().nextInt(AT_REST));
			left--;
			if (left < OUT && left >= 0) {
				puff(level, entity, left);
			}
			if (left < 0) {
				left = every(mc, entity) + entity.getRandom().nextInt(8);
			}
			NEXT.put(id, left);
		}
		NEXT.keySet().retainAll(near);
	}

	/** Whether this is a living thing that breathes, out in the air. */
	static boolean breathes(final LivingEntity entity) {
		return entity.isAlive() && !entity.isSpectator() && !entity.isInvisible() && !(entity instanceof ArmorStand)
			&& !entity.is(EntityTypeTags.UNDEAD) && !entity.is(BREATHLESS)
			&& !entity.isEyeInFluid(net.minecraft.tags.FluidTags.WATER)
			&& !entity.isEyeInFluid(net.minecraft.tags.FluidTags.LAVA);
	}

	/** Whether it is cold enough here to see breath: snow weather, or a cool place at night. */
	static boolean cold(final ClientLevel level, final BlockPos at) {
		Biome biome = level.getBiome(at).value();
		if (biome.coldEnoughToSnow(at, level.getSeaLevel())) {
			return true;
		}
		return biome.getBaseTemperature() < COOL && level.isDarkOutside();
	}

	/** How many ticks until this one breathes again. */
	private static int every(final Minecraft mc, final LivingEntity entity) {
		int every = entity.isSprinting() || entity.getDeltaMovement().horizontalDistanceSqr() > 0.04 ? RUNNING : AT_REST;
		if (entity == mc.player) {
			every = Math.round(Mth.lerp(Pressure.tension(), every, Math.min(every, QUICKEST)));
		}
		return every;
	}

	/** One breath out: a puff or two at the mouth, drifting the way the head is turned. */
	private static void puff(final ClientLevel level, final LivingEntity entity, final int left) {
		Vec3 look = Vec3.directionFromRotation(0.0F, entity.getYHeadRot());
		double out = entity.getBbWidth() * 0.5 + 0.22;
		Vec3 mouth = entity.getEyePosition().add(look.scale(out)).add(0.0, -0.18 * entity.getScale(), 0.0);
		if (entity == Minecraft.getInstance().player && Minecraft.getInstance().options.getCameraType().isFirstPerson()) {
			// from the hunter's own eyes it is seen a little ahead, below the middle of the view
			Vec3 ahead = entity.getViewVector(1.0F);
			mouth = entity.getEyePosition().add(ahead.scale(0.55)).add(0.0, -0.22, 0.0);
		}
		double speed = 0.012 + 0.01 * (OUT - left);
		RandomSource random = entity.getRandom();
		for (int i = 0; i < 3; i++) {
			level.addParticle(MIST, mouth.x + (random.nextDouble() - 0.5) * 0.08, mouth.y + (random.nextDouble() - 0.5) * 0.06,
				mouth.z + (random.nextDouble() - 0.5) * 0.08, look.x * speed, 0.004, look.z * speed);
		}
		puffs++;
		SEEN.add(entity.getId());
	}
}
