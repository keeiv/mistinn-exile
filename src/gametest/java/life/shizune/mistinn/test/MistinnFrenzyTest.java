package life.shizune.mistinn.test;

import life.shizune.mistinn.hunt.BeastKind;
import life.shizune.mistinn.hunt.BeastMark;
import life.shizune.mistinn.hunt.HuntKinds;
import life.shizune.mistinn.team.PartyScale;
import life.shizune.mistinn.team.TeamService;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

/** How strong the great beasts grow, and what they do with it. */
public final class MistinnFrenzyTest {
	/** The strongest beast there can be, hunted by a full party, keeps all the health it is given. */
	@GameTest(maxTicks = 20)
	public void noBeastIsCutShort(final GameTestHelper helper) {
		double party = 1.0 + PartyScale.BEAST_HP * (TeamService.MAX_HUNTERS - 1);
		for (BeastKind kind : HuntKinds.all()) {
			double most = kind.health() * BeastMark.VETERAN.health * party;
			helper.assertTrue(most <= PartyScale.CEILING, kind.id + " would have " + most + ", past the most a creature may have");
		}
		helper.succeed();
	}
}
