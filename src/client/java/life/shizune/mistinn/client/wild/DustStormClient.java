package life.shizune.mistinn.client.wild;

import life.shizune.mistinn.client.gear.NightVisionClient;
import life.shizune.mistinn.registry.MistinnBlocks;
import life.shizune.mistinn.registry.MistinnSounds;
import life.shizune.mistinn.wild.DustStorm;
import life.shizune.mistinn.wild.WildWeather;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * A dust storm as the hunter sees and hears it: as it gathers a brown haze creeps over the spires and the wind gets up
 * in long gusts; when it breaks the world closes in to some eighteen blocks of red dusk, grit drives sideways past them
 * wherever the sky is open, and the gusts come one on another. Night-vision goggles, switched on, read through the dust
 * nearly twice as far. As slowly, it clears.
 */
public final class DustStormClient {
	/** Under the full storm, the world ends this near; through switched-on night-vision goggles, this far. */
	private static final float END = 18.0F;
	private static final float END_GOGGLES = 34.0F;
	/** The storm's red-brown dust. */
	private static final float[] DUST = {0.74F, 0.47F, 0.27F};
	/** How far the haze comes while the storm only gathers, and how far it moves each tick. */
	private static final float GATHERING = 0.25F;
	private static final float STEP = 0.006F;
	/** The way the wind drives the grit, in blocks a tick. */
	private static final double WIND_X = 0.55;
	private static final double WIND_Z = 0.2;

	private static float haze;
	private static int gust;

	private DustStormClient() {
	}

	public static void tick(final Minecraft mc) {
		LocalPlayer player = mc.player;
		ClientLevel level = mc.level;
		if (level == null || player == null) {
			haze = 0.0F;
			return;
		}
		WildWeather.Stage stage = WildWeather.Stage.values()[player.getAttachedOrElse(DustStorm.WEATHER.skyType(), 0)];
		float want = stage == WildWeather.Stage.RAGING ? 1.0F : stage == WildWeather.Stage.GATHERING ? GATHERING : 0.0F;
		haze += Mth.clamp(want - haze, -STEP, STEP);
		if (haze <= 0.01F || mc.isPaused()) {
			return;
		}
		RandomSource random = level.getRandom();
		// grit driven sideways past them wherever the sky is open, upwind of them so that it streams through
		BlockParticleOption grit = new BlockParticleOption(ParticleTypes.BLOCK, MistinnBlocks.OCHRE_GRIT.defaultBlockState());
		BlockParticleOption dust = new BlockParticleOption(ParticleTypes.FALLING_DUST, MistinnBlocks.OCHRE_GRIT.defaultBlockState());
		int count = Math.round(haze * haze * 26.0F);
		for (int i = 0; i < count; i++) {
			double x = player.getX() - 8.0 + (random.nextDouble() - 0.5) * 24.0;
			double z = player.getZ() + (random.nextDouble() - 0.5) * 24.0;
			double y = player.getY() - 1.0 + random.nextDouble() * 6.0;
			if (level.getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(x), Mth.floor(z)) > y) {
				continue;
			}
			if (random.nextInt(3) == 0) {
				level.addParticle(dust, x, y + 4.0, z, 0.0, 0.0, 0.0);
			} else {
				double lift = (random.nextDouble() - 0.3) * 0.08;
				level.addParticle(grit, x, y, z, WIND_X + random.nextDouble() * 0.2, lift, WIND_Z + (random.nextDouble() - 0.5) * 0.1);
			}
		}
		// the gusts: now and then while it gathers, one on another while it blows
		if (--gust <= 0) {
			gust = stage == WildWeather.Stage.RAGING ? 40 + random.nextInt(40) : 120 + random.nextInt(120);
			double angle = random.nextDouble() * Math.PI * 2.0;
			level.playLocalSound(player.getX() + Math.cos(angle) * 4.0, player.getY() + 2.0, player.getZ() + Math.sin(angle) * 4.0,
				MistinnSounds.DUST_STORM_GUST, SoundSource.WEATHER, 0.25F + 0.55F * haze, 0.8F + random.nextFloat() * 0.3F, false);
		}
	}

	/** How thick the dust is: 0 none, 1 the full storm. */
	public static float haze() {
		return haze;
	}

	/** How far the world reaches under the full storm now: the goggles' tube reads through the dust better than the eye. */
	public static float sight() {
		return Mth.lerp(NightVisionClient.level(1.0F), END, END_GOGGLES);
	}

	/** Draws the storm's dust in over whatever the world was going to be drawn with. */
	public static void fog(final FogData fog) {
		if (haze <= 0.001F) {
			return;
		}
		float end = sight();
		float environment = Mth.lerp(haze, fog.environmentalEnd, end);
		float distance = Mth.lerp(haze, fog.renderDistanceEnd, end);
		fog.environmentalEnd = Math.min(fog.environmentalEnd, environment);
		fog.renderDistanceEnd = Math.min(fog.renderDistanceEnd, distance);
		fog.environmentalStart = Math.min(fog.environmentalStart, environment * 0.05F);
		fog.renderDistanceStart = Math.min(fog.renderDistanceStart, distance * 0.05F);
		fog.skyEnd = Math.min(fog.skyEnd, distance);
		fog.cloudEnd = Math.min(fog.cloudEnd, distance);
		float light = Mth.clamp((0.299F * fog.color.x + 0.587F * fog.color.y + 0.114F * fog.color.z) / 0.6F, 0.25F, 1.0F);
		float mix = 0.85F * haze;
		fog.color.set(Mth.lerp(mix, fog.color.x, DUST[0] * light), Mth.lerp(mix, fog.color.y, DUST[1] * light),
			Mth.lerp(mix, fog.color.z, DUST[2] * light), fog.color.w);
	}
}
