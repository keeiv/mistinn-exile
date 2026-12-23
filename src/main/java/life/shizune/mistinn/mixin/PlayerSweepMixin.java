package life.shizune.mistinn.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.registry.MistinnParticles;
import life.shizune.mistinn.weapon.HeavyReach;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * What a light blow sweeps along with whoever it struck is held to the same rule as a heavy one: no one standing by, and no
 * hunter's beast. The arc it leaves is the mod's weapons' own colour.
 */
@Mixin(Player.class)
public abstract class PlayerSweepMixin {
	@WrapOperation(method = "doSweepAttack", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/entity/player/Player;isAlliedTo(Lnet/minecraft/world/entity/Entity;)Z"))
	private boolean mistinn$sparesFriends(final Player player, final Entity near, final Operation<Boolean> allied) {
		return allied.call(player, near) || HeavyReach.bystander(player, near) || HeavyReach.kept(player, near);
	}

	@WrapOperation(method = "doSweepAttack", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/server/level/ServerLevel;sendParticles(Lnet/minecraft/core/particles/ParticleOptions;DDDIDDDD)I"))
	private int mistinn$inItsColour(final ServerLevel level, final ParticleOptions arc, final double x, final double y, final double z, final int count,
		final double dx, final double dy, final double dz, final double speed, final Operation<Integer> shown) {
		ItemStack weapon = ((Player) (Object) this).getMainHandItem();
		if (WeaponStyle.of(weapon) != null) {
			// the swing itself leaves its arc: not a second one over it
			return 0;
		}
		boolean ours = BuiltInRegistries.ITEM.getKey(weapon.getItem()).getNamespace().equals(Mistinn.MOD_ID);
		return shown.call(level, ours ? MistinnParticles.sweep(weapon) : arc, x, y, z, count, dx, dy, dz, speed);
	}
}
