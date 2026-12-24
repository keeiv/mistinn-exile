package life.shizune.mistinn.dev;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import life.shizune.mistinn.board.Board;
import life.shizune.mistinn.board.BoardService;
import life.shizune.mistinn.bounty.BountyService;
import life.shizune.mistinn.domain.Domain;
import life.shizune.mistinn.domain.DomainService;
import life.shizune.mistinn.expedition.Expedition;
import life.shizune.mistinn.faction.Bands;
import life.shizune.mistinn.faction.Camps;
import life.shizune.mistinn.faction.Faction;
import life.shizune.mistinn.hunt.Frenzy;
import life.shizune.mistinn.hunt.GreatBeast;
import life.shizune.mistinn.hunt.HuntSpawns;
import life.shizune.mistinn.naval.NavalService;
import life.shizune.mistinn.naval.RaidService;
import life.shizune.mistinn.rift.RiftService;
import life.shizune.mistinn.story.StoryScript;
import life.shizune.mistinn.story.StoryService;
import life.shizune.mistinn.supply.SupplyService;
import life.shizune.mistinn.terra.Elders;
import life.shizune.mistinn.terra.Settlements;
import life.shizune.mistinn.terra.Siege;
import life.shizune.mistinn.terra.Squall;
import life.shizune.mistinn.terra.TerraService;
import life.shizune.mistinn.tide.CorpseRoad;
import life.shizune.mistinn.tide.TideService;
import life.shizune.mistinn.wild.WildService;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/** What happens in the world, called up at once instead of waited for; and the story's calls and cards, to be read again. */
final class DevEvents {
	private static final long NIGHT = 18000L;
	/** How wide a land laid by hand is: wide enough to walk about in, near enough to be whole soon. */
	private static final int WIDTH = 64;
	/** How far from the shore a ship is met. */
	private static final int OUT = 190;

	private DevEvents() {
	}

	static void fill() {
		DevCatalog.page(DevCatalog.EVENTS, DevEvents::events);
		DevCatalog.page(DevCatalog.STORY, DevEvents::story);
	}

	/** A tool for the overworld only: used elsewhere, it brings the developer back to the proving ground first. */
	private static DevCatalog.Action above(final DevCatalog.Action action) {
		return (player, count) -> {
			if (player.level().dimension() != Level.OVERWORLD) {
				DevPlaces.go(player, player.level().getServer().overworld(), 0, DevGround.FLOOR + 1, 30, 0.0F);
			}
			DevPlaces.ready(player);
			return action.run(player, count);
		};
	}

	/** What a refusal is called in the words the players themselves are told it in. */
	private static String name(final Enum<?> result) {
		return result.name().toLowerCase(Locale.ROOT);
	}

	private static void events(final MinecraftServer server, final DevCatalog.Page page) {
		page.add("tide", above((player, count) -> {
			DevWorld.time(server, NIGHT);
			TideService.raise(player.level());
			return null;
		}));
		page.add("tide_wave", above((player, count) -> {
			TideService.waves(player.level());
			return null;
		}));
		page.add("tide_end", above((player, count) -> {
			TideService.lower(player.level());
			return null;
		}));
		page.add("corpse_road", above((player, count) -> {
			DevWorld.time(server, NIGHT);
			return CorpseRoad.summon(player.level(), player) ? null : DevCatalog.failed("no_room");
		}));
		page.add("rift", above((player, count) -> {
			RiftService.tearAt(player.level(), DevContent.spot(player));
			return null;
		}));
		page.add("rift_seal", above((player, count) -> {
			Domain rift = nearest(player, Domain.Kind.RIFT);
			if (rift == null || !rift.open()) {
				return DevCatalog.failed("no_rift");
			}
			RiftService.seal(player.level(), rift);
			return null;
		}));
		page.add("bounty", above((player, count) -> {
			BountyService.post(player.level(), DevContent.spot(player));
			return null;
		}));
		page.add("landing", above(DevEvents::landing));
		page.add("ship", above(DevEvents::ship));
		for (Domain.Kind kind : Domain.Kind.values()) {
			if (kind != Domain.Kind.RIFT) {
				String name = kind.name().toLowerCase(Locale.ROOT);
				page.add("land_" + name, above((player, count) -> {
					BlockPos centre = ahead(player);
					if (kind == Domain.Kind.TERRA) {
						TerraService.settleAt(player.level(), centre, WIDTH);
					} else {
						WildService.settleAt(player.level(), kind, centre, WIDTH);
					}
					return DevCatalog.said("land", DevCatalog.words("land_" + name), centre.getX(), centre.getZ());
				}));
			}
		}
		page.add("homestead", above(DevEvents::homestead));
		page.add("siege", above((player, count) -> {
			Settlements.Settlement home = Settlements.homesteads(server).stream().min(Comparator.comparingDouble(h -> h.hub().distToCenterSqr(player.position()))).orElse(null);
			if (home == null) {
				return DevCatalog.failed("no_home");
			}
			Siege.begin(player.level(), home, 60);
			return null;
		}));
		page.add("squall", above((player, count) -> {
			Domain terra = nearest(player, Domain.Kind.TERRA);
			if (terra == null) {
				return DevCatalog.failed("no_terra");
			}
			Squall.gather(player.level(), terra, 2400);
			return null;
		}));
		page.add("elder", above((player, count) -> {
			Domain terra = nearest(player, Domain.Kind.TERRA);
			return terra == null || Elders.spawn(player.level(), terra) == null ? DevCatalog.failed("no_terra") : null;
		}));
		page.add("frenzy", (player, count) -> {
			GreatBeast beast = player.level().getEntitiesOfClass(GreatBeast.class, player.getBoundingBox().inflate(96.0), one -> one.isAlive() && Frenzy.of(one) == 0)
				.stream().min(Comparator.comparingDouble(player::distanceToSqr)).orElse(null);
			if (beast == null) {
				return DevCatalog.failed("no_beast");
			}
			Frenzy.drive(beast, count);
			return null;
		});
		for (HuntSpawns.Rule rule : HuntSpawns.rules()) {
			page.add("hunt_" + DevContent.id(rule.type()).getPath(), Component.translatable("dev.mistinn.hunt", rule.type().getDescription()),
				above((player, count) -> HuntSpawns.bring(player.level(), player, rule) == null ? DevCatalog.failed("no_room") : null));
		}
		for (Faction faction : Faction.values()) {
			page.add("band_" + faction.id, Component.translatable("dev.mistinn.band", faction.title()), above((player, count) -> {
				BlockPos at = DevContent.spot(player);
				return Bands.raise(player.level(), faction, at, at, Math.max(4, count)).isEmpty() ? DevCatalog.failed("no_room") : null;
			}));
		}
		for (Faction faction : Faction.values()) {
			page.add("camp_" + faction.id, Component.translatable("dev.mistinn.camp", faction.title()), above((player, count) -> {
				Camps.pitch(player.level(), DevContent.spot(player), faction);
				return null;
			}));
		}
		for (SupplyService.Offer offer : SupplyService.OFFERS) {
			page.add("supply_" + offer.id(), Component.translatable("dev.mistinn.supply", offer.stack().getHoverName(), offer.count()), above((player, count) -> {
				if (life.shizune.mistinn.salt.SaltService.get(player) < offer.price()) {
					life.shizune.mistinn.salt.SaltService.add(player, offer.price());
				}
				SupplyService.Result result = SupplyService.order(player, offer.id());
				return result == SupplyService.Result.ORDERED ? null
					: DevCatalog.failed("refused", Component.translatable("gui.mistinn.guide.supply.result." + name(result)));
			}));
		}
		for (ResourceKey<Level> ground : server.levelKeys().stream().sorted(Comparator.comparing(ResourceKey::identifier)).toList()) {
			if (Expedition.layout(ground) != null) {
				page.add("expedition_" + ground.identifier().getPath(), Component.translatable("dev.mistinn.expedition", Expedition.name(ground)), above((player, count) -> {
					Expedition.Result result = Expedition.muster(player, ground);
					if (result == Expedition.Result.NOT_HOME && homestead(player, 1) == null) {
						// they set out from a homestead: one is lit for them if they are not at one
						result = Expedition.muster(player, ground);
					}
					return result == Expedition.Result.MUSTERING ? null
						: DevCatalog.failed("refused", Component.translatable("message.mistinn.expedition.refused." + name(result)));
				}));
			}
		}
		for (Board.Mode mode : Board.Mode.values()) {
			page.add("board_" + mode.name().toLowerCase(Locale.ROOT), above((player, count) -> {
				life.shizune.mistinn.board.BoardResult result = BoardService.open(player, mode);
				return DevCatalog.said("board", Component.translatable("message.mistinn.board.refused." + name(result)));
			}));
		}
	}

	private static @Nullable Domain nearest(final ServerPlayer player, final Domain.Kind kind) {
		return DomainService.of(player.level().getServer(), kind).stream()
			.min(Comparator.comparingDouble(domain -> domain.distance(player.getX(), player.getZ()))).orElse(null);
	}

	/** Far enough ahead that a land laid there does not swallow whoever laid it, and clear of the galleries. */
	private static BlockPos ahead(final ServerPlayer player) {
		double angle = Math.toRadians(player.getYRot());
		int x = (int) (player.getX() - Math.sin(angle) * (WIDTH + 16));
		int z = (int) (player.getZ() + Math.cos(angle) * (WIDTH + 16));
		int clear = DevGround.PAVED_X + WIDTH + 24;
		if (Math.abs(x) < clear && z > DevGround.HILLS - WIDTH && z < DevGround.SHORE + WIDTH) {
			x = x < 0 ? -clear : clear;
		}
		return new BlockPos(x, DevGround.top(x, z), z);
	}

	/** Pirates come ashore: from the beach, where they need one to land on. */
	private static @Nullable Component landing(final ServerPlayer player, final int count) {
		ServerLevel level = player.level();
		if (RaidService.land(level, player) >= 0) {
			return null;
		}
		DevPlaces.go(player, level, player.getBlockX(), DevGround.FLOOR + 1, DevGround.SHORE - 2, 0.0F);
		for (int x = -4; x <= 4; x++) {
			for (int z = -2; z <= 6; z++) {
				level.getChunk((player.getBlockX() >> 4) + x, (player.getBlockZ() >> 4) + z);
			}
		}
		return RaidService.land(level, player) >= 0 ? null : DevCatalog.failed("no_room");
	}

	/** A pirate ship comes: for someone in a boat, out where there is water under it. */
	private static @Nullable Component ship(final ServerPlayer player, final int count) {
		ServerLevel level = player.level();
		int z = DevGround.SHORE + OUT;
		DevPlaces.go(player, level, player.getBlockX(), DevGround.SEA_LEVEL, z, 0.0F);
		for (int cx = -10; cx <= 10; cx++) {
			for (int cz = -6; cz <= 10; cz++) {
				level.getChunk((player.getBlockX() >> 4) + cx, (z >> 4) + cz);
			}
		}
		net.minecraft.world.entity.Entity boat = EntityTypes.OAK_BOAT.spawn(level, player.blockPosition(), EntitySpawnReason.COMMAND);
		if (boat != null) {
			player.startRiding(boat);
		}
		return NavalService.encounter(level, player) != null ? null : DevCatalog.failed("no_room");
	}

	/** A Terra highland with its homestead raised and its hub lit, and the developer standing at it. */
	private static @Nullable Component homestead(final ServerPlayer player, final int count) {
		ServerLevel level = player.level();
		BlockPos centre = ahead(player);
		Domain terra = TerraService.settleAt(level, centre, WIDTH);
		// the ground must be there, and in the highland's shape, before anything is built on it
		ChunkPos.rangeClosed(ChunkPos.containing(Settlements.site(terra)), Settlements.CLEAR / 16 + 1)
			.forEach(chunk -> DomainService.workNow(level, level.getChunk(chunk.x(), chunk.z())));
		Settlements.Settlement home = Settlements.buildNow(level, terra);
		if (home == null) {
			return DevCatalog.failed("no_room");
		}
		Settlements.light(level, home.hub(), player);
		player.teleportTo(level, home.hub().getX() + 2.5, home.hub().getY() + 1.0, home.hub().getZ() + 2.5, Set.of(), player.getYRot(), 0.0F, true);
		return null;
	}

	// ── The story ─────────────────────────────────────────────────

	private static void story(final MinecraftServer server, final DevCatalog.Page page) {
		for (String sequence : StoryScript.everySequence()) {
			List<StoryScript.Line> lines = StoryScript.sequence(sequence);
			Component first = lines.isEmpty() ? Component.empty() : Component.translatable(lines.getFirst().key());
			page.add(life.shizune.mistinn.Mistinn.id("lines_" + sequence), Component.translatable("dev.mistinn.lines", sequence), first, "", (player, count) -> {
				ServerPlayNetworking.send(player, new StoryService.LinesPayload(sequence, -1, ""));
				return null;
			});
		}
		for (String card : StoryScript.everyCard()) {
			page.add(life.shizune.mistinn.Mistinn.id("card_" + card), Component.translatable("dev.mistinn.card", card),
				Component.translatable(StoryScript.card(card).line(1)), "", (player, count) -> {
					ServerPlayNetworking.send(player, new StoryService.CardPayload(card));
					return null;
				});
		}
	}
}
