package life.shizune.mistinn.test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import life.shizune.mistinn.fix.VanillaFixes;
import life.shizune.mistinn.fix.WholeFile;
import life.shizune.mistinn.test.mixin.SavedDataStorageInvoker;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.level.storage.SavedDataStorage;
import net.minecraft.world.scores.ScoreboardSaveData;

/**
 * A save cut off partway leaves the last good file alone (MC-312008). The scoreboard is saved once, then saved again
 * with the write cut off as soon as the file is open, as a crash or a killed server cuts it. Vanilla had already
 * emptied the file by then, so the world came back with no scoreboard; with the mend the earlier file is still there,
 * byte for byte, and no half-written file is left beside it.
 */
public final class MistinnAtomicSaveTest {
	/** The cut save leaves the earlier file as it was. */
	@GameTest(maxTicks = 20)
	public void aCutSaveLeavesTheLastGoodFile(final GameTestHelper helper) {
		SavedDataStorage storage = helper.getLevel().getServer().getDataStorage();
		Path file = file(storage);
		byte[] good = saveWhole(storage, file);
		byte[] after = saveCut(storage, file);
		helper.assertTrue(Arrays.equals(good, after), "the cut save leaves the earlier " + good.length + " bytes (" + after.length + " now)");
		helper.assertFalse(Files.exists(sibling(file)), "no half-written file is left beside it");
		helper.succeed();
	}

	/** With the switch off, vanilla's emptied file comes back. */
	@GameTest(maxTicks = 20)
	public void theSwitchKeepsVanillasWay(final GameTestHelper helper) {
		SavedDataStorage storage = helper.getLevel().getServer().getDataStorage();
		Path file = file(storage);
		saveWhole(storage, file);
		VanillaFixes.set(VanillaFixes.ATOMIC_SAVE, false);
		byte[] after;
		try {
			after = saveCut(storage, file);
		} finally {
			VanillaFixes.set(VanillaFixes.ATOMIC_SAVE, true);
		}
		helper.assertTrue(after.length == 0, "with the mend off, the cut save empties the file (" + after.length + " bytes)");
		saveWhole(storage, file);
		helper.succeed();
	}

	/** What a hunter has earned and counted up is kept the same way: a save cut off leaves the last good files. */
	@GameTest(maxTicks = 20)
	public void aCutSaveLeavesWhatWasEarned(final GameTestHelper helper) {
		earned(helper, true);
		helper.succeed();
	}

	/** With the switch off, vanilla's emptied files come back: this is what was lost. */
	@GameTest(maxTicks = 20)
	public void theSwitchKeepsVanillasWayWithWhatWasEarned(final GameTestHelper helper) {
		VanillaFixes.set(VanillaFixes.ATOMIC_SAVE, false);
		try {
			earned(helper, false);
		} finally {
			VanillaFixes.set(VanillaFixes.ATOMIC_SAVE, true);
		}
		helper.succeed();
	}

	/** The mod's own files: one whose filling fails partway is thrown away, and the earlier one stays. */
	@GameTest(maxTicks = 20)
	public void aFileThatFailsPartwayIsThrownAway(final GameTestHelper helper) {
		Path file = helper.getLevel().getServer().getWorldPath(LevelResource.ROOT).resolve("mistinn-whole").resolve("kept.txt");
		try {
			WholeFile.write(file, out -> out.write("what was there"));
			WholeFile.write(file, out -> {
				out.write("half of ");
				throw new IOException("cut off by the test");
			});
			throw new AssertionError("the cut write says so");
		} catch (IOException cut) {
			helper.assertTrue("cut off by the test".equals(cut.getMessage()), "only the cut fails: " + cut);
		}
		helper.assertTrue("what was there".equals(new String(read(file), java.nio.charset.StandardCharsets.UTF_8)), "the earlier file is as it was");
		helper.assertFalse(Files.exists(sibling(file)), "no half-written file is left beside it");
		helper.succeed();
	}

	private static void earned(final GameTestHelper helper, final boolean kept) {
		ServerPlayer hunter = MockHunter.in(helper);
		MinecraftServer server = helper.getLevel().getServer();
		String id = hunter.getStringUUID() + ".json";
		Path advancements = server.getWorldPath(LevelResource.PLAYER_ADVANCEMENTS_DIR).resolve(id);
		Path stats = server.getWorldPath(LevelResource.PLAYER_STATS_DIR).resolve(id);
		hunter.awardStat(Stats.JUMP, 7);
		server.getPlayerList().saveAll();
		byte[] hadEarned = read(advancements);
		byte[] hadCounted = read(stats);
		helper.assertTrue(hadEarned.length > 0 && hadCounted.length > 0, "a whole save writes both files");
		CutWrite.arm(id);
		try {
			server.getPlayerList().saveAll();
		} finally {
			CutWrite.disarm();
		}
		helper.assertTrue(Arrays.equals(hadEarned, read(advancements)) == kept, "the advancements after a cut save: " + read(advancements).length + " bytes of " + hadEarned.length);
		helper.assertTrue(Arrays.equals(hadCounted, read(stats)) == kept, "the statistics after a cut save: " + read(stats).length + " bytes of " + hadCounted.length);
		helper.assertFalse(Files.exists(sibling(advancements)) || Files.exists(sibling(stats)), "no half-written file is left beside them");
		server.getPlayerList().saveAll();
		helper.assertTrue(read(advancements).length == hadEarned.length, "the next whole save writes the advancements again");
		server.getPlayerList().remove(hunter);
	}

	private static Path file(final SavedDataStorage storage) {
		return ((SavedDataStorageInvoker) storage).mistinn$dataFile(ScoreboardSaveData.TYPE.id());
	}

	private static Path sibling(final Path file) {
		return file.resolveSibling(file.getFileName() + ".tmp");
	}

	/** Saves the scoreboard in full and reads back what was written. */
	private static byte[] saveWhole(final SavedDataStorage storage, final Path file) {
		storage.computeIfAbsent(ScoreboardSaveData.TYPE).setDirty();
		storage.saveAndJoin();
		byte[] written = read(file);
		if (written.length == 0) {
			throw new AssertionError("a whole save writes the scoreboard");
		}
		return written;
	}

	/** Saves the scoreboard with the write cut off once the file is open, and reads back what is left. */
	private static byte[] saveCut(final SavedDataStorage storage, final Path file) {
		storage.computeIfAbsent(ScoreboardSaveData.TYPE).setDirty();
		CutWrite.arm(file.getFileName().toString());
		try {
			storage.saveAndJoin();
		} finally {
			CutWrite.disarm();
		}
		return read(file);
	}

	private static byte[] read(final Path file) {
		try {
			return Files.exists(file) ? Files.readAllBytes(file) : new byte[0];
		} catch (IOException e) {
			throw new AssertionError("the scoreboard file reads back", e);
		}
	}
}
