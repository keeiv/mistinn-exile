package life.shizune.mistinn.test;

import life.shizune.mistinn.enemy.Openings;
import life.shizune.mistinn.enemy.Overreach;
import life.shizune.mistinn.enemy.StaggerService;
import life.shizune.mistinn.enemy.WindupService;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.stamina.RollService;
import life.shizune.mistinn.weapon.ParryService;
import life.shizune.mistinn.weapon.WeaponMaterial;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.LeapAtTargetGoal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.monster.Enderman;
import net.minecraft.world.entity.monster.breeze.Breeze;
import net.minecraft.world.entity.projectile.hurtingprojectile.windcharge.BreezeWindCharge;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** More of the moments a creature leaves itself open, beside those of {@link MistinnOpeningsTest}. */
public final class MistinnMoreOpeningsTest {
	private static ServerPlayer hunter(final GameTestHelper helper, final Vec3 where) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		Vec3 at = helper.absoluteVec(where);
		hunter.snapTo(at.x, at.y, at.z, 0.0F, 0.0F);
		return hunter;
	}

	private static void floor(final GameTestHelper helper) {
		BlockPos.betweenClosed(0, 1, 0, 7, 1, 7).forEach(pos -> helper.setBlock(pos, Blocks.STONE));
	}

	private static void strike(final ServerPlayer hunter, final Mob mob) {
		mob.damageCooldownTime = 0;
		mob.hurtServer(hunter.level(), hunter.damageSources().playerAttack(hunter), 1.0F);
	}

	private static void check(final GameTestHelper helper, final boolean ok, final String what) {
		helper.assertTrue(ok, Component.literal(what));
	}

	/** A spider struck as it stands is only struck; one struck in the middle of its leap goes over on its back. */
	@GameTest(maxTicks = 60)
	public void aLeapingSpiderGoesOver(final GameTestHelper helper) {
		floor(helper);
		ServerPlayer hunter = hunter(helper, new Vec3(1.5, 2.0, 1.5));
		Mob spider = helper.spawn(EntityTypes.SPIDER, new Vec3(4.5, 2.0, 1.5));
		helper.runAfterDelay(5, () -> {
			WrappedGoal leap = spider.getGoalSelector().getAvailableGoals().stream().filter(goal -> goal.getGoal() instanceof LeapAtTargetGoal).findFirst().orElseThrow();
			// it may have seen the hunter and gone for them by itself
			leap.stop();
			spider.setOnGround(true);
			strike(hunter, spider);
			check(helper, !StaggerService.staggered(spider), "one with its feet on the ground is not open");
			spider.setTarget(hunter);
			for (int i = 0; i < 400 && !leap.canUse(); i++) {
				spider.snapTo(helper.absoluteVec(new Vec3(4.5, 2.0, 1.5)));
			}
			leap.start();
			spider.setOnGround(false);
			strike(hunter, spider);
			StaggerService.Stagger lying = spider.getAttached(StaggerService.STAGGER);
			check(helper, lying != null && lying.way() == StaggerService.Way.ON_ITS_BACK, "one in the air goes over");
			StaggerService.stagger(spider, 90, new Vec3(1.0, 0.0, 0.0));
			check(helper, spider.getAttached(StaggerService.STAGGER).way() == StaggerService.Way.ON_ITS_BACK && StaggerService.remaining(spider) >= 89,
				"and one struck as it lies there only lies there for longer");
			check(helper, !leap.isRunning() && Openings.wary(spider), "its leap is over, and it is wary after");
			hunter.level().getServer().getPlayerList().remove(hunter);
			helper.succeed();
		});
	}

	/** A skeleton struck as it nocks its arrow only loses the shot; struck with the bow drawn, the string goes, and it has to come closer. */
	@GameTest(maxTicks = 60)
	public void aDrawnBowSnaps(final GameTestHelper helper) {
		floor(helper);
		ServerPlayer hunter = hunter(helper, new Vec3(1.5, 2.0, 1.5));
		Mob skeleton = helper.spawnWithNoFreeWill(EntityTypes.SKELETON, new Vec3(4.5, 2.0, 1.5));
		skeleton.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
		skeleton.startUsingItem(InteractionHand.MAIN_HAND);
		helper.runAfterDelay(3, () -> {
			strike(hunter, skeleton);
			check(helper, !StaggerService.staggered(skeleton) && skeleton.isHolding(Items.BOW), "just begun, the string holds");
			skeleton.startUsingItem(InteractionHand.MAIN_HAND);
		});
		helper.runAfterDelay(18, () -> {
			strike(hunter, skeleton);
			check(helper, StaggerService.staggered(skeleton) && skeleton.getMainHandItem().isEmpty(), "drawn, it goes: " + skeleton.getTicksUsingItem());
			check(helper, !helper.getEntities(EntityTypes.ITEM).isEmpty(), "and a piece of it lies there");
			hunter.level().getServer().getPlayerList().remove(hunter);
			helper.succeed();
		});
	}

	/** A vindicator whose hunter steps aside leaves its axe in the tree behind them, stands there however it is struck, and has it out in the end. */
	@GameTest(maxTicks = 140)
	public void anAxeSticksInWood(final GameTestHelper helper) {
		floor(helper);
		BlockPos.betweenClosed(5, 2, 2, 5, 4, 4).forEach(pos -> helper.setBlock(pos, Blocks.OAK_LOG));
		ServerPlayer hunter = hunter(helper, new Vec3(4.0, 2.0, 3.5));
		Mob vindicator = helper.spawnWithNoFreeWill(EntityTypes.VINDICATOR, new Vec3(2.6, 2.0, 3.5));
		vindicator.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_AXE));
		WindupService.intercept(vindicator, helper.getLevel(), hunter);
		helper.runAfterDelay(2, () -> hunter.snapTo(helper.absoluteVec(new Vec3(4.4, 2.0, 3.5)), 0.0F, 0.0F));
		helper.runAfterDelay(3, () -> RollService.request(hunter, 0.0F));
		boolean[] seen = new boolean[1];
		helper.onEachTick(() -> {
			StaggerService.Stagger stagger = vindicator.getAttached(StaggerService.STAGGER);
			if (!seen[0] && stagger != null) {
				seen[0] = true;
				check(helper, stagger.way() == StaggerService.Way.AXE_STUCK, "it is fast in the wood: " + stagger.way());
				helper.runAfterDelay(20, () -> {
					Vec3 stood = vindicator.position();
					vindicator.setDeltaMovement(-1.5, 0.3, 0.0);
					helper.runAfterDelay(20, () -> check(helper, vindicator.position().distanceTo(stood) < 0.4, "it does not let go: " + vindicator.position().distanceTo(stood)));
				});
				helper.runAfterDelay(Overreach.STUCK + 2, () -> {
					check(helper, !StaggerService.staggered(vindicator) && vindicator.isHolding(Items.IRON_AXE), "and has it out in the end");
					hunter.level().getServer().getPlayerList().remove(hunter);
					helper.succeed();
				});
			}
		});
	}

	/** A ravager whose hunter rolls out from under its blow runs on into the wall behind them, and stands there dazed; with nothing there it only runs on. */
	@GameTest(maxTicks = 60)
	public void aChargeEndsAtTheWall(final GameTestHelper helper) {
		this.charge(helper, true);
	}

	@GameTest(maxTicks = 60)
	public void aChargeIntoTheOpenIsOnlyAMiss(final GameTestHelper helper) {
		this.charge(helper, false);
	}

	private void charge(final GameTestHelper helper, final boolean wall) {
		floor(helper);
		if (wall) {
			BlockPos.betweenClosed(6, 2, 0, 6, 4, 7).forEach(pos -> helper.setBlock(pos, Blocks.STONE_BRICKS));
		}
		ServerPlayer hunter = hunter(helper, new Vec3(5.2, 2.0, 3.5));
		Mob ravager = helper.spawnWithNoFreeWill(EntityTypes.RAVAGER, new Vec3(3.2, 2.0, 3.5));
		WindupService.intercept(ravager, helper.getLevel(), hunter);
		helper.runAfterDelay(6, () -> RollService.request(hunter, 0.0F));
		helper.runAfterDelay(30, () -> {
			StaggerService.Stagger stagger = ravager.getAttached(StaggerService.STAGGER);
			check(helper, wall == (stagger != null && stagger.way() == StaggerService.Way.DAZED), "dazed: " + stagger + " with a wall " + wall);
			ravager.discard();
			hunter.level().getServer().getPlayerList().remove(hunter);
			helper.succeed();
		});
	}

	/** An enderman struck where it stands is only struck; struck as it arrives it is caught, and cannot step away. */
	@GameTest(maxTicks = 60)
	public void anEndermanArrivesOffBalance(final GameTestHelper helper) {
		floor(helper);
		ServerPlayer hunter = hunter(helper, new Vec3(1.5, 2.0, 1.5));
		Enderman enderman = helper.spawnWithNoFreeWill(EntityTypes.ENDERMAN, new Vec3(4.5, 2.0, 1.5));
		strike(hunter, enderman);
		check(helper, !StaggerService.staggered(enderman), "one that has stood there is not open");
		Vec3 to = helper.absoluteVec(new Vec3(3.5, 2.0, 5.5));
		check(helper, enderman.teleport(to.x, to.y, to.z), "it steps across");
		helper.runAfterDelay(6, () -> {
			strike(hunter, enderman);
			check(helper, StaggerService.staggered(enderman), "just arrived, it is");
			check(helper, !enderman.teleport(to.x, to.y, to.z - 3.0), "and it is held there");
			enderman.discard();
			hunter.level().getServer().getPlayerList().remove(hunter);
			helper.succeed();
		});
	}

	/** A guard timed to a breeze's wind sends it back, and the breeze it finds is left without any. */
	@GameTest(maxTicks = 80)
	public void theWindGoesBack(final GameTestHelper helper) {
		floor(helper);
		ServerPlayer hunter = hunter(helper, new Vec3(1.5, 2.0, 3.5));
		hunter.setYRot(-90.0F);
		hunter.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(MistinnItems.WEAPONS.get(WeaponStyle.SLASH).get(WeaponMaterial.IRON)));
		Mob breeze = helper.spawnWithNoFreeWill(EntityTypes.BREEZE, new Vec3(6.5, 2.0, 3.5));
		BreezeWindCharge wind = new BreezeWindCharge((Breeze) breeze, helper.getLevel());
		Vec3 from = helper.absoluteVec(new Vec3(4.2, 2.9, 3.5));
		wind.snapTo(from.x, from.y, from.z);
		wind.setDeltaMovement(-0.7, 0.0, 0.0);
		check(helper, ParryService.raise(hunter), "the guard goes up");
		helper.getLevel().addFreshEntity(wind);
		helper.runAfterDelay(20, () -> {
			StaggerService.Stagger stagger = breeze.getAttached(StaggerService.STAGGER);
			check(helper, stagger != null && stagger.way() == StaggerService.Way.WINDLESS, "it is down: " + stagger);
			breeze.discard();
			hunter.level().getServer().getPlayerList().remove(hunter);
			helper.succeed();
		});
	}
}
