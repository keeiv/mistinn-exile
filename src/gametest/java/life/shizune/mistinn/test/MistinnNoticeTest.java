package life.shizune.mistinn.test;

import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.team.UpdateNotice;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

/** A hunter back after a long while reads the newest few updates and how many came before, not a wall of them. */
public final class MistinnNoticeTest {
	@GameTest
	public void onlyTheNewestAreReadOut(final GameTestHelper helper) {
		List<String> ids = UpdateNotice.NOTICES.stream().map(UpdateNotice.Notice::id).toList();
		UpdateNotice.Reading back = UpdateNotice.unread(List.of("coop"));
		helper.assertTrue(back.shown().size() == UpdateNotice.MOST && back.older() == ids.size() - 1 - UpdateNotice.MOST, "the newest few: " + back);
		helper.assertTrue(back.shown().getLast().id().equals(ids.getLast()), "the newest last");
		List<String> most = new ArrayList<>(ids);
		most.removeLast();
		helper.assertTrue(UpdateNotice.unread(most).shown().size() == 1 && UpdateNotice.unread(most).older() == 0, "one new, one read out");
		helper.assertTrue(UpdateNotice.unread(ids).shown().isEmpty(), "nothing new, nothing said");
		helper.succeed();
	}
}
