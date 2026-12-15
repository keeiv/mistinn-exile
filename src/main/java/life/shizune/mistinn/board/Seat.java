package life.shizune.mistinn.board;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.duel.DuelKit;
import life.shizune.mistinn.grid.GridInventory;
import life.shizune.mistinn.grid.GridService;
import life.shizune.mistinn.net.Synced;
import life.shizune.mistinn.skill.SkillService;
import life.shizune.mistinn.story.StoryProgress;
import life.shizune.mistinn.story.StoryService;
import life.shizune.mistinn.supply.SupplyService;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * What a hunter leaves at the door when they sit down to the board: all of themselves as they were, written down
 * whole (what they carried, every pocket of it, the state of their body, what they had eaten, where they stood), so
 * that getting up puts every bit of it back. It is kept on the hunter and outlasts a closed world, so whichever way
 * the game ends for them, they are handed back what they came with.
 */
public record Seat(CompoundTag whole, ResourceKey<Level> from) {
	public static final Codec<Seat> CODEC = RecordCodecBuilder.create(i -> i.group(
		CompoundTag.CODEC.fieldOf("whole").forGetter(Seat::whole),
		Level.RESOURCE_KEY_CODEC.fieldOf("from").forGetter(Seat::from)
	).apply(i, Seat::new));

	/** Kept across sessions, and through anything that would make the hunter anew. */
	public static final AttachmentType<Seat> SEAT = AttachmentRegistry.<Seat>builder()
		.persistent(CODEC)
		.copyOnDeath()
		.buildAndRegister(Mistinn.id("board_seat"));

	private static final Logger LOGGER = LoggerFactory.getLogger("mistinn/board");

	/** Loads the class: the seat is kept from the first day. */
	static void init() {
	}

	/** Whether this hunter is sat at the board (or was, and has not been handed their things back yet). */
	public static boolean taken(final ServerPlayer player) {
		return player.hasAttached(SEAT);
	}

	/**
	 * Writes the hunter down as they are and empties their hands for the game. Does nothing for one already sat:
	 * what was written first is what they get back.
	 */
	static boolean take(final ServerPlayer player) {
		if (taken(player)) {
			return false;
		}
		player.stopRiding();
		player.closeContainer();
		CompoundTag whole;
		try (ProblemReporter.ScopedCollector reporter = new ProblemReporter.ScopedCollector(player.problemPath(), LOGGER)) {
			TagValueOutput output = TagValueOutput.createWithContext(reporter, player.registryAccess());
			player.saveWithoutId(output);
			whole = output.buildResult();
		}
		player.setAttached(SEAT, new Seat(whole, player.level().dimension()));
		player.getInventory().clearContent();
		player.containerMenu.setCarried(ItemStack.EMPTY);
		GridService.set(player, GridInventory.EMPTY);
		DuelKit.mend(player);
		GridService.applyWeight(player);
		player.inventoryMenu.broadcastChanges();
		return true;
	}

	/**
	 * Hands the hunter back everything written down when they sat, and stands them where they stood. The seat is
	 * only let go of once all of it is back: if anything goes wrong it is kept, and tried again the next time.
	 */
	static boolean give(final ServerPlayer player) {
		Seat seat = player.getAttached(SEAT);
		if (seat == null) {
			return false;
		}
		MinecraftServer server = player.level().getServer();
		// what the station has under way for the hunter went on while they played (a crate already falling lands
		// while they sit), so it is kept as it is now, not put back as it was
		SupplyService.Order order = player.getAttached(SupplyService.ORDER);
		SupplyService.Drop drop = player.getAttached(SupplyService.DROP);
		// and so is the story: whatever the team reached while they sat is theirs, not taken back by the hand-back
		StoryProgress story = player.getAttached(StoryService.PROGRESS);
		// and what their own client was last told of each kind it sees, so that whatever the hand-back takes away is told too
		Map<AttachmentType<?>, Object> told = new HashMap<>();
		for (Synced.Kind<?> kind : Synced.kinds()) {
			Object value = player.getAttached(kind.type());
			if (value != null) {
				told.put(kind.type(), value);
			}
		}
		try (ProblemReporter.ScopedCollector reporter = new ProblemReporter.ScopedCollector(player.problemPath(), LOGGER)) {
			player.stopRiding();
			player.closeContainer();
			player.containerMenu.setCarried(ItemStack.EMPTY);
			player.removeAllEffects();
			player.clearFire();
			player.load(TagValueInput.create(reporter, player.registryAccess(), seat.whole()));
		} catch (RuntimeException failure) {
			// what was written stays written: better a hunter kept waiting than one handed half their things
			player.setAttached(SEAT, seat);
			LOGGER.error("A hunter could not be handed back what they sat down with; the seat is kept", failure);
			return false;
		}
		player.removeAttached(SEAT);
		keep(player, SupplyService.ORDER, order);
		keep(player, SupplyService.DROP, drop);
		keep(player, StoryService.PROGRESS, story);
		player.setDeltaMovement(0.0, 0.0, 0.0);
		player.fallDistance = 0.0;
		ServerLevel home = server.getLevel(seat.from());
		if (home == null) {
			home = server.overworld();
		}
		player.teleportTo(home, player.getX(), player.getY(), player.getZ(), Set.of(), player.getYRot(), player.getXRot(), true);
		player.onUpdateAbilities();
		player.inventoryMenu.broadcastFullState();
		// the rig on their back is shown from their own pockets again, not the board's
		GridService.showWorn(player, GridService.get(player));
		for (Synced.Kind<?> kind : Synced.kinds()) {
			tell(player, kind.type(), told.get(kind.type()));
		}
		GridService.applyWeight(player);
		// what the body and the skills lay on the hunter is never written down, only worked out from them: worked out again
		BodyService.applyPenalties(player, BodyService.get(player));
		SkillService.refresh(player);
		return true;
	}

	private static <A> void keep(final ServerPlayer player, final AttachmentType<A> type, final @Nullable A value) {
		if (value == null) {
			player.removeAttached(type);
		} else {
			player.setAttached(type, value);
		}
	}

	/**
	 * What was put back went in without a word to the hunter's own client: each kind it sees is told again, and a kind
	 * the hand-back took away (it was written on them during the game, and is gone with it) is told to be gone.
	 */
	@SuppressWarnings("unchecked")
	private static <A> void tell(final ServerPlayer player, final AttachmentType<A> type, final @Nullable Object before) {
		A value = player.getAttached(type);
		if (value != null) {
			player.removeAttached(type);
			player.setAttached(type, value);
		} else if (before != null) {
			player.setAttached(type, (A) before);
			player.removeAttached(type);
		}
	}
}
