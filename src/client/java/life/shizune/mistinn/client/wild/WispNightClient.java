package life.shizune.mistinn.client.wild;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import life.shizune.mistinn.registry.MistinnSounds;
import life.shizune.mistinn.wild.WildWeather;
import life.shizune.mistinn.wild.WispNight;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A night of lights as the hunter sees and hears it: small teal lamps rise off the water round them and drift low and
 * slow, bobbing, each for a while before it goes out; a faint teal haze lies over the fen, and now and then a hush of
 * glassy tones comes from somewhere among them. Each light is only drawn, client side: the lurkers' lamps are real, and
 * look the same.
 */
public final class WispNightClient {
	/** How many lights at the height of the night, and how far round the hunter they drift. */
	private static final int MOST = 48;
	private static final double ROUND = 26.0;
	/** The fen's faint teal haze. */
	private static final float[] TEAL = {0.20F, 0.42F, 0.40F};
	private static final float END = 72.0F;
	private static final float STEP = 0.01F;

	/** One light: where it is, the way it drifts, how long it has left and how long it had. */
	private static final class Wisp {
		private Vec3 at;
		private final Vec3 drift;
		private final float phase;
		private int left;
		private final int life;

		private Wisp(final Vec3 at, final Vec3 drift, final float phase, final int life) {
			this.at = at;
			this.drift = drift;
			this.phase = phase;
			this.left = life;
			this.life = life;
		}
	}

	private static final List<Wisp> WISPS = new ArrayList<>();
	/** The game's own plain round particle sprites: a small one for a light's heart, a larger, softer one for its halo. */
	private static final Supplier<TextureAtlasSprite> HEART = sprite("generic_2");
	private static final Supplier<TextureAtlasSprite> HALO = sprite("generic_5");
	private static float glow;
	private static int hush;

	private WispNightClient() {
	}

	public static void tick(final Minecraft mc) {
		LocalPlayer player = mc.player;
		ClientLevel level = mc.level;
		if (level == null || player == null) {
			glow = 0.0F;
			WISPS.clear();
			return;
		}
		WildWeather.Stage stage = WildWeather.Stage.values()[player.getAttachedOrElse(WispNight.WEATHER.skyType(), 0)];
		float want = stage == WildWeather.Stage.RAGING ? 1.0F : stage == WildWeather.Stage.GATHERING ? 0.3F : 0.0F;
		glow += Mth.clamp(want - glow, -STEP, STEP);
		if (mc.isPaused()) {
			return;
		}
		RandomSource random = level.getRandom();
		int wanted = Math.round(MOST * glow);
		if (WISPS.size() < wanted && random.nextInt(3) == 0) {
			Wisp wisp = rise(level, player, random);
			if (wisp != null) {
				WISPS.add(wisp);
			}
		}
		long time = level.getGameTime();
		WISPS.removeIf(wisp -> --wisp.left <= 0 || wisp.at.distanceToSqr(player.position()) > ROUND * ROUND * 2.5);
		for (Wisp wisp : WISPS) {
			double bob = Math.sin((time + wisp.phase) * 0.06) * 0.012;
			wisp.at = wisp.at.add(wisp.drift.x, bob, wisp.drift.z);
			// a light swells as it rises and dims as it goes out
			float age = 1.0F - (float) wisp.left / wisp.life;
			float bright = Math.min(1.0F, Math.min(age * 6.0F, (1.0F - age) * 6.0F));
			// a bright heart in a soft halo, flickering a little, and now and then a glimmer round it
			if (bright > 0.02F) {
				float flicker = 0.85F + random.nextFloat() * 0.15F;
				mc.particleEngine.add(new WispGlow(level, wisp.at.x, wisp.at.y, wisp.at.z, HEART.get(), 0.13F, bright * flicker));
				mc.particleEngine.add(new WispGlow(level, wisp.at.x, wisp.at.y, wisp.at.z, HALO.get(), 0.42F, 0.3F * bright * flicker));
			}
			if (random.nextFloat() < 0.1F * bright) {
				level.addParticle(ParticleTypes.GLOW, wisp.at.x + (random.nextDouble() - 0.5) * 0.3, wisp.at.y,
					wisp.at.z + (random.nextDouble() - 0.5) * 0.3, 0.0, 0.0, 0.0);
			}
		}
		if (stage != WildWeather.Stage.CALM && !WISPS.isEmpty() && --hush <= 0) {
			hush = 160 + random.nextInt(200);
			Wisp from = WISPS.get(random.nextInt(WISPS.size()));
			level.playLocalSound(from.at.x, from.at.y, from.at.z, MistinnSounds.WISP_NIGHT_HUSH, SoundSource.WEATHER,
				0.5F + 0.4F * glow, 0.9F + random.nextFloat() * 0.2F, false);
		}
	}

	private static Supplier<TextureAtlasSprite> sprite(final String name) {
		return () -> Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.PARTICLES).getSprite(Identifier.withDefaultNamespace(name));
	}

	/** A light rises off the water somewhere round the hunter, or off the peat if no water is found. */
	private static @Nullable Wisp rise(final ClientLevel level, final LocalPlayer player, final RandomSource random) {
		BlockPos best = null;
		for (int i = 0; i < 6; i++) {
			int x = Mth.floor(player.getX() + (random.nextDouble() - 0.5) * 2.0 * ROUND);
			int z = Mth.floor(player.getZ() + (random.nextDouble() - 0.5) * 2.0 * ROUND);
			BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(x, 0, z));
			if (Math.abs(top.getY() - player.getY()) > 12.0) {
				continue;
			}
			best = top;
			if (level.getFluidState(top.below()).isSource()) {
				break;
			}
		}
		if (best == null) {
			return null;
		}
		Vec3 at = new Vec3(best.getX() + random.nextDouble(), best.getY() + 0.4 + random.nextDouble() * 1.8, best.getZ() + random.nextDouble());
		double angle = random.nextDouble() * Math.PI * 2.0;
		double speed = 0.008 + random.nextDouble() * 0.02;
		Vec3 drift = new Vec3(Math.cos(angle) * speed, 0.0, Math.sin(angle) * speed);
		return new Wisp(at, drift, random.nextFloat() * 100.0F, 200 + random.nextInt(400));
	}

	/** How strongly the night of lights shows: 0 not at all, 1 at its height. */
	public static float glow() {
		return glow;
	}

	/** How many lights are drifting now. */
	public static int lights() {
		return WISPS.size();
	}

	/** Lays the fen's faint teal haze over the night. */
	public static void fog(final FogData fog) {
		if (glow <= 0.001F) {
			return;
		}
		float environment = Mth.lerp(glow, fog.environmentalEnd, END);
		fog.environmentalEnd = Math.min(fog.environmentalEnd, environment);
		fog.environmentalStart = Math.min(fog.environmentalStart, environment * 0.2F);
		float mix = 0.5F * glow;
		fog.color.set(Mth.lerp(mix, fog.color.x, TEAL[0] * 0.35F), Mth.lerp(mix, fog.color.y, TEAL[1] * 0.35F),
			Mth.lerp(mix, fog.color.z, TEAL[2] * 0.35F), fog.color.w);
	}
}
