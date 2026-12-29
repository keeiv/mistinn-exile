package life.shizune.mistinn.test;

import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.grid.GridService;
import life.shizune.mistinn.hunt.BeastAilments;
import life.shizune.mistinn.hunt.GreatBeast;
import life.shizune.mistinn.registry.BowItems;
import life.shizune.mistinn.registry.HuntEntities;
import life.shizune.mistinn.registry.MistinnEntities;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.skytow.Skytow;
import life.shizune.mistinn.stamina.RollService;
import life.shizune.mistinn.stamina.StaminaService;
import life.shizune.mistinn.weapon.ElementArrow;
import life.shizune.mistinn.weapon.WeaponMaterial;
import life.shizune.mistinn.weapon.bow.BowDraw;
import life.shizune.mistinn.weapon.bow.BowLeap;
import life.shizune.mistinn.weapon.bow.BowShot;
import life.shizune.mistinn.weapon.bow.BowStep;
import life.shizune.mistinn.weapon.bow.BowString;
import life.shizune.mistinn.weapon.bow.BowVolley;
import life.shizune.mistinn.wendrake.Wendrake;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** 獵弓: three stages to a draw, each worth more than the last, and arms that give out when a full one is held too long. */
public final class MistinnBowTest {
	/** So far off an arrow does neither more nor less than its stage. */
	private static final double EVEN = 3.5 + 3.5 * (1.0 - 0.7) / (BowDraw.BITE - 0.7);

	/** A hunter with a diamond bow and arrows, on their feet in the test's own ground. */
	static ServerPlayer archer(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		Vec3 at = helper.absoluteVec(new Vec3(1.5, 2.0, 1.5));
		hunter.snapTo(at.x, at.y, at.z, 0.0F, 0.0F);
		hunter.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BowItems.HUNTING_BOWS.get(WeaponMaterial.DIAMOND)));
		hunter.getInventory().setItem(8, new ItemStack(Items.ARROW, 64));
		StaminaService.restore(hunter, StaminaService.MAX);
		return hunter;
	}

	/** Lets go of the bow after this many ticks of drawing, and gives back the arrows it sent. */
	static List<AbstractArrow> loose(final ServerPlayer hunter, final int held) {
		ItemStack bow = hunter.getMainHandItem();
		AABB round = hunter.getBoundingBox().inflate(6.0);
		List<AbstractArrow> before = hunter.level().getEntitiesOfClass(AbstractArrow.class, round);
		bow.getItem().releaseUsing(bow, hunter.level(), hunter, bow.getUseDuration(hunter) - held);
		List<AbstractArrow> sent = new ArrayList<>(hunter.level().getEntitiesOfClass(AbstractArrow.class, round));
		sent.removeAll(before);
		return sent;
	}

	private static void leave(final ServerPlayer hunter) {
		hunter.level().getServer().getPlayerList().remove(hunter);
	}

	/** From a saddle the bow comes back two stages and no more, is held there for nothing, and sends its arrow where they look, whatever is under them does. */
	@GameTest(maxTicks = 100)
	public void fromTheSaddle(final GameTestHelper helper) {
		ServerPlayer hunter = archer(helper);
		Wendrake self = MistinnEntities.WENDRAKE.create(helper.getLevel(), EntitySpawnReason.COMMAND);
		self.snapTo(hunter.getX(), hunter.getY(), hunter.getZ(), 0.0F, 0.0F);
		helper.getLevel().addFreshEntity(self);
		self.joins(hunter);
		self.setItemSlot(EquipmentSlot.SADDLE, new ItemStack(Items.SADDLE));
		helper.assertTrue(hunter.startRiding(self, true, true) && self.getControllingPassenger() == hunter, "they are in the saddle");
		hunter.setYRot(-90.0F);
		hunter.setXRot(0.0F);
		hunter.setKnownMovement(new Vec3(0.0, 0.0, 0.8));
		float breath = StaminaService.get(hunter);
		AbstractArrow arrow = loose(hunter, 200).getFirst();
		Vec3 flies = arrow.getDeltaMovement();
		BowShot shot = BowShot.of(arrow);
		helper.assertTrue(shot.stage() == 2 && Math.abs(breath - StaminaService.get(hunter) - BowDraw.breath(2)) < 0.01F, "the second stage, and the breath for that: " + shot);
		helper.assertTrue(flies.normalize().dot(new Vec3(1.0, 0.0, 0.0)) > 0.99, "it goes where they look: " + flies);
		arrow.discard();
		ItemStack bow = hunter.getMainHandItem();
		float astride = BowDraw.spread(hunter, bow, 2, BowDraw.ticks(2));
		hunter.startUsingItem(InteractionHand.MAIN_HAND);
		helper.runAfterDelay(6, () -> {
			helper.assertTrue(BowDraw.drawing(hunter) && Math.abs(self.getYRot()) < 1.0F, "it keeps its way while they aim: " + self.getYRot());
			hunter.stopUsingItem();
			hunter.stopRiding();
			helper.assertTrue(Math.abs(astride - 2.0F * BowDraw.spread(hunter, bow, 2, BowDraw.ticks(2))) < 0.001F, "and it strays twice as wide");
			leave(hunter);
			self.discard();
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 40)
	public void threeStages(final GameTestHelper helper) {
		ServerPlayer hunter = archer(helper);
		List<String> wrong = new ArrayList<>();
		int[] held = {BowDraw.ticks(1) - 1, BowDraw.ticks(1), BowDraw.ticks(2) - 1, BowDraw.ticks(2), BowDraw.ticks(3) - 1, BowDraw.ticks(3), 40};
		int[] stage = {0, 1, 1, 2, 2, 3, 3};
		for (int i = 0; i < held.length; i++) {
			float breath = StaminaService.get(hunter);
			List<AbstractArrow> sent = loose(hunter, held[i]);
			float spent = breath - StaminaService.get(hunter);
			if (sent.size() != (stage[i] == 0 ? 0 : 1)) {
				wrong.add(held[i] + " ticks sent " + sent.size());
				continue;
			}
			if (stage[i] == 0) {
				continue;
			}
			BowShot shot = BowShot.of(sent.getFirst());
			double speed = sent.getFirst().getDeltaMovement().length();
			if (shot == null || shot.stage() != stage[i] || Math.abs(speed - BowDraw.speed(stage[i])) > 0.15 || Math.abs(spent - BowDraw.breath(stage[i])) > 0.01F) {
				wrong.add(held[i] + " ticks: " + shot + " at " + speed + " for " + spent);
			}
			sent.getFirst().discard();
			StaminaService.restore(hunter, StaminaService.MAX);
		}
		int left = hunter.getInventory().getItem(8).getCount();
		leave(hunter);
		helper.assertTrue(wrong.isEmpty(), "each stage lets go as it should: " + wrong);
		helper.assertTrue(left == 58, "six arrows are gone: " + left);
		helper.succeed();
	}

	@GameTest(maxTicks = 60)
	public void eachStageHitsHarder(final GameTestHelper helper) {
		ServerPlayer hunter = archer(helper);
		float[] done = new float[BowDraw.FULL + 1];
		for (int stage = 1; stage <= BowDraw.FULL; stage++) {
			Mob golem = helper.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, new BlockPos(1, 2, 5));
			AbstractArrow arrow = loose(hunter, BowDraw.ticks(stage)).getFirst();
			arrow.setPos(hunter.getEyePosition().add(0.0, 0.0, EVEN));
			golem.damageCooldownTime = 0;
			float before = golem.getHealth();
			golem.hurtServer(helper.getLevel(), helper.getLevel().damageSources().arrow(arrow, hunter), 10.0F);
			done[stage] = before - golem.getHealth();
			arrow.discard();
			golem.discard();
		}
		leave(hunter);
		helper.assertTrue(Math.abs(done[1] - 4.5F) < 0.1F && Math.abs(done[2] - 10.0F) < 0.1F && Math.abs(done[3] - 17.0F) < 0.1F,
			"of ten: " + done[1] + ", " + done[2] + ", " + done[3]);
		helper.succeed();
	}

	@GameTest(maxTicks = 40)
	public void deepestAtTheRightDistance(final GameTestHelper helper) {
		ServerPlayer hunter = archer(helper);
		double[] far = {1.0, 3.5, BowDraw.NEAR, 10.0, BowDraw.FAR, 22.0, 60.0};
		float[] share = {0.7F, 0.7F, BowDraw.BITE, BowDraw.BITE, BowDraw.BITE, 0.65F, 0.65F};
		List<String> wrong = new ArrayList<>();
		for (int i = 0; i < far.length; i++) {
			AbstractArrow arrow = loose(hunter, BowDraw.ticks(2)).getFirst();
			arrow.setPos(hunter.getEyePosition().add(0.0, far[i], 0.0));
			float done = BowShot.weigh(helper.getLevel().damageSources().arrow(arrow, hunter), 10.0F);
			if (Math.abs(done - 10.0F * share[i]) > 0.05F || BowShot.of(arrow).bites(arrow.position()) != share[i] >= BowDraw.BITE) {
				wrong.add(far[i] + ": " + done);
			}
			arrow.discard();
		}
		leave(hunter);
		helper.assertTrue(wrong.isEmpty(), "of ten, at these distances: " + wrong);
		helper.succeed();
	}

	@GameTest(maxTicks = 40)
	public void aStepToEachDraw(final GameTestHelper helper) {
		ServerPlayer hunter = archer(helper);
		ItemStack bow = hunter.getMainHandItem();
		hunter.setOnGround(true);
		boolean slack = BowStep.handle(hunter, 90.0F);
		bow.use(helper.getLevel(), hunter, InteractionHand.MAIN_HAND);
		float before = BowDraw.drawn(hunter, 0.0F);
		boolean first = BowStep.handle(hunter, 90.0F);
		float gained = BowDraw.drawn(hunter, 0.0F) - before;
		float spent = StaminaService.max(hunter) - StaminaService.get(hunter);
		boolean slips = RollService.dodging(hunter);
		boolean second = BowStep.handle(hunter, 90.0F);
		hunter.stopUsingItem();
		// a hunter still slipping by a blow cannot take the string
		helper.runAfterDelay(BowStep.ANIM_TICKS, () -> {
			hunter.setOnGround(true);
			bow.use(helper.getLevel(), hunter, InteractionHand.MAIN_HAND);
			boolean again = BowStep.handle(hunter, 90.0F);
			RollService.request(hunter, 90.0F);
			boolean dropped = !BowDraw.drawing(hunter);
			leave(hunter);
			helper.assertTrue(!slack, "no step with the string down");
			helper.assertTrue(first && slips && Math.abs(gained - BowStep.GAINED) < 0.6F, "one with it back, and the draw goes on: " + gained);
			helper.assertTrue(Math.abs(spent - BowStep.COST) < 0.01F, "it costs its breath: " + spent);
			helper.assertTrue(!second && again, "one to a draw: a second " + second + ", in the next " + again);
			helper.assertTrue(dropped, "a roll lets the string down");
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 60)
	public void threeAbreast(final GameTestHelper helper) {
		ServerPlayer hunter = archer(helper);
		loose(hunter, BowDraw.ticks(1)).forEach(AbstractArrow::discard);
		boolean weak = BowVolley.handle(hunter);
		loose(hunter, BowDraw.ticks(2)).forEach(AbstractArrow::discard);
		float before = StaminaService.get(hunter);
		boolean asked = BowVolley.handle(hunter);
		boolean twice = BowVolley.handle(hunter);
		float spent = before - StaminaService.get(hunter);
		AABB round = hunter.getBoundingBox().inflate(12.0);
		helper.runAfterDelay(BowVolley.NOCK + 1, () -> {
			List<AbstractArrow> sent = helper.getLevel().getEntitiesOfClass(AbstractArrow.class, round, each -> each.getOwner() == hunter);
			int left = hunter.getInventory().getItem(8).getCount();
			Mob golem = helper.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, new BlockPos(1, 2, 5));
			float whole = golem.getHealth();
			for (AbstractArrow arrow : sent) {
				arrow.setPos(hunter.getEyePosition().add(0.0, 0.0, EVEN));
				golem.hurtServer(helper.getLevel(), helper.getLevel().damageSources().arrow(arrow, hunter), 10.0F);
				arrow.discard();
			}
			float done = whole - golem.getHealth();
			golem.discard();
			leave(hunter);
			helper.assertTrue(!weak && asked && !twice, "after a second stage, once: " + weak + ", " + asked + ", " + twice);
			helper.assertTrue(Math.abs(spent - BowVolley.COST) < 0.01F, "it costs its breath: " + spent);
			helper.assertTrue(sent.size() == 3 && left == 59, "three go, and are gone: " + sent.size() + ", " + left + " left");
			helper.assertTrue(Math.abs(done - 30.0F * BowVolley.SHARE) < 0.1F, "all three are felt: " + done);
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 60)
	public void tooLateForThree(final GameTestHelper helper) {
		ServerPlayer hunter = archer(helper);
		loose(hunter, BowDraw.ticks(3)).forEach(AbstractArrow::discard);
		helper.runAfterDelay(BowVolley.WINDOW + 5, () -> {
			boolean asked = BowVolley.handle(hunter);
			leave(hunter);
			helper.assertTrue(!asked, "the arms have come down");
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 60)
	public void upOnTheSilk(final GameTestHelper helper) {
		ServerPlayer hunter = archer(helper);
		ItemStack bow = hunter.getMainHandItem();
		hunter.setOnGround(true);
		bow.use(helper.getLevel(), hunter, InteractionHand.MAIN_HAND);
		boolean bare = BowLeap.handle(hunter);
		GridService.set(hunter, GridService.get(hunter).withBelt(new ItemStack(MistinnItems.SKYTOW_CASE)));
		hunter.setAttached(Skytow.BUGS, new Skytow(2, List.of(), 0));
		List<String> wrong = new ArrayList<>();
		helper.runAfterDelay(20, () -> {
			hunter.setOnGround(true);
			StaminaService.restore(hunter, StaminaService.MAX);
			float before = BowDraw.drawn(hunter, 0.0F);
			float pace = BowDraw.pace(hunter, bow);
			boolean up = BowLeap.handle(hunter);
			float after = BowDraw.drawn(hunter, 0.0F);
			float faster = BowDraw.pace(hunter, bow) / pace;
			float spent = StaminaService.max(hunter) - StaminaService.get(hunter);
			hunter.setOnGround(false);
			if (bare || !up || BowLeap.handle(hunter) || Skytow.of(hunter).ready() != 1 || Math.abs(spent - BowLeap.COST) > 0.01F) {
				wrong.add("one bug and its breath, once: " + bare + ", " + up + ", " + Skytow.of(hunter) + ", " + spent);
			}
			if (Math.abs(after - before) > 1.0F || Math.abs(faster - BowLeap.PACE) > 0.01F) {
				wrong.add("the string stays where it was and comes on faster: " + before + " to " + after + ", " + faster);
			}
			for (int i = 0; i < BowLeap.ARROWS; i++) {
				if (BowDraw.refused(hunter)) {
					wrong.add("arrow " + (i + 1) + " refused");
				}
				hunter.stopUsingItem();
				loose(hunter, BowDraw.ticks(2)).forEach(AbstractArrow::discard);
			}
			if (!BowDraw.refused(hunter) || BowVolley.handle(hunter)) {
				wrong.add("more than two");
			}
		});
		helper.runAfterDelay(30, () -> {
			boolean still = BowLeap.aloft(hunter);
			hunter.setOnGround(true);
			boolean landed = BowLeap.tick(hunter);
			boolean over = !BowLeap.aloft(hunter) && hunter.getCooldowns().isOnCooldown(bow) && !BowDraw.refused(hunter);
			leave(hunter);
			helper.assertTrue(wrong.isEmpty(), wrong.toString());
			helper.assertTrue(still && landed && over, "up until the ground, and a moment on it: " + still + ", " + landed + ", " + over);
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 40)
	public void anotherArrow(final GameTestHelper helper) {
		ServerPlayer hunter = archer(helper);
		ItemStack bow = hunter.getMainHandItem();
		ItemStack frost = new ItemStack(MistinnItems.FROST_ARROW, 5);
		boolean none = BowString.settle(hunter, frost);
		hunter.getInventory().setItem(7, frost);
		hunter.getInventory().setItem(3, new ItemStack(Items.ARROW, 2));
		List<ItemStack> kinds = BowString.kinds(hunter, bow);
		boolean settled = BowString.settle(hunter, new ItemStack(MistinnItems.FROST_ARROW));
		bow.use(helper.getLevel(), hunter, InteractionHand.MAIN_HAND);
		float breath = StaminaService.get(hunter);
		boolean eased = BowString.ease(hunter) && !BowDraw.drawing(hunter) && StaminaService.get(hunter) == breath;
		boolean kept = hunter.getInventory().getItem(7).getCount() == 5;
		AbstractArrow first = loose(hunter, BowDraw.ticks(2)).getFirst();
		hunter.getInventory().setItem(7, ItemStack.EMPTY);
		AbstractArrow after = loose(hunter, BowDraw.ticks(2)).getFirst();
		boolean headed = first instanceof ElementArrow arrow && arrow.kind() == ElementArrow.Kind.FROST;
		boolean plain = !(after instanceof ElementArrow);
		first.discard();
		after.discard();
		leave(hunter);
		helper.assertTrue(!none && settled, "only a kind they have: " + none + ", " + settled);
		helper.assertTrue(kinds.size() == 2 && kinds.getFirst().getCount() == 66 && kinds.getLast().getCount() == 5, "two kinds, counted: " + kinds);
		helper.assertTrue(eased && kept, "let down, nothing is spent: " + eased + ", " + kept);
		helper.assertTrue(headed && plain, "the kind settled on goes, and with none left whatever there is: " + headed + ", " + plain);
		helper.succeed();
	}

	@GameTest(maxTicks = 40)
	public void whatTheyCarryIn(final GameTestHelper helper) {
		ServerPlayer hunter = archer(helper);
		GreatBeast beast = HuntEntities.CINDERBACK.create(helper.getLevel(), EntitySpawnReason.COMMAND);
		hunter.getInventory().setItem(8, ItemStack.EMPTY);
		List<String> wrong = new ArrayList<>();
		for (ElementArrow.Kind kind : ElementArrow.Kind.values()) {
			if (kind.steeped == null) {
				continue;
			}
			hunter.getInventory().setItem(7, new ItemStack(kind.item(), 5));
			for (int stage = 1; stage <= BowDraw.FULL; stage++) {
				float before = beast.ailments().built(kind.steeped);
				ElementArrow arrow = (ElementArrow) loose(hunter, BowDraw.ticks(stage)).getFirst();
				arrow.struck(helper.getLevel(), beast);
				arrow.discard();
				float dose = (beast.ailments().built(kind.steeped) - before) * BeastAilments.NEEDS;
				if (Math.abs(dose - BowDraw.power(stage)) > 0.01F) {
					wrong.add(kind + " " + stage + ": " + dose);
				}
			}
		}
		Zombie small = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, new BlockPos(3, 1, 3));
		hunter.getInventory().setItem(7, new ItemStack(MistinnItems.NUMB_ARROW, 5));
		ElementArrow arrow = (ElementArrow) loose(hunter, BowDraw.ticks(1)).getFirst();
		arrow.struck(helper.getLevel(), small);
		boolean locked = small.hasEffect(MobEffects.SLOWNESS) && small.getEffect(MobEffects.SLOWNESS).getAmplifier() == 9;
		small.removeAllEffects();
		arrow.struck(helper.getLevel(), small);
		boolean spared = !small.hasEffect(MobEffects.SLOWNESS);
		arrow.discard();
		small.discard();
		leave(hunter);
		helper.assertTrue(wrong.isEmpty(), "the harder the shot, the more goes in: " + wrong);
		helper.assertTrue(locked && spared, "a small one locks at the first, and not again at once: " + locked + ", " + spared);
		helper.succeed();
	}

	@GameTest(maxTicks = 40)
	public void theArmsGive(final GameTestHelper helper) {
		ServerPlayer hunter = archer(helper);
		ItemStack bow = hunter.getMainHandItem();
		int full = bow.getUseDuration(hunter);
		bow.use(helper.getLevel(), hunter, InteractionHand.MAIN_HAND);
		boolean drawing = BowDraw.drawing(hunter);
		int steady = BowDraw.ticks(BowDraw.FULL) + BowDraw.STEADY;
		for (int held = 1; held <= steady; held++) {
			bow.getItem().onUseTick(helper.getLevel(), hunter, bow, full - held);
		}
		float held = StaminaService.get(hunter);
		bow.getItem().onUseTick(helper.getLevel(), hunter, bow, full - steady - 1);
		float shaking = StaminaService.get(hunter);
		StaminaService.spend(hunter, shaking - BowDraw.STRAIN / 2.0F);
		bow.getItem().onUseTick(helper.getLevel(), hunter, bow, full - steady - 2);
		List<AbstractArrow> sent = helper.getLevel().getEntitiesOfClass(AbstractArrow.class, hunter.getBoundingBox().inflate(6.0));
		BowShot shot = sent.isEmpty() ? null : BowShot.of(sent.getFirst());
		boolean still = BowDraw.drawing(hunter);
		sent.forEach(AbstractArrow::discard);
		leave(hunter);
		helper.assertTrue(drawing, "the bow is drawn");
		helper.assertTrue(held == StaminaService.max(hunter), "a full draw is held for nothing at first: " + held);
		helper.assertTrue(shaking < held, "and costs breath after that: " + shaking);
		helper.assertTrue(shot != null && shot.stage() == 1 && !still, "with none left the arrow slips: " + shot + ", still drawing " + still);
		helper.succeed();
	}
}
