package life.shizune.mistinn.test;

import life.shizune.mistinn.team.DownService;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.level.GameType;

/** A hunter on the ground loses time to a blow, never to what only goes on working in them. */
public final class MistinnDownMercyTest {
	private static final int LEFT = 1200;

	@GameTest(maxTicks = 40)
	public void onlyBlowsCostTime(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		Zombie zombie = helper.spawn(EntityTypes.ZOMBIE, 2, 2, 2);
		int poisoned = left(helper, hunter, helper.getLevel().damageSources().magic());
		int burnt = left(helper, hunter, helper.getLevel().damageSources().onFire());
		int starved = left(helper, hunter, helper.getLevel().damageSources().starve());
		int struck = left(helper, hunter, helper.getLevel().damageSources().mobAttack(zombie));
		int inLava = left(helper, hunter, helper.getLevel().damageSources().lava());
		helper.assertTrue(poisoned == LEFT && burnt == LEFT && starved == LEFT, "ailments cost nothing: " + poisoned + ", " + burnt + ", " + starved);
		helper.assertTrue(struck == LEFT - DownService.HIT_PENALTY && inLava == struck, "a blow and lava do: " + struck + ", " + inLava);
		hunter.removeAttached(DownService.DOWN);
		zombie.discard();
		helper.succeed();
	}

	/** The time a hunter freshly down has left after one hit of this kind. */
	private static int left(final GameTestHelper helper, final ServerPlayer hunter, final DamageSource source) {
		long now = helper.getLevel().getGameTime();
		hunter.setAttached(DownService.DOWN, new DownService.Down(LEFT, now - 100, now - 100, -1, 0, false));
		DownService.hitWhileDown(hunter, source);
		return DownService.get(hunter).left();
	}
}
