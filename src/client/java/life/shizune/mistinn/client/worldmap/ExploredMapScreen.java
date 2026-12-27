package life.shizune.mistinn.client.worldmap;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.client.map.MinimapHud;
import life.shizune.mistinn.client.map.NemesisSign;
import life.shizune.mistinn.client.wendrake.WendrakeSign;
import life.shizune.mistinn.domain.Domain;
import life.shizune.mistinn.domain.DomainService;
import life.shizune.mistinn.nemesis.NemesisMark;
import life.shizune.mistinn.registry.MistinnAttachments;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.residue.DeathMark;
import life.shizune.mistinn.residue.OldStones;
import life.shizune.mistinn.supply.SupplyService;
import life.shizune.mistinn.terra.HomesteadTravel;
import life.shizune.mistinn.terra.Settlements;
import life.shizune.mistinn.wendrake.Whereabouts;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * The hunter's map: the land they have seen, drawn from what this computer remembers, with the
 * homesteads, the Terra highlands they have come upon, the sky rifts and their scars, a standing
 * bounty and a supply drop marked on it, in the station's frame ({@link MapChrome}). The wheel
 * zooms about the pointer, a drag moves it, Space glides back to the hunter and the map's key
 * closes it again. A homestead under the pointer says how far it is and whether the way is open;
 * a click sets off.
 */
public class ExploredMapScreen extends Screen {
	/** How far the map's top and foot are taken by its frame (marks pointing off the map keep clear of them). */
	public static final int TOP = MapChrome.TOP;
	public static final int BOTTOM = MapChrome.BOTTOM;
	/** How much of the way to the hunter a glide covers each tick. */
	private static final double GLIDE = 0.35;
	/** How wide the map must be for the legend to open by itself. */
	private static final int LEGEND_WIDTH = 560;
	/** Whether the legend was left open or closed, for the rest of the session; null until Tab is pressed. */
	private static @Nullable Boolean legend;
	/** The zooms, in pixels a block. */
	private static final float[] ZOOMS = {0.125F, 0.25F, 0.5F, 1.0F, 2.0F, 4.0F};
	private static final int HOME = 0xFF5CE1E6;
	private static final int HOME_DARK = 0xFF0C2C30;
	private static final int TERRA = 0x9963C7C9;
	private static final int RIFT = 0xFFE0402A;
	private static final int SCAR = 0xAA8A2A20;
	private static final int FEN = 0xAA5FD8C8;
	private static final int SPIRES = 0xAAD8925A;
	/** How near the pointer has to be to a homestead to pick it. */
	private static final int PICK = 7;

	private final @Nullable KeyMapping key;
	private double centreX;
	private double centreZ;
	private int zoom = 3;
	private boolean gliding;

	public ExploredMapScreen() {
		this(null);
	}

	/** The map opened with its key, which closes it again. */
	public ExploredMapScreen(final @Nullable KeyMapping key) {
		super(Component.translatable("gui.mistinn.map.title"));
		this.key = key;
	}

	@Override
	protected void init() {
		LocalPlayer player = Minecraft.getInstance().player;
		if (here(player) && this.centreX == 0.0 && this.centreZ == 0.0) {
			this.centreX = player.getX();
			this.centreZ = player.getZ();
		}
	}

	/** Whether the hunter stands on the land the map shows: it is the overworld's, wherever it is opened. */
	private static boolean here(final @Nullable LocalPlayer player) {
		return player != null && player.level().dimension() == net.minecraft.world.level.Level.OVERWORLD;
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	private float scale() {
		return ZOOMS[this.zoom];
	}

	/** Where a world column is drawn on the screen. */
	public double[] toScreen(final double x, final double z) {
		return new double[] {this.width / 2.0 + (x - this.centreX) * this.scale(), this.height / 2.0 + (z - this.centreZ) * this.scale()};
	}

	/** Which world column is under a point of the screen. */
	public double[] toWorld(final double sx, final double sy) {
		return new double[] {this.centreX + (sx - this.width / 2.0) / this.scale(), this.centreZ + (sy - this.height / 2.0) / this.scale()};
	}

	/** Whether the map is gliding back to the hunter (for tests). */
	public boolean gliding() {
		return this.gliding;
	}

	// ── Input ─────────────────────────────────────────────────────

	/** Whether the legend is open: as last left, or at first open only when the map is wide enough to spare it. */
	public boolean legendShown() {
		return legend != null ? legend : this.width >= LEGEND_WIDTH;
	}

	@Override
	public boolean keyPressed(final KeyEvent event) {
		if (event.key() == InputConstants.KEY_SPACE) {
			this.gliding = here(Minecraft.getInstance().player);
			return true;
		}
		if (event.key() == InputConstants.KEY_TAB) {
			legend = !this.legendShown();
			return true;
		}
		if (this.key != null && this.key.matches(event)) {
			this.onClose();
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public void tick() {
		super.tick();
		LocalPlayer player = Minecraft.getInstance().player;
		if (!this.gliding || player == null) {
			this.gliding = false;
			return;
		}
		double dx = player.getX() - this.centreX;
		double dz = player.getZ() - this.centreZ;
		if (Math.abs(dx) * this.scale() < 0.5 && Math.abs(dz) * this.scale() < 0.5) {
			this.centreX = player.getX();
			this.centreZ = player.getZ();
			this.gliding = false;
		} else {
			this.centreX += dx * GLIDE;
			this.centreZ += dz * GLIDE;
		}
	}

	@Override
	public boolean mouseScrolled(final double mx, final double my, final double scrollX, final double scrollY) {
		int next = Mth.clamp(this.zoom + (scrollY > 0 ? 1 : scrollY < 0 ? -1 : 0), 0, ZOOMS.length - 1);
		if (next != this.zoom) {
			// zoom about the pointer: the column under it stays under it
			double[] before = this.toWorld(mx, my);
			this.zoom = next;
			double[] after = this.toWorld(mx, my);
			this.centreX += before[0] - after[0];
			this.centreZ += before[1] - after[1];
		}
		return true;
	}

	@Override
	public boolean mouseDragged(final MouseButtonEvent event, final double dx, final double dy) {
		this.gliding = false;
		this.centreX -= dx / this.scale();
		this.centreZ -= dy / this.scale();
		return true;
	}

	@Override
	public boolean mouseClicked(final MouseButtonEvent event, final boolean doubleClick) {
		if (event.y() <= TOP || event.y() >= this.height - BOTTOM) {
			return super.mouseClicked(event, doubleClick);
		}
		if (life.shizune.mistinn.client.epic.EpicMap.click(this, event.x(), event.y())) {
			return true;
		}
		Settlements.Settlement home = this.homeUnder(event.x(), event.y());
		if (home != null && home.lit()) {
			ClientPlayNetworking.send(new HomesteadTravel.TravelPayload(home.domain()));
			Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.AMETHYST_BLOCK_CHIME, 1.0F, 1.2F));
			this.onClose();
			return true;
		}
		return super.mouseClicked(event, doubleClick);
	}

	/** The homestead (or sleeping settlement the hunter has seen) under the pointer. */
	public Settlements.@Nullable Settlement homeUnder(final double mx, final double my) {
		if (my <= TOP || my >= this.height - BOTTOM) {
			return null;
		}
		for (Settlements.Settlement settlement : settlements()) {
			double[] at = this.toScreen(settlement.hub().getX() + 0.5, settlement.hub().getZ() + 0.5);
			if (Math.abs(mx - at[0]) <= PICK && Math.abs(my - at[1]) <= PICK) {
				return settlement;
			}
		}
		return null;
	}

	/** The settlements the map shows: every homestead, and the others once their ground has been seen. */
	private static List<Settlements.Settlement> settlements() {
		Minecraft mc = Minecraft.getInstance();
		List<Settlements.Settlement> view = mc.level == null ? null : mc.level.getAttached(Settlements.VIEW);
		List<Settlements.Settlement> shown = new ArrayList<>();
		if (view != null) {
			for (Settlements.Settlement settlement : view) {
				if (settlement.lit() || ExploredMap.seen(settlement.hub().getX(), settlement.hub().getZ())) {
					shown.add(settlement);
				}
			}
		}
		return shown;
	}

	// ── Drawing ───────────────────────────────────────────────────

	@Override
	public void extractRenderState(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float a) {
		MapChrome.fog(g, this.width, this.height);
		// what lies on the map stays between the frame's top and foot
		g.enableScissor(0, TOP, this.width, this.height - BOTTOM);
		life.shizune.mistinn.client.epic.EpicMap.base(g, this);
		this.land(g);
		life.shizune.mistinn.client.faction.TerritoryMap.draw(g, this);
		MapChrome.grid(g, this.font, this, this.scale());
		this.domains(g);
		this.marks(g);
		life.shizune.mistinn.client.epic.EpicMap.icons(g, this);
		for (Settlements.Settlement settlement : settlements()) {
			double[] at = this.toScreen(settlement.hub().getX() + 0.5, settlement.hub().getZ() + 0.5);
			drawHome(g, (int) at[0], (int) at[1], settlement.lit());
		}
		LocalPlayer player = Minecraft.getInstance().player;
		if (here(player)) {
			MapCompany.draw(g, this, player);
			double[] at = this.toScreen(player.getX(), player.getZ());
			MapChrome.hunter(g, (int) at[0], (int) at[1], player.getYRot());
		}
		g.disableScissor();
		MapChrome.edges(g, this.width, this.height);
		MapChrome.compass(g, this.font, this.width);
		MapChrome.scaleBar(g, this.font, this.height, this.scale());
		MapChrome.legend(g, this.font, this.width, this.height, legend(player), this.legendShown());
		Component here = player == null ? Component.empty() : !here(player) ? Component.translatable("gui.mistinn.map.elsewhere")
			: Component.translatable("gui.mistinn.map.here", player.getBlockX(), player.getBlockZ());
		Component pointer = null;
		if (mouseY > TOP && mouseY < this.height - BOTTOM) {
			double[] under = this.toWorld(mouseX, mouseY);
			pointer = Component.translatable("gui.mistinn.map.pointer", Mth.floor(under[0]), Mth.floor(under[1]));
		}
		MapChrome.header(g, this.font, this.width, this.title, here, pointer);
		Component status = this.status();
		MapChrome.footer(g, this.font, this.width, this.height, status == null ? Component.empty() : status,
			Component.translatable("gui.mistinn.map.help"));
		List<Component> tower = life.shizune.mistinn.client.epic.EpicMap.tooltip(this, mouseX, mouseY);
		if (tower != null) {
			g.setTooltipForNextFrame(this.font, tower, java.util.Optional.empty(), mouseX, mouseY);
		}
		List<Component> company = !here(player) ? null : MapCompany.tooltip(this, player, mouseX, mouseY);
		if (company != null) {
			g.setTooltipForNextFrame(this.font, company, java.util.Optional.empty(), mouseX, mouseY);
		}
		Settlements.Settlement under = this.homeUnder(mouseX, mouseY);
		if (under != null) {
			g.setTooltipForNextFrame(this.font, this.tooltip(under), java.util.Optional.empty(), mouseX, mouseY);
		}
		super.extractRenderState(g, mouseX, mouseY, a);
	}

	/** The land seen, region by region. */
	private void land(final GuiGraphicsExtractor g) {
		double[] topLeft = this.toWorld(0, 0);
		double[] bottomRight = this.toWorld(this.width, this.height);
		int r0x = Math.floorDiv((int) Math.floor(topLeft[0]), ExploredMap.REGION);
		int r0z = Math.floorDiv((int) Math.floor(topLeft[1]), ExploredMap.REGION);
		int r1x = Math.floorDiv((int) Math.floor(bottomRight[0]), ExploredMap.REGION);
		int r1z = Math.floorDiv((int) Math.floor(bottomRight[1]), ExploredMap.REGION);
		for (int rx = r0x; rx <= r1x; rx++) {
			for (int rz = r0z; rz <= r1z; rz++) {
				Identifier texture = ExploredMap.texture(rx, rz);
				if (texture == null) {
					continue;
				}
				double[] from = this.toScreen(rx * (double) ExploredMap.REGION, rz * (double) ExploredMap.REGION);
				double[] to = this.toScreen((rx + 1) * (double) ExploredMap.REGION, (rz + 1) * (double) ExploredMap.REGION);
				g.blit(texture, (int) Math.floor(from[0]), (int) Math.floor(from[1]), (int) Math.ceil(to[0]), (int) Math.ceil(to[1]), 0.0F, 1.0F, 0.0F, 1.0F);
			}
		}
	}

	/** The Terra highlands, lantern fens and ochre spires the hunter has come upon, the open rifts and their scars. */
	private void domains(final GuiGraphicsExtractor g) {
		Minecraft mc = Minecraft.getInstance();
		List<Domain> view = mc.level == null ? null : mc.level.getAttached(DomainService.VIEW);
		if (view == null) {
			return;
		}
		for (Domain domain : view) {
			double[] at = this.toScreen(domain.centre().getX() + 0.5, domain.centre().getZ() + 0.5);
			double radius = domain.radius() * this.scale();
			if (domain.kind() == Domain.Kind.TERRA || domain.kind() == Domain.Kind.FEN || domain.kind() == Domain.Kind.SPIRES) {
				// a highland, fen or stand of spires shows once some of it has been seen, named in its own colour
				if (!seenAny(domain)) {
					continue;
				}
				int colour = domain.kind() == Domain.Kind.TERRA ? TERRA : domain.kind() == Domain.Kind.FEN ? FEN : SPIRES;
				ring(g, at[0], at[1], radius, colour);
				Component name = Component.translatable("zone.mistinn." + domain.kind().name().toLowerCase(java.util.Locale.ROOT));
				int text = domain.kind() == Domain.Kind.TERRA ? 0xFFBFEFF0 : domain.kind() == Domain.Kind.FEN ? 0xFFA8F0E4 : 0xFFF0C89A;
				g.text(this.font, name, (int) at[0] - this.font.width(name) / 2, (int) at[1] - 4, text, true);
			} else if (domain.open()) {
				ring(g, at[0], at[1], radius, RIFT);
				drawRift(g, (int) at[0], (int) at[1]);
			} else {
				ring(g, at[0], at[1], radius, SCAR);
			}
		}
	}

	/** Whether any of a highland's ground has been seen: its middle, or a ring round it. */
	private static boolean seenAny(final Domain domain) {
		for (int i = 0; i <= 16; i++) {
			double a = i * Math.PI / 8.0;
			double r = i == 16 ? 0.0 : domain.radius() * 0.8;
			if (ExploredMap.seen((int) (domain.centre().getX() + Math.cos(a) * r), (int) (domain.centre().getZ() + Math.sin(a) * r))) {
				return true;
			}
		}
		return false;
	}

	/** The hunter's gravestones, a standing bounty, their nemesis, their wendrake and a supply barrel. */
	private void marks(final GuiGraphicsExtractor g) {
		LocalPlayer player = Minecraft.getInstance().player;
		if (player == null) {
			return;
		}
		for (DeathMark old : OldStones.of(player)) {
			this.stone(g, old, MinimapHud.OLD_STONE);
		}
		DeathMark newest = player.getAttached(MistinnAttachments.DEATH_MARK);
		if (newest != null) {
			this.stone(g, newest, MinimapHud.RESIDUE);
		}
		BlockPos bounty = player.getAttached(life.shizune.mistinn.bounty.BountyService.MARK);
		if (bounty != null) {
			double[] at = this.toScreen(bounty.getX() + 0.5, bounty.getZ() + 0.5);
			drawBounty(g, (int) at[0], (int) at[1]);
		}
		GlobalPos nemesis = player.getAttached(NemesisMark.MARK);
		if (nemesis != null && nemesis.dimension() == Level.OVERWORLD) {
			double[] at = this.toScreen(nemesis.pos().getX() + 0.5, nemesis.pos().getZ() + 0.5);
			NemesisSign.draw(g, (int) at[0], (int) at[1], true);
		}
		Whereabouts wendrake = player.getAttached(Whereabouts.WHERE);
		if (wendrake != null && wendrake.at().dimension() == Level.OVERWORLD) {
			double[] at = this.toScreen(wendrake.at().pos().getX() + 0.5, wendrake.at().pos().getZ() + 0.5);
			WendrakeSign.draw(g, (int) at[0], (int) at[1], wendrake, true);
		}
		SupplyService.Drop drop = player.getAttached(SupplyService.DROP);
		if (drop != null) {
			double[] at = this.toScreen(drop.at().getX() + 0.5, drop.at().getZ() + 0.5);
			drawSupply(g, (int) at[0], (int) at[1]);
		}
	}

	private void stone(final GuiGraphicsExtractor g, final DeathMark mark, final int colour) {
		if (mark.pos().dimension() == Level.OVERWORLD) {
			double[] at = this.toScreen(mark.pos().pos().getX() + 0.5, mark.pos().pos().getZ() + 0.5);
			MinimapHud.drawResidue(g, (int) at[0], (int) at[1], colour);
		}
	}

	private static void ring(final GuiGraphicsExtractor g, final double cx, final double cy, final double radius, final int colour) {
		int steps = Mth.clamp((int) (radius * 0.8), 24, 240);
		for (int i = 0; i < steps; i += 2) {
			double angle = i * Math.PI * 2.0 / steps;
			int x = (int) (cx + Math.cos(angle) * radius);
			int y = (int) (cy + Math.sin(angle) * radius);
			g.fill(x, y, x + 1, y + 1, colour);
		}
	}

	/** A homestead: a little house, glowing teal when its hub is awake, dark while it sleeps. */
	private static void drawHome(final GuiGraphicsExtractor g, final int x, final int y, final boolean lit) {
		int body = lit ? HOME : 0xFF6E7A7E;
		g.fill(x - 4, y - 1, x + 5, y + 5, 0xFF0A0D10);
		g.fill(x - 3, y, x + 4, y + 4, body);
		for (int i = 0; i <= 4; i++) {
			g.fill(x - 4 + i, y - 1 - i, x + 5 - i, y - i, 0xFF0A0D10);
			g.fill(x - 3 + i, y - 1 - i + 1, x + 4 - i, y - i + 1, body);
		}
		g.fill(x, y + 2, x + 1, y + 4, lit ? HOME_DARK : 0xFF2A2E30);
	}

	private static void drawRift(final GuiGraphicsExtractor g, final int x, final int y) {
		int[][] zig = {{-5, -1}, {-3, 1}, {-1, -2}, {1, 2}, {3, -1}, {5, 1}};
		for (int[] p : zig) {
			g.fill(x + p[0] - 1, y + p[1] - 1, x + p[0] + 2, y + p[1] + 2, 0xFF1A0806);
		}
		for (int[] p : zig) {
			g.fill(x + p[0], y + p[1], x + p[0] + 1, y + p[1] + 1, RIFT);
		}
	}

	/** What the map's marks mean, in the order they matter on the way. */
	private static List<MapChrome.Entry> legend(final @Nullable LocalPlayer player) {
		List<MapChrome.Entry> lines = new ArrayList<>();
		lines.add(new MapChrome.Entry((g, x, y) -> MapChrome.hunter(g, x, y, 180.0F), Component.translatable("gui.mistinn.map.legend.you")));
		if (player != null) {
			lines.addAll(MapCompany.legend(player));
		}
		if (player != null && player.hasAttached(Whereabouts.WHERE)) {
			Whereabouts where = player.getAttached(Whereabouts.WHERE);
			lines.add(new MapChrome.Entry((g, x, y) -> WendrakeSign.draw(g, x, y, where, true),
				Component.translatable(where.downed() ? "gui.mistinn.map.legend.wendrake.down" : where.coming() ? "gui.mistinn.map.legend.wendrake.coming" : "gui.mistinn.map.legend.wendrake")));
		}
		lines.add(new MapChrome.Entry((g, x, y) -> drawHome(g, x, y + 1, true), Component.translatable("gui.mistinn.map.homestead")));
		lines.add(new MapChrome.Entry((g, x, y) -> drawHome(g, x, y + 1, false), Component.translatable("gui.mistinn.map.settlement")));
		lines.add(new MapChrome.Entry((g, x, y) -> MinimapHud.drawResidue(g, x, y, MinimapHud.RESIDUE), Component.translatable("gui.mistinn.map.legend.residue")));
		lines.add(new MapChrome.Entry((g, x, y) -> MinimapHud.drawResidue(g, x, y, MinimapHud.OLD_STONE), Component.translatable("gui.mistinn.map.legend.old_stone")));
		lines.add(new MapChrome.Entry(ExploredMapScreen::drawRift, Component.translatable("biome.mistinn.rift_open")));
		lines.add(new MapChrome.Entry(ExploredMapScreen::drawBounty, Component.translatable("gui.mistinn.map.legend.bounty")));
		lines.add(new MapChrome.Entry((g, x, y) -> NemesisSign.draw(g, x, y, true), Component.translatable("gui.mistinn.map.legend.nemesis")));
		lines.add(new MapChrome.Entry(ExploredMapScreen::drawSupply, Component.translatable("gui.mistinn.map.legend.supply")));
		lines.add(new MapChrome.Entry((g, x, y) -> life.shizune.mistinn.client.faction.TerritoryMap.camp(g, x, y, 0xFF000000 | life.shizune.mistinn.faction.Faction.BANDIT.colour),
			Component.translatable("gui.mistinn.map.legend.camp")));
		return lines;
	}

	private static void drawBounty(final GuiGraphicsExtractor g, final int x, final int y) {
		for (int i = -3; i <= 3; i++) {
			g.fill(x + i, y + i, x + i + 1, y + i + 1, RIFT);
			g.fill(x + i, y - i, x + i + 1, y - i + 1, RIFT);
		}
	}

	private static void drawSupply(final GuiGraphicsExtractor g, final int x, final int y) {
		g.fill(x - 3, y - 3, x + 4, y + 4, 0xFF1A1008);
		g.fill(x - 2, y - 2, x + 3, y + 3, 0xFFB07A3C);
	}

	/** What the way says, at the foot of the map: when the next journey can be made, and whether there is a chip to make it. */
	private @Nullable Component status() {
		LocalPlayer player = Minecraft.getInstance().player;
		if (player == null) {
			return null;
		}
		long wait = player.getAttachedOrElse(HomesteadTravel.READY_AT, 0L) - player.level().getGameTime();
		if (wait > 0) {
			return Component.translatable("gui.mistinn.map.cooling", (wait + 19) / 20);
		}
		int chips = life.shizune.mistinn.grid.Carried.count(player, MistinnItems.LATTICE_CHIP);
		return Component.translatable("gui.mistinn.map.ready", chips);
	}

	private List<Component> tooltip(final Settlements.Settlement settlement) {
		LocalPlayer player = Minecraft.getInstance().player;
		List<Component> lines = new ArrayList<>();
		lines.add(Component.translatable(settlement.lit() ? "gui.mistinn.map.homestead" : "gui.mistinn.map.settlement"));
		if (player != null) {
			int distance = (int) Math.round(Math.hypot(player.getX() - settlement.hub().getX(), player.getZ() - settlement.hub().getZ()));
			lines.add(Component.translatable("gui.mistinn.map.distance", distance));
		}
		lines.add(Component.translatable(settlement.lit() ? "gui.mistinn.map.go" : "gui.mistinn.map.asleep"));
		return lines;
	}
}
