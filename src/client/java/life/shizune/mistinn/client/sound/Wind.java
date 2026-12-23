package life.shizune.mistinn.client.sound;

import life.shizune.mistinn.client.mist.ShoreAmbience;
import life.shizune.mistinn.client.mist.ShoreMistClient;
import life.shizune.mistinn.client.mixin.ChannelAccessor;
import life.shizune.mistinn.client.mixin.SoundEngineAccessor;
import life.shizune.mistinn.client.mixin.SoundManagerAccessor;
import life.shizune.mistinn.registry.MistinnSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.ChannelAccess;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The wind, as loud as the place is open to it. Out on a hilltop or a lake it blows strong and gusts; under trees it
 * drops; indoors it is a dull moan through the walls, and only while the sky is somewhere near; down a cave it is gone.
 * It rises with height above the sea and above the ground just below, and with rain and storm. Where the place already
 * has its own wind (a biome's own air, or the shore mist) it keeps back, so the two do not pile up.
 *
 * <p>How open the place is, is read off the sky: a handful of points at the listener's ears and in two rings about them,
 * each either under open sky or not; under a roof, also how far walls close the listener in. That costs a few dozen
 * block lookups twice a second, the same whether the acoustics are
 * on or off. With them on ({@link Acoustics#enabled()}) the wind heard through walls is also dulled on the sound device,
 * and comes through deafened ears after a blast, like every other sound.
 */
public final class Wind {
	/** How loud the wind is at its strongest: it is the air of a place, under everything else that is heard there. */
	public static final float LOUDEST = 0.34F;
	/** The middle the gusts swell about. */
	private static final float STEADY = 0.88F;
	/** Below this the wind is not played at all. */
	private static final float HEARD = 0.01F;
	/** How often the place is looked at again, and how much of the way to what was found the wind goes each tick. */
	private static final int LOOK_EVERY = 10;
	private static final float SETTLE = 0.04F;
	/** The two rings of points round the listener, in blocks, and how many points each. */
	private static final int NEAR = 4;
	private static final int WIDE = 9;
	private static final int NEAR_POINTS = 4;
	private static final int WIDE_POINTS = 8;
	/** How much the listener's own point counts, against the rings. */
	private static final float OWN_SHARE = 0.4F;
	/** Heights at which the wind is as strong as it gets: above the sea, and above the ground just below. */
	private static final float HIGH = 90.0F;
	private static final float ABOVE_GROUND = 24.0F;
	/** How deep (in blocks) a roof alone puts the wind, and how much deeper walls all round do. */
	private static final float ROOF_DEPTH = 0.6F;
	private static final float WALLS_DEPTH = 1.0F;
	/** How far round the listener walls are looked for, at the height of their ears, and in how many ways. */
	private static final int WALL_REACH = 8;
	private static final int WALL_WAYS = 8;
	/** How much of the wind is left where the place has its own. */
	private static final float OWN_AIR = 0.45F;

	private static @Nullable Loop playing;
	private static float sky;
	private static float target;
	private static float depth;
	private static long ticks;

	private Wind() {
	}

	/** Each tick: the place looked at now and then, and the wind started or let go. */
	public static void tick(final Minecraft mc) {
		ClientLevel level = mc.level;
		if (level == null || mc.player == null) {
			stop();
			sky = 0.0F;
			target = 0.0F;
			return;
		}
		if (mc.isPaused()) {
			return;
		}
		if (ticks++ % LOOK_EVERY == 0) {
			look(mc, level);
		}
		if (target > HEARD && (playing == null || playing.isStopped() || !mc.getSoundManager().isActive(playing))) {
			playing = new Loop();
			mc.getSoundManager().play(playing);
		}
	}

	/** How open to the sky the place was last found, nought to one. */
	public static float sky() {
		return sky;
	}

	/** How loud the wind is heading for now, nought to one of its loudest. */
	public static float target() {
		return target;
	}

	/** How deep the walls put the wind now, in blocks. */
	public static float depth() {
		return depth;
	}

	/** How loud the wind is playing now, or nought if it is not. */
	public static float volume() {
		return playing == null || playing.isStopped() ? 0.0F : playing.getVolume();
	}

	/** Whether the wind is being heard now. */
	public static boolean playing() {
		return playing != null && !playing.isStopped();
	}

	private static void stop() {
		if (playing != null) {
			playing.end();
			playing = null;
		}
	}

	/** Looks at the place round the listener's ears: how open, how high, what weather. */
	private static void look(final Minecraft mc, final ClientLevel level) {
		if (!level.dimensionType().hasSkyLight() || level.dimensionType().hasCeiling()) {
			sky = 0.0F;
			target = 0.0F;
			return;
		}
		Vec3 ear = mc.player.getEyePosition();
		BlockPos at = BlockPos.containing(ear);
		sky = open(level, at);
		float above = Mth.clamp((float) (ear.y - level.getSeaLevel() - 4.0) / HIGH, 0.0F, 1.0F);
		float ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at.getX(), at.getZ());
		float overGround = Mth.clamp((float) (ear.y - ground) / ABOVE_GROUND, 0.0F, 1.0F);
		float rain = level.getRainLevel(1.0F);
		float storm = level.getThunderLevel(1.0F);
		float strength = Mth.clamp(0.25F + 0.6F * above + 0.2F * overGround + 0.35F * rain + 0.3F * storm, 0.0F, 1.0F);
		// through the walls only a little gets in, and none at all once no sky is near
		float through = sky <= 0.0F ? 0.0F : 0.08F + 0.92F * (float) Math.pow(sky, 1.3);
		boolean roofed = !level.canSeeSky(at);
		float walls = roofed ? walled(level, at) : 0.0F;
		through *= 1.0F - 0.5F * walls;
		float own = 1.0F;
		if (level.environmentAttributes().getValue(EnvironmentAttributes.AMBIENT_SOUNDS, ear).loop().isPresent()) {
			own = OWN_AIR;
		}
		if (ShoreAmbience.playing()) {
			own = Math.min(own, 1.0F - 0.8F * Math.min(1.0F, ShoreMistClient.density()));
		}
		boolean underWater = mc.gameRenderer.mainCamera().getFluidInCamera() == FogType.WATER;
		target = strength * through * own * (underWater ? 0.15F : 1.0F);
		depth = roofed ? (1.0F - sky) * (ROOF_DEPTH + WALLS_DEPTH * walls) : 0.0F;
	}

	/** How open to the sky the place round a point is: the point itself, and two rings about it, at its height. */
	static float open(final ClientLevel level, final BlockPos at) {
		float own = level.canSeeSky(at) ? 1.0F : 0.0F;
		int seen = 0;
		for (int i = 0; i < NEAR_POINTS; i++) {
			seen += seen(level, at, NEAR, i, NEAR_POINTS) ? 1 : 0;
		}
		for (int i = 0; i < WIDE_POINTS; i++) {
			seen += seen(level, at, WIDE, i, WIDE_POINTS) ? 1 : 0;
		}
		return OWN_SHARE * own + (1.0F - OWN_SHARE) * seen / (NEAR_POINTS + WIDE_POINTS);
	}

	/** How closed in by walls the point is: the share of ways round it, level, that meet something solid close by. */
	static float walled(final ClientLevel level, final BlockPos at) {
		int met = 0;
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int i = 0; i < WALL_WAYS; i++) {
			double turn = 2.0 * Math.PI * i / WALL_WAYS;
			for (int step = 1; step <= WALL_REACH; step++) {
				pos.set(at.getX() + (int) Math.round(Math.cos(turn) * step), at.getY(), at.getZ() + (int) Math.round(Math.sin(turn) * step));
				if (level.getBlockState(pos).isSolid()) {
					met++;
					break;
				}
			}
		}
		return (float) met / WALL_WAYS;
	}

	private static boolean seen(final ClientLevel level, final BlockPos at, final int radius, final int i, final int of) {
		double turn = 2.0 * Math.PI * (i + 0.5) / of;
		return level.canSeeSky(at.offset((int) Math.round(Math.cos(turn) * radius), 0, (int) Math.round(Math.sin(turn) * radius)));
	}

	/** The loop itself: it follows what the place gives from tick to tick, gusting, and stops once it has died away. */
	private static final class Loop extends AbstractTickableSoundInstance {
		private float level;
		private float told = -1.0F;
		private float toldDeaf = -1.0F;
		private int age;

		Loop() {
			super(MistinnSounds.AMBIENT_WIND, SoundSource.AMBIENT, SoundInstance.createUnseededRandom());
			this.looping = true;
			this.delay = 0;
			this.relative = true;
			this.attenuation = SoundInstance.Attenuation.NONE;
			this.level = 0.0F;
			this.volume = 0.001F;
		}

		/** Started even while the ambient sounds are turned all the way down, so turning them up finds it blowing. */
		@Override
		public boolean canStartSilent() {
			return true;
		}

		@Override
		public void tick() {
			this.age++;
			this.level += (target - this.level) * SETTLE;
			if (this.level < HEARD * 0.5F && target < HEARD) {
				this.stop();
				return;
			}
			// gusts: two slow swells over each other, wider in a storm; nothing quick enough to be heard as a flutter
			float t = this.age / 20.0F;
			float storm = Minecraft.getInstance().level == null ? 0.0F : Minecraft.getInstance().level.getThunderLevel(1.0F);
			float gust = STEADY + (0.08F + 0.08F * storm) * Mth.sin(t * 0.37F) + 0.04F * Mth.sin(t * 0.91F + 1.3F);
			this.volume = Math.max(0.001F, this.level * gust * LOUDEST);
			this.pitch = 0.95F + 0.08F * (gust - STEADY) + 0.03F * storm;
			this.muffle();
		}

		/** Through the walls, and through deafened ears, the wind is dulled on the device like any other sound. */
		private void muffle() {
			Minecraft mc = Minecraft.getInstance();
			if (!Efx.ready() || !Acoustics.enabled()) {
				// told afresh once they are back
				this.told = Float.NEGATIVE_INFINITY;
				return;
			}
			float deaf = Deafness.ears(mc);
			if (Math.abs(depth - this.told) < 0.05F && Math.abs(deaf - this.toldDeaf) < 0.02F) {
				return;
			}
			SoundEngine engine = ((SoundManagerAccessor) mc.getSoundManager()).mistinn$engine();
			ChannelAccess.ChannelHandle handle = ((SoundEngineAccessor) engine).mistinn$channels().get(this);
			if (handle == null) {
				return;
			}
			this.told = depth;
			this.toldDeaf = deaf;
			boolean underWater = mc.gameRenderer.mainCamera().getFluidInCamera() == FogType.WATER;
			Muffle muffle = Muffle.of(depth, underWater).deafened(deaf);
			int when = Efx.opened();
			handle.execute(channel -> Efx.hear(((ChannelAccessor) channel).mistinn$source(), muffle, when));
		}

		void end() {
			this.stop();
		}
	}
}
