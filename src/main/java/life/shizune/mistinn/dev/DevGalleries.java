package life.shizune.mistinn.dev;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Consumer;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.hunt.HuntBeast;
import life.shizune.mistinn.world.Builder;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/**
 * The galleries: every creature, block, item and building the mod has, set out on the developer world's floor under its name.
 * What stands where is worked out from the registries alone, so a thing added later has its place without a word written here.
 * They are laid a little each tick, and again whenever the mod has changed.
 */
final class DevGalleries {
	static final int CREATURES_X = 32;
	static final int GALLERY_NORTH = -20;
	static final int ITEMS_SOUTH = -28;
	static final int BUILDS_SOUTH = -160;
	/** Between one plot and the next: wide enough to walk round the largest building. */
	private static final int PLOT = 64;
	private static final int PLOTS = 6;
	/** Where, off the shore, a building that wants water is tried. */
	private static final int SHALLOWS = 232;
	/** How far down and up a piece of ground is put back as it was. */
	private static final int UNDER = 16;
	private static final int OVER = 96;
	/** Time in a tick the laying may take, and pieces of ground kept loaded ahead of it. */
	private static final long BUDGET = 20_000_000L;
	private static final int AHEAD = 10;
	/** Put down as is: nothing beside it is told, so a block that wants something to hold on to stays. */
	static final int QUIETLY = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;

	private static final TicketType TICKET = Registry.register(BuiltInRegistries.TICKET_TYPE, Mistinn.id("dev_galleries"),
		new TicketType(TicketType.NO_TIMEOUT, TicketType.FLAG_LOADING | TicketType.FLAG_SIMULATION));

	/** What a block of the galleries stands for: its name, and what a hand held out to it gets. */
	record Shown(Component title, Identifier id, ItemStack gives) {
	}

	/** One thing to put out: around where, how many chunks about it have to be there, and the doing of it. */
	private record Job(ChunkPos at, int reach, Consumer<ServerLevel> work) {
	}

	private static final Deque<Job> JOBS = new ArrayDeque<>();
	/** The jobs whose ground is being kept loaded. */
	private static final List<Job> HELD = new ArrayList<>();
	private static volatile @Nullable Map<BlockPos, Shown> shown;
	/** What is to be remembered once the last job is done. */
	private static DevWorld.@Nullable Memory done;

	private DevGalleries() {
	}

	static void register() {
		ServerTickEvents.END_SERVER_TICK.register(DevGalleries::work);
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			JOBS.clear();
			HELD.clear();
			shown = null;
			done = null;
		});
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			Shown there = at(level, hit.getBlockPos());
			if (there == null || player.isSecondaryUseActive() || there.gives().isEmpty()) {
				return InteractionResult.PASS;
			}
			return give(player, hand, there.gives());
		});
		AttackBlockCallback.EVENT.register((player, level, hand, pos, side) -> at(level, pos) != null ? InteractionResult.FAIL : InteractionResult.PASS);
		AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> DevWorld.exhibit(entity) ? InteractionResult.FAIL : InteractionResult.PASS);
		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			if (!DevWorld.exhibit(entity)) {
				return InteractionResult.PASS;
			}
			return give(player, hand, SpawnEggItem.byId(entity.getType()).map(ItemStack::new).orElse(ItemStack.EMPTY));
		});
	}

	private static InteractionResult give(final Player player, final InteractionHand hand, final ItemStack gives) {
		if (hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer server && !gives.isEmpty()) {
			DevContent.give(server, gives.copy());
		}
		return InteractionResult.SUCCESS_SERVER;
	}

	/** What stands at this block, for whichever side asks: a client that did not know would use what is in its hand as well. */
	private static @Nullable Shown at(final Level level, final BlockPos pos) {
		boolean here = level instanceof ServerLevel server ? DevWorld.is(server.getServer()) : DevWorld.clientHere.getAsBoolean();
		return here && level.dimension() == Level.OVERWORLD ? shown(pos) : null;
	}

	static @Nullable Shown shown(final BlockPos pos) {
		if (shown == null) {
			Map<BlockPos, Shown> all = new HashMap<>();
			items().forEach((at, item) -> {
				Shown there = new Shown(new ItemStack(item).getHoverName(), BuiltInRegistries.ITEM.getKey(item), new ItemStack(item));
				all.put(at, there);
				all.put(at.above(), there);
			});
			blocks().forEach((at, block) -> all.put(at, new Shown(block.getName(), BuiltInRegistries.BLOCK.getKey(block), new ItemStack(block))));
			shown = all;
		}
		return shown.get(pos);
	}

	// ── What stands where ─────────────────────────────────────────

	/** Every item that is not a block, on plinths in rows going north. */
	private static Map<BlockPos, Item> items() {
		Map<BlockPos, Item> items = new LinkedHashMap<>();
		int across = 19;
		for (Item item : DevContent.things()) {
			if (!(item instanceof BlockItem)) {
				int i = items.size();
				items.put(new BlockPos((i % across - across / 2) * 3, DevGround.FLOOR + 1, ITEMS_SOUTH - i / across * 4), item);
			}
		}
		return items;
	}

	/** Every block, in rows going west. */
	private static Map<BlockPos, Block> blocks() {
		Set<String> spaces = DevCatalog.spaces();
		Map<BlockPos, Block> blocks = new LinkedHashMap<>();
		int across = 24;
		for (Block block : BuiltInRegistries.BLOCK) {
			if (spaces.contains(BuiltInRegistries.BLOCK.getKey(block).getNamespace())) {
				int i = blocks.size();
				blocks.put(new BlockPos(-CREATURES_X - 4 - i % across * 4, DevGround.FLOOR + 1, GALLERY_NORTH + i / across * 6), block);
			}
		}
		return blocks;
	}

	/** Where a creature stands, and how much ground it wants. */
	private record Stand(EntityType<?> type, int x, int z, int size) {
	}

	/** Every creature, in rows going east, each row as deep as the largest in it. */
	private static List<Stand> creatures(final ServerLevel level) {
		List<Stand> stands = new ArrayList<>();
		int x = CREATURES_X + 4;
		int z = GALLERY_NORTH;
		int deepest = 0;
		for (EntityType<?> type : DevContent.kinds(level)) {
			int size = 3 + (int) Math.ceil(type.getWidth());
			if (type.create(level, EntitySpawnReason.LOAD) instanceof HuntBeast beast) {
				size = 3 + (int) Math.ceil(Math.max(type.getWidth(), beast.beastKind().length()));
			}
			if (x + size > DevGround.PAVED_X - 8) {
				x = CREATURES_X + 4;
				z += deepest + 3;
				deepest = 0;
			}
			stands.add(new Stand(type, x + size / 2, z + size / 2, size));
			x += size + 1;
			deepest = Math.max(deepest, size);
		}
		return stands;
	}

	/** Every building worth a plot: those the mod puts up, and those its own land-shaping does (a seam of ore is no building). */
	private static Map<Identifier, Feature> buildings(final MinecraftServer server) {
		Map<Identifier, Feature> buildings = new LinkedHashMap<>();
		DevContent.lays(server).forEach((id, lay) -> {
			if (!lay.getClass().getName().startsWith("net.minecraft.")) {
				buildings.put(id, lay);
			}
		});
		return buildings;
	}

	// ── Laying ────────────────────────────────────────────────────

	/** Lays the galleries if they are not standing yet, or were laid from another state of the mod. */
	static void open(final ServerLevel level) {
		if (!level.getAttachedOrElse(DevWorld.MEMORY, DevWorld.Memory.NONE).laid().equals(print(level))) {
			lay(level);
		}
	}

	/** What the galleries would be laid from now: the versions of the mods shown, and everything known of them. */
	private static String print(final ServerLevel level) {
		StringBuilder print = new StringBuilder();
		for (String space : new TreeSet<>(DevCatalog.spaces())) {
			FabricLoader.getInstance().getModContainer(space).ifPresent(mod -> print.append(space).append(' ').append(mod.getMetadata().getVersion().getFriendlyString()).append(' '));
		}
		return print.append(level.getAttachedOrElse(DevWorld.MEMORY, DevWorld.Memory.NONE).known().hashCode()).toString();
	}

	/** Whether there is still something to put out. */
	static boolean laying() {
		return done != null;
	}

	/** Puts the ground of the old galleries back as it was and lays them anew. */
	static void lay(final ServerLevel level) {
		drop(level);
		JOBS.clear();
		DevWorld.Memory memory = level.getAttachedOrElse(DevWorld.MEMORY, DevWorld.Memory.NONE);
		for (long tile : memory.tiles()) {
			ChunkPos chunk = ChunkPos.unpack(tile);
			JOBS.add(new Job(chunk, 0, l -> restore(l, chunk)));
		}
		List<Job> jobs = jobs(level);
		JOBS.addAll(jobs);
		Set<Long> tiles = new HashSet<>();
		for (Job job : jobs) {
			for (int x = -job.reach(); x <= job.reach(); x++) {
				for (int z = -job.reach(); z <= job.reach(); z++) {
					tiles.add(ChunkPos.pack(job.at().x() + x, job.at().z() + z));
				}
			}
		}
		done = new DevWorld.Memory(memory.known(), memory.fresh(), print(level), List.copyOf(tiles));
		// broken off half way, the next opening clears both what stood and what was begun
		tiles.addAll(memory.tiles());
		level.setAttached(DevWorld.MEMORY, new DevWorld.Memory(memory.known(), memory.fresh(), "", List.copyOf(tiles)));
	}

	private static List<Job> jobs(final ServerLevel level) {
		List<Job> jobs = new ArrayList<>();
		put(jobs, DevProving.pieces());
		items().forEach((at, item) -> jobs.add(new Job(ChunkPos.containing(at), 0, l -> {
			l.setBlock(at, Blocks.SMOOTH_QUARTZ.defaultBlockState(), QUIETLY);
			// unseen, so that the item over its plinth can be pointed at and taken
			l.setBlock(at.above(), Blocks.BARRIER.defaultBlockState(), QUIETLY);
			DevShow.item(l, at.getX() + 0.5, at.getY() + 1.5, at.getZ() + 0.5, new ItemStack(item));
			DevShow.label(l, at.getX() + 0.5, at.getY() + 2.1, at.getZ() + 0.5, new ItemStack(item).getHoverName(), 0.5F, 0.25F);
		})));
		blocks().forEach((at, block) -> jobs.add(new Job(ChunkPos.containing(at), 0, l -> {
			l.setBlock(at, block.defaultBlockState(), QUIETLY);
			DevShow.label(l, at.getX() + 0.5, at.getY() + 1.4, at.getZ() + 1.1, block.getName(), 0.6F, 0.3F);
		})));
		for (Stand stand : creatures(level)) {
			jobs.add(new Job(ChunkPos.containing(new BlockPos(stand.x(), 0, stand.z())), 1, l -> exhibit(l, stand)));
		}
		List<Map.Entry<Identifier, Consumer<ServerLevel>>> plots = new ArrayList<>();
		DevContent.RAISED.forEach((name, raise) -> {
			BlockPos at = plot(plots.size());
			plots.add(Map.entry(Mistinn.id(name), l -> raise.accept(new Builder(l, at.below(), l.getRandom()))));
		});
		buildings(level.getServer()).forEach((id, lay) -> {
			BlockPos at = plot(plots.size());
			plots.add(Map.entry(id, l -> lay.place(l, l.getChunkSource().getGenerator(), l.getRandom(), at)));
			BlockPos sea = new BlockPos(at.getX(), DevGround.top(at.getX(), SHALLOWS) + 1, SHALLOWS);
			// what will not stand on dry ground is tried in the shallows, where the land's own is refused in turn
			jobs.add(new Job(ChunkPos.containing(sea), 2, l -> {
				if (l.getHeight(Heightmap.Types.WORLD_SURFACE, at.getX(), at.getZ()) <= at.getY() && lay.place(l, l.getChunkSource().getGenerator(), l.getRandom(), sea)) {
					quiet(l, sea);
					DevShow.label(l, sea.getX() + 0.5, DevGround.SEA_LEVEL + 3.0, DevGround.SHORE - 4.5, DevContent.build(id), 4.0F, 3.0F);
				}
			}));
		});
		int before = jobs.size() - buildings(level.getServer()).size();
		for (int i = 0; i < plots.size(); i++) {
			BlockPos at = plot(i);
			Map.Entry<Identifier, Consumer<ServerLevel>> plot = plots.get(i);
			jobs.add(before + i, new Job(ChunkPos.containing(at), 2, l -> {
				plot.getValue().accept(l);
				quiet(l, at);
				DevShow.label(l, at.getX() + 0.5, at.getY() + 3.0, at.getZ() + PLOT / 2.0 - 8.0, DevContent.build(plot.getKey()), 4.0F, 3.0F);
			}));
		}
		return jobs;
	}

	private static void put(final List<Job> jobs, final Collection<DevProving.Piece> pieces) {
		for (DevProving.Piece piece : pieces) {
			jobs.add(new Job(ChunkPos.containing(piece.at()), piece.reach(), piece.work()));
		}
	}

	private static BlockPos plot(final int i) {
		return new BlockPos((i % PLOTS) * PLOT - PLOTS * PLOT / 2 + PLOT / 2, DevGround.FLOOR + 1, BUILDS_SOUTH - PLOT / 2 - i / PLOTS * PLOT);
	}

	/** Stands a creature on its spot, facing whoever comes along the row, with its name before it. */
	private static void exhibit(final ServerLevel level, final Stand stand) {
		BlockPos at = new BlockPos(stand.x(), DevGround.FLOOR + 1, stand.z());
		Entity entity = stand.type().create(level, null, at, EntitySpawnReason.COMMAND, false, false);
		DevShow.label(level, at.getX() + 0.5, at.getY() + 0.6, at.getZ() + stand.size() / 2.0 + 1.0, stand.type().getDescription(), 0.8F, 0.5F);
		if (!(entity instanceof Mob mob)) {
			return;
		}
		still(mob);
		mob.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0.0F, 0.0F);
		mob.setYHeadRot(0.0F);
		mob.setYBodyRot(0.0F);
		level.addFreshEntityWithPassengers(mob);
	}

	private static void still(final Mob mob) {
		mob.setAttached(DevWorld.EXHIBIT, true);
		mob.setNoAi(true);
		mob.setSilent(true);
		mob.setPermanentlyInvulnerable(true);
		mob.setPersistenceRequired();
	}

	/** Whoever came with a building is part of it here: they keep their places, and neither fight nor wander. */
	private static void quiet(final ServerLevel level, final BlockPos at) {
		level.getEntitiesOfClass(Mob.class, new AABB(at).inflate(PLOT / 2.0, OVER, PLOT / 2.0), mob -> !DevWorld.exhibit(mob)).forEach(DevGalleries::still);
	}

	/** Puts one chunk's ground back as the land has it, and takes what was shown there away. */
	private static void restore(final ServerLevel level, final ChunkPos chunk) {
		AABB column = new AABB(chunk.getMinBlockX(), level.getMinY(), chunk.getMinBlockZ(), chunk.getMaxBlockX() + 1, level.getMaxY(), chunk.getMaxBlockZ() + 1);
		level.getEntitiesOfClass(Entity.class, column, DevWorld::exhibit).forEach(Entity::discard);
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int x = chunk.getMinBlockX(); x <= chunk.getMaxBlockX(); x++) {
			for (int z = chunk.getMinBlockZ(); z <= chunk.getMaxBlockZ(); z++) {
				int top = DevGround.top(x, z);
				for (int y = top - UNDER; y <= DevGround.FLOOR + OVER; y++) {
					BlockState was = DevGround.at(x, y, z, level.getMinY());
					if (level.getBlockState(pos.set(x, y, z)) != was) {
						level.setBlock(pos, was, QUIETLY);
					}
				}
			}
		}
	}

	private static void work(final MinecraftServer server) {
		if (done == null) {
			return;
		}
		ServerLevel level = server.overworld();
		long from = System.nanoTime();
		do {
			hold(level);
			Job job = JOBS.peek();
			if (job == null) {
				level.setAttached(DevWorld.MEMORY, done);
				done = null;
				Mistinn.LOGGER.info("Developer world: galleries laid");
				return;
			}
			if (!ready(level, job)) {
				return;
			}
			JOBS.poll();
			try {
				job.work().accept(level);
			} catch (RuntimeException error) {
				Mistinn.LOGGER.error("Developer world: something could not be put out at {}", job.at(), error);
			}
			HELD.remove(job);
			// one ticket serves every job at the same place, and goes with the last of them
			if (HELD.stream().noneMatch(other -> other.at().equals(job.at()) && other.reach() == job.reach())) {
				level.getChunkSource().removeTicketWithRadius(TICKET, job.at(), job.reach() + 2);
			}
		} while (System.nanoTime() - from < BUDGET);
	}

	/** Keeps the ground of the next few jobs loaded. */
	private static void hold(final ServerLevel level) {
		if (HELD.size() >= AHEAD) {
			return;
		}
		int i = 0;
		for (Job job : JOBS) {
			if (i++ >= AHEAD) {
				return;
			}
			if (!HELD.contains(job)) {
				HELD.add(job);
				level.getChunkSource().addTicketWithRadius(TICKET, job.at(), job.reach() + 2);
			}
		}
	}

	private static void drop(final ServerLevel level) {
		for (Job job : HELD) {
			level.getChunkSource().removeTicketWithRadius(TICKET, job.at(), job.reach() + 2);
		}
		HELD.clear();
	}

	private static boolean ready(final ServerLevel level, final Job job) {
		for (int x = -job.reach(); x <= job.reach(); x++) {
			for (int z = -job.reach(); z <= job.reach(); z++) {
				if (level.getChunkSource().getChunkNow(job.at().x() + x, job.at().z() + z) == null
					|| !level.areEntitiesLoaded(ChunkPos.pack(job.at().x() + x, job.at().z() + z))) {
					return false;
				}
			}
		}
		return true;
	}
}
