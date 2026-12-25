package life.shizune.mistinn.still;

import java.util.List;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.registry.MistinnBlocks;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.entity.SignTextSlot;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;

/**
 * A plain of salt without an end, and on it a long room. It is in every world from the first day, and nothing in the
 * game says so: a command that names it is told there is no such place. Several hunters may be there at once without
 * meeting: each has a lane of their own.
 */
public final class StillGround {
	public static final ResourceKey<Level> KEY = ResourceKey.create(Registries.DIMENSION, Mistinn.id("____"));
	/** The first block of air over the salt. */
	public static final int FLOOR = 4;
	/** How long the room is, and how far apart its beds and its lanterns are. */
	public static final int LENGTH = 60;
	public static final int BEDS = 3;
	public static final int LAMPS = 12;
	/** Half the room's width, its walls left out. */
	public static final int HALF = 3;
	/** How many may be there at once, and how far each is from the next. */
	static final int LANES = 8;
	private static final int APART = 1024;
	/** How far along its lane the open plain is, away from the room. */
	private static final int OPEN = 600;
	/** No neighbours told, nothing dropped: the room is put down as it is. */
	private static final int QUIETLY = 2 | 16;

	private StillGround() {
	}

	/** Whether {@code level} is the plain. */
	public static boolean is(final Level level) {
		return level.dimension() == KEY;
	}

	/** Where the room begins, on this lane. */
	static BlockPos room(final int lane) {
		return new BlockPos(lane * APART, FLOOR, 0);
	}

	/** The middle of the open plain, on this lane. */
	static BlockPos open(final int lane) {
		return new BlockPos(lane * APART, FLOOR, OPEN);
	}

	/** Nothing lives there: whatever the rest of the world would send after a hunter is turned away. */
	static void keepOthersOut() {
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (is(level) && entity instanceof Mob) {
				entity.discard();
			}
		});
	}

	/** Puts the room up, if it has not been: beds down both sides, each under the same number, and a lantern every few steps. */
	static void build(final ServerLevel level, final int lane) {
		BlockPos at = room(lane);
		if (level.getBlockState(at.offset(0, 3, 0)).is(MistinnBlocks.FACILITY_DECK)) {
			return;
		}
		BlockState wall = MistinnBlocks.FACILITY_PANEL.defaultBlockState();
		for (int z = -1; z <= LENGTH; z++) {
			for (int x = -HALF - 1; x <= HALF + 1; x++) {
				level.setBlock(at.offset(x, -1, z), MistinnBlocks.FACILITY_DECK.defaultBlockState(), QUIETLY);
				level.setBlock(at.offset(x, 3, z), MistinnBlocks.FACILITY_DECK.defaultBlockState(), QUIETLY);
				boolean side = Math.abs(x) > HALF || z == -1 || z == LENGTH;
				for (int y = 0; y < 3; y++) {
					level.setBlock(at.offset(x, y, z), side ? wall : Blocks.AIR.defaultBlockState(), QUIETLY);
				}
			}
		}
		for (int z = 2; z < LENGTH - 1; z += BEDS) {
			bed(level, at.offset(-HALF, 0, z), Direction.WEST);
			bed(level, at.offset(HALF, 0, z), Direction.EAST);
		}
		for (int z = 4; z < LENGTH; z += LAMPS) {
			level.setBlock(at.offset(0, 2, z), Blocks.SOUL_LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true), QUIETLY);
		}
	}

	/** A made bed, its head to the wall, and over it the number. */
	private static void bed(final ServerLevel level, final BlockPos head, final Direction toWall) {
		BlockState bed = Blocks.BED.pick(DyeColor.GRAY).defaultBlockState().setValue(BedBlock.FACING, toWall);
		level.setBlock(head, bed.setValue(BedBlock.PART, BedPart.HEAD), QUIETLY);
		level.setBlock(head.relative(toWall.getOpposite()), bed.setValue(BedBlock.PART, BedPart.FOOT), QUIETLY);
		BlockPos over = head.above();
		level.setBlock(over, MistinnBlocks.MIST_PINE_WALL_SIGN.defaultBlockState().setValue(WallSignBlock.FACING, toWall.getOpposite()), QUIETLY);
		if (level.getBlockEntity(over) instanceof SignBlockEntity sign) {
			List<Component> lines = List.of(Component.empty(), Component.literal("3412"), Component.empty(), Component.empty());
			sign.setText(new SignText(lines, lines, DyeColor.BLACK, false), SignTextSlot.FRONT);
		}
	}
}
