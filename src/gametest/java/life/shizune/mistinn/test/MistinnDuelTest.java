package life.shizune.mistinn.test;

import com.mojang.blaze3d.platform.InputConstants;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import life.shizune.mistinn.achievement.AchievementService;
import life.shizune.mistinn.body.Body;
import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.client.duel.DuelClient;
import life.shizune.mistinn.client.duel.DuelCutscene;
import life.shizune.mistinn.client.duel.DuelCutsceneScreen;
import life.shizune.mistinn.client.duel.DuelMusic;
import life.shizune.mistinn.client.duel.DuelScript;
import life.shizune.mistinn.client.duel.DuelSelectScreen;
import life.shizune.mistinn.duel.Duel;
import life.shizune.mistinn.duel.DuelGround;
import life.shizune.mistinn.duel.DuelKit;
import life.shizune.mistinn.duel.DuelLevel;
import life.shizune.mistinn.duel.DuelService;
import life.shizune.mistinn.hardship.Ferocity;
import life.shizune.mistinn.hunt.GreatBeast;
import life.shizune.mistinn.path.ApostleMemory;
import life.shizune.mistinn.client.story.StoryClient;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.salt.SaltService;
import life.shizune.mistinn.story.WorldMode;
import life.shizune.mistinn.test.mixin.SoundEngineAccessor;
import life.shizune.mistinn.test.mixin.SoundManagerAccessor;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3fc;

/**
 * 正面交鋒: a head-on world from its card to a fight won and a fight lost. The list comes up on the quay; the
 * Snuffer's opening is played through, each tick's bodies and view written down beside what its clips say (and,
 * with -Dmistinn.duelreel=true, each tick's picture beside them: build.gradle -PduelReel, to duelreel/, a folder to each fight; -PduelPick=bell,wheel for selected fights); the
 * fight is handed over on the marks. A fight won and a blow that would have killed both end back on the quay with
 * nothing kept. An opening skipped ends exactly where one played through does.
 */
@SuppressWarnings("UnstableApiUsage")
public class MistinnDuelTest implements FabricClientGameTest {
	private static final Path OUT = Path.of("duelreel");
	/** How long a great beast is left to fight before the fight is lost on purpose, in ticks. */
	private static final int SOAK = 400;

	private record Row(int tick, Vec3 hunter, float hunterYaw, Vec3 foe, float foeYaw, Vec3 eye, Vec3 forward, float fov) {
	}

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		boolean reel = Boolean.getBoolean("mistinn.duelreel");
		context.getInput().resizeWindow(1280, 720);
		// zh_tw unless -PduelLang names another: the list's pictures show whether the telling fits in that language
		String language = System.getProperty("mistinn.duellang", "zh_tw");
		context.runOnClient(mc -> {
			mc.options.languageCode = language;
			mc.getLanguageManager().setSelected(language);
			mc.reloadResourcePacks();
		});
		context.waitTicks(200);
		context.runOnClient(DuelClient::createWorld);
		context.waitFor(mc -> mc.player != null && mc.level != null, 2400);
		DuelBoard.list(context);
		int[] before = onServer(context, server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			check(WorldMode.of(server) == WorldMode.DUEL, "the fourth card makes a head-on world");
			check(player.level().dimension().equals(DuelGround.KEY), "the hunter starts on the quay's ground");
			check(DuelService.state(player).phase() == DuelService.SELECT, "on the quay a fight is yet to be picked");
			return new int[] {AchievementService.earned(player), SaltService.get(player)};
		});
		levels(context);
		DuelBeasts.everyBeast(context);
		veteranFight(context);
		for (Duel duel : picks()) {
			this.fight(context, duel, before, reel);
		}
		closeWorld(context);
	}

	/** One fight from the list to the list again: its opening played through and won, then skipped and lost. */
	private void fight(final ClientGameTestContext context, final Duel duel, final int[] before, final boolean reel) {
		Path out = OUT.resolve(duel.id);
		pick(context, duel);
		// a great beast's opening is played at 歷戰, its won fight and its record kept
		if (reel) {
			DuelBoard.arm(context);
		}
		int[] fought = context.computeOnClient(mc -> ApostleMemory.record(mc.player, duel));
		if (duel.stage != null) {
			context.runOnClient(mc -> ((DuelSelectScreen) mc.gui.screen()).level(DuelLevel.VETERAN));
		}
		// the list, with the one picked standing on its right
		context.waitTicks(50);
		shot(context, "duel-" + duel.id + "-01-list");
		context.runOnClient(mc -> check(DuelMusic.current() != null && !DuelMusic.leading(), "the list has its own tune and no lead-in"));
		// whatever the last fight left behind, the list's tune plays alone
		context.runOnClient(mc -> check(playing(mc) == 1, "one tune on the list, not " + playing(mc)));
		context.waitTicks(17);
		shot(context, "duel-" + duel.id + "-02-list-later");

		// ── the opening, played through ──
		context.getInput().pressKey(InputConstants.KEY_RETURN);
		context.waitTicks(2);
		check(context.computeOnClient(mc -> mc.gui.screen() instanceof DuelSelectScreen list && list.leaving()), "Enter on the list picks the fight");
		context.waitFor(mc -> DuelCutscene.current() != null, 600);
		check(context.computeOnClient(mc -> mc.gui.screen() instanceof DuelCutsceneScreen), "the opening has the screen");
		int length = context.computeOnClient(mc -> DuelScript.get(duel.clip).length);
		// a great beast's opening is seen at each shot's start, its name card among them
		java.util.Set<Integer> looks = new java.util.TreeSet<>();
		if (duel.stage != null) {
			for (int cut : context.computeOnClient(mc -> DuelScript.get(duel.clip).cuts)) {
				looks.add(cut + 8);
			}
		}
		check(length == duel.opening, "the opening's clips run as long as the server waits: " + length + " and " + duel.opening);
		List<Row> rows = new ArrayList<>();
		int guard = 0;
		while (context.computeOnClient(mc -> DuelCutscene.current() != null) && guard++ < length + 80) {
			Row row = context.computeOnClient(MistinnDuelTest::row);
			if (row != null && row.tick() >= 0) {
				rows.add(row);
				if (!reel && looks.remove(row.tick())) {
					shot(context, "duel-" + duel.id + "-opening-" + row.tick());
					continue;
				}
				if (reel) {
					context.takeScreenshot(TestScreenshotOptions.of(String.format("f_%04d", row.tick())).withSize(1280, 720).disableCounterPrefix().withDestinationDir(out));
					continue;
				}
			}
			// a picture taken is a tick gone by: only without one is the tick waited for
			context.waitTick();
		}
		write(rows, duel, out);
		// a picture taken can cost the tick after it
		// the hunter is stood where the clip has them first, or the server fetches them back there a tick into the opening
		for (Row row : rows) {
			if (row.tick() <= 2) {
				check(row.hunter().distanceTo(duel.hunterFrom()) < 0.3, "the opening finds the hunter where it has them first, tick " + row.tick() + ": " + row.hunter());
			}
		}
		check(rows.size() >= (reel ? length * 3 / 4 : length - 2), "the opening was seen through: " + rows.size() + " of " + length + " ticks");
		context.waitFor(mc -> mc.player.getAttachedOrElse(DuelService.STATE, DuelService.State.WAITING).phase() == DuelService.FIGHT, 100);
		context.waitTicks(3);
		handedOver(context, duel, "played through");
		// the extra post-roll outlasts BREATH: a veteran could kill the idle hunter before the win is checked
		// (its longer fight is soak()'s)
		if (reel && duel.stage == null) {
			for (int i = 0; i < 30; i++) {
				context.takeScreenshot(TestScreenshotOptions.of(String.format("f_%04d", length + 1 + i)).withSize(1280, 720).disableCounterPrefix().withDestinationDir(out));
				context.waitTick();
			}
		}
		shot(context, "duel-" + duel.id + "-03-fight");

		// ── won: the other brought down ──
		context.waitTicks(DuelService.BREATH + 2);
		onServer(context, server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			check(reel ? WeaponStyle.of(player.getMainHandItem()) != null : player.getMainHandItem().is(MistinnItems.ANCHOR_BLADE), "the fight begins blade in hand");
			Mob foe = foe(server, player);
			check(foe != null && !foe.isNoAi(), "the other is its own again once the fight is on");
			return null;
		});
		// one that rolls through a blow or turns it aside is struck until a blow lands
		for (int i = 0; i < 200 && context.computeOnClient(mc -> mc.player.getAttachedOrElse(DuelService.STATE, DuelService.State.WAITING).phase()) != DuelService.RESULT; i++) {
			onServer(context, server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				Mob foe = foe(server, player);
				if (foe != null && foe.isAlive()) {
					foe.hurtServer((ServerLevel) foe.level(), foe.damageSources().playerAttack(player), 10000.0F);
				}
				return null;
			});
			context.waitTick();
		}
		context.waitFor(mc -> mc.player.getAttachedOrElse(DuelService.STATE, DuelService.State.WAITING).phase() == DuelService.RESULT, 200);
		check(context.computeOnClient(mc -> mc.player.getAttachedOrElse(DuelService.STATE, DuelService.State.WAITING).outcome()) == DuelService.WON,
			"bringing the other down wins the fight");
		context.waitTicks(30);
		shot(context, "duel-" + duel.id + "-04-won");
		DuelBoard.list(context);
		kept(context, before, "a fight won");
		if (duel.stage != null) {
			int[] now = context.computeOnClient(mc -> ApostleMemory.record(mc.player, duel));
			check(now[0] == fought[0] + 1 && now[1] == fought[1] + 1, "a great beast's fight won is counted once on the list: " + fought[0] + "/" + fought[1]
				+ " then " + now[0] + "/" + now[1]);
			context.runOnClient(mc -> ((DuelSelectScreen) mc.gui.screen()).level(DuelLevel.SPAR));
		}

		// ── an opening skipped, then a blow that would have killed ──
		context.waitTicks(20);
		pick(context, duel);
		context.getInput().pressKey(InputConstants.KEY_RETURN);
		context.waitFor(mc -> DuelCutscene.current() != null, 200);
		context.waitTicks(45);
		context.getInput().pressKey(InputConstants.KEY_ESCAPE);
		context.waitFor(mc -> DuelCutscene.current() == null, 40);
		context.waitFor(mc -> mc.player.getAttachedOrElse(DuelService.STATE, DuelService.State.WAITING).phase() == DuelService.FIGHT, 100);
		context.waitTicks(3);
		handedOver(context, duel, "skipped");
		shot(context, "duel-" + duel.id + "-05-skipped");
		context.waitTicks(30);
		context.runOnClient(mc -> check(playing(mc) == 1, "one tune in the fight, not " + playing(mc)));
		// a great beast is left to fight a while first: brought down by it, the fight is already lost
		boolean on = duel.stage == null || soak(context, duel);
		onServer(context, server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			if (!on) {
				check(DuelService.state(player).outcome() == DuelService.LOST && player.isAlive(), "brought down by it, the fight is lost and the hunter whole");
				return null;
			}
			Body body = BodyService.get(player);
			for (BodyPart part : BodyPart.values()) {
				body = body.with(part, 0.0F);
			}
			check(body.lethal(), "every part destroyed would kill");
			BodyService.set(player, body);
			check(player.isAlive() && !BodyService.get(player).lethal(), "a blow that would kill leaves the hunter whole");
			check(DuelService.state(player).phase() == DuelService.RESULT && DuelService.state(player).outcome() == DuelService.LOST,
				"and the fight is lost");
			return null;
		});
		context.waitTicks(30);
		shot(context, "duel-" + duel.id + "-06-lost");
		if (duel.stage == null) {
			again(context, duel);
		}
		DuelBoard.list(context);
		kept(context, before, "a fight lost");
		if (duel.stage != null) {
			int[] now = context.computeOnClient(mc -> ApostleMemory.record(mc.player, duel));
			check(now[0] == fought[0] + 2 && now[1] == fought[1] + 1, "and a fight lost is counted, not won: " + now[0] + "/" + now[1]);
		}
	}

	/** Enter, while the word is still up: the same fight at once, whole, with one opponent; then it is given up. */
	private static void again(final ClientGameTestContext context, final Duel duel) {
		context.getInput().holdKeyFor(InputConstants.KEY_RETURN, 3);
		context.waitFor(mc -> mc.player.getAttachedOrElse(DuelService.STATE, DuelService.State.WAITING).phase() == DuelService.FIGHT, 40);
		context.waitTicks(3);
		handedOver(context, duel, "again");
		shot(context, "duel-" + duel.id + "-07-again");
		context.runOnClient(mc -> check(DuelCutscene.current() == null, "asked for again, a fight has no opening"));
		context.runOnClient(mc -> net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(new DuelService.PassPayload(DuelService.FIGHT)));
		context.waitFor(mc -> mc.player.getAttachedOrElse(DuelService.STATE, DuelService.State.WAITING).phase() == DuelService.SELECT, 40);
	}

	/**
	 * A great beast left to fight a hunter who stands still, up to {@link #SOAK} ticks: its mind awake, it comes at them,
	 * keeps inside its place between floor and roof, and is never long under its floor. True while the fight is still on.
	 */
	private static boolean soak(final ClientGameTestContext context, final Duel duel) {
		java.util.Set<Integer> moves = new java.util.TreeSet<>();
		int[] under = {0, 0, 0};
		boolean[] struck = {false};
		boolean on = true;
		for (int i = 0; i < SOAK && on; i++) {
			on = onServer(context, server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				if (DuelService.state(player).phase() != DuelService.FIGHT) {
					return false;
				}
				check(foe(server, player) instanceof GreatBeast, "a great beast is fought in its place");
				GreatBeast beast = (GreatBeast) foe(server, player);
				check(beast.mind().active() && beast.mind().studies(player), "its mind is awake and on the hunter");
				moves.add(beast.move());
				under[2]++;
				Vec3 centre = duel.centre();
				double across = Math.sqrt(Math.pow(beast.getX() - centre.x, 2) + Math.pow(beast.getZ() - centre.z, 2));
				check(across <= duel.stage.reach + 2.0, duel.id + " keeps inside its place: " + Math.round(across) + " out");
				check(beast.getY() > centre.y - 8.0 && beast.getY() < centre.y + 40.0, duel.id + " keeps between floor and roof: " + beast.getY());
				under[0] = beast.getY() < centre.y + 0.5 ? under[0] + 1 : 0;
				under[1] = Math.max(under[1], under[0]);
				if (player.getHealth() < player.getMaxHealth() || !BodyService.get(player).equals(Body.FULL)) {
					// mended at once, so the fight runs its whole length unless one blow brings the hunter down
					struck[0] = true;
					DuelKit.mend(player);
				}
				return true;
			});
			context.waitTick();
		}
		check(under[1] < 160, duel.id + " comes up again: under its floor for " + under[1] + " ticks");
		// a hunter who stands still far off may be charged and nothing else: one kind of blow that lands is a fight
		check(struck[0] && moves.stream().anyMatch(each -> each != 0),
			duel.id + " fights: moves " + moves + (struck[0] ? ", the hunter struck" : ", the hunter never struck"));
		System.out.println("[duel] " + duel.id + " fought " + under[2] + " ticks, moves " + moves);
		shot(context, "duel-" + duel.id + "-05b-fought");
		return on;
	}

	/**
	 * How hard: the list starts on 切磋 and goes to either side of it; the one who was trained whole is not met at
	 * 試手, on the list or by asking the world outright; and each level is the fight its numbers say.
	 */
	private static void levels(final ClientGameTestContext context) {
		pick(context, Duel.SNUFFER);
		check(level(context) == DuelLevel.SPAR, "the list starts on 切磋");
		context.getInput().pressKey(InputConstants.KEY_RIGHT);
		context.waitTicks(2);
		check(level(context) == DuelLevel.NIGHTMARE, "right is harder");
		context.waitTicks(20);
		shot(context, "duel-level-nightmare");
		context.getInput().pressKey(InputConstants.KEY_LEFT);
		context.getInput().pressKey(InputConstants.KEY_LEFT);
		context.waitTicks(2);
		check(level(context) == DuelLevel.TRIAL, "left is lighter");
		pick(context, Duel.RUST_APOSTLE);
		check(level(context) == DuelLevel.SPAR, "the one who was trained whole is met at 切磋 at the least");
		context.getInput().pressKey(InputConstants.KEY_LEFT);
		context.waitTicks(2);
		check(level(context) == DuelLevel.SPAR, "and left does not take them lower");
		context.waitTicks(20);
		shot(context, "duel-level-barred");
		pick(context, Duel.SNUFFER);
		check(level(context) == DuelLevel.TRIAL, "the level chosen is kept for the fights that allow it");
		context.runOnClient(mc -> ((DuelSelectScreen) mc.gui.screen()).level(DuelLevel.SPAR));
		onServer(context, server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			DuelService.pick(player, Duel.RUST_APOSTLE, DuelLevel.TRIAL);
			check(DuelService.state(player).phase() == DuelService.SELECT, "the world refuses the one who was trained whole at 試手");
			check(DuelService.taken(player) == 1.0F && Ferocity.of(player.level()) == Ferocity.MADE, "切磋 is the fight as it was made");
			for (DuelLevel each : DuelLevel.values()) {
				player.setAttached(DuelService.STATE, new DuelService.State(DuelService.SELECT, 0, 0L, -1, 0, each.ordinal()));
				check(DuelService.taken(player) == each.taken, each.id + " decides what a blow takes: " + DuelService.taken(player));
				check(Ferocity.of(player.level()) == each.ferocity, each.id + " decides how a keeper fights");
			}
			check(DuelLevel.TRIAL.taken < 1.0F && DuelLevel.TRIAL.health < 1.0F && DuelLevel.NIGHTMARE.taken > 1.0F && DuelLevel.NIGHTMARE.health > 1.0F,
				"試手 is lighter and 夢魘 heavier than 切磋");
			player.setAttached(DuelService.STATE, DuelService.State.WAITING);
			return null;
		});
		veteran(context);
	}

	/** 歷戰: on the list for 3412 alone, shut with a reason until 3412 remembers enough, and refused by the world while shut. */
	private static void veteran(final ClientGameTestContext context) {
		pick(context, Duel.RUST_APOSTLE);
		context.getInput().pressKey(InputConstants.KEY_RIGHT);
		context.getInput().pressKey(InputConstants.KEY_RIGHT);
		context.waitTicks(2);
		check(level(context) == DuelLevel.VETERAN, "歷戰 is past 夢魘 for 3412: " + level(context));
		context.waitTicks(20);
		shot(context, "duel-level-veteran-locked");
		onServer(context, server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			DuelService.pick(player, Duel.RUST_APOSTLE, DuelLevel.VETERAN);
			check(DuelService.state(player).phase() == DuelService.SELECT, "the world refuses 歷戰 to one 3412 does not know yet");
			check(DuelLevel.VETERAN.earned(player, Duel.SUNKEN_BELL), "though the keepers meet them at it from the first");
			player.setAttached(ApostleMemory.OPEN, true);
			return null;
		});
		context.waitTicks(10);
		shot(context, "duel-level-veteran-open");
		pick(context, Duel.SNUFFER);
		check(level(context) == DuelLevel.VETERAN, "every other great one is met at 歷戰 from the first: " + level(context));
		context.waitTicks(20);
		shot(context, "duel-level-veteran-keeper");
		context.runOnClient(mc -> ((DuelSelectScreen) mc.gui.screen()).level(DuelLevel.SPAR));
		onServer(context, server -> {
			server.getPlayerList().getPlayers().getFirst().setAttached(ApostleMemory.OPEN, false);
			return null;
		});
	}

	/**
	 * A 歷戰 fight with 3412 played through: named as the one who remembers in the opening, speaking in the veteran's
	 * voice once it begins, and kept as one fight when won.
	 */
	private static void veteranFight(final ClientGameTestContext context) {
		int fights = onServer(context, server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			player.setAttached(ApostleMemory.OPEN, true);
			return ApostleMemory.fights(player);
		});
		context.waitTicks(5);
		pick(context, Duel.RUST_APOSTLE);
		context.runOnClient(mc -> ((DuelSelectScreen) mc.gui.screen()).level(DuelLevel.VETERAN));
		check(level(context) == DuelLevel.VETERAN, "歷戰 is chosen for 3412 once it is open: " + level(context));
		context.getInput().pressKey(InputConstants.KEY_RETURN);
		context.waitFor(mc -> DuelCutscene.current() != null, 600);
		int caption = context.computeOnClient(mc -> DuelScript.get(Duel.RUST_APOSTLE.id).cards.stream().filter(card -> card.style().equals("caption"))
			.findFirst().map(DuelScript.Card::from).orElse(0));
		context.waitFor(mc -> {
			Row row = row(mc);
			return row != null && row.tick() >= caption + 14;
		}, 600);
		shot(context, "duel-veteran-caption");
		int name = context.computeOnClient(mc -> DuelScript.get(Duel.RUST_APOSTLE.id).cards.stream().filter(card -> card.style().equals("name"))
			.findFirst().map(DuelScript.Card::from).orElse(0));
		context.waitFor(mc -> {
			Row row = row(mc);
			return row != null && row.tick() >= name + 10;
		}, 600);
		shot(context, "duel-veteran-name");
		context.waitFor(mc -> mc.player.getAttachedOrElse(DuelService.STATE, DuelService.State.WAITING).phase() == DuelService.FIGHT, 200);
		// what is said from the first tick of the fight, each line once as it begins
		java.util.Set<String> said = new java.util.LinkedHashSet<>();
		for (int i = 0; i < 100; i++) {
			said.add(context.computeOnClient(mc -> {
				StoryClient.Playing playing = StoryClient.playing();
				return playing == null || playing.lines().isEmpty() ? "" : playing.lines().getFirst().key();
			}));
			context.waitTick();
		}
		said.remove("");
		check(!said.isEmpty() && said.stream().allMatch(key -> key.startsWith("story.mistinn.radio.apostle_veteran_")),
			"the one who remembers opens in the veteran's voice, and only in it: " + said);
		shot(context, "duel-veteran-fight");
		for (int i = 0; i < 200 && context.computeOnClient(mc -> mc.player.getAttachedOrElse(DuelService.STATE, DuelService.State.WAITING).phase()) != DuelService.RESULT; i++) {
			onServer(context, server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				Mob foe = foe(server, player);
				if (foe != null && foe.isAlive()) {
					foe.hurtServer((ServerLevel) foe.level(), foe.damageSources().playerAttack(player), 10000.0F);
				}
				return null;
			});
			context.waitTick();
		}
		DuelBoard.list(context);
		onServer(context, server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			check(ApostleMemory.fights(player) == fights + 1, "a 歷戰 fight won is kept once: " + fights + " then " + ApostleMemory.fights(player));
			player.setAttached(ApostleMemory.OPEN, false);
			return null;
		});
		context.runOnClient(mc -> ((DuelSelectScreen) mc.gui.screen()).level(DuelLevel.SPAR));
	}

	private static DuelLevel level(final ClientGameTestContext context) {
		return context.computeOnClient(mc -> mc.gui.screen() instanceof DuelSelectScreen list ? list.level() : null);
	}

	/**
	 * The fights this run goes through: the one named by -Dmistinn.duel, or every keeper and one great beast of each
	 * body (the kinds on a body share its opening and its place).
	 */
	private static List<Duel> picks() {
		List<Duel> out = new ArrayList<>();
		String requested = System.getProperty("mistinn.duel", "");
		if (!requested.isBlank()) {
			for (String name : requested.split(",")) {
				Duel named = Duel.byId(name.trim());
				check(named != null, "unknown fight " + name);
				out.add(named);
			}
			return out;
		}
		java.util.Set<String> bodies = new java.util.HashSet<>();
		for (Duel each : Duel.values()) {
			if (each != Duel.WHITE_DRAGON && (each.stage == null || bodies.add(each.clip))) {
				out.add(each);
			}
		}
		return out;
	}

	/** Moves the list's choice to this fight. */
	private static void pick(final ClientGameTestContext context, final Duel duel) {
		DuelBoard.list(context);
		for (int i = 0; i < Duel.values().length && context.computeOnClient(mc -> mc.gui.screen() instanceof DuelSelectScreen list && list.duel() != duel); i++) {
			context.getInput().pressKey(InputConstants.KEY_DOWN);
			context.waitTicks(2);
		}
		check(context.computeOnClient(mc -> mc.gui.screen() instanceof DuelSelectScreen list && list.duel() == duel), "the list comes to " + duel.id);
	}

	/** What the game has this tick: where the two bodies are, and the view. */
	private static Row row(final Minecraft mc) {
		DuelCutscene scene = DuelCutscene.current();
		if (scene == null || mc.player == null || mc.level == null) {
			return null;
		}
		int foeId = mc.player.getAttachedOrElse(DuelService.STATE, DuelService.State.WAITING).foe();
		Entity foe = mc.level.getEntity(foeId);
		Vector3fc forward = mc.gameRenderer.mainCamera().forwardVector();
		return new Row(scene.ticks() - 1, mc.player.position(), mc.player.getYRot(), foe == null ? Vec3.ZERO : foe.position(), foe == null ? 0.0F : foe.getYRot(),
			mc.gameRenderer.mainCamera().position(), new Vec3(forward.x(), forward.y(), forward.z()), scene.fov(1.0F));
	}

	private static void write(final List<Row> rows, final Duel duel, final Path dir) {
		StringBuilder out = new StringBuilder("tick,hx,hy,hz,hyaw,fx,fy,fz,fyaw,ex,ey,ez,lx,ly,lz,fov\n");
		Vec3 centre = duel.centre().add(0.0, 1.0, 0.0);
		for (Row row : rows) {
			Vec3 h = row.hunter().subtract(centre);
			Vec3 f = row.foe().subtract(centre);
			Vec3 e = row.eye().subtract(centre);
			out.append(String.format(Locale.ROOT, "%d,%.4f,%.4f,%.4f,%.2f,%.4f,%.4f,%.4f,%.2f,%.4f,%.4f,%.4f,%.4f,%.4f,%.4f,%.2f%n", row.tick(), h.x, h.y, h.z, row.hunterYaw(),
				f.x, f.y, f.z, row.foeYaw(), e.x, e.y, e.z, row.forward().x, row.forward().y, row.forward().z, row.fov()));
		}
		try {
			Files.createDirectories(dir);
			Files.writeString(dir.resolve("rows.csv"), out.toString(), StandardCharsets.UTF_8);
		} catch (IOException e) {
			throw new AssertionError("could not write the opening's rows", e);
		}
	}

	/** The fight as the opening leaves it: both on their marks facing each other, the view and the HUD the hunter's own. */
	private static void handedOver(final ClientGameTestContext context, final Duel duel, final String how) {
		onServer(context, server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			Mob foe = foe(server, player);
			check(foe != null, "the other is there, " + how);
			check(player.position().distanceTo(duel.hunterMark()) < 0.05, "the hunter is on their mark, " + how + ": " + player.position());
			check(foe.position().distanceTo(duel.foeMark()) < 0.6, "the other is on its mark, " + how + ": " + foe.position());
			check(foe.isNoAi() || DuelLevel.byIndex(DuelService.state(player).level()).breath == 0, "the other holds its level's breath before its first move, " + how);
			check(duel.stage == null || foe instanceof life.shizune.mistinn.hunt.GreatBeast beast && beast.mark() == life.shizune.mistinn.hunt.BeastMark.VETERAN
				&& beast.mind().active(), "a great beast met head-on is a 歷戰 one, its mind awake, " + how);
			check(player.getHealth() >= player.getMaxHealth() && BodyService.get(player).equals(Body.FULL), "the hunter comes to the fight whole, " + how
				+ ": " + player.getHealth() + " " + BodyService.get(player) + " last hurt by " + player.getLastDamageSource());
			return null;
		});
		context.runOnClient(mc -> {
			check(mc.gui.screen() == null, "nothing is left on the screen, " + how);
			check(!mc.gui.hud.isHidden(), "the HUD is back, " + how);
			check(mc.options.getCameraType().isFirstPerson(), "the view is the hunter's own again, " + how);
			check(DuelMusic.current() != null && DuelMusic.leading() == how.startsWith("played"), "the fight's own tune is on, the lead-in cut only when skipped, " + how);
			check(mc.player.position().distanceTo(duel.hunterMark()) < 0.05, "the hunter is seen on their mark, " + how + ": " + mc.player.position());
		});
	}

	/** Nothing of a fight is kept: the same achievements and salt as before any, and the kit as it was laid out. */
	private static void kept(final ClientGameTestContext context, final int[] before, final String after) {
		onServer(context, server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			check(AchievementService.earned(player) == before[0], "no achievement comes of " + after);
			check(SaltService.get(player) == before[1], "no salt comes of " + after);
			check(DuelService.state(player).phase() == DuelService.SELECT, "the hunter is back at the list after " + after);
			check(life.shizune.mistinn.duel.DuelVillage.holds(player.position()), "and in the village");
			check(!BodyService.get(player).lethal() && player.getHealth() > 1.0F, "and whole");
			check(Boolean.getBoolean("mistinn.duelreel") || player.getInventory().getItem(DuelKit.BLADE_SLOT).is(MistinnItems.ANCHOR_BLADE), "with the kit still laid out");
			return null;
		});
	}

	private static Mob foe(final MinecraftServer server, final ServerPlayer player) {
		ServerLevel ground = server.getLevel(DuelGround.KEY);
		return ground != null && ground.getEntity(DuelService.state(player).foe()) instanceof Mob mob ? mob : null;
	}

	static <T> T onServer(final ClientGameTestContext context, final java.util.function.Function<MinecraftServer, T> task) {
		MinecraftServer server = context.computeOnClient(Minecraft::getSingleplayerServer);
		java.util.concurrent.CompletableFuture<T> done = server.submit(() -> task.apply(server));
		// the server only runs while the game does: waited for through the game's own ticks
		context.waitFor(mc -> done.isDone(), 400);
		return done.join();
	}

	/** How many tunes are sounding now: each one started and not yet stopped. */
	private static int playing(final Minecraft mc) {
		net.minecraft.client.sounds.SoundEngine engine = ((SoundManagerAccessor) mc.getSoundManager()).mistinn$engine();
		return ((SoundEngineAccessor) engine).mistinn$bySource().get(SoundSource.MUSIC).size();
	}

	private static void shot(final ClientGameTestContext context, final String name) {
		context.takeScreenshot(TestScreenshotOptions.of(name).withSize(1280, 720));
	}

	static void closeWorld(final ClientGameTestContext context) {
		net.minecraft.client.server.IntegratedServer previous = context.computeOnClient(Minecraft::getSingleplayerServer);
		context.runOnClient(mc -> {
			if (mc.level != null) {
				mc.level.disconnect(ClientLevel.DEFAULT_QUIT_MESSAGE);
				mc.disconnectWithSavingScreen();
			}
		});
		context.waitFor(mc -> mc.level == null && (previous == null || !previous.getRunningThread().isAlive()), 2400);
		context.setScreen(TitleScreen::new);
	}

	static void check(final boolean condition, final String description) {
		if (!condition) {
			throw new AssertionError(description);
		}
	}
}
