package life.shizune.mistinn.world;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

/**
 * 一波一波: what hunters can tell of a fight that comes in waves, on a bar: how long until it comes, which wave is up and how
 * many of it still stand. The last few of a wave shine through the ground once it has gone on a while, so that no night is
 * spent looking for one creature behind a hill.
 */
public final class WaveBar {
	/** How many left of a wave are few enough to show, and how long after it came. */
	public static final int LAST = 2;
	public static final int SOUGHT = 300;
	/** The fights are looked at every second at the longest, so a little over that. */
	private static final int SHINE = 30;

	/** One fight's bar, the wave it tells of, since when, and the most of that wave seen standing. */
	private static final class Shown {
		private final ServerBossEvent bar;
		private int wave = -1;
		private int most;
		private long from;

		private Shown(final BossEvent.BossBarColor colour) {
			this.bar = new ServerBossEvent(UUID.randomUUID(), Component.empty(), colour, BossEvent.BossBarOverlay.PROGRESS);
		}
	}

	private static final Map<String, Shown> BARS = new HashMap<>();

	private WaveBar() {
	}

	public static void register() {
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			BARS.values().forEach(shown -> shown.bar.removeAllPlayers());
			BARS.clear();
		});
	}

	/** The fight has not begun: its first wave comes at {@code at}. */
	public static void coming(final String fight, final BossEvent.BossBarColor colour, final Component name, final long at, final long now,
		final Collection<ServerPlayer> near) {
		Shown shown = turned(fight, colour, 0, 0, now);
		shown.bar.setName(name);
		shown.bar.setProgress(at <= shown.from ? 1.0F : Mth.clamp((float) (now - shown.from) / (at - shown.from), 0.0F, 1.0F));
		show(shown.bar, near);
	}

	/** A wave is up, and these of it still stand. */
	public static void wave(final ServerLevel level, final String fight, final BossEvent.BossBarColor colour, final Component name, final int wave,
		final List<UUID> standing, final Collection<ServerPlayer> near) {
		long now = level.getGameTime();
		Shown shown = turned(fight, colour, wave, standing.size(), now);
		shown.bar.setName(name);
		shown.bar.setProgress(Mth.clamp((float) standing.size() / Math.max(1, shown.most), 0.0F, 1.0F));
		if (standing.size() <= LAST && now - shown.from >= SOUGHT) {
			for (UUID id : standing) {
				if (level.getEntity(id) instanceof LivingEntity foe) {
					foe.addEffect(new MobEffectInstance(MobEffects.GLOWING, SHINE, 0, false, false));
				}
			}
		}
		show(shown.bar, near);
	}

	/** The fight is over, however it went: its bar comes down. */
	public static void over(final String fight) {
		Shown shown = BARS.remove(fight);
		if (shown != null) {
			shown.bar.removeAllPlayers();
		}
	}

	private static Shown turned(final String fight, final BossEvent.BossBarColor colour, final int wave, final int standing, final long now) {
		Shown shown = BARS.computeIfAbsent(fight, id -> new Shown(colour));
		if (shown.wave != wave) {
			shown.wave = wave;
			shown.most = 0;
			shown.from = now;
		}
		shown.most = Math.max(shown.most, standing);
		return shown;
	}

	private static void show(final ServerBossEvent bar, final Collection<ServerPlayer> near) {
		for (ServerPlayer player : List.copyOf(bar.getPlayers())) {
			if (!near.contains(player)) {
				bar.removePlayer(player);
			}
		}
		near.forEach(bar::addPlayer);
	}

	/** What a fight's bar says to those near it, or nothing while nobody sees one. */
	public static String text(final String fight) {
		Shown shown = BARS.get(fight);
		return shown == null || shown.bar.getPlayers().isEmpty() ? "" : shown.bar.getName().getString();
	}
}
