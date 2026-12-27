package life.shizune.mistinn.test;

import java.util.List;
import java.util.Set;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.registry.MistinnEntities;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.team.DownService;
import life.shizune.mistinn.wendrake.Errand;
import life.shizune.mistinn.wendrake.Keeping;
import life.shizune.mistinn.wendrake.QuillWhistleItem;
import life.shizune.mistinn.wendrake.Wendrake;
import life.shizune.mistinn.wild.Airs;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

/** What passes between a hunter and a wendrake, on a flat well away from everything else: won, thrown, called, let go, beaten down, and what it does for them. */
public final class MistinnWendrakeTest {
	/** Each test has a stretch of the flat of its own, far from any test's plot. */
	static Vec3 flat(final GameTestHelper helper, final int lane) {
		BlockPos middle = MistinnWendrakeWayTest.ground(helper.getLevel(), 20000, 20000 + lane * 600);
		MockHunter.hold(helper.getLevel(), middle, 112);
		return Vec3.atBottomCenterOf(middle);
	}

	static ServerPlayer hunter(final GameTestHelper helper, final Vec3 at) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		stand(hunter, at);
		return hunter;
	}

	private static void stand(final ServerPlayer hunter, final Vec3 at) {
		hunter.teleportTo(hunter.level(), at.x, at.y, at.z, Set.of(), 0.0F, 0.0F, true);
	}

	private static Wendrake wild(final GameTestHelper helper, final Vec3 at) {
		Wendrake self = MistinnEntities.WENDRAKE.create(helper.getLevel(), EntitySpawnReason.COMMAND);
		self.snapTo(at.x, at.y, at.z, 0.0F, 0.0F);
		self.setPersistenceRequired();
		helper.getLevel().addFreshEntity(self);
		return self;
	}

	static Wendrake own(final GameTestHelper helper, final ServerPlayer hunter, final Vec3 at) {
		Wendrake self = wild(helper, at);
		self.joins(hunter);
		use(hunter, self, new ItemStack(Items.SADDLE));
		helper.assertTrue(self.isSaddled() && hunter.getMainHandItem().isEmpty(), "it takes a saddle from the hand");
		return self;
	}

	private static void use(final ServerPlayer hunter, final Wendrake on, final ItemStack held) {
		hunter.setItemInHand(InteractionHand.MAIN_HAND, held);
		hunter.interactOn(on, InteractionHand.MAIN_HAND, Vec3.ZERO);
	}

	static void gone(final ServerPlayer hunter, final Wendrake... all) {
		for (Wendrake self : all) {
			self.discard();
		}
		hunter.level().getServer().getPlayerList().remove(hunter);
	}

	/** Fed three times it lets a hunter up, runs with them, and is theirs if they look where it goes; and they can have no other. */
	@GameTest(maxTicks = 700)
	public void itTakesToOneWhoRunsWithIt(final GameTestHelper helper) {
		Vec3 at = flat(helper, 0);
		ServerPlayer hunter = hunter(helper, at);
		Wendrake self = wild(helper, at.add(0.0, 0.0, 2.0));
		Vec3[] last = {self.position()};
		double[] road = {0.0};
		helper.onEachTick(() -> {
			road[0] += hunter.isPassenger() ? self.position().subtract(last[0]).horizontalDistance() : 0.0;
			last[0] = self.position();
		});
		helper.startSequence()
			.thenWaitUntil(() -> helper.assertTrue(self.tickCount > 5, "the ground there is awake"))
			.thenExecuteAfter(2, () -> {
				use(hunter, self, ItemStack.EMPTY);
				helper.assertFalse(hunter.isPassenger(), "it lets nobody up who has not fed it");
				use(hunter, self, new ItemStack(Items.SWEET_BERRIES, 8));
				use(hunter, self, hunter.getMainHandItem());
				helper.assertTrue(hunter.getMainHandItem().getCount() == 7, "it takes one at a time: " + hunter.getMainHandItem().getCount());
			})
			.thenExecuteAfter(56, () -> use(hunter, self, hunter.getMainHandItem()))
			.thenExecuteAfter(56, () -> {
				use(hunter, self, hunter.getMainHandItem());
				helper.assertTrue(hunter.getMainHandItem().getCount() == 5, "three meals");
				stand(hunter, self.position().add(1.5, 0.0, 0.0));
				use(hunter, self, ItemStack.EMPTY);
				helper.assertTrue(hunter.getVehicle() == self, "and up");
			})
			.thenExecuteFor(200, () -> {
				hunter.setYRot(self.yBodyRot);
				helper.assertTrue(hunter.getVehicle() == self, "they stay on it");
			})
			.thenWaitUntil(() -> {
				hunter.setYRot(self.yBodyRot);
				helper.assertTrue(self.isTamed(), "it takes to them");
			})
			.thenExecute(() -> {
				helper.assertTrue(self.isOwnedBy(hunter) && Keeping.find(hunter) == self, "it is theirs");
				helper.assertTrue(road[0] > 50.0, "it has run some way: " + road[0]);
				helper.assertTrue(hunter.getInventory().contains(new ItemStack(MistinnItems.QUILL_WHISTLE)), "and they have a whistle of its quill");
				hunter.stopRiding();
				Wendrake other = wild(helper, hunter.position().add(1.0, 0.0, 1.0));
				use(hunter, other, new ItemStack(Items.APPLE));
				use(hunter, other, ItemStack.EMPTY);
				helper.assertFalse(hunter.isPassenger(), "nobody has two");
				gone(hunter, self, other);
			})
			.thenSucceed();
	}

	/** One who looks away is thrown, before it has run its run; one more meal and they may try again. */
	@GameTest(maxTicks = 500)
	public void itThrowsOneWhoLooksAway(final GameTestHelper helper) {
		Vec3 at = flat(helper, 1);
		ServerPlayer hunter = hunter(helper, at);
		Wendrake self = wild(helper, at.add(0.0, 0.0, 2.0));
		ItemStack berries = new ItemStack(Items.SWEET_BERRIES, 8);
		helper.startSequence()
			.thenWaitUntil(() -> helper.assertTrue(self.tickCount > 5, "the ground there is awake"))
			.thenExecuteAfter(2, () -> use(hunter, self, berries))
			.thenExecuteAfter(56, () -> use(hunter, self, berries))
			.thenExecuteAfter(56, () -> {
				use(hunter, self, berries);
				use(hunter, self, ItemStack.EMPTY);
				helper.assertTrue(hunter.getVehicle() == self, "up");
			})
			.thenExecuteFor(70, () -> hunter.setYRot(self.yBodyRot + 180.0F))
			.thenExecute(() -> {
				helper.assertTrue(!hunter.isPassenger() && !self.isTamed(), "off again");
				stand(hunter, self.position().add(1.0, 0.0, 0.0));
				use(hunter, self, ItemStack.EMPTY);
				helper.assertFalse(hunter.isPassenger(), "it will not have them straight back");
				use(hunter, self, berries);
				use(hunter, self, ItemStack.EMPTY);
				helper.assertTrue(hunter.getVehicle() == self, "but for one more meal it will");
				hunter.stopRiding();
				gone(hunter, self);
			})
			.thenSucceed();
	}

	/** 看風: crouched thirty blocks up the wind of it they are smelt, and as far down the wind of it they are not. */
	@GameTest(maxTicks = 200)
	public void itSmellsThemDownTheWind(final GameTestHelper helper) {
		Vec3 at = flat(helper, 2);
		Vec3 wind = Airs.over(helper.getLevel()).normalize();
		ServerPlayer hunter = hunter(helper, at);
		hunter.setShiftKeyDown(true);
		Wendrake down = wild(helper, at.add(wind.scale(26.0)));
		Wendrake up = wild(helper, at.add(wind.scale(-26.0)));
		up.getNavigation().stop();
		helper.runAfterDelay(140, () -> {
			helper.assertTrue(down.distanceTo(hunter) > 32.0F, "the one down the wind of them is away: " + down.distanceTo(hunter));
			helper.assertTrue(up.distanceTo(hunter) < 45.0F && up.distanceTo(hunter) + 6.0F < down.distanceTo(hunter) + 12.0F, "the one up the wind knows nothing: " + up.distanceTo(hunter));
			gone(hunter, down, up);
			helper.succeed();
		});
	}

	/** Beaten down it does not die; three meals have it up, and a day by itself does. */
	@GameTest(maxTicks = 300)
	public void itIsBeatenDownAndGetsUp(final GameTestHelper helper) {
		Vec3 at = flat(helper, 3);
		ServerPlayer hunter = hunter(helper, at);
		Wendrake self = own(helper, hunter, at.add(0.0, 0.0, 2.0));
		ServerLevel level = helper.getLevel();
		helper.startSequence()
			.thenWaitUntil(() -> helper.assertTrue(self.tickCount > 5, "the ground there is awake"))
			.thenExecuteAfter(2, () -> {
				self.hurtServer(level, level.damageSources().generic(), 200.0F);
				helper.assertTrue(self.isAlive() && self.isDowned(), "it is down, not dead");
				helper.assertFalse(self.hurtServer(level, level.damageSources().generic(), 200.0F), "nothing troubles it further");
				use(hunter, self, new ItemStack(Items.COD, 8));
			})
			.thenExecuteAfter(56, () -> use(hunter, self, hunter.getMainHandItem()))
			.thenExecuteAfter(56, () -> {
				helper.assertTrue(self.isDowned(), "two are not enough");
				use(hunter, self, hunter.getMainHandItem());
				helper.assertTrue(!self.isDowned() && self.getHealth() >= 19.0F, "three are: " + self.getHealth());
				helper.assertFalse(self.hurtServer(level, level.damageSources().playerAttack(hunter), 5.0F), "its own hunter cannot hurt it");
				self.kill(level);
				helper.assertTrue(!self.isAlive() && Keeping.of(hunter) == null, "what is meant to end it does, and they have none");
				gone(hunter);
			})
			.thenSucceed();
	}

	/** The whistle: near enough it runs to them; from further it sets out, and the answer says so. Used on it twice, it goes free. */
	@GameTest(maxTicks = 900)
	public void itComesToTheWhistle(final GameTestHelper helper) {
		Vec3 at = flat(helper, 4);
		ServerPlayer hunter = hunter(helper, at);
		helper.assertTrue(said(hunter).equals("message.mistinn.whistle.none"), "there is nobody to hear");
		Wendrake self = own(helper, hunter, at.add(60.0, 0.0, 0.0));
		helper.startSequence()
			.thenWaitUntil(() -> helper.assertTrue(self.tickCount > 5, "the ground there is awake"))
			.thenExecuteAfter(5, () -> helper.assertTrue(said(hunter).equals("message.mistinn.whistle.heard"), "it has heard"))
			.thenWaitUntil(() -> helper.assertTrue(self.distanceTo(hunter) < 4.5F, "it runs to them: " + self.distanceTo(hunter)))
			.thenExecute(() -> stand(hunter, self.position().add(-150.0, 0.0, 0.0)))
			.thenExecuteAfter(5, () -> {
				helper.assertTrue(said(hunter).equals("message.mistinn.whistle.near"), "it answers from further off");
				helper.assertTrue(self.isComing(), "and sets out");
			})
			.thenWaitUntil(() -> helper.assertTrue(!self.isComing() && self.distanceTo(hunter) < 12.0F, "it comes the whole way: " + self.distanceTo(hunter)))
			.thenExecute(() -> {
				hunter.setShiftKeyDown(true);
				stand(hunter, self.position().add(1.0, 0.0, 0.0));
				use(hunter, self, new ItemStack(MistinnItems.QUILL_WHISTLE));
				helper.assertTrue(self.isTamed(), "once is only asking");
				use(hunter, self, hunter.getMainHandItem());
				helper.assertTrue(!self.isTamed() && Keeping.of(hunter) == null, "twice lets it go");
				List<ItemEntity> left = helper.getLevel().getEntitiesOfClass(ItemEntity.class, self.getBoundingBox().inflate(3.0), i -> i.getItem().is(Items.SADDLE));
				helper.assertValueEqual(left.size(), 1, "saddles it leaves them");
				left.forEach(ItemEntity::discard);
				gone(hunter, self);
			})
			.thenSucceed();
	}

	/** Under a drift of powder snow it gets up on top of it, goes over it, comes down off it on its wings, and takes no harm of it. */
	@GameTest(maxTicks = 700)
	public void deepSnowDoesNotHoldIt(final GameTestHelper helper) {
		Vec3 at = flat(helper, 9);
		ServerLevel level = helper.getLevel();
		ServerPlayer hunter = hunter(helper, at);
		BlockPos drift = BlockPos.containing(at).east(60);
		BlockPos.betweenClosed(drift.offset(-9, 0, -9), drift.offset(9, 2, 9)).forEach(p -> level.setBlockAndUpdate(p, Blocks.POWDER_SNOW.defaultBlockState()));
		Wendrake self = own(helper, hunter, Vec3.atBottomCenterOf(drift));
		double[] top = {0.0};
		boolean[] winged = {false};
		helper.onEachTick(() -> {
			top[0] = Math.max(top[0], self.getY() - at.y);
			winged[0] |= self.isGliding() && self.getDeltaMovement().y >= -0.33;
		});
		helper.startSequence()
			.thenWaitUntil(() -> helper.assertTrue(self.tickCount > 5, "the ground there is awake"))
			.thenExecuteAfter(5, () -> {
				stand(hunter, at.add(-60.0, 0.0, 0.0));
				said(hunter);
				helper.assertTrue(self.isComing(), "it sets out");
			})
			.thenWaitUntil(() -> helper.assertTrue(!self.isComing() && self.distanceTo(hunter) < 12.0F, "it comes the whole way: " + self.position() + " " + top[0]))
			.thenExecute(() -> {
				helper.assertTrue(top[0] > 2.8, "over the top of the drift: " + top[0]);
				helper.assertTrue(winged[0] && !self.isGliding(), "it comes down on its wings, and folds them");
				helper.assertValueEqual(self.getHealth(), self.getMaxHealth(), "its health after it");
				helper.assertValueEqual(self.homeward().helped(), 0, "times it was helped");
				BlockPos.betweenClosed(drift.offset(-9, 0, -9), drift.offset(9, 2, 9)).forEach(p -> level.setBlockAndUpdate(p, Blocks.AIR.defaultBlockState()));
				gone(hunter, self);
			})
			.thenSucceed();
	}

	private static String said(final ServerPlayer hunter) {
		return ((TranslatableContents) QuillWhistleItem.blow(hunter).getContents()).getKey();
	}

	/** 放韁: it takes a rider who has let go of the reins to the place they marked, and stops there. */
	@GameTest(maxTicks = 600)
	public void itTakesThemWhereTheyMark(final GameTestHelper helper) {
		Vec3 at = flat(helper, 5);
		ServerPlayer hunter = hunter(helper, at);
		Wendrake self = own(helper, hunter, at.add(1.0, 0.0, 0.0));
		BlockPos to = BlockPos.containing(at.add(-10.0, 0.0, 55.0));
		helper.startSequence()
			.thenWaitUntil(() -> helper.assertTrue(self.tickCount > 5, "the ground there is awake"))
			.thenExecuteAfter(5, () -> {
				hunter.startRiding(self);
				helper.assertTrue(self.getControllingPassenger() == hunter, "they hold the reins");
				helper.assertTrue(Errand.marked(hunter, to), "they mark a place");
				helper.assertTrue(self.isLoose() && self.getControllingPassenger() == null, "and let go");
			})
			.thenWaitUntil(() -> helper.assertFalse(self.isLoose(), "it is there: " + self.position().subtract(at)))
			.thenExecute(() -> {
				helper.assertTrue(self.position().distanceTo(Vec3.atBottomCenterOf(to)) < 6.0, "at the place itself: " + self.position().subtract(at));
				helper.assertTrue(hunter.getVehicle() == self && self.getControllingPassenger() == hunter, "with them still up, and the reins theirs again");
				hunter.stopRiding();
				gone(hunter, self);
			})
			.thenSucceed();
	}

	/** The saddle is no safe place: a hard blow has the rider out of it, a light one does not. */
	@GameTest(maxTicks = 160)
	public void aHardBlowUnseatsThem(final GameTestHelper helper) {
		Vec3 at = flat(helper, 6);
		ServerPlayer hunter = hunter(helper, at);
		Wendrake self = own(helper, hunter, at.add(1.0, 0.0, 0.0));
		Monster foe = EntityTypes.ZOMBIE.create(helper.getLevel(), EntitySpawnReason.COMMAND);
		foe.setNoAi(true);
		foe.snapTo(at.x, at.y, at.z + 3.0, 0.0F, 0.0F);
		helper.getLevel().addFreshEntity(foe);
		helper.runAfterDelay(100, () -> {
			hunter.startRiding(self);
			hunter.hurtServer(helper.getLevel(), helper.getLevel().damageSources().mobAttack(foe), 2.0F);
			helper.assertTrue(hunter.getVehicle() == self, "a light one does not");
			hunter.hurtServer(helper.getLevel(), helper.getLevel().damageSources().mobAttack(foe), 14.0F);
			helper.assertFalse(hunter.isPassenger(), "a hard one does");
			foe.discard();
			gone(hunter, self);
			helper.succeed();
		});
	}

	/** 叼走: its hunter is down with monsters about, and it drags them off, away from those. */
	@GameTest(maxTicks = 500)
	public void itDragsThemClear(final GameTestHelper helper) {
		Vec3 at = flat(helper, 7);
		ServerPlayer hunter = hunter(helper, at);
		Wendrake self = own(helper, hunter, at.add(12.0, 0.0, 4.0));
		Monster[] foes = new Monster[3];
		for (int i = 0; i < foes.length; i++) {
			foes[i] = EntityTypes.ZOMBIE.create(helper.getLevel(), EntitySpawnReason.COMMAND);
			foes[i].setNoAi(true);
			foes[i].snapTo(at.x - 3.0 + i * 3.0, at.y, at.z - 5.0, 0.0F, 0.0F);
			helper.getLevel().addFreshEntity(foes[i]);
		}
		helper.runAfterDelay(40, () -> DownService.knockDown(hunter));
		helper.onEachTick(() -> {
			// what a real hunter's own side does with the pull it is sent
			if (hunter.isAlive() && self.isCarrying()) {
				hunter.move(MoverType.SELF, hunter.getDeltaMovement());
			}
		});
		helper.succeedWhen(() -> {
			helper.assertTrue(hunter.getZ() - at.z > 18.0, "it has them well away from the monsters: " + hunter.position().subtract(at) + " " + self.isCarrying());
			for (Monster foe : foes) {
				foe.discard();
			}
			gone(hunter, self);
		});
	}

	/** One that has come a long way always has a plume to give, and something it found besides. */
	@GameTest
	public void whatItBringsBack(final GameTestHelper helper) {
		Wendrake self = MistinnEntities.WENDRAKE.create(helper.getLevel(), EntitySpawnReason.COMMAND);
		LootParams with = new LootParams.Builder(helper.getLevel()).withParameter(LootContextParams.THIS_ENTITY, self)
			.withParameter(LootContextParams.ORIGIN, self.position()).create(LootContextParamSets.GIFT);
		for (int i = 0; i < 20; i++) {
			List<ItemStack> found = helper.getLevel().getServer().reloadableRegistries()
				.getLootTable(ResourceKey.create(Registries.LOOT_TABLE, Mistinn.id("gameplay/wendrake_finds"))).getRandomItems(with);
			helper.assertTrue(found.size() >= 2 && found.stream().anyMatch(s -> s.is(MistinnItems.WENDRAKE_PLUME)), "a plume and something more: " + found);
		}
		helper.succeed();
	}
}
