package life.shizune.mistinn.training;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import life.shizune.mistinn.world.Builder;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import static life.shizune.mistinn.training.StationMap.HIGH;
import static life.shizune.mistinn.training.StationMap.MID;
import static life.shizune.mistinn.training.StationParts.BEAM;
import static life.shizune.mistinn.training.StationParts.SEA_FLOOR;
import static life.shizune.mistinn.training.StationParts.WATERLINE;

/** Bring an existing station up to the wider course without resetting the hunter or their kit. */
final class StationRefit {
	private StationRefit() {
	}

	static void rebuild(final ServerLevel level, final Builder b) {
		Map<BlockPos, BlockState> fixtures = new HashMap<>();
		for (BlockPos lamp : TrainingLesson.LAMP_POSITIONS) {
			fixtures.put(lamp, level.getBlockState(lamp));
		}
		fixtures.put(TrainingLesson.RADIO.target, level.getBlockState(TrainingLesson.RADIO.target));
		BlockPos lectern = new BlockPos(43, 77, -74);
		fixtures.put(lectern, level.getBlockState(lectern));
		Map<BlockPos, List<ItemStack>> stores = new HashMap<>();
		// the whole counter is rebuilt, including its barrels on either side of the kit chest
		for (int x = 1; x <= 10; x++) {
			if (x != 3) {
				save(level, new BlockPos(x, 65, 6), 0, stores);
			}
		}
		// the jetty rail is laid before its barrel is put back
		save(level, new BlockPos(13, 65, -10), 0, stores);
		// the three stalls move two squares east, so one old and new barrel overlap in each
		for (int z : new int[] {-28, -20, -12}) {
			for (int x = -25; x <= -23; x++) {
				save(level, new BlockPos(x, 77, z), 2, stores);
			}
		}
		clearOldWork(b);
		StationMap.build(b);
		fixtures.forEach((pos, state) -> {
			if (level.getBlockState(pos).is(state.getBlock())) {
				level.setBlockAndUpdate(pos, state);
			}
		});
		stores.forEach((pos, items) -> {
			if (level.getBlockEntity(pos) instanceof Container bin) {
				for (int i = 0; i < Math.min(items.size(), bin.getContainerSize()); i++) {
					bin.setItem(i, items.get(i));
				}
			}
		});
		level.setAttached(TrainingGround.REFIT, false);
	}

	private static void save(final ServerLevel level, final BlockPos pos, final int east, final Map<BlockPos, List<ItemStack>> stores) {
		if (level.getBlockEntity(pos) instanceof Container bin && !bin.isEmpty()) {
			List<ItemStack> items = new ArrayList<>();
			for (int i = 0; i < bin.getContainerSize(); i++) {
				items.add(bin.getItem(i).copy());
			}
			stores.put(pos.east(east), items);
			bin.clearContent();
		}
	}

	/** Only remove the old fixtures that would survive under or beside the new ones. */
	private static void clearOldWork(final Builder b) {
		// remove old piles where a widened span has new supports
		underDeck(b, -19, -8, -3, -1, 0);
		underDeck(b, -46, -36, -20, -1, MID - 1);
		underDeck(b, -8, -62, -8, -58, MID - 1);
		underDeck(b, 43, -28, 47, -25, MID - 1);
		underDeck(b, 25, -86, 54, -59, MID - 1);
		underDeck(b, -3, -90, -3, -86, MID - 1);
		underDeck(b, -33, -84, -33, -80, MID - 1);
		underDeck(b, -48, -115, -44, -97, HIGH - 1);
		// barracks table, landing rails and old stair sides
		b.clear(-26, 1, 16, -17, 2, 16);
		b.clear(-3, 1, -8, -3, 2, -1);
		b.clear(4, 1, 12, 4, 5, 12);
		for (int x : new int[] {8, 16}) {
			b.clear(x, MID + 1, -98, x, MID + 1, -98);
		}
		b.clear(-19, 1, -7, -8, MID + 1, -3);
		// market rails, stalls, sign and overhead string
		b.clear(-46, MID + 1, -33, -20, MID + 2, -32);
		b.clear(-26, MID + 1, -28, -22, MID + 4, -8);
		b.clear(-29, MID + 1, -14, -21, MID + 5, -14);
		b.clear(-24, MID + 1, -4, -21, MID + 4, -3);
		for (int x : new int[] {-36, -10}) {
			for (int z : new int[] {-62, -50}) {
				b.clear(x, MID + 1, z, x, MID + 4, z);
			}
		}
		// old workshop bridge, west archive rail, shelves across the new aisle and map table
		StationParts.gap(b, 43, -28, 47, -25, MID);
		StationParts.gap(b, 32, -86, 32, -60, MID);
		StationParts.gap(b, 32, -86, 54, -86, MID);
		StationParts.gap(b, 28, -86, 31, -82, MID);
		b.clear(36, MID + 1, -78, 39, MID + 4, -64);
		b.clear(43, MID + 1, -68, 44, MID + 2, -68);
		// cold stair, landing and the former single mast under the crane
		b.clear(-48, MID + 1, -110, -44, HIGH + 1, -97);
		StationParts.gap(b, -47, -115, -45, -111, HIGH);
		b.clear(-28, HIGH + 1, -119, -27, HIGH + 6, -118);
		// the old pod sides, their chains and number plate
		for (int x : new int[] {-29, -25}) {
			b.clear(x, HIGH + 1, -132, x, HIGH + 4, -125);
			b.clear(x, HIGH + 7, -129, x, HIGH + 23, -129);
		}
	}

	/** Only the beam under a former platform and the tuff-collared piles belong to it. */
	private static void underDeck(final Builder b, final int x0, final int z0, final int x1, final int z1, final int top) {
		for (int x = x0; x <= x1; x++) {
			for (int z = z0; z <= z1; z++) {
				if (b.get(x, SEA_FLOOR, z).is(BEAM) && b.get(x, WATERLINE, z).is(Blocks.TUFF)) {
					b.set(x, SEA_FLOOR, z, Blocks.GRAVEL);
					b.fill(x, SEA_FLOOR + 1, z, x, WATERLINE, z, Blocks.WATER);
				}
				for (int y = WATERLINE + 1; y <= top; y++) {
					if (b.get(x, y, z).is(BEAM)) {
						b.set(x, y, z, Blocks.AIR);
					}
				}
			}
		}
	}

	/** The old course put treatment before crafting. Finish a treatment in progress, then visit the pier once. */
	static void resume(final ServerPlayer player, final ServerLevel level) {
		if (!Boolean.FALSE.equals(level.getAttached(TrainingGround.REFIT))) {
			return;
		}
		TrainingLesson lesson = player.getAttached(TrainingService.LESSON);
		if (lesson == TrainingLesson.CRAFT || lesson != null && lesson.ordinal() >= TrainingLesson.TOURNIQUET.ordinal() && lesson.ordinal() <= TrainingLesson.REPAIR.ordinal()) {
			level.setAttached(TrainingGround.REFIT, true);
		} else {
			level.removeAttached(TrainingGround.REFIT);
		}
		if (player.level() == level && !level.noCollision(player, player.getBoundingBox())) {
			TrainingPod.move(player, level, TrainingGround.landing(player.position()));
		}
	}

	static TrainingLesson afterRepair(final ServerLevel level) {
		return level.getAttachedOrElse(TrainingGround.REFIT, false) ? TrainingLesson.BELT : TrainingLesson.SKILLS;
	}

	static TrainingLesson afterSnare(final ServerLevel level) {
		if (level.getAttachedOrElse(TrainingGround.REFIT, false)) {
			level.removeAttached(TrainingGround.REFIT);
			return TrainingLesson.SKILLS;
		}
		return TrainingLesson.TOURNIQUET;
	}
}
