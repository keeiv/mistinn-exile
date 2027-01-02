package life.shizune.mistinn.client.guide;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.bestiary.Bestiary;
import life.shizune.mistinn.bestiary.BestiaryService;
import life.shizune.mistinn.bestiary.Haunts;
import life.shizune.mistinn.edge.Edge;
import life.shizune.mistinn.edition.Vanished;
import life.shizune.mistinn.hunt.HuntLog;
import life.shizune.mistinn.living.LivingBeast;
import life.shizune.mistinn.registry.MistinnItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * The guide's bestiary: on the left page, the creatures it keeps a page for, ten at a time (what
 * the hunter has not met is only a "???"); on the right, the one chosen: its name and how many
 * brought down, its picture turning after the pointer, what it is, its weakness and its tell, as
 * much as the hunter has learned. A great beast's last leaf is the hunter's own log of it ({@link GuideHuntLeaf}).
 */
public final class GuideBestiaryPage {
	/** Creatures listed on the left page at a time. */
	public static final int PER_PAGE = 10;
	/** How wide a creature's name may run beside its count. */
	public static final int NAME_WIDTH = 100;
	/** The same for one of the firstborn, which have a name of their own before the name of their kind, and a count that stays short. */
	public static final int LONG_NAME = 114;
	/** Rows of words under the picture. */
	public static final int TEXT_ROWS = 9;
	/** Rows of words on a creature's second leaf, from under its name to above the arrows. */
	public static final int LEAF_ROWS = 14;
	private static final int LIST_TOP = 34;
	private static final int ROW = 13;
	private static final int MODEL_TOP = 30;
	private static final int MODEL_BOTTOM = 80;
	private static final int TEXT_TOP = 84;
	/** Where across the page the whetstone of a hard creature lies. */
	private static final int HARD_X = 112;
	private static final int LEAF_TOP = 30;
	/** How large the smallest creature is drawn, in pixels of the page. */
	private static final float SMALLEST = 30.0F;
	/** How far a ghast hangs below the box it is hit in, as a share of the box. */
	private static final float TRAILS = 1.7F;
	/** How much room one of the firstborn takes up in its picture, in blocks: they stand far higher than the box they are hit in. */
	private static final float SPREAD = 16.5F;
	/** Which way it faces there: 180 is straight out of the page. */
	private static final float TURNED = 132.0F;
	/** Ids the pictured creatures are given, counting down from here. */
	private static final int MODEL_IDS = -4000;

	private static int page;
	private static int selected = -1;
	/** Which leaf of the chosen creature's page is open: 0 its picture and what it is, then its weakness and its tell if they take a leaf, then a great beast's log. */
	private static int leaf;
	/** One still creature of each kind to draw, made in the level they are drawn in. */
	private static final Map<EntityType<?>, LivingEntity> MODELS = new HashMap<>();
	private static @Nullable ClientLevel modelsLevel;

	private GuideBestiaryPage() {
	}

	/** A creature's words in the guide: what it is, its weakness, its tell. */
	public static String key(final Bestiary.Entry entry, final String part) {
		return "bestiary.mistinn." + entry.key() + "." + part;
	}

	/** What the guide lists for the hunter who holds it. */
	private static List<Bestiary.Entry> listed() {
		Minecraft mc = Minecraft.getInstance();
		return mc.player == null ? Bestiary.ENTRIES : Bestiary.shown(BestiaryService.get(mc.player));
	}

	/** Whether this is one of those nobody knows anything of. */
	private static boolean untold(final Bestiary.Entry entry) {
		return Bestiary.FIRSTBORN.contains(entry);
	}

	static int page() {
		return page;
	}

	static int selected() {
		return selected;
	}

	static void select(final int index) {
		selected = index;
		page = index / PER_PAGE;
		leaf = 0;
	}

	/** The creature before or after the chosen one, down the list; the first when none is chosen yet. */
	static boolean step(final int way) {
		int to = selected < 0 ? 0 : Math.clamp(selected + way, 0, listed().size() - 1);
		if (to != selected) {
			select(to);
			HunterGuideScreen.sound(SoundEvents.BOOK_PAGE_TURN);
		}
		return true;
	}

	/** Which leaf of the chosen creature's page is open. */
	public static int leaf() {
		return leaf;
	}

	/** Centre of the mark that turns the chosen creature's page, in GUI pixels. */
	static double[] leafCentre(final int left, final int top) {
		return new double[] {left + 246.0, top + 182.0};
	}

	/**
	 * Whether a creature's words, all of them known, run past the rows under its picture: then its
	 * weakness and its tell go on a second leaf. Decided on everything known, so a page never
	 * changes how it is read the moment a kill unlocks more of it.
	 */
	public static boolean twoLeaves(final Font font, final Bestiary.Entry entry) {
		if (untold(entry)) {
			return false;
		}
		return rows(font, Component.translatable(key(entry, "desc")))
			+ rows(font, Component.translatable("gui.mistinn.bestiary.weak", Component.translatable(key(entry, "weak"))))
			+ rows(font, Component.translatable("gui.mistinn.bestiary.tell", Component.translatable(key(entry, "tell")))) > TEXT_ROWS;
	}

	/** Whether an edge goes twice as fast on this kind ({@link Edge#HARD}); its picture says so with a whetstone. */
	public static boolean dulls(final Bestiary.Entry entry) {
		return entry.type().builtInRegistryHolder().is(Edge.HARD);
	}

	/** Centre of the whetstone beside a hard creature's picture, on a window this large, in GUI pixels. */
	public static double[] hardCentre(final HunterGuideScreen screen) {
		double[] arrow = screen.nextPage();
		return new double[] {arrow[0] - HunterGuideScreen.W + 25.0 + 172 + HARD_X + 8.0, arrow[1] - 182.0 + MODEL_TOP + 8.0};
	}

	/** How many leaves a creature's page has: its words' one or two, and a great beast's log. */
	public static int leaves(final Font font, final Bestiary.Entry entry) {
		return (twoLeaves(font, entry) ? 2 : 1) + (HuntLog.keeps(entry.type()) ? 1 : 0);
	}

	private static int rows(final Font font, final Component text) {
		return font.split(text, HunterGuideScreen.PAGE_WIDTH).size();
	}

	private static int pages() {
		return (listed().size() + PER_PAGE - 1) / PER_PAGE;
	}

	/** Centre of a creature's line on the left page (its list page open), in GUI pixels. */
	static double[] rowCentre(final int left, final int top, final int index) {
		int row = index % PER_PAGE;
		return new double[] {left + 20 + 64.0, top + LIST_TOP + row * ROW + 4.0};
	}

	static boolean clicked(final int left, final int top, final double mx, final double my) {
		int first = page * PER_PAGE;
		for (int i = first; i < Math.min(first + PER_PAGE, listed().size()); i++) {
			double[] c = rowCentre(left, top, i);
			if (Math.abs(mx - c[0]) <= 66.0 && Math.abs(my - c[1]) <= ROW / 2.0) {
				selected = i;
				leaf = 0;
				HunterGuideScreen.sound(SoundEvents.BOOK_PAGE_TURN);
				return true;
			}
		}
		int leaves = turns();
		if (leaves > 1 && HunterGuideScreen.inside(mx, my, left + 224, top + 174, 44, 16)) {
			leaf = (leaf + 1) % leaves;
			HunterGuideScreen.sound(SoundEvents.BOOK_PAGE_TURN);
			return true;
		}
		if (page > 0 && HunterGuideScreen.inside(mx, my, left + 16, top + 176, 18, 12)) {
			page--;
			HunterGuideScreen.sound(SoundEvents.BOOK_PAGE_TURN);
			return true;
		}
		if (page < pages() - 1 && HunterGuideScreen.inside(mx, my, left + HunterGuideScreen.W - 34, top + 176, 18, 12)) {
			page++;
			HunterGuideScreen.sound(SoundEvents.BOOK_PAGE_TURN);
			return true;
		}
		return false;
	}

	/** How many leaves the chosen creature's page has to turn through, as far as it is known. */
	private static int turns() {
		Minecraft mc = Minecraft.getInstance();
		List<Bestiary.Entry> listed = listed();
		if (selected < 0 || selected >= listed.size() || mc.player == null) {
			return 0;
		}
		Bestiary.Entry entry = listed.get(selected);
		return Bestiary.knows(BestiaryService.get(mc.player), entry, Bestiary.Detail.NAME) ? leaves(mc.font, entry) : 0;
	}

	static void draw(final Font font, final GuiGraphicsExtractor g, final int x, final int y, final int mouseX, final int mouseY) {
		Minecraft mc = Minecraft.getInstance();
		Bestiary.Record record = mc.player == null ? Bestiary.Record.EMPTY : BestiaryService.get(mc.player);
		list(font, g, x, y, mouseX, mouseY, record);
		chosen(font, g, x + 172, y, mouseX, mouseY, record);
	}

	private static void list(final Font font, final GuiGraphicsExtractor g, final int x, final int y, final int mouseX, final int mouseY, final Bestiary.Record record) {
		int px = x + 20;
		g.text(font, Component.translatable("gui.mistinn.bestiary.title"), px, y + 18, HunterGuideScreen.INK, false);
		List<Bestiary.Entry> listed = Bestiary.shown(record);
		int met = (int) listed.stream().filter(entry -> record.seen(entry.id())).count();
		// the one nobody meets any more counts for a hunter who has met it
		int of = (int) listed.stream().filter(entry -> !Vanished.is(entry.type()) || record.seen(entry.id())).count();
		Component count = Component.translatable("gui.mistinn.bestiary.count", met, of);
		g.text(font, count, px + 128 - font.width(count), y + 18, HunterGuideScreen.FADED, false);
		int first = page * PER_PAGE;
		for (int i = first; i < Math.min(first + PER_PAGE, listed.size()); i++) {
			Bestiary.Entry entry = listed.get(i);
			double[] c = rowCentre(x, y, i);
			int ry = (int) (c[1] - 4.0);
			boolean hover = Math.abs(mouseX - c[0]) <= 66.0 && Math.abs(mouseY - c[1]) <= ROW / 2.0;
			boolean seen = record.seen(entry.id());
			Component label = seen ? entry.type().getDescription() : Component.translatable("gui.mistinn.bestiary.unknown");
			int colour = i == selected || hover ? HunterGuideScreen.RED : seen ? HunterGuideScreen.INK : HunterGuideScreen.FADED;
			g.text(font, font.plainSubstrByWidth(label.getString(), untold(entry) ? LONG_NAME : NAME_WIDTH), px, ry, colour, false);
			int kills = record.kills(entry.id());
			if (kills > 0) {
				String brought = "×" + kills;
				g.text(font, brought, px + 128 - font.width(brought), ry, HunterGuideScreen.FADED, false);
			}
		}
		if (page > 0) {
			boolean hover = HunterGuideScreen.inside(mouseX, mouseY, x + 16, y + 176, 18, 12);
			g.blit(RenderPipelines.GUI_TEXTURED, HunterGuideScreen.ARROWS, x + 16, y + 176, 0.0F, hover ? 12 : 0, 18, 12, 36, 24);
		}
		if (page < pages() - 1) {
			boolean hover = HunterGuideScreen.inside(mouseX, mouseY, x + HunterGuideScreen.W - 34, y + 176, 18, 12);
			g.blit(RenderPipelines.GUI_TEXTURED, HunterGuideScreen.ARROWS, x + HunterGuideScreen.W - 34, y + 176, 18.0F, hover ? 12 : 0, 18, 12, 36, 24);
		}
	}

	/** The right page: the chosen creature, as much as is known of it. */
	private static void chosen(final Font font, final GuiGraphicsExtractor g, final int px, final int y, final int mouseX, final int mouseY,
		final Bestiary.Record record) {
		List<Bestiary.Entry> listed = Bestiary.shown(record);
		if (selected < 0 || selected >= listed.size()) {
			words(font, g, px, y + 18, Component.translatable("gui.mistinn.bestiary.choose"), HunterGuideScreen.FADED);
			return;
		}
		Bestiary.Entry entry = listed.get(selected);
		if (!Bestiary.knows(record, entry, Bestiary.Detail.NAME)) {
			g.text(font, Component.translatable("gui.mistinn.bestiary.unknown"), px, y + 18, HunterGuideScreen.FADED, false);
			boolean gone = Vanished.is(entry.type());
			int next = words(font, g, px, y + TEXT_TOP, Component.translatable(gone ? "tooltip.mistinn.vanished" : "gui.mistinn.bestiary.unmet"), HunterGuideScreen.FADED);
			String haunt = Haunts.key(entry);
			if (haunt != null && !gone) {
				words(font, g, px, next + 6, Component.translatable("gui.mistinn.bestiary.where", Component.translatable(haunt)), HunterGuideScreen.INK);
			}
			return;
		}
		g.text(font, entry.type().getDescription(), px, y + 18, entry.great() ? HunterGuideScreen.RED : HunterGuideScreen.INK, false);
		int kills = record.kills(entry.id());
		String brought = "×" + kills;
		g.text(font, brought, px + 128 - font.width(brought), y + 18, HunterGuideScreen.FADED, false);
		boolean two = twoLeaves(font, entry);
		int leaves = leaves(font, entry);
		if (leaves > 1) {
			// words, not the list's arrow, so the two are not taken for each other; clear of the pack's button
			String mark = leaf < leaves - 1 ? leaf + 1 + "/" + leaves + " »" : "« " + leaves + "/" + leaves;
			boolean hover = HunterGuideScreen.inside(mouseX, mouseY, px + 52, y + 174, 44, 16);
			g.text(font, mark, px + 74 - font.width(mark) / 2, y + 178, hover ? HunterGuideScreen.RED : HunterGuideScreen.FADED, false);
		}
		if (two && leaf == 1) {
			lore(font, g, px, y + LEAF_TOP, entry, record, kills);
			return;
		}
		if (leaf > 0) {
			Minecraft mc = Minecraft.getInstance();
			GuideHuntLeaf.draw(font, g, px, y + LEAF_TOP + 4, entry, mc.player == null ? HuntLog.Log.EMPTY : HuntLog.get(mc.player), model(entry));
			return;
		}
		LivingEntity model = model(entry);
		if (model != null) {
			int tall = MODEL_BOTTOM - MODEL_TOP;
			float extent = Math.max(model.getBbHeight(), model.getBbWidth()) * (entry.type() == EntityTypes.GHAST ? TRAILS : 1.0F);
			// what is smaller than a hen is drawn larger than life, or there would be nothing to see
			int size = untold(entry) ? (int) (tall / SPREAD) : (int) Math.max(5.0F, Math.min(Math.max(30.0F, SMALLEST / extent), tall * 0.8F / extent));
			float up = untold(entry) ? (SPREAD - model.getBbHeight()) / 2.0F : 0.0625F;
			int side = untold(entry) ? 0 : 14;
			InventoryScreen.extractEntityInInventoryFollowsMouse(g, px + side, y + MODEL_TOP, px + 128 - side, y + MODEL_BOTTOM, size, up, mouseX, mouseY, model);
		}
		if (dulls(entry)) {
			// a whetstone in the corner of its picture: bring one
			g.fakeItem(new ItemStack(MistinnItems.WHETSTONE), px + HARD_X, y + MODEL_TOP);
			if (HunterGuideScreen.inside(mouseX, mouseY, px + HARD_X, y + MODEL_TOP, 16, 16)) {
				g.setTooltipForNextFrame(font, Component.translatable("gui.mistinn.bestiary.hard"), mouseX, mouseY);
			}
		}
		int ty = words(font, g, px, y + TEXT_TOP, Component.translatable(key(entry, "desc")), HunterGuideScreen.INK);
		if (untold(entry)) {
			ty = words(font, g, px, ty, Component.translatable("bestiary.mistinn.firstborn.desc"), HunterGuideScreen.FADED);
			for (String part : new String[] {"where", "weak", "tell"}) {
				ty = words(font, g, px, ty, Component.translatable("gui.mistinn.bestiary." + part, Component.translatable("gui.mistinn.bestiary.nothing")), HunterGuideScreen.INK);
			}
			return;
		}
		if (!two) {
			lore(font, g, px, ty, entry, record, kills);
		}
	}

	/** A creature's weakness and its tell, as much of them as is known, from {@code ty} down. */
	private static void lore(final Font font, final GuiGraphicsExtractor g, final int px, final int ty, final Bestiary.Entry entry,
		final Bestiary.Record record, final int kills) {
		int at = ty;
		Component weak = Bestiary.knows(record, entry, Bestiary.Detail.WEAK) ? Component.translatable(key(entry, "weak"))
			: Component.translatable("gui.mistinn.bestiary.locked.weak");
		at = words(font, g, px, at, Component.translatable("gui.mistinn.bestiary.weak", weak), HunterGuideScreen.INK);
		int needed = (entry.great() ? 1 : Bestiary.TELL_KILLS) - Math.max(0, kills);
		Component tell = Bestiary.knows(record, entry, Bestiary.Detail.TELL) ? Component.translatable(key(entry, "tell"))
			: Component.translatable("gui.mistinn.bestiary.locked.tell", needed);
		words(font, g, px, at, Component.translatable("gui.mistinn.bestiary.tell", tell), HunterGuideScreen.INK);
	}

	/** Words wrapped to the page from {@code ty} down; returns where the next words start. */
	private static int words(final Font font, final GuiGraphicsExtractor g, final int px, final int ty, final Component text, final int colour) {
		int at = ty;
		for (FormattedCharSequence row : font.split(text, HunterGuideScreen.PAGE_WIDTH)) {
			g.text(font, row, px, at, colour, false);
			at += 10;
		}
		return at;
	}

	/** Lets go of the creatures made to be drawn, and of the world they were made in. */
	public static void forget() {
		MODELS.clear();
		modelsLevel = null;
	}

	/** A still creature of this kind to draw, or null when one cannot be made here. */
	private static @Nullable LivingEntity model(final Bestiary.Entry entry) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null) {
			return null;
		}
		if (modelsLevel != mc.level) {
			MODELS.clear();
			modelsLevel = mc.level;
		}
		if (!MODELS.containsKey(entry.type())) {
			LivingEntity made = null;
			try {
				Entity entity = entry.type().create(mc.level, EntitySpawnReason.LOAD);
				if (entity instanceof LivingEntity living) {
					// never added to the level: an id of its own, below any the level hands out, for the renderer to read
					living.setId(MODEL_IDS - (untold(entry) ? Bestiary.ENTRIES.size() + Bestiary.FIRSTBORN.indexOf(entry) : Bestiary.ENTRIES.indexOf(entry)));
					if (living instanceof life.shizune.mistinn.shore.RimeHermit hermit) {
						// drawn up out of the ground, not as it lies dug in
						hermit.emerge();
					}
					if (living instanceof LivingBeast beast) {
						// these go by how their own body lies and not by where they are told to look: half round, so that there is more to be seen of them than a face
						beast.settle(beast.position(), TURNED);
					}
					made = living;
				}
			} catch (RuntimeException e) {
				Mistinn.LOGGER.warn("The guide could not make a {} to draw", entry.id(), e);
			}
			MODELS.put(entry.type(), made);
		}
		return MODELS.get(entry.type());
	}
}
