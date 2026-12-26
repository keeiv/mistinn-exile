package life.shizune.mistinn.test;

import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;
import life.shizune.mistinn.client.duel.DuelClient;
import life.shizune.mistinn.duel.Duel;
import life.shizune.mistinn.duel.DuelGround;
import life.shizune.mistinn.duel.DuelLevel;
import life.shizune.mistinn.duel.DuelService;
import life.shizune.mistinn.hardship.Hardship;
import life.shizune.mistinn.path.ApostleMemory;
import life.shizune.mistinn.salt.SaltService;
import life.shizune.mistinn.trial.Boons;
import life.shizune.mistinn.trial.Tally;
import life.shizune.mistinn.trial.Trial;
import life.shizune.mistinn.trial.TrialBook;
import life.shizune.mistinn.trial.Trials;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;

/**
 * The hardest challenges met head on, played through: what a fight won there counts for, that nothing is paid in that
 * world, and that the hunter's own worlds bring the achievement and the skill to every one of them, and the salt to the
 * first that is hard enough.
 */
public final class MistinnTrialsPlayTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		TestFilter.freshBook();
		try {
			this.headOn(context);
			this.home(context, Hardship.EASY, false);
			this.home(context, Hardship.HUNTER, false);
			this.home(context, Hardship.NORMAL, true);
			this.home(context, Hardship.RUST_ANCHOR, false);
		} finally {
			Hardship.choose(null);
			TestFilter.freshBook();
		}
	}

	private void headOn(final ClientGameTestContext context) {
		context.waitTicks(100);
		context.runOnClient(DuelClient::createWorld);
		context.waitFor(mc -> mc.player != null && mc.level != null, 2400);
		this.phase(context, DuelService.SELECT);
		int salt = onServer(context, server -> SaltService.get(player(server)));

		// won without a scratch, but not at the hardest: nothing
		this.fight(context, Duel.SUNKEN_BELL, DuelLevel.NIGHTMARE);
		this.win(context);
		check(this.met(context).isEmpty() && this.tally(context, Trial.EVERY_NAME) == 0, "a nightmare is not a veteran: " + this.met(context));

		this.fight(context, Duel.SNUFFER, DuelLevel.VETERAN);
		this.win(context);
		check(this.met(context).containsAll(List.of(Trial.CLEAN_TEN, Trial.ONLY_WALK)) && !this.met(context).contains(Trial.NOT_A_MARK), "clean, and on foot: " + this.met(context));
		check(this.tally(context, Trial.EVERY_NAME) == 1 && this.tally(context, Trial.ALL_NIGHT) == 1 && this.tally(context, Trial.THREE_CLEAN) == 1, "one name, one lamp, one of three");

		onServer(context, server -> player(server).setAttached(ApostleMemory.OPEN, true));
		this.fight(context, Duel.RUST_APOSTLE, DuelLevel.VETERAN);
		this.win(context);
		check(this.met(context).containsAll(List.of(Trial.NOT_A_MARK, Trial.EMPTY_POUCH)) && !this.met(context).contains(Trial.TWELVE_WORDS), "3412, unhurt and untreated: " + this.met(context));
		check(this.tally(context, Trial.EVERY_NAME) == 2 && this.tally(context, Trial.THREE_CLEAN) == 2, "two names, two of three");

		// hurt and treated: the name counts, and nothing else
		this.fight(context, Duel.RUST_WHEEL, DuelLevel.VETERAN);
		onServer(context, server -> {
			ServerPlayer hunter = player(server);
			Mob foe = foe(server, hunter);
			return hunter.hurtServer(hunter.level(), foe.damageSources().mobAttack(foe), 2.0F);
		});
		this.win(context);
		check(this.tally(context, Trial.EVERY_NAME) == 3 && this.tally(context, Trial.ALL_NIGHT) == 2 && this.tally(context, Trial.THREE_CLEAN) == 0,
			"a scratch loses the row, not the name: " + this.tally(context, Trial.THREE_CLEAN));

		// given up: the night begins again, and what is written stays
		this.fight(context, Duel.SUNKEN_BELL, DuelLevel.VETERAN);
		onServer(context, server -> {
			DuelService.pass(player(server), DuelService.FIGHT);
			return null;
		});
		this.phase(context, DuelService.SELECT);
		check(this.tally(context, Trial.ALL_NIGHT) == 0 && this.tally(context, Trial.EVERY_NAME) == 3, "one left is one lost");

		String kept = onServer(context, server -> {
			ServerPlayer hunter = player(server);
			UUID id = hunter.getUUID();
			boolean none = List.of(Trial.values()).stream().noneMatch(trial -> Boons.has(hunter, trial.boon));
			return SaltService.get(hunter) == salt && none && TrialBook.names(id) == 3 && TrialBook.met(id).size() == 4 ? ""
				: SaltService.get(hunter) + " of " + salt + ", " + none + ", " + TrialBook.names(id) + ", " + TrialBook.met(id);
		});
		check(kept.isEmpty(), "no salt and no skill here, only the book: " + kept);
		close(context);
	}

	/** One of the hunter's own worlds: everything in the book is there, its salt only if it is paid here. */
	private void home(final ClientGameTestContext context, final Hardship hardship, final boolean pays) {
		Hardship.choose(hardship);
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			context.waitTicks(30);
			context.takeScreenshot(TestScreenshotOptions.of("home-" + hardship.id).disableCounterPrefix().withDestinationDir(Path.of("trials-play")));
			String wrong = world.getServer().computeOnServer(server -> {
				ServerPlayer hunter = player(server);
				List<Trial> met = TrialBook.met(hunter.getUUID());
				int owed = met.stream().mapToInt(trial -> trial.reward).sum();
				int before = SaltService.get(hunter);
				// come in again: nothing twice
				Trials.joined(hunter);
				int salt = SaltService.get(hunter);
				boolean all = met.size() == 4 && met.stream().allMatch(trial -> Trials.has(hunter, trial) && Boons.has(hunter, trial.boon)) && Trials.met(hunter) == 4;
				// having so much salt at all is an achievement of its own, and pays a little
				boolean paid = pays ? salt >= owed && salt < owed + 4000 : salt < 4000;
				return Hardship.of(hunter) == hardship && all && paid && salt == before && Tally.of(hunter, Trial.EVERY_NAME) == 3 && Tally.of(hunter, Trial.MELLOW_WISH) == 4 ? ""
					: met + ", " + Trials.met(hunter) + " met, " + before + " then " + salt + " salt of " + owed + ", " + Tally.of(hunter, Trial.EVERY_NAME) + " names";
			});
			check(wrong.isEmpty(), hardship.id + (pays ? " has all of it: " : " has all but the salt: ") + wrong);
		}
	}

	// ── A fight ───────────────────────────────────────────────────

	private void fight(final ClientGameTestContext context, final Duel duel, final DuelLevel level) {
		this.phase(context, DuelService.SELECT);
		onServer(context, server -> {
			DuelService.pick(player(server), duel, level);
			return null;
		});
		this.phase(context, DuelService.INTRO);
		context.waitTicks(5);
		onServer(context, server -> {
			DuelService.pass(player(server), DuelService.INTRO);
			return null;
		});
		this.phase(context, DuelService.FIGHT);
		context.waitTicks(3);
	}

	/** Struck down at once, before it has had its first move. */
	private void win(final ClientGameTestContext context) {
		for (int i = 0; i < 300 && context.computeOnClient(mc -> mc.player.getAttachedOrElse(DuelService.STATE, DuelService.State.WAITING).phase()) == DuelService.FIGHT; i++) {
			onServer(context, server -> {
				Mob foe = foe(server, player(server));
				if (foe != null && foe.isAlive()) {
					foe.damageCooldownTime = 0;
					foe.hurtServer((ServerLevel) foe.level(), foe.damageSources().playerAttack(player(server)), 10000.0F);
				}
				return null;
			});
			context.waitTick();
		}
		check(onServer(context, server -> DuelService.state(player(server)).outcome()) == DuelService.WON, "the fight is won");
	}

	private void phase(final ClientGameTestContext context, final int phase) {
		context.waitFor(mc -> mc.player != null && mc.player.hasAttached(DuelService.STATE)
			&& mc.player.getAttachedOrElse(DuelService.STATE, DuelService.State.WAITING).phase() == phase, 1200);
	}

	private List<Trial> met(final ClientGameTestContext context) {
		return onServer(context, server -> List.of(Trial.values()).stream().filter(trial -> Trials.has(player(server), trial)).toList());
	}

	private int tally(final ClientGameTestContext context, final Trial trial) {
		return onServer(context, server -> Tally.of(player(server), trial));
	}

	// ── Helpers ───────────────────────────────────────────────────

	private static Mob foe(final MinecraftServer server, final ServerPlayer hunter) {
		return server.getLevel(DuelGround.KEY).getEntity(DuelService.state(hunter).foe()) instanceof Mob mob ? mob : null;
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static <R> R onServer(final ClientGameTestContext context, final Function<MinecraftServer, R> task) {
		return MistinnDuelTest.onServer(context, task);
	}

	private static void close(final ClientGameTestContext context) {
		IntegratedServer server = context.computeOnClient(mc -> mc.getSingleplayerServer());
		context.runOnClient(mc -> {
			mc.level.disconnect(ClientLevel.DEFAULT_QUIT_MESSAGE);
			mc.disconnectWithSavingScreen();
		});
		context.waitFor(mc -> mc.level == null && !server.getRunningThread().isAlive(), 2400);
		context.setScreen(TitleScreen::new);
	}

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError("failed: " + what);
		}
		System.out.println("[mistinn trials play] ok: " + what);
	}
}
