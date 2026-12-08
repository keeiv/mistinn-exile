package life.shizune.mistinn.client.terra;

import life.shizune.mistinn.terra.CrystalElder;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/** What the crystal drake's model needs to pose it: how far aloft it is, how far into a dive, its pitch, and its bite. */
public class CrystalDrakeRenderState extends LivingEntityRenderState {
	/** 0 on the ground, 1 in the air. */
	public float aloft;
	/** Dead and not yet down. */
	public float falling;
	/** 0 flying level, 1 swept back into a dive. */
	public float swoop;
	/** How far its body is pitched nose-down, in radians (negative: climbing). */
	public float dive;
	/** 0 jaw shut, 1 open to bite. */
	public float bite;
	/** The crown elder's move on the ground (none for a drake), and how many ticks into it. */
	public CrystalElder.Move move = CrystalElder.Move.NONE;
	public float moveAge;
	/** How far its move has taken over from the one before ({@link life.shizune.mistinn.client.anim.PoseCarry}), and whose body it is. */
	public float taken = 1.0F;
	public int id;
}
