package life.shizune.mistinn.client.sound;

import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.registry.MistinnSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 夜裡的蟲: crickets in the grass round the listener on a dry mild night, each on a spot of its own. One falls silent when
 * something walks near it, and at once when it is something hostile, from further; it starts again a while after that has
 * gone. So the side of the night that has gone quiet is the side to watch.
 */
public final class Insects {
	/** How many sing round the listener at once, and how near and how far off they sit. */
	private static final int MOST = 6;
	private static final double NEAREST = 5.0;
	private static final double FURTHEST = 15.0;
	private static final double GONE = 21.0;
	/** How near a hostile creature silences one, and how near anything else does that walks, runs or creeps. */
	public static final double FOE = 11.0;
	private static final double WALKS = 4.5;
	private static final double RUNS = 8.0;
	private static final double CREEPS = 1.5;
	private static final double STIRS = 0.0016;
	/** How long one keeps silent after it was disturbed, in ticks, and that much again at most. */
	private static final int HUSH = 90;
	private static final int LISTEN_EVERY = 4;
	/** Colder than this there are none. */
	private static final float COLD = 0.3F;

	/** One of them: where it sits, whether it is of the kind that trills, and what it is singing. */
	private static final class Singer {
		private final Vec3 at;
		private final boolean trills;
		private final float pitch;
		private int wait;
		private @Nullable SoundInstance song;

		private Singer(final Vec3 at, final RandomSource random) {
			this.at = at;
			this.trills = random.nextInt(4) == 0;
			this.pitch = 0.94F + random.nextFloat() * 0.12F;
			this.wait = random.nextInt(50);
		}
	}

	private static final List<Singer> SINGERS = new ArrayList<>();
	private static int ticks;

	private Insects() {
	}

	public static void tick(final Minecraft mc) {
		ClientLevel level = mc.level;
		if (level == null || mc.player == null) {
			SINGERS.clear();
			return;
		}
		if (mc.isPaused()) {
			return;
		}
		ticks++;
		Vec3 ear = mc.player.getEyePosition();
		boolean night = night(level);
		SINGERS.removeIf(singer -> {
			boolean gone = !night || !singer.at.closerThan(ear, GONE);
			if (gone) {
				hush(mc, singer);
			}
			return gone;
		});
		if (!night) {
			return;
		}
		if (ticks % 5 == 0 && SINGERS.size() < MOST) {
			settle(level, ear);
		}
		if (ticks % LISTEN_EVERY == 0) {
			listen(mc, level, ear);
		}
		for (Singer singer : SINGERS) {
			if (singer.wait-- <= 0) {
				sing(mc, singer);
			}
		}
	}

	/** Whether any would sing: a dry night under a sky that has nights. */
	private static boolean night(final ClientLevel level) {
		return level.dimensionType().hasSkyLight() && level.isDarkOutside() && level.getRainLevel(1.0F) < 0.2F;
	}

	/** One try at a spot in the grass for one more. */
	private static void settle(final ClientLevel level, final Vec3 ear) {
		RandomSource random = level.getRandom();
		double turn = random.nextDouble() * Math.PI * 2.0;
		double far = NEAREST + random.nextDouble() * (FURTHEST - NEAREST);
		BlockPos column = BlockPos.containing(ear.x + Math.cos(turn) * far, ear.y, ear.z + Math.sin(turn) * far);
		BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
		if (Math.abs(top.getY() - ear.y) > 10.0 || !grass(level, top)) {
			return;
		}
		Vec3 at = Vec3.atCenterOf(top);
		if (SINGERS.stream().noneMatch(singer -> singer.at.closerThan(at, 3.0))) {
			SINGERS.add(new Singer(at, random));
		}
	}

	private static boolean grass(final ClientLevel level, final BlockPos feet) {
		Holder<Biome> biome = level.getBiome(feet);
		BlockState under = level.getBlockState(feet.below());
		return biome.value().getBaseTemperature() >= COLD && biome.value().hasPrecipitation() && under.is(BlockTags.SUBSTRATE_OVERWORLD) && level.getFluidState(feet).isEmpty()
			&& !level.getBlockState(feet).is(BlockTags.SNOW);
	}

	/** Silences each that has something too near it. */
	private static void listen(final Minecraft mc, final ClientLevel level, final Vec3 ear) {
		List<LivingEntity> about = level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(ear, (GONE + FOE) * 2.0, 32.0, (GONE + FOE) * 2.0),
			body -> body.isAlive() && !body.isSpectator() && !body.isInvisible());
		for (Singer singer : SINGERS) {
			for (LivingEntity body : about) {
				double reach = reach(body);
				if (reach > 0.0 && body.distanceToSqr(singer.at) < reach * reach) {
					hush(mc, singer);
					singer.wait = Math.max(singer.wait, HUSH + level.getRandom().nextInt(HUSH));
					break;
				}
			}
		}
	}

	/** How near this one silences them, as it moves now. */
	private static double reach(final LivingEntity body) {
		if (body instanceof Enemy) {
			return FOE;
		}
		if (moved(body) < STIRS) {
			return 0.0;
		}
		return body.isSprinting() ? RUNS : body instanceof Player && body.isCrouching() ? CREEPS : WALKS;
	}

	private static double moved(final Entity body) {
		double x = body.getX() - body.xo;
		double z = body.getZ() - body.zo;
		return x * x + z * z;
	}

	private static void sing(final Minecraft mc, final Singer singer) {
		RandomSource random = mc.level.getRandom();
		singer.song = new SimpleSoundInstance(singer.trills ? MistinnSounds.INSECT_TRILL : MistinnSounds.INSECT_CHIRP, SoundSource.AMBIENT, singer.trills ? 0.5F : 0.6F, singer.pitch,
			SoundInstance.createUnseededRandom(), singer.at.x, singer.at.y, singer.at.z);
		mc.getSoundManager().play(singer.song);
		singer.wait = 62 + random.nextInt(singer.trills ? 160 : 70);
	}

	private static void hush(final Minecraft mc, final Singer singer) {
		if (singer.song != null) {
			mc.getSoundManager().stop(singer.song);
			singer.song = null;
		}
	}

	/** How many sit round the listener now, and how many of those are not keeping silent (test hooks). */
	public static int about() {
		return SINGERS.size();
	}

	public static int singing() {
		return (int) SINGERS.stream().filter(singer -> singer.song != null).count();
	}
}
