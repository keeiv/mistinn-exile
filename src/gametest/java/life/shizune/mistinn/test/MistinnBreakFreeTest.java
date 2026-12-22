package life.shizune.mistinn.test;

import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.enemy.BreakFree;
import life.shizune.mistinn.enemy.ExecutionMove;
import life.shizune.mistinn.enemy.ExecutionService;
import life.shizune.mistinn.enemy.ExecutionService.Sequence;
import life.shizune.mistinn.enemy.StaggerService;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.stamina.StaminaService;
import life.shizune.mistinn.weapon.ParryService;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;

/** A hunter in a finisher's hold throws the creature off with the guard key: in time, armed, with breath for it, and once. */
public final class MistinnBreakFreeTest {
	@GameTest
	public void onceInTimeAndArmed(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		hunter.snapTo(helper.absoluteVec(new net.minecraft.world.phys.Vec3(1.5, 2.0, 1.5)));
		Mob husk = helper.spawn(EntityTypes.HUSK, 2, 2, 1);
		husk.setNoAi(true);
		BodyService.set(hunter, BodyService.get(hunter).with(BodyPart.LEFT_LEG, 0.0F).with(BodyPart.RIGHT_LEG, 0.0F));

		seize(hunter, husk, 3);
		helper.assertTrue(!ParryService.raise(hunter) && ExecutionService.gripped(hunter), "with bare hands there is no way out");
		hunter.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(MistinnItems.ANCHOR_BLADE));
		seize(hunter, husk, BreakFree.WINDOW + 5);
		ParryService.raise(hunter);
		helper.assertTrue(ExecutionService.gripped(hunter), "nor once the creature has a firm hold");

		seize(hunter, husk, 3);
		float before = StaminaService.get(hunter);
		ParryService.raise(hunter);
		helper.assertTrue(!ExecutionService.gripped(hunter) && !husk.hasAttached(ExecutionService.SEQUENCE), "armed and in time, both are let go");
		helper.assertTrue(StaggerService.staggered(husk), "the creature reels");
		helper.assertTrue(Math.abs(before - StaminaService.get(hunter) - BreakFree.COST) < 0.01F, "for its breath: " + StaminaService.get(hunter));

		StaminaService.restore(hunter, 100.0F);
		seize(hunter, husk, 3);
		ParryService.raise(hunter);
		helper.assertTrue(ExecutionService.gripped(hunter), "the second time there is no letting go");
		ExecutionService.release(hunter);
		hunter.discard();
		helper.succeed();
	}

	private static void seize(final ServerPlayer hunter, final Mob husk, final int ago) {
		long start = hunter.level().getGameTime() - ago;
		hunter.setAttached(ExecutionService.SEQUENCE, new Sequence(husk.getId(), start, 0.0F, false, false, ExecutionMove.GRAPPLE_BITE.ordinal()));
		husk.setAttached(ExecutionService.SEQUENCE, new Sequence(hunter.getId(), start, 0.0F, true, false, ExecutionMove.GRAPPLE_BITE.ordinal()));
	}
}
