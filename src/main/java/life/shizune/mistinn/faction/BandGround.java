package life.shizune.mistinn.faction;

import life.shizune.mistinn.terra.Settlements;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jspecify.annotations.Nullable;

/** Where the factions' bands ({@link Bands}) can set foot: what is ground to stand on, and whose places they keep off. */
public final class BandGround {
	/** How far from a hunter's bed or a homestead's hub they keep. */
	private static final double HOMES = 48.0;
	/** How many sections off a village's houses and work places those who would fight its people keep. */
	private static final int VILLAGE_SECTIONS = 2;
	/** And how many blocks off its outermost houses. */
	private static final double VILLAGE_ROUND = 24.0;

	private BandGround() {
	}

	/** Ground a band can stand on in this column: the land's own top, dry, with room over it; or null. */
	static @Nullable BlockPos ground(final ServerLevel level, final int x, final int z) {
		if (!level.hasChunk(x >> 4, z >> 4)) {
			return null;
		}
		BlockPos at = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
		BlockState floor = level.getBlockState(at.below());
		if (floor.is(BlockTags.PLANKS) || floor.is(BlockTags.SLABS) || floor.is(BlockTags.STAIRS) || floor.is(BlockTags.WOOL)
			|| !floor.is(Blocks.DIRT_PATH) && !floor.isFaceSturdy(level, at.below(), Direction.UP)) {
			// someone's roof or deck, or nothing to stand on
			return null;
		}
		return level.getFluidState(at).isEmpty() && level.getBlockState(at).getCollisionShape(level, at).isEmpty()
			&& level.getBlockState(at.above()).getCollisionShape(level, at.above()).isEmpty() ? at : null;
	}

	/** Whether this is ground as the land made it: earth, sand, stone, snow, and nothing anyone laid. */
	static boolean natural(final BlockState floor) {
		return floor.is(BlockTags.SUBSTRATE_OVERWORLD) || floor.is(BlockTags.SAND) || floor.is(BlockTags.BASE_STONE_OVERWORLD) || floor.is(BlockTags.SNOW)
			|| floor.is(BlockTags.BADLANDS_TERRACOTTA) || floor.is(Blocks.GRAVEL) || floor.is(Blocks.SANDSTONE);
	}

	/**
	 * Open ground round a hunter, between {@code near} and {@code far} off, out of everyone's way and everyone's home (and out of the
	 * villages, for a faction that would fight their people), and in this square if one is given; or null.
	 */
	static @Nullable BlockPos spot(final ServerLevel level, final ServerPlayer player, final double near, final double far, final @Nullable Hold in, final Faction faction) {
		RandomSource random = level.getRandom();
		for (int i = 0; i < 32; i++) {
			double angle = random.nextDouble() * Math.PI * 2.0;
			double out = near + random.nextDouble() * (far - near);
			BlockPos at = ground(level, Mth.floor(player.getX() + Math.cos(angle) * out), Mth.floor(player.getZ() + Math.sin(angle) * out));
			if (at != null && Math.abs(at.getY() - player.getBlockY()) < 24 && level.getNearestPlayer(at.getX(), at.getY(), at.getZ(), near * 0.8, false) == null
				&& (in == null || Hold.square(at.getX()) == in.x() && Hold.square(at.getZ()) == in.z()) && !keepsOff(level, at, faction)) {
				return at;
			}
		}
		return null;
	}

	/** Whether someone lives here: by a hunter's bed, or a woken homestead. */
	private static boolean home(final ServerLevel level, final BlockPos at) {
		for (ServerPlayer player : level.players()) {
			ServerPlayer.RespawnConfig bed = player.getRespawnConfig();
			if (bed != null && bed.respawnData().dimension() == level.dimension() && bed.respawnData().pos().closerThan(at, HOMES)) {
				return true;
			}
		}
		return Settlements.homesteads(level.getServer()).stream().anyMatch(home -> home.hub().closerThan(at, HOMES));
	}

	/**
	 * Whether a band of this faction keeps off this place: everyone keeps off where people live, and those who would fight a
	 * village's people keep off the village too, so that the villagers a hunter trades with are not caught in someone else's war; and
	 * nobody but the station sets foot in the Terra highlands ({@link TerraTruce}).
	 */
	public static boolean keepsOff(final ServerLevel level, final BlockPos at, final Faction faction) {
		return home(level, at) || faction.hostile(Faction.VILLAGE) && (level.isCloseToVillage(at, VILLAGE_SECTIONS) || Villages.at(level, at.getX(), at.getZ(), VILLAGE_ROUND) != null)
			|| TerraTruce.closed(level, at.getX(), at.getZ(), faction);
	}
}
