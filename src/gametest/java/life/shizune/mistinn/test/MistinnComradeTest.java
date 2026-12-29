package life.shizune.mistinn.test;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Consumer;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.comrade.Comrade;
import life.shizune.mistinn.comrade.ComradeArm;
import life.shizune.mistinn.comrade.ComradeParty;
import life.shizune.mistinn.comrade.ComradeSpar;
import life.shizune.mistinn.comrade.ComradeTalk;
import life.shizune.mistinn.comrade.ComradeWho;
import life.shizune.mistinn.dragon.DragonPhase;
import life.shizune.mistinn.dragon.DragonQuarter;
import life.shizune.mistinn.dragon.DragonSpar;
import life.shizune.mistinn.dragon.WhiteDragon;
import life.shizune.mistinn.registry.DragonEntities;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

/** Those who come along against the white dragon: what they may bring, how they think, and what they leave to the hunter. */
public final class MistinnComradeTest {
	private static final int SETTLES = 70;

	private static int grounds;

	private static synchronized BlockPos ground(final ServerLevel level) {
		BlockPos middle = new BlockPos(-800 + 160 * grounds++, 200, -14000);
		DragonSpar.keepsClear(middle);
		MockHunter.force(level, middle, 64, true);
		for (BlockPos each : BlockPos.betweenClosed(middle.offset(-40, -1, -40), middle.offset(40, -1, 40))) {
			level.setBlock(each, Blocks.STONE.defaultBlockState(), 2);
		}
		return middle;
	}

	/** They fight beside a hunter of this kind for so long, and then it is looked at what came of it. */
	private static void fight(final GameTestHelper helper, final DragonSpar.Style style, final DragonPhase phase, final int ticks, final Consumer<ComradeSpar> come, final Consumer<ComradeSpar> then) {
		ServerLevel level = helper.getLevel();
		BlockPos middle = ground(level);
		WhiteDragon dragon = DragonEntities.WHITE_DRAGON.create(level, EntitySpawnReason.COMMAND);
		dragon.snapTo(middle.getX() + 0.5, middle.getY(), middle.getZ() + 0.5, 0.0F, 0.0F);
		level.addFreshEntity(dragon);
		dragon.fate(phase);
		dragon.light(phase.lamps);
		ServerPlayer hunter = MockHunter.in(level, GameType.SURVIVAL);
		hunter.teleportTo(level, middle.getX() + 0.5, middle.getY(), middle.getZ() + 18.5, Set.of(), 180.0F, 0.0F, true);
		DragonSpar spar = new DragonSpar(dragon, hunter, style);
		ComradeSpar with = new ComradeSpar(dragon, hunter);
		int[] at = {0};
		helper.onEachTick(() -> {
			int tick = at[0]++;
			if (tick == SETTLES) {
				come.accept(with);
				spar.begins(3);
			} else if (tick == SETTLES + ticks) {
				Mistinn.LOGGER.info("[comrade {} {}] {}", style, phase, with.told(40));
				with.ends();
				spar.ends(level);
				helper.assertTrue(with.wrong.isEmpty(), style + ": " + with.wrong);
				List<String> over = ComradeTalk.over(with);
				helper.assertTrue(over.isEmpty(), style + " said over one another: " + over);
				then.accept(with);
			} else if (tick > SETTLES && tick < SETTLES + ticks) {
				spar.goes(level);
				with.goes(level);
			}
		});
	}

	/** 3412 with a longsword, beside one who fights well: they get at it, stay out of the way of most of it, and leave it the hunter's fight. */
	@GameTest(maxTicks = 2600)
	public void oneWithALongsword(final GameTestHelper helper) {
		fight(helper, DragonSpar.Style.LEFT, DragonPhase.WHITE, 2400, with -> with.joins(helper.getLevel(), ComradeWho.APOSTLE, ComradeArm.LONGSWORD), with -> {
			helper.assertTrue(with.landed() >= 20, "they land no more than " + with.landed() + " blows in two minutes");
			helper.assertTrue(with.hunters() >= 0.6, "no more than " + with.hunters() + " of it is meant for the hunter");
			helper.succeed();
		});
	}

	/** They do not win it for a hunter who does next to nothing: the further ahead of the hunter they are, the less their blows are worth, until the hunter strikes. */
	@GameTest
	public void theyKeepToTheHuntersPace(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos middle = ground(level);
		WhiteDragon dragon = DragonEntities.WHITE_DRAGON.create(level, EntitySpawnReason.COMMAND);
		dragon.snapTo(middle.getX() + 0.5, middle.getY(), middle.getZ() + 0.5, 0.0F, 0.0F);
		level.addFreshEntity(dragon);
		ServerPlayer hunter = MockHunter.in(level, GameType.SURVIVAL);
		hunter.teleportTo(level, middle.getX() + 0.5, middle.getY(), middle.getZ() + 18.5, Set.of(), 180.0F, 0.0F, true);
		ComradeSpar with = new ComradeSpar(dragon, hunter);
		Comrade ally = with.joins(level, ComradeWho.APOSTLE, ComradeArm.GREATSWORD);
		float first = with.share();
		float lost = 0.0F;
		for (int i = 0; i < 60; i++) {
			float before = dragon.getHealth();
			dragon.damageCooldownTime = 0;
			dragon.struckAt(level, ally.damageSources().mobAttack(ally), DragonQuarter.CHEST, 10.0F * with.share());
			lost += before - dragon.getHealth();
		}
		float slack = with.share();
		helper.assertTrue(lost > 0.0F && slack < first * 0.8F, "a blow of theirs is worth " + slack + " after doing " + lost + " alone, and was " + first);
		for (int i = 0; i < 30; i++) {
			dragon.damageCooldownTime = 0;
			dragon.struckAt(level, hunter.damageSources().playerAttack(hunter), DragonQuarter.CHEST, 10.0F);
		}
		float after = with.share();
		helper.assertTrue(after >= first * 0.99F, "the hunter has struck, and a blow of theirs is still worth " + after);
		with.ends();
		dragon.discard();
		level.getServer().getPlayerList().remove(hunter);
		helper.succeed();
	}

	/** All three of them, with a horn among them, against one that is burning. */
	@GameTest(maxTicks = 2600)
	public void allThree(final GameTestHelper helper) {
		fight(helper, DragonSpar.Style.LEFT, DragonPhase.LIT, 2400, with -> {
			with.joins(helper.getLevel(), ComradeWho.APOSTLE, ComradeArm.LONGSWORD, ComradeArm.HORN, ComradeArm.GREATSWORD);
			with.joins(helper.getLevel(), ComradeWho.CLARE, ComradeArm.BOW);
			with.joins(helper.getLevel(), ComradeWho.MAREN, ComradeArm.SHIELD);
			with.answers = true;
		}, with -> {
			helper.assertTrue(with.blown() >= 1, "not one song in two minutes");
			helper.assertTrue(with.answered() >= 1, "the hunter never had the last note");
			helper.assertTrue(with.hunters() >= 0.6, "no more than " + with.hunters() + " of it is meant for the hunter");
			helper.succeed();
		});
	}

	/** The other two arms of the two from the village, against one that is up in the air for half of it. */
	@GameTest(maxTicks = 2600)
	public void threeHorns(final GameTestHelper helper) {
		fight(helper, DragonSpar.Style.LEFT, DragonPhase.LIT, 2400, with -> {
			with.joins(helper.getLevel(), ComradeWho.APOSTLE, ComradeArm.HORN, ComradeArm.SCYTHE, ComradeArm.DAGGER);
			with.joins(helper.getLevel(), ComradeWho.CLARE, ComradeArm.HORN);
			with.joins(helper.getLevel(), ComradeWho.MAREN, ComradeArm.HORN);
		}, with -> {
			helper.assertTrue(with.blown() >= 3, "no more than " + with.blown() + " songs from three horns in two minutes");
			helper.assertTrue(with.stuns() >= 1, "three horns do not bring it down");
			helper.assertTrue(with.hunters() >= 0.6, "no more than " + with.hunters() + " of it is meant for the hunter");
			helper.succeed();
		});
	}

	/**
	 * The whole of it with so many of them, from the first blow to the last. Asked for with {@code COMRADE_WHOLE}: how hard a blow of the
	 * hunter's is, how many ticks go by between two, how many come along and how the hunter fights, as in {@code 10,15,3,LEFT}, and as
	 * many of those as are wanted with a semicolon between them.
	 */
	@GameTest(maxTicks = 40000)
	public void fromFirstToLastTogether(final GameTestHelper helper) {
		String asked = System.getenv("COMRADE_WHOLE");
		if (asked == null) {
			helper.succeed();
			return;
		}
		String[] each = asked.split(";");
		int[] left = {each.length};
		for (String one : each) {
			whole(helper, one, () -> {
				if (--left[0] == 0) {
					helper.succeed();
				}
			});
		}
	}

	private static void whole(final GameTestHelper helper, final String asked, final Runnable over) {
		String[] says = asked.split(",");
		int many = Integer.parseInt(says[2]);
		ServerLevel level = helper.getLevel();
		BlockPos middle = ground(level);
		WhiteDragon dragon = DragonEntities.WHITE_DRAGON.create(level, EntitySpawnReason.COMMAND);
		dragon.snapTo(middle.getX() + 0.5, middle.getY(), middle.getZ() + 0.5, 0.0F, 0.0F);
		dragon.getAttribute(Attributes.MAX_HEALTH).setBaseValue(dragon.getMaxHealth() * ComradeParty.tougher(many));
		dragon.setHealth(dragon.getMaxHealth());
		level.addFreshEntity(dragon);
		ServerPlayer hunter = MockHunter.in(level, GameType.SURVIVAL);
		hunter.teleportTo(level, middle.getX() + 0.5, middle.getY(), middle.getZ() + 18.5, Set.of(), 180.0F, 0.0F, true);
		DragonSpar spar = new DragonSpar(dragon, hunter, DragonSpar.Style.valueOf(says[3]));
		ComradeSpar with = new ComradeSpar(dragon, hunter);
		with.whole = true;
		int[] at = {0};
		helper.onEachTick(() -> {
			if (++at[0] < SETTLES || at[0] < 0) {
				return;
			}
			if (at[0] == SETTLES) {
				if (many > 0) {
					with.joins(level, ComradeWho.APOSTLE, ComradeArm.LONGSWORD, ComradeArm.HORN, ComradeArm.GREATSWORD);
				}
				if (many > 1) {
					with.joins(level, ComradeWho.CLARE, ComradeArm.BOW);
				}
				if (many > 2) {
					with.joins(level, ComradeWho.MAREN, ComradeArm.SHIELD);
				}
				spar.begins(3);
				spar.inEarnest(Float.parseFloat(says[0]), Integer.parseInt(says[1]));
				return;
			}
			if (dragon.isDeadOrDying()) {
				Mistinn.LOGGER.info("[together] {} over after {} s, {} of it the hunter's, {}", asked, spar.lasted() / 20, String.format(Locale.ROOT, "%.2f", with.hunters()), with.dealt());
				at[0] = Integer.MIN_VALUE;
				with.ends();
				spar.ends(level);
				over.run();
				return;
			}
			spar.goes(level);
			with.goes(level);
		});
	}

	/** All three beside somebody who stays far off, as one with a bow does, against one whose lamps are out. */
	@GameTest(maxTicks = 2600)
	public void threeInTheDark(final GameTestHelper helper) {
		fight(helper, DragonSpar.Style.FAR, DragonPhase.DARK, 2400, with -> {
			with.joins(helper.getLevel(), ComradeWho.APOSTLE, ComradeArm.SPEAR, ComradeArm.BLADE, ComradeArm.HORN);
			with.joins(helper.getLevel(), ComradeWho.CLARE, ComradeArm.BOW);
			with.joins(helper.getLevel(), ComradeWho.MAREN, ComradeArm.SHIELD);
		}, with -> {
			helper.assertTrue(with.hunters() >= 0.6, "no more than " + with.hunters() + " of it is meant for the hunter");
			helper.succeed();
		});
	}

	/** And at the very last, beside one who strikes at whatever is near. */
	@GameTest(maxTicks = 2600)
	public void threeAtTheLast(final GameTestHelper helper) {
		fight(helper, DragonSpar.Style.GREEDY, DragonPhase.LAST, 2400, with -> {
			with.joins(helper.getLevel(), ComradeWho.APOSTLE, ComradeArm.GREATSWORD, ComradeArm.LONGSWORD, ComradeArm.HORN);
			with.joins(helper.getLevel(), ComradeWho.CLARE, ComradeArm.HORN);
			with.joins(helper.getLevel(), ComradeWho.MAREN, ComradeArm.SHIELD);
		}, with -> {
			helper.assertTrue(with.hunters() >= 0.6, "no more than " + with.hunters() + " of it is meant for the hunter");
			helper.succeed();
		});
	}

	/** Somebody with no breath left who stands where it falls is hauled out from under it, now and then. */
	@GameTest(maxTicks = 2600)
	public void theLine(final GameTestHelper helper) {
		fight(helper, DragonSpar.Style.GUARD, DragonPhase.WHITE, 2400, with -> {
			with.joins(helper.getLevel(), ComradeWho.APOSTLE, ComradeArm.LONGSWORD);
			with.breathless = true;
		}, with -> {
			helper.assertTrue(with.hauls() >= 1, "nobody ever hauled them out");
			helper.assertTrue(with.hauls() <= 3, "they were hauled out " + with.hauls() + " times in two minutes");
			helper.succeed();
		});
	}

	/** No more may be brought than each of them can carry, nothing they do not know, and nothing twice. */
	@GameTest
	public void whatEachMayBring(final GameTestHelper helper) {
		helper.assertTrue(ComradeWho.APOSTLE.may(List.of(ComradeArm.LONGSWORD, ComradeArm.HORN, ComradeArm.GREATSWORD)), "3412 may bring three");
		helper.assertTrue(ComradeWho.APOSTLE.may(List.of(ComradeArm.SCYTHE)), "3412 may bring one");
		helper.assertTrue(!ComradeWho.APOSTLE.may(List.of(ComradeArm.LONGSWORD, ComradeArm.HORN, ComradeArm.GREATSWORD, ComradeArm.SPEAR)), "3412 may bring four");
		helper.assertTrue(!ComradeWho.APOSTLE.may(List.of(ComradeArm.BOW)), "3412 may bring a hunting bow");
		helper.assertTrue(!ComradeWho.APOSTLE.may(List.of(ComradeArm.HORN, ComradeArm.HORN)), "3412 may bring the same twice");
		helper.assertTrue(ComradeWho.CLARE.may(List.of(ComradeArm.BOW)) && ComradeWho.CLARE.may(List.of(ComradeArm.HORN)), "one of the two");
		helper.assertTrue(!ComradeWho.CLARE.may(List.of(ComradeArm.BOW, ComradeArm.HORN)) && !ComradeWho.CLARE.may(List.of(ComradeArm.SHIELD)), "both of the two, or the other's");
		helper.assertTrue(ComradeWho.MAREN.may(List.of(ComradeArm.SHIELD)) && ComradeWho.MAREN.may(List.of(ComradeArm.HORN)), "one of the two");
		helper.assertTrue(!ComradeWho.MAREN.may(List.of(ComradeArm.HORN, ComradeArm.SHIELD)) && !ComradeWho.MAREN.may(List.of(ComradeArm.BOW)), "both of the two, or the other's");
		for (ComradeWho who : ComradeWho.values()) {
			helper.assertTrue(!who.may(List.of()), who + " may come with nothing");
		}
		helper.succeed();
	}

	/** Every take is there for whoever does it, lasts as long as the move says, and strikes when the move says. */
	@GameTest
	public void theTakesAgreeWithTheMoves(final GameTestHelper helper) {
		List<String> wrong = ComradeSpar.takes();
		helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
		helper.succeed();
	}

	/** Nothing any of them thinks with knows how to throw dice. */
	@GameTest
	public void noDiceAreThrown(final GameTestHelper helper) {
		for (String each : ComradeSpar.THINKS) {
			helper.assertTrue(!DragonSpar.throwsDice(each), each + " throws dice");
		}
		helper.succeed();
	}
}
