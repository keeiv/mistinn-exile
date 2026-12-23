package life.shizune.mistinn.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import life.shizune.mistinn.weapon.HeavyReach;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** What a light blow sweeps along with whoever it struck is held to the same rule as a heavy one: no one standing by, and no hunter's beast. */
@Mixin(Player.class)
public abstract class PlayerSweepMixin {
	@WrapOperation(method = "doSweepAttack", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/entity/player/Player;isAlliedTo(Lnet/minecraft/world/entity/Entity;)Z"))
	private boolean mistinn$sparesFriends(final Player player, final Entity near, final Operation<Boolean> allied) {
		return allied.call(player, near) || HeavyReach.bystander(player, near) || HeavyReach.kept(player, near);
	}
}
