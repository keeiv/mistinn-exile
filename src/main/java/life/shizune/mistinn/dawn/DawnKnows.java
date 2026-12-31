package life.shizune.mistinn.dawn;

import java.util.stream.Stream;
import life.shizune.mistinn.living.Body;
import life.shizune.mistinn.living.Skeleton;
import life.shizune.mistinn.wits.Rehearsal;

/** What the dawnmane knows of itself: where each of its blows goes, gone through once for as long as the game runs. */
final class DawnKnows {
	static final Rehearsal BLOWS = new Rehearsal(DawnKnows::made, body -> DawnFrame.bears(body, 0.5F, 0.2F, true),
		Stream.of(DawnMove.values()).filter(move -> move.clip() != null && move.when() != null && move != DawnMove.TREAD).toList(),
		act -> act == DawnMove.BITE ? Rehearsal.grid(-5.0F, 5.0F, 5, 10.0F, 17.0F, 4) : act.aimed() ? Rehearsal.grid(-4.0F, 4.0F, 3, 10.0F, 17.0F, 3) : new float[][] {{0.0F, 13.0F}});

	private DawnKnows() {
	}

	private static Body made() {
		Body body = new Body(Skeleton.of("dawnmane"), DawnFrame.BUILD, DawnFrame.HOLDS, (x, z, from) -> 0.0);
		body.dress = new DawnDress(body.pose.bones);
		return body;
	}
}
