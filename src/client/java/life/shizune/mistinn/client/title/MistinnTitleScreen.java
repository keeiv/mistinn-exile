package life.shizune.mistinn.client.title;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.client.title.portrait.Portrait;
import life.shizune.mistinn.client.title.portrait.Portraits;
import life.shizune.mistinn.edition.Edition;
import life.shizune.mistinn.net.Mnp;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.CommonButtons;
import net.minecraft.client.gui.components.LogoRenderer;
import net.minecraft.client.gui.components.PlainTextButton;
import net.minecraft.client.gui.screens.CreditsAndAttributionScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.multiplayer.SafetyScreen;
import net.minecraft.client.gui.screens.options.AccessibilityOptionsScreen;
import net.minecraft.client.gui.screens.options.LanguageSelectScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import org.joml.Matrix3x2f;
import org.joml.Vector2f;

/**
 * The title screen of 霧宿：追放, laid out as a game's home screen. Behind everything, Rust Anchor Station's deck with a
 * hunter on it ({@link TerminalBackdrop}), its layers moving with the pointer. On the right the station's terminal: a
 * cluster of thick paper tiles turned into the screen, the way in largest, each tile with its name, its English and a
 * faint drawing of what it opens ({@link TerminalTile}); the cluster leans and drifts with the pointer too. On the
 * left the hunter's tag: a ring round the edition's bell, the player's name, the edition and the version, and a voice
 * box with the line of the day (or the hunter's own line, when their picture has one). Along the top a thin bar: the language and accessibility buttons and where this is on
 * the left, the date and time, the edition and the version on the right. The edition sets the light of the scene and
 * the accent everything takes: the gilded edition's warm gold, the frostsilver edition's ice blue.
 *
 * <p>It is a {@link TitleScreen} (other mods and the game test look for one) that keeps none of the vanilla parts: no
 * panorama, logo, splash or buttons, only the version line.
 */
public class MistinnTitleScreen extends TitleScreen {
	private static final Identifier WORDMARK_ZH = tex("wordmark_zh");
	private static final Identifier WORDMARK_EN = tex("wordmark_en");
	/** The frostsilver edition's wordmark: the same, its bell in silver. */
	private static final Identifier WORDMARK_ZH_SILVER = tex("wordmark_zh_silver");
	private static final Identifier WORDMARK_EN_SILVER = tex("wordmark_en_silver");
	/** Each edition's accent: the gilded edition's gold, the frostsilver edition's ice. */
	private static final int GILDED = 0xE8A93A;
	private static final int FROSTSILVER = 0x6FC3E8;
	private static final int WORDMARK_ZH_W = 516;
	private static final int WORDMARK_EN_W = 612;
	private static final int WORDMARK_H = 120;
	/** Where the bell sits in the wordmark, for the ring on the hunter's tag. */
	private static final int BELL_U = 12;
	private static final int BELL_V = 6;
	private static final int BELL_SIZE = 114;
	private static final int SPLASH_COUNT = 50;
	private static final float FADE_SECONDS = 1.6F;
	/** The top bar's height, and the margin round the edges. */
	private static final int BAR = 22;
	private static final int EDGE = 12;
	/** How far the cluster leans into the screen (its right side higher), and how much more or less with the pointer. */
	private static final float LEAN = -0.12F;
	private static final float LEAN_POINTER = 0.035F;
	private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("yyyy/MM/dd HH:mm");

	private final long opened = System.nanoTime();
	private final TerminalBackdrop backdrop = new TerminalBackdrop();
	private final List<TerminalTile> tiles = new ArrayList<>();
	/** One line for this visit, so resizing or going back from options does not reroll it. */
	private final Component daily = Component.translatable("title.mistinn.splash." + (RandomSource.create().nextInt(SPLASH_COUNT) + 1));
	/** The hunter standing in the scene this visit: the station's own, or the player's picture. */
	private Portrait hunter = Portraits.forVisit();
	private Component splash = this.daily;
	/** The cluster's turn into the screen, and its inverse, as last drawn. */
	private final Matrix3x2f cluster = new Matrix3x2f();
	private final Matrix3x2f inverse = new Matrix3x2f();
	private int mouseX;
	private int mouseY;
	/** The pointer's offset from the middle, -1 to 1, eased so the scene follows it softly. */
	private float pointerX;
	private float pointerY;
	private long last = System.nanoTime();
	/** Where the cluster stands on the screen, and its width in its own space. */
	private int clusterX;
	private int clusterY;
	private int clusterW;

	public MistinnTitleScreen() {
		super(false, new NoLogo());
	}

	/** The vanilla logo is replaced by the mod's wordmark. */
	private static final class NoLogo extends LogoRenderer {
		NoLogo() {
			super(true);
		}

		@Override
		public void extractRenderState(final GuiGraphicsExtractor graphics, final int width, final float alpha) {
		}
	}

	private static Identifier tex(final String name) {
		return Mistinn.id("textures/gui/title/" + name + ".png");
	}

	private static Identifier icon(final String name) {
		return Mistinn.id("textures/gui/title/terminal/icon_" + name + ".png");
	}

	private static boolean silver() {
		return Edition.build() == Edition.SILVER;
	}

	/** The accent of the edition this build is, as 0xRRGGBB. */
	private static int accent() {
		return silver() ? FROSTSILVER : GILDED;
	}

	/** Where a tile's point (in the cluster's own space) is seen on the screen, as last drawn (for tests). */
	public Vector2f onScreen(final TerminalTile tile, final float dx, final float dy) {
		return this.cluster.transformPosition(tile.getX() + dx, tile.getY() + dy, new Vector2f());
	}

	/** The tiles of the terminal (for tests). */
	public List<TerminalTile> tiles() {
		return List.copyOf(this.tiles);
	}

	/** Where a point of the screen falls in the cluster's own space, as last drawn. */
	private Vector2f toLocal(final double x, final double y) {
		return this.inverse.transformPosition((float) x, (float) y, new Vector2f());
	}

	/** The hunter, read again on coming back from the portrait screen: the chosen one, or this visit's turn while it is still there. */
	private void readHunter() {
		String file = this.hunter.file();
		if (Portraits.rotation() == Portraits.Rotation.FIXED || file != null && !Portraits.files().contains(file)) {
			this.hunter = Portraits.chosen();
		} else {
			this.hunter = file == null ? Portrait.station() : Portrait.of(file);
		}
		this.splash = this.hunter.line().isBlank() ? this.daily : Component.literal(this.hunter.line());
	}

	/** The hunter standing in the scene (for tests). */
	public Portrait hunter() {
		return this.hunter;
	}

	@Override
	protected void init() {
		this.readHunter();
		// again after coming back from another screen, which stopped it
		// the shore's bell, rung between the menu's pieces rather than over them
		life.shizune.mistinn.client.music.MenuMusic.ring();
		this.tiles.clear();
		int accent = accent();
		boolean mods = FabricLoader.getInstance().isModLoaded("modmenu");
		TerminalTile.Space space = this::toLocal;

		// the cluster's own space: its width and rows, fitted to the screen's height
		this.clusterW = Mth.clamp(this.width * 47 / 100, 230, 340);
		int gap = 6;
		// the turn lifts the cluster's right end and drops its left end by this much, the pointer's drift included
		int slack = Mth.ceil((-LEAN + LEAN_POINTER) * this.clusterW * 0.5F) + 4;
		this.clusterX = this.width - this.clusterW - EDGE - 6;
		this.clusterY = BAR + 10 + slack;
		// room down to the version line, less the tiles' shadow
		int room = this.height - 14 - 8 - slack - this.clusterY;
		int first = Mth.clamp(Math.round(room * 0.36F), 44, 110);
		int row = Mth.clamp((room - first - 2 * gap) / 2, 28, 74);
		int w = this.clusterW;
		int bigW = Math.round(w * 0.62F);
		int y = 0;
		this.add(new TerminalTile(0, y, bigW, first, "01", Component.translatable("menu.singleplayer"), "OPERATION", TerminalTile.Kind.LARGE, accent,
			icon("singleplayer"), null, space, () -> this.minecraft.gui.setScreen(new SelectWorldScreen(this))));
		this.add(new TerminalTile(bigW + gap, y, w - bigW - gap, first, "02", Component.translatable("menu.mistinn.world_map"), "WORLD MAP",
			TerminalTile.Kind.PICTURE, accent, null, TerminalBackdrop.far(silver()), space,
			() -> this.minecraft.gui.setScreen(new life.shizune.mistinn.client.worldmap.WorldMapScreen(this))));
		y += first + gap;
		int half = (w - gap) / 2;
		TerminalTile multiplayer = this.add(new TerminalTile(0, y, half, row, "03", Component.translatable("menu.multiplayer"), "MULTIPLAYER",
			TerminalTile.Kind.PLAIN, accent, icon("multiplayer"), null, space, () -> {
				Screen screen = this.minecraft.options.skipMultiplayerWarning ? new JoinMultiplayerScreen(this) : new SafetyScreen(this);
				this.minecraft.gui.setScreen(screen);
			}));
		multiplayer.active = this.minecraft.allowsMultiplayer();
		this.add(new TerminalTile(half + gap, y, w - half - gap, row, "04", Component.translatable("menu.mistinn.settings"), "MISTINN SETTINGS",
			TerminalTile.Kind.PLAIN, accent, icon("settings"), null, space, () -> this.minecraft.gui.setScreen(new MistinnSettingsScreen(this))));
		y += row + gap;
		if (mods) {
			int third = (w - 2 * gap) / 3;
			this.add(new TerminalTile(0, y, third, row, "05", Component.translatable("menu.options"), "OPTIONS", TerminalTile.Kind.ACCENT, accent,
				icon("options"), null, space, () -> this.minecraft.gui.setScreen(new OptionsScreen(this, this.minecraft.options))));
			this.add(new TerminalTile(third + gap, y, third, row, "06", Component.translatable("menu.mistinn.mods"), "MODS", TerminalTile.Kind.PLAIN, accent,
				icon("options"), null, space, this::openModMenu));
			this.add(new TerminalTile(2 * (third + gap), y, w - 2 * (third + gap), row, "07", Component.translatable("menu.quit"), "QUIT",
				TerminalTile.Kind.PLAIN, accent, icon("quit"), null, space, () -> this.minecraft.stop()));
		} else {
			int optionsW = Math.round(w * 0.55F);
			this.add(new TerminalTile(0, y, optionsW, row, "05", Component.translatable("menu.options"), "OPTIONS", TerminalTile.Kind.ACCENT, accent,
				icon("options"), null, space, () -> this.minecraft.gui.setScreen(new OptionsScreen(this, this.minecraft.options))));
			this.add(new TerminalTile(optionsW + gap, y, w - optionsW - gap, row, "06", Component.translatable("menu.quit"), "QUIT", TerminalTile.Kind.PLAIN,
				accent, icon("quit"), null, space, () -> this.minecraft.stop()));
		}

		// the language and accessibility buttons at the left end of the top bar
		this.addRenderableWidget(CommonButtons.language(20, b -> this.minecraft.gui.setScreen(new LanguageSelectScreen(this, this.minecraft.options, this.minecraft.getLanguageManager())), true))
			.setPosition(EDGE, 1);
		this.addRenderableWidget(CommonButtons.accessibility(20, b -> this.minecraft.gui.setScreen(new AccessibilityOptionsScreen(this, this.minecraft.options)), true))
			.setPosition(EDGE + 24, 1);
		Component credits = Component.translatable("title.credits");
		int creditsWidth = this.font.width(credits);
		this.addRenderableWidget(new PlainTextButton(this.width - creditsWidth - 4, this.height - 10, creditsWidth, 10, credits,
			b -> this.minecraft.gui.setScreen(new CreditsAndAttributionScreen(this)), this.font));
		this.lean();
	}

	/** The tiles answer to the pointer and the keys; the screen draws them itself, inside the cluster's turn. */
	private TerminalTile add(final TerminalTile tile) {
		this.tiles.add(tile);
		return this.addWidget(tile);
	}

	/** Mod Menu's list, opened without a compile-time dependency on it. */
	private void openModMenu() {
		try {
			Class<?> screen = Class.forName("com.terraformersmc.modmenu.gui.ModsScreen");
			this.minecraft.gui.setScreen((Screen) screen.getConstructor(Screen.class).newInstance(this));
		} catch (ReflectiveOperationException | ClassCastException e) {
			Mistinn.LOGGER.warn("Could not open the mod list", e);
		}
	}

	/** Sets the cluster's turn for the pointer as it is now: placed, drifted against the scene, and leant into the screen. */
	private void lean() {
		float k = LEAN + LEAN_POINTER * this.pointerX;
		float dx = this.pointerX * 5.0F;
		float dy = this.pointerY * 4.0F - k * this.clusterW * 0.5F;
		this.cluster.identity().translate(this.clusterX + dx, this.clusterY + dy).mul(new Matrix3x2f(1.0F, k, 0.0F, 1.0F, 0.0F, 0.0F));
		this.cluster.invert(this.inverse);
	}

	// ── Drawing ────────────────────────────────────────────────────

	/** Vanilla draws its panorama here; the station's scene is drawn instead. */
	@Override
	protected void extractPanorama(final GuiGraphicsExtractor g, final float a) {
		long now = System.nanoTime();
		float dt = Math.min(0.1F, (now - this.last) / 1.0E9F);
		this.last = now;
		float targetX = Mth.clamp((this.mouseX - this.width / 2.0F) / (this.width / 2.0F), -1.0F, 1.0F);
		float targetY = Mth.clamp((this.mouseY - this.height / 2.0F) / (this.height / 2.0F), -1.0F, 1.0F);
		this.pointerX += (targetX - this.pointerX) * Math.min(1.0F, dt * 4.0F);
		this.pointerY += (targetY - this.pointerY) * Math.min(1.0F, dt * 4.0F);
		this.backdrop.draw(g, this.width, this.height, this.pointerX, this.pointerY, (now - this.opened) / 1.0E9F, silver(), this.hunter);
		// shade along the top and the bottom, so the words read over the scene
		g.fillGradient(0, 0, this.width, 60, 0xA0080A0E, 0x00080A0E);
		g.fillGradient(0, this.height - 50, this.width, this.height, 0x00080A0E, 0xA0080A0E);
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float a) {
		this.mouseX = mouseX;
		this.mouseY = mouseY;
		this.lean();
		super.extractRenderState(g, mouseX, mouseY, a);
		int accent = accent();
		float elapsed = (System.nanoTime() - this.opened) / 1.0E9F;

		// the terminal, turned into the screen
		g.pose().pushMatrix();
		g.pose().mul(this.cluster);
		for (TerminalTile tile : this.tiles) {
			tile.draw(g, mouseX, mouseY);
		}
		g.pose().popMatrix();

		this.bar(g, accent);
		this.tag(g, accent, elapsed);

		// the screen comes up out of the dark
		float fade = 1.0F - Math.min(1.0F, elapsed / FADE_SECONDS);
		if (fade > 0.0F) {
			g.fill(0, 0, this.width, this.height, (int) (fade * fade * 255) << 24);
		}
	}

	/** The top bar: where this is, then the date and time, the edition and the version on the right. */
	private void bar(final GuiGraphicsExtractor g, final int accent) {
		g.fill(0, BAR - 1, this.width, BAR, 0x30FFFFFF);
		g.fill(EDGE + 50, 9, EDGE + 52, 13, 0xFF000000 | accent);
		String right = LocalDateTime.now().format(CLOCK) + "   v" + Mnp.modVersion();
		int rightX = this.width - EDGE - this.font.width(right);
		g.text(this.font, right, rightX, 7, 0xFFE8E4DA, true);
		Component edition = Component.translatable("edition.mistinn." + Edition.build().key());
		int chipW = this.font.width(edition) + 12;
		int chipX = rightX - 10 - chipW;
		g.text(this.font, life.shizune.mistinn.client.look.StationLook.fitted(this.font, "RUST ANCHOR STATION // FOG SHORE TERMINAL", chipX - 10 - EDGE - 58), EDGE + 58, 7, 0xFFC8C4BA, true);
		// a chip in the accent, its left end cut on the slant
		for (int i = 0; i < 12; i++) {
			g.fill(chipX - i / 3, 5 + i, chipX + chipW, 6 + i, 0xFF000000 | accent);
		}
		g.text(this.font, edition, chipX + 5, 7, 0xFF101216, false);
	}

	/** The hunter's tag on the left: the wordmark, a ring round the edition's bell, the player and the edition, and the voice box. */
	private void tag(final GuiGraphicsExtractor g, final int accent, final float elapsed) {
		boolean silver = silver();
		boolean english = this.minecraft.getLanguageManager().getSelected().startsWith("en");
		int x = EDGE + 6;
		// the wordmark, small, under the bar
		int textureWidth = english ? WORDMARK_EN_W : WORDMARK_ZH_W;
		float markScale = Math.min(170, this.clusterX * 0.45F) / WORDMARK_ZH_W;
		int markW = Math.round(textureWidth * markScale);
		int markH = Math.round(WORDMARK_H * markScale);
		Identifier mark = silver ? (english ? WORDMARK_EN_SILVER : WORDMARK_ZH_SILVER) : (english ? WORDMARK_EN : WORDMARK_ZH);
		g.blit(RenderPipelines.GUI_TEXTURED, mark, x - 2, BAR + 8, 0.0F, 0.0F, markW, markH, textureWidth, WORDMARK_H, textureWidth, WORDMARK_H);

		// the ring round the bell, its arc in the accent turning slowly
		int cx = x + 26;
		int cy = this.height - 118;
		int r = 22;
		float turn = elapsed * 0.4F;
		g.fill(cx - r + 3, cy - r + 3, cx + r - 2, cy + r - 2, 0x80080A0E);
		for (int i = 0; i < 120; i++) {
			float angle = i / 120.0F * Mth.TWO_PI;
			int px = cx + Math.round(Mth.cos(angle) * r);
			int py = cy + Math.round(Mth.sin(angle) * r);
			float along = (angle - turn) % Mth.TWO_PI;
			if (along < 0) {
				along += Mth.TWO_PI;
			}
			boolean lit = along < Mth.TWO_PI * 0.72F;
			g.fill(px, py, px + 2, py + 2, lit ? 0xFF000000 | accent : 0x50FFFFFF);
		}
		int bell = 26;
		Identifier bellTexture = silver ? WORDMARK_ZH_SILVER : WORDMARK_ZH;
		g.blit(RenderPipelines.GUI_TEXTURED, bellTexture, cx - bell / 2, cy - bell / 2, BELL_U, BELL_V, bell, bell, BELL_SIZE, BELL_SIZE, WORDMARK_ZH_W,
			WORDMARK_H);

		// the player and the edition beside the ring
		int tx = cx + r + 10;
		String name = this.minecraft.getUser().getName();
		g.pose().pushMatrix();
		g.pose().translate(tx, cy - 16);
		g.pose().scale(2.0F, 2.0F);
		g.text(this.font, name, 0, 0, 0xFFFFFFFF, true);
		g.pose().popMatrix();
		Component edition = Component.translatable("edition.mistinn." + Edition.build().key());
		g.text(this.font, edition, tx, cy + 5, 0xFF000000 | accent, true);
		g.text(this.font, (silver ? "FROSTSILVER" : "GILDED") + " EDITION", tx + this.font.width(edition) + 6, cy + 5, 0xFFA8A49A, true);

		// the voice box under it: the line of the day, as a voice line
		int boxW = Math.max(150, Math.min(230, this.clusterX - x - 30));
		List<FormattedCharSequence> lines = this.font.split(this.splash, boxW - 16);
		int boxY = cy + r + 18;
		int boxH = 14 + lines.size() * 10;
		g.fill(x, boxY, x + boxW, boxY + boxH, 0x90080A0E);
		g.fill(x, boxY, x + 34, boxY + 1, 0xFF000000 | accent);
		g.text(this.font, "VOICE", x + 2, boxY - 10, 0xFF000000 | accent, true);
		int alpha = Math.round(210.0F + 40.0F * Mth.sin(elapsed * 1.55F));
		int ly = boxY + 7;
		for (FormattedCharSequence line : lines) {
			g.text(this.font, line, x + 8, ly, alpha << 24 | 0xF0E8D8, false);
			ly += 10;
		}
	}
}
