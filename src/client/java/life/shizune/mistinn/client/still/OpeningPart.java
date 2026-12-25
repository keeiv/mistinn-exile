package life.shizune.mistinn.client.still;

import java.util.List;
import life.shizune.mistinn.achievement.Achievement;
import life.shizune.mistinn.achievement.AchievementService;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.registry.MistinnSounds;
import life.shizune.mistinn.still.StillGround;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix3x2fStack;
import org.jspecify.annotations.Nullable;

/**
 * It begins on the hunter's own screen. The achievements open by themselves and turn to the one without a name; its
 * words are typed out, and go wrong; a hand knocks the box off the page. Then the chat opens by itself, and a command is
 * tried in it that names a place there is none of, until it is allowed. The interface gathers itself together, and the
 * world goes out.
 */
final class OpeningPart extends StillPart {
	private static final Identifier BOX = Identifier.withDefaultNamespace("advancements/box_obtained");
	private static final Identifier WORDS = Identifier.withDefaultNamespace("advancements/title_box");
	private static final Identifier FRAME = Identifier.withDefaultNamespace("advancements/task_frame_obtained");
	private static final int TURNS = 34;
	private static final int BOXED = 56;
	private static final int TYPES = 78;
	private static final int BOX_WIDTH = 200;
	private static final int LINE = 9;
	/** Ticks after the last word: the noise, the hand behind the box, the blow, and the page gone. */
	private static final int NOISE = 16;
	private static final int RAISED = 44;
	private static final int BLOW = 66;
	private static final int SHUTS = 92;
	/** Ticks the chat stays empty, and between one try and the next. */
	private static final int EMPTY = 24;
	private static final int WAITS = 26;
	/** The chat gone, the interface gathers, and the dark comes. */
	private static final int GATHERS = 80;
	private static final int STANDS = 34;
	private static final int DARKENS = 16;

	private static final String PLACE = StillGround.KEY.identifier().toString();
	private static final String BEFORE = "/execute in " + PLACE + " run tp ";
	private static final String AFTER = " ~ ~ ~";

	private final String words = Component.translatable(Achievement.STILL.descriptionKey()).getString();
	private final int[] typedAt = new int[this.words.length() + 1];
	private final int said;
	private final int chat;
	private final String name;
	private final int second;
	private final int third;
	private final int entered;
	private final int whole;
	private final StillPointer pointer;
	private @Nullable StillScreen screen;
	private boolean struck;

	OpeningPart() {
		Minecraft mc = Minecraft.getInstance();
		this.name = mc.player == null ? "@s" : mc.player.getGameProfile().name();
		int at = TYPES;
		for (int i = 0; i < this.words.length(); i++) {
			char c = this.words.charAt(i);
			this.typedAt[i] = at;
			// slower as it goes on, and a breath at the end of each sentence
			at += c == '。' || c == '.' ? 14 : c == '，' || c == ',' || c == '、' ? 6 : c < 0x250 ? 1 : 2;
		}
		this.typedAt[this.words.length()] = at;
		this.said = at;
		this.chat = this.said + SHUTS + EMPTY;
		int length = BEFORE.length() + 2 + AFTER.length();
		this.second = this.chat + length + 8 + WAITS;
		this.third = this.second + length / 3 + 6 + WAITS;
		// typed once more, the two letters that stand for whoever types it rubbed out, and a name put there
		this.entered = this.third + length / 3 + 20 + this.name.length() * 5 + 30;
		this.whole = this.entered + 14;
		this.pointer = new StillPointer(mc.getWindow().getGuiScaledWidth() * 0.5F, mc.getWindow().getGuiScaledHeight() * 0.62F);
	}

	/** Whether the blow has fallen: from here on it counts as seen. */
	boolean struck() {
		return this.struck;
	}

	@Override
	int length() {
		return this.whole + GATHERS + STANDS + DARKENS;
	}

	@Override
	boolean bare() {
		return this.screen == null && StillHud.gathered > 0.0F;
	}

	@Override
	boolean pauses() {
		return false;
	}

	@Override
	void begin(final Minecraft mc) {
		if (mc.getConnection() == null) {
			return;
		}
		this.screen = new StillScreen(new AdvancementsScreen(mc.getConnection().getAdvancements()));
		mc.gui.setScreen(this.screen);
		StillClient.sound(MistinnSounds.STILL_OPEN, 1.0F, 1.0F);
		StillClient.sound(MistinnSounds.STILL_HUM, 0.5F, 1.0F);
	}

	@Override
	void end(final Minecraft mc) {
		if (mc.gui.screen() == this.screen && this.screen != null) {
			mc.gui.setScreen(null);
		}
		this.screen = null;
	}

	@Override
	void tick(final Minecraft mc, final int t) {
		boolean typing = t > TYPES && t < this.whole;
		// not in the way of the blow, nor once the last of it is typed
		boolean free = typing && (t < this.said - 10 || t > this.chat) && t < this.entered - 50;
		if (this.screen != null) {
			this.pointer.tick(free);
		}
		if (t == TURNS && mc.getConnection() != null) {
			AdvancementHolder tab = mc.getConnection().getAdvancements().get(AchievementService.SHORE_TAB);
			if (tab != null) {
				mc.getConnection().getAdvancements().setSelectedTab(tab, true);
			}
			StillClient.sound(MistinnSounds.STILL_KEY, 0.8F, 0.6F);
		}
		if (t == BOXED) {
			StillClient.sound(MistinnSounds.STILL_KEY, 0.8F, 0.5F);
		}
		for (int i = 0; i < this.words.length(); i++) {
			if (this.typedAt[i] == t && !Character.isWhitespace(this.words.charAt(i))) {
				StillClient.sound(MistinnSounds.STILL_KEY, 0.55F, 0.92F + Track.chance(i) * 0.16F);
			}
		}
		if (t == this.said + NOISE) {
			StillClient.sound(MistinnSounds.STILL_GLITCH, 0.8F, 1.0F);
		}
		int blow = this.said + BLOW;
		if (t == blow - 4) {
			StillClient.sound(MistinnSounds.STILL_SLAP, 1.0F, 1.0F);
		}
		if (t >= blow) {
			this.struck = true;
		}
		if (t == this.said + SHUTS && this.screen != null) {
			this.screen.shut();
			StillClient.sound(MistinnSounds.STILL_OPEN, 0.7F, 0.7F);
		}
		this.keys(t);
		if (t == this.whole && this.screen != null) {
			mc.gui.setScreen(null);
			this.screen = null;
			if (mc.player != null) {
				StillHud.take(mc.player);
			}
			StillClient.sound(MistinnSounds.STILL_RISE, 0.6F, 1.0F);
		}
		if (t >= this.whole) {
			StillHud.gathered = Math.max(0.001F, Track.part(t, this.whole, this.whole + GATHERS));
			StillInput.taken();
		}
	}

	private void keys(final int t) {
		String now = this.typed(t);
		if (now != null && !now.equals(this.typed(t - 1)) && !now.isEmpty()) {
			StillClient.sound(MistinnSounds.STILL_KEY, 0.5F, 0.94F + Track.chance(t) * 0.12F);
		}
		if (t == this.second - WAITS || t == this.third - WAITS || t == this.entered) {
			StillClient.sound(MistinnSounds.STILL_KEY, 0.9F, 0.7F);
		}
	}

	/** What is in the chat's line at this tick; null while the chat is not open. */
	private @Nullable String typed(final int t) {
		if (t < this.chat - 10 || t >= this.whole) {
			return null;
		}
		String line = BEFORE + "@s" + AFTER;
		if (t < this.second - WAITS) {
			return line.substring(0, Mth.clamp(t - this.chat, 0, line.length()));
		}
		if (t < this.second) {
			return "";
		}
		if (t < this.third - WAITS) {
			return line.substring(0, Mth.clamp((t - this.second) * 3, 0, line.length()));
		}
		if (t < this.third) {
			return "";
		}
		if (t >= this.entered) {
			return "";
		}
		int in = t - this.third;
		int whole = line.length() / 3 + 1;
		if (in < whole + 12) {
			return line.substring(0, Mth.clamp(in * 3, 0, line.length()));
		}
		if (in < whole + 18) {
			return BEFORE + "@".substring(0, in < whole + 15 ? 1 : 0) + AFTER;
		}
		return BEFORE + this.name.substring(0, Mth.clamp((in - whole - 18) / 4, 0, this.name.length())) + AFTER;
	}

	@Override
	void over(final GuiGraphicsExtractor g, final float t) {
		float partial = t - (int) t;
		if (t >= BOXED && t < this.said + SHUTS) {
			this.box(g, t);
		}
		String line = this.typed((int) t);
		if (line != null) {
			this.chat(g, line, (int) t);
		}
		if (this.screen != null) {
			this.pointer.draw(g, partial);
		}
		if (this.screen != null) {
			this.hand(g, t);
		}
		if (StillHud.gathered > 0.0F) {
			StillHud.draw(g, partial);
		}
		float dark = Track.part(t, this.length() - DARKENS, this.length() - 2);
		if (dark > 0.0F) {
			g.fill(0, 0, g.guiWidth(), g.guiHeight(), (int) (dark * 255.0F) << 24);
		}
	}

	/** The one without a name, opened in the middle of the page as if a pointer lay on it. */
	private void box(final GuiGraphicsExtractor g, final float t) {
		Font font = Minecraft.getInstance().font;
		List<FormattedCharSequence> lines = font.split(Component.literal(this.shown(t)), BOX_WIDTH - 10);
		int tall = font.split(Component.literal(this.words), BOX_WIDTH - 10).size() * LINE + 6;
		float open = Track.ease(Track.part(t, BOXED, BOXED + 8));
		g.fill(0, 0, g.guiWidth(), g.guiHeight(), (int) (open * 0x90) << 24);
		Matrix3x2fStack pose = g.pose();
		pose.pushMatrix();
		float jolt = t > this.said + NOISE && t < this.said + RAISED ? (Track.chance((int) t) - 0.5F) * 5.0F : 0.0F;
		// off the page, up and over, turning; and for a moment it is pressed together where it was struck
		float off = Math.max(0.0F, t - this.said - BLOW);
		float pressed = off > 0.0F ? 0.2F * Math.max(0.0F, 1.0F - off / 2.5F) : 0.0F;
		pose.translate(g.guiWidth() / 2.0F - off * 46.0F + jolt, g.guiHeight() / 2.0F - off * 11.0F + off * off * 2.0F);
		pose.rotate(-0.05F * off - 0.045F * off * off);
		pose.scale(1.0F - pressed, 1.0F + pressed * 0.5F);
		int left = -BOX_WIDTH / 2;
		int top = -(26 + tall) / 2;
		int wide = Math.max(30, Math.round(BOX_WIDTH * open));
		g.blitSprite(RenderPipelines.GUI_TEXTURED, WORDS, left, top, wide, 26 + Math.round(tall * open));
		g.blitSprite(RenderPipelines.GUI_TEXTURED, BOX, left, top, wide, 26);
		g.blitSprite(RenderPipelines.GUI_TEXTURED, FRAME, left + 3, top, 26, 26);
		g.fakeItem(new ItemStack(MistinnItems.HUNTER_TAG), left + 8, top + 5);
		if (open >= 1.0F) {
			for (int i = 0; i < lines.size(); i++) {
				g.text(font, lines.get(i), left + 5, top + 26 + i * LINE, 0xFF55FF55);
			}
		}
		pose.popMatrix();
	}

	/** The words so far; then letters of them going wrong, more and more. */
	private String shown(final float t) {
		int many = 0;
		while (many < this.words.length() && this.typedAt[many] <= t) {
			many++;
		}
		float wrong = Track.part(t, this.said + NOISE, this.said + RAISED);
		if (wrong <= 0.0F) {
			return this.words.substring(0, many) + ((int) t / 6 % 2 == 0 ? "_" : "");
		}
		StringBuilder out = new StringBuilder();
		String noise = "▓▒░█#%&/\\<>=+";
		for (int i = 0; i < this.words.length(); i++) {
			// changed three times a second at the most, so that nothing flashes
			boolean bad = Track.chance(i * 13) < wrong;
			out.append(bad ? noise.charAt((int) (Track.chance(i * 31 + (int) t / 7) * noise.length())) : this.words.charAt(i));
		}
		return out.toString();
	}

	private void hand(final GuiGraphicsExtractor g, final float t) {
		float raised = this.said + RAISED;
		float blow = this.said + BLOW;
		float x = g.guiWidth() / 2.0F;
		float y = g.guiHeight() / 2.0F;
		float scale = Math.max(1.0F, g.guiHeight() / 200.0F);
		float away = g.guiWidth() / 2.0F + 100.0F * scale;
		if (t < raised || t > blow + 20) {
			return;
		}
		// its fingers are never still
		float stirs = t * 0.55F % StillHands.WIDE;
		if (t < blow - 3) {
			// in without hurry, a little too far, and it has a look; then it is drawn back and spread before it strikes
			float in = Track.part(t, raised, raised + 12);
			float far = 1.0F - (float) Math.pow(1.0F - in, 3.0);
			float over = 12.0F * Mth.sin(in * Mth.PI) * in;
			float back = Track.ease(Track.part(t, blow - 9, blow - 4));
			StillHands.OPEN.draw(g, back > 0.1F ? StillHands.WIDE + back * 3.9F : stirs, x + 130.0F + away * (1.0F - far) - over + back * 66.0F, y - 6.0F - 16.0F * (1.0F - far) - back * 22.0F, scale);
		} else if (t < blow) {
			// quicker and quicker, with the fingers behind the palm
			float down = Track.part(t, blow - 3, blow);
			StillHands.SLAP.draw(g, down * 1.6F, Mth.lerp(down * down, x + 196.0F, x + 96.0F), y - 28.0F * (1.0F - down * down), scale);
		} else if (t < blow + 7) {
			// through where it was, and further than it needed to
			float on = Track.part(t, blow, blow + 7);
			StillHands.SLAP.draw(g, 1.6F + on * 4.0F, x + 96.0F - 300.0F * (1.0F - (1.0F - on) * (1.0F - on)), y + 18.0F * Mth.sin(on * 2.2F), scale);
		} else {
			float back = Track.part(t, blow + 7, blow + 20);
			StillHands.OPEN.draw(g, stirs, x - 204.0F + (away + 204.0F) * back * back, y + 14.0F - 10.0F * back, scale);
		}
	}

	/** The chat as the game draws it, with nobody at the keys. */
	private void chat(final GuiGraphicsExtractor g, final String line, final int t) {
		Font font = Minecraft.getInstance().font;
		int h = g.guiHeight();
		g.fill(2, h - 14, g.guiWidth() - 2, h - 2, 0x80000000);
		g.text(font, line + (t / 6 % 2 == 0 ? "_" : ""), 4, h - 12, 0xFFE0E0E0);
		int tries = t >= this.third - WAITS + 4 ? 2 : t >= this.second - WAITS + 4 ? 1 : 0;
		Component refused = Component.translatable("argument.dimension.invalid", PLACE);
		for (int i = 0; i < tries; i++) {
			int y = h - 40 - i * LINE;
			g.fill(0, y - LINE, 328, y, 0x80000000);
			g.text(font, refused, 4, y - LINE + 1, 0xFFFF5555);
		}
	}
}
