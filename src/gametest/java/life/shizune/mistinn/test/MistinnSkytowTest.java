package life.shizune.mistinn.test;

import java.util.List;
import java.util.Set;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.hunt.BeastTrips;
import life.shizune.mistinn.hunt.Cinderback;
import life.shizune.mistinn.hunt.HuntBeast;
import life.shizune.mistinn.hunt.HuntKinds;
import life.shizune.mistinn.registry.HuntEntities;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.registry.MistinnTab;
import life.shizune.mistinn.skytow.SilkArt;
import life.shizune.mistinn.skytow.Skytow;
import life.shizune.mistinn.skytow.SkytowRescue;
import life.shizune.mistinn.skytow.SkytowService;
import life.shizune.mistinn.skytow.SkytowSnares;
import life.shizune.mistinn.stamina.StaminaService;
import life.shizune.mistinn.team.DownService;
import life.shizune.mistinn.weapon.HeavyReach;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/**
 * 曳空蟲 on a dedicated server: the case gives two bugs, each pull spends one and a little stamina, the bugs come home
 * on their own clock, a catch needs a blow first, and a hunter with no arm to hold the line lets nothing go; then the
 * ways that are this world's own: one hand, the fog tide, a wild bug and a snapped line.
 */
public final class MistinnSkytowTest {
	/** Steps of the server's own clock it takes a bug to come home. */
	private static final int STEPS_HOME = SkytowService.BACK_TICKS / 4;

	/** A diagonal stitch grazes the near corner between quarter-block marks. The far corner is just outside the line. */
	@GameTest(maxTicks = 100)
	public void grazingStitch(final GameTestHelper helper) {
		ServerPlayer player = MockHunter.in(helper, GameType.SURVIVAL);
		Vec3 start = helper.absoluteVec(new Vec3(1.5, 12.0, 1.5));
		player.teleportTo(helper.getLevel(), start.x, start.y, start.z, Set.of(), -45.0F, 0.0F, true);
		LivingEntity near = EntityTypes.HUSK.create(helper.getLevel(), EntitySpawnReason.COMMAND);
		LivingEntity far = EntityTypes.HUSK.create(helper.getLevel(), EntitySpawnReason.COMMAND);
		double along = 5.125 / Math.sqrt(2.0);
		double half = (near.getBbWidth() + SilkArt.PIERCE.shape().width()) / 2.0;
		near.setPos(start.add(along + half - 0.03, 0.0, along - half + 0.03));
		far.setPos(start.add(along - half - 0.03, 0.0, along + half + 0.03));
		helper.getLevel().addFreshEntity(near);
		helper.getLevel().addFreshEntity(far);
		try {
			List<LivingEntity> hit = HeavyReach.targets(player, SilkArt.PIERCE.shape());
			helper.assertTrue(hit.contains(near), "the spear crosses a corner between the marks");
			helper.assertFalse(hit.contains(far), "the opposite corner stays clear of the spear");
		} finally {
			near.discard();
			far.discard();
			helper.getLevel().getServer().getPlayerList().remove(player);
		}
		helper.succeed();
	}

	/** The cross described in the guide makes one case. The tab shows that same case once. */
	@GameTest(maxTicks = 100)
	public void findingTheCase(final GameTestHelper helper) {
		CraftingInput input = CraftingInput.of(3, 3, List.of(
			ItemStack.EMPTY, new ItemStack(Items.STRING), ItemStack.EMPTY,
			new ItemStack(Items.GLASS_PANE), new ItemStack(Items.FIREFLY_BUSH), new ItemStack(Items.GLASS_PANE),
			ItemStack.EMPTY, new ItemStack(Items.IRON_INGOT), ItemStack.EMPTY));
		ResourceKey<Recipe<?>> key = ResourceKey.create(Registries.RECIPE, Mistinn.id("skytow_case"));
		ItemStack made = helper.getLevel().getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel(), key)
			.map(holder -> holder.value().assemble(input)).orElse(ItemStack.EMPTY);
		helper.assertTrue(made.is(MistinnItems.SKYTOW_CASE) && made.getCount() == 1, "a bush between two panes, thread above and iron below");
		MistinnTab.TAB.buildContents(new CreativeModeTab.ItemDisplayParameters(helper.getLevel().enabledFeatures(), false, helper.getLevel().registryAccess()));
		helper.assertTrue(MistinnTab.TAB.getDisplayItems().stream().filter(item -> item.is(MistinnItems.SKYTOW_CASE)).count() == 1, "one case in the creative tab");
		helper.succeed();
	}

	@GameTest(maxTicks = 100)
	public void bugsAndPulls(final GameTestHelper helper) {
		ServerPlayer player = MockHunter.in(helper, GameType.SURVIVAL);
		Vec3 ahead = player.position().add(0.0, 3.0, 6.0);
		helper.assertFalse(SkytowService.request(player, SkytowService.Kind.PULL, ahead), "no case, no bug");

		player.getInventory().add(new ItemStack(MistinnItems.SKYTOW_CASE));
		SkytowService.keepNow(player);
		helper.assertTrue(Skytow.of(player).held() == SkytowService.BUGS && Skytow.of(player).ready() == SkytowService.BUGS,
			"a case carried holds two: " + Skytow.of(player));

		float stamina = StaminaService.get(player);
		helper.assertTrue(SkytowService.request(player, SkytowService.Kind.PULL, ahead), "a pull lets one go");
		helper.assertTrue(Skytow.of(player).ready() == 1, "one left in the case: " + Skytow.of(player));
		helper.assertTrue(Math.abs(stamina - StaminaService.get(player) - SkytowService.COST) < 1.0E-3F,
			"and the pull costs its stamina: " + (stamina - StaminaService.get(player)));
		helper.assertTrue(SkytowService.request(player, SkytowService.Kind.PULL, ahead), "the second goes too");
		helper.assertFalse(SkytowService.request(player, SkytowService.Kind.PULL, ahead), "with both out, nothing is left to let go");

		for (int i = 0; i < STEPS_HOME - 1; i++) {
			SkytowService.keepNow(player);
		}
		helper.assertTrue(Skytow.of(player).ready() == 0, "not home a step early: " + Skytow.of(player));
		SkytowService.keepNow(player);
		helper.assertTrue(Skytow.of(player).ready() == SkytowService.BUGS && Skytow.of(player).away().isEmpty(), "both home after eight seconds: " + Skytow.of(player));

		player.getInventory().clearContent();
		SkytowService.keepNow(player);
		helper.assertTrue(Skytow.of(player).held() == 0, "the case put down takes its bugs with it");
		player.getInventory().add(new ItemStack(MistinnItems.SKYTOW_CASE));
		SkytowService.keepNow(player);

		BodyService.set(player, BodyService.get(player).with(BodyPart.RIGHT_ARM, 0.0F));
		helper.assertTrue(SkytowService.handFree(player), "one arm still holds the line");
		BodyService.set(player, BodyService.get(player).with(BodyPart.LEFT_ARM, 0.0F));
		helper.assertFalse(SkytowService.handFree(player), "no arm left to hold it");
		helper.assertFalse(SkytowService.request(player, SkytowService.Kind.PULL, ahead), "so no bug goes");
		BodyService.restoreAll(player);

		helper.assertFalse(SkytowService.request(player, SkytowService.Kind.CATCH, ahead), "a catch with no blow to catch");
		// past the new hunter's moment of grace, so the blow lands
		helper.runAfterDelay(70, () -> {
			helper.assertTrue(player.hurtServer(helper.getLevel(), helper.getLevel().damageSources().generic(), 1.0F), "a hurt that is no blow lands");
			helper.assertFalse(SkytowService.request(player, SkytowService.Kind.CATCH, ahead), "but a bleed or a burn knocks no one off their feet");
			player.damageCooldownTime = 0;
			player.fallDistance = 6.0;
			helper.assertTrue(player.hurtServer(helper.getLevel(), helper.getLevel().damageSources().explosion(null, null), 1.0F), "a blast lands");
			float rested = StaminaService.get(player);
			helper.assertTrue(SkytowService.request(player, SkytowService.Kind.CATCH, ahead), "a catch after a blow");
			helper.assertTrue(player.fallDistance == 0.0, "the line forgives the fall");
			helper.assertTrue(StaminaService.get(player) >= rested, "and a catch costs a bug, not stamina");
			helper.assertFalse(SkytowService.request(player, SkytowService.Kind.CATCH, ahead), "one blow can be caught only once");
			SkytowService.wallNow(player, true);
			helper.assertFalse(SkytowService.wallRun(player), "a catch leaves no pull to run up a wall on");
			helper.succeed();
		});
	}

	/** 單臂, 霧養, 斷絲 and 野蟲: the ways of the bugs that are this world's own. */
	@GameTest(maxTicks = 100)
	public void ownWays(final GameTestHelper helper) {
		ServerPlayer player = MockHunter.in(helper, GameType.SURVIVAL);
		Vec3 ahead = player.position().add(0.0, 3.0, 6.0);
		player.getInventory().add(new ItemStack(MistinnItems.SKYTOW_CASE));
		SkytowService.keepNow(player);

		// one hand holds the whole of it
		helper.assertTrue(SkytowService.hands(player) == 2 && SkytowService.pullTicks(player) == SkytowService.PULL_TICKS, "two hands, the full pull");
		BodyService.set(player, BodyService.get(player).with(BodyPart.RIGHT_ARM, 0.0F));
		helper.assertTrue(SkytowService.hands(player) == 1 && SkytowService.pullTicks(player) == SkytowService.ONE_HAND_TICKS, "one hand, a shorter pull");
		helper.assertFalse(SkytowService.rightHand(player), "and the line is in the hand that can hold it");
		float arm = BodyService.get(player).get(BodyPart.LEFT_ARM);
		helper.assertTrue(SkytowService.request(player, SkytowService.Kind.PULL, ahead), "a one-handed pull");
		helper.assertTrue(Math.abs(arm - BodyService.get(player).get(BodyPart.LEFT_ARM) - SkytowService.ONE_HAND_STRAIN) < 1.0E-3F,
			"the arm that held it feels it: " + BodyService.get(player));
		BodyService.restoreAll(player);

		// home faster in the fog tide
		player.setAttached(Skytow.BUGS, new Skytow(SkytowService.BUGS, java.util.List.of(SkytowService.BACK_TICKS), 0));
		player.setAttached(life.shizune.mistinn.tide.TideService.FOG, true);
		helper.assertTrue(SkytowService.rate(player) == SkytowService.FOG_RATE, "the fog tide brings them home faster");
		SkytowService.keepNow(player);
		helper.assertTrue(Skytow.of(player).away().getFirst() == SkytowService.BACK_TICKS - Math.round(4 * SkytowService.FOG_RATE), "by a bigger step: " + Skytow.of(player));
		player.removeAttached(life.shizune.mistinn.tide.TideService.FOG);
		helper.assertTrue(SkytowService.rate(player) == 1.0F, "and at the usual pace out of it");

		// coaxing one in leaves the bugs still out on their own clocks, however often the hand goes in
		player.setAttached(Skytow.BUGS, new Skytow(SkytowService.BUGS, java.util.List.of(100), 0));
		life.shizune.mistinn.skytow.WildBugs.coax(player, player.blockPosition());
		life.shizune.mistinn.skytow.WildBugs.coax(player, player.blockPosition());
		helper.assertTrue(Skytow.of(player).away().equals(java.util.List.of(100)) && Skytow.of(player).held() == 3,
			"the clock of the bug still out is untouched: " + Skytow.of(player));

		// a wild bug: a third, while it stays
		player.setAttached(Skytow.BUGS, new Skytow(SkytowService.BUGS, java.util.List.of(), 0));
		life.shizune.mistinn.skytow.WildBugs.coax(player, player.blockPosition());
		helper.assertTrue(Skytow.of(player).held() == 3 && Skytow.of(player).ready() == 3, "a wild bug makes three: " + Skytow.of(player));
		for (int i = 0; i < 3; i++) {
			helper.assertTrue(SkytowService.request(player, SkytowService.Kind.PULL, ahead), "pull " + (i + 1) + " of three");
			StaminaService.restore(player, 100.0F);
		}
		// its time all but up while all three are out
		player.setAttached(Skytow.BUGS, Skytow.of(player).withWild(4));
		SkytowService.keepNow(player);
		Skytow left = Skytow.of(player);
		helper.assertTrue(left.wild() == 0 && left.held() == 2 && left.away().size() == 2 && left.ready() == 0,
			"its time up, it goes its own way, and the two of the case are still out: " + left);

		// struck while towed, the silk snaps
		player.setAttached(Skytow.BUGS, new Skytow(SkytowService.BUGS, java.util.List.of(), 0));
		helper.runAfterDelay(70, () -> {
			helper.assertTrue(SkytowService.request(player, SkytowService.Kind.PULL, ahead), "a pull");
			helper.assertTrue(player.hurtServer(helper.getLevel(), helper.getLevel().damageSources().explosion(null, null), 1.0F), "and a blast while it lasts");
			helper.assertTrue(Skytow.of(player).away().getFirst() >= 2 * SkytowService.BACK_TICKS - 8,
				"the line snaps: that bug takes as long again to come home: " + Skytow.of(player));

			// feet on a wall, the line has done its work: a blow there snaps nothing
			player.setAttached(Skytow.BUGS, new Skytow(SkytowService.BUGS, java.util.List.of(), 0));
			StaminaService.restore(player, 100.0F);
			player.damageCooldownTime = 0;
			helper.assertTrue(SkytowService.request(player, SkytowService.Kind.PULL, ahead), "a pull into a wall");
			SkytowService.wallNow(player, true);
			helper.assertTrue(SkytowService.wallRun(player), "and up it");
			helper.assertTrue(player.hurtServer(helper.getLevel(), helper.getLevel().damageSources().explosion(null, null), 1.0F), "a blast on the wall");
			helper.assertTrue(Skytow.of(player).away().getFirst() <= SkytowService.BACK_TICKS && SkytowService.wallRun(player),
				"the line held and the run goes on: " + Skytow.of(player));
			SkytowService.wallNow(player, false);
			SkytowService.wallNow(player, true);
			helper.assertFalse(SkytowService.wallRun(player), "one pull does not buy a second run up the wall");
			helper.succeed();
		});
	}

	/** Putting down the case takes effect before the next check of the hunter's pockets. */
	@GameTest
	public void letGoOfTheCase(final GameTestHelper helper) {
		ServerPlayer player = MockHunter.in(helper, GameType.SURVIVAL);
		player.getInventory().add(new ItemStack(MistinnItems.SKYTOW_CASE));
		SkytowService.keepNow(player);
		player.getInventory().clearContent();
		Vec3 ahead = player.position().add(0.0, 2.0, 5.0);
		helper.assertFalse(SkytowService.request(player, SkytowService.Kind.PULL, ahead), "no pull on the way out of the pocket");
		helper.assertFalse(SkytowSnares.string(player, ahead), "nor a line without the case");
		helper.assertTrue(Skytow.of(player).ready() == 2, "no bug spent while putting the case away");
		helper.succeed();
	}

	/** The line belongs to the hunter who strung it. A new session cannot spend those same two bugs again. */
	@GameTest
	public void leavingTakesTheLineDown(final GameTestHelper helper) {
		ServerPlayer player = MockHunter.in(helper, GameType.SURVIVAL);
		Vec3 feet = helper.absoluteVec(new Vec3(1.5, 2.0, 1.5));
		player.snapTo(feet.x, feet.y, feet.z, 0.0F, 0.0F);
		player.getInventory().add(new ItemStack(MistinnItems.SKYTOW_CASE));
		SkytowService.keepNow(player);
		int before = SkytowSnares.count();
		helper.assertTrue(SkytowSnares.string(player, feet.add(5.0, 0.0, 0.0)), "a new line");
		helper.getLevel().getServer().getPlayerList().remove(player);
		helper.assertTrue(SkytowSnares.count() == before, "the line left with its hunter");
		helper.succeed();
	}

	/** A line that cannot move anyone costs nothing. One hunter has only one pair of hands. */
	@GameTest
	public void oneHaulAtATime(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		ServerPlayer near = MockHunter.in(helper, GameType.SURVIVAL);
		ServerPlayer far = MockHunter.in(helper, GameType.SURVIVAL);
		Vec3 feet = helper.absoluteVec(new Vec3(1.5, 3.0, 1.5));
		hunter.snapTo(feet.x, feet.y, feet.z, 0.0F, 0.0F);
		near.snapTo(feet.x + 1.0, feet.y, feet.z, 0.0F, 0.0F);
		far.snapTo(feet.x, feet.y, feet.z + 6.0, 0.0F, 0.0F);
		hunter.getInventory().add(new ItemStack(MistinnItems.SKYTOW_CASE));
		SkytowService.keepNow(hunter);
		DownService.knockDown(near);
		DownService.knockDown(far);
		float stamina = StaminaService.get(hunter);
		helper.assertFalse(SkytowRescue.haul(hunter, near.getId()), "already at the hunter's feet, no line is needed");
		helper.assertTrue(Skytow.of(hunter).ready() == 2 && StaminaService.get(hunter) == stamina, "both bugs and the stamina are still there");
		helper.assertTrue(SkytowRescue.haul(hunter, far.getId()), "a teammate further away is hauled in");
		near.snapTo(feet.x + 4.0, feet.y, feet.z, 0.0F, 0.0F);
		helper.assertFalse(SkytowRescue.haul(hunter, near.getId()), "the hands on one line cannot haul a second hunter");
		helper.assertFalse(SkytowService.request(hunter, SkytowService.Kind.PULL, feet.add(0.0, 2.0, 5.0)), "the hunter cannot fly off with the body");
		helper.assertTrue(Skytow.of(hunter).ready() == 1 && !SkytowRescue.hauled(near), "the other bug has not gone");
		DownService.revive(far, null);
		SkytowRescue.tick(helper.getLevel().getServer());
		helper.assertTrue(SkytowRescue.haul(hunter, near.getId()), "the hands are free as soon as the first is up");
		DownService.revive(near, null);
		SkytowRescue.tick(helper.getLevel().getServer());
		helper.succeed();
	}

	/** A body cannot be hauled round a wall or across the world after the hunter has left. */
	@GameTest
	public void haulGoesSlack(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		ServerPlayer mate = MockHunter.in(helper, GameType.SURVIVAL);
		Vec3 feet = helper.absoluteVec(new Vec3(1.5, 3.0, 1.5));
		hunter.snapTo(feet.x, feet.y, feet.z, 0.0F, 0.0F);
		mate.snapTo(feet.x, feet.y, feet.z + 6.0, 0.0F, 0.0F);
		hunter.getInventory().add(new ItemStack(MistinnItems.SKYTOW_CASE));
		SkytowService.keepNow(hunter);
		DownService.knockDown(mate);
		helper.assertTrue(SkytowRescue.haul(hunter, mate.getId()), "a clear line at first");
		hunter.snapTo(feet.x - 20.0, feet.y, feet.z, 0.0F, 0.0F);
		SkytowRescue.tick(helper.getLevel().getServer());
		helper.assertFalse(SkytowRescue.hauled(mate), "the hunter is out of reach");
		helper.assertTrue(mate.getDeltaMovement().horizontalDistanceSqr() < 1.0E-6, "a slack line never pulls");
		hunter.snapTo(feet.x, feet.y, feet.z, 0.0F, 0.0F);
		helper.assertTrue(SkytowRescue.haul(hunter, mate.getId()), "a second clear line");
		for (int y = 0; y < 3; y++) {
			helper.getLevel().setBlock(hunter.blockPosition().offset(0, y, 2), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(), 2);
		}
		SkytowRescue.tick(helper.getLevel().getServer());
		helper.assertFalse(SkytowRescue.hauled(mate), "stone between the two stops the line");
		DownService.revive(mate, null);
		helper.succeed();
	}

	/** 絆絲 and 曳救: a line strung low trips a charging beast and lets a walking one by; a bug hauls a downed teammate in. */
	@GameTest(maxTicks = 100)
	public void snareAndHaul(final GameTestHelper helper) {
		MinecraftServer server = helper.getLevel().getServer();
		ServerPlayer player = MockHunter.in(helper, GameType.SURVIVAL);
		Vec3 base = helper.absoluteVec(new Vec3(1.5, 1.0, 1.5));
		player.teleportTo(helper.getLevel(), base.x, base.y, base.z, Set.of(), 0.0F, 0.0F, true);
		player.getInventory().add(new ItemStack(MistinnItems.SKYTOW_CASE));
		SkytowService.keepNow(player);

		// a line six long, at the knees
		int before = SkytowSnares.count();
		helper.assertFalse(SkytowSnares.string(player, base.add(1.0, 0.0, 0.0)), "too short a line is not strung");
		helper.assertTrue(SkytowSnares.string(player, base.add(6.0, 0.0, 0.0)), "a line strung six blocks");
		helper.assertTrue(Skytow.of(player).ready() == 0 && Skytow.of(player).strung() == SkytowSnares.BUGS && Skytow.of(player).away().isEmpty(),
			"both bugs hold it: " + Skytow.of(player));
		for (int i = 0; i < 100; i++) {
			SkytowService.keepNow(player);
		}
		helper.assertTrue(Skytow.of(player).ready() == 0, "and do not come home while it holds, however long: " + Skytow.of(player));
		helper.assertTrue(SkytowSnares.count() == before + 1, "the line is up");
		helper.assertFalse(SkytowSnares.string(player, base.add(0.0, 0.0, 6.0)), "and there are no bugs left for another");

		// a hunted beast: over it at a walk, down at a run
		HuntBeast beast = HuntKinds.byId("rockjaw").type().create(helper.getLevel(), EntitySpawnReason.EVENT);
		beast.snapTo(base.x + 3.0, base.y, base.z, 0.0F, 0.0F);
		beast.setNoAi(true);
		helper.getLevel().addFreshEntity(beast);
		beast.xo = beast.getX();
		// as fast as the fastest beast chases on foot
		beast.zo = beast.getZ() - 0.26;
		SkytowSnares.tick(server);
		helper.assertTrue(SkytowSnares.count() == before + 1 && !BeastTrips.tripped(beast), "a beast chasing on foot steps over the line");
		// as slow as the slowest charge of the smallest beast
		beast.zo = beast.getZ() - 0.61;
		SkytowSnares.tick(server);
		helper.assertTrue(beast.move() == HuntBeast.STUNNED, "one charging through it goes down, dazed");
		helper.assertTrue(SkytowSnares.count() == before && SkytowSnares.wary(beast), "the line goes with it, and the beast watches its feet a while");
		helper.assertTrue(Skytow.of(player).strung() == 0 && Skytow.of(player).away().equals(List.of(SkytowSnares.HOME_TICKS, SkytowSnares.HOME_TICKS)),
			"the two bugs let go and start home, half the way: " + Skytow.of(player));

		// the brute's charge, into another line: it goes down in its own daze
		player.setAttached(Skytow.BUGS, new Skytow(SkytowService.BUGS, List.of(), 0));
		helper.assertTrue(SkytowSnares.string(player, base.add(0.0, 0.0, 6.0)), "another line");
		Cinderback brute = HuntEntities.CINDERBACK.create(helper.getLevel(), EntitySpawnReason.EVENT);
		brute.snapTo(base.x, base.y, base.z + 3.0, 0.0F, 0.0F);
		brute.setNoAi(true);
		helper.getLevel().addFreshEntity(brute);
		brute.xo = brute.getX() - Cinderback.CHARGE_SPEED;
		brute.zo = brute.getZ();
		SkytowSnares.tick(server);
		helper.assertTrue(brute.move() == Cinderback.STUNNED && SkytowSnares.count() == before, "the brute's charge trips over it, and it is dazed as at a wall");

		// a downed teammate hauled in
		ServerPlayer casualty = MockHunter.in(helper, GameType.SURVIVAL);
		casualty.teleportTo(helper.getLevel(), base.x, base.y, base.z + 6.0, Set.of(), 0.0F, 0.0F, true);
		player.setAttached(Skytow.BUGS, new Skytow(SkytowService.BUGS, List.of(), 0));
		StaminaService.restore(player, 100.0F);
		helper.assertFalse(SkytowRescue.haul(player, casualty.getId()), "one on their feet needs no hauling");
		DownService.knockDown(casualty);
		helper.assertTrue(SkytowRescue.haul(player, casualty.getId()), "a downed teammate is hauled in");
		helper.assertTrue(Skytow.of(player).ready() == 1, "for one bug: " + Skytow.of(player));
		helper.assertFalse(SkytowRescue.haul(player, casualty.getId()), "and by one line at a time");
		SkytowRescue.tick(server);
		Vec3 pull = casualty.getDeltaMovement();
		helper.assertTrue(pull.z < -0.3 && Math.abs(pull.x) < 0.05 && SkytowRescue.hauled(casualty), "along the ground toward the hunter: " + pull);
		DownService.revive(casualty, null);
		SkytowRescue.tick(server);
		helper.assertFalse(SkytowRescue.hauled(casualty), "back on their feet, the line lets go");
		// the one hauling goes down too: the line goes slack
		DownService.knockDown(casualty);
		player.setAttached(Skytow.BUGS, new Skytow(SkytowService.BUGS, List.of(), 0));
		StaminaService.restore(player, 100.0F);
		helper.assertTrue(SkytowRescue.haul(player, casualty.getId()), "hauled again");
		DownService.knockDown(player);
		SkytowRescue.tick(server);
		helper.assertFalse(SkytowRescue.hauled(casualty), "the hunter hauling goes down, and the line goes slack");
		DownService.revive(player, null);
		DownService.revive(casualty, null);
		helper.succeed();
	}
}
