package life.shizune.mistinn.client.guide;

import com.mojang.blaze3d.platform.InputConstants;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.skill.SkillService;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;

/**
 * 追獵者手冊: an open field manual with seven bookmarks. The guide's pages read as spreads; the
 * stats page shows what each stat does for the hunter now and what they carry to spend; the
 * skills page is the tree, where a node is bought with a second click; the crafting pages show
 * the recipes; the supply page is the anchor station's list, ordered from the same way; the
 * bestiary keeps what the hunter knows of what they hunt; the achievements page lists what the hunter has done, and what is still to do.
 */
public class HunterGuideScreen extends Screen {
	/** The guide's pages, by the bookmark that opens each. */
	public enum Tab {
		PAGES("gui.mistinn.guide.tab.pages"),
		STATS("gui.mistinn.guide.tab.stats"),
		SKILLS("gui.mistinn.guide.tab.skills"),
		RECIPES("gui.mistinn.guide.tab.recipes"),
		SUPPLY("gui.mistinn.guide.tab.supply"),
		BESTIARY("gui.mistinn.guide.tab.bestiary"),
		ACHIEVEMENTS("gui.mistinn.guide.tab.achievements");

		final String key;

		Tab(final String key) {
			this.key = key;
		}

		/** The bookmark's label. */
		public String key() {
			return this.key;
		}
	}

	public static final int W = 320;
	/** How wide a page's text runs, and how many rows of it fit above the page number. */
	public static final int PAGE_WIDTH = 128;
	public static final int PAGE_ROWS = 16;
	public static final int H = 200;
	/** How wide a bookmark is: seven of them, just overlapping, run along the top edge. */
	public static final int TAB_W = 46;
	/** The bookmark texture is wider than a bookmark: it is drawn as its two ends. */
	private static final int TABS_TEX_W = 64;
	private static final int TAB_H = 20;
	static final int INK = 0xFF3B2A1E;
	static final int FADED = 0xFF7A6650;
	static final int RED = 0xFF8E2A1E;
	/** A stat the Rust Anchor has blessed: rust, past the cap. */
	static final int BLESSED = 0xFF9A4A1C;
	static final int LINE_DARK = 0xFF6E5A44;

	private static final Identifier SPREAD = tex("spread");
	private static final Identifier TABS = tex("tabs");
	static final Identifier ARROWS = tex("arrows");

	private Tab tab = Tab.PAGES;
	private int spread;
	/** Whether the pages' contents are open instead of a spread. */
	private boolean contents;
	/** Which spread of the contents is open, when they run over more than one. */
	private int contentsSpread;
	/** The crafting pages' open spread: the contents and the first recipe, then two recipes at a time. */
	private int recipeSpread;
	private final GuideSkillsPage skills = new GuideSkillsPage();
	/** What the wheel has turned that does not come to a page yet. */
	private double scrolled;

	public HunterGuideScreen() {
		super(Component.translatable("item.mistinn.hunter_guide"));
	}

	static Identifier tex(final String name) {
		return Mistinn.id("textures/gui/guide/" + name + ".png");
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	protected void init() {
		super.init();
		// 史詩的行囊: in the epic once written, to seal it; elsewhere, while a pack waits, to take it out
		life.shizune.mistinn.epic.EpicState epic = life.shizune.mistinn.client.epic.EpicClient.state(this.minecraft);
		boolean seal = epic != null && epic.at() == life.shizune.mistinn.epic.EpicStep.ENDED;
		if (seal || epic == null && !life.shizune.mistinn.client.epic.Legacy.pack().isEmpty()) {
			int[] at = GuideContents.packButton(this.width, this.height, this.left(), this.top());
			this.addRenderableWidget(net.minecraft.client.gui.components.Button.builder(Component.translatable("epic.mistinn.legacy.title"),
				b -> this.minecraft.gui.setScreen(new life.shizune.mistinn.client.epic.LegacyScreen(this)))
				.bounds(at[0], at[1], at[2], 18).build());
		}
	}

	public Tab tab() {
		return this.tab;
	}

	/** Which two pages are open (0 for pages 1 and 2). */
	public int spread() {
		return this.spread;
	}

	/** Whether the pages' contents are open. */
	public boolean contentsOpen() {
		return this.contents;
	}

	/** Centre of the link that opens the contents, in GUI pixels. */
	public double[] contentsLink() {
		int[] at = GuideContents.link(this.font, this.left(), this.top());
		return new double[] {at[0] + at[2] / 2.0, at[1] + at[3] / 2.0};
	}

	/** Which spread of the contents is open (0: the first). */
	public int contentsSpread() {
		return this.contentsSpread;
	}

	/** Centre of the previous-page arrow, in GUI pixels. */
	public double[] previousPage() {
		return new double[] {this.left() + 16 + 9.0, this.top() + 176 + 6.0};
	}

	/** Centre of the contents' line for the chapter starting on this page, in GUI pixels. */
	public double[] contentsLine(final int page) {
		return GuideContents.line(this.left(), this.top(), GuideContents.CHAPTERS.indexOf(page));
	}

	/** Which crafting spread is open (0: the contents and the first recipe). */
	public int recipeSpread() {
		return this.recipeSpread;
	}

	/** Centre of a chapter's line on the crafting contents page, in GUI pixels. */
	public double[] chapterLine(final GuideRecipes.Chapter chapter) {
		return GuideRecipePages.chapterLine(this.left(), this.top(), chapter);
	}

	private boolean recipesClicked(final double mx, final double my) {
		int turned = GuideRecipePages.clicked(this.left(), this.top(), this.recipeSpread, mx, my);
		if (turned < 0) {
			return false;
		}
		this.recipeSpread = turned;
		click(SoundEvents.BOOK_PAGE_TURN);
		return true;
	}

	net.minecraft.client.gui.Font guideFont() {
		return this.font;
	}

	/** The bestiary's open list page. */
	public int bestiaryPage() {
		return GuideBestiaryPage.page();
	}

	/** The creature open on the bestiary's right page, or -1. */
	public int bestiarySelected() {
		return GuideBestiaryPage.selected();
	}

	/** Opens a creature's page in the bestiary (and the list page it is on). */
	public void selectBestiary(final int index) {
		GuideBestiaryPage.select(index);
	}

	/** Centre of the title on the stats page, in GUI pixels. */
	public double[] titleCentre() {
		return GuideTitles.centre(this.left(), this.top());
	}

	/** Centre of a creature's line in the bestiary's list, in GUI pixels. */
	public double[] bestiaryRow(final int index) {
		return GuideBestiaryPage.rowCentre(this.left(), this.top(), index);
	}

	/** Centre of the mark that turns the chosen creature's page, in GUI pixels. */
	public double[] bestiaryLeaf() {
		return GuideBestiaryPage.leafCentre(this.left(), this.top());
	}

	/** Centre of the next-page arrow, in GUI pixels. */
	public double[] nextPage() {
		return new double[] {this.left() + W - 34 + 9.0, this.top() + 176 + 6.0};
	}

	/**
	 * A page's words. In a world of the epic the guide is the Great Library's copy (篇冊): a page it has rewritten (the
	 * cover, and Udasru where the station's book says the zone is empty) is read from its {@code .epic} key.
	 */
	public static String pageKey(final int page) {
		String key = "item.mistinn.hunter_guide.page." + page;
		return life.shizune.mistinn.client.epic.EpicClient.inEpic() && net.minecraft.locale.Language.getInstance().has(key + ".epic") ? key + ".epic" : key;
	}

	private int left() {
		return (this.width - W) / 2;
	}

	private int top() {
		return (this.height - H) / 2 + TAB_H / 2;
	}

	// ── Where things are (also used by the tests) ─────────────────

	/** Centre of a tab, in GUI pixels. */
	public double[] tabCentre(final Tab tab) {
		// seven bookmarks along the top edge, each just overlapping the next
		return new double[] {this.left() + 2 + tab.ordinal() * (TAB_W - 1) + TAB_W / 2.0, this.top() - TAB_H / 2.0};
	}

	/** Centre of an offer's row on the supply page, in GUI pixels. */
	public double[] offerCentre(final int index) {
		return GuideSupplyPage.rowCentre(this.left(), this.top(), index);
	}

	/** The anchor station answered an order. */
	public static void supplied(final life.shizune.mistinn.supply.SupplyService.OrderResultPayload payload) {
		GuideSupplyPage.answered(payload);
	}

	/** Centre of a node on the skills page, in GUI pixels. */
	public double[] nodeCentre(final String id) {
		return GuideSkillsPage.nodeCentre(this.left(), this.top(), id);
	}

	/** Centre of the skills page's way to the chart, in GUI pixels (for tests). */
	public double[] chartLinkCentre() {
		return GuideSkillsPage.linkCentre(this.font, this.left(), this.top());
	}

	// ── Input ─────────────────────────────────────────────────────

	@Override
	public boolean mouseClicked(final MouseButtonEvent event, final boolean doubleClick) {
		double mx = event.x();
		double my = event.y();
		// a button laid over the book (the epic's pack, on a short window) answers before the page under it
		if (this.children().stream().anyMatch(child -> child.isMouseOver(mx, my))) {
			return super.mouseClicked(event, doubleClick);
		}
		if (event.button() != InputConstants.MOUSE_BUTTON_LEFT) {
			// nothing in the book is bought or ordered with any other button
			return super.mouseClicked(event, doubleClick);
		}
		for (Tab each : Tab.values()) {
			double[] c = this.tabCentre(each);
			if (Math.abs(mx - c[0]) <= TAB_W / 2.0 && Math.abs(my - c[1]) <= TAB_H / 2.0) {
				if (each == Tab.ACHIEVEMENTS) {
					// achievements are the game's own advancements: the bookmark opens them, on the hunter's tab
					click(SoundEvents.BOOK_PAGE_TURN);
					life.shizune.mistinn.client.achievement.ClientAchievements.open(this.minecraft, this);
					return true;
				}
				if (this.tab != each) {
					this.tab = each;
					this.skills.disarm();
					GuideSupplyPage.disarm();
					click(SoundEvents.BOOK_PAGE_TURN);
				}
				return true;
			}
		}
		return this.pageClicked(mx, my) || super.mouseClicked(event, doubleClick);
	}

	/** Turns the open bookmark a page on or back, as its arrow would; where there is no arrow nothing turns. */
	private boolean turn(final int way) {
		if (this.tab != Tab.PAGES && this.tab != Tab.RECIPES && this.tab != Tab.BESTIARY) {
			return false;
		}
		double[] arrow = way < 0 ? this.previousPage() : this.nextPage();
		return this.pageClicked(arrow[0], arrow[1]);
	}

	@Override
	public boolean mouseScrolled(final double mx, final double my, final double dx, final double dy) {
		// a touchpad comes in small steps: a page for each whole one
		this.scrolled += dy;
		int whole = (int) this.scrolled;
		if (whole == 0) {
			return true;
		}
		this.scrolled = 0.0;
		return this.turn(-whole) || super.mouseScrolled(mx, my, dx, dy);
	}

	@Override
	public boolean keyPressed(final KeyEvent event) {
		boolean turned = switch (event.key()) {
			case InputConstants.KEY_LEFT, InputConstants.KEY_PAGEUP -> this.turn(-1);
			case InputConstants.KEY_RIGHT, InputConstants.KEY_PAGEDOWN -> this.turn(1);
			case InputConstants.KEY_UP -> this.tab == Tab.BESTIARY && GuideBestiaryPage.step(-1);
			case InputConstants.KEY_DOWN -> this.tab == Tab.BESTIARY && GuideBestiaryPage.step(1);
			default -> false;
		};
		return turned || super.keyPressed(event);
	}

	/** A click on the open bookmark's own pages. */
	private boolean pageClicked(final double mx, final double my) {
		if (this.tab == Tab.RECIPES && this.recipesClicked(mx, my)) {
			return true;
		}
		if (this.tab == Tab.SUPPLY && GuideSupplyPage.clicked(this.left(), this.top(), mx, my)) {
			return true;
		}
		if (this.tab == Tab.STATS && GuideTitles.clicked(this.minecraft.player, this.left(), this.top(), mx, my)) {
			return true;
		}
		if (this.tab == Tab.BESTIARY && GuideBestiaryPage.clicked(this.left(), this.top(), mx, my)) {
			return true;
		}
		if (this.tab == Tab.PAGES) {
			int x = this.left();
			int y = this.top();
			int[] link = GuideContents.link(this.font, x, y);
			if (inside(mx, my, link[0], link[1], link[2], link[3])) {
				this.contents = !this.contents;
				if (this.contents) {
					// open on the spread that lists the chapter being read
					this.contentsSpread = GuideContents.spreadOf(GuideContents.chapterOf(this.spread * 2 + 1));
				}
				click(SoundEvents.BOOK_PAGE_TURN);
				return true;
			}
			if (this.contents) {
				if (this.contentsSpread > 0 && inside(mx, my, x + 16, y + 176, 18, 12)) {
					this.contentsSpread--;
					click(SoundEvents.BOOK_PAGE_TURN);
					return true;
				}
				if (this.contentsSpread < GuideContents.spreads() - 1 && inside(mx, my, x + W - 34, y + 176, 18, 12)) {
					this.contentsSpread++;
					click(SoundEvents.BOOK_PAGE_TURN);
					return true;
				}
				int chapter = GuideContents.at(x, y, this.contentsSpread, mx, my);
				if (chapter >= 0 && GuideContents.CHAPTERS.get(chapter) <= MistinnItems.GUIDE_PAGES) {
					this.spread = (GuideContents.CHAPTERS.get(chapter) - 1) / 2;
					this.contents = false;
					click(SoundEvents.BOOK_PAGE_TURN);
				}
				return true;
			}
			if (this.spread > 0 && inside(mx, my, x + 16, y + 176, 18, 12)) {
				this.spread--;
				click(SoundEvents.BOOK_PAGE_TURN);
				return true;
			}
			if (this.spread < spreads() - 1 && inside(mx, my, x + W - 34, y + 176, 18, 12)) {
				this.spread++;
				click(SoundEvents.BOOK_PAGE_TURN);
				return true;
			}
		}
		return this.tab == Tab.SKILLS && this.skills.clicked(this.minecraft, this.left(), this.top(), mx, my);
	}

	/** A page turned or a line chosen, for the pages kept in their own classes. */
	static void sound(final net.minecraft.sounds.SoundEvent sound) {
		click(sound);
	}

	private static void click(final net.minecraft.sounds.SoundEvent sound) {
		Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, 1.0F, 0.8F));
	}

	static boolean inside(final double mx, final double my, final int x, final int y, final int w, final int h) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}

	/** The server answered an unlock request. */
	public static void answered(final SkillService.UnlockResultPayload payload) {
		GuideSkillsPage.answered(payload);
	}

	// ── Drawing ───────────────────────────────────────────────────

	@Override
	public void extractRenderState(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float a) {
		int x = this.left();
		int y = this.top();
		for (Tab each : Tab.values()) {
			double[] c = this.tabCentre(each);
			int tx = (int) (c[0] - TAB_W / 2.0);
			int ty = (int) (c[1] - TAB_H / 2.0);
			boolean hover = inside(mouseX, mouseY, tx, ty, TAB_W, TAB_H);
			int v = each == this.tab ? 2 * TAB_H : hover ? TAB_H : 0;
			int half = TAB_W / 2;
			g.blit(RenderPipelines.GUI_TEXTURED, TABS, tx, ty, 0.0F, v, half, TAB_H, TABS_TEX_W, TAB_H * 3);
			g.blit(RenderPipelines.GUI_TEXTURED, TABS, tx + half, ty, TABS_TEX_W - (TAB_W - half), v, TAB_W - half, TAB_H, TABS_TEX_W, TAB_H * 3);
			Component label = Component.translatable(each.key);
			g.text(this.font, label, tx + (TAB_W - this.font.width(label)) / 2, ty + 7, each == this.tab ? INK : 0xFFE8DCC4, false);
		}
		g.blit(RenderPipelines.GUI_TEXTURED, SPREAD, x, y, 0.0F, 0.0F, W, H, W, H);
		switch (this.tab) {
			case PAGES -> this.pages(g, x, y, mouseX, mouseY);
			case STATS -> GuideStatsPage.draw(g, this.font, this.minecraft.player, x, y, mouseX, mouseY);
			case SKILLS -> this.skills.draw(this.font, g, this.minecraft.player, x, y, mouseX, mouseY);
			case RECIPES -> GuideRecipePages.draw(this, g, x, y, mouseX, mouseY);
			case SUPPLY -> GuideSupplyPage.draw(this, g, x, y, mouseX, mouseY);
			case BESTIARY -> GuideBestiaryPage.draw(this.font, g, x, y, mouseX, mouseY);
			case ACHIEVEMENTS -> {
			}
		}
		super.extractRenderState(g, mouseX, mouseY, a);
	}

	private static int spreads() {
		return (MistinnItems.GUIDE_PAGES + 1) / 2;
	}

	private void pages(final GuiGraphicsExtractor g, final int x, final int y, final int mouseX, final int mouseY) {
		if (this.contents) {
			GuideContents.draw(g, this.font, x, y, this.contentsSpread, GuideContents.chapterOf(this.spread * 2 + 1), mouseX, mouseY);
			this.arrows(g, x, y, mouseX, mouseY, this.contentsSpread > 0, this.contentsSpread < GuideContents.spreads() - 1);
			GuideContents.drawLink(g, this.font, x, y, mouseX, mouseY);
			return;
		}
		for (int side = 0; side < 2; side++) {
			int page = this.spread * 2 + side + 1;
			if (page > MistinnItems.GUIDE_PAGES) {
				break;
			}
			GuideContents.page(g, this.font, page, x + (side == 0 ? 20 : 172), y + 18, mouseX, mouseY);
		}
		this.arrows(g, x, y, mouseX, mouseY, this.spread > 0, this.spread < spreads() - 1);
		GuideContents.drawLink(g, this.font, x, y, mouseX, mouseY);
	}

	/** The page-turning arrows, each only where there is somewhere to turn to. */
	private void arrows(final GuiGraphicsExtractor g, final int x, final int y, final int mouseX, final int mouseY, final boolean back,
		final boolean forward) {
		if (back) {
			boolean hover = inside(mouseX, mouseY, x + 16, y + 176, 18, 12);
			g.blit(RenderPipelines.GUI_TEXTURED, ARROWS, x + 16, y + 176, 0.0F, hover ? 12 : 0, 18, 12, 36, 24);
		}
		if (forward) {
			boolean hover = inside(mouseX, mouseY, x + W - 34, y + 176, 18, 12);
			g.blit(RenderPipelines.GUI_TEXTURED, ARROWS, x + W - 34, y + 176, 18.0F, hover ? 12 : 0, 18, 12, 36, 24);
		}
	}
}
