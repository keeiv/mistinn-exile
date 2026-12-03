package life.shizune.mistinn.wild;

import life.shizune.mistinn.domain.Domain;
import life.shizune.mistinn.registry.MistinnSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.server.level.ServerLevel;

/**
 * 赭塵暴: now and then the wind over the ochre spires rises and lifts the grit off the ground, and a storm of red dust
 * blows through the pillars. While it blows, a hunter sees no more than a few blocks of brown dusk round them, and its
 * roar drowns the small sounds: the trickle of grit from a pillar that a chalk scorpion lets go before it drops can no
 * longer be told from the wind's. The vultures cannot ride it and keep to their pillars. It gathers for a quarter of a
 * minute and blows for a minute and a half or so; a stand of spires keeps calm a quarter of an hour after, and with a
 * hunter there and the calm over a storm rises on one second in 1200 (some twenty minutes, as a rule).
 */
public final class DustStorm {
	public static final WildWeather WEATHER = new WildWeather(new WildWeather.Spec("dust_storm", Domain.Kind.SPIRES, 300, 1500, 2100,
		18000, 1200, false, ChatFormatting.GOLD, MistinnSounds.DUST_STORM_GUST), "dust_storms", "dust_storm_sky");

	private DustStorm() {
	}

	/** Whether a storm is blowing now over the spires that hold this spot. */
	public static boolean raging(final ServerLevel level, final double x, final double z) {
		return WEATHER.raging(level, x, z);
	}
}
