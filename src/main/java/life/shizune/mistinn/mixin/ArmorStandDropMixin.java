package life.shizune.mistinn.mixin;

import life.shizune.mistinn.gear.StandGear;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.decoration.ArmorStand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A broken armour stand lets go of the mask, the rig and the pack hung on it along with its armour. */
@Mixin(ArmorStand.class)
public abstract class ArmorStandDropMixin {
	@Inject(method = "brokenByAnything", at = @At("TAIL"))
	private void mistinn$dropGear(final ServerLevel level, final DamageSource source, final CallbackInfo ci) {
		StandGear.drop(level, (ArmorStand) (Object) this);
	}
}
