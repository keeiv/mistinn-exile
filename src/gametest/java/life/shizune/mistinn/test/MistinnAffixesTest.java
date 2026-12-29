package life.shizune.mistinn.test;

import java.util.List;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.body.WoundService;
import life.shizune.mistinn.elite.Affix;
import life.shizune.mistinn.elite.Cloven;
import life.shizune.mistinn.elite.EliteService;
import life.shizune.mistinn.elite.Gloomfed;
import life.shizune.mistinn.elite.SaltCrust;
import life.shizune.mistinn.elite.SharedFate;
import life.shizune.mistinn.enemy.CryService;
import life.shizune.mistinn.enemy.StaggerService;
import life.shizune.mistinn.gear.CarriedLight;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.weapon.HeavyNumbers;
import life.shizune.mistinn.weapon.HeavyService;
import life.shizune.mistinn.weapon.Shock;
import life.shizune.mistinn.weapon.WeaponMaterial;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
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

	/** Brought down by an ordinary blow it comes apart in two; by a full heavy one, or burning, it does not. */
	@GameTest(maxTicks = 120, padding = 12)
	public void itComesApart(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		// what comes into the world far from everybody is gone again at once
		hunter.snapTo(helper.absoluteVec(new Vec3(8.0, 2.0, 8.0)));
		Mob first = elite(helper, Affix.CLOVEN);
		first.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
		first.setDropChance(EquipmentSlot.MAINHAND, 0.0F);
		first.hurtServer(helper.getLevel(), hunter.damageSources().playerAttack(hunter), 400.0F);
		helper.runAfterDelay(Cloven.AFTER + 3, () -> {
			List<Zombie> halves = halves(helper);
			helper.assertTrue(halves.size() == 2, "two get up: " + halves.size());
			for (Zombie half : halves) {
				helper.assertTrue(half.getScale() < 0.7F && half.getAttribute(Attributes.MAX_HEALTH).hasModifier(Mistinn.id("cloven_life")), "small, and with little life: " + half.getScale());
				helper.assertFalse(EliteService.isElite(half), "neither comes apart again");
				helper.assertTrue(half.getMainHandItem().is(Items.IRON_SWORD), "it holds the like of what the whole held");
				Shock.disarm(helper.getLevel(), half);
				half.discard();
			}
			helper.assertTrue(helper.getLevel().getEntitiesOfClass(ItemEntity.class, around(helper), item -> item.getItem().is(Items.IRON_SWORD)).isEmpty(),
				"and shaken out of the hand it is nobody's to pick up");
			Mob second = elite(helper, Affix.CLOVEN);
			second.igniteForSeconds(5.0F);
			second.hurtServer(helper.getLevel(), hunter.damageSources().playerAttack(hunter), 400.0F);
			Mob third = elite(helper, Affix.CLOVEN);
			ItemStack hammer = new ItemStack(MistinnItems.WEAPONS.get(WeaponStyle.SMASH).get(WeaponMaterial.IRON));
			HeavyService.strike(hunter, hammer, WeaponStyle.SMASH, third, 400.0, HeavyNumbers.shape(WeaponStyle.SMASH, null), true);
			helper.assertTrue(third.isDeadOrDying(), "a heavy blow brought the last one down");
			helper.runAfterDelay(Cloven.AFTER + 3, () -> {
				int more = halves(helper).size();
				hunter.level().getServer().getPlayerList().remove(hunter);
				helper.assertTrue(more == 0, "nothing gets up from fire or a full blow: " + more);
				helper.succeed();
			});
		});
	}

	/** It mends in the dark and drinks a torch that is carried; beside one that was set down it does neither, and is hurt more. */
	@GameTest(maxTicks = 400, padding = 12, skyAccess = false)
	public void itLivesOnTheDark(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		hunter.snapTo(helper.absoluteVec(new Vec3(6.0, 2.0, 3.0)));
		for (BlockPos pos : BlockPos.betweenClosed(0, 1, 0, 7, 5, 7)) {
			boolean shell = pos.getX() == 0 || pos.getX() == 7 || pos.getZ() == 0 || pos.getZ() == 7 || pos.getY() == 1 || pos.getY() == 5;
			helper.setBlock(pos, shell ? Blocks.STONE : Blocks.AIR);
		}
		hunter.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.TORCH));
		BlockPos stands = helper.absolutePos(new BlockPos(3, 2, 3));
		// light goes out on a thread of its own: a zombie put there before it has is out in the sun, takes fire and burns for eight seconds
		helper.startSequence().thenWaitUntil(() -> {
			int bright = helper.getLevel().getMaxLocalRawBrightness(stands);
			helper.assertTrue(bright < Gloomfed.LIGHT, "it is dark in here: " + bright);
		}).thenExecute(() -> livesOnTheDark(helper, hunter));
	}

	private static void livesOnTheDark(final GameTestHelper helper, final ServerPlayer hunter) {
		Mob elite = elite(helper, Affix.GLOOMFED);
		helper.runAfterDelay(10, () -> {
			helper.assertFalse(Gloomfed.lit(elite), "nothing lights it, and it is not on fire: " + elite.getRemainingFireTicks());
			helper.assertTrue(CarriedLight.bright(hunter) == Gloomfed.GLIMMER, "the torch burns down: " + CarriedLight.bright(hunter));
			elite.setHealth(5.0F);
			helper.runAfterDelay(40, () -> {
				float mended = elite.getHealth();
				float dark = harm(hunter, elite);
				helper.assertTrue(mended > 6.5F, "it mends: " + mended);
				helper.setBlock(new BlockPos(2, 2, 3), Blocks.TORCH);
				// and it comes on in its own time too
				helper.startSequence().thenWaitUntil(() -> helper.assertTrue(Gloomfed.lit(elite), "the torch lights it")).thenExecute(() -> {
					float lit = harm(hunter, elite);
					elite.setHealth(5.0F);
					helper.runAfterDelay(30, () -> {
						float still = elite.getHealth();
						elite.discard();
						hunter.level().getServer().getPlayerList().remove(hunter);
						helper.assertTrue(lit > dark * 1.25F, "a blow goes deeper in the light: " + lit + " beside " + dark);
						helper.assertTrue(still <= 5.0F, "and nothing mends: " + still);
						helper.succeed();
					});
				});
			});
		});
	}

	private static List<Zombie> halves(final GameTestHelper helper) {
		return helper.getLevel().getEntitiesOfClass(Zombie.class, around(helper), LivingEntity::isAlive);
	}

	private static AABB around(final GameTestHelper helper) {
		return new AABB(helper.absolutePos(new BlockPos(3, 2, 3))).inflate(7.0);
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
