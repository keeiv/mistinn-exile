package life.shizune.mistinn.rouge;

import java.util.stream.Stream;
import life.shizune.mistinn.living.Body;
import life.shizune.mistinn.living.Skeleton;
import life.shizune.mistinn.wits.Rehearsal;

/** What the rougeveil knows of itself: where each of its blows goes, gone through once for as long as the game runs. */
final class RougeKnows {
	static final Rehearsal BLOWS = new Rehearsal(RougeKnows::made, body -> RougeFrame.bears(body, 0.0F), Stream.of(RougeMove.values()).filter(RougeMove::strikes).toList(),
		act -> act.aimed() ? Rehearsal.grid(-5.0F, 5.0F, 5, 9.0F, 17.0F, 4) : new float[][] {{0.0F, 13.0F}});

	private RougeKnows() {
	}

	private static Body made() {
		Body body = new Body(Skeleton.of("rougeveil"), RougeFrame.BUILD, RougeFrame.HOLDS, (x, z, from) -> 0.0);
		body.dress = new RougeDress(body.pose.bones);
		return body;
	}
}
