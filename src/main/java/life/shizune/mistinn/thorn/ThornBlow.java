package life.shizune.mistinn.thorn;

import life.shizune.mistinn.registry.MistinnItems;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** A blow of its on another great beast: it falls where it falls, and is an edge or a weight to whatever minds the one more than the other. */
final class ThornBlow extends DamageSource {
	private final Vec3 from;
	private final boolean heavy;

	ThornBlow(final Thorncrown crown, final Vec3 from, final boolean heavy) {
		super(crown.damageSources().mobAttack(crown).typeHolder(), null, crown);
		this.from = from;
		this.heavy = heavy;
	}

	@Override
	public Vec3 getSourcePosition() {
		return this.from;
	}

	@Override
	public Vec3 sourcePositionRaw() {
		return this.from;
	}

	@Override
	public @Nullable ItemStack getWeaponItem() {
		return this.heavy ? new ItemStack(MistinnItems.TIDE_MAUL) : null;
	}
}
