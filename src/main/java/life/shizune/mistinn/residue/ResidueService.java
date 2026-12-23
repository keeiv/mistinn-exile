package life.shizune.mistinn.residue;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.block.GravestoneBlockEntity;
import life.shizune.mistinn.grid.GridInventory;
import life.shizune.mistinn.grid.GridRules;
import life.shizune.mistinn.grid.GridService;
import life.shizune.mistinn.grid.Placed;
import life.shizune.mistinn.hardship.Hardship;
import life.shizune.mistinn.hardship.RustAnchorDeath;
import life.shizune.mistinn.registry.MistinnAttachments;
import life.shizune.mistinn.registry.MistinnBlocks;
import life.shizune.mistinn.registry.MistinnSounds;
import life.shizune.mistinn.salt.SaltService;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import life.shizune.mistinn.grid.GridWear;

/**
 * The death penalty. When a hunter falls, all the salt they carry turns into a wisp of residue
 * (殘香) held by a gravestone where they fell, and the spot is marked on their map. Everything
 * else they carried (worn gear, hotbar, pockets, chest rig and backpack, and whatever was in hand
 * on the cursor or in a crafting grid; the safe box stays on them) goes into the same stone rather
 * than onto the ground (in an expedition's ground the salt is spared: it stays on the hunter, and only the gear is
 * left to the ground's sweep). Using the stone gives it all back, to the living only. Falling again first
 * leaves the old residue to fade: only the newest stone can be opened, and an old one crumbles,
 * its things spilled where it stood and its salt lost, but for what follows the hunter ({@link OldStones#follows}).
 *
 * <p>A stone waiting to rise is kept with the world, not only in memory: one that could not stand when
 * the server stopped is saved and rises when the world is opened again. A stone always finds somewhere to stand: near
 * where its hunter fell, else above it, else in the liquid there. Under the Hunter's rule (the
 * epic's) a fall costs nothing: what the hunter carried comes back with them, whatever the
 * keep-inventory rule says.
 */
public final class ResidueService {
	private static final int SEARCH_RADIUS = 3;
	/** How far up a stone looks for room when nothing round the death spot will hold it. */
	private static final int CLIMB = 48;

	private ResidueService() {
	}

	/** What each hunter who is dying carried, taken off them before vanilla could drop it. */
	private static final Map<UUID, List<Kept>> CARRIED = new HashMap<>();

	/** A stone still to rise, as it is saved with the world. */
	public record Waiting(ResourceKey<Level> dimension, BlockPos pos, String owner, String name, int salt, int serial, List<Kept> items) {
		public static final Codec<Waiting> CODEC = RecordCodecBuilder.create(i -> i.group(
			Level.RESOURCE_KEY_CODEC.fieldOf("dimension").forGetter(Waiting::dimension),
			BlockPos.CODEC.fieldOf("pos").forGetter(Waiting::pos),
			Codec.STRING.fieldOf("owner").forGetter(Waiting::owner),
			Codec.STRING.optionalFieldOf("name", "").forGetter(Waiting::name),
			Codec.INT.optionalFieldOf("salt", 0).forGetter(Waiting::salt),
			Codec.INT.optionalFieldOf("serial", 0).forGetter(Waiting::serial),
			Kept.CODEC.listOf().optionalFieldOf("items", List.of()).forGetter(Waiting::items)
		).apply(i, Waiting::new));
	}

	/** The stones still to rise, saved with the overworld so a server going down cannot lose them. */
	public static final AttachmentType<List<Waiting>> WAITING = AttachmentRegistry.<List<Waiting>>create(Mistinn.id("residue_waiting"), builder -> builder
		.persistent(Waiting.CODEC.listOf()));

	/** Under the Hunter's rule: what the hunter carried at their fall, given back when they rise. Saved and kept through death. */
	public static final AttachmentType<List<Kept>> HUNTER_KEPT = AttachmentRegistry.<List<Kept>>create(Mistinn.id("hunter_kept"), builder -> builder
		.persistent(Kept.CODEC.listOf())
		.copyOnDeath());

	/**
	 * Loads the class (and with it its saved attachments) as the mod starts; raises what was waiting when the server
	 * last went down; and gives a Hunter back what they carried when they rise.
	 */
	public static void register() {
		java.util.Objects.requireNonNull(WAITING);
		java.util.Objects.requireNonNull(HUNTER_KEPT);
		OldStones.init();
		ServerLifecycleEvents.SERVER_STARTED.register(ResidueService::restore);
		// what is still waiting was saved as the server stopped; nothing of this world is left for the next one opened
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			PENDING.clear();
			CARRIED.clear();
		});
		ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
			if (!alive) {
				giveBackHunter(oldPlayer, newPlayer);
			}
		});
	}

	/**
	 * Called as a hunter dies, before vanilla drops their inventory: takes everything they carry
	 * but the safe box, to be kept in the gravestone. Items with the curse of vanishing vanish,
	 * as they would have. What was on the cursor or in a crafting grid is put away first, so it
	 * goes with the rest (left there, it would be put back into the dead hunter's hands later and
	 * lost with the body).
	 */
	public static void collect(final ServerPlayer player) {
		if (!GridRules.usesGrid(player) || player.level().getGameRules().get(GameRules.KEEP_INVENTORY)) {
			return;
		}
		putAway(player);
		boolean hunter = Hardship.hunter(player);
		List<Kept> kept = new ArrayList<>(CARRIED.getOrDefault(player.getUUID(), List.of()));
		// a Rust Anchor world wears down everything carried; the safe box is spared
		java.util.function.UnaryOperator<ItemStack> worn = Hardship.rustAnchorAfield(player) ? RustAnchorDeath::wear : stack -> stack;
		Inventory inventory = player.getInventory();
		for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
			ItemStack stack = inventory.removeItemNoUpdate(slot);
			if (!stack.isEmpty() && !EnchantmentHelper.has(stack, EnchantmentEffectComponents.PREVENT_EQUIPMENT_DROP)) {
				kept.add(new Kept(Kept.SLOT, slot, worn.apply(stack)));
			}
		}
		if (hunter) {
			// the Hunter's rule: the pack stays on them (it is kept through death as it is), the rest rises with them
			List<Kept> held = new ArrayList<>(player.getAttachedOrElse(HUNTER_KEPT, List.of()));
			held.addAll(kept);
			player.setAttached(HUNTER_KEPT, List.copyOf(held));
			CARRIED.remove(player.getUUID());
			return;
		}
		GridInventory grid = GridService.get(player);
		for (Placed placed : grid.pockets()) {
			if (!EnchantmentHelper.has(placed.stack(), EnchantmentEffectComponents.PREVENT_EQUIPMENT_DROP)) {
				kept.add(new Kept(Kept.POCKET, 0, worn.apply(placed.stack().copy())));
			}
		}
		if (!grid.mask().isEmpty()) {
			kept.add(new Kept(Kept.MASK, 0, worn.apply(grid.mask().copy())));
		}
		if (!grid.mouth().isEmpty()) {
			kept.add(new Kept(Kept.MOUTH, 0, worn.apply(grid.mouth().copy())));
		}
		if (!grid.belt().isEmpty()) {
			kept.add(new Kept(Kept.BELT, 0, worn.apply(grid.belt().copy())));
		}
		if (!grid.rig().isEmpty()) {
			kept.add(new Kept(Kept.RIG, 0, worn.apply(grid.rig().copy())));
		}
		if (!grid.backpack().isEmpty()) {
			kept.add(new Kept(Kept.BACKPACK, 0, worn.apply(grid.backpack().copy())));
		}
		GridService.set(player, grid.onlySafe());
		CARRIED.put(player.getUUID(), kept);
	}

	/**
	 * Puts away what the hunter held loose: the open screen is closed (which hands back what was on its cursor and in its
	 * crafting grid), and the inventory's own cursor and two-by-two grid are emptied into the inventory too.
	 */
	private static void putAway(final ServerPlayer player) {
		if (player.containerMenu != player.inventoryMenu) {
			player.closeContainer();
		}
		Inventory inventory = player.getInventory();
		ItemStack carried = player.inventoryMenu.getCarried();
		if (!carried.isEmpty()) {
			player.inventoryMenu.setCarried(ItemStack.EMPTY);
			hold(player, carried);
		}
		CraftingContainer grid = player.inventoryMenu.getCraftSlots();
		for (int i = 0; i < grid.getContainerSize(); i++) {
			ItemStack stack = grid.removeItemNoUpdate(i);
			if (!stack.isEmpty()) {
				hold(player, stack);
			}
		}
		inventory.setChanged();
	}

	/** Keeps something the hunter held loose: in the inventory if there is room, else straight into what the stone keeps. */
	private static void hold(final ServerPlayer player, final ItemStack stack) {
		if (!player.getInventory().add(stack) || !stack.isEmpty()) {
			CARRIED.computeIfAbsent(player.getUUID(), id -> new ArrayList<>()).add(new Kept(Kept.POCKET, 0, stack.copy()));
		}
	}

	/**
	 * A Hunter rises: what they carried at their fall is theirs again. Read from the fallen body (what is kept through
	 * death has not reached the risen one yet when this runs), and taken off both, so it is given once only.
	 */
	private static void giveBackHunter(final ServerPlayer fallen, final ServerPlayer risen) {
		List<Kept> held = fallen.getAttached(HUNTER_KEPT);
		fallen.removeAttached(HUNTER_KEPT);
		risen.removeAttached(HUNTER_KEPT);
		if (held != null) {
			giveBack(risen, held);
		}
	}

	public static void onDeath(final ServerPlayer player) {
		// the Hunter's rule (the epic's): a fall costs nothing, no salt turns to residue and no stone rises
		if (Hardship.hunter(player)) {
			CARRIED.remove(player.getUUID());
			return;
		}
		ServerLevel level = player.level();
		List<Kept> items = List.copyOf(CARRIED.getOrDefault(player.getUUID(), List.of()));
		CARRIED.remove(player.getUUID());
		// in an expedition's ground the gear is lost with the ground, but the salt stays with the hunter, so a fall there
		// does not leave them with nothing to try again with
		boolean ground = life.shizune.mistinn.expedition.Grounds.is(level);
		int carried = ground ? 0 : SaltService.get(player);
		// a Rust Anchor world keeps only part of it
		int salt = (Hardship.rustAnchorAfield(player) ? RustAnchorDeath.saltKept(carried) : carried) + OldStones.follows(player);
		int serial = player.getAttachedOrElse(MistinnAttachments.RESIDUE_SERIAL, 0) + 1;
		BlockPos pos = findSpot(level, player.blockPosition());

		player.setAttached(MistinnAttachments.RESIDUE_SERIAL, serial);
		DeathMark mark = new DeathMark(GlobalPos.of(level.dimension(), pos), serial, salt);
		player.setAttached(MistinnAttachments.DEATH_MARK, mark);
		OldStones.fell(player, mark, !items.isEmpty());
		if (!ground) {
			SaltService.set(player, 0);
		}
		// the stone rises once the body has turned to smoke, at the end of the death scene
		PENDING.add(new Stone(level, pos, player.getStringUUID(), player.getPlainTextName(), salt, serial, items, STONE_DELAY));
		save(level.getServer());
	}

	/**
	 * A stone whose block was replaced while it still held something: it rises again, on the nearest free spot, as soon
	 * as the block that replaced it has settled.
	 */
	public static void raiseAgain(final ServerLevel level, final BlockPos pos, final String owner, final String name, final int salt,
		final int serial, final List<Kept> items) {
		PENDING.add(new Stone(level, pos.immutable(), owner, name, salt, serial, List.copyOf(items), 1));
		save(level.getServer());
	}

	/** Ticks from death to the gravestone: the length of the client's death scene, to the smoke. */
	public static final int STONE_DELAY = 70;

	private record Stone(ServerLevel level, BlockPos pos, String owner, String name, int salt, int serial, List<Kept> items, int ticks) {
		Waiting saved() {
			return new Waiting(this.level.dimension(), this.pos, this.owner, this.name, this.salt, this.serial, this.items);
		}
	}

	private static final List<Stone> PENDING = new ArrayList<>();

	/** Called every server tick: raises the stones whose time has come. */
	public static void tick(final MinecraftServer server) {
		boolean changed = false;
		for (int i = PENDING.size() - 1; i >= 0; i--) {
			Stone stone = PENDING.get(i);
			if (stone.ticks() > 0) {
				PENDING.set(i, new Stone(stone.level(), stone.pos(), stone.owner(), stone.name(), stone.salt(), stone.serial(), stone.items(), stone.ticks() - 1));
				continue;
			}
			PENDING.remove(i);
			if (place(stone)) {
				changed = true;
			} else {
				// nowhere at all to stand yet (the column is full to the sky); try again in a second
				PENDING.add(new Stone(stone.level(), stone.pos(), stone.owner(), stone.name(), stone.salt(), stone.serial(), stone.items(), RETRY));
			}
		}
		if (changed) {
			save(server);
		}
	}

	private static final int RETRY = 20;

	/**
	 * Raises the pending stones at once: for tests and photo scenes that cannot wait, and when
	 * the server stops. One that still cannot stand stays saved for the next start.
	 */
	public static void placeNow() {
		MinecraftServer server = PENDING.isEmpty() ? null : PENDING.getFirst().level().getServer();
		PENDING.removeIf(ResidueService::place);
		if (server != null) {
			save(server);
		}
	}

	/** Writes the stones still to rise into the world's save. */
	private static void save(final MinecraftServer server) {
		ServerLevel overworld = server.overworld();
		if (PENDING.isEmpty()) {
			overworld.removeAttached(WAITING);
		} else {
			overworld.setAttached(WAITING, PENDING.stream().map(Stone::saved).toList());
		}
	}

	/** As the server starts: the stones that were still to rise when it last went down rise now. */
	public static void restore(final MinecraftServer server) {
		List<Waiting> saved = server.overworld().getAttachedOrElse(WAITING, List.of());
		for (Waiting waiting : saved) {
			ServerLevel level = server.getLevel(waiting.dimension());
			if (level == null) {
				level = server.overworld();
			}
			Stone stone = new Stone(level, waiting.pos(), waiting.owner(), waiting.name(), waiting.salt(), waiting.serial(), waiting.items(), 0);
			if (PENDING.stream().noneMatch(p -> p.owner().equals(stone.owner()) && p.serial() == stone.serial())) {
				PENDING.add(stone);
			}
		}
	}

	/** For tests: while set, no stone can stand anywhere (to see one wait through a server stopping). */
	public static boolean holdForTest;

	/**
	 * Raises one stone. The spot was chosen at death; if something has been put there since,
	 * a new spot is found and the owner's map mark follows it. Never replaces a solid block or
	 * one holding contents. Returns false only when there is nowhere at all to stand.
	 */
	private static boolean place(final Stone stone) {
		if (holdForTest) {
			return false;
		}
		ServerLevel level = stone.level();
		BlockPos pos = stone.pos();
		if (!canHold(level, pos)) {
			BlockPos moved = findSpot(level, pos);
			if (!canHold(level, moved)) {
				moved = climb(level, pos);
			}
			if (moved == null || !canHold(level, moved) && !canDrown(level, moved)) {
				moved = canDrown(level, pos) ? pos : null;
			}
			if (moved == null) {
				return false;
			}
			pos = moved;
			if (!pos.equals(stone.pos())) {
				moveMark(level, stone, pos);
			}
		}
		level.setBlockAndUpdate(pos, MistinnBlocks.GRAVESTONE.defaultBlockState());
		if (level.getBlockEntity(pos) instanceof GravestoneBlockEntity entity) {
			entity.fill(stone.owner(), stone.name(), stone.salt(), stone.serial(), stone.items());
		}
		level.playSound(null, pos, MistinnSounds.RESIDUE_FORM, SoundSource.PLAYERS, 1.0F, 1.0F);
		level.sendParticles(ParticleTypes.WHITE_SMOKE, pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5, 40, 0.3, 0.6, 0.3, 0.02);
		return true;
	}

	/** The first spot above {@code from}, in its own column, that can hold a stone (for a death in deep lava or water). */
	private static BlockPos climb(final ServerLevel level, final BlockPos from) {
		int top = Math.min(level.getMaxY() - 1, from.getY() + CLIMB);
		for (int y = from.getY() + 1; y <= top; y++) {
			BlockPos up = from.atY(y);
			if (canHold(level, up)) {
				return up;
			}
		}
		return null;
	}

	/** Points the owner's map mark at the stone's new spot, if it still marks this stone. */
	private static void moveMark(final ServerLevel level, final Stone stone, final BlockPos pos) {
		ServerPlayer owner = level.getServer().getPlayerList().getPlayer(UUID.fromString(stone.owner()));
		if (owner == null) {
			return;
		}
		OldStones.moved(owner, stone.serial(), GlobalPos.of(level.dimension(), pos));
		DeathMark mark = owner.getAttached(MistinnAttachments.DEATH_MARK);
		if (mark != null && mark.serial() == stone.serial()) {
			owner.setAttached(MistinnAttachments.DEATH_MARK, new DeathMark(GlobalPos.of(level.dimension(), pos), mark.serial(), mark.salt()));
		}
	}

	/**
	 * The hunter uses a gravestone. Only its owner can take the salt back, only alive (not from the death screen, with
	 * the respawn still to come), and only from the newest stone; any other stone of theirs has faded and crumbles.
	 * Returns true when the stone was handled.
	 */
	public static boolean open(final ServerPlayer player, final BlockPos pos) {
		ServerLevel level = player.level();
		if (!(level.getBlockEntity(pos) instanceof GravestoneBlockEntity stone)) {
			return false;
		}
		if (!player.isAlive() || player.isSpectator()) {
			return true;
		}
		boolean owner = stone.owner().equals(player.getStringUUID());
		if (!owner) {
			if (player.isCreative() && player.isShiftKeyDown()) {
				crumble(level, pos);
				return true;
			}
			player.sendSystemMessage(Component.translatable("message.mistinn.residue.not_yours", stone.ownerName()), true);
			return true;
		}

		DeathMark mark = player.getAttached(MistinnAttachments.DEATH_MARK);
		boolean newest = mark != null && mark.serial() == stone.serial();
		OldStones.gone(player, stone.serial());
		if (newest) {
			// the stone is emptied and gone before anything is handed back: nothing can be taken from it twice
			int salt = stone.salt();
			List<Kept> items = List.copyOf(stone.items());
			stone.fill(stone.owner(), stone.ownerName(), 0, stone.serial(), List.of());
			level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
			player.removeAttached(MistinnAttachments.DEATH_MARK);
			SaltService.add(player, salt);
			int things = giveBack(player, items);
			level.playSound(null, pos, MistinnSounds.RESIDUE_RECOVER, SoundSource.PLAYERS, 1.0F, 1.0F);
			level.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5, 30, 0.3, 0.5, 0.3, 0.06);
			player.sendSystemMessage(things > 0
				? Component.translatable("message.mistinn.residue.recovered_items", salt, things)
				: Component.translatable("message.mistinn.residue.recovered", salt), true);
			life.shizune.mistinn.achievement.AchievementService.grant(player, life.shizune.mistinn.achievement.Achievement.RESIDUE);
		} else {
			boolean things = !stone.items().isEmpty();
			crumble(level, pos);
			player.sendSystemMessage(Component.translatable(things ? "message.mistinn.residue.faded_items" : "message.mistinn.residue.faded"), true);
		}
		return true;
	}

	/**
	 * Gives a hunter back what their stone kept: worn pieces first (so the rig and backpack are
	 * there again for what goes into them), each to the slot it came from when that is free;
	 * the rest into the grid or any free slot, and what still does not fit at their feet.
	 * Returns how many stacks were given back.
	 */
	public static int giveBack(final ServerPlayer player, final List<Kept> items) {
		Inventory inventory = player.getInventory();
		List<ItemStack> loose = new ArrayList<>();
		for (Kept kept : items) {
			ItemStack stack = kept.stack().copy();
			GridInventory grid = GridService.get(player);
			boolean placed = switch (kept.where()) {
				case Kept.MASK -> {
					boolean free = grid.mask().isEmpty() && GridWear.fitsFace(grid, stack, false);
					if (free) {
						GridService.set(player, grid.withMask(stack));
					}
					yield free;
				}
				case Kept.MOUTH -> {
					boolean free = grid.mouth().isEmpty() && GridWear.fitsFace(grid, stack, true);
					if (free) {
						GridService.set(player, grid.withMouth(stack));
					}
					yield free;
				}
				case Kept.BELT -> {
					boolean free = grid.belt().isEmpty() && GridInventory.fitsBelt(stack);
					if (free) {
						GridService.set(player, grid.withBelt(stack));
					}
					yield free;
				}
				case Kept.RIG -> {
					boolean free = grid.rig().isEmpty();
					if (free) {
						GridService.set(player, grid.withRig(stack));
					}
					yield free;
				}
				case Kept.BACKPACK -> {
					boolean free = grid.backpack().isEmpty();
					if (free) {
						GridService.set(player, grid.withBackpack(stack));
						GridService.applyWeight(player);
					}
					yield free;
				}
				case Kept.SLOT -> {
					boolean free = kept.index() >= 0 && kept.index() < inventory.getContainerSize() && inventory.getItem(kept.index()).isEmpty();
					if (free) {
						inventory.setItem(kept.index(), stack);
					}
					yield free;
				}
				default -> false;
			};
			if (!placed) {
				loose.add(stack);
			}
		}
		for (ItemStack stack : loose) {
			GridService.insert(player, stack);
			if (!stack.isEmpty() && !inventory.add(stack)) {
				player.drop(stack, false, net.minecraft.util.Prediction.SERVER_ONLY);
			}
		}
		// a gravestone from before bags could not hold bags may give one back inside another
		GridService.unnest(player);
		player.containerMenu.broadcastChanges();
		return items.size();
	}

	/** An old or foreign stone breaks: its salt is lost, its things spill where it stood. */
	private static void crumble(final ServerLevel level, final BlockPos pos) {
		if (level.getBlockEntity(pos) instanceof GravestoneBlockEntity stone) {
			List<Kept> items = List.copyOf(stone.items());
			stone.fill(stone.owner(), stone.ownerName(), 0, stone.serial(), List.of());
			for (Kept kept : items) {
				Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, kept.stack().copy());
			}
		}
		level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
		level.sendParticles(ParticleTypes.ASH, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 20, 0.3, 0.3, 0.3, 0.01);
	}

	/**
	 * Where the gravestone goes: the death spot if it is free, otherwise the nearest free spot
	 * around it, and for a fall into the void the top of the nearest column with ground in it.
	 */
	public static BlockPos findSpot(final ServerLevel level, final BlockPos death) {
		int minY = level.getMinY() + 1;
		int maxY = level.getMaxY() - 1;
		BlockPos start = death;
		if (death.getY() < minY || death.getY() > maxY) {
			start = ground(level, death, minY, maxY);
		}
		for (int r = 0; r <= SEARCH_RADIUS; r++) {
			for (int dy = 0; dy <= SEARCH_RADIUS; dy++) {
				for (int sign : new int[] {1, -1}) {
					for (int dx = -r; dx <= r; dx++) {
						for (int dz = -r; dz <= r; dz++) {
							if (Math.max(Math.abs(dx), Math.abs(dz)) != r) {
								continue;
							}
							BlockPos candidate = start.offset(dx, dy * sign, dz);
							if (candidate.getY() >= minY && candidate.getY() <= maxY && canHold(level, candidate)) {
								return candidate;
							}
						}
					}
				}
			}
		}
		return start;
	}

	/** How far from a fall into the void the nearest ground is looked for. */
	private static final int VOID_REACH = 64;

	/**
	 * Where a stone for a hunter who fell out of the world starts looking: the top of their column, or, when that column
	 * has nothing in it at all (the End's void, an island's edge), the top of the nearest column within reach that does,
	 * so the stone stands on ground a hunter can walk to rather than hanging over nothing.
	 */
	private static BlockPos ground(final ServerLevel level, final BlockPos death, final int minY, final int maxY) {
		for (int r = 0; r <= VOID_REACH; r += r < 8 ? 1 : 4) {
			for (int dx = -r; dx <= r; dx += Math.max(1, r / 8)) {
				for (int dz = -r; dz <= r; dz += Math.max(1, r / 8)) {
					if (Math.max(Math.abs(dx), Math.abs(dz)) != r) {
						continue;
					}
					int x = death.getX() + dx;
					int z = death.getZ() + dz;
					int surface = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
					if (surface > minY) {
						return new BlockPos(x, Math.min(surface, maxY), z);
					}
				}
			}
		}
		return new BlockPos(death.getX(), minY, death.getZ());
	}

	private static boolean canHold(final ServerLevel level, final BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		return (state.isAir() || state.canBeReplaced()) && level.getBlockEntity(pos) == null && !state.getFluidState().is(net.minecraft.tags.FluidTags.LAVA);
	}

	/** The last resort: a block of liquid (lava too) that a stone may stand in rather than nowhere. */
	private static boolean canDrown(final ServerLevel level, final BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		return state.getBlock() instanceof LiquidBlock && level.getBlockEntity(pos) == null
			&& pos.getY() > level.getMinY() && pos.getY() < level.getMaxY();
	}
}
