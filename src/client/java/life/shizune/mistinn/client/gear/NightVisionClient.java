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
 * the same shape, solid white whatever the light, its armour and what it holds not drawn. A creature behind a wall is hidden by the
 * wall as before, so only those the hunter can see stand out.
 */
public final class NightVisionClient implements HudElement {
	/** A creature drawn white this frame. */
	public static final RenderStateDataKey<Boolean> WHITE = RenderStateDataKey.create(() -> "mistinn:night_vision_white");
	private static final Identifier VIGNETTE = Mistinn.id("textures/misc/night_vision_vignette.png");
	/** How far off a creature is still drawn white, in blocks. */
	private static final double RANGE = 96.0;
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

	/** Whether the hunter wears them, switched on. */
	public static boolean switchedOn(final Minecraft mc) {
		return mc.player != null && NightVision.on(mc.player) && NightVision.is(life.shizune.mistinn.client.grid.GridPanel.inventory(mc.player).mask());
	}

	public static void tick(final Minecraft mc) {
		previous = level;
		level = switchedOn(mc) ? Math.min(1.0F, level + 1.0F / UP) : Math.max(0.0F, level - 1.0F / DOWN);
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
	}

	// ── Creatures, white ──────────────────────────────────────────

	/** Whether this creature is drawn white now: a creature of the mist, visible, within reach of the tube. */
	public static boolean whitens(final LivingEntity entity) {
		Minecraft mc = Minecraft.getInstance();
		return level >= 0.5F && entity instanceof Enemy && !entity.isInvisible() && mc.player != null && entity != mc.player
			&& entity.distanceToSqr(mc.player) < RANGE * RANGE;
	}

	/**
	 * How a creature drawn white is drawn: its texture's white twin, the way glowing eyes are (cut out where the texture
	 * is clear, added to what lies behind, neither lit nor shaded), so it is white through and through.
	 */
	public static RenderType whiteType(final Identifier texture) {
		return RenderTypes.eyes(white(texture));
	}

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
		float p = level(deltaTracker.getGameTimeDeltaPartialTick(true));
		if (mc.player == null || p <= 0.0F || !mc.options.getCameraType().isFirstPerson()) {
			return;
		}
		int alpha = Math.round(255 * p);
		g.blit(RenderPipelines.GUI_TEXTURED, VIGNETTE, 0, 0, 0.0F, 0.0F, g.guiWidth(), g.guiHeight(), 256, 256, 256, 256, alpha << 24 | 0xFFFFFF);
	}
}
