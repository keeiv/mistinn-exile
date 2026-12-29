package life.shizune.mistinn.client.dragon;

import java.util.List;
import life.shizune.mistinn.dragon.GhostFire;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** What is needed to draw one of the white dragon's lamps. */
public final class GhostFireState extends EntityRenderState {
	public GhostFire.State doing = GhostFire.State.KEPT;
	public GhostFire.State before = GhostFire.State.KEPT;
	/** How long it has done that, in ticks, and how long it has been there at all. */
	public float age;
	public float time;
	public int number;
	/** Which way it goes, in blocks a tick. */
	public Vec3 goes = Vec3.ZERO;
	/** The way it was going when it last went anywhere. */
	public Vec3 went = Vec3.ZERO;
	/** Where the bone it is tied to is from it; null for no thread. */
	public @Nullable Vec3 tied;
	public float strain;
	/** Where it has lately been, from where it is: the last first. */
	public List<Vec3> trail = List.of();
}
