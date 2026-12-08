package life.shizune.mistinn.client.terra;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/** What the crystal sheep's model needs: whether it is shorn, and how far its head is down to ram, 0 to 1. */
public class CrystalSheepRenderState extends LivingEntityRenderState {
	public boolean shorn;
	public float angry;
}
