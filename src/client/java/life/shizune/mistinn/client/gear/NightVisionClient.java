package life.shizune.mistinn.client.gear;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.gear.NightVision;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.LightmapRenderState;
import net.minecraft.client.renderer.state.level.SkyRenderState;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import org.joml.Vector3f;

/**
 * The night-vision goggles in the hunter's own view, while they are switched on. The tube comes up over most of a
 * second (as the switch's whine rises) and goes down in a quarter. While it is up the world is dim but readable: light
 * from the sky and from lamps counts for a quarter of what it did, the darkest places are lifted to a cool grey, the sky
 * and the fog sink, and the edge of the view darkens like the rim of a tube. Every creature in sight is drawn white:
 * the same shape, solid white whatever the light, its armour and what it holds not drawn; and every flame and lamp in
 * reach (a torch, a lantern, a fire, a lit furnace, a candle) shows as a white shape. A creature or a flame behind a wall
 * is hidden by the wall as before, so only those the hunter can see stand out.
 *
 * <p>In the stalking mode the tube is pushed further, and the view shows it: the rim deepens, faint scan lines run across
 * the view, the corners are bracketed in ice blue and the time left runs down along the top. While the button is held
 * on the goggles a ring round the crosshair fills toward the mode.
 */
public final class NightVisionClient implements HudElement {
	/** A creature drawn white this frame. */
	public static final RenderStateDataKey<Boolean> WHITE = RenderStateDataKey.create(() -> "mistinn:night_vision_white");
	private static final Identifier VIGNETTE = Mistinn.id("textures/misc/night_vision_vignette.png");
	/** Ticks the tube takes to come up, and to go down. */
	private static final float UP = 14.0F;
	private static final float DOWN = 5.0F;
	/** What the light counts for while it is up, and the grey the dark is lifted to. */
	private static final float LIGHT = 0.25F;
	private static final Vector3f FLOOR = new Vector3f(0.30F, 0.33F, 0.36F);
	/** What the sky and the fog are darkened to. */
	private static final float SKY = 0.35F;
	/** Each creature texture's white twin: the same shape (the same transparent pixels), every other pixel white. */
	private static final Map<Identifier, Identifier> WHITES = new HashMap<>();
	private static Identifier plain;
	private static float level;
	private static float previous;

	/** Whether the hunter wears them, switched on (or pushed into the stalking mode). */
	public static boolean switchedOn(final Minecraft mc) {
		return mc.player != null && (NightVision.on(mc.player) || NightVision.stalking(mc.player))
			&& !NightVision.tube(life.shizune.mistinn.client.grid.GridPanel.inventory(mc.player).mask(), mc.player).isEmpty();
	}

	/** Whether the hunter is in the stalking mode. */
	public static boolean stalking(final Minecraft mc) {
		return mc.player != null && NightVision.stalking(mc.player);
	}

	public static void tick(final Minecraft mc) {
		previous = level;
		level = switchedOn(mc) ? Math.min(1.0F, level + 1.0F / UP) : Math.max(0.0F, level - 1.0F / DOWN);
		NightVisionLens.tick(mc, level >= 0.5F);
		if (level >= 0.5F && mc.level != null && mc.player != null) {
			if (mc.level.getGameTime() % SCAN_EVERY == 0L || FLAMES.isEmpty() && mc.level.getGameTime() % 2L == 0L) {
				scan(mc);
			}
		} else if (!FLAMES.isEmpty()) {
			FLAMES.clear();
		}
	}

	/** How far the tube is up: 0 off, 1 fully on, eased. */
	public static float level(final float partial) {
		float w = Mth.clamp(Mth.lerp(partial, previous, level), 0.0F, 1.0F);
		return w * w * (3.0F - 2.0F * w);
	}

	// ── The world, dimmed ─────────────────────────────────────────

	/** The lightmap: light counts for less, the dark is lifted to a grey, and the gamma setting is set aside. */
	public static void light(final LightmapRenderState state, final float partial) {
		float p = level(partial);
		if (p <= 0.0F) {
			return;
		}
		state.skyFactor = Mth.lerp(p, state.skyFactor, state.skyFactor * LIGHT);
		state.blockFactor = Mth.lerp(p, state.blockFactor, state.blockFactor * LIGHT);
		Vector3f floor = new Vector3f(state.nightVisionColor).mul(state.nightVisionEffectIntensity).lerp(FLOOR, p);
		state.nightVisionColor = floor;
		state.nightVisionEffectIntensity = 1.0F;
		state.brightness = Mth.lerp(p, state.brightness, 0.0F);
	}

	public static void sky(final SkyRenderState state, final float partial) {
		float p = level(partial);
		if (p > 0.0F && state.skyColor != null) {
			state.skyColor = new Vector3f(state.skyColor).mul(Mth.lerp(p, 1.0F, SKY));
		}
	}

	public static void fog(final FogData fog, final float partial) {
		float p = level(partial);
		if (p > 0.0F && fog.color != null) {
			float k = Mth.lerp(p, 1.0F, SKY);
			fog.color.set(fog.color.x * k, fog.color.y * k, fog.color.z * k, fog.color.w);
		}
		if (p > 0.0F) {
			NightVisionLens.fog(fog, p, partial);
		}
	}

	// ── Creatures, white ──────────────────────────────────────────

	/** Whether this creature is drawn white now: a creature of the mist, visible, within reach of the tube. */
	public static boolean whitens(final LivingEntity entity) {
		Minecraft mc = Minecraft.getInstance();
		return level >= 0.5F && entity instanceof Enemy && !entity.isInvisible() && mc.player != null && entity != mc.player
			&& entity.distanceToSqr(mc.player) < NightVisionLens.reach() * NightVisionLens.reach();
	}

	// ── Flames, white ─────────────────────────────────────────────

	/** A flame or lamp in reach: where it is, and the boxes of its shape there (in the block's own space). */
	private record Flame(net.minecraft.core.BlockPos pos, java.util.List<net.minecraft.world.phys.AABB> boxes) {
	}

	/** How far round the hunter flames are looked for (across, and up and down), how often, and how many at most. */
	private static final int REACH = 24;
	private static final int REACH_UP = 16;
	private static final long SCAN_EVERY = 10L;
	private static final int MOST_FLAMES = 256;
	private static final java.util.List<Flame> FLAMES = new java.util.ArrayList<>();

	/**
	 * Whether a block burns or glows bright enough to show white: anything that gives off strong light (a torch, a
	 * lantern, a fire, a campfire, a lit furnace, a pumpkin lantern, glowstone), and a lit candle; never a liquid (lava
	 * would flood the view) nor a portal.
	 */
	public static boolean glows(final net.minecraft.world.level.block.state.BlockState state) {
		int light = state.getLightEmission();
		net.minecraft.world.level.block.Block block = state.getBlock();
		if (light <= 0 || block instanceof net.minecraft.world.level.block.LiquidBlock || block instanceof net.minecraft.world.level.block.NetherPortalBlock
			|| block instanceof net.minecraft.world.level.block.EndPortalBlock || block instanceof net.minecraft.world.level.block.EndGatewayBlock) {
			return false;
		}
		return light >= 10 || block instanceof net.minecraft.world.level.block.AbstractCandleBlock;
	}

	/** Looks round the hunter for flames, a section of the world at a time, skipping the sections that hold none. */
	private static void scan(final Minecraft mc) {
		FLAMES.clear();
		net.minecraft.client.multiplayer.ClientLevel world = mc.level;
		net.minecraft.core.BlockPos centre = mc.player.blockPosition();
		int minSection = Math.max(world.getMinSectionY(), (centre.getY() - REACH_UP) >> 4);
		int maxSection = Math.min(world.getMaxSectionY(), (centre.getY() + REACH_UP) >> 4);
		net.minecraft.core.BlockPos.MutableBlockPos at = new net.minecraft.core.BlockPos.MutableBlockPos();
		for (int cx = (centre.getX() - REACH) >> 4; cx <= (centre.getX() + REACH) >> 4; cx++) {
			for (int cz = (centre.getZ() - REACH) >> 4; cz <= (centre.getZ() + REACH) >> 4; cz++) {
				if (!world.hasChunk(cx, cz)) {
					continue;
				}
				net.minecraft.world.level.chunk.LevelChunk chunk = world.getChunk(cx, cz);
				for (int sy = minSection; sy <= maxSection; sy++) {
					net.minecraft.world.level.chunk.LevelChunkSection section = chunk.getSection(chunk.getSectionIndexFromSectionY(sy));
					if (section.hasOnlyAir() || !section.maybeHas(NightVisionClient::glows)) {
						continue;
					}
					for (int y = 0; y < 16; y++) {
						for (int z = 0; z < 16; z++) {
							for (int x = 0; x < 16; x++) {
								net.minecraft.world.level.block.state.BlockState state = section.getBlockState(x, y, z);
								if (!glows(state)) {
									continue;
								}
								at.set((cx << 4) + x, (sy << 4) + y, (cz << 4) + z);
								if (at.distManhattan(centre) > REACH * 3) {
									continue;
								}
								FLAMES.add(new Flame(at.immutable(), NightVisionFlames.core(state, world, at)));
								if (FLAMES.size() >= MOST_FLAMES) {
									return;
								}
							}
						}
					}
				}
			}
		}
	}

	/** How many flames show white now (for tests). */
	public static int flames() {
		return FLAMES.size();
	}

	/** Each frame: the flames in reach drawn white where they burn (see {@link NightVisionFlames}), set out in front. */
	public static void submit(final net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext context) {
		if (FLAMES.isEmpty() || level < 0.5F) {
			return;
		}
		net.minecraft.world.phys.Vec3 camera = context.levelState().cameraRenderState.pos;
		RenderType white = RenderTypes.eyes(plain());
		context.submitNodeCollector().submitCustomGeometry(context.poseStack(), white, (pose, buffer) -> {
			for (Flame flame : FLAMES) {
				double dx = flame.pos().getX() - camera.x;
				double dy = flame.pos().getY() - camera.y;
				double dz = flame.pos().getZ() - camera.z;
				if (dx * dx + dy * dy + dz * dz > 48.0 * 48.0) {
					continue;
				}
				for (net.minecraft.world.phys.AABB box : flame.boxes()) {
					cube(pose, buffer, box.move(dx, dy, dz));
				}
			}
		});
	}

	/** A box's six faces, white. */
	private static void cube(final com.mojang.blaze3d.vertex.PoseStack.Pose pose, final com.mojang.blaze3d.vertex.VertexConsumer buffer,
		final net.minecraft.world.phys.AABB b) {
		double[][] corners = {
			{b.minX, b.minY, b.minZ}, {b.maxX, b.minY, b.minZ}, {b.maxX, b.maxY, b.minZ}, {b.minX, b.maxY, b.minZ},
			{b.minX, b.minY, b.maxZ}, {b.maxX, b.minY, b.maxZ}, {b.maxX, b.maxY, b.maxZ}, {b.minX, b.maxY, b.maxZ}};
		int[][] faces = {{0, 3, 2, 1}, {4, 5, 6, 7}, {0, 4, 7, 3}, {1, 2, 6, 5}, {0, 1, 5, 4}, {3, 7, 6, 2}};
		for (int[] face : faces) {
			for (int i = 0; i < 4; i++) {
				double[] c = corners[face[i]];
				life.shizune.mistinn.client.anim.EffectVertex.put(pose, buffer, new net.minecraft.world.phys.Vec3(c[0], c[1], c[2]), 0xFFFFFFFF,
					i == 1 || i == 2 ? 1.0F : 0.0F, i >= 2 ? 1.0F : 0.0F);
			}
		}
	}

	/**
	 * How a creature drawn white is drawn: its texture's white twin, the way glowing eyes are (cut out where the texture
	 * is clear, added to what lies behind, neither lit nor shaded), so it is white through and through.
	 */
	public static RenderType whiteType(final Identifier texture) {
		return WHITE_TYPES.apply(white(texture));
	}

	/**
	 * The way glowing eyes are drawn, but one that can carry an outline: a creature on the move is ringed in crimson
	 * (see {@link NightVisionLens#ringed}).
	 */
	private static final java.util.function.Function<Identifier, RenderType> WHITE_TYPES = net.minecraft.util.Util.memoize(
		texture -> RenderType.create("mistinn_night_vision_white", net.minecraft.client.renderer.rendertype.RenderSetup.builder(RenderPipelines.EYES)
			.setOitPipelines(RenderPipelines.OIT_EYES)
			.withTexture("Sampler0", texture)
			.setOutline(net.minecraft.client.renderer.rendertype.RenderSetup.OutlineProperty.AFFECTS_OUTLINE)
			.sortOnUpload()
			.createRenderSetup()));

	private static Identifier white(final Identifier texture) {
		Identifier known = WHITES.get(texture);
		if (known == null) {
			known = makeWhite(texture);
			WHITES.put(texture, known);
		}
		return known;
	}

	/**
	 * Reads the texture from the resources and makes its white twin. A texture that is not among the resources (a skin
	 * fetched from the net) gets a plain white one: its overlays then show as solid, which a white shape bears.
	 */
	private static Identifier makeWhite(final Identifier texture) {
		Minecraft mc = Minecraft.getInstance();
		NativeImage image;
		try (InputStream in = mc.getResourceManager().open(texture)) {
			image = NativeImage.read(in);
		} catch (IOException | RuntimeException missing) {
			return plain();
		}
		for (int y = 0; y < image.getHeight(); y++) {
			for (int x = 0; x < image.getWidth(); x++) {
				// white is the same in every channel order: only the alpha is kept
				image.setPixel(x, y, image.getPixel(x, y) & 0xFF000000 | 0xFFFFFF);
			}
		}
		Identifier id = Mistinn.id("night_vision_white/" + texture.getNamespace() + "/" + texture.getPath());
		mc.getTextureManager().register(id, new DynamicTexture(id::toString, image));
		return id;
	}

	/** A plain white texture (for the flames, and for creatures whose texture is not among the resources). */
	private static Identifier plain() {
		if (plain == null) {
			NativeImage image = new NativeImage(16, 16, false);
			image.fillRect(0, 0, 16, 16, 0xFFFFFFFF);
			plain = Mistinn.id("night_vision_white/plain");
			Minecraft.getInstance().getTextureManager().register(plain, new DynamicTexture(plain::toString, image));
		}
		return plain;
	}

	// ── The rim of the tube ───────────────────────────────────────

	@Override
	public void extractRenderState(final GuiGraphicsExtractor g, final DeltaTracker deltaTracker) {
		Minecraft mc = Minecraft.getInstance();
		float partial = deltaTracker.getGameTimeDeltaPartialTick(true);
		if (mc.player == null) {
			return;
		}
		float charge = DetectorClient.charge(partial);
		if (charge > 0.0F) {
			ring(g, charge);
		}
		float p = level(partial);
		if (p <= 0.0F || !mc.options.getCameraType().isFirstPerson()) {
			return;
		}
		int alpha = Math.round(255 * p);
		g.blit(RenderPipelines.GUI_TEXTURED, VIGNETTE, 0, 0, 0.0F, 0.0F, g.guiWidth(), g.guiHeight(), 256, 256, 256, 256, alpha << 24 | 0xFFFFFF);
		NightVisionLens.faults(g, mc, p);
		if (stalking(mc)) {
			stalkView(g, mc, partial);
		}
	}

	/**
	 * The lens's readout and the marks round the crosshair, drawn as their own element over everything else on the view
	 * (the game's own dark rim would dim them otherwise).
	 */
	public static void readout(final GuiGraphicsExtractor g, final DeltaTracker deltaTracker) {
		Minecraft mc = Minecraft.getInstance();
		float partial = deltaTracker.getGameTimeDeltaPartialTick(true);
		float p = level(partial);
		if (p <= 0.0F || mc.player == null || !mc.options.getCameraType().isFirstPerson() || !FlashBlindClient.sees()
			|| mc.getDebugOverlay().showDebugScreen()) {
			return;
		}
		NightVisionLens.readout(g, mc, partial, p);
	}

	/** Ice blue, for the stalking mode's marks. */
	private static final int ICE = 0x9FD8FF;

	/**
	 * The stalking mode's view: the rim drawn again, deeper; faint scan lines drifting down the view; ice-blue brackets in
	 * the corners; and the time left as a bar along the top with the seconds under it.
	 */
	private static void stalkView(final GuiGraphicsExtractor g, final Minecraft mc, final float partial) {
		int w = g.guiWidth();
		int h = g.guiHeight();
		g.blit(RenderPipelines.GUI_TEXTURED, VIGNETTE, 0, 0, 0.0F, 0.0F, w, h, 256, 256, 256, 256, 0xC0FFFFFF);
		g.fill(0, 0, w, h, 0x0C000000 | ICE);
		int drift = (int) ((mc.level.getGameTime() + partial) / 2.0F) % 4;
		for (int y = drift; y < h; y += 4) {
			g.fill(0, y, w, y + 1, 0x14000000);
		}
		int inset = 10;
		int arm = 16;
		int colour = 0xD0000000 | ICE;
		for (int corner = 0; corner < 4; corner++) {
			int x = corner % 2 == 0 ? inset : w - inset;
			int y = corner < 2 ? inset : h - inset;
			int sx = corner % 2 == 0 ? 1 : -1;
			int sy = corner < 2 ? 1 : -1;
			g.fill(Math.min(x, x + sx * arm), y - (sy < 0 ? 1 : 0), Math.max(x, x + sx * arm), y + (sy > 0 ? 1 : 0), colour);
			g.fill(x - (sx < 0 ? 1 : 0), Math.min(y, y + sy * arm), x + (sx > 0 ? 1 : 0), Math.max(y, y + sy * arm), colour);
		}
		Long until = mc.player.getAttached(NightVision.STALKING);
		if (until == null) {
			return;
		}
		int span = mc.player.getAttachedOrElse(NightVision.STALK_SPAN, NightVision.STALK_TIME);
		float left = Mth.clamp((until - mc.level.getGameTime() - partial) / span, 0.0F, 1.0F);
		int barW = 120;
		int bx = (w - barW) / 2;
		g.fill(bx - 1, 7, bx + barW + 1, 11, 0x80000000);
		g.fill(bx, 8, bx + Math.round(barW * left), 10, 0xF0000000 | ICE);
		net.minecraft.network.chat.Component label = net.minecraft.network.chat.Component.translatable("hud.mistinn.stalk",
			(int) Math.ceil(left * span / 20.0F));
		g.text(mc.font, label, (w - mc.font.width(label)) / 2, 14, 0xF0000000 | ICE, true);
	}

	/** The hold on the goggles: a ring of ticks round the crosshair, filling clockwise toward the stalking mode. */
	private static void ring(final GuiGraphicsExtractor g, final float charge) {
		int cx = NightVisionLens.crosshair(g.guiWidth());
		int cy = NightVisionLens.crosshair(g.guiHeight());
		int marks = 24;
		for (int i = 0; i < marks; i++) {
			double a = Math.PI * 2.0 * i / marks - Math.PI / 2.0;
			int x = cx + (int) Math.round(Math.cos(a) * 11.0);
			int y = cy + (int) Math.round(Math.sin(a) * 11.0);
			boolean lit = i < Math.round(charge * marks);
			g.fill(x, y, x + 1, y + 1, lit ? 0xF0000000 | ICE : 0x50FFFFFF);
		}
	}
}
