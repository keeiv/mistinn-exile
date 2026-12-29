package life.shizune.mistinn.mixin;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Predicate;
import life.shizune.mistinn.living.Shots;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A shot meets a creature with a body in it by its parts ({@link Shots}). */
@Mixin(ProjectileUtil.class)
public abstract class ShotPartsMixin {
	@Inject(method = "getEntityHitResult(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;"
		+ "Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;F)Lnet/minecraft/world/phys/EntityHitResult;", at = @At("RETURN"), cancellable = true)
	private static void mistinn$parts(final Level level, final Entity source, final Vec3 from, final Vec3 to, final AABB area, final Predicate<Entity> asks,
		final float margin, final CallbackInfoReturnable<EntityHitResult> cir) {
		EntityHitResult found = cir.getReturnValue();
		EntityHitResult first = Shots.met(level, source, from, to, asks, margin, found);
		if (first != found) {
			cir.setReturnValue(first);
		}
	}

	@Inject(method = "getManyEntityHitResult(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;"
		+ "Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;FLnet/minecraft/world/level/ClipContext$Block;ZZ)Ljava/util/Collection;", at = @At("RETURN"), cancellable = true)
	private static void mistinn$manyParts(final Level level, final Entity source, final Vec3 from, final Vec3 to, final AABB area, final Predicate<Entity> asks,
		final float margin, final ClipContext.Block clips, final boolean within, final boolean surface, final CallbackInfoReturnable<Collection<EntityHitResult>> cir) {
		EntityHitResult met = Shots.met(level, source, from, to, asks, margin, null);
		if (met != null) {
			List<EntityHitResult> all = new ArrayList<>(cir.getReturnValue());
			all.add(met);
			cir.setReturnValue(all);
		}
	}
}
