package life.shizune.mistinn.test;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import life.shizune.mistinn.achievement.Achievement;
import life.shizune.mistinn.achievement.AchievementService;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.grid.Carried;
import life.shizune.mistinn.hunt.BeastKind;
import life.shizune.mistinn.hunt.BeastMark;
import life.shizune.mistinn.hunt.BeastTrips;
import life.shizune.mistinn.hunt.Frenzy;
import life.shizune.mistinn.hunt.FrenzyMoves;
import life.shizune.mistinn.hunt.FrenzyRise;
import life.shizune.mistinn.hunt.FrenzyScars;
import life.shizune.mistinn.hunt.GreatBeast;
import life.shizune.mistinn.hunt.HuntBeast;
import life.shizune.mistinn.hunt.HuntKinds;
import life.shizune.mistinn.hunt.HuntLog;
import life.shizune.mistinn.hunt.Rageheart;
import life.shizune.mistinn.hunt.Swiftfang;
import life.shizune.mistinn.registry.HuntEntities;
import life.shizune.mistinn.registry.HuntItems;
import life.shizune.mistinn.team.PartyScale;
import life.shizune.mistinn.team.TeamService;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** How strong the great beasts grow, and what they do with it. */
public final class MistinnFrenzyTest {
	/** The strongest beast there can be, hunted by a full party, keeps all the health it is given. */
	@GameTest(maxTicks = 20)
	public void noBeastIsCutShort(final GameTestHelper helper) {
		double party = 1.0 + PartyScale.BEAST_HP * (TeamService.MAX_HUNTERS - 1);
		for (BeastKind kind : HuntKinds.all()) {
			double most = kind.health() * Math.max(BeastMark.VETERAN.health, 1.0 + Frenzy.HEALTH * Frenzy.MOST) * party;
			helper.assertTrue(most <= PartyScale.CEILING, kind.id + " would have " + most + ", past the most a creature may have");
		}
		helper.succeed();
	}

	/** A level makes a beast stronger once, names it, and is read back with it; only the last gives it a mind. */
	@GameTest(maxTicks = 20)
	public void aLevelIsDrivenInOnce(final GameTestHelper helper) {
		GreatBeast beast = beast(helper);
		float plain = beast.getMaxHealth();
		String name = beast.getDisplayName().getString();
		Frenzy.drive(beast, 5);
		Frenzy.drive(beast, 10);
		helper.assertTrue(Frenzy.of(beast) == 5, "it is driven once: " + Frenzy.of(beast));
		helper.assertTrue(Math.abs(beast.getMaxHealth() - plain * 1.2F) < 0.5F && beast.getHealth() == beast.getMaxHealth(), "a fifth more of it at five");
		helper.assertTrue(!beast.getDisplayName().getString().equals(name) && beast.getDisplayName().getString().contains("5"), "named for it: " + beast.getDisplayName().getString());
		helper.assertTrue(!beast.mind().active(), "it does not think yet");
		GreatBeast last = beast(helper);
		Frenzy.drive(last, 99);
		helper.assertTrue(Frenzy.of(last) == Frenzy.MOST && last.mind().active(), "the last level is ten, and it thinks");
		helper.succeed();
	}

	/** Each level beaten opens the next, a kind never hunted opens none, and what is learned on one kind carries to the rest. */
	@GameTest(maxTicks = 20)
	public void beatingOneOpensTheNext(final GameTestHelper helper) {
		HuntLog.Line hunted = HuntLog.Line.EMPTY.with(1.0F, 4000, true, true);
		HuntLog.Log log = new HuntLog.Log(Map.of("cinderback", hunted));
		helper.assertTrue(Frenzy.open(log, "cinderback") == 1 && Frenzy.open(log, "grindmaw") == 0, "one brought down opens its first level and nobody else's");
		log = new HuntLog.Log(Map.of("cinderback", at(hunted, 7), "grindmaw", hunted));
		helper.assertTrue(Frenzy.open(log, "cinderback") == 8, "seven beaten, the eighth opens");
		helper.assertTrue(Frenzy.open(log, "grindmaw") == 5, "another kind begins three behind: " + Frenzy.open(log, "grindmaw"));
		helper.assertTrue(Frenzy.open(new HuntLog.Log(Map.of("cinderback", at(hunted, 10))), "cinderback") == Frenzy.MOST, "there is no eleventh");
		helper.succeed();
	}

	/** Brought down beside someone far ahead, a level past a hunter's own counts only as the next of theirs. */
	@GameTest(maxTicks = 40)
	public void nobodyIsCarriedPastTheirOwn(final GameTestHelper helper) {
		ServerPlayer fresh = hunter(helper);
		fresh.setAttached(HuntLog.LOG, new HuntLog.Log(Map.of("cinderback", HuntLog.Line.EMPTY.with(1.0F, 4000, true, true))));
		GreatBeast beast = beast(helper);
		Frenzy.drive(beast, 8);
		beast.hurtServer(helper.getLevel(), fresh.damageSources().playerAttack(fresh), 50000.0F);
		HuntLog.Line line = HuntLog.get(fresh).line("cinderback");
		helper.assertTrue(line.frenzy() == 1 && line.frenzied() > 0, "one level on, not eight: " + line);
		helper.assertTrue(AchievementService.has(fresh, Achievement.FRENZY_SLAIN) && !AchievementService.has(fresh, Achievement.FRENZY_TEN), "remembered as the first, and not as the last");
		helper.assertFalse(AchievementService.has(fresh, Achievement.GOLD_CROWN) || AchievementService.has(fresh, Achievement.FOUR_MARKS), "and no crown came of it");
		helper.succeed();
	}

	/** The first of every second level leaves shards enough for a heart of any kind, and the next at that level does not. */
	@GameTest(maxTicks = 40)
	public void aFirstLeavesMore(final GameTestHelper helper) {
		ServerPlayer hunter = hunter(helper);
		hunter.setAttached(HuntLog.LOG, new HuntLog.Log(Map.of("cinderback", new HuntLog.Line(1.0F, 1.0F, 4000, 4000, 1, 3, 4000))));
		for (int more : new int[] {Rageheart.SHARDS, 0}) {
			GreatBeast beast = beast(helper);
			Frenzy.drive(beast, 4);
			beast.hurtServer(helper.getLevel(), hunter.damageSources().playerAttack(hunter), 50000.0F);
			int now = held(helper, hunter, HuntItems.CORE_SHARD);
			helper.assertTrue(now == Rageheart.shards(4) + more, "shards at the fourth: " + now + ", " + more + " of them for the first");
		}
		helper.succeed();
	}

	/** The last level, a crown at either end, a swift hunt alone and one untouched: all of it is remembered at the next hunt. */
	@GameTest(maxTicks = 40)
	public void everyMarkIsRemembered(final GameTestHelper helper) {
		ServerPlayer old = hunter(helper);
		old.setAttached(HuntLog.LOG, new HuntLog.Log(Map.of("cinderback", new HuntLog.Line(GreatBeast.GOLD_LARGE, GreatBeast.GOLD_SMALL, 4000, 4000, 1, Frenzy.MOST, 4000))));
		beast(helper).hurtServer(helper.getLevel(), old.damageSources().playerAttack(old), 50000.0F);
		for (Achievement each : List.of(Achievement.FRENZY_TEN, Achievement.GOLD_CROWN, Achievement.FOUR_MARKS)) {
			helper.assertTrue(AchievementService.has(old, each), each + " is remembered");
		}
		helper.succeed();
	}

	/** From its third level every third blow is chased by another, and one that lands on nobody leaves it winded. */
	@GameTest(maxTicks = 20)
	public void aBlowIsChasedByAnother(final GameTestHelper helper) {
		ServerPlayer quarry = hunter(helper);
		Swiftfang beast = swiftfang(helper, 3);
		FrenzyMoves moves = new FrenzyMoves(beast);
		helper.assertTrue(blow(helper, moves, beast, quarry, true) == 20 && blow(helper, moves, beast, quarry, true) == 20, "two blows rested after as ever");
		helper.assertTrue(blow(helper, moves, beast, quarry, true) == FrenzyMoves.CHASE_AFTER, "the third is chased");
		helper.assertTrue(blow(helper, moves, beast, quarry, false) == 20 + FrenzyMoves.WINDED, "the chase lands on nobody, and it is winded");
		blow(helper, moves, beast, quarry, false);
		blow(helper, moves, beast, quarry, false);
		blow(helper, moves, beast, quarry, false);
		helper.assertTrue(blow(helper, moves, beast, quarry, true) == 20, "a chase that lands is no opening");
		beast.perform(HuntBeast.ROAR);
		moves.tick(helper.getLevel(), quarry, () -> { });
		helper.assertTrue(moves.rest(14) == 14, "a roar is no blow");
		Swiftfang low = swiftfang(helper, 2);
		FrenzyMoves plain = new FrenzyMoves(low);
		for (int i = 0; i < 6; i++) {
			helper.assertTrue(blow(helper, plain, low, quarry, true) == 20, "none of it under the third level");
		}
		helper.succeed();
	}

	/** From its fifth level the ground opens where its quarry was: after a warning, twice at most, and it closes again. */
	@GameTest(maxTicks = 140)
	public void theGroundOpensWhereTheyStood(final GameTestHelper helper) {
		helper.setBlock(new BlockPos(5, 1, 5), Blocks.STONE);
		ServerPlayer quarry = hunter(helper);
		quarry.snapTo(helper.absoluteVec(new Vec3(5.5, 2.0, 5.5)));
		Swiftfang beast = swiftfang(helper, 5);
		FrenzyMoves moves = new FrenzyMoves(beast);
		float whole = BodyService.get(quarry).total();
		for (int i = 0; i < 5; i++) {
			begins(helper, moves, beast, quarry);
		}
		helper.assertTrue(moves.scars().all().size() == FrenzyScars.MOST, "every other blow, and two at most: " + moves.scars().all());
		helper.assertTrue(BodyService.get(quarry).total() == whole, "it only cracks at first");
		helper.onEachTick(() -> moves.tick(helper.getLevel(), quarry, () -> { }));
		helper.runAfterDelay(FrenzyScars.WARNS + 30, () -> helper.assertTrue(BodyService.get(quarry).total() < whole, "whoever stays is burnt"));
		helper.runAfterDelay(FrenzyScars.WARNS + FrenzyScars.LASTS + 10, () -> {
			helper.assertTrue(moves.scars().all().isEmpty(), "they close");
			helper.succeed();
		});
	}

	/** From its seventh level, worn to a quarter: one breath, three blows with hardly a rest, and down; once, and it does not limp home. */
	@GameTest(maxTicks = 20)
	public void itsLastStandLeavesItDown(final GameTestHelper helper) {
		ServerPlayer quarry = hunter(helper);
		Swiftfang beast = swiftfang(helper, 7);
		beast.setHealth(beast.getMaxHealth() * 0.2F);
		helper.assertTrue(beast.mind().standsLast() && !swiftfang(helper, 6).mind().standsLast(), "it stays to the end from the seventh");
		FrenzyMoves moves = new FrenzyMoves(beast);
		int[] fought = {0};
		for (int i = 0; i < FrenzyMoves.BREATH; i++) {
			moves.tick(helper.getLevel(), quarry, () -> fought[0]++);
		}
		helper.assertTrue(fought[0] == 0, "it does nothing while it draws breath");
		for (int i = 0; i < FrenzyMoves.STAND_BLOWS; i++) {
			helper.assertTrue(!BeastTrips.tripped(beast), "on its feet till the last blow");
			helper.assertTrue(blow(helper, moves, beast, quarry, true) == FrenzyMoves.STAND_REST, "hardly a rest");
		}
		helper.assertTrue(BeastTrips.tripped(beast), "then it has nothing left");
		beast.perform(0);
		moves.tick(helper.getLevel(), quarry, () -> fought[0]++);
		helper.assertTrue(fought[0] == 1, "only once");
		helper.succeed();
	}

	/** From its ninth level it throws off whoever is by it as it gets up, a while after it began to, and nobody past the ring. */
	@GameTest(maxTicks = 20)
	public void itDoesNotGetUpQuietly(final GameTestHelper helper) {
		ServerPlayer near = hunter(helper);
		ServerPlayer far = hunter(helper);
		Swiftfang beast = swiftfang(helper, 9);
		near.snapTo(beast.position().add(beast.getBbWidth() * 0.5 + 1.0, 0.0, 0.0));
		far.snapTo(beast.position().add(beast.getBbWidth() * 0.5 + FrenzyRise.REACH + 0.5, 0.0, 0.0));
		float whole = BodyService.get(near).total();
		FrenzyMoves moves = new FrenzyMoves(beast);
		beast.perform(HuntBeast.STUNNED);
		moves.tick(helper.getLevel(), near, () -> beast.perform(0));
		moves.rest(20);
		int[] fought = {0};
		for (int i = 0; i < FrenzyRise.TELL - 1; i++) {
			moves.tick(helper.getLevel(), near, () -> fought[0]++);
		}
		helper.assertTrue(fought[0] == 0 && beast.move() == HuntBeast.ROAR && BodyService.get(near).total() == whole, "it rears, and nobody is hurt yet");
		moves.tick(helper.getLevel(), near, () -> fought[0]++);
		helper.assertTrue(BodyService.get(near).total() < whole, "whoever stayed by it is thrown off");
		helper.assertTrue(BodyService.get(far).total() == whole, "and nobody past the ring");
		moves.tick(helper.getLevel(), near, () -> fought[0]++);
		helper.assertTrue(fought[0] == 1 && beast.move() == 0, "then it fights on");
		helper.succeed();
	}

	/** Its next blow begins this tick. */
	private static void begins(final GameTestHelper helper, final FrenzyMoves moves, final Swiftfang beast, final ServerPlayer quarry) {
		beast.perform(0);
		moves.tick(helper.getLevel(), quarry, () -> beast.perform(Swiftfang.BITE));
	}

	/** One blow of its own from beginning to end, landing or not; the rest after it, from a plain one of twenty. */
	private static int blow(final GameTestHelper helper, final FrenzyMoves moves, final Swiftfang beast, final ServerPlayer quarry, final boolean lands) {
		beast.perform(Swiftfang.BITE);
		moves.tick(helper.getLevel(), quarry, () -> moves.landing(lands));
		beast.perform(0);
		return moves.rest(20);
	}

	private static Swiftfang swiftfang(final GameTestHelper helper, final int level) {
		Swiftfang beast = (Swiftfang) helper.spawn(Objects.requireNonNull(HuntKinds.byId("stormhide")).type(), new BlockPos(3, 2, 3));
		beast.setNoAi(true);
		Frenzy.drive(beast, level);
		return beast;
	}

	/** Whoever brings a frenzied one down has its heart and shards of it, more at a higher level; an ordinary one leaves neither. */
	@GameTest(maxTicks = 40)
	public void itsHeartIsLeft(final GameTestHelper helper) {
		ServerPlayer hunter = hunter(helper);
		// nothing is a first for this one
		hunter.setAttached(HuntLog.LOG, new HuntLog.Log(Map.of("cinderback", at(HuntLog.Line.EMPTY.with(1.0F, 4000, true, true), Frenzy.MOST))));
		for (int level : new int[] {0, 1, 6, 10}) {
			GreatBeast beast = beast(helper);
			Frenzy.drive(beast, level);
			beast.hurtServer(helper.getLevel(), hunter.damageSources().playerAttack(hunter), 50000.0F);
			int hearts = held(helper, hunter, Rageheart.EMBER.item());
			helper.assertTrue(hearts == Rageheart.hearts(level), "hearts at " + level + ": " + hearts);
			helper.assertTrue(held(helper, hunter, HuntItems.CORE_SHARD) == Rageheart.shards(level), "shards at " + level);
		}
		for (int level = 1; level <= Frenzy.MOST; level++) {
			int worth = Rageheart.hearts(level) * Rageheart.SHARDS + Rageheart.shards(level);
			helper.assertTrue(Rageheart.shards(level) > 0 && worth > Rageheart.hearts(level - 1) * Rageheart.SHARDS + Rageheart.shards(level - 1),
				"a harder one leaves more, at " + level + ": " + worth);
		}
		for (Rageheart heart : Rageheart.values()) {
			helper.assertTrue(helper.getLevel().recipeAccess().byKey(ResourceKey.create(Registries.RECIPE, Mistinn.id(heart.id()))).isPresent(), heart + " is made from shards");
		}
		helper.succeed();
	}

	/** How many of this a hunter was just given, in their pack or at their feet; and they are taken away again. */
	private static int held(final GameTestHelper helper, final ServerPlayer hunter, final Item item) {
		int held = Carried.take(hunter, item, 99);
		for (ItemEntity lying : helper.getLevel().getEntitiesOfClass(ItemEntity.class, hunter.getBoundingBox().inflate(4.0), one -> one.getItem().is(item))) {
			held += lying.getItem().getCount();
			lying.discard();
		}
		return held;
	}

	private static HuntLog.Line at(final HuntLog.Line line, final int frenzy) {
		return new HuntLog.Line(line.largest(), line.smallest(), line.quickest(), line.alone(), line.unhurt(), frenzy, 4000);
	}

	private static GreatBeast beast(final GameTestHelper helper) {
		GreatBeast beast = helper.spawn(HuntEntities.CINDERBACK, new BlockPos(3, 2, 3));
		beast.setNoAi(true);
		return beast;
	}

	private static ServerPlayer hunter(final GameTestHelper helper) {
		ServerPlayer player = MockHunter.in(helper, GameType.SURVIVAL);
		player.snapTo(helper.absoluteVec(new Vec3(1.5, 2.0, 1.5)));
		player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
		return player;
	}
}
