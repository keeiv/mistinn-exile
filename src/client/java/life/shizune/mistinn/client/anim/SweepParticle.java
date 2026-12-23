package life.shizune.mistinn.client.anim;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.util.LightCoordsUtil;

/** The game's own sweep of a sword, in the colour it is given: always at its full brightness, so that the colour is the same every time. */
public final class SweepParticle extends SingleQuadParticle {
	private static final int TICKS = 4;

	private final SpriteSet sprites;

	public SweepParticle(final ClientLevel level, final double x, final double y, final double z, final ColorParticleOption color, final SpriteSet sprites) {
		super(level, x, y, z, 0.0, 0.0, 0.0, sprites.first());
		this.sprites = sprites;
		this.lifetime = TICKS;
		this.quadSize = 1.0F;
		this.setColor(color.getRed(), color.getGreen(), color.getBlue());
		this.setSpriteFromAge(sprites);
	}

	@Override
	public int getLightCoords(final float partial) {
		return LightCoordsUtil.FULL_BRIGHT;
	}

	@Override
	public void tick() {
		this.xo = this.x;
		this.yo = this.y;
		this.zo = this.z;
		if (this.age++ >= this.lifetime) {
			this.remove();
		} else {
			this.setSpriteFromAge(this.sprites);
		}
	}

	@Override
	public Layer getLayer() {
		return Layer.OPAQUE;
	}
}
