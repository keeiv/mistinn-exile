package life.shizune.mistinn.story;

import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.achievement.AchievementService;
import life.shizune.mistinn.ledger.LedgerService;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.world.Builder;
import life.shizune.mistinn.world.MistInn;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import static life.shizune.mistinn.story.StoryCards.cardWhenCalm;
import static life.shizune.mistinn.story.StoryGround.findInnGround;
import static life.shizune.mistinn.story.StorySaltRoad.road;
import static life.shizune.mistinn.story.StorySaltWorks.works;
import static life.shizune.mistinn.story.StoryService.CardPayload;
import static life.shizune.mistinn.story.StoryService.DROP_BELL_PITCH;
import static life.shizune.mistinn.story.StoryService.ENDING;
import static life.shizune.mistinn.story.StoryService.INN;
import static life.shizune.mistinn.story.StoryService.INN_AT;
import static life.shizune.mistinn.story.StoryService.active;
import static life.shizune.mistinn.story.StoryService.advanceTeam;
import static life.shizune.mistinn.story.StoryService.get;
import static life.shizune.mistinn.story.StoryService.later;
import static life.shizune.mistinn.story.StoryService.nearby;
import static life.shizune.mistinn.story.StoryService.play;

/** Chapter 5 of the story: Rust Anchor's call, the choice at the inn's fire or the anchor, and how the world's story ends. */
public final class StoryAnchor {
	/** Ticks the station's call is listened to before the salt can go up: what cannot be taken back is not done by a key held down. */
	private static final int LISTENED = 100;
	private static long calledAt = Long.MIN_VALUE / 2;

	/** Whether the station's call has only just come through. */
	static boolean calling(final net.minecraft.world.level.Level level) {
		long since = level.getGameTime() - calledAt;
		return since >= 0L && since < LISTENED;
	}

	private StoryAnchor() {
	}

	/** Shows a card to the one who did it, and to the teammates moved with them (later, for one who is fighting far off). */
	static void card(final ServerPlayer actor, final List<ServerPlayer> team, final String card) {
		if (!actor.hasDisconnected()) {
			ServerPlayNetworking.send(actor, new CardPayload(card));
		}
		for (ServerPlayer mate : team) {
			if (mate.hasDisconnected()) {
				continue;
			}
			if (nearby(mate, actor)) {
				ServerPlayNetworking.send(mate, new CardPayload(card));
			} else {
				cardWhenCalm(mate, card);
			}
		}
	}

	static @Nullable StoryInn inn(final MinecraftServer server) {
		return server.overworld().getAttached(INN);
	}

	/** How the story of this world ended, or null while it has not. */
	public static @Nullable StoryEnding ending(final MinecraftServer server) {
		return server.overworld().getAttached(ENDING);
	}

	/**
	 * At a radio in chapter 5: Rust Anchor asks for the salt, and the hunter whose tag lay under the second cairn cuts in
	 * and asks for it not to go. Returns whether the call was this.
	 */
	public static boolean radioCall(final ServerPlayer player) {
		StoryProgress progress = get(player);
		MinecraftServer server = player.level().getServer();
		if (!active(server) || progress == null || progress.step() != StoryStep.CALL) {
			return false;
		}
		ensureInn(server);
		calledAt = server.overworld().getGameTime();
		play(player, advanceTeam(player, StoryStep.CHOOSE), StoryScript.STATION_CALL, -1, StoryScript.THE_CALL.id());
		return true;
	}

	/**
	 * The Rust God's salt thrown into the Mist Inn's fire. Returns whether the story took it; the salt is spent here when
	 * it does.
	 */
	public static boolean burn(final ServerPlayer player, final BlockPos pos, final ItemStack stack) {
		MinecraftServer server = player.level().getServer();
		StoryProgress progress = get(player);
		StoryInn inn = server == null ? null : inn(server);
		if (!active(server) || progress == null || progress.step() != StoryStep.CHOOSE || inn == null || !pos.equals(inn.hearth())
			|| !stack.is(MistinnItems.RUST_GOD_SALT) || player.level() != server.overworld() || ending(server) != null) {
			return false;
		}
		stack.consume(1, player);
		return end(player, StoryEnding.INN);
	}

	/** What the team earned while this hunter sat at the salt board, theirs now that they are up: they stood at {@code from}, and the story at {@code to}. */
	public static void missed(final ServerPlayer player, final @Nullable StoryProgress from, final @Nullable StoryProgress to) {
		if (from == null || to == null) {
			return;
		}
		int was = from.step().ordinal();
		int now = to.step().ordinal();
		StoryEnding ending = ending(player.level().getServer());
		if (ending != null && was <= StoryStep.CHOOSE.ordinal() && now > StoryStep.CHOOSE.ordinal()) {
			AchievementService.grant(player, achievement(ending));
			LedgerService.tell(player, "ending." + ending.name().toLowerCase(java.util.Locale.ROOT), true);
		}
		if (was <= StoryStep.HEART.ordinal() && now > StoryStep.HEART.ordinal()) {
			AchievementService.grant(player, life.shizune.mistinn.achievement.Achievement.VEIN);
		}
		if (was <= StoryStep.LAST_SALT.ordinal() && now > StoryStep.LAST_SALT.ordinal()) {
			AchievementService.grant(player, life.shizune.mistinn.achievement.Achievement.ANCHOR_CHAIN);
		}
	}

	/** The story of this world ends, the way {@code ending} goes, for the hunter who chose it. */
	static boolean end(final ServerPlayer player, final StoryEnding ending) {
		MinecraftServer server = player.level().getServer();
		if (ending(server) != null) {
			return false;
		}
		ServerLevel level = server.overworld();
		level.setAttached(ENDING, ending);
		List<ServerPlayer> team = advanceTeam(player, StoryStep.ENDED);
		for (ServerPlayer hunter : concat(player, team)) {
			life.shizune.mistinn.achievement.AchievementService.grant(hunter, achievement(ending));
			life.shizune.mistinn.ledger.LedgerService.tell(hunter, "ending." + ending.name().toLowerCase(java.util.Locale.ROOT), true);
		}
		if (ending == StoryEnding.INN) {
			// the fire takes the salt and burns blue, white smoke off it
			StoryInn inn = inn(server);
			level.setBlockAndUpdate(inn.hearth(), net.minecraft.world.level.block.Blocks.SOUL_CAMPFIRE.defaultBlockState());
			level.playSound(null, inn.hearth(), SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 1.0F, 0.6F);
			level.sendParticles(net.minecraft.core.particles.ParticleTypes.CLOUD, inn.hearth().getX() + 0.5, inn.hearth().getY() + 0.8, inn.hearth().getZ() + 0.5,
				30, 0.2, 0.3, 0.2, 0.02);
			play(player, team, StoryScript.INN_END, -1, StoryScript.INN.id());
			// that night, far beyond the fog and high up, the anchor's chain groans a long time, and parts
			Vec3 far = player.position().add(0.0, 40.0, 64.0);
			for (int groan = 0; groan < 4; groan++) {
				later(120 + groan * 22, () -> level.playSound(null, far.x, far.y, far.z, SoundEvents.CHAIN_PLACE, SoundSource.AMBIENT, 4.0F, 0.4F));
			}
			later(220, () -> level.playSound(null, far.x, far.y, far.z, SoundEvents.CHAIN_BREAK, SoundSource.AMBIENT, 4.0F, 0.3F));
		} else {
			// the anchor is hungry: the salt they carry goes up with the rest
			for (ServerPlayer hunter : concat(player, team)) {
				confiscate(hunter);
			}
			play(player, team, StoryScript.ANCHOR_END, -1, StoryScript.ANCHOR.id());
			// far off over the fog, the station's bell, three times: another pod is going down
			Vec3 far = player.position().add(0.0, 30.0, -48.0);
			for (int toll = 0; toll < 3; toll++) {
				later(150 + toll * 34, () -> level.playSound(null, far.x, far.y, far.z, SoundEvents.BELL_BLOCK, SoundSource.AMBIENT, 3.0F, DROP_BELL_PITCH));
			}
		}
		return true;
	}

	/**
	 * Takes every bit of salt a hunter carries, for the anchor: in hand, on the hotbar, and in the pockets, the rig and
	 * the backpack. The safe box keeps what is in it, as it does through death.
	 */
	public static int confiscate(final ServerPlayer hunter) {
		int taken = 0;
		net.minecraft.world.entity.player.Inventory inventory = hunter.getInventory();
		for (int i = 0; i < inventory.getContainerSize(); i++) {
			net.minecraft.world.item.ItemStack stack = inventory.getItem(i);
			if (salt(stack)) {
				taken += stack.getCount();
				inventory.setItem(i, net.minecraft.world.item.ItemStack.EMPTY);
			}
		}
		life.shizune.mistinn.grid.GridInventory grid = life.shizune.mistinn.grid.GridService.get(hunter);
		life.shizune.mistinn.grid.GridInventory left = grid;
		for (life.shizune.mistinn.grid.Area area : new life.shizune.mistinn.grid.Area[] {life.shizune.mistinn.grid.Area.POCKETS,
			life.shizune.mistinn.grid.Area.RIG, life.shizune.mistinn.grid.Area.BACKPACK}) {
			List<life.shizune.mistinn.grid.Placed> kept = new ArrayList<>();
			for (life.shizune.mistinn.grid.Placed placed : left.items(area)) {
				if (salt(placed.stack())) {
					taken += placed.stack().getCount();
				} else {
					kept.add(placed);
				}
			}
			left = left.with(area, kept);
		}
		if (left != grid) {
			life.shizune.mistinn.grid.GridService.set(hunter, left);
		}
		return taken;
	}

	private static boolean salt(final net.minecraft.world.item.ItemStack stack) {
		return stack.is(MistinnItems.SALT) || stack.is(MistinnItems.SALT_BOMB) || stack.is(MistinnItems.RUST_GOD_SALT);
	}

	static List<ServerPlayer> concat(final ServerPlayer first, final List<ServerPlayer> rest) {
		List<ServerPlayer> all = new ArrayList<>();
		all.add(first);
		all.addAll(rest);
		return all;
	}

	static String achievement(final StoryEnding ending) {
		return ending == StoryEnding.INN ? life.shizune.mistinn.achievement.AchievementService.ENDING_INN
			: life.shizune.mistinn.achievement.AchievementService.ENDING_ANCHOR;
	}

	static StoryScript.Card card(final StoryEnding ending) {
		return ending == StoryEnding.INN ? StoryScript.INN : StoryScript.ANCHOR;
	}

	/**
	 * The Mist Inn, built the first time a story world reaches chapter 5: on level, dry ground a third of the way from the
	 * salt works toward the fog-bell station. Returns null outside a story world or before the salt works stand.
	 */
	public static @Nullable StoryInn ensureInn(final MinecraftServer server) {
		ServerLevel level = server.overworld();
		StoryInn built = level.getAttached(INN);
		StoryWorks works = works(server);
		StoryRoad road = road(server);
		if (built != null || works == null || road == null || !active(server)) {
			return built;
		}
		BlockPos site = StoryScout.inn(level, works, road).end();
		BlockPos hearth = MistInn.build(new Builder(level, site, RandomSource.create(level.getSeed() ^ 0x496E6E4CL)));
		StoryInn inn = new StoryInn(site.offset(MistInn.DOOR), hearth);
		level.setAttached(INN, inn);
		Mistinn.LOGGER.info("Story Mist Inn: {}", site);
		return inn;
	}

	/** Where the inn is to stand: looked for, and nothing built yet. */
	static StoryScout.Way way(final ServerLevel level, final StoryWorks works, final StoryRoad road) {
		BlockPos from = works.works();
		BlockPos to = road.bellStation();
		int x = (int) Math.round(from.getX() + (to.getX() - from.getX()) * INN_AT);
		int z = (int) Math.round(from.getZ() + (to.getZ() - from.getZ()) * INN_AT);
		return new StoryScout.Way(java.util.List.of(), findInnGround(level, x, z, from));
	}
}
