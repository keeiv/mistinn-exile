package life.shizune.mistinn.test;

import java.util.Map;
import java.util.Set;
import life.shizune.mistinn.boss.PlayerModel;
import life.shizune.mistinn.boss.Response;
import life.shizune.mistinn.duel.Duel;
import life.shizune.mistinn.duel.DuelLevel;
import life.shizune.mistinn.hardship.Ferocity;
import life.shizune.mistinn.keeper.Snuffer;
import life.shizune.mistinn.path.ApostleMemory;
import life.shizune.mistinn.path.ApostleVeteran;
import life.shizune.mistinn.path.RustApostle;
import life.shizune.mistinn.registry.MistinnEntities;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/**
 * 3412 remembers every fight: what they learn of a hunter is kept on the hunter and brought to the next fight, the
 * fights are counted once each, and 歷戰 opens only for the one who has been fought enough and only against 3412.
 */
public final class MistinnApostleMemoryTest {
	/** A hunter who rolls left, keeps their distance, and takes an opening late. */
	private static PlayerModel learned(final int answers) {
		PlayerModel model = new PlayerModel();
		for (int i = 0; i < answers; i++) {
			model.learn("cut", i % 5 == 0 ? Response.TRADE : Response.ROLL_LEFT);
		}
		model.learnRoll("cut", 4, 7);
		model.noteDistance(5.5);
		model.learnOpening("cut", true, 14, 2);
		return model;
	}

	/** What is kept comes back as it was. */
	@GameTest(maxTicks = 20)
	public void whatIsLearnedComesBack(final GameTestHelper helper) {
		PlayerModel model = learned(30);
		PlayerModel back = new PlayerModel();
		back.load(model.save());
		Map<Response, Double> was = model.responses("cut");
		Map<Response, Double> now = back.responses("cut");
		for (Response response : Response.values()) {
			helper.assertTrue(Math.abs(was.get(response) - now.get(response)) < 1.0E-9, "how they answer " + response + " is kept: " + was.get(response) + " / " + now.get(response));
		}
		helper.assertTrue(back.answered() == 30 && back.favourite() == Response.ROLL_LEFT, "and how much there was, and what they do most: " + back.answered() + ", " + back.favourite());
		helper.assertTrue(Math.abs(back.preferredDistance() - model.preferredDistance()) < 1.0E-9 && back.counterDelay("cut") == model.counterDelay("cut"),
			"and the distance they keep, and how late they take an opening");
		helper.assertTrue(ApostleVeteran.greeting(back).equals("apostle_veteran_open_left") && ApostleVeteran.greeting(new PlayerModel()).equals("apostle_veteran_open_none"),
			"the one who remembers opens on it: " + ApostleVeteran.greeting(back));
		PlayerModel stranger = new PlayerModel();
		stranger.load(new CompoundTag());
		helper.assertTrue(stranger.answered() == 0 && stranger.favourite() == null, "and nothing kept is a stranger");
		helper.succeed();
	}

	/** Five fights open 歷戰, against 3412 alone, whatever was seen in them; the end of one fight is not counted twice. */
	@GameTest(maxTicks = 20)
	public void enoughFightsOpenTheVeteran(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper);
		helper.assertTrue(!DuelLevel.VETERAN.earned(hunter, Duel.RUST_APOSTLE) && DuelLevel.SPAR.earned(hunter, Duel.RUST_APOSTLE),
			"3412's 歷戰 is shut to one never fought");
		helper.assertTrue(DuelLevel.VETERAN.earned(hunter, Duel.SNUFFER) && DuelLevel.VETERAN.allows(Duel.SNUFFER) && DuelLevel.VETERAN.allows(Duel.RUST_APOSTLE)
			&& !DuelLevel.TRIAL.allows(Duel.RUST_APOSTLE), "and every other great one is met at it from the first");
		ApostleMemory.remember(hunter, learned(50), false);
		ApostleMemory.remember(hunter, learned(50), true);
		helper.assertTrue(ApostleMemory.fights(hunter) == 1, "a death and the duel's close a moment later are the one fight: " + ApostleMemory.fights(hunter));
		for (int fight = 2; fight <= ApostleMemory.FIGHTS; fight++) {
			helper.assertTrue(!ApostleMemory.open(hunter), "not after " + (fight - 1) + " fights");
			// as if the last fight were long over
			CompoundTag kept = hunter.getAttached(ApostleMemory.MEMORY).copy();
			kept.putLong("at", hunter.level().getGameTime() - 1000);
			hunter.setAttached(ApostleMemory.MEMORY, kept);
			ApostleMemory.remember(hunter, learned(50), fight % 2 == 0);
		}
		helper.assertTrue(ApostleMemory.fights(hunter) == ApostleMemory.FIGHTS && ApostleMemory.open(hunter) && DuelLevel.VETERAN.earned(hunter, Duel.RUST_APOSTLE),
			"five fights open 歷戰: " + ApostleMemory.fights(hunter));
		ServerPlayer quick = MockHunter.in(helper);
		for (int fight = 0; fight < ApostleMemory.FIGHTS; fight++) {
			CompoundTag kept = quick.getAttachedOrElse(ApostleMemory.MEMORY, new CompoundTag()).copy();
			kept.putLong("at", quick.level().getGameTime() - 1000);
			quick.setAttached(ApostleMemory.MEMORY, kept);
			ApostleMemory.remember(quick, learned(3), false);
		}
		helper.assertTrue(ApostleMemory.open(quick), "five quick fights with almost nothing seen open it too, as the lock says");
		// the other great ones of the duel ground keep their own, apart from 3412's
		ApostleMemory.keepFoe(quick, Duel.SNUFFER.id, learned(20), true);
		PlayerModel snuffer = new PlayerModel();
		ApostleMemory.recallFoe(quick, Duel.SNUFFER.id, snuffer);
		PlayerModel bell = new PlayerModel();
		ApostleMemory.recallFoe(quick, Duel.SUNKEN_BELL.id, bell);
		helper.assertTrue(snuffer.answered() == 20 && bell.answered() == 0 && ApostleMemory.fights(quick, Duel.SNUFFER.id) == 1
			&& ApostleMemory.fights(quick) == ApostleMemory.FIGHTS, "the Snuffer remembers its own fight, and no one else's: " + snuffer.answered() + ", " + bell.answered());
		int[] its = ApostleMemory.record(quick, Duel.SNUFFER);
		int[] theirs = ApostleMemory.record(quick, Duel.RUST_APOSTLE);
		helper.assertTrue(its[0] == 1 && its[1] == 1 && its[2] == 20 && theirs[0] == ApostleMemory.FIGHTS && theirs[1] == 0 && theirs[2] == 3
			&& ApostleMemory.record(quick, Duel.SUNKEN_BELL)[0] == 0, "and the list is told each one's record: " + java.util.Arrays.toString(its) + " " + java.util.Arrays.toString(theirs));
		helper.succeed();
	}

	/** Fights kept before the record was told are counted once it is told, as it is when the hunter joins. */
	@GameTest(maxTicks = 20)
	public void anOldMemoryIsCounted(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper);
		CompoundTag kept = new CompoundTag();
		kept.putInt("fights", 6);
		kept.putInt("won", 2);
		CompoundTag model = new CompoundTag();
		model.putInt("answered", 44);
		kept.put("model", model);
		hunter.setAttached(ApostleMemory.MEMORY, kept);
		hunter.removeAttached(ApostleMemory.RECORD);
		helper.assertTrue(ApostleMemory.record(hunter, Duel.RUST_APOSTLE)[0] == 0, "nothing told yet");
		ApostleMemory.told(hunter);
		int[] record = ApostleMemory.record(hunter, Duel.RUST_APOSTLE);
		helper.assertTrue(record[0] == 6 && record[1] == 2 && record[2] == 44, "the old fights are on the list: " + java.util.Arrays.toString(record));
		helper.succeed();
	}

	/** A keeper of the duel ground that has fought this hunter before begins with what it learned of them there. */
	@GameTest(maxTicks = 200)
	public void aKeeperBeginsWithIt(final GameTestHelper helper) {
		// in survival: a keeper counts no one else as a hunter in its room
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		ApostleMemory.keepFoe(hunter, Duel.SNUFFER.id, learned(30), false);
		Vec3 at = helper.absoluteVec(new Vec3(1.5, 1.0, 1.5));
		hunter.teleportTo(helper.getLevel(), at.x, at.y, at.z, Set.of(), 0.0F, 0.0F, true);
		Snuffer keeper = MistinnEntities.SNUFFER.create(helper.getLevel(), EntitySpawnReason.COMMAND);
		helper.assertTrue(keeper != null, "a keeper can be made");
		keeper.snapTo(at.x, at.y, at.z + 4.0, 180.0F, 0.0F);
		keeper.brain().remembers((seen, model) -> ApostleMemory.recallFoe(seen, Duel.SNUFFER.id, model));
		helper.getLevel().addFreshEntity(keeper);
		helper.succeedWhen(() -> {
			PlayerModel model = keeper.brain().model(hunter.getUUID());
			helper.assertTrue(model != null && model.answered() >= 30 && model.favourite() == Response.ROLL_LEFT,
				"it knows the hunter rolls left, from the last fight: " + (model == null ? "not seen" : model.answered() + ", " + model.favourite()));
		});
	}

	/** A keeper met at 歷戰 turns to its second half at seven tenths of its health; one met at any other level, at half. */
	@GameTest(maxTicks = 100)
	public void aVeteranKeeperTurnsSooner(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		// a hunter both keepers see the whole time: brought down, they would settle again before the look
		hunter.getAbilities().invulnerable = true;
		// both inside the test's own plot: one stood outside it may sit in a chunk that never ticks its creatures
		Vec3 at = helper.absoluteVec(new Vec3(4.0, 1.0, 1.5));
		hunter.teleportTo(helper.getLevel(), at.x, at.y, at.z, Set.of(), 0.0F, 0.0F, true);
		Snuffer plain = MistinnEntities.SNUFFER.create(helper.getLevel(), EntitySpawnReason.COMMAND);
		Snuffer veteran = MistinnEntities.SNUFFER.create(helper.getLevel(), EntitySpawnReason.COMMAND);
		helper.assertTrue(plain != null && veteran != null, "keepers can be made");
		plain.snapTo(at.x + 2.5, at.y, at.z + 4.0, 180.0F, 0.0F);
		veteran.snapTo(at.x - 2.5, at.y, at.z + 4.0, 180.0F, 0.0F);
		veteran.veteran();
		helper.getLevel().addFreshEntity(plain);
		helper.getLevel().addFreshEntity(veteran);
		plain.setHealth(plain.getMaxHealth() * 0.65F);
		veteran.setHealth(veteran.getMaxHealth() * 0.65F);
		helper.succeedWhen(() -> helper.assertTrue(veteran.dark() && !plain.dark(),
			"at two thirds, the veteran's lamp is out and the other's still lit: " + veteran.dark() + ", " + plain.dark()
				+ " | veteran " + veteran.getHealth() + "/" + veteran.getMaxHealth() + " alive " + veteran.isAlive() + " removed " + veteran.getRemovalReason()
				+ " ticks " + veteran.tickCount + "/" + plain.tickCount + " noAi " + veteran.isNoAi() + " level " + (veteran.level() == helper.getLevel())));
	}

	/** A 3412 who meets a hunter they have fought before begins with all of it. */
	@GameTest(maxTicks = 200)
	public void theNextFightBeginsWithIt(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper);
		ApostleMemory.remember(hunter, learned(60), false);
		Vec3 at = helper.absoluteVec(new Vec3(1.5, 1.0, 1.5));
		hunter.teleportTo(helper.getLevel(), at.x, at.y, at.z, Set.of(), 0.0F, 0.0F, true);
		RustApostle apostle = MistinnEntities.RUST_APOSTLE.create(helper.getLevel(), EntitySpawnReason.COMMAND);
		helper.assertTrue(apostle != null, "one of them can be made");
		apostle.snapTo(at.x, at.y, at.z + 4.0, 180.0F, 0.0F);
		helper.getLevel().addFreshEntity(apostle);
		// as the one who remembers: the veteran's own way of fighting runs from the first tick
		apostle.spar(hunter, 1.0F, 0.5F, Ferocity.VETERAN, null, true);
		helper.succeedWhen(() -> helper.assertTrue(ApostleMemory.known(apostle, hunter) >= 60 && apostle.isAlive(),
			"they remember the sixty answers of the last fight: " + ApostleMemory.known(apostle, hunter)));
	}
}
