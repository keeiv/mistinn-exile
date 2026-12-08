package life.shizune.mistinn.client.keeper;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.jspecify.annotations.Nullable;

/** What the Rust Wheel is drawn from: how far the wheel has turned, its move, and whether it is stuck or broken. */
public class RustWheelRenderState extends LivingEntityRenderState {
	public float turned;
	public @Nullable String move;
	public float moveTicks;
	public int moveWindup;
	public int moveLength;
	public boolean stuck;
	public boolean broken;
	public int momentum;
	/** How far what it does now has taken over from what it was cut off in ({@link life.shizune.mistinn.client.anim.PoseCarry}), and whose body it is. */
	public float taken = 1.0F;
	public int id;
}
