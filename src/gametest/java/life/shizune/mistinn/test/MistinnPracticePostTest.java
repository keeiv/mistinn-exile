package life.shizune.mistinn.test;

import life.shizune.mistinn.edge.Edge;
import life.shizune.mistinn.home.PracticePost;
import life.shizune.mistinn.home.PracticeRounds;
import life.shizune.mistinn.registry.HomeEntities;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.weapon.HeavyReach;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** 練習樁: it stands any blow, tells what it was worth, and costs the weapon nothing. */
public final class MistinnPracticePostTest {
	private static final BlockPos SPOT = new BlockPos(3, 2, 3);

	private static PracticePost stand(final GameTestHelper helper, final ServerPlayer hunter) {
		helper.setBlock(SPOT.below(), Blocks.STONE);
		hunter.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(HomeEntities.PRACTICE_POST_ITEM));
		BlockPos under = helper.absolutePos(SPOT.below());
		hunter.getMainHandItem().useOn(new UseOnContext(hunter, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atBottomCenterOf(under.above()), Direction.UP, under, false)));
		helper.assertTrue(hunter.getMainHandItem().isEmpty(), "the post is out of the hand");
		return helper.getEntities(HomeEntities.PRACTICE_POST).getFirst();
	}

	/** Set up, struck past any body's health, knocked about, and taken up again. */
	@GameTest(maxTicks = 40)
	public void aPostStandsAnythingAndComesUpAgain(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		PracticePost post = stand(helper, hunter);
		Vec3 at = post.position();
		DamageSource blow = level.damageSources().playerAttack(hunter);
		hunter.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(MistinnItems.ANCHOR_BLADE));
		helper.assertTrue(HeavyReach.attackable(hunter, post) || !hunter.hasLineOfSight(post), "a heavy blow may fall on it");
		helper.assertTrue(post.hurtServer(level, blow, 5000.0F) && post.isAlive() && post.getHealth() == post.getMaxHealth(), "no blow is too much for it");
		helper.assertTrue(PracticeRounds.at(hunter), "the hunter is at it");
		post.knockback(3.0, 1.0, 1.0, blow, 5.0F);
		post.push(new Vec3(1.0, 1.0, 1.0));
		helper.runAfterDelay(5, () -> {
			helper.assertTrue(post.position().distanceTo(at) < 0.01, "it stays where it is staked: " + post.position() + " not " + at);
			hunter.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
			post.interact(hunter, InteractionHand.MAIN_HAND, Vec3.ZERO);
			helper.assertTrue(post.isAlive(), "a hand laid on it does not take it up");
			hunter.setShiftKeyDown(true);
			post.interact(hunter, InteractionHand.MAIN_HAND, Vec3.ZERO);
			helper.assertTrue(post.isRemoved() && hunter.getMainHandItem().is(HomeEntities.PRACTICE_POST_ITEM), "one who crouches gets it back");
			helper.succeed();
		});
	}

	/** Light blows on straw leave the blade as it was; the first on something alive does not. */
	@GameTest(maxTicks = 20)
	public void strawCostsTheWeaponNothing(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		PracticePost post = stand(helper, hunter);
		ItemStack blade = new ItemStack(MistinnItems.ANCHOR_BLADE);
		hunter.setItemInHand(InteractionHand.MAIN_HAND, blade);
		post.hurtServer(level, level.damageSources().playerAttack(hunter), 6.0F);
		for (int i = 0; i < 5; i++) {
			blade.postHurtEnemy(post, hunter);
			Edge.landed(hunter, blade, Edge.HEAVY, true);
		}
		helper.assertTrue(blade.getDamageValue() == 0 && Edge.lost(blade) == 0, "straw wears nothing: " + blade.getDamageValue() + ", " + Edge.lost(blade));
		Zombie zombie = helper.spawn(EntityTypes.ZOMBIE, SPOT.offset(1, 0, 1));
		zombie.setNoAi(true);
		zombie.hurtServer(level, level.damageSources().playerAttack(hunter), 2.0F);
		helper.assertTrue(!PracticeRounds.at(hunter), "a blow on something alive ends the practice");
		blade.postHurtEnemy(zombie, hunter);
		helper.assertTrue(blade.getDamageValue() > 0 && Edge.lost(blade) > 0, "and wears as ever");
		helper.succeed();
	}
}
