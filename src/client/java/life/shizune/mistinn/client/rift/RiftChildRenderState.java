package life.shizune.mistinn.client.rift;

import life.shizune.mistinn.rift.RiftChild;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/** What the rift's child's model needs to pose it: the work it is in and how long it has gone on. */
public class RiftChildRenderState extends LivingEntityRenderState {
	/** The work it is in. */
	public RiftChild.Move move = RiftChild.Move.NONE;
	/** Ticks since the work began. */
	public float moveAge;
	/** How far its move has taken over from the one before ({@link life.shizune.mistinn.client.anim.PoseCarry}), and whose body it is. */
	public float taken = 1.0F;
	public int id;
}
