package life.shizune.mistinn.test;

import com.mojang.serialization.JsonOps;
import java.util.List;
import java.util.Map;
import life.shizune.mistinn.hunt.BeastElement;
import life.shizune.mistinn.hunt.GreatBeast;
import life.shizune.mistinn.hunt.HuntLog;
import life.shizune.mistinn.hunt.HuntTitle;
import life.shizune.mistinn.registry.HuntEntities;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** The hunt log keeps a hunter's best against each great beast: its sizes, the quickest hunt, and the ones without a scratch. */
public final class MistinnHuntLogTest {
	/** A beast brought down goes into the log of whoever fought it, and of nobody else; blood drawn by it is remembered. */
	@GameTest(maxTicks = 60)
	public void aHuntGoesIntoTheLog(final GameTestHelper helper) {
		ServerPlayer clean = hunter(helper, GameType.SURVIVAL);
		ServerPlayer bled = hunter(helper, GameType.SURVIVAL);
		ServerPlayer singed = hunter(helper, GameType.SURVIVAL);
		ServerPlayer idle = hunter(helper, GameType.SURVIVAL);
		GreatBeast beast = beast(helper);
		String kind = beast.kind();
		beast.hurtServer(helper.getLevel(), clean.damageSources().playerAttack(clean), beast.getMaxHealth() * 0.3F);
		beast.hurtServer(helper.getLevel(), bled.damageSources().playerAttack(bled), beast.getMaxHealth() * 0.3F);
		bled.hurtServer(helper.getLevel(), beast.damageSources().mobAttack(beast), 2.0F);
		beast.hurtServer(helper.getLevel(), singed.damageSources().playerAttack(singed), beast.getMaxHealth() * 0.2F);
		BeastElement.FIRE.afflict(helper.getLevel(), singed, beast, 1.0F);
		helper.runAfterDelay(20, () -> {
			beast.hurtServer(helper.getLevel(), clean.damageSources().playerAttack(clean), 50000.0F);
			helper.assertTrue(beast.isDeadOrDying(), "it falls");
			HuntLog.Line line = HuntLog.get(clean).line(kind);
			helper.assertTrue(line.largest() == beast.size() && line.smallest() == beast.size(), "its size is both the largest and the smallest: " + line);
			helper.assertTrue(line.quickest() >= 20 && line.quickest() < 60, "timed from the first blow: " + line.quickest());
			helper.assertTrue(line.unhurt() == 1, "not a scratch from it");
			HuntLog.Line other = HuntLog.get(bled).line(kind);
			helper.assertTrue(other.quickest() > 0 && other.unhurt() == 0, "it drew blood from the other: " + other);
			helper.assertTrue(line.alone() == 0, "several hands were in it: nobody's hunt alone");
			HuntLog.Line burnt = HuntLog.get(singed).line(kind);
			helper.assertTrue(burnt.quickest() > 0 && burnt.unhurt() == 0, "its fire caught the third, though no blow did: " + burnt);
			helper.assertTrue(HuntLog.get(idle).lines().isEmpty(), "who only watched has nothing in theirs");
			helper.succeed();
		});
	}

	/** A line only ever gets better, a crown is read off the sizes in it, and it comes back from the save as it went in. */
	@GameTest(maxTicks = 20)
	public void aLineOnlyGetsBetter(final GameTestHelper helper) {
		HuntLog.Line line = HuntLog.Line.EMPTY.with(1.0F, 4000, true, true);
		helper.assertTrue(!line.crownedLarge() && !line.crownedSmall(), "an ordinary one wears no crown");
		line = line.with(GreatBeast.GOLD_LARGE, 6000, true, false).with(GreatBeast.GOLD_SMALL, 3000, false, true);
		helper.assertTrue(line.equals(new HuntLog.Line(GreatBeast.GOLD_LARGE, GreatBeast.GOLD_SMALL, 3000, 4000, 1, 0, 0)), "the best of each is kept: " + line);
		HuntLog.Log log = new HuntLog.Log(Map.of("cinderback", line));
		helper.assertTrue(log.crowns() == 2, "a crown for either end");
		HuntLog.Log back = HuntLog.Log.CODEC.parse(JsonOps.INSTANCE, HuntLog.Log.CODEC.encodeStart(JsonOps.INSTANCE, log).getOrThrow()).getOrThrow();
		helper.assertTrue(back.equals(log), "saved and read back the same");
		helper.assertTrue(HuntLog.time(3000).equals("2:30"), "read as a clock: " + HuntLog.time(3000));
		helper.succeed();
	}

	/** A title is worn only once the log earns it, stands before the hunter's name, and comes off again. */
	@GameTest(maxTicks = 20)
	public void aTitleIsEarnedBeforeItIsWorn(final GameTestHelper helper) {
		ServerPlayer hunter = hunter(helper, GameType.SURVIVAL);
		String plain = hunter.getDisplayName().getString();
		HuntTitle.wear(hunter, HuntTitle.CROWNTAKER.id());
		helper.assertTrue(HuntTitle.worn(hunter) == null, "nothing hunted, nothing worn");
		hunter.setAttached(HuntLog.LOG, new HuntLog.Log(Map.of("cinderback", new HuntLog.Line(GreatBeast.GOLD_LARGE, 1.0F, 3000, 3000, 1, 0, 0))));
		helper.assertTrue(HuntTitle.of(HuntLog.get(hunter)).equals(List.of(HuntTitle.CROWNTAKER, HuntTitle.UNSCATHED, HuntTitle.SWIFT)),
			"one crown, one hunt untouched, one swift: " + HuntTitle.of(HuntLog.get(hunter)));
		HuntTitle.wear(hunter, HuntTitle.CROWNTAKER.id());
		helper.assertTrue(HuntTitle.worn(hunter) == HuntTitle.CROWNTAKER, "earned, it is worn");
		helper.assertTrue(!hunter.getDisplayName().getString().equals(plain) && hunter.getDisplayName().getString().contains(plain), "and stands beside the name");
		HuntTitle.wear(hunter, HuntTitle.TENFOLD.id());
		helper.assertTrue(HuntTitle.worn(hunter) == HuntTitle.CROWNTAKER, "one not earned does not take its place");
		HuntTitle.wear(hunter, "");
		helper.assertTrue(hunter.getDisplayName().getString().equals(plain), "taken off, the name stands alone");
		helper.succeed();
	}

	private static GreatBeast beast(final GameTestHelper helper) {
		GreatBeast beast = helper.spawn(HuntEntities.CINDERBACK, new BlockPos(3, 2, 3));
		beast.setNoAi(true);
		return beast;
	}

	private static ServerPlayer hunter(final GameTestHelper helper, final GameType mode) {
		ServerPlayer player = MockHunter.in(helper, mode);
		player.snapTo(helper.absoluteVec(new Vec3(1.5, 2.0, 1.5)));
		player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
		return player;
	}
}
