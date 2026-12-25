package life.shizune.mistinn.registry;

import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;

/** The mod's own particles. */
public final class MistinnParticles {
	/** The game's own sweep of a sword, in a colour. */
	public static final ParticleType<ColorParticleOption> SWEEP = Registry.register(BuiltInRegistries.PARTICLE_TYPE, Mistinn.id("sweep"),
		FabricParticleTypes.complex(ColorParticleOption::codec, ColorParticleOption::streamCodec));

	/** Petals of orange blossom, and a fleck of peel among them, on a wind of their own. */
	public static final SimpleParticleType ORANGE_BLOSSOM = Registry.register(BuiltInRegistries.PARTICLE_TYPE, Mistinn.id("orange_blossom"), FabricParticleTypes.simple());

	private MistinnParticles() {
	}

	public static void init() {
	}

	/** The sweep this weapon leaves; one of no branch leaves a blade's. */
	public static ColorParticleOption sweep(final ItemStack weapon) {
		WeaponStyle style = WeaponStyle.of(weapon);
		return ColorParticleOption.create(SWEEP, 0xFF000000 | (style == null ? WeaponStyle.SLASH : style).cutColor());
	}
}
