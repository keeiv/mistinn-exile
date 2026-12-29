package life.shizune.mistinn.client.mixin;

import life.shizune.mistinn.living.Hands;
import life.shizune.mistinn.living.LivingBeast;
import net.minecraft.client.renderer.debug.EntityHitboxDebugRenderer;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Where the game shows what can be struck (F3 and B), a living body shows every box of it, turned as it is turned: green for what can be broken, grey for the rest. */
@Mixin(EntityHitboxDebugRenderer.class)
public abstract class PartOutlinesMixin {
	@Unique
	private static final int SOUGHT = 0xFF40FF00;
	@Unique
	private static final int OTHER = 0xFFA0A8B0;

	@Inject(method = "showHitboxes", at = @At("TAIL"))
	private void mistinn$parts(final Entity entity, final float partial, final boolean server, final CallbackInfo ci) {
		if (!(entity instanceof LivingBeast beast) || !beast.isAlive()) {
			return;
		}
		Vec3 off = entity.getPosition(partial).subtract(entity.position());
		for (Hands.Box box : beast.hands().boxes()) {
			Vec3[] corners = box.corners();
			for (int from = 0; from < corners.length; from++) {
				for (int bit = 1; bit < corners.length; bit <<= 1) {
					if ((from & bit) == 0) {
						Gizmos.line(corners[from].add(off), corners[from | bit].add(off), box.sought() ? SOUGHT : OTHER);
					}
				}
			}
		}
	}
}
