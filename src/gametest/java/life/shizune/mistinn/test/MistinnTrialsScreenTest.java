package life.shizune.mistinn.test;

import com.mojang.blaze3d.platform.InputConstants;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.achievement.AchievementService;
import life.shizune.mistinn.client.guide.BoonScreen;
import life.shizune.mistinn.client.guide.SkillChartScreen;
import life.shizune.mistinn.client.trial.BoonClient;
import life.shizune.mistinn.skill.SkillService;
import life.shizune.mistinn.skill.SkillTree;
import life.shizune.mistinn.skill.Skills;
import life.shizune.mistinn.stamina.StaminaService;
import life.shizune.mistinn.test.mixin.AdvancementTabAccessor;
import life.shizune.mistinn.test.mixin.AdvancementWidgetAccessor;
import life.shizune.mistinn.test.mixin.AdvancementsScreenAccessor;
import life.shizune.mistinn.trial.Boon;
import life.shizune.mistinn.trial.Boons;
import life.shizune.mistinn.trial.Tally;
import life.shizune.mistinn.trial.Trial;
import life.shizune.mistinn.trial.Trials;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.gui.components.toasts.AdvancementToast;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.screens.advancements.AdvancementTab;
import net.minecraft.client.gui.screens.advancements.AdvancementWidget;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;

/** The tab of the hardest challenges as it is seen, the screen of the skills they teach, and those skills a hunter's own keys use. */
public final class MistinnTrialsScreenTest implements FabricClientGameTest {
	private static final List<String> LANGUAGES = List.of("zh_tw", "ja_jp", "en_gb", "zh_hk", "zh_cn", "en_us");
	/** Met already for the pictures; the rest are not. */
	private static final List<Trial> MET = List.of(Trial.WARDEN, Trial.BARE_RIFT, Trial.CLEAN_TEN, Trial.FOUR_IN_A_ROLL, Trial.RETURN_SENDER, Trial.NEVER_LAND, Trial.TWENTY_TIDES, Trial.LONG_WAY);
	private static final Path OUT = Path.of("trials");

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			for (String command : List.of("gamemode survival @a", "difficulty normal", "gamerule spawn_mobs false", "gamerule advance_time false", "time set noon")) {
				world.getServer().runCommand(command);
			}
			context.runOnClient(mc -> {
				mc.getWindow().setWindowed(1280, 720);
				mc.options.guiScale().set(2);
				mc.resizeGui();
			});
			world.getServer().runOnServer(server -> {
				ServerPlayer hunter = player(server);
				BlockPos pos = hunter.blockPosition().above(30).immutable();
				for (BlockPos floor : BlockPos.betweenClosed(pos.offset(-12, -1, -12), pos.offset(12, -1, 12))) {
					hunter.level().setBlockAndUpdate(floor, Blocks.SMOOTH_STONE.defaultBlockState());
				}
				hunter.teleportTo(server.overworld(), pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, Set.of(), 180.0F, 6.0F, true);
			});
			context.waitTicks(30);
			this.underfoot(context, world);
			this.heard(context, world);
			for (int i = 0; i < LANGUAGES.size(); i++) {
				String code = LANGUAGES.get(i);
				language(context, code);
				this.words(context, code);
				if (i < 3) {
					this.told(context, world, code);
					this.tab(context, code);
					this.skills(context, world, code);
				}
			}
			this.small(context);
			this.asideAndBack(context, world);
		}
	}

	// ── What the keys do ──────────────────────────────────────────

	/** A second jump and a roll off the ground, for whoever has learnt them and no one else. */
	private void underfoot(final ClientGameTestContext context, final TestSingleplayerContext world) {
		double once = this.jump(context, world, false);
		boolean rolled = this.rollAloft(context, world);
		world.getServer().runOnServer(server -> Boons.only(player(server), Boon.ONE_MORE_STEP, Boon.AIR_ROLL));
		context.waitTicks(5);
		double twice = this.jump(context, world, true);
		boolean aloft = this.rollAloft(context, world);
		double breath = world.getServer().computeOnServer(server -> (double) StaminaService.get(player(server)));
		world.getServer().runOnServer(server -> {
			StaminaService.restore(player(server), StaminaService.MAX);
			StaminaService.spend(player(server), StaminaService.get(player(server)) - 2.0F);
		});
		context.waitTicks(3);
		double spent = this.jump(context, world, false);
		check(once > 1.1 && once < 1.4 && twice > once + 0.8 && twice < 3.2, "a second jump, once: " + once + ", " + twice);
		check(!rolled && aloft, "and a roll in the air: " + rolled + ", " + aloft);
		check(breath < StaminaService.MAX, "both cost breath: " + breath);
		check(spent < 1.4, "and without breath there is none: " + spent);
	}

	/** How high two presses take the hunter; three, so that a third is seen to do nothing. */
	private double jump(final ClientGameTestContext context, final TestSingleplayerContext world, final boolean rested) {
		if (rested) {
			world.getServer().runOnServer(server -> StaminaService.restore(player(server), StaminaService.MAX));
		}
		context.waitFor(mc -> mc.player.onGround(), 200);
		context.waitTicks(3);
		double from = context.computeOnClient(mc -> mc.player.getY());
		double high = from;
		for (int press = 0; press < 3; press++) {
			context.getInput().holdKeyFor(options -> options.keyJump, 2);
			for (int i = 0; i < 4; i++) {
				context.waitTick();
				high = Math.max(high, context.computeOnClient(mc -> mc.player.getY()));
			}
		}
		for (int i = 0; i < 12; i++) {
			context.waitTick();
			high = Math.max(high, context.computeOnClient(mc -> mc.player.getY()));
		}
		context.waitFor(mc -> mc.player.onGround(), 200);
		return high - from;
	}

	private boolean rollAloft(final ClientGameTestContext context, final TestSingleplayerContext world) {
		world.getServer().runOnServer(server -> StaminaService.restore(player(server), StaminaService.MAX));
		context.waitFor(mc -> mc.player.onGround(), 200);
		context.waitTicks(20);
		context.getInput().holdKeyFor(options -> options.keyJump, 2);
		context.waitTicks(2);
		context.getInput().pressKey(options -> java.util.Arrays.stream(options.keyMappings).filter(k -> k.getName().equals("key.mistinn.roll")).findFirst().orElseThrow());
		context.waitTicks(4);
		boolean rolls = world.getServer().computeOnServer(server -> life.shizune.mistinn.stamina.RollService.rolling(player(server)));
		boolean aloft = context.computeOnClient(mc -> !mc.player.onGround());
		context.waitTicks(20);
		return rolls && aloft;
	}

	/** Crouched, one who has learnt to listen makes out what is behind a wall. */
	private void heard(final ClientGameTestContext context, final TestSingleplayerContext world) {
		world.getServer().runOnServer(server -> {
			ServerPlayer hunter = player(server);
			BlockPos at = hunter.blockPosition();
			for (BlockPos wall : BlockPos.betweenClosed(at.offset(-4, 0, -5), at.offset(4, 3, -5))) {
				hunter.level().setBlockAndUpdate(wall, Blocks.STONE_BRICKS.defaultBlockState());
			}
			int side = -2;
			for (var type : List.of(EntityTypes.HUSK, EntityTypes.COW, EntityTypes.SKELETON)) {
				Mob mob = (Mob) type.create(hunter.level(), EntitySpawnReason.EVENT);
				mob.setNoAi(true);
				mob.setPersistenceRequired();
				mob.snapTo(at.getX() + 0.5 + side, at.getY(), at.getZ() - 8.5, 0.0F, 0.0F);
				hunter.level().addFreshEntity(mob);
				side += 2;
			}
			hunter.teleportTo(hunter.level(), at.getX() + 0.5, at.getY(), at.getZ() + 0.5, Set.of(), 180.0F, 4.0F, true);
			Boons.only(hunter);
		});
		context.getInput().holdKey(options -> options.keyShift);
		context.waitTicks(10);
		long unlearnt = this.outlined(context);
		world.getServer().runOnServer(server -> Boons.only(player(server), Boon.HEAR));
		context.waitTicks(10);
		long crouched = this.outlined(context);
		shot(context, "0-heard");
		context.getInput().releaseKey(options -> options.keyShift);
		context.waitTicks(10);
		long standing = this.outlined(context);
		check(unlearnt == 0 && crouched == 2 && standing == 0, "two that would harm, and only whilst crouching: " + unlearnt + ", " + crouched + ", " + standing);
		world.getServer().runCommand("kill @e[type=!player]");
		world.getServer().runOnServer(server -> Boons.only(player(server)));
	}

	private long outlined(final ClientGameTestContext context) {
		return context.computeOnClient(mc -> {
			long count = 0;
			for (var entity : mc.level.entitiesForRendering()) {
				if (BoonClient.hears(entity) && mc.shouldEntityAppearGlowing(entity)) {
					count++;
				}
			}
			return count;
		});
	}

	// ── What is seen ──────────────────────────────────────────────

	/** Every word there is, and none that runs out of the room it has. */
	private void words(final ClientGameTestContext context, final String code) {
		String wrong = context.computeOnClient(mc -> {
			StringBuilder all = new StringBuilder();
			for (Trial trial : Trial.values()) {
				for (String key : List.of(trial.key(), trial.descriptionKey(), trial.boon.key(), trial.boon.descriptionKey())) {
					if (!Language.getInstance().has(key)) {
						all.append(key).append(" is missing; ");
					}
				}
				// a title over a hundred and sixty pixels breaks into two rows
				if (mc.font.width(Component.translatable(trial.key())) > 160) {
					all.append(trial.id).append(" is wide; ");
				}
			}
			int hint = mc.font.width(Component.translatable("gui.mistinn.boons.hint"));
			// as narrow as the game ever makes a screen
			if (hint > 316) {
				all.append("the hint is ").append(hint);
			}
			return all.toString();
		});
		check(wrong.isEmpty(), code + ": " + wrong);
	}

	/** One met: the card, and what the chat says of it and its skill. */
	private void told(final ClientGameTestContext context, final TestSingleplayerContext world, final String code) {
		world.getServer().runOnServer(server -> {
			ServerPlayer hunter = player(server);
			AchievementService.clear(hunter);
			MET.forEach(trial -> Trials.give(hunter, trial, false));
			Tally.set(hunter, Trial.TWENTY_PARRIES, 7);
			Tally.set(hunter, Trial.NETHER_WALK, 1240);
			Tally.set(hunter, Trial.TEN_THOUSAND, 6218);
			Tally.set(hunter, Trial.ALL_CROWNS, 9);
		});
		context.waitTicks(200);
		context.waitFor(mc -> mc.gui.toastManager().getToast(AdvancementToast.class, Toast.NO_TOKEN) == null, 2400);
		context.runOnClient(mc -> mc.gui.hud.getChat().clearMessages(false));
		world.getServer().runOnServer(server -> Trials.met(player(server), Trial.NOT_A_MARK));
		context.waitTicks(24);
		shot(context, code + "-1-card");
		context.waitTicks(30);
		shot(context, code + "-1-card-later");
		context.waitTicks(100);
	}

	private void tab(final ClientGameTestContext context, final String code) {
		context.runOnClient(mc -> mc.gui.setScreen(new AdvancementsScreen(mc.player.connection.getAdvancements())));
		context.waitTicks(5);
		context.runOnClient(mc -> mc.player.connection.getAdvancements().setSelectedTab(mc.player.connection.getAdvancements().get(AchievementService.TRIALS_TAB), true));
		context.waitTicks(3);
		int rows = context.computeOnClient(mc -> {
			AdvancementTab tab = ((AdvancementsScreenAccessor) mc.gui.screen()).mistinn$selectedTab();
			return cards().stream().mapToInt(card -> ((AdvancementWidgetAccessor) tab.getWidget(mc.player.connection.getAdvancements().get(card))).mistinn$description().size())
				.max().orElseThrow();
		});
		check(rows > 1 && rows <= 7, code + ": the longest card is " + rows + " rows");
		context.getInput().setCursorPos(0.0, 0.0);
		context.waitTicks(3);
		shot(context, code + "-2-tab");
		for (Identifier card : List.of(AchievementService.TRIALS_TAB, card(Trial.WARDEN), card(Trial.CLEAN_TEN), card(Trial.EMPTY_POUCH), card(Trial.TWENTY_PARRIES),
			card(Trial.NEVER_LAND), card(Trial.NOT_A_MARK), card(Trial.TWELVE_WORDS), card(Trial.TEN_THOUSAND), card(Trial.ALL_CROWNS), card(Trial.MELLOW_WISH))) {
			double[] at = context.computeOnClient(mc -> {
				AdvancementTab tab = ((AdvancementsScreenAccessor) mc.gui.screen()).mistinn$selectedTab();
				AdvancementWidget widget = tab.getWidget(mc.player.connection.getAdvancements().get(card));
				AdvancementTabAccessor scrolled = (AdvancementTabAccessor) tab;
				tab.scroll(60.0 - widget.getX() - scrolled.mistinn$scrollX(), 40.0 - widget.getY() - scrolled.mistinn$scrollY());
				double scale = mc.getWindow().getGuiScale();
				return new double[] {((mc.gui.screen().width - 252) / 2 + 9 + scrolled.mistinn$scrollX() + widget.getX() + 16) * scale,
					((mc.gui.screen().height - 140) / 2 + 18 + scrolled.mistinn$scrollY() + widget.getY() + 13) * scale};
			});
			context.getInput().setCursorPos(at[0], at[1]);
			context.waitTicks(8);
			shot(context, code + "-3-" + card.getPath().substring(card.getPath().lastIndexOf('/') + 1).replaceFirst("^trial_", ""));
		}
		context.setScreen(() -> null);
	}

	private static Identifier card(final Trial trial) {
		return Mistinn.id("hunt/" + trial.advancement());
	}

	/** Every card of the tab, its first one with them. */
	private static List<Identifier> cards() {
		List<Identifier> cards = new ArrayList<>(List.of(AchievementService.TRIALS_TAB));
		for (Trial trial : Trial.values()) {
			cards.add(card(trial));
		}
		return cards;
	}

	/** From the chart to the skills; one learnt, and one that is not. */
	private void skills(final ClientGameTestContext context, final TestSingleplayerContext world, final String code) {
		world.getServer().runOnServer(server -> SkillService.set(player(server), new Skills(Set.of(SkillTree.ROOT))));
		context.waitTicks(3);
		context.setScreen(SkillChartScreen::new);
		context.waitTicks(3);
		double[] link = context.computeOnClient(mc -> new double[] {mc.gui.screen().width - 19.0, 39.0});
		point(context, link);
		shot(context, code + "-4-chart");
		context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTicks(3);
		check(context.computeOnClient(mc -> mc.gui.screen() instanceof BoonScreen), "the chart leads to the skills");
		for (Trial trial : List.of(Trial.CLEAN_TEN, Trial.TWENTY_PARRIES, Trial.ALL_CROWNS, Trial.MELLOW_WISH)) {
			point(context, over(context, trial));
			context.waitTicks(3);
			shot(context, code + "-5-" + trial.boon.id);
		}
		context.setScreen(() -> null);
	}

	/** On the smallest screen all of them are still there, clear of the bands and of one another. */
	private void small(final ClientGameTestContext context) {
		context.runOnClient(mc -> {
			mc.getWindow().setWindowed(960, 720);
			mc.options.guiScale().set(3);
			mc.resizeGui();
		});
		context.setScreen(() -> new BoonScreen(null));
		context.waitTicks(3);
		String wrong = context.computeOnClient(mc -> {
			BoonScreen screen = (BoonScreen) mc.gui.screen();
			for (Trial trial : Trial.values()) {
				int[] at = screen.place(trial);
				if (at[0] < 0 || at[0] + 26 > screen.width || at[1] < 20 || at[1] + 26 > screen.height - 20) {
					return trial.id + " at " + at[0] + "," + at[1] + " of " + screen.width + "x" + screen.height;
				}
			}
			return "";
		});
		shot(context, "6-small");
		check(wrong.isEmpty(), "all on the smallest screen: " + wrong);
		context.setScreen(() -> null);
	}

	/** A click lays a skill aside, another takes it up; one that is not learnt cannot be. */
	private void asideAndBack(final ClientGameTestContext context, final TestSingleplayerContext world) {
		context.setScreen(() -> new BoonScreen(null));
		context.waitTicks(3);
		boolean[] seen = new boolean[3];
		for (int i = 0; i < 2; i++) {
			point(context, over(context, Trial.CLEAN_TEN));
			context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
			context.waitTicks(6);
			seen[i] = world.getServer().computeOnServer(server -> Boons.has(player(server), Trial.CLEAN_TEN.boon));
		}
		point(context, over(context, Trial.EMPTY_POUCH));
		context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTicks(6);
		seen[2] = world.getServer().computeOnServer(server -> Boons.has(player(server), Trial.EMPTY_POUCH.boon));
		check(!seen[0] && seen[1] && !seen[2], "aside, back, and none unlearnt: " + seen[0] + seen[1] + seen[2]);
		context.setScreen(() -> null);
	}

	// ── Helpers ───────────────────────────────────────────────────

	private static double[] over(final ClientGameTestContext context, final Trial trial) {
		int[] at = context.computeOnClient(mc -> ((BoonScreen) mc.gui.screen()).place(trial));
		return new double[] {at[0] + 13.0, at[1] + 13.0};
	}

	private static void point(final ClientGameTestContext context, final double[] gui) {
		double scale = context.computeOnClient(mc -> mc.getWindow().getGuiScale());
		context.getInput().setCursorPos(gui[0] * scale, gui[1] * scale);
		context.waitTicks(2);
	}

	private static void language(final ClientGameTestContext context, final String code) {
		context.runOnClient(mc -> {
			mc.getLanguageManager().setSelected(code);
			mc.options.languageCode = code;
			mc.reloadResourcePacks();
		});
		context.waitTicks(40);
		context.waitFor(mc -> mc.gui.overlay() == null, 1200);
		context.waitTicks(5);
	}

	private static void shot(final ClientGameTestContext context, final String name) {
		context.takeScreenshot(TestScreenshotOptions.of(name).disableCounterPrefix().withDestinationDir(OUT));
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError("failed: " + what);
		}
		System.out.println("[mistinn trials] ok: " + what);
	}
}
