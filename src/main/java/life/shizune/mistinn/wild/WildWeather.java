package life.shizune.mistinn.wild;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.domain.Domain;
import life.shizune.mistinn.domain.DomainService;
import life.shizune.mistinn.net.Synced;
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
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import org.jspecify.annotations.Nullable;

/**
 * One kind of weather that comes over one kind of wild: each stand of that wild has its own, rising only while a hunter
 * is there and not again for a while after it passes. It gathers (everyone near is told, and hears it), breaks, blows
 * for a while and passes; weather of the night alone rises only after dark and passes at the latest at dawn. What it
 * does while it blows is up to the creatures and the client, which ask {@link #raging} and {@link #sky}.
 */
public final class WildWeather {
	/** Under the automated tests no weather comes of itself, so that the other tests in the wilds see clearly. */
	private static final boolean AUTOMATED = System.getProperty("fabric.client.gametest") != null;

	/** Where the weather over a wild stands, as each hunter's client sees it. */
	public enum Stage {
		CALM, GATHERING, RAGING
	}

	/** One stand's weather: when it breaks and passes (both 0 when none is coming), and the soonest the next may rise. */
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

	/**
	 * What a kind of weather is: its name (for its saved data, its title and its messages), the wild it comes over, how
	 * long it gathers and blows at the least and the most, how long its wild stays calm after, the odds of its rising on
	 * any one second, whether it comes only by night, the colour of its warning and the sound everyone near hears.
	 */
	public record Spec(String name, Domain.Kind kind, int gather, int shortest, int longest, int calm, int odds, boolean night,
		ChatFormatting colour, SoundEvent sound) {
	}

	private final Spec spec;
	/** Which stands of its wild it comes over (all of them, unless told otherwise). */
	private final Predicate<Domain> over;
	private final AttachmentType<List<Storm>> storms;
	/** On each hunter under the weather (gathering or blowing): what their client should draw and play. */
	private final AttachmentType<Integer> sky;

	public WildWeather(final Spec spec, final String storms, final String sky) {
		this(spec, storms, sky, domain -> true);
	}

	public WildWeather(final Spec spec, final String storms, final String sky, final Predicate<Domain> over) {
		this.spec = spec;
		this.over = over;
		this.storms = AttachmentRegistry.<List<Storm>>builder()
			.persistent(Storm.CODEC.listOf())
			.buildAndRegister(Mistinn.id(storms));
		this.sky = Synced.of(AttachmentRegistry.<Integer>builder()
			.syncWith(ByteBufCodecs.VAR_INT, AttachmentSyncPredicate.targetOnly())
			.buildAndRegister(Mistinn.id(sky)), ByteBufCodecs.VAR_INT, Synced.Reach.SELF);
	}

	public Spec spec() {
		return this.spec;
	}

	public AttachmentType<Integer> skyType() {
		return this.sky;
	}

	/** Sets every kind of wild weather going: the dust storms over the spires and the nights of lights over the fens. */
	public static void register() {
		DustStorm.WEATHER.start();
		WispNight.WEATHER.start();
		life.shizune.mistinn.rift.Aftershock.start();
	}

	/** Sets this weather going (each kind is started once, from {@link #register}). */
	public void start() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 20 == 0) {
				this.tick(server);
			}
		});
	}

	public @Nullable Storm storm(final MinecraftServer server, final int domain) {
		for (Storm storm : server.overworld().getAttachedOrElse(this.storms, List.of())) {
			if (storm.domain() == domain) {
				return storm;
			}
		}
		return null;
	}

	private void set(final MinecraftServer server, final Storm changed) {
		List<Storm> all = new ArrayList<>(server.overworld().getAttachedOrElse(this.storms, List.of()));
		all.removeIf(storm -> storm.domain() == changed.domain());
		all.add(changed);
		server.overworld().setAttached(this.storms, List.copyOf(all));
	}

	/** What a hunter's client is told of the sky over them. */
	public Stage sky(final ServerPlayer player) {
		return Stage.values()[player.getAttachedOrElse(this.sky, 0)];
	}

	/** Whether it is blowing now over the wild that holds this spot. */
	public boolean raging(final ServerLevel level, final double x, final double z) {
		Domain domain = DomainService.at(level, x, z);
		if (domain == null || domain.kind() != this.spec.kind() || !this.over.test(domain)) {
			return false;
		}
		Storm storm = this.storm(level.getServer(), domain.id());
		return storm != null && storm.stage(level.getGameTime()) == Stage.RAGING;
	}

	/** The stand it is blowing over now that holds this spot, if any. */
	public @Nullable Domain ragingOver(final ServerLevel level, final double x, final double z) {
		return this.raging(level, x, z) ? DomainService.at(level, x, z) : null;
	}

	/** Whether it is gathering or blowing now over the wild that holds this spot. */
	public boolean coming(final ServerLevel level, final double x, final double z) {
		Domain domain = DomainService.at(level, x, z);
		if (domain == null || domain.kind() != this.spec.kind() || !this.over.test(domain)) {
			return false;
		}
		Storm storm = this.storm(level.getServer(), domain.id());
		return storm != null && storm.stage(level.getGameTime()) != Stage.CALM;
	}

	private void tick(final MinecraftServer server) {
		ServerLevel level = server.overworld();
		long now = level.getGameTime();
		boolean dark = !level.isBrightOutside();
		List<ServerPlayer> seen = new ArrayList<>();
		for (Domain domain : DomainService.of(server, this.spec.kind())) {
			if (!this.over.test(domain)) {
				continue;
			}
			List<ServerPlayer> there = there(level, domain);
			Storm storm = this.storm(server, domain.id());
			if (storm != null && storm.coming()) {
				Stage stage = storm.stage(now);
				if (stage == Stage.CALM || this.spec.night() && !dark) {
					this.passes(level, domain, storm);
					continue;
				}
				boolean broke = stage == Stage.RAGING && now - storm.breaks() < 20L;
				for (ServerPlayer player : there) {
					if (broke) {
						player.connection.send(new ClientboundSetTitlesAnimationPacket(10, 50, 30));
						player.connection.send(new ClientboundSetTitleTextPacket(Component.translatable("title.mistinn." + this.spec.name())));
						player.connection.send(new ClientboundSetSubtitleTextPacket(Component.translatable("title.mistinn." + this.spec.name() + ".sub")));
					}
					this.show(player, stage);
					seen.add(player);
				}
				continue;
			}
			long next = storm == null ? 0L : storm.next();
			if (!AUTOMATED && !there.isEmpty() && now >= next && (dark || !this.spec.night()) && level.getRandom().nextInt(this.spec.odds()) == 0) {
				this.gather(level, domain, this.spec.gather());
			}
		}
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			if (!seen.contains(player)) {
				this.show(player, Stage.CALM);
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

	private void show(final ServerPlayer player, final Stage stage) {
		if (this.sky(player) != stage) {
			if (stage == Stage.CALM) {
				player.removeAttached(this.sky);
			} else {
				player.setAttached(this.sky, stage.ordinal());
			}
		}
	}

	/** It rises over a stand of the wild, to break in so many ticks: everyone near is told, and hears it. */
	public void gather(final ServerLevel level, final Domain domain, final int ticks) {
		long now = level.getGameTime();
		long breaks = now + Math.max(1, ticks);
		long passes = breaks + this.spec.shortest() + level.getRandom().nextInt(this.spec.longest() - this.spec.shortest() + 1);
		this.set(level.getServer(), new Storm(domain.id(), breaks, passes, passes + this.spec.calm()));
		for (ServerPlayer player : level.players()) {
			if (domain.distance(player.getX(), player.getZ()) <= domain.radius() * 1.3) {
				player.sendSystemMessage(Component.translatable("message.mistinn." + this.spec.name() + ".gathers").withStyle(this.spec.colour()));
				level.playSound(null, player.getX(), player.getY() + 6.0, player.getZ(), this.spec.sound(), SoundSource.WEATHER, 1.2F, 0.8F);
			}
		}
	}

	/** For tests: it passes now over a stand of the wild. */
	public void stop(final ServerLevel level, final Domain domain) {
		Storm storm = this.storm(level.getServer(), domain.id());
		if (storm != null && storm.coming()) {
			long now = level.getGameTime();
			this.set(level.getServer(), new Storm(domain.id(), Math.min(storm.breaks(), now), now, now + this.spec.calm()));
		}
	}

	private void passes(final ServerLevel level, final Domain domain, final Storm storm) {
		this.set(level.getServer(), new Storm(domain.id(), 0L, 0L, storm.next()));
		for (ServerPlayer player : there(level, domain)) {
			player.sendSystemMessage(Component.translatable("message.mistinn." + this.spec.name() + ".passes").withStyle(ChatFormatting.GRAY));
		}
	}
}
