package life.shizune.mistinn.client.wild;

import life.shizune.mistinn.rift.Aftershock;
import life.shizune.mistinn.wild.WildWeather;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.core.particles.ParticleTypes;
import life.shizune.mistinn.registry.MistinnSounds;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/**
 * An aftershock over a rift scar as the hunter sees and hears it: the old wound in the sky tears a little way open again
 * and shudders (drawn by the sky rift renderer), a blood-red haze closes in, the sky flickers now and then, ash drifts
 * down, and a low thunder rolls from somewhere overhead.
 */
public final class AftershockClient {
	private static final float[] RED = {0.42F, 0.08F, 0.06F};
	private static final float END = 44.0F;
	private static final float STEP = 0.008F;
	private static float tear;
	private static int rumble;

	private AftershockClient() {
	}

	public static void tick(final Minecraft mc) {
		LocalPlayer player = mc.player;
		ClientLevel level = mc.level;
		if (level == null || player == null) {
			tear = 0.0F;
			return;
		}
		WildWeather.Stage stage = WildWeather.Stage.values()[player.getAttachedOrElse(Aftershock.WEATHER.skyType(), 0)];
		float want = stage == WildWeather.Stage.RAGING ? 1.0F : stage == WildWeather.Stage.GATHERING ? 0.35F : 0.0F;
		tear += Mth.clamp(want - tear, -STEP, STEP);
		if (mc.isPaused() || tear <= 0.01F) {
			return;
		}
		RandomSource random = level.getRandom();
		for (int i = 0; i < Math.round(6 * tear); i++) {
			level.addParticle(ParticleTypes.WHITE_ASH, player.getX() + (random.nextDouble() - 0.5) * 24.0, player.getY() + 4.0 + random.nextDouble() * 10.0,
				player.getZ() + (random.nextDouble() - 0.5) * 24.0, 0.0, -0.05, 0.0);
		}
		if (stage == WildWeather.Stage.RAGING && random.nextInt(140) == 0) {
			level.setSkyFlashTime(2);
		}
		if (--rumble <= 0) {
			rumble = 120 + random.nextInt(160);
			level.playLocalSound(player.getX() + (random.nextDouble() - 0.5) * 60.0, player.getY() + 30.0, player.getZ() + (random.nextDouble() - 0.5) * 60.0,
				MistinnSounds.AFTERSHOCK_RUMBLE, SoundSource.WEATHER, 0.6F + 0.6F * tear, 0.9F + random.nextFloat() * 0.2F, false);
		}
	}

	/** How far the old wound has torn open again: 0 not at all, 1 at the height of it. */
	public static float tear() {
		return tear;
	}

	public static void fog(final FogData fog) {
		if (tear <= 0.001F) {
			return;
		}
		float environment = Mth.lerp(tear, fog.environmentalEnd, END);
		float distance = Mth.lerp(tear, fog.renderDistanceEnd, END * 1.6F);
		fog.environmentalEnd = Math.min(fog.environmentalEnd, environment);
		fog.renderDistanceEnd = Math.min(fog.renderDistanceEnd, distance);
		fog.environmentalStart = Math.min(fog.environmentalStart, environment * 0.1F);
		fog.renderDistanceStart = Math.min(fog.renderDistanceStart, distance * 0.1F);
		float mix = 0.7F * tear;
		fog.color.set(Mth.lerp(mix, fog.color.x, RED[0]), Mth.lerp(mix, fog.color.y, RED[1]), Mth.lerp(mix, fog.color.z, RED[2]), fog.color.w);
	}
}
