package life.shizune.mistinn.wild;

import life.shizune.mistinn.domain.Domain;
import life.shizune.mistinn.registry.MistinnSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.server.level.ServerLevel;

/**
 * 鬼燈夜: some nights the lantern fens fill with lights. Small teal lamps rise off the pools and drift low over the water
 * and the peat, dozens of them, and the fen glows faintly teal. They are only lights, and lovely to look at; but the lantern
 * lurkers' lamps are the same teal, and on such a night one cannot be told among them, and the lurkers, bolder, strike
 * from further off. It gathers for ten seconds, lasts until three to five minutes have gone or the dawn comes, and a fen
 * keeps clear of it for a day and a half after; with a hunter in a fen after dark and the calm over, a night of lights
 * rises on one second in 900 (some quarter of an hour, as a rule).
 */
public final class WispNight {
	public static final WildWeather WEATHER = new WildWeather(new WildWeather.Spec("wisp_night", Domain.Kind.FEN, 200, 3600, 6000,
		36000, 900, true, ChatFormatting.DARK_AQUA, MistinnSounds.WISP_NIGHT_HUSH), "wisp_nights", "wisp_night_sky");

	private WispNight() {
	}

	/** Whether the lights are out now over the fen that holds this spot. */
	public static boolean raging(final ServerLevel level, final double x, final double z) {
		return WEATHER.raging(level, x, z);
	}
}
