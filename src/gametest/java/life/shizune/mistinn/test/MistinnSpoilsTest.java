package life.shizune.mistinn.test;

import life.shizune.mistinn.achievement.AchievementService;
import life.shizune.mistinn.keeper.RustWheel;
import life.shizune.mistinn.registry.MistinnEntities;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.salt.SaltService;
import life.shizune.mistinn.salt.Spoils;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** A creature's salt goes to all who drew its blood, and to no one who only stood by. */
public final class MistinnSpoilsTest {
	@GameTest(maxTicks = 40)
	public void sharedByAllWhoStruck(final GameTestHelper helper) {
		ServerPlayer first = hunter(helper);
		ServerPlayer last = hunter(helper);
		ServerPlayer idle = hunter(helper);
		Husk husk = helper.spawn(EntityTypes.HUSK, new BlockPos(2, 2, 2));
		husk.setNoAi(true);
		int whole = SaltService.rewardFor(husk);
		husk.hurtServer(helper.getLevel(), first.damageSources().playerAttack(first), 5.0F);
		husk.hurtServer(helper.getLevel(), last.damageSources().playerAttack(last), 500.0F);
		int each = Spoils.share(whole, 2);
		helper.assertTrue(husk.isDeadOrDying(), "it falls to the second blow");
		helper.assertTrue(each * 2 > whole && each < whole, "two get more than one would, and each a little less: " + each + " of " + whole);
		helper.assertTrue(SaltService.get(first) == each && SaltService.get(last) == each, "the first to strike is paid as the last is: "
			+ SaltService.get(first) + ", " + SaltService.get(last));
		helper.assertTrue(SaltService.get(idle) == 0, "and who only watched is not: " + SaltService.get(idle));

		Husk alone = helper.spawn(EntityTypes.HUSK, new BlockPos(2, 2, 2));
		alone.setNoAi(true);
		alone.hurtServer(helper.getLevel(), idle.damageSources().playerAttack(idle), 500.0F);
		helper.assertTrue(SaltService.get(idle) == SaltService.rewardFor(alone) && SaltService.get(first) == each, "alone, all of it: " + SaltService.get(idle));
		helper.succeed();
	}

	@GameTest(maxTicks = 40)
	public void aPrizeCountsThoseBeside(final GameTestHelper helper) {
		ServerPlayer first = hunter(helper);
		ServerPlayer last = hunter(helper);
		ServerPlayer beside = hunter(helper);
		ServerPlayer away = hunter(helper);
		away.snapTo(away.position().add(0.0, 40.0, 0.0));
		Husk husk = helper.spawn(EntityTypes.HUSK, new BlockPos(2, 2, 2));
		husk.setNoAi(true);
		husk.hurtServer(helper.getLevel(), first.damageSources().playerAttack(first), 5.0F);
		java.util.List<ServerPlayer> paid = Spoils.split(last, husk, 800, 32.0);
		helper.assertTrue(paid.contains(first) && paid.contains(last) && paid.contains(beside) && !paid.contains(away), "all who struck or stood by, and no one far off: " + paid);
		int each = Spoils.share(800, paid.size());
		helper.assertTrue(SaltService.get(first) == each && SaltService.get(last) == each && SaltService.get(beside) == each, "and each the same: "
			+ SaltService.get(first) + ", " + SaltService.get(last) + ", " + SaltService.get(beside));
		helper.succeed();
	}

	/** A keeper brought down together leaves each hunter its weapon and the same salt. */
	@GameTest(maxTicks = 40)
	public void aKeeperPaysAllWhoFought(final GameTestHelper helper) {
		ServerPlayer first = hunter(helper);
		ServerPlayer last = hunter(helper);
		RustWheel wheel = helper.spawn(MistinnEntities.RUST_WHEEL, new BlockPos(2, 2, 2));
		wheel.setNoAi(true);
		wheel.leave(helper.getLevel(), last.damageSources().playerAttack(last), MistinnItems.RUST_RIM, 4000, AchievementService.RUST_WHEEL, 4);
		int rims = helper.getLevel().getEntitiesOfClass(ItemEntity.class, wheel.getBoundingBox().inflate(4.0), e -> e.getItem().is(MistinnItems.RUST_RIM))
			.stream().mapToInt(e -> e.getItem().getCount()).sum();
		wheel.discard();
		helper.assertTrue(rims >= 2, "a rim for each: " + rims);
		helper.assertTrue(SaltService.get(first) == SaltService.get(last) && SaltService.get(last) > 0, "and the salt split evenly: "
			+ SaltService.get(first) + ", " + SaltService.get(last));
		helper.succeed();
	}

	/** A hunter past their first hunt, whose own reward would be counted in otherwise. */
	private static ServerPlayer hunter(final GameTestHelper helper) {
		ServerPlayer player = MockHunter.in(helper, GameType.SURVIVAL);
		player.snapTo(helper.absoluteVec(new Vec3(1.5, 2.0, 1.5)));
		Husk first = helper.spawn(EntityTypes.HUSK, new BlockPos(2, 2, 2));
		first.hurtServer(helper.getLevel(), player.damageSources().playerAttack(player), 500.0F);
		SaltService.set(player, 0);
		return player;
	}
}
