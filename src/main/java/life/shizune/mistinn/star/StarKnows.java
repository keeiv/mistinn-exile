package life.shizune.mistinn.star;

import java.util.stream.Stream;
import life.shizune.mistinn.living.Body;
import life.shizune.mistinn.living.Skeleton;
import life.shizune.mistinn.wits.Act;
import life.shizune.mistinn.wits.Rehearsal;

/** What the starwake knows of itself: where each of its blows goes, gone through once for as long as the game runs. What it does out of the sky it goes by no such thing for. */
final class StarKnows {
	static final Rehearsal BLOWS = new Rehearsal(StarKnows::made, StarFrame::bears, Stream.of(StarMove.values()).filter(move -> move.strikes() && move != StarMove.COMET).toList(),
		StarKnows::aims);

	/** How far ahead of it is what it puts its blades down on. */
	static final float AHEAD = 20.0F;

	private StarKnows() {
	}

	private static float[][] aims(final Act act) {
		if (((StarMove) act).leads()) {
			return new float[][] {{-5.0F, AHEAD}, {-2.5F, AHEAD}, {0.0F, AHEAD}, {2.5F, AHEAD}, {5.0F, AHEAD}};
		}
		return act.aimed() ? Rehearsal.grid(-5.0F, 5.0F, 5, 8.0F, 17.0F, 4) : new float[][] {{0.0F, AHEAD}};
	}

	private static Body made() {
		Body body = new Body(Skeleton.of(Starwake.KIND), StarFrame.BUILD, StarFrame.HOLDS, (x, z, from) -> 0.0);
		body.dress = new StarDress(body.pose.bones);
		return body;
	}
}
