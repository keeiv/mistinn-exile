package life.shizune.mistinn.test;

import life.shizune.mistinn.hunt.BeastElement;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.GameType;

/** A paralysed hunter stays on the ground, and has their jump back once it lets go. */
public final class MistinnBeastLockTest {
	@GameTest(maxTicks = 200)
	public void paralysisHoldsYouDown(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		double before = hunter.getAttributeValue(Attributes.JUMP_STRENGTH);
		// off the ground, so it cannot be the one in a hundred that throws them
		hunter.setOnGround(false);
		BeastElement.PARALYSIS.afflict(helper.getLevel(), hunter, null, 1.0F);
		double y = hunter.getDeltaMovement().y;
		hunter.jumpFromGround();
		helper.assertTrue(hunter.getDeltaMovement().y <= y, "locked, the legs do not jump: " + hunter.getDeltaMovement().y);
		helper.runAfterDelay(BeastElement.LOCK + 5, () -> {
			helper.assertTrue(hunter.getAttributeValue(Attributes.JUMP_STRENGTH) == before, "and are the hunter's own again afterwards");
			helper.succeed();
		});
	}
}
