package life.shizune.mistinn.wild;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.domain.Domain;
import life.shizune.mistinn.domain.DomainService;
import life.shizune.mistinn.net.Synced;
import life.shizune.mistinn.registry.MistinnSounds;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import org.jspecify.annotations.Nullable;

/**
 * 赭塵暴: now and then the wind over the ochre spires rises and lifts the grit off the ground, and a storm of red dust
 * blows through the pillars. While it blows, a hunter sees no more than a few blocks of brown dusk round them, and its
 * roar drowns the small sounds: the trickle of grit from a pillar that a chalk scorpion lets go before it drops can no
 * longer be told from the wind's. The vultures cannot ride it and keep to their pillars. Each stand of spires has its
 * own weather: a storm rises over one only while a hunter is there, and not again for a while after it passes.
 */
public final class DustStorm {
	/** How long it gathers before it breaks, and how long it blows at the least and the most. */
	public static final int GATHER = 300;
	public static final int SHORTEST = 1500;
	public static final int LONGEST = 2100;
	/** How long a stand of spires stays calm after a storm has passed (a quarter of an hour). */
	public static final int CALM = 18000;
	/** With a hunter there and the calm over, a storm rises on one second in this many (some twenty minutes, as a rule). */
	public static final int ODDS = 1200;
	/** Under the automated tests no storm comes of itself, so that the other tests in the spires see clearly. */
	private static final boolean AUTOMATED = System.getProperty("fabric.client.gametest") != null;

	/** Where the weather over the spires stands, as each hunter's client sees it. */
	public enum Stage {
		CALM, GATHERING, RAGING
	}

	/** One stand of spires' weather: when the storm breaks and passes (both 0 when none is coming), and the soonest the next may rise. */
	public record Storm(int domain, long breaks, long passes, long next) {
		public static final Codec<Storm> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.INT.fieldOf("domain").forGetter(Storm::domain),
			Codec.LONG.fieldOf("breaks").forGetter(Storm::breaks),
			Codec.LONG.fieldOf("passes").forGetter(Storm::passes),
			Codec.LONG.fieldOf("next").forGetter(Storm::next)
		).apply(i, Storm::new));

		public boolean coming() {
			return this.passes != 0L;
		}

		public Stage stage(final long now) {
			return !this.coming() || now >= this.passes ? Stage.CALM : now >= this.breaks ? Stage.RAGING : Stage.GATHERING;
		}
	}

	public static final AttachmentType<List<Storm>> STORMS = AttachmentRegistry.<List<Storm>>builder()
		.persistent(Storm.CODEC.listOf())
		.buildAndRegister(Mistinn.id("dust_storms"));
	/** On each hunter under a storm (gathering or blowing): what their client should draw and play. */
	public static final AttachmentType<Integer> SKY = Synced.of(AttachmentRegistry.<Integer>builder()
		.syncWith(ByteBufCodecs.VAR_INT, AttachmentSyncPredicate.targetOnly())
		.buildAndRegister(Mistinn.id("dust_storm_sky")), ByteBufCodecs.VAR_INT, Synced.Reach.SELF);

	private DustStorm() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 20 == 0) {
				tick(server);
			}
		});
	}

	public static @Nullable Storm storm(final MinecraftServer server, final int domain) {
		for (Storm storm : server.overworld().getAttachedOrElse(STORMS, List.of())) {
			if (storm.domain() == domain) {
				return storm;
			}
		}
		return null;
	}

	private static void set(final MinecraftServer server, final Storm changed) {
		List<Storm> all = new ArrayList<>(server.overworld().getAttachedOrElse(STORMS, List.of()));
		all.removeIf(storm -> storm.domain() == changed.domain());
		all.add(changed);
		server.overworld().setAttached(STORMS, List.copyOf(all));
	}

	/** What a hunter's client is told of the sky over them. */
	public static Stage sky(final ServerPlayer player) {
		return Stage.values()[player.getAttachedOrElse(SKY, 0)];
	}

	/** Whether a storm is blowing now over the spires that hold this spot. */
	public static boolean raging(final ServerLevel level, final double x, final double z) {
		Domain domain = DomainService.at(level, x, z);
		if (domain == null || domain.kind() != Domain.Kind.SPIRES) {
			return false;
		}
		Storm storm = storm(level.getServer(), domain.id());
		return storm != null && storm.stage(level.getGameTime()) == Stage.RAGING;
	}

	private static void tick(final MinecraftServer server) {
		ServerLevel level = server.overworld();
		long now = level.getGameTime();
		List<ServerPlayer> seen = new ArrayList<>();
		for (Domain domain : DomainService.of(server, Domain.Kind.SPIRES)) {
			List<ServerPlayer> there = there(level, domain);
			Storm storm = storm(server, domain.id());
			if (storm != null && storm.coming()) {
				Stage stage = storm.stage(now);
				if (stage == Stage.CALM) {
					passes(level, domain, storm);
					continue;
				}
				boolean broke = stage == Stage.RAGING && now - storm.breaks() < 20L;
				for (ServerPlayer player : there) {
					if (broke) {
						player.connection.send(new ClientboundSetTitlesAnimationPacket(10, 50, 30));
						player.connection.send(new ClientboundSetTitleTextPacket(Component.translatable("title.mistinn.dust_storm")));
						player.connection.send(new ClientboundSetSubtitleTextPacket(Component.translatable("title.mistinn.dust_storm.sub")));
					}
					show(player, stage);
					seen.add(player);
				}
				continue;
			}
			long next = storm == null ? 0L : storm.next();
			if (!AUTOMATED && !there.isEmpty() && now >= next && level.getRandom().nextInt(ODDS) == 0) {
				gather(level, domain, GATHER);
			}
		}
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			if (!seen.contains(player)) {
				show(player, Stage.CALM);
			}
		}
	}

	private static List<ServerPlayer> there(final ServerLevel level, final Domain domain) {
		List<ServerPlayer> there = new ArrayList<>();
		for (ServerPlayer player : level.players()) {
			if (!player.isSpectator() && domain.distance(player.getX(), player.getZ()) <= domain.radius()) {
				there.add(player);
			}
		}
		return there;
	}

	private static void show(final ServerPlayer player, final Stage stage) {
		if (sky(player) != stage) {
			if (stage == Stage.CALM) {
				player.removeAttached(SKY);
			} else {
				player.setAttached(SKY, stage.ordinal());
			}
		}
	}

	/** A storm rises over a stand of spires, to break in so many ticks: the wind gets up, and everyone near hears it. */
	public static void gather(final ServerLevel level, final Domain domain, final int ticks) {
		long now = level.getGameTime();
		long breaks = now + Math.max(1, ticks);
		long passes = breaks + SHORTEST + level.getRandom().nextInt(LONGEST - SHORTEST + 1);
		set(level.getServer(), new Storm(domain.id(), breaks, passes, passes + CALM));
		for (ServerPlayer player : level.players()) {
			if (domain.distance(player.getX(), player.getZ()) <= domain.radius() * 1.3) {
				player.sendSystemMessage(Component.translatable("message.mistinn.dust_storm.gathers").withStyle(ChatFormatting.GOLD));
				level.playSound(null, player.getX(), player.getY() + 6.0, player.getZ(), MistinnSounds.DUST_STORM_GUST, SoundSource.WEATHER, 1.2F, 0.8F);
			}
		}
	}

	/** For tests: the storm over a stand of spires passes now. */
	public static void stop(final ServerLevel level, final Domain domain) {
		Storm storm = storm(level.getServer(), domain.id());
		if (storm != null && storm.coming()) {
			long now = level.getGameTime();
			set(level.getServer(), new Storm(domain.id(), Math.min(storm.breaks(), now), now, now + CALM));
		}
	}

	private static void passes(final ServerLevel level, final Domain domain, final Storm storm) {
		set(level.getServer(), new Storm(domain.id(), 0L, 0L, storm.next()));
		for (ServerPlayer player : there(level, domain)) {
			player.sendSystemMessage(Component.translatable("message.mistinn.dust_storm.passes").withStyle(ChatFormatting.GRAY));
		}
	}
}
