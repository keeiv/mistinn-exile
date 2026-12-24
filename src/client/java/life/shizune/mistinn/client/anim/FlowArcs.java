package life.shizune.mistinn.client.anim;

import java.util.List;
import life.shizune.mistinn.client.anim.SwordQi.Cut;
import life.shizune.mistinn.client.anim.SwordQi.Eye;
import life.shizune.mistinn.client.anim.SwordQi.Lay;
import life.shizune.mistinn.client.flow.FlowClient;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.minecraft.world.entity.LivingEntity;

/** What a long sword's moves leave in the air, in the colour its edge has come to. */
final class FlowArcs {
	/** The edge as it was forged, and white, yellow and red. */
	private static final int[] COLOURS = {WeaponStyle.DRAW.cutColor(), 0xFFFFFF, 0xFFD25A, 0xFF5A3C};
	/** The cuts that open in a foe after one has come down through it: how many, how far apart in ticks, how wide. */
	private static final int BLOSSOMS = 5;
	private static final float APART = 1.4F;
	private static final double WIDE = 2.0;

	private FlowArcs() {
	}

	static void add(final List<Cut> cuts, final Eye eye, final LivingEntity hunter, final float partial, final FlowClient.Flowing flow, final int side) {
		if (!flow.move().cuts()) {
			return;
		}
		int colour = COLOURS[Math.clamp(flow.level(), 0, COLOURS.length - 1)];
		boolean whole = flow.move().cut.breaks();
		for (int cut = 0; cut < (int) flow.clip().number("cuts", 1.0F); cut++) {
			float since = flow.tick() - flow.clip().number("cut" + cut + "_at", 0.0F) + 1.0F;
			SwordQi.add(cuts, eye, hunter, partial, SwordQi.lay(WeaponStyle.DRAW, whole, flow.clip(), cut), whole, cut, side,
				since / (whole ? SwordQi.HEAVY_TICKS : SwordQi.LIGHT_TICKS), colour);
		}
		if (flow.move().leaps() && flow.hit()) {
			float since = flow.tick() - flow.move().beat.land() - 1.0F;
			for (int i = 0; i < BLOSSOMS; i++) {
				Lay lay = new Lay(i * 72.0F + 20.0F, 0.1 - 0.12 * (i % 3), WIDE, WIDE, false, colour);
				SwordQi.add(cuts, eye, hunter, partial, lay, true, 1, side, (since - i * APART) / SwordQi.LIGHT_TICKS, colour);
			}
		}
	}
}
