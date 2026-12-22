package life.shizune.mistinn.test;

import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.body.Wounds;
import life.shizune.mistinn.body.WoundService;
import life.shizune.mistinn.medical.TourniquetItem;
import life.shizune.mistinn.medical.TreatmentItem;
import life.shizune.mistinn.medical.TreatmentService;
import life.shizune.mistinn.registry.MistinnItems;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;

/** A hunter's own medicine goes to the teammate in front of them who needs it, and only while the two stay together. */
public final class MistinnTendingTest {
	private static ServerPlayer hunter(final GameTestHelper helper, final int x) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		BlockPos at = helper.absolutePos(new BlockPos(x, 2, 2));
		hunter.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
		return hunter;
	}

	private static void bleed(final ServerPlayer hunter) {
		Wounds wounds = WoundService.get(hunter);
		WoundService.set(hunter, wounds.with(BodyPart.LEFT_ARM, wounds.get(BodyPart.LEFT_ARM).bleeding(true)));
	}

	private static InteractionResult tend(final ServerPlayer hunter, final ServerPlayer patient) {
		ItemStack held = hunter.getMainHandItem();
		return ((TreatmentItem) held.getItem()).interactLivingEntity(held, hunter, patient, InteractionHand.MAIN_HAND);
	}

	private static void leave(final GameTestHelper helper, final ServerPlayer... hunters) {
		for (ServerPlayer hunter : hunters) {
			helper.getLevel().getServer().getPlayerList().remove(hunter);
		}
	}

	@GameTest(maxTicks = 100)
	public void tourniquetGoesToTheOneBleeding(final GameTestHelper helper) {
		ServerPlayer medic = hunter(helper, 1);
		ServerPlayer patient = hunter(helper, 3);
		medic.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(MistinnItems.TOURNIQUET, 2));
		boolean unhurt = tend(medic, patient) == InteractionResult.PASS && !TreatmentService.active(medic);
		bleed(patient);
		bleed(medic);
		medic.setShiftKeyDown(true);
		boolean crouched = tend(medic, patient) == InteractionResult.PASS;
		medic.setShiftKeyDown(false);
		tend(medic, patient);
		boolean begun = TreatmentService.active(medic) && !TreatmentService.active(patient);
		helper.runAfterDelay(TourniquetItem.USE_TICKS + 3, () -> {
			boolean tied = WoundService.get(patient).get(BodyPart.LEFT_ARM).tied();
			boolean own = WoundService.get(medic).get(BodyPart.LEFT_ARM).tied();
			int left = medic.getMainHandItem().getCount();
			// the button is still down: the last one is not used up on the medic
			medic.getMainHandItem().use(medic.level(), medic, InteractionHand.MAIN_HAND);
			boolean waits = !TreatmentService.active(medic);
			leave(helper, medic, patient);
			helper.assertTrue(unhurt, "a teammate with nothing wrong is left alone");
			helper.assertTrue(crouched, "crouched, a hunter sees to themself");
			helper.assertTrue(begun, "the one with the tourniquet does the work");
			helper.assertTrue(tied && !own, "and the teammate's arm is tied, not their own");
			helper.assertTrue(left == 1, "one is spent, from the medic's hand: " + left + " left");
			helper.assertTrue(waits, "holding the button does not go on to the medic");
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 100)
	public void walkingOffBreaksIt(final GameTestHelper helper) {
		ServerPlayer medic = hunter(helper, 1);
		ServerPlayer patient = hunter(helper, 3);
		medic.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(MistinnItems.TOURNIQUET));
		bleed(patient);
		tend(medic, patient);
		helper.runAfterDelay(10, () -> {
			boolean going = TreatmentService.active(medic);
			patient.snapTo(patient.getX() + 5.0, patient.getY(), patient.getZ());
			helper.runAfterDelay(3, () -> {
				boolean broken = !TreatmentService.active(medic);
				int left = medic.getMainHandItem().getCount();
				leave(helper, medic, patient);
				helper.assertTrue(going && broken, "a teammate who walks off breaks it off");
				helper.assertTrue(left == 1, "and nothing is spent");
				helper.succeed();
			});
		});
	}
}
