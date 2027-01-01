package life.shizune.mistinn.story;

import java.util.List;
import java.util.Optional;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.achievement.AchievementService;
import life.shizune.mistinn.deep.DeepPlaces;
import life.shizune.mistinn.deep.DeepService;
import life.shizune.mistinn.registry.MistinnEntities;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.world.Land;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.StructureTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;
import static life.shizune.mistinn.story.StoryAnchor.ending;
import static life.shizune.mistinn.story.StorySaltWorks.works;
import static life.shizune.mistinn.story.StoryService.active;
import static life.shizune.mistinn.story.StoryService.advanceTeam;
import static life.shizune.mistinn.story.StoryService.get;
import static life.shizune.mistinn.story.StoryService.play;

/**
 * Chapters 6 and 7: after the ending, down the shaft beside the salt works to the salt vein under the Nether, then up
 * the chains to the anchor in the End. Called from {@link StoryService} for the steps it does not know itself.
 */
public final class StoryDeep {
	/** The places of chapters 6 and 7, kept on the overworld once built. */
	public static final AttachmentType<StoryDepths> DEPTHS = AttachmentRegistry.<StoryDepths>create(Mistinn.id("story_depths"), builder -> builder
		.persistent(StoryDepths.CODEC));

	/** The tag every keeper of the vein carries, so the vein knows when they are all down. */
	public static final String KEEPER = "mistinn.vein_keeper";
	/** How many salt corpses climb out of the vein's walls. */
	public static final int KEEPERS = 6;
	/** How near counts as having reached each place, in blocks. */
	private static final double SHAFT_REACH = 5.0;
	private static final double VEIN_REACH = 12.0;
	private static final double STRONGHOLD_REACH = 48.0;
	private static final double ANCHOR_REACH = 10.0;
	/** How far round the stronghold is looked for, in chunks. */
	private static final int STRONGHOLD_SEARCH = 100;

	private StoryDeep() {
	}

	/** The vein's heart and the anchor answer a hunter's hand. */
	public static void init() {
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			if (level.isClientSide() || !(player instanceof ServerPlayer hunter) || hand != InteractionHand.MAIN_HAND) {
				return InteractionResult.PASS;
			}
			return use(hunter, hit.getBlockPos(), hunter.getItemInHand(hand)) ? InteractionResult.SUCCESS : InteractionResult.PASS;
		});
	}

	public static @Nullable StoryDepths depths(final MinecraftServer server) {
		return server.overworld().getAttached(DEPTHS);
	}

	/** Which world a step's place lies in: the minimap shows its marker only there. */
	public static ResourceKey<Level> dimension(final StoryStep step) {
		return switch (step) {
			case EMBERS, VEIN, KEEPERS, HEART -> Level.NETHER;
			case ANCHOR_SIGHT, DRAGON, LAST_SALT -> Level.END;
			default -> Level.OVERWORLD;
		};
	}

	/** After the ending, the next rest at a golden bell: a sound from under the salt works, and chapter 6 opens. */
	static void rested(final ServerPlayer player) {
		MinecraftServer server = player.level().getServer();
		if (ensureShaft(server) == null) {
			return;
		}
		play(player, advanceTeam(player, StoryStep.SHAFT), StoryScript.DEEP_CALL, -1, StoryScript.VEIN_CARD.id());
	}

	/** The shaft beside the salt works, built when chapter 6 opens. Null outside a story world or before the works stand. */
	static @Nullable StoryDepths ensureShaft(final MinecraftServer server) {
		StoryDepths built = depths(server);
		StoryWorks works = works(server);
		if (built != null || works == null || !active(server)) {
			return built;
		}
		ServerLevel level = server.overworld();
		BlockPos shaft = DepthsGround.shaft(level, works.works(), RandomSource.create(level.getSeed() ^ 0x53686166L));
		StoryDepths depths = new StoryDepths(shaft, Optional.empty(), Optional.empty(), Optional.empty());
		level.setAttached(DEPTHS, depths);
		Mistinn.LOGGER.info("Story shaft: {}", shaft);
		return depths;
	}

	/** The objectives of chapters 6 and 7 completed by being somewhere or by something having happened. */
	static void check(final MinecraftServer server, final ServerPlayer player, final StoryProgress progress) {
		StoryDepths depths = depths(server);
		if (depths == null) {
			return;
		}
		ServerLevel level = player.level();
		switch (progress.step()) {
			case SHAFT -> {
				if (in(player, Level.OVERWORLD) && near(player, depths.shaft(), SHAFT_REACH) && Math.abs(player.getY() - depths.shaft().getY()) <= 4.0) {
					advanceTeam(player, StoryStep.DESCEND);
				}
			}
			case DESCEND -> {
				if (in(player, Level.NETHER) && ensureVein(server, level, player.blockPosition())) {
					advanceTeam(player, StoryStep.EMBERS);
				}
			}
			case EMBERS -> {
				DeepPlaces.Place place = DeepService.at(level, player.getX(), player.getZ());
				if (in(player, Level.NETHER) && place != null && place.kind() == DeepPlaces.Kind.SALT_EMBERS) {
					play(player, advanceTeam(player, StoryStep.VEIN), StoryScript.EMBERS_ENTER, -1, "");
				}
			}
			case VEIN -> {
				BlockPos vein = depths.vein().orElse(null);
				if (vein != null && in(player, Level.NETHER) && near(player, vein, VEIN_REACH)) {
					wake(level, vein);
					play(player, advanceTeam(player, StoryStep.KEEPERS), StoryScript.VEIN_WAKE, -1, "");
				}
			}
			case KEEPERS -> {
				BlockPos vein = depths.vein().orElse(null);
				// counted only while the hunter is there to see it, so keepers out of loaded ground are not taken as gone
				if (vein != null && in(player, Level.NETHER) && near(player, vein, VEIN_REACH * 2.0)) {
					beats(level, vein);
					if (keepers(level, vein).isEmpty()) {
						advanceTeam(player, StoryStep.HEART);
					}
				}
			}
			case HEART -> {
				BlockPos vein = depths.vein().orElse(null);
				if (vein != null && in(player, Level.NETHER) && near(player, vein, VEIN_REACH * 2.0)) {
					beats(level, vein);
				}
			}
			case STRONGHOLD -> {
				BlockPos at = depths.stronghold().orElse(null);
				if (at == null || in(player, Level.END) || in(player, Level.OVERWORLD) && near(player, at, STRONGHOLD_REACH)) {
					advanceTeam(player, StoryStep.END_GATE);
				}
			}
			case END_GATE -> {
				if (in(player, Level.END)) {
					ensureAnchor(server, level);
					play(player, advanceTeam(player, StoryStep.ANCHOR_SIGHT), StoryScript.REEF_ENTER, -1, "");
				}
			}
			case ANCHOR_SIGHT -> {
				if (in(player, Level.END) && near(player, DepthsGround.ANCHOR, ANCHOR_REACH)) {
					String seen = ending(server) == StoryEnding.INN ? StoryScript.ANCHOR_BROKEN : StoryScript.ANCHOR_TAUT;
					play(player, advanceTeam(player, dragonDown(server) ? StoryStep.LAST_SALT : StoryStep.DRAGON), seen, -1, "");
				}
			}
			case DRAGON -> {
				if (dragonDown(server)) {
					advanceTeam(player, StoryStep.LAST_SALT);
				}
			}
			default -> {
			}
		}
	}

	/**
	 * The vein, built the first time a hunter on chapter 6 comes into the Nether, under the Salt Embers nearest where they
	 * came in. False while the ground for it is still on its way: it is asked for, and looked at again a moment later,
	 * so that nobody steps out of the gate into a world standing still.
	 */
	private static boolean ensureVein(final MinecraftServer server, final ServerLevel nether, final BlockPos from) {
		StoryDepths depths = depths(server);
		if (depths == null || depths.vein().isPresent()) {
			return true;
		}
		long seed = server.overworld().getSeed();
		DeepPlaces.Place embers = DeepPlaces.nearest(seed, DeepPlaces.Kind.SALT_EMBERS, from.getX(), from.getZ());
		BlockPos centre = embers.centre(from.getY());
		if (Land.ahead(() -> {
			Land.round(nether, centre, DepthsGround.VEIN_GROUND);
			return centre;
		}) == null) {
			return false;
		}
		BlockPos heart = DepthsGround.vein(nether, centre, from, RandomSource.create(seed ^ 0x5665696EL));
		server.overworld().setAttached(DEPTHS, depths.withVein(heart));
		Mistinn.LOGGER.info("Story salt vein: {}", heart);
		return true;
	}

	/** The anchor, built the first time a hunter on chapter 7 comes into the End: its chain holds or hangs broken by the ending. */
	private static void ensureAnchor(final MinecraftServer server, final ServerLevel end) {
		StoryDepths depths = depths(server);
		if (depths == null || depths.anchor().isPresent()) {
			return;
		}
		BlockPos anchor = DepthsGround.anchor(end, ending(server) == StoryEnding.INN);
		server.overworld().setAttached(DEPTHS, depths.withAnchor(anchor));
		Mistinn.LOGGER.info("Story anchor: {}", anchor);
	}

	/** The heart grows back when it has been broken out or blown up: without it the way on would be shut. */
	private static void beats(final ServerLevel level, final BlockPos heart) {
		if (!level.getBlockState(heart).is(Blocks.SEA_LANTERN)) {
			level.setBlockAndUpdate(heart, Blocks.SEA_LANTERN.defaultBlockState());
		}
	}

	/** Salt corpses climb out of the vein's walls, round its heart. */
	private static void wake(final ServerLevel level, final BlockPos heart) {
		if (!keepers(level, heart).isEmpty()) {
			return;
		}
		for (int i = 0; i < KEEPERS; i++) {
			double angle = i / (double) KEEPERS * Math.PI * 2.0;
			Mob keeper = MistinnEntities.SALT_CORPSE.create(level, EntitySpawnReason.EVENT);
			if (keeper == null) {
				continue;
			}
			keeper.snapTo(heart.getX() + 0.5 + Math.cos(angle) * 8.0, heart.getY() - 1.0, heart.getZ() + 0.5 + Math.sin(angle) * 8.0,
				(float) Math.toDegrees(angle) + 90.0F, 0.0F);
			keeper.setPersistenceRequired();
			keeper.addTag(KEEPER);
			level.addFreshEntity(keeper);
		}
	}

	/** The vein's keepers still standing near it. */
	public static List<Mob> keepers(final ServerLevel level, final BlockPos heart) {
		return level.getEntitiesOfClass(Mob.class, new AABB(heart).inflate(32.0), mob -> mob.isAlive() && mob.entityTags().contains(KEEPER));
	}

	/** Whether this world's dragon has been brought down, now or ever. */
	static boolean dragonDown(final MinecraftServer server) {
		ServerLevel end = server.getLevel(Level.END);
		return end != null && end.getDragonFight() != null && end.getDragonFight().hasPreviouslyKilledDragon();
	}

	/**
	 * A hunter uses a block: the vein's heart on {@link StoryStep#HEART}, or the anchor with the Rust God's salt on
	 * {@link StoryStep#LAST_SALT}. Returns whether the story took the use.
	 */
	static boolean use(final ServerPlayer player, final BlockPos pos, final ItemStack stack) {
		MinecraftServer server = player.level().getServer();
		StoryProgress progress = get(player);
		StoryDepths depths = server == null ? null : depths(server);
		if (!active(server) || progress == null || depths == null) {
			return false;
		}
		if (progress.step() == StoryStep.HEART && in(player, Level.NETHER) && depths.vein().filter(pos::equals).isPresent()) {
			ItemStack salt = new ItemStack(MistinnItems.RUST_GOD_SALT);
			// the pack first, then the hands; only with both full does it fall at the hunter's feet
			if (!life.shizune.mistinn.grid.GridService.insert(player, salt) && !player.getInventory().add(salt)) {
				player.drop(salt, false, net.minecraft.util.Prediction.SERVER_ONLY);
			}
			BlockPos stronghold = ensureStronghold(server);
			List<ServerPlayer> team = advanceTeam(player, StoryStep.STRONGHOLD);
			AchievementService.grant(player, life.shizune.mistinn.achievement.Achievement.VEIN);
			for (ServerPlayer mate : team) {
				AchievementService.grant(mate, life.shizune.mistinn.achievement.Achievement.VEIN);
			}
			play(player, team, StoryScript.VEIN_HEART, -1, StoryScript.CHAIN.id());
			Mistinn.LOGGER.info("Story stronghold: {}", stronghold);
			return true;
		}
		if (progress.step() == StoryStep.LAST_SALT && in(player, Level.END) && DepthsGround.onAnchor(pos) && stack.is(MistinnItems.RUST_GOD_SALT)) {
			stack.consume(1, player);
			List<ServerPlayer> team = advanceTeam(player, StoryStep.AFTER);
			AchievementService.grant(player, life.shizune.mistinn.achievement.Achievement.ANCHOR_CHAIN);
			for (ServerPlayer mate : team) {
				AchievementService.grant(mate, life.shizune.mistinn.achievement.Achievement.ANCHOR_CHAIN);
			}
			play(player, team, StoryScript.LAST_SALT, -1, StoryScript.CHAIN_END.id());
			return true;
		}
		return false;
	}

	/** The stronghold the chains point to, found once and kept; null where the world has none. */
	private static @Nullable BlockPos ensureStronghold(final MinecraftServer server) {
		StoryDepths depths = depths(server);
		if (depths == null) {
			return null;
		}
		if (depths.stronghold().isPresent()) {
			return depths.stronghold().get();
		}
		ServerLevel level = server.overworld();
		BlockPos from = works(server) == null ? level.getRespawnData().pos() : works(server).works();
		BlockPos found = level.findNearestMapStructure(StructureTags.EYE_OF_ENDER_LOCATED, from, STRONGHOLD_SEARCH, false);
		if (found != null) {
			level.setAttached(DEPTHS, depths.withStronghold(found));
		}
		return found;
	}

	/** Where each step of chapters 6 and 7 points the hunter. */
	static Optional<BlockPos> target(final MinecraftServer server, final StoryStep step) {
		StoryDepths depths = depths(server);
		if (depths == null) {
			return Optional.empty();
		}
		return switch (step) {
			case SHAFT, DESCEND -> Optional.of(depths.shaft());
			case EMBERS, VEIN, KEEPERS, HEART -> depths.vein();
			case STRONGHOLD, END_GATE -> depths.stronghold();
			case ANCHOR_SIGHT, DRAGON, LAST_SALT -> Optional.of(DepthsGround.ANCHOR);
			default -> Optional.empty();
		};
	}

	private static boolean in(final ServerPlayer player, final ResourceKey<Level> world) {
		return player.level().dimension() == world;
	}

	private static boolean near(final ServerPlayer player, final BlockPos place, final double reach) {
		double dx = player.getX() - (place.getX() + 0.5);
		double dz = player.getZ() - (place.getZ() + 0.5);
		return dx * dx + dz * dz <= reach * reach;
	}
}
