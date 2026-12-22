package life.shizune.mistinn.cunning;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.Mistinn;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;

/**
 * 碎石: the blocks the walking dead set down are theirs only for a while. Each crumbles away half a minute after it was
 * laid, and one a hunter breaks first gives nothing: the dead are no quarry. They are written down with the level, so a
 * world put away and taken out again still clears them; one in ground nobody is near crumbles when someone comes back.
 */
public final class Laid {
	/** Ticks a laid block stands. */
	public static final int STANDS = 600;
	/** The most laid blocks a level keeps track of, those in ground not loaded now among them; the oldest are let go past it, and stand for good. */
	public static final int MOST = 4096;

	/** A block laid by the dead: where, and the game time it crumbles. */
	public record Stone(BlockPos pos, long until) {
		public static final Codec<Stone> CODEC = RecordCodecBuilder.create(i -> i.group(
			BlockPos.CODEC.fieldOf("pos").forGetter(Stone::pos),
			Codec.LONG.fieldOf("until").forGetter(Stone::until)
		).apply(i, Stone::new));
	}

	public static final AttachmentType<List<Stone>> LAID = AttachmentRegistry.<List<Stone>>create(Mistinn.id("cunning_laid"), builder -> builder
		.persistent(Stone.CODEC.listOf()));

	private Laid() {
	}

	public static void register() {
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.getGameTime() % 20 == 0) {
				crumble(level, false);
			}
		});
		PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, entity) -> {
			if (world instanceof ServerLevel level && laid(level, pos)) {
				forget(level, pos);
				// a hunter's own block set down where one of theirs once stood breaks as any other, and gives itself back
				if (!Arming.laidBlock(state.getBlock()) || level.getBlockEntity(pos) != null) {
					return true;
				}
				// broken before it crumbled: it falls apart in the hand and leaves nothing
				level.levelEvent(2001, pos, Block.getId(state));
				level.removeBlock(pos, false);
				return false;
			}
			return true;
		});
	}

	/** Writes down a block just laid. */
	public static void add(final ServerLevel level, final BlockPos pos) {
		List<Stone> laid = new ArrayList<>(level.getAttachedOrElse(LAID, List.of()));
		laid.add(new Stone(pos.immutable(), level.getGameTime() + STANDS));
		while (laid.size() > MOST) {
			laid.removeFirst();
		}
		level.setAttached(LAID, laid);
	}

	/** Whether the block here was laid by the dead and has not crumbled yet. */
	public static boolean laid(final ServerLevel level, final BlockPos pos) {
		for (Stone stone : level.getAttachedOrElse(LAID, List.<Stone>of())) {
			if (stone.pos().equals(pos)) {
				return true;
			}
		}
		return false;
	}

	private static void forget(final ServerLevel level, final BlockPos pos) {
		List<Stone> laid = new ArrayList<>(level.getAttachedOrElse(LAID, List.of()));
		if (laid.removeIf(stone -> stone.pos().equals(pos))) {
			level.setAttached(LAID, laid);
		}
	}

	/** Crumbles every laid block whose time has come (or every one, for {@code all}) in ground that is loaded. */
	public static void crumble(final ServerLevel level, final boolean all) {
		List<Stone> laid = level.getAttached(LAID);
		if (laid == null || laid.isEmpty()) {
			return;
		}
		long now = level.getGameTime();
		List<Stone> left = new ArrayList<>();
		for (Stone stone : laid) {
			if (!level.isLoaded(stone.pos())) {
				left.add(stone);
				continue;
			}
			if (!Arming.laidBlock(level.getBlockState(stone.pos()).getBlock())) {
				// already gone (blown apart, washed out): forgotten, so a block put there since is left alone
				continue;
			}
			if (!(all || now >= stone.until())) {
				left.add(stone);
				continue;
			}
			level.destroyBlock(stone.pos(), false);
		}
		if (left.isEmpty()) {
			level.removeAttached(LAID);
		} else if (left.size() != laid.size()) {
			level.setAttached(LAID, left);
		}
	}
}
