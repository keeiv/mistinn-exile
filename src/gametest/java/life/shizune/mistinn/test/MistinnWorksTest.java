package life.shizune.mistinn.test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.achievement.Achievement;
import life.shizune.mistinn.achievement.AchievementService;
import life.shizune.mistinn.awakening.Awakening;
import life.shizune.mistinn.awakening.Trait;
import life.shizune.mistinn.body.Body;
import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.body.WoundService;
import life.shizune.mistinn.grid.Carried;
import life.shizune.mistinn.hunt.BeastSize;
import life.shizune.mistinn.hunt.Departure;
import life.shizune.mistinn.hunt.GreatBeast;
import life.shizune.mistinn.hunt.HuntChain;
import life.shizune.mistinn.hunt.HuntLog;
import life.shizune.mistinn.hunt.Rageheart;
import life.shizune.mistinn.registry.HuntBlocks;
import life.shizune.mistinn.registry.HuntEntities;
import life.shizune.mistinn.registry.HuntItems;
import life.shizune.mistinn.registry.MistinnComponents;
import life.shizune.mistinn.salt.SaltService;
import life.shizune.mistinn.work.FoundryService;
import life.shizune.mistinn.work.HotSpring;
import life.shizune.mistinn.work.Work;
import life.shizune.mistinn.work.WorkService;
import life.shizune.mistinn.work.WorksPostBlock;
import life.shizune.mistinn.work.WorksPostBlockEntity;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

/** 家園大工程: what a stage costs and that it goes up, that the stake takes its building with it, and what the lodge does. */
public final class MistinnWorksTest {
	/** High over the plots, where nothing stands in the way. */
	private static final int UP = 60;
	/** How far over that each work goes when all of them stand in one plot, clear of one another and still near. */
	private static final int[] STACKED = {0, 44, 12, 28};

	@GameTest(maxTicks = 40)
	public void aStageIsPaidForAndGoesUp(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		WorksPostBlockEntity post = stake(helper);
		helper.assertTrue(WorkService.act(hunter, post, WorkService.Act.SALT, Work.LODGE) == WorkService.Result.NONE, "nothing to give towards yet");
		helper.assertTrue(WorkService.act(hunter, post, WorkService.Act.CHOOSE, Work.LODGE) == WorkService.Result.DONE, "chosen");
		SaltService.set(hunter, Work.salt(1) + 100);
		hunter.addItem(new ItemStack(HuntItems.CINDER_SCALE, 7));
		hunter.addItem(new ItemStack(HuntItems.CINDER_HEART, 5));
		hunter.addItem(new ItemStack(HuntItems.CINDER_GEM, 2));
		while (post.site().saltWanted() > 0) {
			helper.assertTrue(WorkService.act(hunter, post, WorkService.Act.SALT, Work.LODGE) == WorkService.Result.DONE, "a handful of salt");
		}
		helper.assertTrue(SaltService.get(hunter) == 100 && WorkService.act(hunter, post, WorkService.Act.SALT, Work.LODGE) == WorkService.Result.FULL, "no more than it wants");
		WorkService.act(hunter, post, WorkService.Act.HIDES, Work.LODGE);
		helper.assertTrue(post.site().shares() == 7 && post.standing() == 0, "seven hides: " + post.site());
		WorkService.act(hunter, post, WorkService.Act.INNARDS, Work.LODGE);
		helper.assertTrue(post.site().stage() == 1 && post.standing() == 1 && post.site().salt() == 0, "and three rarer parts make the rest: " + post.site());
		helper.assertTrue(Carried.count(hunter, HuntItems.CINDER_HEART) == 2 && Carried.count(hunter, HuntItems.CINDER_GEM) == 2, "no more taken than wanted, and no gems");
		helper.assertTrue(helper.getLevel().getBlockState(post.getBlockPos().offset(3, 0, -2)).is(Blocks.DARK_OAK_LOG), "its frame stands behind the stake");
		post.getLevel().removeBlock(post.getBlockPos(), false);
		helper.succeed();
	}

	/** Broken, the stake drops with what was paid, its building goes with it, and set down again facing elsewhere it stands there. */
	@GameTest(maxTicks = 40)
	public void theStakeTakesItsBuildingAlong(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.CREATIVE);
		WorksPostBlockEntity post = stake(helper);
		whole(hunter, post, Work.LODGE);
		ServerLevel world = helper.getLevel();
		BlockPos at = post.getBlockPos();
		helper.assertTrue(post.standing() == Work.STAGES && WorksPostBlockEntity.near(world, at.offset(20, 0, 0), Work.LODGE, WorkService.REACH) == Work.STAGES, "whole, and near");
		world.destroyBlock(at, true);
		AABB round = new AABB(at).inflate(12.0);
		helper.assertTrue(BlockPos.betweenClosedStream(round).allMatch(each -> world.getBlockState(each).isAir()), "nothing of it is left behind");
		List<ItemEntity> dropped = world.getEntitiesOfClass(ItemEntity.class, round);
		helper.assertTrue(dropped.size() == 1 && dropped.getFirst().getItem().get(MistinnComponents.WORK_SITE).stage() == Work.STAGES, "only the stake, and it knows: " + dropped);
		world.setBlockAndUpdate(at, HuntBlocks.WORKS_POST.defaultBlockState().setValue(WorksPostBlock.FACING, Direction.EAST));
		WorksPostBlockEntity again = (WorksPostBlockEntity) world.getBlockEntity(at);
		again.applyComponentsFromItemStack(dropped.getFirst().getItem());
		HuntBlocks.WORKS_POST.setPlacedBy(world, at, world.getBlockState(at), hunter, dropped.getFirst().getItem());
		helper.assertTrue(again.standing() == Work.STAGES && world.getBlockState(at.offset(-2, 0, 3)).is(Blocks.DARK_OAK_LOG), "up again, the other way about");
		dropped.getFirst().discard();
		world.removeBlock(at, false);
		helper.succeed();
	}

	@GameTest(maxTicks = 40)
	public void itAsksForRoom(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.CREATIVE);
		WorksPostBlockEntity post = stake(helper);
		BlockPos stone = post.getBlockPos().offset(3, 1, -4);
		helper.getLevel().setBlockAndUpdate(stone, Blocks.STONE.defaultBlockState());
		helper.assertTrue(WorkService.act(hunter, post, WorkService.Act.CHOOSE, Work.LODGE) == WorkService.Result.ROOM && post.site() == null, "not with something in the way");
		helper.getLevel().removeBlock(stone, false);
		helper.assertTrue(WorkService.act(hunter, post, WorkService.Act.CHOOSE, Work.LODGE) == WorkService.Result.DONE, "and once it is gone, yes");
		helper.getLevel().setBlockAndUpdate(stone, Blocks.STONE.defaultBlockState());
		WorkService.Result last = WorkService.Result.DONE;
		while (post.site().stage() == 0) {
			last = WorkService.act(hunter, post, post.site().saltWanted() > 0 ? WorkService.Act.SALT : WorkService.Act.HIDES, Work.LODGE);
		}
		helper.assertTrue(last == WorkService.Result.ROOM && post.standing() == 0 && helper.getLevel().getBlockState(stone).is(Blocks.STONE), "paid for, it waits, and breaks nothing");
		helper.getLevel().removeBlock(stone, false);
		helper.assertTrue(WorkService.act(hunter, post, WorkService.Act.RAISE, Work.LODGE) == WorkService.Result.DONE && post.standing() == 1, "until there is room");
		helper.getLevel().removeBlock(post.getBlockPos(), false);
		helper.succeed();
	}

	@GameTest(maxTicks = 20)
	public void whatTheLodgeDoes(final GameTestHelper helper) {
		helper.assertTrue(Departure.fee(5, 1) * 2 == Departure.fee(5, 0), "half the salt");
		HuntLog.Log log = new HuntLog.Log(Map.of("cinderback", new HuntLog.Line(1.0F, 1.0F, 4000, 4000, 1, 9, 4000)));
		List<HuntChain.Next> two = HuntChain.after(log, "cinderback", 5, helper.getLevel().getRandom());
		HuntChain.Next third = HuntChain.scarred(log, two, helper.getLevel().getRandom());
		helper.assertTrue(third.scarred() && third.level() == 5 && two.stream().noneMatch(HuntChain.Next::scarred), "a scarred one besides: " + third);
		helper.succeed();
	}

	/** The size found is kept until one is brought down, however often the hunter sets out; a tower makes crowns likelier, and of the end that is wanting. */
	@GameTest(maxTicks = 40)
	public void whatTheTowerDoes(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		GreatBeast beast = helper.spawn(HuntEntities.CINDERBACK, new BlockPos(3, 2, 3));
		beast.setNoAi(true);
		beast.setSize(1.0F);
		BeastSize.settle(beast, hunter, 0);
		beast.setSize(GreatBeast.GOLD_LARGE + 0.01F);
		BeastSize.settle(beast, hunter, Work.STAGES);
		helper.assertTrue(beast.crown() == null, "left and come back to, it is as big as it was: " + beast.size());
		beast.hurtServer(helper.getLevel(), hunter.damageSources().playerAttack(hunter), 50000.0F);
		hunter.setAttached(HuntLog.LOG, new HuntLog.Log(Map.of("cinderback", new HuntLog.Line(GreatBeast.LARGEST, 1.0F, 4000, 0, 0, 0, 0))));
		int crowns = 0;
		for (int i = 0; i < 400; i++) {
			ServerPlayer fresh = MockHunter.in(helper, GameType.SURVIVAL);
			fresh.setAttached(HuntLog.LOG, HuntLog.get(hunter));
			GreatBeast next = HuntEntities.CINDERBACK.create(helper.getLevel(), EntitySpawnReason.EVENT);
			next.setSize(1.0F);
			BeastSize.settle(next, fresh, Work.STAGES);
			helper.assertTrue(next.crown() == null || "gold_small".equals(next.crown()), "the crown still wanting: " + next.crown());
			crowns += next.crown() == null ? 0 : 1;
			fresh.discard();
		}
		helper.assertTrue(crowns > 400 / BeastSize.WATCHED / 3 && crowns < 400 / BeastSize.WATCHED * 3, "about one in fourteen: " + crowns);
		helper.succeed();
	}

	/** Hearts melt and are cast anew, each only from its stage; an awakening moves whole to another weapon of the branch and to no other. */
	@GameTest(maxTicks = 40)
	public void whatTheFoundryDoes(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		hunter.getInventory().clearContent();
		SaltService.set(hunter, FoundryService.RECAST_SALT + FoundryService.MOVE_SALT);
		hunter.addItem(new ItemStack(Rageheart.EMBER.item(), 2));
		helper.assertTrue(FoundryService.act(hunter, 0, FoundryService.Act.MELT, Rageheart.EMBER, Rageheart.RIME) == FoundryService.Result.UNBUILT, "not before it is built");
		helper.assertTrue(FoundryService.act(hunter, 1, FoundryService.Act.MELT, Rageheart.EMBER, Rageheart.RIME) == FoundryService.Result.DONE
			&& Carried.count(hunter, HuntItems.CORE_SHARD) == FoundryService.MELTED, "four shards");
		helper.assertTrue(FoundryService.act(hunter, 1, FoundryService.Act.RECAST, Rageheart.EMBER, Rageheart.RIME) == FoundryService.Result.UNBUILT, "casting wants the second");
		helper.assertTrue(FoundryService.act(hunter, 2, FoundryService.Act.RECAST, Rageheart.EMBER, Rageheart.EMBER) == FoundryService.Result.HEART, "not into itself");
		helper.assertTrue(FoundryService.act(hunter, 2, FoundryService.Act.RECAST, Rageheart.EMBER, Rageheart.RIME) == FoundryService.Result.DONE
			&& Carried.count(hunter, Rageheart.EMBER.item()) == 0 && Carried.count(hunter, Rageheart.RIME.item()) == 1, "the one for the other");
		ItemStack held = liberated("liberated_blade");
		Awakening.choose(held, Trait.at(1).getFirst());
		Awakening.choose(held, Trait.at(2).getLast());
		hunter.setItemInHand(InteractionHand.MAIN_HAND, held);
		hunter.getInventory().add(liberated("liberated_silver_hammer"));
		helper.assertTrue(FoundryService.act(hunter, 3, FoundryService.Act.MOVE, Rageheart.EMBER, Rageheart.RIME) == FoundryService.Result.WEAPON, "a hammer is no blade");
		hunter.getInventory().add(liberated("liberated_silver_blade"));
		hunter.setItemInHand(InteractionHand.OFF_HAND, liberated("liberated_blade"));
		helper.assertTrue(hunter.getInventory().getItem(FoundryService.other(hunter)) == hunter.getOffhandItem(), "to the one in the other hand before any in the pack");
		hunter.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
		ItemStack other = hunter.getInventory().getItem(FoundryService.other(hunter));
		helper.assertTrue(FoundryService.act(hunter, 3, FoundryService.Act.MOVE, Rageheart.EMBER, Rageheart.RIME) == FoundryService.Result.DONE, "moved");
		helper.assertTrue(Awakening.traits(held).isEmpty() && Awakening.traits(other).equals(List.of(Trait.at(1).getFirst(), Trait.at(2).getLast())), "all of it, and none left");
		helper.assertTrue(SaltService.get(hunter) == 0, "and paid for: " + SaltService.get(hunter));
		helper.succeed();
	}

	/** Only its own water does it; hurt parts mend, a lost one does not, and from the second stage the bleeding goes before the bone. */
	@GameTest(maxTicks = 40)
	public void whatTheSpringDoes(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.CREATIVE);
		WorksPostBlockEntity post = stake(helper);
		whole(hunter, post, Work.SPRING);
		BlockPos at = post.getBlockPos();
		hunter.snapTo(at.getX() + 0.5, at.getY(), at.getZ() - 4.5);
		helper.assertTrue(HotSpring.in(hunter) == Work.STAGES, "in the water: " + HotSpring.in(hunter));
		hunter.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 2.5);
		helper.assertTrue(HotSpring.in(hunter) == 0, "and beside it");
		hunter.setGameMode(GameType.SURVIVAL);
		BodyService.set(hunter, Body.FULL.with(BodyPart.LEFT_ARM, 5.0F).with(BodyPart.RIGHT_ARM, 0.0F));
		WoundService.inflict(hunter, BodyPart.LEFT_LEG, true, true);
		for (int i = 0; i < HotSpring.WOUND; i++) {
			HotSpring.soak(hunter, 1);
		}
		Body body = BodyService.get(hunter);
		helper.assertTrue(body.get(BodyPart.LEFT_ARM) > 20.0F && body.destroyed(BodyPart.RIGHT_ARM), "the one mends, the other is lost: " + body);
		helper.assertTrue(WoundService.get(hunter).get(BodyPart.LEFT_LEG).bleeding(), "wounds want the second stage");
		for (int i = 0; i < HotSpring.WOUND; i++) {
			HotSpring.soak(hunter, 2);
		}
		helper.assertTrue(!WoundService.get(hunter).get(BodyPart.LEFT_LEG).bleeding() && WoundService.get(hunter).get(BodyPart.LEFT_LEG).fractured(), "the bleeding first");
		for (int i = 0; i < HotSpring.WOUND; i++) {
			HotSpring.soak(hunter, 2);
		}
		helper.assertTrue(!WoundService.get(hunter).any(), "then the bone");
		post.getLevel().removeBlock(at, false);
		helper.succeed();
	}

	private static ItemStack liberated(final String id) {
		return new ItemStack(BuiltInRegistries.ITEM.getValue(Mistinn.id(id)));
	}

	private static WorksPostBlockEntity stake(final GameTestHelper helper) {
		BlockPos at = helper.absolutePos(new BlockPos(3, UP, 3));
		helper.getLevel().setBlockAndUpdate(at, HuntBlocks.WORKS_POST.defaultBlockState().setValue(WorksPostBlock.FACING, Direction.SOUTH));
		return (WorksPostBlockEntity) helper.getLevel().getBlockEntity(at);
	}

	private static void whole(final ServerPlayer hunter, final WorksPostBlockEntity post, final Work work) {
		WorkService.act(hunter, post, WorkService.Act.CHOOSE, work);
		while (!post.site().whole()) {
			WorkService.act(hunter, post, post.site().saltWanted() > 0 ? WorkService.Act.SALT : WorkService.Act.HIDES, work);
		}
	}

	@GameTest(maxTicks = 40)
	public void whatBuildingEarns(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.CREATIVE);
		List<WorksPostBlockEntity> posts = new ArrayList<>();
		for (Work work : Work.values()) {
			BlockPos at = helper.absolutePos(new BlockPos(3, UP + STACKED[work.ordinal()], 3));
			helper.getLevel().setBlockAndUpdate(at, HuntBlocks.WORKS_POST.defaultBlockState());
			WorksPostBlockEntity post = (WorksPostBlockEntity) helper.getLevel().getBlockEntity(at);
			posts.add(post);
			helper.assertFalse(AchievementService.has(hunter, Achievement.WORKS_ALL), "not before the last");
			hunter.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 1.5);
			whole(hunter, post, work);
			helper.assertTrue(AchievementService.has(hunter, Achievement.WORK_BEGUN) && AchievementService.has(hunter, Achievement.WORK_WHOLE), "one whole: " + work);
		}
		helper.assertTrue(AchievementService.has(hunter, Achievement.WORKS_ALL), "all of them");
		posts.forEach(post -> post.getLevel().removeBlock(post.getBlockPos(), false));
		helper.succeed();
	}
}
