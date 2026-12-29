package life.shizune.mistinn.test;

import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.hunt.BeastAilment;
import life.shizune.mistinn.hunt.BeastAilments;
import life.shizune.mistinn.hunt.BeastKind;
import life.shizune.mistinn.hunt.BeastTrips;
import life.shizune.mistinn.hunt.GreatBeast;
import life.shizune.mistinn.hunt.HuntBeast;
import life.shizune.mistinn.hunt.HuntKinds;
import life.shizune.mistinn.hunt.WakingBlow;
import life.shizune.mistinn.registry.HuntEntities;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.weapon.HeavyNumbers;
import life.shizune.mistinn.weapon.HeavyService;
import life.shizune.mistinn.weapon.WeaponMaterial;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;

/** What hunters get into a great beast: how much of it tells, what it does, and how long until the next. */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnAilmentTest {
	private static GreatBeast beast(final GameTestHelper helper, final EntityType<? extends GreatBeast> type) {
		GreatBeast beast = type.create(helper.getLevel(), EntitySpawnReason.COMMAND);
		beast.snapTo(Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(4, 1, 4))));
		beast.setSize(1.0F);
		helper.getLevel().addFreshEntity(beast);
		return beast;
	}

	private static ServerPlayer hunter(final GameTestHelper helper, final BlockPos at) {
		ServerPlayer hunter = MockHunter.in(helper);
		hunter.snapTo(Vec3.atBottomCenterOf(helper.absolutePos(at)));
		return hunter;
	}

	/** Shots of it until it tells; how many that took. */
	private static int shots(final GameTestHelper helper, final GreatBeast beast, final BeastAilment ailment, final ServerPlayer by) {
		for (int shot = 1; shot <= 60; shot++) {
			if (beast.ailments().build(helper.getLevel(), ailment, 1.0F, by)) {
				return shot;
			}
		}
		return -1;
	}

	/** Two hunters' shots add up, the poison takes a set share of its life and never the last of it, and it is their work. */
	@GameTest(maxTicks = 260)
	public void poisonAddsUp(final GameTestHelper helper) {
		GreatBeast beast = beast(helper, HuntEntities.CINDERBACK);
		ServerPlayer one = hunter(helper, new BlockPos(1, 1, 1));
		ServerPlayer two = hunter(helper, new BlockPos(7, 1, 7));
		for (int i = 0; i < 3; i++) {
			helper.assertFalse(beast.ailments().build(helper.getLevel(), BeastAilment.POISON, 1.0F, one), "three are not enough");
		}
		int rest = shots(helper, beast, BeastAilment.POISON, two);
		helper.assertTrue(rest == 3 && beast.ailments().poisoned(), "three of theirs and three of the other's: " + rest);
		helper.assertTrue(shots(helper, beast, BeastAilment.POISON, two) == -1, "none gets in while it is at work");
		float before = beast.getHealth();
		one.discard();
		two.discard();
		helper.runAfterDelay(BeastAilment.POISON.lasts() + 5, () -> {
			float taken = (before - beast.getHealth()) / beast.getMaxHealth();
			helper.assertTrue(Math.abs(taken - BeastAilments.VENOM) < 0.003F && !beast.ailments().poisoned(), "a set share of its life: " + taken);
			beast.discard();
			helper.succeed();
		});
	}

	/** Paralysed it stands dazed and does nothing until it lets go, and for a while after neither that nor sleep gets in. */
	@GameTest(maxTicks = 400)
	public void paralysisHolds(final GameTestHelper helper) {
		GreatBeast beast = beast(helper, HuntEntities.CINDERBACK);
		int first = shots(helper, beast, BeastAilment.PARALYSIS, null);
		int move = beast.move();
		helper.assertTrue(first == 6 && BeastAilment.holding(beast) == BeastAilment.PARALYSIS && move != 0, "held at the sixth: " + first + ", move " + move);
		helper.runAfterDelay(BeastAilment.PARALYSIS.lasts() - 4, () -> helper.assertTrue(beast.move() == move && BeastAilment.holding(beast) != null, "still held"));
		helper.runAfterDelay(BeastAilment.PARALYSIS.lasts() + 4, () -> {
			helper.assertTrue(BeastAilment.holding(beast) == null && beast.move() != move, "let go of");
			helper.assertTrue(shots(helper, beast, BeastAilment.SLEEP, null) == -1 && shots(helper, beast, BeastAilment.PARALYSIS, null) == -1, "and none gets in at once");
		});
		helper.runAfterDelay(BeastAilment.PARALYSIS.lasts() + BeastAilments.QUIET + 10, () -> {
			int again = shots(helper, beast, BeastAilment.PARALYSIS, null);
			helper.assertTrue(again == 11, "harder the second time: " + again);
			beast.discard();
			helper.succeed();
		});
	}

	/** Asleep it lies there without healing; the first blow lands half again as hard, wakes it, and the next is an ordinary one. */
	@GameTest(maxTicks = 80)
	public void sleepEndsWithABlow(final GameTestHelper helper) {
		GreatBeast beast = beast(helper, HuntEntities.CINDERBACK);
		ServerPlayer hunter = hunter(helper, new BlockPos(1, 1, 1));
		float before = beast.getHealth();
		beast.hurtServer(helper.getLevel(), hunter.damageSources().playerAttack(hunter), 10.0F * BeastAilments.ASLEEP);
		float plain = before - beast.getHealth();
		int took = shots(helper, beast, BeastAilment.SLEEP, hunter);
		helper.runAfterDelay(40, () -> {
			helper.assertTrue(took == 6 && BeastAilment.holding(beast) == BeastAilment.SLEEP && !beast.sleeping(), "asleep, and not as in its lair: " + took);
			float lying = beast.getHealth();
			beast.hurtServer(helper.getLevel(), hunter.damageSources().playerAttack(hunter), 10.0F);
			float woken = lying - beast.getHealth();
			helper.assertTrue(Math.abs(woken - plain) < 0.1F && BeastAilment.holding(beast) == null, "woken by it, as if struck half again as hard awake: " + woken + " against " + plain);
			hunter.discard();
			beast.discard();
			helper.succeed();
		});
	}

	/** Lets a blow with everything in it go at a beast from right in front of it; what it took off. */
	private static float whole(final GameTestHelper helper, final GreatBeast beast, final ServerPlayer hunter, final double amount, final boolean full) {
		float before = beast.getHealth();
		ItemStack axe = new ItemStack(MistinnItems.WEAPONS.get(WeaponStyle.CLEAVE).get(WeaponMaterial.IRON));
		HeavyService.strike(hunter, axe, WeaponStyle.CLEAVE, beast, amount, HeavyNumbers.shape(WeaponStyle.CLEAVE, null), full);
		return before - beast.getHealth();
	}

	/** Put to sleep and struck with everything a weapon has, it goes down where it would have got up; a lighter blow only wakes it. */
	@GameTest(maxTicks = 80)
	public void theFirstBlowTells(final GameTestHelper helper) {
		ServerPlayer hunter = hunter(helper, new BlockPos(1, 1, 1));
		for (boolean full : new boolean[] {true, false}) {
			GreatBeast beast = beast(helper, HuntEntities.CINDERBACK);
			float plain = whole(helper, beast, hunter, 10.0 * BeastAilments.ASLEEP, full);
			helper.assertTrue(!BeastTrips.tripped(beast), "awake it stands, struck in full or not");
			shots(helper, beast, BeastAilment.SLEEP, hunter);
			float woken = whole(helper, beast, hunter, 10.0, full);
			helper.assertTrue(Math.abs(woken - plain) < 0.1F, "half again as hard asleep: " + woken + " against " + plain);
			helper.assertTrue(BeastAilment.holding(beast) == null && BeastTrips.tripped(beast) == full, "down from a full one and only then: " + full);
			beast.discard();
		}
		hunter.discard();
		helper.succeed();
	}

	/** So does one asleep in its lair, and the beast is awake and angry once it is up. */
	@GameTest(maxTicks = 200)
	public void theFirstBlowInItsLair(final GameTestHelper helper) {
		ServerPlayer hunter = hunter(helper, new BlockPos(1, 1, 1));
		GreatBeast beast = beast(helper, HuntEntities.CINDERBACK);
		float plain = whole(helper, beast, hunter, 10.0 * WakingBlow.IN_LAIR, true);
		TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
		beast.saveWithoutId(out);
		CompoundTag kept = out.buildResult();
		kept.putBoolean("sleeping", true);
		beast.load(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), kept));
		helper.assertTrue(beast.sleeping(), "asleep in its lair");
		float woken = whole(helper, beast, hunter, 10.0, true);
		helper.assertTrue(Math.abs(woken - plain) < 0.1F, "twice as hard: " + woken + " against " + plain);
		helper.assertTrue(!beast.sleeping() && BeastTrips.tripped(beast) && beast.angry(), "awake, down and angry");
		hunter.discard();
		beast.discard();
		helper.succeed();
	}

	/** A beast that carries poison takes twice as much of it, and every kind of the table can be held and let go. */
	@GameTest(maxTicks = 80)
	public void everyKindGoesDown(final GameTestHelper helper) {
		List<String> wrong = new ArrayList<>();
		for (BeastKind kind : HuntKinds.all()) {
			HuntBeast beast = (HuntBeast) beast(helper, kind.type());
			for (BeastAilment ailment : new BeastAilment[] {BeastAilment.POISON, BeastAilment.SLEEP}) {
				boolean carries = beast.beastKind().element() == ailment.element() || beast.beastKind().second() == ailment.element();
				int took = shots(helper, beast, ailment, null);
				if (took != (carries ? 12 : 6)) {
					wrong.add(beast.kind() + " " + ailment.id() + " " + took);
				}
			}
			if (BeastAilment.holding(beast) != BeastAilment.SLEEP || beast.move() != 0) {
				wrong.add(beast.kind() + " not down");
			}
			beast.discard();
		}
		helper.assertTrue(wrong.isEmpty(), "every kind goes down: " + wrong);
		helper.succeed();
	}
}
