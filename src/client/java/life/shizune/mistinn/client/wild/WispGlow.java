package life.shizune.mistinn.client.wild;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;

/**
 * One instant of a fen light: a soft teal dot that shines of itself, whatever the dark round it, and is gone in a tick
 * or two, for the light's next to take its place where it has drifted to. Drawn with the game's own plain round particle
 * sprites, tinted, so that nothing is registered for it.
 */
final class WispGlow extends SingleQuadParticle {
	/** Shines at full strength, by day or night, as a glowing thing does. */
	private static final int FULL_BRIGHT = 0xF000F0;

	private final float strength;

	WispGlow(final ClientLevel level, final double x, final double y, final double z, final TextureAtlasSprite sprite, final float size,
		final float strength) {
		super(level, x, y, z, sprite);
		this.lifetime = 2;
		this.gravity = 0.0F;
		this.hasPhysics = false;
		this.xd = 0.0;
		this.yd = 0.0;
		this.zd = 0.0;
		this.quadSize = size;
		this.strength = strength;
		this.setColor(0.42F, 1.0F, 0.86F);
		this.setAlpha(strength);
	}

	@Override
	protected Layer getLayer() {
		return Layer.TRANSLUCENT;
	}

	@Override
	public int getLightCoords(final float partialTick) {
		return FULL_BRIGHT;
	}

	@Override
	public void tick() {
		super.tick();
		this.setAlpha(this.strength * (1.0F - (float) this.age / this.lifetime * 0.5F));
	}
}
