package life.shizune.mistinn.path;

import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.achievement.Achievement;
import life.shizune.mistinn.achievement.AchievementService;
import life.shizune.mistinn.domain.Domain;
import life.shizune.mistinn.domain.DomainService;
import life.shizune.mistinn.terra.Settlements;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.GameType;
import org.jspecify.annotations.Nullable;
import static life.shizune.mistinn.path.PathService.EndPayload;
import static life.shizune.mistinn.path.PathService.KIN;
import static life.shizune.mistinn.path.PathService.Line;
import static life.shizune.mistinn.path.PathService.NOTICE_AFRAID;
import static life.shizune.mistinn.path.PathService.NOTICE_GRIP;
import static life.shizune.mistinn.path.PathService.NOTICE_KNEW;
import static life.shizune.mistinn.path.PathService.PEOPLE;
import static life.shizune.mistinn.path.PathService.REMEMBERING;
import static life.shizune.mistinn.path.PathService.SAW_END;
import static life.shizune.mistinn.path.PathService.Step;
import static life.shizune.mistinn.path.PathService.UNEASY;
import static life.shizune.mistinn.path.PathService.UNEASY_LINES;
import static life.shizune.mistinn.path.PathService.active;
import static life.shizune.mistinn.path.PathService.kit;
import static life.shizune.mistinn.path.PathService.line;
import static life.shizune.mistinn.path.PathService.place;
import static life.shizune.mistinn.path.PathService.set;

/** What the path tells the hunter who walks it: kin and what they noticed, each chapter's card, the fallen and the sea, and the roll of walkers. */
public final class PathChronicle {
	private PathChronicle() {
	}

	/**
	 * What one of the settlement's people says to a hunter walking the way: they are kin, and the
	 * way is the settlement's. Nothing when the world is not walking it.
	 */
	public static @Nullable Component kin(final ServerPlayer player, final net.minecraft.util.RandomSource random) {
		Line line = active(player.level().getServer()) ? line(player.level().getServer()) : null;
		if (line == null || line.stage() == Step.CUT) {
			return null;
		}
		if (line.stage() == Step.ENDED) {
			// after the sea, now and then, word of the elder, whose grandfather walked into the fog and never came back
			return random.nextInt(2) == 0 ? Component.translatable("path.mistinn.kin.ended.elder")
				: Component.translatable("path.mistinn.kin.ended", name(line.walker()));
		}
		// with others gone, the settlement begins to notice something about whoever walks the way now
		List<Component> noticed = noticed(player, line, random);
		if (!noticed.isEmpty() && random.nextInt(3) == 0) {
			return noticed.get(random.nextInt(noticed.size()));
		}
		int said = random.nextInt(KIN);
		if (line.fallen().isEmpty() && REMEMBERING.contains(said)) {
			// no one has fallen yet to remember
			said = 0;
		}
		Component last = line.fallen().isEmpty() ? Component.empty() : name(line.fallen().getLast());
		return Component.translatable("path.mistinn.kin." + said, name(line.walker()), last);
	}

	/**
	 * What the settlement has noticed about whoever walks the way now. The one walking it is new, but what they know is
	 * not: the bestiary and the skills go on from walker to walker, and the settlement sees it in them. It does not know
	 * why. It takes it for the fallen one's courage, or their teaching.
	 */
	public static List<Component> noticed(final ServerPlayer player, final Line line, final net.minecraft.util.RandomSource random) {
		int fallen = line.fallen().size();
		List<Component> said = new ArrayList<>();
		if (fallen == 0) {
			return said;
		}
		Component walker = name(line.walker());
		Component last = name(line.fallen().getLast());
		if (fallen >= NOTICE_GRIP) {
			said.add(Component.translatable("path.mistinn.kin.notice.grip", walker, last));
		}
		if (fallen >= NOTICE_KNEW) {
			life.shizune.mistinn.bestiary.Bestiary.Record record = life.shizune.mistinn.bestiary.BestiaryService.get(player);
			List<life.shizune.mistinn.bestiary.Bestiary.Entry> known = new ArrayList<>();
			for (life.shizune.mistinn.bestiary.Bestiary.Entry entry : life.shizune.mistinn.bestiary.Bestiary.ENTRIES) {
				if (life.shizune.mistinn.bestiary.Bestiary.knows(record, entry, life.shizune.mistinn.bestiary.Bestiary.Detail.TELL)) {
					known.add(entry);
				}
			}
			if (!known.isEmpty()) {
				said.add(Component.translatable("path.mistinn.kin.notice.knew", walker, last, known.get(random.nextInt(known.size())).type().getDescription()));
			}
			if (life.shizune.mistinn.skill.SkillService.get(player).has(life.shizune.mistinn.skill.SkillTree.ROOT)) {
				said.add(Component.translatable("path.mistinn.kin.notice.slide", walker, last));
			}
		}
		if (fallen >= UNEASY) {
			for (int i = 0; i < UNEASY_LINES; i++) {
				said.add(Component.translatable("path.mistinn.kin.uneasy." + i, walker, last));
			}
		}
		if (fallen >= NOTICE_AFRAID) {
			said.add(Component.translatable("path.mistinn.kin.notice.afraid", walker, last));
		}
		return said;
	}

	/** The name of the one walking the way now, or of one who did. */
	public static Component name(final int walker) {
		return Component.translatable("path.mistinn.name." + Math.floorMod(walker, PEOPLE));
	}

	/** A chapter opens: its title, and a few lines of what it is. */
	static void chapter(final ServerPlayer player, final Step step, final Line line, final @Nullable String card) {
		if (card != null) {
			// a story card in place of the title: it covers the screen, and the panel shows the chapter after
			ServerPlayNetworking.send(player, new life.shizune.mistinn.story.StoryService.CardPayload(card));
		} else {
			player.connection.send(new ClientboundSetTitlesAnimationPacket(15, 70, 30));
			player.connection.send(new ClientboundSetTitleTextPacket(Component.translatable("path.mistinn.title." + step.chapter)));
			player.connection.send(new ClientboundSetSubtitleTextPacket(Component.translatable(step.key())));
		}
		for (int i = 0; i < 2; i++) {
			player.sendSystemMessage(Component.translatable("path.mistinn.tell." + step.id + "." + i, name(line.walker())).withStyle(ChatFormatting.GRAY,
				ChatFormatting.ITALIC));
		}
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.0F, 0.8F);
	}

	/** The one walking the way has fallen: the next of the settlement takes it up, or, the twelve gone, it is cut. */
	static void fallen(final ServerPlayer player) {
		MinecraftServer server = player.level().getServer();
		Line line = line(server);
		if (line == null || line.over()) {
			Settlements.Settlement home = line == null || line.stage() != Step.ENDED ? null : Settlements.of(server, line.domain());
			if (home != null) {
				place(player, home);
			}
			return;
		}
		List<Integer> fallen = new ArrayList<>(line.fallen());
		fallen.add(line.walker());
		// the way, laid in stone at the homestead: one more memorial on it
		Settlements.Settlement homestead = Settlements.of(server, line.domain());
		Domain highland = DomainService.get(server, line.domain());
		if (homestead != null && highland != null) {
			PathMemorials.raise(server.overworld(), homestead, highland, fallen.size() - 1, line.walker());
		}
		Component lost = name(line.walker());
		// every hunter's own ledger keeps the name: the same tiller falls again in another world
		life.shizune.mistinn.ledger.LedgerService.tellAll(server, "path.fallen." + line.walker(), true);
		if (fallen.size() >= PEOPLE) {
			life.shizune.mistinn.ledger.LedgerService.tellAll(server, "path.cut", true);
			Line cut = line.lost(fallen, line.walker(), Step.CUT);
			set(server, cut);
			// one who sent the salt up in their other worlds is not let stop: the twelve are stitched into a thirteenth
			if (Thirteenth.due(server)) {
				for (ServerPlayer each : server.getPlayerList().getPlayers()) {
					AchievementService.grant(each, Achievement.TWELVE_SLAIN);
				}
				Settlements.Settlement hearth = Settlements.of(server, line.domain());
				Thirteenth.begin(server, hearth != null ? hearth.hub().above() : player.blockPosition());
				return;
			}
			for (ServerPlayer each : server.getPlayerList().getPlayers()) {
				each.setGameMode(GameType.SPECTATOR);
				each.connection.send(new ClientboundSetTitlesAnimationPacket(20, 100, 40));
				each.connection.send(new ClientboundSetTitleTextPacket(Component.translatable("path.mistinn.cut")));
				each.connection.send(new ClientboundSetSubtitleTextPacket(Component.translatable("path.mistinn.cut.sub", lost)));
				each.sendSystemMessage(roll(cut).withStyle(ChatFormatting.GRAY));
				each.setAttached(SAW_END, true);
				AchievementService.grant(each, Achievement.TWELVE_SLAIN);
				ServerPlayNetworking.send(each, new EndPayload(false, cut.fallen(), cut.walker()));
			}
			return;
		}
		Line next = line.lost(fallen, line.walker() + 1, line.stage());
		set(server, next);
		Settlements.Settlement home = Settlements.of(server, line.domain());
		if (home != null) {
			place(player, home);
		}
		kit(player);
		for (ServerPlayer each : server.getPlayerList().getPlayers()) {
			each.connection.send(new ClientboundSetTitlesAnimationPacket(15, 70, 30));
			each.connection.send(new ClientboundSetTitleTextPacket(Component.translatable("path.mistinn.fell", lost)));
			each.connection.send(new ClientboundSetSubtitleTextPacket(Component.translatable("path.mistinn.takes_up", name(next.walker()))));
			each.sendSystemMessage(Component.translatable("path.mistinn.fell.line", lost, name(next.walker()), fallen.size(), PEOPLE).withStyle(ChatFormatting.GRAY));
		}
	}

	/** The sea, at last: the way's end, and the names of those it was walked over. */
	static void seaReached(final ServerPlayer player, final Line line) {
		player.connection.send(new ClientboundSetTitlesAnimationPacket(30, 120, 50));
		player.connection.send(new ClientboundSetTitleTextPacket(Component.translatable("path.mistinn.sea")));
		player.connection.send(new ClientboundSetSubtitleTextPacket(Component.translatable("path.mistinn.sea.sub", line.fallen().size())));
		player.sendSystemMessage(Component.translatable("path.mistinn.sea.line", name(line.walker())).withStyle(ChatFormatting.AQUA));
		if (!line.fallen().isEmpty()) {
			player.sendSystemMessage(roll(line).withStyle(ChatFormatting.GRAY));
		}
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.0F, 0.7F);
		if (!player.isSpectator()) {
			AchievementService.grant(player, Achievement.SEA_SEEN);
			Achievement honour = seaHonour(line);
			if (AchievementService.grant(player, honour) && honour == Achievement.THE_LAND) {
				// how many became the land the way was walked on
				player.sendSystemMessage(land(line.fallen().size()).copy().withStyle(ChatFormatting.GOLD));
			}
		}
		player.setAttached(SAW_END, true);
		life.shizune.mistinn.ledger.LedgerService.tell(player, "path.sea", true);
		if (line.fallen().isEmpty()) {
			life.shizune.mistinn.ledger.LedgerService.tell(player, "path.sea.whole", true);
		}
		ServerPlayNetworking.send(player, new EndPayload(true, line.fallen(), line.walker()));
	}

	/** What reaching the sea is remembered as: with no one fallen, 息壤 (the earth that grows of itself); else 大地, the fallen become the land. */
	public static Achievement seaHonour(final Line line) {
		return line.fallen().isEmpty() ? Achievement.XIRANG : Achievement.THE_LAND;
	}

	/** 大地, in words that weigh how many it took: one, a few, half the settlement, nearly all of it. */
	public static Component land(final int fallen) {
		String weight = fallen <= 1 ? "one" : fallen <= 4 ? "few" : fallen <= 8 ? "half" : "most";
		return Component.translatable("achievement.mistinn.the_land.desc." + weight, fallen);
	}

	/** The names of those who fell on the way, in the order they fell. */
	private static MutableComponent roll(final Line line) {
		MutableComponent roll = Component.translatable("path.mistinn.roll");
		for (int i = 0; i < line.fallen().size(); i++) {
			roll.append(i == 0 ? Component.literal(" ") : Component.translatable("list.mistinn.comma")).append(name(line.fallen().get(i)));
		}
		return roll;
	}
}
