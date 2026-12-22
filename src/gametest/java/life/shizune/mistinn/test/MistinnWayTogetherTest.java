package life.shizune.mistinn.test;

import life.shizune.mistinn.terra.HomesteadTravel;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** One homeward chip takes along whoever crouches close by, and nobody who does not, or could not go themselves. */
public final class MistinnWayTogetherTest {
	@GameTest
	public void onlyWhoCrouchesCloseBy(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		ServerPlayer friend = MockHunter.in(helper, GameType.SURVIVAL);
		Vec3 at = helper.absoluteVec(new Vec3(1.5, 2.0, 1.5));
		hunter.snapTo(at);
		friend.snapTo(at.add(1.5, 0.0, 0.0));
		boolean standing = HomesteadTravel.company(hunter).contains(friend);
		friend.setShiftKeyDown(true);
		boolean crouched = HomesteadTravel.company(hunter).contains(friend);
		friend.setAttached(HomesteadTravel.READY_AT, helper.getLevel().getGameTime() + 100L);
		boolean cooling = HomesteadTravel.company(hunter).contains(friend);
		friend.removeAttached(HomesteadTravel.READY_AT);
		friend.snapTo(at.add(HomesteadTravel.CLOSE + 2.0, 0.0, 0.0));
		boolean far = HomesteadTravel.company(hunter).contains(friend);
		PlayerList players = helper.getLevel().getServer().getPlayerList();
		players.remove(friend);
		players.remove(hunter);
		helper.assertTrue(crouched, "a teammate crouching close by comes along");
		helper.assertFalse(standing, "one only standing there does not");
		helper.assertFalse(cooling, "nor one who has only just travelled");
		helper.assertFalse(far, "nor one too far off");
		helper.succeed();
	}
}
