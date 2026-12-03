package life.shizune.mistinn.client.wild;

import life.shizune.mistinn.wild.OchreVulture;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/** What the ochre vulture's model needs to pose it: what it is doing, whether it beats its wings, and its pitch. */
public class OchreVultureRenderState extends LivingEntityRenderState {
	public OchreVulture.Mode mode = OchreVulture.Mode.SOAR;
	/** How hard it is beating its wings, 0 (gliding) to 1 (labouring up). */
	public float flap;
	/** How far its nose is down, in degrees: up to a steep stoop in a dive. */
	public float pitch;
}
