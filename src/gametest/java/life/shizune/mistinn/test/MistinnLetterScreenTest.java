package life.shizune.mistinn.test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.achievement.Achievement;
import life.shizune.mistinn.achievement.AchievementService;
import life.shizune.mistinn.client.grid.GridPanel;
import life.shizune.mistinn.client.letter.LetterScreen;
import life.shizune.mistinn.letter.LetterService;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.registry.MistinnSounds;
import life.shizune.mistinn.test.mixin.AdvancementTabAccessor;
import life.shizune.mistinn.test.mixin.AdvancementsScreenAccessor;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.gui.screens.advancements.AdvancementTab;
import net.minecraft.client.gui.screens.advancements.AdvancementWidget;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.network.Filterable;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.WritableBookContent;
import net.minecraft.world.level.block.Blocks;

/** The letter as it is come by and as it is read: the card, the envelope and every page of it, in every language. */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnLetterScreenTest implements FabricClientGameTest {
	private static final String[][] WROTE = {
		{"zh_tw", "今天爬上了燈塔。\n風很大，海是灰色的。\n\n我想把這一天記下來。"},
		{"ja_jp", "灯台にのぼった。\n風が強くて、海は灰色だった。\n\nこの日のことを、書いておきたい。"},
		{"en_gb", "Climbed the lighthouse today.\nThe wind was up and the sea was grey.\n\nI wanted to write this one down."},
		{"zh_hk", "今天爬上了燈塔。"},
		{"zh_cn", "今天爬上了灯塔。"},
		{"en_us", "Climbed the lighthouse today."}};

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("gamemode survival @a");
			world.getServer().runCommand("difficulty peaceful");
			world.getServer().runCommand("time set noon");
			context.runOnClient(mc -> {
				mc.getWindow().setWindowed(1280, 720);
				mc.options.guiScale().set(2);
				mc.resizeGui();
			});
			world.getServer().runOnServer(server -> {
				ServerPlayer hunter = server.getPlayerList().getPlayers().getFirst();
				BlockPos pos = hunter.blockPosition().above(30).immutable();
				for (BlockPos floor : BlockPos.betweenClosed(pos.offset(-3, -1, -3), pos.offset(3, -1, 3))) {
					hunter.level().setBlockAndUpdate(floor, Blocks.SMOOTH_STONE.defaultBlockState());
				}
				hunter.teleportTo(server.overworld(), pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, Set.of(), 180.0F, 6.0F, true);
			});
			context.waitTicks(30);
			for (int i = 0; i < WROTE.length; i++) {
				this.language(context, WROTE[i][0]);
				if (i < 3) {
					this.arrives(context, world, WROTE[i][0], WROTE[i][1]);
					this.read(context, WROTE[i][0]);
				} else {
					context.runOnClient(mc -> mc.gui.setScreen(new LetterScreen(mc.player.getMainHandItem())));
				}
				String feet = context.computeOnClient(mc -> mc.gui.screen() instanceof LetterScreen letter ? (letter.fits() ? "" : "over ") + letter.feet() : "no letter");
				Mistinn.LOGGER.info("[letter] {} {}", WROTE[i][0], feet);
				check(feet.startsWith("["), "a page runs off the sheet in " + WROTE[i][0] + ": " + feet);
				// a slip has room for two rows
				String torn = context.computeOnClient(mc -> List.of("7", "8").stream().flatMap(page -> Component.translatable("letter.mistinn." + page).getString().lines())
					.filter(line -> line.startsWith("▸") && mc.font.split(Component.literal(line.substring(1)), 210).size() > 2).findFirst().orElse(""));
				check(torn.isEmpty(), "too long for its slip in " + WROTE[i][0] + ": " + torn);
				context.setScreen(() -> null);
			}
			// both its sounds are there to be played
			context.runOnClient(mc -> {
				for (SoundEvent sound : new SoundEvent[] {MistinnSounds.LETTER_ARRIVES, MistinnSounds.LETTER_OPEN}) {
					WeighedSoundEvents each = mc.getSoundManager().getSoundEvent(sound.location());
					check(each != null && mc.getResourceManager().getResource(each.getSound(mc.level.getRandom()).getPath()).isPresent(), "no such sound: " + sound.location());
				}
			});
			// a whole book: a hundred pages, as full as the game lets them be, and one word that never ends
			ItemStack full = new ItemStack(MistinnItems.HUNTER_LETTER);
			List<Filterable<String>> all = new ArrayList<>();
			for (int i = 0; i < 100; i++) {
				all.add(Filterable.passThrough(i == 0 ? "w".repeat(1000) : ("今天也爬上了燈塔，風很大。\n").repeat(14)));
			}
			full.set(DataComponents.WRITABLE_BOOK_CONTENT, new WritableBookContent(all));
			context.runOnClient(mc -> mc.gui.setScreen(new LetterScreen(full)));
			check(context.computeOnClient(mc -> ((LetterScreen) mc.gui.screen()).fits()), "a full book runs off the sheet");
			for (int page : new int[] {12, 15}) {
				context.runOnClient(mc -> ((LetterScreen) mc.gui.screen()).show(page));
				context.waitTicks(2);
				this.shot(context, "full", "page-" + page);
			}
			// one that came to somebody who had fallen before
			for (String[] wrote : List.of(WROTE).subList(0, 3)) {
				this.language(context, wrote[0]);
				context.runOnClient(mc -> mc.gui.setScreen(new LetterScreen(new ItemStack(MistinnItems.HUNTER_LETTER))));
				context.runOnClient(mc -> ((LetterScreen) mc.gui.screen()).show(5));
				context.waitTicks(2);
				this.shot(context, wrote[0], "fallen");
			}
			// one nobody wrote in: the letter itself, and not a word of what is not there
			context.runOnClient(mc -> mc.gui.setScreen(new LetterScreen(new ItemStack(MistinnItems.HUNTER_LETTER))));
			check(context.computeOnClient(mc -> ((LetterScreen) mc.gui.screen()).pages()) == 12, "twelve pages of its own");
			context.runOnClient(mc -> ((LetterScreen) mc.gui.screen()).show(11));
			context.waitTicks(2);
			this.shot(context, "alone", "page-12");
			context.setScreen(() -> null);
		}
	}

	private void language(final ClientGameTestContext context, final String code) {
		context.runOnClient(mc -> {
			mc.getLanguageManager().setSelected(code);
			mc.options.languageCode = code;
			mc.reloadResourcePacks();
		});
		context.waitTicks(40);
		context.waitFor(mc -> mc.gui.overlay() == null, 1200);
		context.waitTicks(5);
	}

	/** Stands there for the two minutes, all at once; the card, the chat and the achievements screen name it in colour. */
	private void arrives(final ClientGameTestContext context, final TestSingleplayerContext world, final String code, final String words) {
		world.getServer().runOnServer(server -> AchievementService.clear(server.getPlayerList().getPlayers().getFirst()));
		world.getServer().runCommand("item replace entity @a weapon.mainhand with minecraft:writable_book[writable_book_content={pages:[\"" + words.replace("\n", "\\n") + "\"]}]");
		context.waitTicks(10);
		world.getServer().runOnServer(server -> {
			ServerPlayer hunter = server.getPlayerList().getPlayers().getFirst();
			for (int i = 0; i <= LetterService.STANDS; i++) {
				LetterService.tick(hunter);
			}
			check(hunter.getMainHandItem().is(MistinnItems.HUNTER_LETTER) && AchievementService.has(hunter, Achievement.MESSENGER), "no letter came: " + hunter.getMainHandItem());
		});
		context.waitTicks(24);
		this.shot(context, code, "0-card");
		// a name of two rows comes after the heading, not under it
		context.waitTicks(26);
		this.shot(context, code, "0-card-later");
		context.waitTicks(104);
		context.runOnClient(mc -> mc.gui.setScreen(new AdvancementsScreen(mc.player.connection.getAdvancements())));
		context.waitTicks(5);
		context.runOnClient(mc -> mc.player.connection.getAdvancements().setSelectedTab(mc.player.connection.getAdvancements().get(AchievementService.AFAR_TAB), true));
		context.waitTicks(3);
		// scrolled to it, and the cursor laid on it, for that is when its name is shown
		double[] at = context.computeOnClient(mc -> {
			AdvancementTab tab = ((AdvancementsScreenAccessor) mc.gui.screen()).mistinn$selectedTab();
			AdvancementWidget widget = tab.getWidget(mc.player.connection.getAdvancements().get(Mistinn.id("hunt/" + Achievement.MESSENGER.id)));
			AdvancementTabAccessor scrolled = (AdvancementTabAccessor) tab;
			tab.scroll(0.0, 40.0 - widget.getY() - scrolled.mistinn$scrollY());
			double scale = mc.getWindow().getGuiScale();
			return new double[] {((mc.gui.screen().width - 252) / 2 + 9 + scrolled.mistinn$scrollX() + widget.getX() + 16) * scale,
				((mc.gui.screen().height - 140) / 2 + 18 + scrolled.mistinn$scrollY() + widget.getY() + 13) * scale};
		});
		context.getInput().setCursorPos(at[0], at[1]);
		context.waitTicks(8);
		this.shot(context, code, "0-tab");
		context.setScreen(() -> null);
		// the letter in the pack, with what is said of it
		context.getInput().pressKey(options -> options.keyInventory);
		context.waitTicks(4);
		double[] slot = context.computeOnClient(mc -> {
			double[] gui = GridPanel.slotCentre(((AbstractContainerScreen<?>) mc.gui.screen()).getMenu().slots.stream()
				.filter(each -> each.container instanceof Inventory && each.getContainerSlot() == 0).findFirst().orElseThrow());
			double scale = mc.getWindow().getGuiScale();
			return new double[] {gui[0] * scale, gui[1] * scale};
		});
		context.getInput().setCursorPos(slot[0], slot[1]);
		context.waitTicks(6);
		this.shot(context, code, "0-item");
		context.setScreen(() -> null);
	}

	/** Opened with the key, turned over, and every page of it. */
	private void read(final ClientGameTestContext context, final String code) {
		context.getInput().pressKey(options -> options.keyUse);
		context.waitFor(mc -> mc.gui.screen() instanceof LetterScreen, 60);
		context.waitTicks(6);
		this.shot(context, code, "1-envelope");
		context.runOnClient(mc -> ((LetterScreen) mc.gui.screen()).advance());
		context.waitTicks(10);
		this.shot(context, code, "2-back");
		context.waitTicks(10);
		this.shot(context, code, "3-opens");
		int pages = context.computeOnClient(mc -> ((LetterScreen) mc.gui.screen()).pages());
		check(pages > 12, "the hunter's own words are not in it: " + pages);
		for (int i = 0; i < pages; i++) {
			int page = i;
			context.runOnClient(mc -> ((LetterScreen) mc.gui.screen()).show(page));
			context.waitTicks(2);
			this.shot(context, code, String.format("page-%02d", page + 1));
		}
	}

	private void shot(final ClientGameTestContext context, final String code, final String name) {
		context.takeScreenshot(TestScreenshotOptions.of(name).disableCounterPrefix().withDestinationDir(Path.of("letter", code)));
	}

	private static void check(final boolean ok, final String what) {
		if (!ok) {
			throw new AssertionError(what);
		}
	}
}
