package life.shizune.mistinn.test;

import java.util.EnumMap;
import java.util.Map;
import java.util.Set;
import life.shizune.mistinn.boss.Response;
import life.shizune.mistinn.hunt.BeastMark;
import life.shizune.mistinn.hunt.BeastMind;
import life.shizune.mistinn.hunt.BeastRead;
import life.shizune.mistinn.hunt.GreatBeast;
import life.shizune.mistinn.hunt.Heavyfoot;
import life.shizune.mistinn.hunt.HuntBeast;
import life.shizune.mistinn.hunt.HuntKinds;
import life.shizune.mistinn.path.ApostleMemory;
import life.shizune.mistinn.stamina.RollService;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/**
 * A 歷戰 great beast fights with its head: it keeps no set beat between its moves, comes at once at a hunter who stops
 * to drink or turns their back, turns its blows on where a hunter is going and on the side they keep going to, and keeps
 * what it made of a hunter for the next of its kind they meet. A beast that is not 歷戰 does none of it.
 */
public final class MistinnBeastMindTest {
	/** Its rests: a quarter not taken at all, some drawn out into a long look, the rest of no set length. */
	@GameTest(maxTicks = 20)
	public void keepsNoBeat(final GameTestHelper helper) {
		helper.assertTrue(BeastMind.beat(0.0F) == 0.0 && BeastMind.beat(BeastMind.CHAIN - 0.01F) == 0.0, "a quarter of its rests are not taken");
		helper.assertTrue(BeastMind.stares(BeastMind.CHAIN + 0.01F) && BeastMind.beat(BeastMind.CHAIN + 0.01F) == BeastMind.STARE_LONG,
			"some are drawn out into a long look");
		double low = BeastMind.beat(BeastMind.CHAIN + BeastMind.STARE);
		double high = BeastMind.beat(0.999F);
		helper.assertTrue(low > 0.5 && low < 0.6 && high > 0.99 && high <= 1.0, "and the rest run from a little over half to the whole: " + low + " " + high);
		helper.assertTrue(BeastMind.cut(false, 10.0, 3.0, false, true, false), "a hunter who stops to drink is come at at once");
		helper.assertTrue(BeastMind.cut(false, 10.0, 3.0, false, false, true), "and one who turns their back on it");
		helper.assertTrue(!BeastMind.cut(false, 3.5, 3.0, true, false, false), "a swing is no reason to come, if it is not looking for one");
		helper.assertTrue(BeastMind.cut(true, 3.5, 3.0, false, false, false) && BeastMind.cut(true, 10.0, 3.0, true, false, false),
			"but standing still to draw a blow, it answers one who comes in, or swings");
		helper.assertTrue(!BeastMind.cut(true, 10.0, 3.0, false, false, false), "and waits out one who keeps off");
		helper.succeed();
	}

	/** Where each answer takes a hunter, and which answer is sure enough to be met. */
	@GameTest(maxTicks = 20)
	public void readsTheAnswers(final GameTestHelper helper) {
		// the hunter stands south of the beast: away is south, and facing the beast (north) their left is west
		Vec3 away = new Vec3(0.0, 0.0, 5.0);
		Vec3 left = BeastMind.dodge(Response.ROLL_LEFT, away);
		helper.assertTrue(Math.abs(left.x + Response.ROLL_DISTANCE) < 1.0E-6 && Math.abs(left.z) < 1.0E-6, "a roll to the left goes west: " + left);
		Vec3 back = BeastMind.dodge(Response.ROLL_BACK, away);
		helper.assertTrue(Math.abs(back.z - Response.ROLL_DISTANCE) < 1.0E-6, "a roll back goes on south: " + back);
		helper.assertTrue(BeastMind.dodge(Response.STAY, away).equals(Vec3.ZERO) && BeastMind.dodge(Response.TRADE, away).equals(Vec3.ZERO),
			"one who stands or trades stays where they are");
		Map<Response, Double> split = new EnumMap<>(Response.class);
		split.put(Response.ROLL_LEFT, 1.0);
		split.put(Response.ROLL_RIGHT, 1.0);
		split.put(Response.ROLL_BACK, 1.0);
		helper.assertTrue(BeastMind.sureOf(split) == null, "a hunter who answers three ways alike is not met");
		split.put(Response.ROLL_LEFT, 4.0);
		helper.assertTrue(BeastMind.sureOf(split) == Response.ROLL_LEFT, "one who rolls left two times in three is");
		helper.succeed();
	}

	/**
	 * A 歷戰 Rockjaw watching a hunter walk east turns its blow on where they are going; an unmarked one turns it on
	 * where they stand; and brought down, the 歷戰 one's study of the hunter is kept with them.
	 */
	@GameTest(maxTicks = 80)
	public void leadsAndRemembers(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		GreatBeast veteran = beast(helper, new BlockPos(1, 1, 1));
		veteran.setMark(BeastMark.VETERAN);
		GreatBeast plain = beast(helper, new BlockPos(6, 1, 1));
		Vec3 start = helper.absoluteVec(new Vec3(3.5, 1.0, 8.5));
		hunter.teleportTo(helper.getLevel(), start.x, start.y, start.z, Set.of(), 0.0F, 0.0F, true);
		helper.assertTrue(veteran.mind().active() && !plain.mind().active(), "only the 歷戰 one thinks");
		int[] tick = {0};
		helper.onEachTick(() -> {
			int t = tick[0]++;
			if (t > 30) {
				return;
			}
			hunter.teleportTo(helper.getLevel(), start.x + 0.2 * t, start.y, start.z, Set.of(), 0.0F, 0.0F, true);
			veteran.mind().tick(helper.getLevel(), hunter);
			plain.mind().tick(helper.getLevel(), hunter);
			if (t == 30) {
				helper.assertTrue(veteran.mind().studies(hunter) && !plain.mind().studies(hunter), "the 歷戰 one has been watching the hunter");
				Vec3 aim = veteran.mind().aimAt(hunter);
				helper.assertTrue(aim.x - hunter.getX() > 1.0, "and turns its blow ahead of them, east: " + aim.subtract(hunter.position()));
				helper.assertTrue(plain.mind().aimAt(hunter).equals(hunter.position()), "the plain one, where they stand");
				helper.assertTrue(plain.mind().rest(30, 0.0F) == 30, "and keeps its plain beat");
				helper.assertTrue(veteran.mind().rest(30, 0.0F) == BeastMind.SHORTEST, "where the 歷戰 one comes again at once");
				// at 試手 the roll that would have been no rest is a plain rest, never a long look that punishes a swing
				veteran.mind().tempo(1.5);
				int slowed = veteran.mind().rest(30, 0.0F);
				helper.assertTrue(slowed == (int) Math.round(30 * BeastMind.beat(BeastMind.CHAIN + BeastMind.STARE) * 1.5),
					"slowed, it rests plainly, not a long look that draws a blow: " + slowed);
				veteran.mind().tempo(1.0);
				veteran.mind().died();
				CompoundTag kept = hunter.getAttachedOrElse(ApostleMemory.MEMORY, new CompoundTag()).getCompoundOrEmpty("foes").getCompoundOrEmpty("rockjaw");
				helper.assertTrue(kept.getIntOr("fights", 0) == 1 && kept.getIntOr("won", 0) == 1 && kept.contains("model"),
					"brought down, what it made of the hunter is kept with them: " + kept);
				helper.succeed();
			}
		});
	}

	/**
	 * Let loose on a hunter, a 歷戰 Rockjaw comes at them, learns from its blows what they do about each, and worn down
	 * to where another would limp home, stands and fights on.
	 */
	@GameTest(maxTicks = 400)
	public void fightsOnLearning(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		hunter.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 1000, 4, false, false));
		Vec3 stand = helper.absoluteVec(new Vec3(4.5, 1.0, 7.5));
		hunter.teleportTo(helper.getLevel(), stand.x, stand.y, stand.z, Set.of(), 180.0F, 0.0F, true);
		GreatBeast veteran = beast(helper, new BlockPos(4, 1, 1));
		veteran.setMark(BeastMark.VETERAN);
		veteran.setNoAi(false);
		veteran.setTarget(hunter);
		boolean[] moved = {false, false};
		helper.onEachTick(() -> {
			if (hunter.isAlive()) {
				hunter.setHealth(hunter.getMaxHealth());
			}
			moved[0] |= veteran.move() >= HuntBeast.FIRST;
			if (moved[0] && !moved[1] && veteran.mind().study().model().answered() > 0) {
				moved[1] = true;
				veteran.setHealth(veteran.getMaxHealth() * 0.1F);
				helper.runAfterDelay(10, () -> {
					helper.assertTrue(!veteran.limping() && veteran.mind().standing() && veteran.angry(),
						"worn down, it stands and fights on, in a rage");
					helper.succeed();
				});
			}
		});
	}

	/**
	 * It weighs its blows: one whose recovery this hunter steps into is worth less than one they stand under, the blow
	 * thrown last is marked down, and of the blows it turns over it throws the one worth most. A blow begun at a hunter
	 * who rolls at the tell is taken back, but not twice running, nor once it is on its way.
	 */
	@GameTest(maxTicks = 20)
	public void weighsItsBlows(final GameTestHelper helper) {
		helper.assertTrue(BeastRead.worth(0.8, 0.0, false) < BeastRead.worth(0.3, 0.0, false), "a blow stepped into is worth less");
		helper.assertTrue(BeastRead.worth(0.3, 0.6, false) > BeastRead.worth(0.3, 0.0, false), "one the hunter stands under, more");
		helper.assertTrue(BeastRead.worth(0.3, 0.0, true) < BeastRead.worth(0.3, 0.0, false), "and the one thrown last is marked down");
		Map<Response, Double> answers = new EnumMap<>(Response.class);
		answers.put(Response.STAY, 1.0);
		answers.put(Response.TRADE, 1.0);
		answers.put(Response.ROLL_BACK, 2.0);
		helper.assertTrue(Math.abs(BeastRead.stood(answers) - 0.5) < 1.0E-6, "standing and trading both leave a hunter under it");
		helper.assertTrue(BeastRead.feint(6, 40, true, 0.8, true, false), "a roll at the tell, from one who goes by tells, takes the blow back");
		helper.assertTrue(!BeastRead.feint(6, 40, true, 0.5, true, false), "not from a hunter it has not seen go by tells");
		helper.assertTrue(!BeastRead.feint(6, 40, false, 0.8, true, false), "nor with no roll");
		helper.assertTrue(!BeastRead.feint(20, 40, true, 0.8, true, false), "nor once the blow is on its way");
		helper.assertTrue(!BeastRead.feint(6, 40, true, 0.8, false, false), "nor once it has left its place");
		helper.assertTrue(!BeastRead.feint(6, 40, true, 0.8, true, true), "nor twice running");
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		GreatBeast veteran = beast(helper, new BlockPos(1, 1, 1));
		veteran.setMark(BeastMark.VETERAN);
		BeastMind mind = veteran.mind();
		mind.meet(hunter);
		for (int i = 0; i < 8; i++) {
			mind.study().model().learnOpening("rockjaw:" + Heavyfoot.BITE, true, 4, 2);
			mind.study().model().learnOpening("rockjaw:" + Heavyfoot.SLAM, false, 0, 0);
		}
		helper.assertTrue(mind.worth(Heavyfoot.BITE) < mind.worth(Heavyfoot.SLAM), "the bite this hunter punishes is worth less than the slam they do not");
		RandomSource random = RandomSource.create(7L);
		int[] thrown = {0, 0};
		for (int i = 0; i < 40; i++) {
			mind.pick(random, () -> {
				int move = random.nextInt(2) == 0 ? Heavyfoot.BITE : Heavyfoot.SLAM;
				if (!mind.tries(move)) {
					thrown[move == Heavyfoot.SLAM ? 1 : 0]++;
				}
			}, () -> { });
		}
		helper.assertTrue(thrown[0] + thrown[1] == 40 && thrown[1] >= 30, "so it bites seldom, and slams: " + thrown[0] + " " + thrown[1]);
		mind.tempo(1.5);
		thrown[0] = 0;
		thrown[1] = 0;
		for (int i = 0; i < 40; i++) {
			mind.pick(random, () -> thrown[random.nextInt(2)]++, () -> { });
		}
		helper.assertTrue(thrown[0] >= 10 && thrown[1] >= 10, "slowed for a first meeting, it takes whichever comes: " + thrown[0] + " " + thrown[1]);
		helper.succeed();
	}

	/**
	 * In a fight: a 歷戰 Rockjaw that has seen this hunter roll at the first movement of its slam, time and again, begins
	 * the slam; the hunter rolls at once; and the slam is taken back long before it would have fallen, and another blow
	 * is on its way as the roll ends.
	 */
	@GameTest(maxTicks = 120)
	public void takesABlowBack(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		hunter.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 1000, 4, false, false));
		Vec3 stand = helper.absoluteVec(new Vec3(4.5, 1.0, 9.5));
		hunter.teleportTo(helper.getLevel(), stand.x, stand.y, stand.z, Set.of(), 180.0F, 0.0F, true);
		HuntBeast veteran = (HuntBeast) beast(helper, new BlockPos(4, 1, 2));
		veteran.setMark(BeastMark.VETERAN);
		veteran.mind().meet(hunter);
		veteran.mind().introduce();
		String slam = "rockjaw:" + Heavyfoot.SLAM;
		for (int lead : new int[] {8, 14, 11, 17}) {
			veteran.mind().study().model().learnRoll(slam, 3, lead);
		}
		helper.assertTrue(veteran.mind().study().model().rollsOnTheTell() > BeastRead.FEINT_SURE, "it has seen this hunter go by the tell");
		veteran.setNoAi(false);
		veteran.setTarget(hunter);
		int[] at = {0, -1, -1};
		helper.onEachTick(() -> {
			int t = at[0]++;
			if (hunter.isAlive()) {
				hunter.setHealth(hunter.getMaxHealth());
			}
			if (t == 10) {
				veteran.perform(Heavyfoot.SLAM);
			} else if (t == 12) {
				RollService.request(hunter, 90.0F);
				helper.assertTrue(RollService.dodging(hunter), "the hunter rolls at the tell");
			} else if (t > 12 && at[1] < 0 && veteran.move() != Heavyfoot.SLAM) {
				at[1] = t;
				helper.assertTrue(t - 10 < Heavyfoot.SLAM_TIME * 0.45, "the slam is taken back before it would have fallen: " + (t - 10) + " ticks in");
			} else if (at[1] >= 0 && at[2] < 0 && veteran.move() >= HuntBeast.FIRST) {
				at[2] = t;
				helper.assertTrue(t - at[1] <= BeastRead.FEINT_REST + 3, "and another blow comes as the roll ends: " + (t - at[1]) + " ticks after");
				helper.succeed();
			}
		});
	}

	private static GreatBeast beast(final GameTestHelper helper, final BlockPos at) {
		HuntBeast beast = HuntKinds.byId("rockjaw").type().create(helper.getLevel(), EntitySpawnReason.EVENT);
		Vec3 pos = helper.absoluteVec(Vec3.atBottomCenterOf(at));
		beast.snapTo(pos.x, pos.y, pos.z, 0.0F, 0.0F);
		beast.setNoAi(true);
		helper.getLevel().addFreshEntity(beast);
		return beast;
	}
}
