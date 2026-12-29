package life.shizune.mistinn.client.mixin;

import life.shizune.mistinn.client.enemy.ExecutionView;
import life.shizune.mistinn.client.story.SceneScreen;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** During a story scene the view is the scene's: placed by it and turned on what it watches. */
@Mixin(Camera.class)
public abstract class SceneCameraMixin {
	@Shadow
	protected abstract void setPosition(Vec3 position);

	@Shadow
	protected abstract void setRotation(float yaw, float pitch);

	/**
	 * The drop turns the hunter's own head where they are falling, before the view is set up from
	 * it: the view and what the world draws for it (which turns on where the hunter looks) agree.
	 */
	@Inject(method = "update", at = @At("HEAD"))
	private void mistinn$drop(final DeltaTracker deltaTracker, final CallbackInfo ci) {
		Minecraft mc = Minecraft.getInstance();
		float[] drop = life.shizune.mistinn.client.training.DropCinematic.view(mc, deltaTracker.getGameTimeDeltaPartialTick(false));
		if (drop != null && mc.player != null) {
			mc.player.setYRot(drop[0]);
			mc.player.yRotO = drop[0];
			mc.player.setYHeadRot(drop[0]);
			mc.player.yHeadRotO = drop[0];
			mc.player.setXRot(drop[1]);
			mc.player.xRotO = drop[1];
		}
	}

	/** A fight's opening has its own lens, whatever the hunter's is set to: every screen sees the same picture. */
	@Inject(method = "calculateFov", at = @At("RETURN"), cancellable = true)
	private void mistinn$lens(final float partial, final CallbackInfoReturnable<Float> cir) {
		life.shizune.mistinn.client.still.StillClient.View seen = life.shizune.mistinn.client.still.StillClient.view(partial);
		if (seen != null) {
			cir.setReturnValue(seen.lens());
			return;
		}
		life.shizune.mistinn.client.duel.DuelCutscene opening = life.shizune.mistinn.client.duel.DuelCutscene.current();
		if (opening != null) {
			cir.setReturnValue(opening.fov(partial));
		}
		// the board is seen through one lens by everyone: where the pointer lands is worked out from it
		if (opening == null && life.shizune.mistinn.client.board.BoardView.active()) {
			cir.setReturnValue(life.shizune.mistinn.client.board.BoardView.LENS);
			return;
		}
		// held still, a hunter's speed is nothing, and the game would narrow the lens for it: the two of them are seen as set
		if (opening == null && life.shizune.mistinn.client.path.BindClient.lensKept()) {
			cir.setReturnValue((float) Minecraft.getInstance().options.fov().get().intValue());
		}
	}

	/**
	 * Whatever takes the eye from the hunter takes it as soon as the game has set it on them, before it works out what is
	 * in view: what the world leaves undrawn is decided from where the eye really is. Moved any later, the shot is drawn
	 * without whatever ground the hunter themselves was not looking at.
	 */
	@Inject(method = "update", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;alignWithEntity(F)V", shift = At.Shift.AFTER))
	private void mistinn$placed(final DeltaTracker deltaTracker, final CallbackInfo ci) {
		if (life.shizune.mistinn.client.board.BoardView.hung()) {
			float partial = deltaTracker.getGameTimeDeltaPartialTick(false);
			this.setPosition(life.shizune.mistinn.client.board.BoardView.eye(partial));
			this.setRotation(life.shizune.mistinn.client.board.BoardView.turn(), life.shizune.mistinn.client.board.BoardView.TILT);
		}
		life.shizune.mistinn.client.still.StillClient.View shot = life.shizune.mistinn.client.still.StillClient.view(deltaTracker.getGameTimeDeltaPartialTick(false));
		if (shot != null) {
			this.mistinn$aim(shot.eye(), shot.look());
		}
		this.mistinn$scene(deltaTracker.getGameTimeDeltaPartialTick(false));
	}

	@Unique
	private void mistinn$scene(final float partial) {
		if (life.shizune.mistinn.client.board.BoardView.hung() || life.shizune.mistinn.client.still.StillClient.outside()) {
			// already over the board (above): no other shot takes the eye from it
			return;
		}
		life.shizune.mistinn.client.duel.DuelCutscene opening = life.shizune.mistinn.client.duel.DuelCutscene.current();
		if (opening != null) {
			Vec3[] view = opening.frame(partial);
			this.mistinn$aim(view[0], view[1]);
			return;
		}
		life.shizune.mistinn.client.naval.NavalIntro intro = life.shizune.mistinn.client.naval.NavalIntro.current();
		if (intro != null) {
			Vec3 eye = intro.eye(partial);
			if (eye != null) {
				this.mistinn$aim(eye, intro.target());
				return;
			}
		}
		SceneScreen scene = SceneScreen.current();
		if (scene == null) {
			ExecutionView.Shot shot = ExecutionView.shot(Minecraft.getInstance(), partial);
			if (shot != null) {
				this.mistinn$aim(shot.eye(), shot.lookAt());
				return;
			}
			Vec3[] held = life.shizune.mistinn.client.path.BindClient.shot(Minecraft.getInstance(), partial);
			if (held != null) {
				this.mistinn$aim(held[0], held[1]);
				return;
			}
			// on their back the eye is where the head lies; where it looks is still the hunter's own
			Vec3 lying = life.shizune.mistinn.client.path.FlooredView.eye(Minecraft.getInstance(), partial);
			if (lying != null) {
				float[] look = life.shizune.mistinn.client.path.FlooredView.look(Minecraft.getInstance(), partial);
				this.setPosition(lying);
				this.setRotation(look[0], look[1]);
			}
			return;
		}
		Vec3 eye = scene.eye(partial);
		if (eye != null) {
			this.mistinn$aim(eye, scene.target());
		}
	}

	private void mistinn$aim(final Vec3 eye, final Vec3 target) {
		Vec3 look = target.subtract(eye);
		float yaw = (float) Math.toDegrees(Math.atan2(look.z, look.x)) - 90.0F;
		float pitch = (float) -Math.toDegrees(Math.atan2(look.y, Math.sqrt(look.x * look.x + look.z * look.z)));
		this.setPosition(eye);
		this.setRotation(yaw, pitch);
	}
}
