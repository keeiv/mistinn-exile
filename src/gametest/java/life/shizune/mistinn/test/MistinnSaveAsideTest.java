package life.shizune.mistinn.test;

import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;
import life.shizune.mistinn.fix.SaveAside;
import life.shizune.mistinn.fix.VanillaFixes;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.NameAndId;
import net.minecraft.stats.Stats;
import net.minecraft.world.level.storage.LevelResource;

/**
 * The autosave's small files are written behind the server's back ({@link SaveAside}), and lose nothing by it: they hold
 * what the hunter was in that tick, a later save is never written over by an earlier one, and a file is not read while a
 * newer one is on its way to it. The writing is held back in each test, so that the order does not hang on a fast disk.
 */
public final class MistinnSaveAsideTest {
	/** The autosave is over before its files are written, and then they hold that tick's hunter. */
	@GameTest(maxTicks = 40)
	public void theAutosaveDoesNotWaitForTheDisk(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper);
		MinecraftServer server = helper.getLevel().getServer();
		count(hunter, 3);
		server.getPlayerList().saveAll();
		Kept files = Kept.of(server, hunter);
		long time = files.time();
		CountDownLatch disk = hold();
		count(hunter, 7);
		autosave(server);
		helper.assertTrue(files.xp() == 3 && files.jumps() == 3, "nothing is written while the disk is busy: " + files.xp() + ", " + files.jumps());
		// what happens after the autosave is not in it
		count(hunter, 9);
		disk.countDown();
		SaveAside.settle();
		helper.assertTrue(files.xp() == 7 && files.jumps() == 7, "the files hold the hunter of that tick: " + files.xp() + ", " + files.jumps());
		helper.assertTrue(files.time() >= time && files.time() == server.overworld().getGameTime(), "level.dat is that tick's too: " + files.time());
		helper.assertTrue(files.half() == 0, "nothing half-written is left beside them: " + files.half());
		server.getPlayerList().remove(hunter);
		helper.succeed();
	}

	/** A save asked for after the autosave (a hunter leaving, say) is the one that stays. */
	@GameTest(maxTicks = 40)
	public void theLaterSaveStays(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper);
		MinecraftServer server = helper.getLevel().getServer();
		CountDownLatch disk = hold();
		count(hunter, 4);
		autosave(server);
		count(hunter, 12);
		soon(disk);
		server.getPlayerList().remove(hunter);
		SaveAside.settle();
		Kept files = Kept.of(server, hunter);
		helper.assertTrue(files.xp() == 12 && files.jumps() == 12, "the hunter who left is as they left: " + files.xp() + ", " + files.jumps());
		helper.succeed();
	}

	/** Nobody reads a hunter's file while a newer one is on its way to it. */
	@GameTest(maxTicks = 40)
	public void readingWaitsForTheWriting(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper);
		MinecraftServer server = helper.getLevel().getServer();
		count(hunter, 2);
		server.getPlayerList().saveAll();
		CountDownLatch disk = hold();
		count(hunter, 21);
		autosave(server);
		soon(disk);
		int read = server.getPlayerList().loadPlayerData(new NameAndId(hunter.getGameProfile())).map(tag -> tag.getIntOr("XpLevel", -1)).orElse(-1);
		helper.assertTrue(read == 21, "the file read is the autosave's: " + read);
		server.getPlayerList().remove(hunter);
		helper.succeed();
	}

	/** With the switch off the server writes them itself, as vanilla does. */
	@GameTest(maxTicks = 40)
	public void theSwitchKeepsVanillasWay(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper);
		MinecraftServer server = helper.getLevel().getServer();
		VanillaFixes.set(VanillaFixes.SAVE_ASIDE, false);
		try {
			count(hunter, 5);
			autosave(server);
			Kept files = Kept.of(server, hunter);
			helper.assertTrue(files.xp() == 5 && files.jumps() == 5, "written by the time the autosave is over: " + files.xp() + ", " + files.jumps());
		} finally {
			VanillaFixes.set(VanillaFixes.SAVE_ASIDE, true);
		}
		server.getPlayerList().remove(hunter);
		helper.succeed();
	}

	private static void count(final ServerPlayer hunter, final int much) {
		hunter.setExperienceLevels(much);
		hunter.getStats().setValue(hunter, Stats.CUSTOM.get(Stats.JUMP), much);
	}

	/** Keeps the disk busy until the latch is let go. */
	private static CountDownLatch hold() {
		SaveAside.settle();
		CountDownLatch latch = new CountDownLatch(1);
		SaveAside.later(() -> {
			try {
				latch.await(10, TimeUnit.SECONDS);
			} catch (InterruptedException e) {
				Thread.currentThread().interrupt();
			}
		});
		return latch;
	}

	/** Lets go of the disk from elsewhere, once the server is waiting for it. */
	private static void soon(final CountDownLatch disk) {
		Thread.ofVirtual().start(() -> {
			try {
				Thread.sleep(100L);
			} catch (InterruptedException e) {
				Thread.currentThread().interrupt();
			}
			disk.countDown();
		});
	}

	private static void autosave(final MinecraftServer server) {
		try {
			Method save = MinecraftServer.class.getDeclaredMethod("autoSave");
			save.setAccessible(true);
			save.invoke(server);
		} catch (ReflectiveOperationException e) {
			throw new AssertionError("the game makes an autosave", e);
		}
	}

	/** What the disk holds of one hunter, read past the game. */
	private record Kept(Path data, Path stats, Path level) {
		static Kept of(final MinecraftServer server, final ServerPlayer hunter) {
			return new Kept(server.getWorldPath(LevelResource.PLAYER_DATA_DIR).resolve(hunter.getStringUUID() + ".dat"),
				server.getWorldPath(LevelResource.PLAYER_STATS_DIR).resolve(hunter.getStringUUID() + ".json"),
				server.getWorldPath(LevelResource.ROOT).resolve("level.dat"));
		}

		int xp() {
			return read(this.data).getIntOr("XpLevel", -1);
		}

		int jumps() {
			try {
				return JsonParser.parseString(Files.readString(this.stats)).getAsJsonObject().getAsJsonObject("stats").getAsJsonObject("minecraft:custom")
					.get("minecraft:jump").getAsInt();
			} catch (IOException e) {
				throw new UncheckedIOException(e);
			}
		}

		/** The world's time as level.dat has it. */
		long time() {
			return read(this.level).getCompoundOrEmpty("Data").getLongOr("Time", -1L);
		}

		/** How many files of this hunter's are neither whole nor the one kept from before. */
		long half() {
			try (Stream<Path> data = Files.list(this.data.getParent()); Stream<Path> stats = Files.list(this.stats.getParent())) {
				String who = this.data.getFileName().toString().replace(".dat", "");
				return Stream.concat(data, stats).map(file -> file.getFileName().toString())
					.filter(name -> name.startsWith(who) && !name.equals(who + ".dat") && !name.equals(who + ".dat_old") && !name.equals(who + ".json")).count();
			} catch (IOException e) {
				throw new UncheckedIOException(e);
			}
		}

		private static CompoundTag read(final Path file) {
			try {
				return NbtIo.readCompressed(file, NbtAccounter.unlimitedHeap());
			} catch (IOException e) {
				throw new UncheckedIOException(e);
			}
		}
	}
}
