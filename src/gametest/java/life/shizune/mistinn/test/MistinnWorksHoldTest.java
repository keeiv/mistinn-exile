package life.shizune.mistinn.test;

import java.util.List;
import life.shizune.mistinn.registry.HuntBlocks;
import life.shizune.mistinn.work.HotSpring;
import life.shizune.mistinn.work.Work;
import life.shizune.mistinn.work.WorkService;
import life.shizune.mistinn.work.WorkSite;
import life.shizune.mistinn.work.WorksPostBlock;
import life.shizune.mistinn.work.WorksPostBlockEntity;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.phys.AABB;

/** The blocks of a standing work belong to its stake: nobody takes them, and it takes no one else's. */
public final class MistinnWorksHoldTest {
	private static final int UP = 60;

	/** Neither mined, blown out nor pushed, so that a stake moved about makes nothing out of nothing. */
	@GameTest(maxTicks = 40)
	public void nothingOfItIsTaken(final GameTestHelper helper) {
		ServerPlayer builder = MockHunter.in(helper, GameType.CREATIVE);
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		ServerLevel world = helper.getLevel();
		for (Direction front : Direction.Plane.HORIZONTAL) {
			WorksPostBlockEntity post = whole(helper, builder, Work.LODGE, front);
			int[] parts = {0};
			Work.LODGE.plan(1).each(post.getBlockPos(), front, (at, state) -> parts[0] += WorksPostBlockEntity.of(world, at, world.getBlockState(at)) == post ? 1 : 0);
			int[] all = {0};
			Work.LODGE.plan(1).each(post.getBlockPos(), front, (at, state) -> all[0]++);
			helper.assertTrue(all[0] > 0 && parts[0] == all[0], front + ": " + parts[0] + " of " + all[0] + " known for its own");
			BlockPos beam = post.getBlockPos().relative(front.getOpposite(), 2).relative(front.getCounterClockWise(), 3);
			if (!world.getBlockState(beam).is(Blocks.DARK_OAK_LOG)) {
				beam = post.getBlockPos().relative(front.getOpposite(), 2).relative(front.getClockWise(), 3);
			}
			helper.assertTrue(world.getBlockState(beam).is(Blocks.DARK_OAK_LOG), "a post of its frame, facing " + front);
			hunter.snapTo(beam.getX() + 0.5, beam.getY(), beam.getZ() + 2.5);
			helper.assertTrue(!hunter.gameMode.destroyBlock(beam) && world.getBlockState(beam).is(Blocks.DARK_OAK_LOG), "a hunter leaves it standing");
			helper.assertFalse(PistonBaseBlock.isPushable(world.getBlockState(beam), world, beam, Direction.UP, true, Direction.UP), "a piston does not move it");
			helper.assertTrue(Block.getDrops(world.getBlockState(beam), world, beam, null).isEmpty(), "and broken by anything else it drops nothing");
			BlockPos own = post.getBlockPos().above(30);
			world.setBlockAndUpdate(own, Blocks.DARK_OAK_LOG.defaultBlockState());
			helper.assertTrue(Block.getDrops(world.getBlockState(own), world, own, null).size() == 1, "one of their own does");
			world.removeBlock(own, false);
			world.removeBlock(post.getBlockPos(), false);
		}
		helper.succeed();
	}

	/** Its footing goes with it, the same tiles laid by a hunter do not, and a torch hung on it comes down as an item. */
	@GameTest(maxTicks = 40)
	public void itTakesNothingElse(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.CREATIVE);
		ServerLevel world = helper.getLevel();
		BlockPos at = helper.absolutePos(new BlockPos(3, UP, 3));
		BlockPos[] ground = new BlockPos[1];
		Work.LODGE.plan(1).each(at, Direction.SOUTH, (place, state) -> ground[0] = ground[0] == null && place.getY() == at.getY() ? place : ground[0]);
		BlockPos laid = ground[0].below();
		world.setBlockAndUpdate(laid, Blocks.DEEPSLATE_TILES.defaultBlockState());
		WorksPostBlockEntity post = whole(helper, hunter, Work.LODGE, Direction.SOUTH);
		BlockPos[] top = new BlockPos[1];
		Work.LODGE.plan(1).each(at, Direction.SOUTH, (place, state) -> top[0] = world.getBlockState(place).isCollisionShapeFullBlock(world, place)
			&& world.getBlockState(place.above()).isAir() ? place : top[0]);
		world.setBlockAndUpdate(top[0].above(), Blocks.TORCH.defaultBlockState());
		world.removeBlock(post.getBlockPos(), false);
		AABB round = new AABB(at).inflate(12.0);
		List<String> left = BlockPos.betweenClosedStream(round).filter(each -> !world.getBlockState(each).isAir()).map(each -> each.subtract(at) + " " + world.getBlockState(each)).toList();
		helper.assertTrue(left.size() == 1 && world.getBlockState(laid).is(Blocks.DEEPSLATE_TILES), "only the tiles laid by a hunter are left: " + left);
		List<ItemEntity> dropped = world.getEntitiesOfClass(ItemEntity.class, round);
		helper.assertTrue(dropped.size() == 1 && dropped.getFirst().getItem().is(Items.TORCH), "and their torch: " + dropped);
		dropped.getFirst().discard();
		world.removeBlock(laid, false);
		helper.succeed();
	}

	/** Water of a hunter's own beside a spring is only water. */
	@GameTest(maxTicks = 40)
	public void onlyItsOwnPool(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.CREATIVE);
		ServerLevel world = helper.getLevel();
		WorksPostBlockEntity post = whole(helper, hunter, Work.SPRING, Direction.SOUTH);
		BlockPos at = post.getBlockPos();
		hunter.snapTo(at.getX() + 0.5, at.getY() + 1.1, at.getZ() - 4.5);
		helper.assertTrue(HotSpring.in(hunter) == Work.STAGES, "bobbing up out of it is still in it");
		BlockPos puddle = at.offset(0, 0, 3);
		world.setBlock(puddle, Blocks.WATER.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
		hunter.snapTo(puddle.getX() + 0.5, puddle.getY(), puddle.getZ() + 0.5);
		helper.assertTrue(HotSpring.in(hunter) == 0, "a puddle beside it is not");
		world.removeBlock(puddle, false);
		world.removeBlock(at, false);
		helper.succeed();
	}

	private static WorksPostBlockEntity whole(final GameTestHelper helper, final ServerPlayer hunter, final Work work, final Direction front) {
		BlockPos at = helper.absolutePos(new BlockPos(3, UP, 3));
		helper.getLevel().setBlockAndUpdate(at, HuntBlocks.WORKS_POST.defaultBlockState().setValue(WorksPostBlock.FACING, front));
		WorksPostBlockEntity post = (WorksPostBlockEntity) helper.getLevel().getBlockEntity(at);
		helper.assertTrue(WorkService.act(hunter, post, WorkService.Act.CHOOSE, work) == WorkService.Result.DONE, "there is room for it");
		while (!post.site().whole()) {
			WorkSite site = post.site();
			WorkService.act(hunter, post, site.saltWanted() > 0 ? WorkService.Act.SALT : WorkService.Act.HIDES, work);
		}
		helper.assertTrue(post.standing() == Work.STAGES, "and it stands");
		return post;
	}
}
