package life.shizune.mistinn.test;

import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.body.Hands;
import life.shizune.mistinn.boss.Observation;
import life.shizune.mistinn.boss.PlayerAction;
import life.shizune.mistinn.cunning.Wits;
import life.shizune.mistinn.enemy.ExecutionMove;
import life.shizune.mistinn.enemy.ExecutionService;
import life.shizune.mistinn.grid.GridInventory;
import life.shizune.mistinn.grid.GridService;
import life.shizune.mistinn.grid.QuickUse;
import life.shizune.mistinn.medical.PainkillerItem;
import life.shizune.mistinn.medical.TreatmentItem;
import life.shizune.mistinn.medical.TreatmentService;
import life.shizune.mistinn.path.ApostleEyes;
import life.shizune.mistinn.path.Floored;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.rift.HeraldMind;
import life.shizune.mistinn.skill.MindPerks;
import life.shizune.mistinn.skill.SkillService;
import life.shizune.mistinn.skill.SkillTree;
import life.shizune.mistinn.skill.Skills;
import life.shizune.mistinn.skill.SlideService;
import life.shizune.mistinn.skytow.Skytow;
import life.shizune.mistinn.skytow.SkytowRescue;
import life.shizune.mistinn.skytow.SkytowService;
import life.shizune.mistinn.skytow.SkytowSnares;
import life.shizune.mistinn.stamina.RollService;
import life.shizune.mistinn.team.DownService;
import life.shizune.mistinn.team.RescueService;
import life.shizune.mistinn.weapon.ParryService;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/**
 * One pair of hands: whatever a hunter eats, binds, charges or drags is put down for the next thing they do with them,
 * and a meal is broken off by the same things from the pouch as from the hand.
 */
public final class MistinnHandsTest {
	/** Every move of the hunter's own, and being put down, breaks off a meal from the pouch as it does a treatment. */
	@GameTest(maxTicks = 40)
	public void aMealFromThePouchIsBrokenOff(final GameTestHelper helper) {
		breaksOff(helper, "a roll", hunter -> RollService.request(hunter, 0.0F));
		breaksOff(helper, "a slide", hunter -> SlideService.request(hunter, 0.0F));
		breaksOff(helper, "a guard", ParryService::raise);
		breaksOff(helper, "a heavy blow being charged", MistinnHandsTest::charge);
		breaksOff(helper, "a light blow", MistinnHandsTest::strike);
		breaksOff(helper, "being floored", hunter -> Floored.floor(hunter, hunter, 40, false));
		helper.succeed();
	}

	private static void breaksOff(final GameTestHelper helper, final String what, final Consumer<ServerPlayer> move) {
		ServerPlayer hunter = beside(helper, 0.0);
		pouch(hunter, new ItemStack(Items.BREAD));
		QuickUse.request(hunter, QuickUse.spots(hunter).getFirst());
		helper.assertTrue(QuickUse.eating(hunter), "the hunter eats from the pouch");
		move.accept(hunter);
		helper.assertFalse(QuickUse.eating(hunter), what + " breaks the meal off");
		helper.assertFalse(hunter.getAttribute(Attributes.MOVEMENT_SPEED).hasModifier(Mistinn.id("quick_eat")), what + " takes its slowness with it");
		gone(hunter);
	}

	/** Bread in the hand goes by the same rule as bread in the pouch. */
	@GameTest(maxTicks = 40)
	public void aMealInTheHandIsToo(final GameTestHelper helper) {
		ServerPlayer hunter = beside(helper, 0.0);
		hunter.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.BREAD));
		hunter.startUsingItem(InteractionHand.OFF_HAND);
		RollService.request(hunter, 0.0F);
		helper.assertFalse(hunter.isUsingItem(), "a roll breaks it off");
		hunter.startUsingItem(InteractionHand.OFF_HAND);
		TreatmentService.hurt(hunter, TreatmentService.FLINCH - 1.0F);
		helper.assertTrue(hunter.isUsingItem(), "a light hit does not");
		TreatmentService.hurt(hunter, TreatmentService.FLINCH);
		helper.assertFalse(hunter.isUsingItem(), "a heavy one does");
		gone(hunter);
		helper.succeed();
	}

	/** A field medic's treatment goes on through a roll, as the skill says; their meal does not. */
	@GameTest(maxTicks = 40)
	public void aFieldMedicStillPutsTheBreadDown(final GameTestHelper helper) {
		ServerPlayer hunter = beside(helper, 0.0);
		SkillService.set(hunter, new Skills(Set.of(SkillTree.ROOT, MindPerks.FIELD)));
		treat(hunter);
		RollService.request(hunter, 0.0F);
		helper.assertTrue(TreatmentService.active(hunter), "the treatment goes on");
		TreatmentService.interrupt(hunter);
		pouch(hunter, new ItemStack(Items.BREAD));
		QuickUse.request(hunter, QuickUse.spots(hunter).getFirst());
		RollService.request(hunter, 0.0F);
		helper.assertFalse(QuickUse.eating(hunter), "the meal does not");
		gone(hunter);
		helper.succeed();
	}

	/** Nobody eats and binds a wound at once, whichever of the two came first and wherever each of them lies. */
	@GameTest(maxTicks = 60)
	public void notTwoThingsAtOnce(final GameTestHelper helper) {
		ServerPlayer first = beside(helper, 0.0);
		pouch(first, new ItemStack(Items.BREAD));
		QuickUse.request(first, QuickUse.spots(first).getFirst());
		treat(first);
		helper.assertTrue(TreatmentService.active(first) && !QuickUse.eating(first), "binding a wound puts the meal down");

		ServerPlayer second = beside(helper, 1.5);
		pouch(second, new ItemStack(MistinnItems.PAINKILLERS));
		QuickUse.request(second, QuickUse.spots(second).getFirst());
		helper.assertTrue(TreatmentService.active(second), "pills from the pouch");
		second.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BREAD));
		second.startUsingItem(InteractionHand.MAIN_HAND);
		helper.runAfterDelay(2, () -> {
			boolean both = TreatmentService.active(second) && second.isUsingItem();
			gone(first);
			gone(second);
			helper.assertFalse(both, "bread in the hand and pills from the pouch do not go down together");
			helper.succeed();
		});
	}

	/** The button held on a bottle asks for it again and again: the pills go down once, in their own time. */
	@GameTest(maxTicks = 200)
	public void askedForAgain(final GameTestHelper helper) {
		ServerPlayer hunter = beside(helper, 0.0);
		treat(hunter);
		int[] asked = new int[1];
		helper.onEachTick(() -> {
			if (TreatmentService.active(hunter)) {
				hunter.getOffhandItem().use(hunter.level(), hunter, InteractionHand.OFF_HAND);
				asked[0]++;
			}
		});
		helper.runAfterDelay(PainkillerItem.USE_TICKS + 10, () -> {
			boolean done = hunter.getOffhandItem().getDamageValue() == 1;
			gone(hunter);
			helper.assertTrue(done && asked[0] > 10, "one dose taken, asked for " + asked[0] + " times on the way");
			helper.succeed();
		});
	}

	/** Whatever waits for a hunter to stop and eat sees it from the pouch as from the hand. */
	@GameTest(maxTicks = 40)
	public void seenEatingFromThePouch(final GameTestHelper helper) {
		ServerPlayer hunter = beside(helper, 0.0);
		helper.assertTrue(!Wits.mending(hunter) && !HeraldMind.busy(hunter) && ApostleEyes.loud(hunter, 0.0) == 0.0
			&& Observation.of(hunter, 0L, null).action() == PlayerAction.IDLE, "idle hands");
		pouch(hunter, new ItemStack(Items.BREAD));
		QuickUse.request(hunter, QuickUse.spots(hunter).getFirst());
		helper.assertTrue(Wits.mending(hunter), "the clever ones see it");
		helper.assertTrue(HeraldMind.busy(hunter), "the Herald does");
		helper.assertTrue(Observation.of(hunter, 0L, null).action() == PlayerAction.TREAT, "and the keepers and great beasts");
		helper.assertTrue(ApostleEyes.loud(hunter, 0.0) > 0.0, "3412 hears it, blinded or not");
		gone(hunter);
		helper.succeed();
	}

	/** A line strung between two bugs, or thrown to a teammate, takes both hands: a bandage or a meal is put down for it. */
	@GameTest(maxTicks = 40)
	public void silkTakesBothHands(final GameTestHelper helper) {
		for (Consumer<ServerPlayer> busy : List.<Consumer<ServerPlayer>>of(MistinnHandsTest::treat, MistinnHandsTest::eat)) {
			ServerPlayer hunter = beside(helper, 0.0);
			ServerPlayer mate = beside(helper, 5.0);
			hunter.getInventory().add(new ItemStack(MistinnItems.SKYTOW_CASE));
			SkytowService.keepNow(hunter);
			busy.accept(hunter);
			helper.assertTrue(Hands.mending(hunter), "busy with a wound or a meal");
			boolean strung = SkytowSnares.string(hunter, hunter.position().add(4.0, 0.0, 0.0));
			boolean stringing = Hands.mending(hunter);
			hunter.setAttached(Skytow.BUGS, new Skytow(SkytowService.BUGS, List.of(), 0, 0));
			busy.accept(hunter);
			DownService.knockDown(mate);
			boolean hauled = SkytowRescue.haul(hunter, mate.getId());
			boolean hauling = Hands.mending(hunter);
			gone(hunter);
			gone(mate);
			helper.assertTrue(strung && hauled, "a line is strung and a mate hauled: " + strung + ", " + hauled);
			helper.assertFalse(stringing, "stringing a line puts it down");
			helper.assertFalse(hauling, "and so does hauling a mate");
		}
		helper.succeed();
	}

	private static void eat(final ServerPlayer hunter) {
		pouch(hunter, new ItemStack(Items.BREAD));
		QuickUse.request(hunter, QuickUse.spots(hunter).getFirst());
	}

	/** Held in a finisher a hunter can neither treat themselves nor eat. */
	@GameTest(maxTicks = 40)
	public void nothingInAFinisher(final GameTestHelper helper) {
		ServerPlayer hunter = beside(helper, 0.0);
		grip(helper, hunter);
		treat(hunter);
		helper.assertFalse(TreatmentService.active(hunter), "no treatment in the hand");
		pouch(hunter, new ItemStack(Items.BREAD));
		QuickUse.request(hunter, QuickUse.spots(hunter).getFirst());
		helper.assertFalse(QuickUse.eating(hunter), "nor a meal from the pouch");
		hunter.removeAttached(ExecutionService.SEQUENCE);
		gone(hunter);
		helper.succeed();
	}

	/** Whatever else a rescuer does with their hands lets go of the one in them. */
	@GameTest(maxTicks = 40)
	public void aRescuerLetsGo(final GameTestHelper helper) {
		letsGo(helper, "a light blow", MistinnHandsTest::strike);
		letsGo(helper, "a heavy blow being charged", MistinnHandsTest::charge);
		letsGo(helper, "a guard", ParryService::raise);
		letsGo(helper, "a treatment", MistinnHandsTest::treat);
		letsGo(helper, "a roll", hunter -> RollService.request(hunter, 0.0F));
		letsGo(helper, "being floored", hunter -> Floored.floor(hunter, hunter, 40, false));
		helper.succeed();
	}

	private static void letsGo(final GameTestHelper helper, final String what, final Consumer<ServerPlayer> move) {
		ServerPlayer hunter = beside(helper, 0.0);
		ServerPlayer mate = beside(helper, 1.5);
		DownService.knockDown(mate);
		helper.assertTrue(RescueService.startRescue(hunter, mate, true), "the mate is dragged");
		move.accept(hunter);
		boolean held = DownService.get(mate).rescuer() == hunter.getId();
		DownService.revive(mate, null);
		gone(hunter);
		gone(mate);
		helper.assertFalse(held, what + " lets go of them");
	}

	/** Taking hold of a teammate puts down what was in the hands, and a hunter who is held takes hold of nobody. */
	@GameTest(maxTicks = 40)
	public void takingHold(final GameTestHelper helper) {
		ServerPlayer hunter = beside(helper, 0.0);
		ServerPlayer mate = beside(helper, 1.5);
		DownService.knockDown(mate);
		treat(hunter);
		helper.assertTrue(RescueService.startRescue(hunter, mate, false), "the hunter kneels by them");
		helper.assertFalse(TreatmentService.active(hunter), "the bandage is put down");
		DownService.Down down = DownService.get(mate);
		mate.setAttached(DownService.DOWN, new DownService.Down(down.left(), down.since(), down.lastHit(), hunter.getId(), 40, false, false));
		helper.assertTrue(RescueService.startRescue(hunter, mate, false) && DownService.get(mate).progress() == 40 && DownService.get(mate).rescuer() == hunter.getId(),
			"kneeling again keeps what was done: " + DownService.get(mate));
		RescueService.letGo(hunter);
		grip(helper, hunter);
		helper.assertFalse(RescueService.startRescue(hunter, mate, false), "nobody rescues from inside a finisher");
		hunter.removeAttached(ExecutionService.SEQUENCE);
		DownService.revive(mate, null);
		gone(hunter);
		gone(mate);
		helper.succeed();
	}

	/** A dive gives no protection: a guard raised a moment before does not come along, nor can it go straight back up. */
	@GameTest(maxTicks = 40)
	public void theGuardComesDown(final GameTestHelper helper) {
		ServerPlayer hunter = beside(helper, 0.0);
		BodyService.set(hunter, BodyService.get(hunter).with(BodyPart.LEFT_LEG, 0.0F).with(BodyPart.RIGHT_LEG, 0.0F));
		ParryService.forget(hunter);
		helper.assertTrue(ParryService.raise(hunter) && ParryService.guarding(hunter), "the guard goes up");
		RollService.request(hunter, 0.0F);
		helper.assertFalse(ParryService.guarding(hunter), "and comes down for the dive");
		helper.assertFalse(ParryService.raise(hunter), "with its own wait still to run");
		gone(hunter);
		helper.succeed();
	}

	private static void charge(final ServerPlayer hunter) {
		hunter.getMainHandItem().use(hunter.level(), hunter, InteractionHand.MAIN_HAND);
	}

	private static void strike(final ServerPlayer hunter) {
		AttackEntityCallback.EVENT.invoker().interact(hunter, hunter.level(), InteractionHand.MAIN_HAND, hunter, null);
	}

	private static void treat(final ServerPlayer hunter) {
		ItemStack pills = new ItemStack(MistinnItems.PAINKILLERS);
		hunter.setItemInHand(InteractionHand.OFF_HAND, pills);
		TreatmentService.start(hunter, InteractionHand.OFF_HAND, pills, (TreatmentItem) pills.getItem());
	}

	private static void grip(final GameTestHelper helper, final ServerPlayer hunter) {
		hunter.setAttached(ExecutionService.SEQUENCE, new ExecutionService.Sequence(-1, helper.getLevel().getGameTime(), 0.0F, false, false,
			ExecutionMove.values()[0].ordinal()));
	}

	private static void pouch(final ServerPlayer hunter, final ItemStack stack) {
		GridService.set(hunter, GridInventory.EMPTY);
		GridService.insert(hunter, stack);
	}

	private static ServerPlayer beside(final GameTestHelper helper, final double dx) {
		ServerPlayer player = MockHunter.in(helper, GameType.SURVIVAL);
		Vec3 feet = helper.absoluteVec(new Vec3(2.5, 2.0, 1.5));
		player.snapTo(feet.x + dx, feet.y, feet.z, 0.0F, 0.0F);
		SkillService.set(player, new Skills(Set.of(SkillTree.ROOT)));
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(MistinnItems.BELL_GREATSWORD));
		player.getFoodData().setFoodLevel(10);
		return player;
	}

	private static void gone(final ServerPlayer hunter) {
		hunter.level().getServer().getPlayerList().remove(hunter);
	}
}
