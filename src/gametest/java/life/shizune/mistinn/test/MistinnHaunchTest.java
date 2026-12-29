package life.shizune.mistinn.test;

import life.shizune.mistinn.grid.Carried;
import life.shizune.mistinn.hunt.BeastAilment;
import life.shizune.mistinn.hunt.BeastMark;
import life.shizune.mistinn.hunt.BeastMeal;
import life.shizune.mistinn.hunt.BeastWind;
import life.shizune.mistinn.hunt.Frenzy;
import life.shizune.mistinn.hunt.HuntBeast;
import life.shizune.mistinn.hunt.HuntKinds;
import life.shizune.mistinn.registry.GearBlocks;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.trap.HaunchBlock;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Raw meat left out for a great beast: who comes to it, when, and what is in it. */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnHaunchTest {
	private static final BlockPos MEAT = new BlockPos(4, 2, 12);

	private static HuntBeast beast(final GameTestHelper helper) {
		BlockPos.betweenClosed(-8, 1, -8, 16, 1, 24).forEach(pos -> helper.setBlock(pos, Blocks.STONE));
		HuntBeast beast = (HuntBeast) HuntKinds.byId("stormhide").type().create(helper.getLevel(), EntitySpawnReason.COMMAND);
		beast.snapTo(helper.absoluteVec(new Vec3(4.5, 2.0, 1.5)));
		beast.setSize(1.0F);
		helper.getLevel().addFreshEntity(beast);
		return beast;
	}

	private static Mob quarry(final GameTestHelper helper, final HuntBeast beast) {
		Mob quarry = EntityTypes.IRON_GOLEM.create(helper.getLevel(), EntitySpawnReason.COMMAND);
		quarry.getAttribute(Attributes.MAX_HEALTH).setBaseValue(20000.0);
		quarry.setHealth(20000.0F);
		quarry.snapTo(helper.absoluteVec(new Vec3(4.5, 2.0, -5.5)));
		quarry.setNoAi(true);
		helper.getLevel().addFreshEntity(quarry);
		beast.setTarget(quarry);
		return quarry;
	}

	/** One with nobody to fight comes to it, eats it to the bone, and does nothing else the while. */
	@GameTest(maxTicks = 600, padding = 26)
	public void anIdleOneComesToIt(final GameTestHelper helper) {
		HuntBeast beast = beast(helper);
		helper.setBlock(MEAT, GearBlocks.BLOODY_HAUNCH);
		int[] seen = new int[2];
		helper.onEachTick(() -> {
			if (beast.isAlive() && beast.ailments().meal().eating()) {
				seen[0]++;
				BlockState meat = helper.getBlockState(MEAT);
				seen[1] = Math.max(seen[1], meat.is(GearBlocks.BLOODY_HAUNCH) ? meat.getValue(HaunchBlock.EATEN) : 0);
				helper.assertTrue(beast.move() == 0 && BeastWind.of(beast) == BeastWind.State.EATING, "its mind is on the meat");
			}
		});
		helper.succeedWhen(() -> {
			helper.assertTrue(helper.getBlockState(MEAT).isAir(), "it is eaten up");
			helper.assertTrue(Math.abs(seen[0] - BeastMeal.EATS) < 5 && seen[1] == BeastMeal.BITES - 1, "in " + seen[0] + " ticks, down to the bone: " + seen[1]);
			helper.assertTrue(BeastWind.of(beast) == BeastWind.State.FRESH, "and it is up again");
			helper.assertItemEntityPresent(Items.BONE, MEAT, 3.0);
			beast.discard();
		});
	}

	/** In a fight it does not so much as look at it, till it is out of breath; then it goes to it, and has its breath back sooner. */
	@GameTest(maxTicks = 700, padding = 26)
	public void aTiredOneBreaksOffForIt(final GameTestHelper helper) {
		HuntBeast beast = beast(helper);
		Mob quarry = quarry(helper, beast);
		helper.setBlock(MEAT, GearBlocks.BLOODY_HAUNCH);
		helper.runAfterDelay(100, () -> {
			helper.assertTrue(helper.getBlockState(MEAT).getValue(HaunchBlock.EATEN) == 0 && !beast.ailments().meal().eating(), "it has a fight on its hands");
			beast.ailments().wind().tire(helper.getLevel());
		});
		helper.runAfterDelay(110, () -> helper.succeedWhen(() -> {
			helper.assertTrue(helper.getBlockState(MEAT).isAir() && BeastWind.of(beast) == BeastWind.State.FRESH, "eaten, and its breath back");
			quarry.discard();
			beast.discard();
		}));
	}

	/** Struck over it, it leaves the rest. */
	@GameTest(maxTicks = 500, padding = 26)
	public void struckItLeavesTheRest(final GameTestHelper helper) {
		HuntBeast beast = beast(helper);
		helper.setBlock(MEAT, GearBlocks.BLOODY_HAUNCH);
		int[] at = new int[1];
		helper.onEachTick(() -> {
			if (at[0] == 0 && beast.ailments().meal().eating() && helper.getBlockState(MEAT).getValue(HaunchBlock.EATEN) == 1) {
				beast.hurtServer(helper.getLevel(), helper.getLevel().damageSources().generic(), 5.0F);
				at[0] = (int) helper.getTick();
			}
		});
		helper.succeedWhen(() -> {
			helper.assertTrue(at[0] > 0 && helper.getTick() > at[0] + 100, "struck, and some time after");
			helper.assertTrue(!beast.ailments().meal().eating() && helper.getBlockState(MEAT).is(GearBlocks.BLOODY_HAUNCH), "it has not touched it since");
			beast.discard();
			helper.setBlock(MEAT, Blocks.AIR);
		});
	}

	/** Two arrows steeped in sleep are stuck into it, by hand; halfway through its meal it is asleep. */
	@GameTest(maxTicks = 500, padding = 26)
	public void whatIsInItTells(final GameTestHelper helper) {
		HuntBeast beast = beast(helper);
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		hunter.snapTo(helper.absoluteVec(new Vec3(12.5, 2.0, 20.5)));
		helper.setBlock(MEAT, GearBlocks.BLOODY_HAUNCH);
		BlockPos at = helper.absolutePos(MEAT);
		BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false);
		ItemStack one = new ItemStack(MistinnItems.SLUMBER_ARROW, 1);
		helper.getBlockState(MEAT).useItemOn(one, helper.getLevel(), hunter, InteractionHand.MAIN_HAND, hit);
		ItemStack five = new ItemStack(MistinnItems.SLUMBER_ARROW, 5);
		helper.getBlockState(MEAT).useItemOn(five, helper.getLevel(), hunter, InteractionHand.MAIN_HAND, hit);
		ItemStack other = new ItemStack(MistinnItems.VENOM_ARROW, 5);
		helper.getBlockState(MEAT).useItemOn(other, helper.getLevel(), hunter, InteractionHand.MAIN_HAND, hit);
		// taken up, everything comes along; and out again
		helper.getBlockState(MEAT).useWithoutItem(helper.getLevel(), hunter, hit);
		int back = Carried.count(hunter, MistinnItems.SLUMBER_ARROW);
		helper.setBlock(MEAT, GearBlocks.BLOODY_HAUNCH);
		helper.getBlockState(MEAT).useItemOn(five, helper.getLevel(), hunter, InteractionHand.MAIN_HAND, hit);
		hunter.level().getServer().getPlayerList().remove(hunter);
		helper.assertTrue(one.getCount() == 1 && back == 2 && other.getCount() == 5 && five.getCount() == 1, "one is not enough, two go in, and one kind only: "
			+ one.getCount() + ", " + back + ", " + other.getCount() + ", " + five.getCount());
		helper.succeedWhen(() -> {
			helper.assertTrue(BeastAilment.holding(beast) == BeastAilment.SLEEP, "it sleeps over its meal");
			helper.assertTrue(helper.getBlockState(MEAT).is(GearBlocks.BLOODY_HAUNCH), "with some of it left");
			beast.discard();
			helper.setBlock(MEAT, Blocks.AIR);
		});
	}

	/** One that is riven, and one the mist has eaten, are not to be had with it. */
	@GameTest(maxTicks = 200, padding = 26)
	public void someAreNotToBeHad(final GameTestHelper helper) {
		HuntBeast riven = beast(helper);
		Frenzy.drive(riven, 2);
		HuntBeast bitten = beast(helper);
		bitten.setMark(BeastMark.MISTBITTEN);
		helper.setBlock(MEAT, GearBlocks.BLOODY_HAUNCH);
		helper.runAfterDelay(160, () -> {
			boolean left = helper.getBlockState(MEAT).is(GearBlocks.BLOODY_HAUNCH) && !riven.ailments().meal().eating() && !bitten.ailments().meal().eating();
			riven.discard();
			bitten.discard();
			helper.setBlock(MEAT, Blocks.AIR);
			helper.assertTrue(left, "nobody has touched it");
			helper.succeed();
		});
	}
}
