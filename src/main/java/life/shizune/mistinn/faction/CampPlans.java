package life.shizune.mistinn.faction;

import life.shizune.mistinn.Mistinn;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.BannerBlock;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * How each faction's camp is laid out round its fire: the bandits' two tents and logs to sit on, the 窳民's grey tents and a target to
 * shoot at, the station's canopy over its crates. Only on bare ground as the land made it, level enough and with nothing in the way;
 * what grew there goes, and nothing else.
 */
final class CampPlans {
	/** How far from the fire a camp reaches, and how much its ground may rise or fall from there. */
	static final int REACH = 6;
	private static final int SLOPE = 1;
	private static final int FLAGS = Block.UPDATE_ALL;

	private CampPlans() {
	}

	/** The faction's own store of what is in the barrel. */
	static ResourceKey<LootTable> loot(final Faction faction) {
		return ResourceKey.create(Registries.LOOT_TABLE, Mistinn.id("chests/camp_" + faction.id));
	}

	/** Whether these keep camps: the villagers have villages, and what comes out of the rifts wants no fire. */
	static boolean camps(final Faction faction) {
		return faction == Faction.BANDIT || faction == Faction.ILLAGER || faction == Faction.STATION;
	}

	/** Whether there is room for a camp here: level, dry, bare, and as the land made it. */
	static boolean room(final ServerLevel level, final BlockPos fire) {
		for (int dx = -REACH; dx <= REACH; dx++) {
			for (int dz = -REACH; dz <= REACH; dz++) {
				int x = fire.getX() + dx;
				int z = fire.getZ() + dz;
				if (dx * dx + dz * dz > REACH * REACH) {
					continue;
				}
				if (!level.hasChunk(x >> 4, z >> 4)) {
					return false;
				}
				BlockPos at = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z), z);
				if (Math.abs(at.getY() - fire.getY()) > SLOPE || !BandGround.natural(level.getBlockState(at.below())) || !level.getFluidState(at).isEmpty()
					|| !level.getBlockState(at).canBeReplaced()) {
					return false;
				}
			}
		}
		return true;
	}

	/** Lays the camp out, turned one of four ways. */
	static void build(final ServerLevel level, final Camp camp, final int quarter) {
		Site site = new Site(level, camp.fire(), quarter);
		site.put(0, 0, Blocks.CAMPFIRE.defaultBlockState());
		switch (camp.whose()) {
			case BANDIT -> bandits(site);
			case ILLAGER -> illagers(site);
			default -> station(site);
		}
		BlockPos store = site.put(3, -3, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP));
		RandomizableContainer.setBlockEntityLootTable(level, level.getRandom(), store, loot(camp.whose()));
	}

	/** Whether a camp's fire still stands. */
	static boolean stands(final ServerLevel level, final Camp camp) {
		return level.getBlockState(camp.fire()).is(Blocks.CAMPFIRE);
	}

	/** Lights the fire, or puts it out. */
	static void light(final ServerLevel level, final Camp camp, final boolean lit) {
		BlockState fire = level.getBlockState(camp.fire());
		if (fire.is(Blocks.CAMPFIRE) && fire.getValue(CampfireBlock.LIT) != lit) {
			level.setBlock(camp.fire(), fire.setValue(CampfireBlock.LIT, lit), FLAGS);
		}
	}

	/** Those who move into a camp again bring something with them: its barrel, if it is there and has been emptied. */
	static void restock(final ServerLevel level, final Camp camp) {
		for (BlockPos at : BlockPos.betweenClosed(camp.fire().offset(-REACH, -2, -REACH), camp.fire().offset(REACH, 2, REACH))) {
			if (level.getBlockEntity(at) instanceof BarrelBlockEntity barrel && barrel.getLootTable() == null && barrel.isEmpty()) {
				barrel.setLootTable(loot(camp.whose()), level.getRandom().nextLong());
				barrel.setChanged();
				return;
			}
		}
	}

	private static void bandits(final Site site) {
		site.trodden(3);
		site.tent(-4, 0, true, DyeColor.BROWN);
		site.tent(0, -4, false, DyeColor.RED);
		BlockState log = Blocks.SPRUCE_LOG.defaultBlockState();
		site.put(0, 2, site.lying(log, true));
		site.put(1, 2, site.lying(log, true));
		site.put(2, 0, site.lying(log, false));
		site.put(4, 2, Blocks.BANNER.pick(DyeColor.RED).defaultBlockState().setValue(BannerBlock.ROTATION, 4));
	}

	private static void illagers(final Site site) {
		site.trodden(2);
		site.tent(-4, 0, true, DyeColor.GRAY);
		site.tent(0, 4, false, DyeColor.GRAY);
		site.post(3, 1, Blocks.DARK_OAK_FENCE.defaultBlockState(), Blocks.LANTERN.defaultBlockState());
		site.stack(4, -1, Blocks.HAY_BLOCK.defaultBlockState(), Blocks.TARGET.defaultBlockState());
		site.put(-2, -3, Blocks.BANNER.pick(DyeColor.GRAY).defaultBlockState().setValue(BannerBlock.ROTATION, 12));
	}

	private static void station(final Site site) {
		site.canopy(-4, 0, DyeColor.ORANGE);
		// nothing of the facility's own: that cannot be broken, and a camp is not there for good
		site.stack(3, 1, Blocks.SMITHING_TABLE.defaultBlockState(), Blocks.LANTERN.defaultBlockState());
		site.put(3, 2, Blocks.STONECUTTER.defaultBlockState());
		site.stack(0, 4, Blocks.CARTOGRAPHY_TABLE.defaultBlockState(), Blocks.LIGHTNING_ROD.weathering().unaffected().defaultBlockState());
		site.tent(0, -4, false, DyeColor.WHITE);
	}

	/** The ground of one camp, its own directions turned to the land's. */
	private record Site(ServerLevel level, BlockPos fire, int quarter) {
		private BlockPos column(final int dx, final int dz) {
			int x = this.quarter == 0 ? dx : this.quarter == 1 ? -dz : this.quarter == 2 ? -dx : dz;
			int z = this.quarter == 0 ? dz : this.quarter == 1 ? dx : this.quarter == 2 ? -dz : -dx;
			return this.fire.offset(x, 0, z);
		}

		private Direction turned(final Direction way) {
			Direction now = way;
			for (int i = 0; i < this.quarter; i++) {
				now = now.getClockWise();
			}
			return now;
		}

		/** The first free block over the ground in this column. */
		private BlockPos top(final int dx, final int dz) {
			BlockPos column = this.column(dx, dz);
			return column.atY(this.level.getHeight(Heightmap.Types.MOTION_BLOCKING, column.getX(), column.getZ()));
		}

		private void set(final BlockPos at, final BlockState state) {
			this.level.setBlock(at, state, FLAGS);
		}

		BlockPos put(final int dx, final int dz, final BlockState state) {
			BlockPos at = this.top(dx, dz);
			this.set(at, state);
			return at;
		}

		void stack(final int dx, final int dz, final BlockState under, final BlockState over) {
			this.set(this.put(dx, dz, under).above(), over);
		}

		void post(final int dx, final int dz, final BlockState fence, final BlockState over) {
			BlockPos foot = this.put(dx, dz, fence);
			this.set(foot.above(), fence);
			this.set(foot.above(2), over);
		}

		/** A log on its side, along the camp's own east and west, or across it. */
		BlockState lying(final BlockState log, final boolean along) {
			return log.setValue(RotatedPillarBlock.AXIS, along == (this.quarter % 2 == 0) ? Direction.Axis.X : Direction.Axis.Z);
		}

		/** Bare earth where people have walked round the fire. */
		void trodden(final int reach) {
			for (int dx = -reach; dx <= reach; dx++) {
				for (int dz = -reach; dz <= reach; dz++) {
					BlockPos ground = this.top(dx, dz).below();
					if (dx * dx + dz * dz <= reach * reach && this.level.getRandom().nextInt(3) > 0 && this.level.getBlockState(ground).is(Blocks.GRASS_BLOCK)) {
						if (this.level.getBlockState(ground.above()).canBeReplaced()) {
							this.set(ground.above(), Blocks.AIR.defaultBlockState());
						}
						this.set(ground, Blocks.COARSE_DIRT.defaultBlockState());
					}
				}
			}
		}

		/** The height everything built at once stands on: the highest ground under it, the rest made up with earth. */
		private int level(final int x, final int z, final int out) {
			int y = Integer.MIN_VALUE;
			for (int dx = -out; dx <= out; dx++) {
				for (int dz = -out; dz <= out; dz++) {
					y = Math.max(y, this.top(x + dx, z + dz).getY());
				}
			}
			for (int dx = -out; dx <= out; dx++) {
				for (int dz = -out; dz <= out; dz++) {
					for (BlockPos at = this.top(x + dx, z + dz); at.getY() < y; at = at.above()) {
						this.set(at, Blocks.COARSE_DIRT.defaultBlockState());
					}
					this.set(this.column(x + dx, z + dz).atY(y), Blocks.AIR.defaultBlockState());
				}
			}
			return y;
		}

		/** A low tent three blocks long, open towards the fire: along the camp's own east and west, or across. */
		void tent(final int x, final int z, final boolean along, final DyeColor colour) {
			int y = this.level(x, z, 1);
			for (int i = -1; i <= 1; i++) {
				for (int side = -1; side <= 1; side++) {
					int dx = along ? i : side;
					int dz = along ? side : i;
					BlockPos at = this.column(x + dx, z + dz).atY(y);
					if (side == 0) {
						this.set(at, Blocks.CARPET.pick(colour).defaultBlockState());
						this.set(at.above(), Blocks.WOOL_SLAB.pick(colour).defaultBlockState());
						continue;
					}
					// each side leans in to the ridge
					Direction in = along ? side < 0 ? Direction.SOUTH : Direction.NORTH : side < 0 ? Direction.EAST : Direction.WEST;
					this.set(at, Blocks.WOOL_STAIRS.pick(colour).defaultBlockState().setValue(StairBlock.FACING, this.turned(in)));
				}
			}
		}

		/** A cloth roof on four posts, with crates under it. */
		void canopy(final int x, final int z, final DyeColor colour) {
			int y = this.level(x, z, 1);
			for (int dx = -1; dx <= 1; dx++) {
				for (int dz = -1; dz <= 1; dz++) {
					BlockPos at = this.column(x + dx, z + dz).atY(y);
					if (dx != 0 && dz != 0) {
						this.set(at, Blocks.IRON_BARS.defaultBlockState());
						this.set(at.above(), Blocks.IRON_BARS.defaultBlockState());
					}
					this.set(at.above(2), Blocks.WOOL_SLAB.pick((dx + dz) % 2 == 0 ? colour : DyeColor.WHITE).defaultBlockState());
				}
			}
			this.set(this.column(x - 1, z).atY(y), Blocks.LOOM.defaultBlockState());
		}
	}
}
