package life.shizune.mistinn.test;

import java.util.List;
import life.shizune.mistinn.achievement.Achievement;
import life.shizune.mistinn.achievement.AchievementService;
import life.shizune.mistinn.elite.Affix;
import life.shizune.mistinn.elite.EliteBars;
import life.shizune.mistinn.elite.EliteService;
import life.shizune.mistinn.enemy.NoiseService;
import life.shizune.mistinn.nemesis.GraveGoal;
import life.shizune.mistinn.nemesis.NemesisMark;
import life.shizune.mistinn.nemesis.NemesisService;
import life.shizune.mistinn.nemesis.Recognition;
import life.shizune.mistinn.salt.SaltService;
import life.shizune.mistinn.team.DownService;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ConversionParams;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** The creature that fells a hunter: what it becomes, which may, and that it stays the same one until it is gone. */
public final class MistinnNemesisTest {
	@GameTest(maxTicks = 40)
	public void theOneThatFelledThem(final GameTestHelper helper) {
		MinecraftServer server = helper.getLevel().getServer();
		ServerPlayer hunter = hunter(helper);
		Mob zombie = creature(helper, EntityTypes.ZOMBIE);
		hunter.die(helper.getLevel().damageSources().mobAttack(zombie));
		NemesisService.Foe foe = NemesisService.of(server, hunter.getUUID());
		helper.assertTrue(foe != null && foe.creature().equals(zombie.getUUID()) && foe.felled() == 1, "it is theirs from the first fall: " + foe);
		helper.assertTrue(NemesisService.isNemesis(zombie) && EliteService.affixes(zombie).size() == 1, "an elite of one affix: " + EliteService.affixes(zombie));
		helper.assertTrue(zombie.isPersistenceRequired() && zombie.hasEffect(MobEffects.FIRE_RESISTANCE), "it neither wanders off nor burns up by day");
		helper.assertTrue(zombie.getCustomName().getContents() instanceof TranslatableContents name && name.getKey().equals("nemesis.mistinn.name"), "it has its heading: " + zombie.getCustomName());

		// another creature does not take its place
		Mob other = creature(helper, EntityTypes.SKELETON);
		NemesisService.felled(hunter, other);
		helper.assertFalse(NemesisService.isNemesis(other) || EliteService.isElite(other), "a hunter has one at a time");

		// each fall to it makes it worse, up to three
		for (int i = 0; i < 4; i++) {
			zombie.setHealth(1.0F);
			NemesisService.felled(hunter, zombie);
			List<Affix> affixes = EliteService.affixes(zombie);
			helper.assertTrue(affixes.size() == Math.min(NemesisService.MOST, i + 2) && affixes.stream().distinct().count() == affixes.size(), "one more affix each time: " + affixes);
			helper.assertTrue(zombie.getHealth() == zombie.getMaxHealth(), "and whole again");
		}
		helper.assertTrue(NemesisService.of(server, hunter.getUUID()).felled() == 5, "it counts them");

		zombie.kill(helper.getLevel());
		helper.assertTrue(NemesisService.of(server, hunter.getUUID()) == null, "dead, it is nobody's");
		NemesisService.felled(hunter, other);
		helper.assertTrue(NemesisService.isNemesis(other), "and another may take its place");
		other.discard();
		helper.assertTrue(NemesisService.of(server, hunter.getUUID()) == null, "one taken out of the world is forgotten");
		gone(hunter);
		helper.succeed();
	}

	/** With a teammate standing it only puts them on the ground: bled out there a minute later, they died of it all the same. */
	@GameTest(maxTicks = 120)
	public void bledOutOfIt(final GameTestHelper helper) {
		MinecraftServer server = helper.getLevel().getServer();
		ServerPlayer hunter = hunter(helper);
		ServerPlayer mate = MockHunter.in(helper, GameType.SURVIVAL);
		mate.snapTo(hunter.getX() + 2.0, hunter.getY(), hunter.getZ(), 0.0F, 0.0F);
		Mob zombie = creature(helper, EntityTypes.ZOMBIE);
		// nobody can be hurt for their first three seconds in the world
		helper.runAfterDelay(65, () -> {
			hunter.hurtServer(helper.getLevel(), helper.getLevel().damageSources().mobAttack(zombie), 1000.0F);
			helper.assertTrue(DownService.isDown(hunter) && DownService.broughtDownBy(hunter) == zombie, "the blow puts them down, and it is known whose it was");
			helper.assertFalse(NemesisService.isNemesis(zombie), "down is not dead yet");
			helper.runAfterDelay(20, () -> {
				// the game itself forgets who struck them within five seconds, long before they bleed out
				hunter.setLastHurtByMob(null);
				DownService.bleedOut(hunter);
				boolean theirs = NemesisService.isNemesis(zombie);
				NemesisService.Foe foe = NemesisService.of(server, hunter.getUUID());
				zombie.discard();
				gone(mate);
				gone(hunter);
				helper.assertTrue(theirs && foe != null && foe.felled() == 1, "bled out, it is theirs: " + foe);
				helper.succeed();
			});
		});
	}

	/** Not one with a name of its own, not a young one, not a kind that is never an elite. */
	@GameTest(maxTicks = 40)
	public void notEveryCreature(final GameTestHelper helper) {
		ServerPlayer hunter = hunter(helper);
		Mob named = creature(helper, EntityTypes.ZOMBIE);
		named.setCustomName(Component.literal("Ash"));
		Mob young = creature(helper, EntityTypes.ZOMBIE);
		young.setBaby(true);
		Mob creeper = creature(helper, EntityTypes.CREEPER);
		for (Mob mob : List.of(named, young, creeper)) {
			NemesisService.felled(hunter, mob);
			boolean taken = NemesisService.isNemesis(mob);
			mob.discard();
			helper.assertFalse(taken, "not this one: " + mob);
		}
		gone(hunter);
		helper.succeed();
	}

	/** Drowned, it is the same one still. */
	@GameTest(maxTicks = 40)
	public void throughTheWater(final GameTestHelper helper) {
		MinecraftServer server = helper.getLevel().getServer();
		ServerPlayer hunter = hunter(helper);
		Mob zombie = creature(helper, EntityTypes.ZOMBIE);
		NemesisService.felled(hunter, zombie);
		NemesisService.felled(hunter, zombie);
		List<Affix> affixes = EliteService.affixes(zombie);
		Mob drowned = zombie.convertTo(EntityTypes.DROWNED, ConversionParams.single(zombie, true, true), mob -> {
		});
		helper.assertTrue(drowned != null && NemesisService.isNemesis(drowned) && EliteService.affixes(drowned).equals(affixes), "the drowned one is theirs, with what it had");
		helper.assertTrue(NemesisService.of(server, hunter.getUUID()).felled() == 2, "and what it did is not forgotten");
		drowned.discard();
		gone(hunter);
		helper.succeed();
	}

	/** Drawn away and left alone, it walks back to where it felled them; with someone to fight it does not. */
	@GameTest(maxTicks = 200)
	public void backToTheGrave(final GameTestHelper helper) {
		// high over the other tests' ground: it is a longer way than one test's own
		MockHunter.hold(helper.getLevel(), helper.absolutePos(new BlockPos(8, 40, 3)), 24);
		// a closed room: it sees half as far again as its kind, and another test's hunter or noise could draw it off
		for (BlockPos pos : BlockPos.betweenClosed(0, 40, 0, 15, 44, 6)) {
			boolean shell = pos.getX() == 0 || pos.getX() == 15 || pos.getY() == 40 || pos.getY() == 44 || pos.getZ() == 0 || pos.getZ() == 6;
			helper.setBlock(pos, shell ? Blocks.STONE : Blocks.AIR);
		}
		ServerPlayer hunter = hunter(helper);
		Vec3 grave = helper.absoluteVec(new Vec3(1.5, 41.0, 1.5));
		hunter.snapTo(grave.x, grave.y, grave.z, 0.0F, 0.0F);
		PathfinderMob zombie = (PathfinderMob) creature(helper, EntityTypes.ZOMBIE);
		NemesisService.felled(hunter, zombie);
		Vec3 far = helper.absoluteVec(new Vec3(14.5, 41.0, 1.5));
		zombie.snapTo(far.x, far.y, far.z, 0.0F, 0.0F);
		GraveGoal goal = new GraveGoal(zombie);
		helper.assertTrue(goal.canUse(), "it has somewhere to go back to");
		zombie.setTarget(hunter);
		helper.assertFalse(goal.canUse(), "not while it has them to fight");
		zombie.setTarget(null);
		gone(hunter);
		zombie.setNoAi(false);
		helper.succeedWhen(() -> {
			double left = zombie.position().distanceTo(grave);
			helper.assertTrue(left < GraveGoal.NEAR, "it is back by the grave: " + left + " after " + zombie.tickCount + " ticks of its own, at " + helper.relativeVec(zombie.position())
				+ ", chasing " + zombie.getTarget() + ", hearing " + NoiseService.heard(zombie) + ", " + EliteService.affixes(zombie));
			zombie.discard();
		});
	}

	/** Settling it pays more the more it has felled them; one that dies by itself pays nobody. */
	@GameTest(maxTicks = 40)
	public void theScoreSettled(final GameTestHelper helper) {
		helper.assertTrue(NemesisService.prize(2) > NemesisService.prize(1) && NemesisService.prize(50) == NemesisService.prize(NemesisService.COUNTED), "more for more, up to a point");
		int once = settle(helper, 1);
		int twice = settle(helper, 2);
		helper.assertTrue(once >= NemesisService.prize(1), "it pays on top of an elite's salt: " + once);
		helper.assertTrue(twice > once, "and more for a second fall: " + twice);

		ServerPlayer hunter = hunter(helper);
		Mob zombie = creature(helper, EntityTypes.ZOMBIE);
		NemesisService.felled(hunter, zombie);
		int before = SaltService.get(hunter);
		zombie.kill(helper.getLevel());
		int after = SaltService.get(hunter);
		gone(hunter);
		helper.assertTrue(after == before, "one that dies by itself pays nothing: " + (after - before));
		helper.succeed();
	}

	/** What a hunter gets for the one that felled them this many times. */
	private static int settle(final GameTestHelper helper, final int felled) {
		ServerPlayer hunter = hunter(helper);
		Mob zombie = creature(helper, EntityTypes.ZOMBIE);
		for (int i = 0; i < felled; i++) {
			NemesisService.felled(hunter, zombie);
		}
		int before = SaltService.get(hunter);
		zombie.setHealth(1.0F);
		zombie.die(helper.getLevel().damageSources().playerAttack(hunter));
		int paid = SaltService.get(hunter) - before;
		helper.assertTrue(AchievementService.has(hunter, Achievement.NEMESIS), "an old score settled is remembered");
		zombie.discard();
		gone(hunter);
		return paid;
	}

	/** It sees its own hunter from further off, and leaves another for them; behind a wall they are hidden from it. */
	@GameTest(maxTicks = 60)
	public void itKnowsThem(final GameTestHelper helper) {
		ServerPlayer hunter = hunter(helper);
		ServerPlayer mate = MockHunter.in(helper, GameType.SURVIVAL);
		mate.snapTo(hunter.getX() + 2.0, hunter.getY(), hunter.getZ(), 0.0F, 0.0F);
		Mob zombie = creature(helper, EntityTypes.ZOMBIE);
		double reach = zombie.getAttributeBaseValue(Attributes.FOLLOW_RANGE);
		NemesisService.felled(hunter, zombie);
		helper.assertTrue(zombie.getAttributeValue(Attributes.FOLLOW_RANGE) >= reach * (1.0 + Recognition.FURTHER) - 0.01, "it sees further: " + zombie.getAttributeValue(Attributes.FOLLOW_RANGE));
		zombie.setNoAi(false);
		zombie.setTarget(mate);
		boolean known = Recognition.look(zombie, hunter);
		zombie.setTarget(null);
		for (BlockPos pos : BlockPos.betweenClosed(0, 2, 3, 6, 5, 3)) {
			helper.setBlock(pos, Blocks.STONE);
		}
		zombie.getSensing().tick();
		boolean through = Recognition.look(zombie, hunter);
		zombie.discard();
		gone(mate);
		gone(hunter);
		helper.assertTrue(known, "it leaves their teammate for them");
		helper.assertFalse(through, "it does not see through a wall");
		helper.succeed();
	}

	/** Its bar is red, and says how many times it has felled them. */
	@GameTest(maxTicks = 60)
	public void itsOwnBar(final GameTestHelper helper) {
		ServerPlayer hunter = hunter(helper);
		Mob zombie = creature(helper, EntityTypes.ZOMBIE);
		EliteService.make(zombie, List.of(Affix.SWIFT));
		zombie.setTarget(hunter);
		helper.runAfterDelay(12, () -> {
			ServerBossEvent bar = EliteBars.of(zombie);
			helper.assertTrue(bar != null && bar.getColor() == BossEvent.BossBarColor.YELLOW, "an elite's bar is gold");
			NemesisService.felled(hunter, zombie);
			NemesisService.felled(hunter, zombie);
			zombie.setTarget(hunter);
			helper.runAfterDelay(12, () -> {
				boolean red = bar.getColor() == BossEvent.BossBarColor.RED;
				boolean counted = bar.getName().getContents() instanceof TranslatableContents name && name.getKey().equals("nemesis.mistinn.bar") && name.getArgs()[1].equals(2);
				String said = bar.getName().getString();
				zombie.discard();
				gone(hunter);
				helper.assertTrue(red && counted, "a nemesis' is red, and counts: " + said);
				helper.succeed();
			});
		});
	}

	/** The hunter's maps show where it stands, then where it was last seen, and nothing once it is gone. */
	@GameTest(maxTicks = 40)
	public void markedOnTheMaps(final GameTestHelper helper) {
		MinecraftServer server = helper.getLevel().getServer();
		ServerPlayer hunter = hunter(helper);
		Mob zombie = creature(helper, EntityTypes.ZOMBIE);
		NemesisMark.update(server, hunter);
		helper.assertTrue(hunter.getAttached(NemesisMark.MARK) == null, "nothing is marked for one who has none");
		NemesisService.felled(hunter, zombie);
		NemesisMark.update(server, hunter);
		helper.assertTrue(GlobalPos.of(helper.getLevel().dimension(), zombie.blockPosition()).equals(hunter.getAttached(NemesisMark.MARK)), "it is marked where it stands");
		zombie.discard();
		NemesisMark.update(server, hunter);
		helper.assertTrue(hunter.getAttached(NemesisMark.MARK) == null, "gone, its mark goes");
		gone(hunter);
		helper.succeed();
	}

	private static Mob creature(final GameTestHelper helper, final net.minecraft.world.entity.EntityType<? extends Mob> type) {
		Mob mob = type.create(helper.getLevel(), EntitySpawnReason.COMMAND);
		Vec3 at = helper.absoluteVec(new Vec3(4.5, 2.0, 4.5));
		mob.snapTo(at.x, at.y, at.z, 180.0F, 0.0F);
		mob.setNoAi(true);
		helper.getLevel().addFreshEntity(mob);
		return mob;
	}

	private static ServerPlayer hunter(final GameTestHelper helper) {
		for (BlockPos pos : BlockPos.betweenClosed(0, 1, 0, 6, 1, 6)) {
			helper.setBlock(pos, Blocks.STONE);
		}
		ServerPlayer player = MockHunter.in(helper, GameType.SURVIVAL);
		Vec3 feet = helper.absoluteVec(new Vec3(1.5, 2.0, 1.5));
		player.snapTo(feet.x, feet.y, feet.z, 0.0F, 0.0F);
		return player;
	}

	private static void gone(final ServerPlayer hunter) {
		hunter.level().getServer().getPlayerList().remove(hunter);
	}
}
