package life.shizune.mistinn.test;

import life.shizune.mistinn.enemy.Openings;
import life.shizune.mistinn.enemy.StaggerService;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.entity.monster.Guardian;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.entity.monster.illager.Evoker;
import net.minecraft.world.entity.monster.illager.Pillager;
import net.minecraft.world.entity.projectile.throwableitemprojectile.Snowball;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.GameType;

/** The moment each creature of the wild leaves itself open, and that it is not open the rest of the time. */
public final class MistinnOpeningsTest {
	/** A phantom struck as it circles flies on; struck as it dives it drops, and is then wary. */
	@GameTest(maxTicks = 80)
	public void aDivingPhantomDrops(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		Mob phantom = helper.spawn(EntityTypes.PHANTOM, new BlockPos(3, 7, 3));
		strike(hunter, phantom);
		boolean circling = StaggerService.staggered(phantom);
		WrappedGoal dive = phantom.getGoalSelector().getAvailableGoals().stream().filter(goal -> goal.getGoal() instanceof Openings.Swoop).findFirst().orElseThrow();
		dive.start();
		strike(hunter, phantom);
		boolean diving = StaggerService.staggered(phantom);
		boolean over = !dive.isRunning();
		double from = phantom.getY();
		helper.runAfterDelay(8, () -> {
			double fell = from - phantom.getY();
			boolean wary = Openings.wary(phantom);
			phantom.discard();
			gone(hunter);
			helper.assertFalse(circling, "one that circles is not open");
			helper.assertTrue(diving && over, "one that dives is caught, and its dive is over");
			helper.assertTrue(fell > 2.0, "it drops: " + fell);
			helper.assertTrue(wary, "and is wary after");
			helper.succeed();
		});
	}

	/** A witch struck as she drinks loses the bottle, and what was in it. */
	@GameTest(maxTicks = 80)
	public void aDrinkingWitchSpills(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		Witch witch = helper.spawn(EntityTypes.WITCH, new BlockPos(3, 2, 3));
		strike(hunter, witch);
		boolean idle = StaggerService.staggered(witch);
		witch.setItemSlot(EquipmentSlot.MAINHAND, PotionContents.createItemStack(Items.POTION, Potions.HEALING));
		witch.setUsingItem(true);
		strike(hunter, witch);
		boolean caught = StaggerService.staggered(witch);
		boolean spilt = !witch.isDrinkingPotion() && witch.getMainHandItem().isEmpty();
		witch.discard();
		gone(hunter);
		helper.assertFalse(idle, "with nothing at her lips she is not open");
		helper.assertTrue(caught && spilt, "drinking, she is, and the bottle is gone: " + caught + ", " + spilt);
		helper.succeed();
	}

	/** An evoker struck as it begins a spell never finishes it. */
	@GameTest(maxTicks = 200)
	public void aCastingEvokerLosesTheSpell(final GameTestHelper helper) {
		ServerPlayer hunter = here(helper);
		Evoker evoker = helper.spawn(EntityTypes.EVOKER, new BlockPos(5, 2, 5));
		int[] caught = {-1};
		helper.onEachTick(() -> {
			if (caught[0] >= 0) {
				return;
			}
			evoker.setTarget(hunter);
			if (evoker.isCastingSpell()) {
				strike(hunter, evoker);
				caught[0] = (int) helper.getTick();
				helper.assertTrue(StaggerService.staggered(evoker) && !evoker.isCastingSpell(), "its arms come down");
			}
		});
		helper.succeedWhen(() -> {
			helper.assertTrue(caught[0] >= 0 && helper.getTick() > caught[0] + 30, "not yet");
			// the warm-up is twenty ticks: by now a spell that went on would have shown
			int made = helper.getLevel().getEntitiesOfClass(Entity.class, evoker.getBoundingBox().inflate(16.0),
				entity -> entity.getType() == EntityTypes.EVOKER_FANGS || entity.getType() == EntityTypes.VEX).size();
			evoker.discard();
			gone(hunter);
			helper.assertTrue(made == 0, "and nothing comes of the spell: " + made);
		});
	}

	/** A hunter who stands in the test's own ground, where the creature can see them. */
	private static ServerPlayer here(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		BlockPos at = helper.absolutePos(new BlockPos(1, 2, 1));
		hunter.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
		return hunter;
	}

	/** A blade does not put a blaze out; a snowball does, and it comes down. */
	@GameTest(maxTicks = 80)
	public void aBlazeIsPutOut(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		Mob blaze = helper.spawn(EntityTypes.BLAZE, new BlockPos(3, 7, 3));
		strike(hunter, blaze);
		boolean blade = StaggerService.staggered(blaze);
		Snowball snow = new Snowball(helper.getLevel(), hunter, new ItemStack(Items.SNOWBALL));
		blaze.damageCooldownTime = 0;
		blaze.hurtServer(helper.getLevel(), hunter.damageSources().thrown(snow, hunter), 3.0F);
		boolean put = StaggerService.staggered(blaze);
		double from = blaze.getY();
		helper.runAfterDelay(10, () -> {
			double fell = from - blaze.getY();
			blaze.discard();
			gone(hunter);
			helper.assertFalse(blade, "a blade does not put it out");
			helper.assertTrue(put && fell > 1.0, "snow does, and it drops: " + put + ", " + fell);
			helper.succeed();
		});
	}

	/** A ghast struck with its mouth open spits nothing, and comes down. */
	@GameTest(maxTicks = 80)
	public void aGhastChokes(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		Ghast ghast = helper.spawn(EntityTypes.GHAST, new BlockPos(4, 30, 4));
		strike(hunter, ghast);
		boolean shut = StaggerService.staggered(ghast);
		// its goal of fireballs shuts its mouth again whenever it ends
		ghast.getGoalSelector().getAvailableGoals().forEach(WrappedGoal::start);
		ghast.setCharging(true);
		strike(hunter, ghast);
		boolean caught = StaggerService.staggered(ghast) && !ghast.isCharging();
		double from = ghast.getY();
		helper.runAfterDelay(10, () -> {
			double fell = from - ghast.getY();
			ghast.discard();
			gone(hunter);
			helper.assertFalse(shut, "with its mouth shut it is not open");
			helper.assertTrue(caught && fell > 3.0, "about to spit, it chokes and drops: " + caught + ", " + fell);
			helper.succeed();
		});
	}

	/** A guardian struck as its beam burns loses it. */
	@GameTest(maxTicks = 200)
	public void aGuardiansBeamBreaks(final GameTestHelper helper) {
		ServerPlayer hunter = here(helper);
		Guardian guardian = helper.spawn(EntityTypes.GUARDIAN, new BlockPos(6, 2, 6));
		strike(hunter, guardian);
		boolean idle = StaggerService.staggered(guardian);
		helper.onEachTick(() -> guardian.setTarget(hunter));
		helper.succeedWhen(() -> {
			helper.assertTrue(guardian.hasActiveAttackTarget(), "no beam yet");
			strike(hunter, guardian);
			boolean caught = StaggerService.staggered(guardian);
			boolean beam = guardian.hasActiveAttackTarget();
			guardian.discard();
			gone(hunter);
			helper.assertFalse(idle, "with no beam it is not open");
			helper.assertTrue(caught && !beam, "its beam breaks: " + caught + ", " + beam);
		});
	}

	/** A pillager struck as it winds its crossbow has it slip. */
	@GameTest(maxTicks = 200)
	public void aPillagersStringSlips(final GameTestHelper helper) {
		ServerPlayer hunter = here(helper);
		Pillager pillager = helper.spawn(EntityTypes.PILLAGER, new BlockPos(6, 2, 6));
		pillager.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.CROSSBOW));
		helper.onEachTick(() -> pillager.setTarget(hunter));
		helper.succeedWhen(() -> {
			helper.assertTrue(pillager.isChargingCrossbow() && pillager.isUsingItem(), "not winding yet");
			strike(hunter, pillager);
			boolean caught = StaggerService.staggered(pillager);
			boolean winding = pillager.isChargingCrossbow() || pillager.isUsingItem();
			boolean loaded = CrossbowItem.isCharged(pillager.getMainHandItem());
			pillager.discard();
			gone(hunter);
			helper.assertTrue(caught && !winding && !loaded, "the string slips: " + caught + ", " + winding + ", " + loaded);
		});
	}

	/** A blow of a hunter's. */
	private static void strike(final ServerPlayer hunter, final Mob mob) {
		mob.damageCooldownTime = 0;
		mob.hurtServer(hunter.level(), hunter.damageSources().playerAttack(hunter), 1.0F);
	}

	private static void gone(final ServerPlayer hunter) {
		hunter.level().getServer().getPlayerList().remove(hunter);
	}
}
