package life.shizune.mistinn.client.map;

import life.shizune.mistinn.client.ClientSettings;
import life.shizune.mistinn.registry.MistinnAttachments;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.residue.DeathMark;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix3x2fStack;

/**
 * The hunter's minimap in the top right corner: terrain, the player's heading, the other hunters,
 * the golden bell they are bound to and the gravestone holding their residue. Markers outside the map sit on its
 * edge, pointing the way. Below it: the salt they carry and how far the residue is.
 */
public final class MinimapHud implements HudElement {
	private static final int MARGIN = 6;
	private static final int FRAME = 0xE00D0F12;
	private static final int FRAME_LINE = 0xFF6B5B3A;
	private static final int TEXT = 0xFFE9E6EA;
	private static final int SALT_TEXT = 0xFFF0DC8C;
	public static final int RESIDUE = 0xFFFFFFFF;
	/** An old stone: grey, its salt gone. */
	public static final int OLD_STONE = 0xFF8A8690;
	private static final int RESIDUE_EDGE = 0xFF94461F;
	private static final int BELL = 0xFFF0DC8C;
	private static final int BELL_EDGE = 0xFF7A6326;
	/** Created on first draw: item stacks cannot exist before the registries are bound. */
	private ItemStack saltIcon;
	/** 火札's own mark: a small iron tag with the furnace's flame burnt into it. */
	private static final net.minecraft.resources.Identifier TALLY = life.shizune.mistinn.Mistinn.id("hud/fire_tally");
	private int saltShown;
	private String saltText;

	/**
	 * Whether the minimap is drawn now: always in a world, with a screen open or a head destroyed too, unless the
	 * hunter has put it away in the settings; only the debug screen, which fills that corner with its text, covers it.
	 */
	public static boolean showing(final Minecraft minecraft) {
		return minecraft.player != null && ClientSettings.on(ClientSettings.MINIMAP) && !minecraft.getDebugOverlay().showDebugScreen() && MinimapTexture.ready();
	}

	/** How much of the top right the minimap takes now, frame and margin included, in GUI pixels; 0 when it is not drawn. */
	public static int reserved() {
		return showing(Minecraft.getInstance()) ? MinimapTexture.SIZE + MARGIN + 6 : 0;
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor g, final DeltaTracker deltaTracker) {
		// read off the screen, so gone while flash-blind
		if (!life.shizune.mistinn.client.gear.FlashBlindClient.sees()) {
			return;
		}
		Minecraft minecraft = Minecraft.getInstance();
		LocalPlayer player = minecraft.player;
		if (!showing(minecraft)) {
			return;
		}
		int size = MinimapTexture.SIZE;
		int x = g.guiWidth() - size - MARGIN;
		int y = MARGIN;
		int cx = x + size / 2;
		int cy = y + size / 2;

		g.fill(x - 3, y - 3, x + size + 3, y + size + 3, FRAME);
		g.outline(x - 2, y - 2, size + 4, size + 4, FRAME_LINE);
		g.blit(RenderPipelines.GUI_TEXTURED, MinimapTexture.ID, x, y, 0, 0, size, size, size, size);

		float partial = deltaTracker.getGameTimeDeltaPartialTick(true);
		double px = Mth.lerp(partial, player.xo, player.getX());
		double pz = Mth.lerp(partial, player.zo, player.getZ());
		int scale = Math.max(1, MinimapTexture.scale());
		// the texture was drawn around a whole block; keep markers aligned with it
		double originX = MinimapTexture.centreX() + 0.5;
		double originZ = MinimapTexture.centreZ() + 0.5;
		mist(g, x, y, size, cx + (px - originX) / scale, cy + (pz - originZ) / scale, scale);

		GlobalPos bell = player.getAttached(MistinnAttachments.BELL);
		if (bell != null && bell.dimension() == player.level().dimension()) {
			int[] at = place(bell.pos().getX() + 0.5 - originX, bell.pos().getZ() + 0.5 - originZ, scale, cx, cy, size);
			drawBell(g, at[0], at[1]);
		}
		// the bed, while it comes before the bell
		life.shizune.mistinn.bell.Rest rest = player.getAttached(MistinnAttachments.REST);
		if (rest != null && rest.bedLast() && rest.bed().get().dimension() == player.level().dimension()) {
			net.minecraft.core.BlockPos bed = rest.bed().get().pos();
			int[] at = place(bed.getX() + 0.5 - originX, bed.getZ() + 0.5 - originZ, scale, cx, cy, size);
			drawBed(g, at[0], at[1]);
		}

		// the story's next place: an amber diamond, pinned to the edge when it is far
		life.shizune.mistinn.story.StoryProgress story = player.getAttached(life.shizune.mistinn.story.StoryService.PROGRESS);
		if (story != null && story.target().isPresent()
			&& player.level().dimension() == life.shizune.mistinn.story.StoryDeep.dimension(story.step())) {
			net.minecraft.core.BlockPos goal = story.target().get();
			int[] at = place(goal.getX() + 0.5 - originX, goal.getZ() + 0.5 - originZ, scale, cx, cy, size);
			drawGoal(g, at[0], at[1]);
		}

		// the epic's objective: a yellow dot at each place it names, pinned to the edge when it is far
		life.shizune.mistinn.epic.EpicState epic = life.shizune.mistinn.client.epic.EpicClient.state(minecraft);
		if (epic != null && player.level().dimension() == net.minecraft.world.level.Level.OVERWORLD) {
			for (net.minecraft.core.BlockPos goal : life.shizune.mistinn.epic.EpicGoals.of(epic, px, pz)) {
				int[] at = place(goal.getX() + 0.5 - originX, goal.getZ() + 0.5 - originZ, scale, cx, cy, size);
				drawWay(g, at[0], at[1]);
			}
		}

		// an old stone with the hunter's things still in it, under the newest one's mark
		for (DeathMark old : life.shizune.mistinn.residue.OldStones.of(player)) {
			if (old.pos().dimension() == player.level().dimension()) {
				int[] at = place(old.pos().pos().getX() + 0.5 - originX, old.pos().pos().getZ() + 0.5 - originZ, scale, cx, cy, size);
				drawResidue(g, at[0], at[1], OLD_STONE);
			}
		}

		DeathMark mark = player.getAttached(MistinnAttachments.DEATH_MARK);
		Font font = minecraft.font;
		int textY = y + size + 6;
		if (mark != null && mark.pos().dimension() == player.level().dimension()) {
			double dx = mark.pos().pos().getX() + 0.5 - originX;
			double dz = mark.pos().pos().getZ() + 0.5 - originZ;
			int[] at = place(dx, dz, scale, cx, cy, size);
			boolean blink = (player.tickCount / 8) % 2 == 0;
			drawResidue(g, at[0], at[1], blink || at[2] == 0 ? RESIDUE : 0xFFC7C4CC);
			int distance = (int) Math.round(Math.sqrt(Math.pow(mark.pos().pos().getX() + 0.5 - px, 2) + Math.pow(mark.pos().pos().getZ() + 0.5 - pz, 2)));
			Component line = Component.translatable("hud.mistinn.residue", mark.salt(), distance);
			// a thought is in the middle of the screen, so it reaches as far this way as the other
			int left = x + size - font.width(line);
			int colour = life.shizune.mistinn.client.path.Thoughts.behind(g, font, TEXT, g.guiWidth() - left, textY + 22, deltaTracker.getGameTimeDeltaPartialTick(false));
			if (colour != 0) {
				g.text(font, line, left, textY + 12, colour, true);
			}
		}

		// a standing bounty: a red cross, pinned to the edge when far
		net.minecraft.core.BlockPos bounty = player.getAttached(life.shizune.mistinn.bounty.BountyService.MARK);
		if (bounty != null && player.level().dimension() == net.minecraft.world.level.Level.OVERWORLD) {
			int[] at = place(bounty.getX() + 0.5 - originX, bounty.getZ() + 0.5 - originZ, scale, cx, cy, size);
			drawBounty(g, at[0], at[1], (player.tickCount / 10) % 2 == 0 || at[2] == 1);
		}

		// the one that felled the hunter: a red skull, pinned to the edge when far
		net.minecraft.core.GlobalPos nemesis = player.getAttached(life.shizune.mistinn.nemesis.NemesisMark.MARK);
		if (nemesis != null && nemesis.dimension() == player.level().dimension()) {
			int[] at = place(nemesis.pos().getX() + 0.5 - originX, nemesis.pos().getZ() + 0.5 - originZ, scale, cx, cy, size);
			NemesisSign.draw(g, at[0], at[1], (player.tickCount / 10) % 2 == 0 || at[2] == 1);
		}

		// the hunter's own wendrake, once it is further off than they would see it, pinned to the edge when far
		life.shizune.mistinn.wendrake.Whereabouts wendrake = player.getAttached(life.shizune.mistinn.wendrake.Whereabouts.WHERE);
		if (wendrake != null && wendrake.at().dimension() == player.level().dimension() && !(player.getVehicle() instanceof life.shizune.mistinn.wendrake.Wendrake)) {
			int[] at = place(wendrake.at().pos().getX() + 0.5 - originX, wendrake.at().pos().getZ() + 0.5 - originZ, scale, cx, cy, size);
			life.shizune.mistinn.client.wendrake.WendrakeSign.draw(g, at[0], at[1], wendrake, (player.tickCount / 10) % 2 == 0);
		}

		// a supply barrel coming down or lying where it fell, pinned to the edge when far
		life.shizune.mistinn.supply.SupplyService.Drop drop = player.getAttached(life.shizune.mistinn.supply.SupplyService.DROP);
		if (drop != null && player.level().dimension() == net.minecraft.world.level.Level.OVERWORLD) {
			int[] at = place(drop.at().getX() + 0.5 - originX, drop.at().getZ() + 0.5 - originZ, scale, cx, cy, size);
			boolean falling = player.level().getGameTime() < drop.lands();
			drawSupply(g, at[0], at[1], !falling || (player.tickCount / 5) % 2 == 0);
		}

		// the team's beacons, each in its colour, pinned to the edge when far
		for (life.shizune.mistinn.team.MarkerService.Marker marker : life.shizune.mistinn.client.team.MarkerClient.markers()) {
			if (marker.dimension().equals(player.level().dimension().identifier())) {
				int[] at = place(marker.pos().getX() + 0.5 - originX, marker.pos().getZ() + 0.5 - originZ, scale, cx, cy, size);
				life.shizune.mistinn.client.team.MarkerClient.diamond(g, at[0], at[1], 0xFF000000 | marker.colour());
			}
		}

		// the team's marks, blinking in their makers' colours
		long now = player.level().getGameTime();
		for (life.shizune.mistinn.client.team.PingClient.Ping ping : life.shizune.mistinn.client.team.PingClient.pings()) {
			if ((now / 5) % 2 == 0 || life.shizune.mistinn.client.team.PingClient.shown(ping, now) < 1.0F) {
				net.minecraft.world.phys.Vec3 at = life.shizune.mistinn.client.team.PingClient.where(minecraft, ping, partial);
				int[] spot = place(at.x - originX, at.z - originZ, scale, cx, cy, size);
				life.shizune.mistinn.client.team.PingClient.sign(g, spot[0], spot[1], ping.kind(), 0xFF000000 | ping.colour());
			}
		}

		// the other hunters, each in their own colour, pinned to the edge when far
		net.minecraft.resources.Identifier here = player.level().dimension().identifier();
		for (life.shizune.mistinn.team.TeamPayload.Member member : life.shizune.mistinn.client.team.TeamClient.members()) {
			if (member.dimension().equals(here)) {
				int[] at = place(member.x() - originX, member.z() - originZ, scale, cx, cy, size);
				drawTeammate(g, at[0], at[1], member.colour(), member.downed() && (player.tickCount / 6) % 2 == 0);
			}
		}

		drawPlayer(g, cx + (float) ((px - originX) / scale), cy + (float) ((pz - originZ) / scale), player.getYRot(partial));

		// in the fire's village the account is kept in 火札, and salt is not counted
		boolean village = life.shizune.mistinn.client.duel.DuelMusic.active();
		int salt = village ? life.shizune.mistinn.duel.VillagePurse.held(player) : player.getAttachedOrElse(MistinnAttachments.SALT, 0);
		// formatted again only when it changes: the format was most of what this panel cost each frame
		if (salt != this.saltShown || this.saltText == null) {
			this.saltShown = salt;
			this.saltText = String.format("%,d", salt);
		}
		String amount = this.saltText;
		if (this.saltIcon == null) {
			this.saltIcon = new ItemStack(MistinnItems.SALT);
		}
		if (village) {
			g.blitSprite(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, TALLY, x + size - font.width(amount) - 18, textY - 5, 16, 16);
		} else {
			g.item(this.saltIcon, x + size - font.width(amount) - 18, textY - 5);
		}
		g.text(font, amount, x + size - font.width(amount), textY, SALT_TEXT, true);
	}

	/**
	 * The shore mist over the map: near a lighthouse the map is greyed out beyond a little way round
	 * the hunter, as far as they could see in the mist and no further.
	 */
	private static void mist(final GuiGraphicsExtractor g, final int x, final int y, final int size, final double hx, final double hy, final int scale) {
		float mist = life.shizune.mistinn.client.mist.ShoreMistClient.density();
		if (mist <= 0.01F) {
			return;
		}
		float sight = life.shizune.mistinn.client.mist.ShoreMistClient.MAP_SIGHT / scale;
		// the clear ring opens out as the mist thins
		float clear = sight + (1.0F - mist) * size;
		int cell = 2;
		for (int my = 0; my < size; my += cell) {
			for (int mx = 0; mx < size; mx += cell) {
				double d = Math.hypot(x + mx + cell / 2.0 - hx, y + my + cell / 2.0 - hy);
				float a = mist * Mth.clamp((float) (d - clear) / (sight * 0.75F), 0.0F, 1.0F) * 0.94F;
				if (a > 0.02F) {
					g.fill(x + mx, y + my, x + mx + cell, y + my + cell, (int) (a * 255.0F) << 24 | 0x9EA4A8);
				}
			}
		}
	}

	/** Map position of an offset in blocks; clamped onto the edge when it is off the map. [x, y, inside] */
	private static int[] place(final double dx, final double dz, final int scale, final int cx, final int cy, final int size) {
		double mx = dx / scale;
		double mz = dz / scale;
		double limit = size / 2.0 - 3;
		boolean inside = Math.abs(mx) <= limit && Math.abs(mz) <= limit;
		if (!inside) {
			double k = limit / Math.max(Math.abs(mx), Math.abs(mz));
			mx *= k;
			mz *= k;
		}
		return new int[] {cx + (int) Math.round(mx), cy + (int) Math.round(mz), inside ? 1 : 0};
	}

	/** A supply barrel: a small brown square banded in iron, with a dark rim; dim as it blinks while falling. */
	private static void drawSupply(final GuiGraphicsExtractor g, final int x, final int y, final boolean bright) {
		g.fill(x - 3, y - 3, x + 4, y + 4, 0xFF1A1008);
		g.fill(x - 2, y - 2, x + 3, y + 3, bright ? 0xFFB07A3C : 0xFF6E4C26);
		g.fill(x - 2, y - 1, x + 3, y, bright ? 0xFF4A4A4E : 0xFF2E2E30);
		g.fill(x - 2, y + 1, x + 3, y + 2, bright ? 0xFF4A4A4E : 0xFF2E2E30);
	}

	/** A bounty: a red cross with a dark rim, bright or dim as it blinks. */
	private static void drawBounty(final GuiGraphicsExtractor g, final int x, final int y, final boolean bright) {
		int core = bright ? 0xFFE0402A : 0xFF8A2A20;
		for (int i = -3; i <= 3; i++) {
			g.fill(x + i - 1, y + i - 1, x + i + 2, y + i + 2, 0xFF1A0806);
			g.fill(x + i - 1, y - i - 1, x + i + 2, y - i + 2, 0xFF1A0806);
		}
		for (int i = -2; i <= 2; i++) {
			g.fill(x + i, y + i, x + i + 1, y + i + 1, core);
			g.fill(x + i, y - i, x + i + 1, y - i + 1, core);
		}
	}

	/** The hunter's golden bell: a small gold square with a dark rim. */
	public static void drawBell(final GuiGraphicsExtractor g, final int x, final int y) {
		g.fill(x - 2, y - 2, x + 3, y + 3, BELL_EDGE);
		g.fill(x - 1, y - 1, x + 2, y + 2, BELL);
	}

	/** The hunter's bed: a small white pillow over a red cover. */
	public static void drawBed(final GuiGraphicsExtractor g, final int x, final int y) {
		g.fill(x - 2, y - 3, x + 3, y + 4, 0xFF2A1210);
		g.fill(x - 1, y - 2, x + 2, y, 0xFFECE6DA);
		g.fill(x - 1, y, x + 2, y + 3, 0xFFA8382E);
	}

	/** The story's goal: a small amber diamond with a dark rim. */
	public static void drawGoal(final GuiGraphicsExtractor g, final int x, final int y) {
		for (int i = 0; i <= 3; i++) {
			g.fill(x - (3 - i) - 1, y - i - 1, x + (3 - i) + 2, y - i + 1, 0xFF2A1E0E);
			g.fill(x - (3 - i) - 1, y + i - 1, x + (3 - i) + 2, y + i + 1, 0xFF2A1E0E);
		}
		for (int i = 0; i <= 2; i++) {
			g.fill(x - (2 - i), y - i, x + (2 - i) + 1, y - i + 1, 0xFFE0A050);
			g.fill(x - (2 - i), y + i, x + (2 - i) + 1, y + i + 1, 0xFFE0A050);
		}
	}

	/** The epic's objective: a round yellow dot with a dark rim. */
	public static void drawWay(final GuiGraphicsExtractor g, final int x, final int y) {
		g.fill(x - 3, y - 2, x + 4, y + 3, 0xFF1A140C);
		g.fill(x - 2, y - 3, x + 3, y + 4, 0xFF1A140C);
		g.fill(x - 2, y - 1, x + 3, y + 2, life.shizune.mistinn.client.epic.EpicHud.WAY);
		g.fill(x - 1, y - 2, x + 2, y + 3, life.shizune.mistinn.client.epic.EpicHud.WAY);
	}

	/** The residue marker: a small salt-white X with a rust rim. */
	public static void drawResidue(final GuiGraphicsExtractor g, final int x, final int y, final int core) {
		for (int i = -2; i <= 2; i++) {
			g.fill(x + i - 1, y + i - 1, x + i + 2, y + i + 2, RESIDUE_EDGE);
			g.fill(x + i - 1, y - i - 1, x + i + 2, y - i + 2, RESIDUE_EDGE);
		}
		for (int i = -2; i <= 2; i++) {
			g.fill(x + i, y + i, x + i + 1, y + i + 1, core);
			g.fill(x + i, y - i, x + i + 1, y - i + 1, core);
		}
	}

	/** Another hunter: a dot in their colour with a dark rim; a downed one blinks white. */
	public static void drawTeammate(final GuiGraphicsExtractor g, final int x, final int y, final int colour, final boolean blink) {
		g.fill(x - 2, y - 2, x + 3, y + 3, 0xFF000000);
		g.fill(x - 1, y - 1, x + 2, y + 2, blink ? 0xFFFFFFFF : 0xFF000000 | colour);
	}

	/** The player: an arrow pointing where they face (map north is up). */
	private static void drawPlayer(final GuiGraphicsExtractor g, final float x, final float y, final float yaw) {
		Matrix3x2fStack pose = g.pose();
		pose.pushMatrix();
		pose.translate(x, y);
		pose.rotate((float) Math.toRadians(yaw + 180.0F));
		g.fill(-1, -4, 1, -3, 0xFF000000);
		g.fill(-2, -3, 2, -1, 0xFF000000);
		g.fill(-3, -1, 3, 3, 0xFF000000);
		g.fill(0, -3, 1, -2, 0xFFFFFFFF);
		g.fill(-1, -2, 1, 0, 0xFFFFFFFF);
		g.fill(-2, 0, 2, 2, 0xFFFFFFFF);
		g.fill(-1, 1, 1, 2, 0xFF94461F);
		pose.popMatrix();
	}
}
