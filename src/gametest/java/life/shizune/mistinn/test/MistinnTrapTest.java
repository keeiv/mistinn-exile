package life.shizune.mistinn.test;

import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.hunt.BeastAilment;
import life.shizune.mistinn.hunt.BeastPart;
import life.shizune.mistinn.hunt.BeastTraps;
import life.shizune.mistinn.hunt.Frenzy;
import life.shizune.mistinn.hunt.GreatBeast;
import life.shizune.mistinn.hunt.HuntKinds;
import life.shizune.mistinn.hunt.Trap;
import life.shizune.mistinn.mixin.UseTimeAccessor;
import life.shizune.mistinn.registry.GearBlocks;
import life.shizune.mistinn.registry.HuntEntities;
import life.shizune.mistinn.trap.TrapBlock;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** What is set in the ground for a great beast: where it can be, whom it holds and for how long, and whom it cannot. */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnTrapTest {
	private static final BlockPos MIDDLE = new BlockPos(4, 2, 4);

	private static void floor(final GameTestHelper helper, final Block of) {
		BlockPos.betweenClosed(0, 1, 0, 7, 1, 7).forEach(pos -> helper.setBlock(pos, of));
	}

	private static GreatBeast beast(final GameTestHelper helper, final EntityType<? extends GreatBeast> type) {
		GreatBeast beast = type.create(helper.getLevel(), EntitySpawnReason.COMMAND);
		beast.snapTo(Vec3.atBottomCenterOf(helper.absolutePos(MIDDLE)));
		beast.setSize(1.0F);
		helper.getLevel().addFreshEntity(beast);
		return beast;
	}

	private static ServerPlayer hunter(final GameTestHelper helper, final Vec3 where) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		hunter.snapTo(helper.absoluteVec(where));
		return hunter;
	}

	private static void leave(final ServerPlayer hunter) {
		hunter.level().getServer().getPlayerList().remove(hunter);
	}

	/** As one asleep in its lair is read back from the world, worn down: a sound one would soon be up. */
	private static void putToSleep(final GameTestHelper helper, final GreatBeast beast) {
		beast.setHealth(beast.getMaxHealth() * 0.15F);
		TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
		beast.saveWithoutId(out);
		CompoundTag kept = out.buildResult();
		kept.putBoolean("sleeping", true);
		beast.load(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), kept));
	}

	private static TrapBlock.Ground ground(final GameTestHelper helper) {
		return TrapBlock.ground(helper.getLevel(), helper.absolutePos(MIDDLE), Trap.SINKSTAKE);
	}

	/** Three by three of soft, open ground: neither stone, nor a hole in it, nor a wall over it. */
	@GameTest
	public void itWantsSoftLevelGround(final GameTestHelper helper) {
		for (Block soft : new Block[] {Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.SAND, Blocks.GRAVEL, Blocks.SNOW_BLOCK}) {
			floor(helper, soft);
			helper.assertTrue(ground(helper) == TrapBlock.Ground.FIT, soft + ": " + ground(helper));
		}
		helper.setBlock(MIDDLE.offset(1, 0, 0), Blocks.SHORT_GRASS);
		helper.assertTrue(ground(helper) == TrapBlock.Ground.FIT, "grass is trodden down: " + ground(helper));
		helper.setBlock(MIDDLE.offset(1, 0, 1), Blocks.STONE);
		helper.assertTrue(ground(helper) == TrapBlock.Ground.UNEVEN, "a stone stands in one corner: " + ground(helper));
		helper.setBlock(MIDDLE.offset(1, 0, 1), Blocks.AIR);
		helper.setBlock(MIDDLE.offset(-1, -1, 0), Blocks.AIR);
		helper.assertTrue(ground(helper) == TrapBlock.Ground.UNEVEN, "a hole at one side: " + ground(helper));
		helper.setBlock(MIDDLE.offset(-1, -1, 0), Blocks.STONE);
		helper.assertTrue(ground(helper) == TrapBlock.Ground.HARD, "one block of it is stone: " + ground(helper));
		helper.assertTrue(TrapBlock.ground(helper.getLevel(), helper.absolutePos(MIDDLE), Trap.STORMWIRE) == TrapBlock.Ground.FIT, "which is all one to a wire");
		helper.succeed();
	}

	/** Held to the end it is set and one is spent; let go of, or struck, and nothing is. */
	@GameTest(maxTicks = 200)
	public void itTakesTime(final GameTestHelper helper) {
		floor(helper, Blocks.DIRT);
		ServerPlayer hunter = hunter(helper, new Vec3(4.5, 2.0, 2.2));
		hunter.snapTo(hunter.position(), 0.0F, 50.0F);
		ItemStack stakes = new ItemStack(GearBlocks.SINKSTAKE, 2);
		hunter.setItemInHand(InteractionHand.MAIN_HAND, stakes);
		BlockPos under = helper.absolutePos(MIDDLE.below());
		Runnable use = () -> hunter.gameMode.useItemOn(hunter, hunter.level(), hunter.getMainHandItem(), InteractionHand.MAIN_HAND,
			new BlockHitResult(Vec3.atBottomCenterOf(under.above()), Direction.UP, under, false));
		helper.onEachTick(() -> {
			if (hunter.isUsingItem()) {
				// there is nobody at this one's keys, so its work is counted here
				int left = hunter.getUseItemRemainingTicks() - 1;
				((UseTimeAccessor) hunter).mistinn$useItemRemaining(left);
				ItemStack at = hunter.getUseItem();
				at.getItem().onUseTick(hunter.level(), hunter, at, left);
				if (left <= 0 && hunter.isUsingItem()) {
					at.finishUsingItem(hunter.level(), hunter);
					hunter.stopUsingItem();
				}
			}
		});
		helper.runAfterDelay(70, use);
		helper.runAfterDelay(80, () -> {
			helper.assertTrue(hunter.isUsingItem(), "bent over it");
			hunter.hurtTime = 10;
		});
		helper.runAfterDelay(84, () -> {
			helper.assertTrue(!hunter.isUsingItem() && helper.getBlockState(MIDDLE).isAir(), "a blow, and it is not set");
			hunter.hurtTime = 0;
			use.run();
		});
		helper.runAfterDelay(84 + Trap.SINKSTAKE.sets() - 5, () -> helper.assertTrue(helper.getBlockState(MIDDLE).isAir(), "not yet"));
		helper.runAfterDelay(84 + Trap.SINKSTAKE.sets() + 4, () -> {
			int left = hunter.getMainHandItem().getCount();
			boolean set = BlockPos.betweenClosedStream(1, 2, 1, 6, 2, 6).anyMatch(pos -> helper.getBlockState(pos).is(GearBlocks.SINKSTAKE));
			leave(hunter);
			helper.assertTrue(set && left == 1, "set, and one spent: " + set + ", " + left);
			helper.succeed();
		});
	}

	/** It goes in, and nothing of its own comes of it till it is out; the second time it is out in half the time, and in between it looks where it treads. */
	@GameTest(maxTicks = 700)
	public void aBeastIsHeldLessEachTime(final GameTestHelper helper) {
		floor(helper, Blocks.DIRT);
		GreatBeast beast = beast(helper, HuntEntities.CINDERBACK);
		BeastTraps traps = beast.ailments().traps();
		List<Integer> held = new ArrayList<>();
		int[] now = {0, 0};
		helper.assertTrue(traps.holds(Trap.SINKSTAKE) == Trap.SINKSTAKE.holds(), "the first time: " + traps.holds(Trap.SINKSTAKE));
		helper.runAfterDelay(5, () -> helper.setBlock(MIDDLE, GearBlocks.SINKSTAKE));
		helper.onEachTick(() -> {
			if (traps.in() != null) {
				now[0]++;
				helper.assertTrue(Trap.holding(beast) == Trap.SINKSTAKE, "and all can see it");
				helper.assertFalse(beast.ailments().build(helper.getLevel(), BeastAilment.PARALYSIS, 500.0F, null), "nothing else gets hold of it meanwhile");
				if (now[0] == 10) {
					helper.assertTrue(helper.getBlockState(MIDDLE).getValue(TrapBlock.SPRUNG), "the stake is under it");
				}
			} else if (now[0] > 0) {
				held.add(now[0]);
				now[0] = 0;
				now[1] = 0;
			}
			now[1]++;
			if (held.size() == 1 && now[1] == 20) {
				helper.assertTrue(helper.getBlockState(MIDDLE).isAir(), "and spent when it is out");
				helper.setBlock(MIDDLE, GearBlocks.SINKSTAKE);
			}
			if (held.size() == 1 && now[1] == 60) {
				beast.snapTo(Vec3.atBottomCenterOf(helper.absolutePos(MIDDLE)));
				helper.assertTrue(traps.in() == null, "it steps over the next for now");
			}
			if (held.size() == 1 && now[1] > BeastTraps.WARY - 40 && now[1] < BeastTraps.WARY + 5) {
				beast.snapTo(Vec3.atBottomCenterOf(helper.absolutePos(MIDDLE)));
			}
			if (held.size() == 2) {
				beast.discard();
				int once = held.get(0);
				int twice = held.get(1);
				helper.assertTrue(Math.abs(once - Trap.SINKSTAKE.holds()) <= 2, "nine seconds: " + once);
				helper.assertTrue(Math.abs(twice - once * BeastTraps.SOONER) <= 2, "and half of it: " + twice);
				helper.succeed();
			}
		});
	}

	/** The wire locks it up where it stands, no deeper; and each is little to a beast that is at home in it. */
	@GameTest(maxTicks = 160)
	public void theWireLocksIt(final GameTestHelper helper) {
		floor(helper, Blocks.STONE);
		GreatBeast beast = beast(helper, HuntEntities.CINDERBACK);
		int[] held = {0};
		helper.runAfterDelay(5, () -> helper.setBlock(MIDDLE, GearBlocks.STORMWIRE));
		helper.onEachTick(() -> {
			if (Trap.holding(beast) == Trap.STORMWIRE) {
				held[0]++;
				helper.assertTrue(BeastTraps.sunk(beast) == 0.0, "it stands on the ground");
			}
		});
		helper.runAfterDelay(Trap.STORMWIRE.holds() + 20, () -> {
			beast.discard();
			helper.assertTrue(Math.abs(held[0] - Trap.STORMWIRE.holds()) <= 2, "five and a half seconds: " + held[0]);
			GreatBeast digs = beast(helper, HuntEntities.GRINDMAW);
			GreatBeast storm = beast(helper, HuntKinds.byId("stormhide").type());
			int[] times = new int[4];
			int at = 0;
			for (GreatBeast one : new GreatBeast[] {digs, storm}) {
				for (Trap trap : Trap.values()) {
					times[at++] = one.ailments().traps().holds(trap);
				}
				one.discard();
			}
			helper.assertTrue(times[0] == Trap.SINKSTAKE.holds() / 2 && times[1] == Trap.STORMWIRE.holds(), "one that digs is soon out of the ground: " + times[0] + ", " + times[1]);
			helper.assertTrue(times[2] == Trap.SINKSTAKE.holds() && times[3] == Trap.STORMWIRE.holds() / 2, "and one with thunder in it out of the wire: " + times[2] + ", " + times[3]);
			helper.succeed();
		});
	}

	/** Its body is struck where it is seen, lower by as much as it has gone in. */
	@GameTest(maxTicks = 60)
	public void itIsStruckWhereItIs(final GameTestHelper helper) {
		floor(helper, Blocks.DIRT);
		GreatBeast beast = beast(helper, HuntEntities.CINDERBACK);
		helper.runAfterDelay(4, () -> {
			Vec3 before = BeastPart.toWorld(beast, new Vec3(0.0, 2.0, 2.0));
			helper.assertTrue(beast.ailments().traps().tread(helper.getLevel(), Trap.SINKSTAKE, beast.position()) == BeastTraps.Tread.HELD, "in it goes");
			Vec3 after = BeastPart.toWorld(beast, new Vec3(0.0, 2.0, 2.0));
			Vec3 back = BeastPart.toLocal(beast, after);
			beast.discard();
			helper.assertTrue(Math.abs(before.y - after.y - beast.getBbHeight() * BeastTraps.DEEP) < 0.01, "lower: " + before.y + " and " + after.y);
			helper.assertTrue(back.distanceTo(new Vec3(0.0, 2.0, 2.0)) < 0.01, "and found again from there: " + back);
			helper.succeed();
		});
	}

	/** An elder and a riven beast tread it to pieces; one asleep beside it is let sleep, and the stake kept. */
	@GameTest(maxTicks = 80)
	public void someAreTooMuchForIt(final GameTestHelper helper) {
		floor(helper, Blocks.DIRT);
		GreatBeast elder = beast(helper, HuntKinds.byId("mistcrown").type());
		helper.runAfterDelay(4, () -> {
			helper.assertTrue(elder.ailments().traps().tread(helper.getLevel(), Trap.SINKSTAKE, elder.position()) == BeastTraps.Tread.CRUSHED, "an elder");
			elder.discard();
			GreatBeast riven = beast(helper, HuntEntities.CINDERBACK);
			Frenzy.drive(riven, 1);
			helper.setBlock(MIDDLE, GearBlocks.SINKSTAKE);
			helper.runAfterDelay(6, () -> {
				helper.assertTrue(riven.ailments().traps().in() == null && helper.getBlockState(MIDDLE).isAir(), "riven, it goes to pieces under it");
				riven.discard();
				GreatBeast sleeper = beast(helper, HuntEntities.CINDERBACK);
				putToSleep(helper, sleeper);
				helper.setBlock(MIDDLE, GearBlocks.SINKSTAKE);
				helper.runAfterDelay(10, () -> {
					boolean lies = helper.getBlockState(MIDDLE).is(GearBlocks.SINKSTAKE) && !helper.getBlockState(MIDDLE).getValue(TrapBlock.SPRUNG);
					boolean asleep = sleeper.sleeping();
					sleeper.discard();
					helper.assertTrue(lies && asleep, "asleep over it, it sleeps on: " + lies + ", " + asleep);
					helper.succeed();
				});
			});
		});
	}

	/** Each hunter has one of a kind out: the next brings the first one up again. */
	@GameTest(maxTicks = 40)
	public void oneEach(final GameTestHelper helper) {
		floor(helper, Blocks.DIRT);
		ServerPlayer hunter = hunter(helper, new Vec3(4.5, 2.0, 0.5));
		TrapBlock block = GearBlocks.SINKSTAKE;
		BlockPos first = new BlockPos(2, 2, 4);
		BlockPos second = new BlockPos(6, 2, 4);
		for (BlockPos at : new BlockPos[] {first, second}) {
			helper.setBlock(at, block);
			block.setPlacedBy(helper.getLevel(), helper.absolutePos(at), helper.getBlockState(at), hunter, ItemStack.EMPTY);
		}
		leave(hunter);
		helper.assertTrue(helper.getBlockState(first).isAir() && helper.getBlockState(second).is(block), "only the second is left");
		helper.assertItemEntityPresent(block.asItem(), first, 2.0);
		helper.succeed();
	}
}
