package life.shizune.mistinn.mixin;

import life.shizune.mistinn.enemy.Clatter;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Whatever the game counts as a stir in the world is told to {@link Clatter}, for the creatures that hunt by ear. */
@Mixin(ServerLevel.class)
public abstract class StirredMixin {
	@Inject(method = "gameEvent(Lnet/minecraft/core/Holder;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/level/gameevent/GameEvent$Context;)V", at = @At("HEAD"))
	private void mistinn$heard(final Holder<GameEvent> event, final Vec3 at, final GameEvent.Context context, final CallbackInfo ci) {
		Clatter.stirred((ServerLevel) (Object) this, event, at, context);
	}
}
