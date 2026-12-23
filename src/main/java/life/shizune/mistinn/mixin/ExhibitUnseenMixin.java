package life.shizune.mistinn.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import life.shizune.mistinn.dev.DevWorld;
import net.minecraft.server.level.ServerEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A boss put out as an exhibit does not know it is looked at, so its bar stays off the screen. */
@Mixin(ServerEntity.class)
public abstract class ExhibitUnseenMixin {
	@WrapWithCondition(method = "addPairing", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;startSeenByPlayer(Lnet/minecraft/server/level/ServerPlayer;)V"))
	private boolean mistinn$unseen(final Entity entity, final ServerPlayer player) {
		return !DevWorld.exhibit(entity);
	}
}
