package life.shizune.mistinn.story;

import java.util.List;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.keeper.SunkenBell;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.registry.MistinnSounds;
import life.shizune.mistinn.world.BellTower;
import life.shizune.mistinn.world.Builder;
import life.shizune.mistinn.world.SaltCairn;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import static life.shizune.mistinn.story.StoryAnchor.card;
import static life.shizune.mistinn.story.StoryAnchor.concat;
import static life.shizune.mistinn.story.StoryGround.dryGround;
import static life.shizune.mistinn.story.StoryGround.findReef;
import static life.shizune.mistinn.story.StoryService.APART;
import static life.shizune.mistinn.story.StoryService.CAIRN_AT;
import static life.shizune.mistinn.story.StoryService.DROP_BELL_PITCH;
import static life.shizune.mistinn.story.StoryService.ROAD;
import static life.shizune.mistinn.story.StoryService.ROAD_LENGTH;
import static life.shizune.mistinn.story.StoryService.active;
import static life.shizune.mistinn.story.StoryService.advanceTeam;
import static life.shizune.mistinn.story.StoryService.complete;
import static life.shizune.mistinn.story.StorySaltWorks.ensureWorks;
import static life.shizune.mistinn.story.StoryService.get;
import static life.shizune.mistinn.story.StoryService.later;
import static life.shizune.mistinn.story.StoryService.places;
import static life.shizune.mistinn.story.StoryService.play;

/** Chapters 2 and 3 of the story: the salt road's cairns and the Sunken Bell. */
public final class StorySaltRoad {
	private StorySaltRoad() {
	}

	static @Nullable StoryRoad road(final MinecraftServer server) {
		return server.overworld().getAttached(ROAD);
	}

	/** Out under the night sky in the overworld, where a bell from the sea is heard. */
	static boolean nightOutside(final ServerPlayer player) {
		ServerLevel level = player.level();
		return level == level.getServer().overworld() && level.isDarkOutside() && level.canSeeSky(player.blockPosition().above());
	}

	/**
	 * The bell from the sea, three times, the station's own sound at every drop, heard from the
	 * way the road goes. Then the chapter opens on the road of salt.
	 */
	static void heardTheBell(final ServerPlayer player, final StoryRoad road) {
		Vec3 toward = Vec3.atCenterOf(road.bellStation()).subtract(player.position()).multiply(1.0, 0.0, 1.0);
		Vec3 from = player.position().add(toward.lengthSqr() < 1.0 ? new Vec3(40.0, 0.0, 0.0) : toward.normalize().scale(40.0)).add(0.0, 12.0, 0.0);
		for (int toll = 0; toll < 3; toll++) {
			later(toll * 34, () -> player.level().playSound(null, from.x, from.y, from.z, SoundEvents.BELL_BLOCK, SoundSource.AMBIENT, 4.0F, DROP_BELL_PITCH));
		}
		play(player, advanceTeam(player, StoryStep.CAIRN_1), StoryScript.NIGHT_TOLL, -1, StoryScript.SALT_ROAD.id());
	}

	/** A cairn of the road: the tag under its stone, what the hunter before wrote, and the next. */
	static void foundCairn(final ServerPlayer player, final int cairn) {
		int number = StoryScript.TAG_NUMBERS.get(cairn);
		String sequence = StoryScript.TAGS.get(cairn);
		ItemStack tag = new ItemStack(MistinnItems.HUNTER_TAG);
		tag.set(DataComponents.ITEM_NAME, Component.translatable("item.mistinn.hunter_tag.numbered", number));
		java.util.List<Component> lore = new java.util.ArrayList<>();
		for (StoryScript.Line line : StoryScript.sequence(sequence)) {
			lore.add(Component.translatable(line.key()).withStyle(s -> s.withColor(0x9A968E).withItalic(true)));
		}
		tag.set(DataComponents.LORE, new ItemLore(lore));
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.CHAIN_BREAK, SoundSource.PLAYERS, 0.6F, 1.3F);
		boolean last = cairn + 1 >= StoryStep.CAIRNS.size();
		List<ServerPlayer> team = advanceTeam(player, last ? StoryStep.BELL_STATION : StoryStep.CAIRNS.get(cairn + 1));
		// every hunter of the team keeps a copy of the tag and what it says
		for (ServerPlayer hunter : concat(player, team)) {
			ItemStack copy = tag.copy();
			if (!hunter.getInventory().add(copy)) {
				hunter.drop(copy, false, net.minecraft.util.Prediction.SERVER_ONLY);
			}
		}
		// the last cairn stands by the sea: the road ends there, and so does chapter 2
		play(player, team, sequence, -1, last ? StoryScript.ROAD_END.id() : "");
	}

	/** The Sunken Bell fell: everyone near it who was after it hears its last words, then is told to ring the bell. */
	static void bellDown(final SunkenBell bell) {
		if (!(bell.level() instanceof ServerLevel level) || !active(level.getServer())) {
			return;
		}
		StoryRoad road = road(level.getServer());
		if (level == level.getServer().overworld() && road != null && bell.distanceToSqr(Vec3.atCenterOf(road.belfry())) <= 48.0 * 48.0) {
			complete(level.getServer(), StoryStep.SUNKEN_BELL);
		}
		for (ServerPlayer player : level.players()) {
			StoryProgress progress = get(player);
			if (progress == null || player.distanceToSqr(bell) > 64.0 * 64.0) {
				continue;
			}
			int step = progress.step().ordinal();
			if (step >= StoryStep.BELL_STATION.ordinal() && step <= StoryStep.SUNKEN_BELL.ordinal()) {
				play(player, advanceTeam(player, StoryStep.RING), StoryScript.SUNKEN_BELL_END, bell.getId(), "");
			}
		}
	}

	/** Whether {@code pos} is part of the great bell hanging over the story's belfry floor. */
	public static boolean greatBell(final StoryRoad road, final BlockPos pos) {
		int dx = pos.getX() - road.belfry().getX();
		int dy = pos.getY() - road.belfry().getY();
		int dz = pos.getZ() - road.belfry().getZ();
		return Math.abs(dx) <= 3 && Math.abs(dz) <= 3 && dy >= BellTower.BELL_LIP - BellTower.DECK - 2 && dy <= BellTower.BELL_LIP - BellTower.DECK + 3;
	}

	/**
	 * The hunter rings the great bell. It answers from beyond the fog: the station's bell, three
	 * times, as at a drop. Returns whether the story took the click.
	 */
	public static boolean ring(final ServerPlayer player, final BlockPos pos) {
		MinecraftServer server = player.level().getServer();
		StoryProgress progress = get(player);
		StoryRoad road = server == null ? null : road(server);
		if (!active(server) || progress == null || progress.step() != StoryStep.RING || road == null || !greatBell(road, pos)
			|| player.level() != server.overworld()) {
			return false;
		}
		ServerLevel level = player.level();
		Vec3 bell = Vec3.atCenterOf(pos);
		level.playSound(null, bell.x, bell.y, bell.z, MistinnSounds.SUNKEN_BELL_RING, SoundSource.BLOCKS, 4.0F, 0.8F);
		complete(server, StoryStep.RING);
		// the answer: a pod, already on its way down inland
		ensureWorks(server);
		List<ServerPlayer> team = advanceTeam(player, StoryStep.POD);
		// no one ordered it: the hunter says, to themself, why they rang
		play(player, team, StoryScript.RANG, -1, "");
		// long after, far out over the fog and high up, three tolls
		Vec3 away = bell.subtract(Vec3.atCenterOf(road.bellStation())).multiply(1.0, 0.0, 1.0);
		Vec3 far = player.position().add(away.lengthSqr() < 1.0 ? new Vec3(0.0, 0.0, 48.0) : away.normalize().scale(48.0)).add(0.0, 30.0, 0.0);
		for (int toll = 0; toll < 3; toll++) {
			later(90 + toll * 34, () -> level.playSound(null, far.x, far.y, far.z, SoundEvents.BELL_BLOCK, SoundSource.AMBIENT, 3.0F, DROP_BELL_PITCH));
		}
		later(90 + 3 * 34 + 30, () -> card(player, team, StoryScript.ANSWER.id()));
		return true;
	}

	/**
	 * The salt road, laid out the first time the story reaches chapter 2: a fog-bell station on a
	 * reef along the coast, out the other way from the lighthouse, and three salt cairns on the
	 * way to it from the drop station. Returns null outside a story world.
	 */
	public static @Nullable StoryRoad ensureRoad(final MinecraftServer server) {
		ServerLevel level = server.overworld();
		StoryRoad built = level.getAttached(ROAD);
		StoryPlaces places = places(server);
		if (built != null || places == null || !active(server)) {
			return built;
		}
		StoryScout.Way way = StoryScout.road(level, places);
		RandomSource random = RandomSource.create(level.getSeed() ^ 0x526F6164L);
		BlockPos tower = way.end();
		BlockPos belfry = BellTower.build(new Builder(level, tower, random));
		for (BlockPos floor : way.stops()) {
			SaltCairn.saltCairn(new Builder(level, floor, random));
		}
		StoryRoad road = new StoryRoad(way.stops(), tower, belfry);
		level.setAttached(ROAD, road);
		Mistinn.LOGGER.info("Story road: cairns {}, fog-bell station {}", way.stops(), tower);
		return road;
	}

	/** Where the road is to go: looked for, and nothing built yet. */
	static StoryScout.Way way(final ServerLevel level, final StoryPlaces places) {
		BlockPos from = places.station();
		double ax = from.getX() - places.lighthouse().getX();
		double az = from.getZ() - places.lighthouse().getZ();
		double length = Math.sqrt(ax * ax + az * az);
		double angle = length < 1.0 ? 0.0 : Math.atan2(az, ax);
		BlockPos tower = null;
		for (int attempt = 0; attempt < 6 && tower == null; attempt++) {
			// straight away from the lighthouse first, then turning a little each way, then further out
			double turn = (attempt % 3 == 0 ? 0.0 : attempt % 3 == 1 ? 1.0 : -1.0) * Math.PI / 4.0;
			int reach = ROAD_LENGTH + attempt / 3 * 200;
			BlockPos aim = from.offset((int) Math.round(Math.cos(angle + turn) * reach), 0, (int) Math.round(Math.sin(angle + turn) * reach));
			BlockPos found = findReef(level, aim);
			if (found.distSqr(places.lighthouse()) > (double) APART * APART) {
				tower = found;
			}
		}
		if (tower == null) {
			tower = findReef(level, from.offset((int) Math.round(Math.cos(angle) * ROAD_LENGTH), 0, (int) Math.round(Math.sin(angle) * ROAD_LENGTH)));
		}
		java.util.List<BlockPos> cairns = new java.util.ArrayList<>();
		for (double share : CAIRN_AT) {
			int x = (int) Math.round(from.getX() + (tower.getX() - from.getX()) * share);
			int z = (int) Math.round(from.getZ() + (tower.getZ() - from.getZ()) * share);
			cairns.add(dryGround(level, x, z, from));
		}
		return new StoryScout.Way(cairns, tower);
	}
}
