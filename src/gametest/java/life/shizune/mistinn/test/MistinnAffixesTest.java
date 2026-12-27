package life.shizune.mistinn.test;

import java.util.List;
import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.body.WoundService;
import life.shizune.mistinn.elite.Affix;
import life.shizune.mistinn.elite.EliteService;
import life.shizune.mistinn.elite.SaltCrust;
import life.shizune.mistinn.elite.SharedFate;
import life.shizune.mistinn.enemy.CryService;
import life.shizune.mistinn.enemy.StaggerService;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** What each of the later affixes does, one at a time. */
public final class MistinnAffixesTest {
	/** A bonebreaker's blow on an arm breaks it; one on the chest has no bone to break, and an ordinary elite's does not. */
	@GameTest(maxTicks = 40)
	public void bonesBreak(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		Mob plain = elite(helper, Affix.SWIFT);
		Mob breaker = elite(helper, Affix.BONEBREAKER);
		boolean ordinary;
		boolean chest;
		boolean arm;
		EliteService.certain = true;
		try {
			ordinary = strike(hunter, plain, BodyPart.LEFT_ARM);
			strike(hunter, breaker, BodyPart.TORSO);
			chest = WoundService.get(hunter).get(BodyPart.TORSO).fractured();
			arm = strike(hunter, breaker, BodyPart.LEFT_ARM);
		} finally {
			EliteService.certain = false;
		}
		boolean bled = WoundService.get(hunter).get(BodyPart.LEFT_ARM).bleeding();
		plain.discard();
		breaker.discard();
		hunter.level().getServer().getPlayerList().remove(hunter);
		helper.assertFalse(ordinary, "another elite's blow breaks nothing");
		helper.assertFalse(chest, "there is no limb to break in the chest");
		helper.assertTrue(arm, "a bonebreaker's breaks the arm it lands on");
		helper.assertFalse(bled, "and opens no wound besides");
		helper.succeed();
	}

	/** Blows do little to a whole crust; staggered, it cracks and they go home, until it has grown again. */
	@GameTest(maxTicks = 260)
	public void theCrustCracks(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		Mob crusted = elite(helper, Affix.SALTCRUSTED);
		float turned = harm(hunter, crusted);
		StaggerService.stagger(crusted, StaggerService.TICKS, new Vec3(0.0, 0.0, 1.0));
		boolean cracked = !SaltCrust.whole(crusted);
		float whole = harm(hunter, crusted);
		helper.assertTrue(cracked, "staggered, the crust is off");
		helper.assertTrue(turned > 0.0F && Math.abs(turned / whole - SaltCrust.TAKEN) < 0.08F, "it turned most of the blow: " + turned + " of " + whole);
		helper.runAfterDelay(SaltCrust.CRACKED + 2, () -> {
			boolean again = SaltCrust.whole(crusted);
			crusted.discard();
			hunter.level().getServer().getPlayerList().remove(hunter);
			helper.assertTrue(again, "in time it grows again");
			helper.succeed();
		});
	}

	/** A hushed one calls nobody; another does. */
	@GameTest(maxTicks = 40)
	public void nobodyIsCalled(final GameTestHelper helper) {
		// with their wits about them: one with no free will calls nobody whatever its titles
		Mob hushed = helper.spawn(EntityTypes.ZOMBIE, new BlockPos(2, 2, 2));
		Mob loud = helper.spawn(EntityTypes.ZOMBIE, new BlockPos(4, 2, 4));
		EliteService.make(hushed, List.of(Affix.HUSHED));
		EliteService.make(loud, List.of(Affix.SWIFT));
		int before = CryService.cries;
		CryService.cry(hushed);
		int quiet = CryService.cries - before;
		CryService.cry(loud);
		int called = CryService.cries - before - quiet;
		boolean silent = hushed.isSilent();
		hushed.discard();
		loud.discard();
		helper.assertTrue(silent && quiet == 0, "it makes no sound, and calls nobody: " + quiet);
		helper.assertTrue(called == 1, "as any other would: " + called);
		helper.succeed();
	}

	/** Tied to another, most of a blow goes there; when that one dies the thread snaps, and the elite is hurt and rocked. */
	@GameTest(maxTicks = 80, padding = 12)
	public void theThreadSnaps(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		Mob bound = elite(helper, Affix.FATEBOUND);
		Mob other = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, new BlockPos(6, 2, 3));
		helper.runAfterDelay(22, () -> {
			helper.assertTrue(SharedFate.tied(bound) == other, "it has tied itself to the other");
			float whole = harm(hunter, other);
			bound.setHealth(bound.getMaxHealth());
			other.setHealth(other.getMaxHealth());
			bound.damageCooldownTime = 0;
			bound.hurtServer(helper.getLevel(), hunter.damageSources().playerAttack(hunter), 10.0F);
			float kept = bound.getMaxHealth() - bound.getHealth();
			float passed = other.getMaxHealth() - other.getHealth();
			helper.assertTrue(Math.abs(kept / whole - SharedFate.KEPT) < 0.1F, "it keeps a third of the blow: " + kept + " of " + whole);
			helper.assertTrue(passed > kept * 1.4F, "the other takes the rest: " + passed);
			float before = bound.getHealth();
			other.damageCooldownTime = 0;
			other.hurtServer(helper.getLevel(), hunter.damageSources().playerAttack(hunter), 200.0F);
			helper.assertTrue(StaggerService.staggered(bound), "the other dead, it is rocked");
			helper.assertTrue(before - bound.getHealth() > bound.getMaxHealth() * 0.15F, "and hurt: " + (before - bound.getHealth()));
			helper.assertTrue(SharedFate.tied(bound) == null, "and tied to nobody");
			float free = harm(hunter, bound);
			bound.discard();
			hunter.level().getServer().getPlayerList().remove(hunter);
			helper.assertTrue(Math.abs(free - whole) < 0.6F, "a blow goes home now: " + free + " of " + whole);
			helper.succeed();
		});
	}

	/** What a blow of ten does to it, its life made whole before and after. */
	private static float harm(final ServerPlayer hunter, final Mob mob) {
		mob.setHealth(mob.getMaxHealth());
		mob.damageCooldownTime = 0;
		mob.hurtServer(hunter.level(), hunter.damageSources().playerAttack(hunter), 10.0F);
		float taken = mob.getMaxHealth() - mob.getHealth();
		mob.setHealth(mob.getMaxHealth());
		return taken;
	}

	/** Lands a light blow of this creature's on a part, and says whether that part is broken after it. */
	private static boolean strike(final ServerPlayer hunter, final Mob mob, final BodyPart part) {
		EliteService.struck(hunter, BodyService.Hit.on(part, false), hunter.damageSources().mobAttack(mob), 1.0F);
		return WoundService.get(hunter).get(part).fractured();
	}

	private static Mob elite(final GameTestHelper helper, final Affix affix) {
		Mob mob = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, new BlockPos(3, 2, 3));
		EliteService.make(mob, List.of(affix));
		return mob;
	}
}
