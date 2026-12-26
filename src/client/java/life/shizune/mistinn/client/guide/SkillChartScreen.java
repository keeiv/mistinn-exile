package life.shizune.mistinn.client.guide;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.client.team.RescueClient;
import life.shizune.mistinn.registry.MistinnSounds;
import life.shizune.mistinn.skill.SkillService;
import life.shizune.mistinn.skill.SkillTree;
import life.shizune.mistinn.skill.Skills;
import life.shizune.mistinn.skill.Stat;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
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
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;

/**
 * The hunter's chart: the whole skill tree at once, the slide at its heart and the eight roads running out from it. The
 * wheel zooms about the pointer, a drag moves the chart and Space brings the slide back to the middle. A click chooses a
 * node and a second click buys it; a right click chooses a learned one to forget and a second right click forgets it, for
 * half its salt back. Lines are drawn a GUI pixel wide at every zoom, by turning a thin fill through the pose, and the
 * chart is worked out in its own units so text and icons stay sharp.
 */
public class SkillChartScreen extends Screen {
	/** Chart units to GUI pixels. */
	private static final float[] ZOOMS = {0.45F, 0.6F, 0.8F, 1.0F, 1.3F, 1.7F};
	private static final int START_ZOOM = 2;
	private static final int ROOT_SIZE = 32;
	private static final int MAJOR = 32;
	private static final int NOTABLE = 28;
	private static final int MINOR = 24;
	/** The way to the skills that are not on the chart, in the corner under the top band. */
	private static final int BOONS = 26;
	/** The band along the top and the foot kept for the chart's words. */
	private static final int BAND = 20;
	private static final int BACKGROUND = 0xF0141210;
	private static final int BAND_FILL = 0xC0000000;
	private static final int LIT = 0xFFB8822E;
	private static final int OPEN = 0xFF6E5434;
	private static final int DARK = 0xFF3A3430;
	private static final int ROAD = 0x30B8822E;
	private static final int WORDS = 0xFFE8DCC0;
	private static final int FADED = 0xFF9A9080;
	private static final Identifier NODE_MAJOR = tex("node_major");
	private static final Identifier NODE_MINOR = tex("node_minor");
	private static final Identifier ICONS = tex("icons");
	private static final Identifier GLOW = tex("glow");

	private static @Nullable Component notice;
	private static long noticeAt;
	private static @Nullable String glowNode;
	private static long glowAt;

	private final @Nullable KeyMapping key;
	private double centreX;
	private double centreY;
	private int zoom = START_ZOOM;
	private @Nullable String armed;
	private @Nullable String forgetting;
	/** The foot band's lines this frame: the hint, or the last answer, wrapped to the screen. */
	private List<FormattedCharSequence> footLines = List.of();
	/** How tall the foot band is this frame. */
	private int foot = BAND;

	public SkillChartScreen() {
		this(null);
	}

	/** The chart opened with its key, which closes it again. */
	public SkillChartScreen(final @Nullable KeyMapping key) {
		super(Component.translatable("gui.mistinn.chart.title"));
		this.key = key;
	}

	/** The chart's key: opens it in the world, and closes it again; not while there is a teammate down within reach. */
	public static void register(final KeyMapping.Category category) {
		KeyMapping key = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.mistinn.skill_chart", InputConstants.KEY_H, category));
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			while (key.consumeClick()) {
				// beside a fallen teammate the same key takes hold of them, and nothing may cover the view
				if (mc.level != null && mc.player != null && mc.gui.screen() == null && RescueClient.target(mc) == null) {
					mc.gui.setScreen(new SkillChartScreen(key));
				}
			}
		});
	}

	private static Identifier tex(final String name) {
		return Mistinn.id("textures/gui/guide/" + name + ".png");
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	private float scale() {
		return ZOOMS[this.zoom];
	}

	/** Where a point of the chart is drawn, in GUI pixels. */
	public double[] toScreen(final double x, final double y) {
		return new double[] {this.width / 2.0 + (x - this.centreX) * this.scale(), this.height / 2.0 + (y - this.centreY) * this.scale()};
	}

	/** Which point of the chart is under a point of the screen. */
	public double[] toChart(final double sx, final double sy) {
		return new double[] {this.centreX + (sx - this.width / 2.0) / this.scale(), this.centreY + (sy - this.height / 2.0) / this.scale()};
	}

	/** Centre of a node on the screen, in GUI pixels (for tests). */
	public double[] nodeCentre(final String id) {
		SkillTree.Node node = SkillTree.node(id);
		return node == null ? new double[] {0.0, 0.0} : this.toScreen(node.x(), node.y());
	}

	/** Brings a node to the middle of the screen (for tests, and after a search). */
	public void centreOn(final String id) {
		SkillTree.Node node = SkillTree.node(id);
		if (node != null) {
			this.centreX = node.x();
			this.centreY = node.y();
		}
	}

	private static int size(final SkillTree.Node node) {
		return switch (node.kind()) {
			case ROOT -> ROOT_SIZE;
			case MAJOR -> MAJOR;
			case NOTABLE -> NOTABLE;
			case MINOR -> MINOR;
		};
	}

	/** How big a node is drawn at this zoom: full size from 0.8 up, smaller below, never under ten pixels. */
	private int drawn(final SkillTree.Node node) {
		return Math.max(10, Math.round(size(node) * Math.min(1.0F, this.scale() * 1.25F)));
	}

	// ── Input ─────────────────────────────────────────────────────

	@Override
	public boolean keyPressed(final KeyEvent event) {
		if (event.key() == InputConstants.KEY_SPACE) {
			this.centreX = 0.0;
			this.centreY = 0.0;
			return true;
		}
		if (this.key != null && this.key.matches(event)) {
			this.onClose();
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public boolean mouseScrolled(final double mx, final double my, final double scrollX, final double scrollY) {
		int next = Mth.clamp(this.zoom + (scrollY > 0 ? 1 : scrollY < 0 ? -1 : 0), 0, ZOOMS.length - 1);
		if (next != this.zoom) {
			// zoom about the pointer: the point under it stays under it
			double[] before = this.toChart(mx, my);
			this.zoom = next;
			double[] after = this.toChart(mx, my);
			this.centreX += before[0] - after[0];
			this.centreY += before[1] - after[1];
		}
		return true;
	}

	@Override
	public boolean mouseDragged(final MouseButtonEvent event, final double dx, final double dy) {
		this.centreX -= dx / this.scale();
		this.centreY -= dy / this.scale();
		return true;
	}

	@Override
	public boolean mouseClicked(final MouseButtonEvent event, final boolean doubleClick) {
		if (this.overBoons(event.x(), event.y())) {
			sound(SoundEvents.BOOK_PAGE_TURN, 1.0F);
			Minecraft.getInstance().gui.setScreen(new BoonScreen(this));
			return true;
		}
		// what lies under the bands is not to be seen, nor clicked
		SkillTree.Node node = event.y() <= BAND || event.y() >= this.height - this.foot ? null : this.nodeUnder(event.x(), event.y());
		Minecraft mc = Minecraft.getInstance();
		if (node == null || mc.player == null) {
			this.armed = null;
			this.forgetting = null;
			return super.mouseClicked(event, doubleClick);
		}
		Skills skills = SkillService.get(mc.player);
		if (event.button() == InputConstants.MOUSE_BUTTON_RIGHT) {
			this.armed = null;
			if (!skills.has(node.id()) || !SkillText.forgettable(node)) {
				this.forgetting = null;
			} else if (node.id().equals(this.forgetting)) {
				// the second right click forgets it
				ClientPlayNetworking.send(new SkillService.ForgetPayload(node.id()));
				this.forgetting = null;
			} else {
				this.forgetting = node.id();
				sound(SoundEvents.UI_BUTTON_CLICK.value(), 0.8F);
			}
			return true;
		}
		this.forgetting = null;
		if (skills.has(node.id())) {
			this.armed = null;
		} else if (node.id().equals(this.armed)) {
			// the second click buys it
			ClientPlayNetworking.send(new SkillService.UnlockPayload(node.id()));
			this.armed = null;
		} else {
			this.armed = node.id();
			sound(SoundEvents.UI_BUTTON_CLICK.value(), 1.0F);
		}
		return true;
	}

	private boolean overBoons(final double mx, final double my) {
		return mx >= this.width - BOONS - 6 && mx < this.width - 6 && my >= BAND + 6 && my < BAND + 6 + BOONS;
	}

	private static void sound(final net.minecraft.sounds.SoundEvent sound, final float pitch) {
		Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch));
	}

	/** The node under a point of the screen, the topmost if two meet. */
	public SkillTree.@Nullable Node nodeUnder(final double mx, final double my) {
		SkillTree.Node found = null;
		for (SkillTree.Node node : SkillTree.NODES) {
			double[] at = this.toScreen(node.x(), node.y());
			double half = this.drawn(node) / 2.0;
			if (Math.abs(mx - at[0]) <= half && Math.abs(my - at[1]) <= half) {
				found = node;
			}
		}
		return found;
	}

	/** The server answered: a node bought, forgotten or refused. */
	public static void answered(final SkillService.UnlockResultPayload payload) {
		SkillService.Result result = SkillService.Result.byId(payload.result());
		noticeAt = System.currentTimeMillis();
		Component name = Component.translatable(SkillText.nodeKey(payload.id()));
		if (result == SkillService.Result.UNLOCKED) {
			glowNode = payload.id();
			glowAt = noticeAt;
			notice = Component.translatable("gui.mistinn.guide.unlocked", name);
			Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(MistinnSounds.SKILL_UNLOCK, 1.0F, 0.9F));
		} else if (result == SkillService.Result.FORGOTTEN) {
			notice = Component.translatable("gui.mistinn.chart.forgotten", name);
			sound(SoundEvents.BOOK_PAGE_TURN, 0.8F);
		} else {
			notice = Component.translatable("gui.mistinn.guide.result." + result.name().toLowerCase(java.util.Locale.ROOT));
		}
	}

	// ── Drawing ───────────────────────────────────────────────────

	@Override
	public void extractRenderState(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float a) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null) {
			return;
		}
		Skills skills = SkillService.get(mc.player);
		long now = System.currentTimeMillis();
		Component words = this.answering(now) ? notice : Component.translatable("gui.mistinn.chart.hint");
		this.footLines = this.font.split(words, this.width - 16);
		this.foot = 10 + this.footLines.size() * 10;
		g.fill(0, 0, this.width, this.height, BACKGROUND);
		g.enableScissor(0, BAND, this.width, this.height - this.foot);
		this.roads(g);
		this.edges(g, skills);
		g.nextStratum();
		SkillTree.Node hovered = this.nodes(g, skills, now, mouseX, mouseY);
		g.disableScissor();
		this.bands(g, skills, now);
		g.blitSprite(RenderPipelines.GUI_TEXTURED, Mistinn.id("trial/frame_done"), this.width - BOONS - 6, BAND + 6, BOONS, BOONS);
		g.blit(RenderPipelines.GUI_TEXTURED, Mistinn.id("textures/item/trial/tab.png"), this.width - BOONS - 1, BAND + 11, 0.0F, 0.0F, 16, 16, 16, 16);
		super.extractRenderState(g, mouseX, mouseY, a);
		if (this.overBoons(mouseX, mouseY)) {
			// beside the picture and not over it
			g.setTooltipForNextFrame(this.font, Component.translatable("gui.mistinn.boons.open"), this.width - BOONS, mouseY);
		} else if (hovered != null && mouseY > BAND && mouseY < this.height - this.foot) {
			g.setTooltipForNextFrame(this.font, SkillText.describe(hovered, skills, hovered.id().equals(this.armed), hovered.id().equals(this.forgetting), true),
				java.util.Optional.empty(), mouseX, mouseY);
		}
	}

	/** Each road's name, out past its end, and a faint line from the slide along it. */
	private void roads(final GuiGraphicsExtractor g) {
		for (SkillTree.Road road : SkillTree.Road.values()) {
			SkillTree.Node last = SkillTree.node(road.minor(SkillTree.SPINE));
			if (last == null) {
				continue;
			}
			double reach = Math.hypot(last.x(), last.y()) + 70.0;
			double x = Math.sin(road.angle()) * reach;
			double y = -Math.cos(road.angle()) * reach;
			double[] from = this.toScreen(0.0, 0.0);
			double[] to = this.toScreen(x, y);
			line(g, from, to, ROAD);
			Component name = Component.translatable(road.key());
			Component stat = Component.translatable(road.stat.key());
			int w = this.font.width(name);
			g.text(this.font, name, (int) to[0] - w / 2, (int) to[1] - 9, WORDS, true);
			g.text(this.font, stat, (int) to[0] - this.font.width(stat) / 2, (int) to[1] + 1, FADED, false);
		}
	}

	/** Every link once: lit when both ends are learned, warm when one is, dark when neither. */
	private void edges(final GuiGraphicsExtractor g, final Skills skills) {
		Set<String> drawn = new HashSet<>();
		for (SkillTree.Node node : SkillTree.NODES) {
			for (String parentId : node.parents()) {
				String pair = node.id().compareTo(parentId) < 0 ? node.id() + "|" + parentId : parentId + "|" + node.id();
				SkillTree.Node parent = SkillTree.node(parentId);
				if (parent == null || !drawn.add(pair)) {
					continue;
				}
				int ends = (skills.has(node.id()) ? 1 : 0) + (skills.has(parentId) ? 1 : 0);
				int colour = ends == 2 ? LIT : ends == 1 ? OPEN : DARK;
				line(g, this.toScreen(parent.x(), parent.y()), this.toScreen(node.x(), node.y()), colour);
			}
		}
	}

	/** The nodes over the lines; gives back the one under the pointer. */
	private SkillTree.@Nullable Node nodes(final GuiGraphicsExtractor g, final Skills skills, final long now, final int mouseX, final int mouseY) {
		SkillTree.Node hovered = null;
		for (SkillTree.Node node : SkillTree.NODES) {
			double[] at = this.toScreen(node.x(), node.y());
			int d = this.drawn(node);
			int nx = (int) Math.round(at[0] - d / 2.0);
			int ny = (int) Math.round(at[1] - d / 2.0);
			if (nx + d < 0 || ny + d < BAND || nx > this.width || ny > this.height - this.foot) {
				continue;
			}
			boolean has = skills.has(node.id());
			boolean open = SkillTree.open(skills, node);
			int state = has ? 2 : open ? 1 : 0;
			if ((node.id().equals(this.armed) || node.id().equals(this.forgetting)) && (now / 250) % 2 == 0) {
				state = node.id().equals(this.forgetting) ? 1 : 2;
			}
			int size = node.kind() == SkillTree.Kind.MINOR ? MINOR : MAJOR;
			Identifier frame = node.kind() == SkillTree.Kind.MINOR ? NODE_MINOR : NODE_MAJOR;
			g.blit(RenderPipelines.GUI_TEXTURED, frame, nx, ny, (float) (state * size), 0.0F, d, d, size, size, size * 3, size);
			int icon = node.stat() == null ? 0 : 1 + node.stat().ordinal();
			int iconSize = Math.max(8, d * 16 / size(node));
			int tint = has || open ? 0xFFFFFFFF : 0xFF707070;
			g.blit(RenderPipelines.GUI_TEXTURED, ICONS, nx + (d - iconSize) / 2, ny + (d - iconSize) / 2, icon * 16.0F, 0.0F, iconSize, iconSize, 16, 16, 128, 16, tint);
			if (node.id().equals(glowNode) && now - glowAt < 700) {
				float k = 1.0F - (now - glowAt) / 700.0F;
				int glow = d * 3 / 2;
				g.blit(RenderPipelines.GUI_TEXTURED, GLOW, nx + d / 2 - glow / 2, ny + d / 2 - glow / 2, 0.0F, 0.0F, glow, glow, 48, 48, 48, 48,
					(int) (255 * k) << 24 | 0xFFFFFF);
			}
			if (Math.abs(mouseX - at[0]) <= d / 2.0 && Math.abs(mouseY - at[1]) <= d / 2.0) {
				hovered = node;
			}
		}
		return hovered;
	}

	/** The band at the top (the chart's name, the four stats, salt) and the one at the foot (how to use it, the last answer). */
	private void bands(final GuiGraphicsExtractor g, final Skills skills, final long now) {
		g.fill(0, 0, this.width, BAND, BAND_FILL);
		g.fill(0, this.height - this.foot, this.width, this.height, BAND_FILL);
		g.text(this.font, this.title, 8, 6, WORDS, true);
		Minecraft mc = Minecraft.getInstance();
		Component salt = Component.translatable("gui.mistinn.chart.salt", mc.player == null ? 0 : mc.player.getAttachedOrElse(life.shizune.mistinn.registry.MistinnAttachments.SALT, 0));
		int saltX = this.width - 8 - this.font.width(salt);
		g.text(this.font, salt, saltX, 6, WORDS, false);
		// the four stats between them, each its icon and how far it has come; in the middle when there is room
		int each = 18 + this.font.width("20/20") + 8;
		int from = 8 + this.font.width(this.title) + 10;
		int x = Math.max(from, (this.width - each * Stat.values().length) / 2);
		if (x + each * Stat.values().length > saltX) {
			x = from;
		}
		for (Stat stat : Stat.values()) {
			g.blit(RenderPipelines.GUI_TEXTURED, ICONS, x, 2, (1 + stat.ordinal()) * 16.0F, 0.0F, 16, 16, 16, 16, 128, 16, 0xFFFFFFFF);
			int value = skills.stat(stat);
			g.text(this.font, value + "/" + Stat.CAP, x + 18, 6, value >= Stat.CAP ? LIT : FADED, false);
			x += each;
		}
		int y = this.height - this.foot + 6;
		for (FormattedCharSequence line : this.footLines) {
			g.text(this.font, line, (this.width - this.font.width(line)) / 2, y, this.answering(now) ? WORDS : FADED, false);
			y += 10;
		}
	}

	/** Whether the server's last answer is still being shown in the foot band. */
	private boolean answering(final long now) {
		return notice != null && now - noticeAt < 4000;
	}

	/** A line a GUI pixel wide between two points, as a fill turned through the pose. */
	private static void line(final GuiGraphicsExtractor g, final double[] from, final double[] to, final int argb) {
		float dx = (float) (to[0] - from[0]);
		float dy = (float) (to[1] - from[1]);
		int length = Math.round((float) Math.sqrt(dx * dx + dy * dy));
		if (length < 1) {
			return;
		}
		g.pose().pushMatrix();
		g.pose().translate((float) from[0], (float) from[1]);
		g.pose().rotate((float) Math.atan2(dy, dx));
		g.fill(0, -1, length, 1, argb);
		g.pose().popMatrix();
	}
}
