package life.shizune.mistinn.board;

import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.registry.MistinnEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Where the posts and the hearts stand, and what is seen of them: a thin column with a light at its head in the
 * side's own colour (a lantern for the lamp's, a pale one for the bell's), and for a heart a plinth with the great
 * light on it. A fallen one is a stump. They are raised again at the start of every game.
 */
final class BoardPosts {
	/** How far along its road, from a side's own gate, each of a road's two posts stands; and how far to the side of it. */
	static final double INNER_AT = 0.17;
	static final double OUTER_AT = 0.36;
	private static final double ASIDE = 3.0;
	private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;

	private BoardPosts() {
	}

	/** Where a road's post stands for a side: on the road's kerb, to the right of whoever walks out along it. */
	static BlockPos on(final BoardGround.Road road, final Board.Side side, final double share) {
		Vec3 at = BoardRoutes.along(road, side, share);
		Vec3 ahead = BoardRoutes.along(road, side, share + 0.01).subtract(at).normalize();
		return BlockPos.containing(at.x - ahead.z * ASIDE, BoardGround.FLOOR + 1, at.z + ahead.x * ASIDE);
	}

	/** Where a court's two posts stand. */
	static BlockPos guard(final Board.Side side, final int hand) {
		return side.turn(hand * 9, BoardGround.FLOOR + 1, BoardGround.HEART_Z - 13);
	}

	private static BlockState metal(final Board.Side side) {
		return (side == Board.Side.LAMP ? Blocks.CUT_COPPER.waxed().unaffected() : Blocks.CUT_COPPER.waxed().oxidized()).defaultBlockState();
	}

	private static BlockState light(final Board.Side side) {
		return (side == Board.Side.LAMP ? Blocks.LANTERN : Blocks.SOUL_LANTERN).defaultBlockState();
	}

	/** Raises every post and both hearts, whole, and gives them back in the order they were raised. */
	static List<BoardPost> raise(final ServerLevel level) {
		List<BoardPost> posts = new ArrayList<>();
		for (Board.Side side : Board.Side.values()) {
			for (int road = 0; road < BoardGround.ROADS.size(); road++) {
				posts.add(post(level, on(BoardGround.ROADS.get(road), side, OUTER_AT), side, BoardPost.Kind.OUTER, road));
				posts.add(post(level, on(BoardGround.ROADS.get(road), side, INNER_AT), side, BoardPost.Kind.INNER, road));
			}
			posts.add(post(level, guard(side, -1), side, BoardPost.Kind.GUARD, -1));
			posts.add(post(level, guard(side, 1), side, BoardPost.Kind.GUARD, -1));
			posts.add(post(level, BoardGround.heart(side), side, BoardPost.Kind.HEART, -1));
		}
		return posts;
	}

	private static BoardPost post(final ServerLevel level, final BlockPos at, final Board.Side side, final BoardPost.Kind kind, final int road) {
		build(level, at, side, kind);
		BoardPost post = MistinnEntities.BOARD_POST.create(level, EntitySpawnReason.EVENT);
		post.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0.0F, 0.0F);
		post.become(side, kind, road);
		level.addFreshEntity(post);
		return post;
	}

	private static void build(final ServerLevel level, final BlockPos at, final Board.Side side, final BoardPost.Kind kind) {
		for (int y = 0; y <= 6; y++) {
			for (int x = -1; x <= 1; x++) {
				for (int z = -1; z <= 1; z++) {
					level.setBlock(at.offset(x, y, z), Blocks.AIR.defaultBlockState(), FLAGS);
				}
			}
		}
		if (kind == BoardPost.Kind.HEART) {
			for (int x = -1; x <= 1; x++) {
				for (int z = -1; z <= 1; z++) {
					level.setBlock(at.offset(x, 0, z), x == 0 && z == 0 ? metal(side) : Blocks.POLISHED_DEEPSLATE_SLAB.defaultBlockState(), FLAGS);
				}
			}
			level.setBlock(at.above(1), Blocks.POLISHED_DEEPSLATE_WALL.defaultBlockState(), FLAGS);
			level.setBlock(at.above(2), Blocks.POLISHED_DEEPSLATE_WALL.defaultBlockState(), FLAGS);
			level.setBlock(at.above(3), metal(side), FLAGS);
			level.setBlock(at.above(4), (side == Board.Side.LAMP ? Blocks.SHROOMLIGHT : Blocks.SEA_LANTERN).defaultBlockState(), FLAGS);
			level.setBlock(at.above(5), light(side), FLAGS);
			return;
		}
		int height = kind == BoardPost.Kind.OUTER ? 3 : 4;
		for (int y = 0; y < height; y++) {
			level.setBlock(at.above(y), Blocks.POLISHED_DEEPSLATE_WALL.defaultBlockState(), FLAGS);
		}
		level.setBlock(at.above(height), metal(side), FLAGS);
		level.setBlock(at.above(height + 1), light(side), FLAGS);
	}

	/** A post or a heart has fallen: what stood there comes down to a stump, with the noise and dust of it. */
	static void fall(final ServerLevel level, final BoardPost post) {
		BlockPos at = BlockPos.containing(post.getX(), BoardGround.FLOOR + 1, post.getZ());
		for (int y = 6; y >= 1; y--) {
			level.setBlock(at.above(y), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
		}
		level.setBlock(at, Blocks.COBBLED_DEEPSLATE_WALL.defaultBlockState(), Block.UPDATE_CLIENTS);
		level.sendParticles(ParticleTypes.EXPLOSION, at.getX() + 0.5, at.getY() + 2.5, at.getZ() + 0.5, 4, 0.4, 1.2, 0.4, 0.0);
		level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, at.getX() + 0.5, at.getY() + 1.5, at.getZ() + 0.5, 20, 0.5, 1.0, 0.5, 0.02);
		level.playSound(null, at, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 2.5F, 0.7F);
		level.playSound(null, at, post.side() == Board.Side.LAMP ? SoundEvents.LANTERN_BREAK : SoundEvents.BELL_RESONATE, SoundSource.HOSTILE, 3.0F, 0.8F);
	}
}
