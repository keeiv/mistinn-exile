package life.shizune.mistinn.test.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import life.shizune.mistinn.test.Costs;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Times each creature's getting ready to be drawn for {@link Costs}: first what it looks like, then its parts handed over. */
@Mixin(EntityRenderDispatcher.class)
public abstract class DrawCostMixin {
	@Unique
	private long mistinn$extracts;
	@Unique
	private long mistinn$submits;

	@Inject(method = "extractEntity", at = @At("HEAD"))
	private void mistinn$extractBegins(final Entity entity, final float partialTicks, final CallbackInfoReturnable<EntityRenderState> cir) {
		this.mistinn$extracts = System.nanoTime();
	}

	@Inject(method = "extractEntity", at = @At("RETURN"))
	private void mistinn$extractEnds(final Entity entity, final float partialTicks, final CallbackInfoReturnable<EntityRenderState> cir) {
		Costs.add(entity.getType(), Costs.Part.EXTRACT, System.nanoTime() - this.mistinn$extracts);
	}

	@Inject(method = "submit", at = @At("HEAD"))
	private void mistinn$submitBegins(final EntityRenderState state, final CameraRenderState camera, final double x, final double y, final double z,
		final PoseStack poseStack, final SubmitNodeCollector collector, final CallbackInfo ci) {
		this.mistinn$submits = System.nanoTime();
	}

	@Inject(method = "submit", at = @At("RETURN"))
	private void mistinn$submitEnds(final EntityRenderState state, final CameraRenderState camera, final double x, final double y, final double z,
		final PoseStack poseStack, final SubmitNodeCollector collector, final CallbackInfo ci) {
		Costs.add(state.entityType, Costs.Part.SUBMIT, System.nanoTime() - this.mistinn$submits);
	}
}
