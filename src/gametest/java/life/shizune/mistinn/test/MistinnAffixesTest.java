package life.shizune.mistinn.test;

import java.util.List;
import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.body.WoundService;
import life.shizune.mistinn.elite.Affix;
import life.shizune.mistinn.elite.EliteService;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.GameType;

/** What each of the later affixes does, one at a time. */
public final class MistinnAffixesTest {
	/** A bonebreaker's blow on an arm breaks it; one on the chest has no bone to break, and an ordinary elite's does not. */
	@GameTest(maxTicks = 40)
	public void bonesBreak(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		Mob plain = elite(helper, Affix.SWIFT);
		Mob breaker = elite(helper, Affix.BONEBREAKER);
		boolean ordinary;
		boolean chest;
		boolean arm;
		EliteService.certain = true;
		try {
			ordinary = strike(hunter, plain, BodyPart.LEFT_ARM);
			strike(hunter, breaker, BodyPart.TORSO);
			chest = WoundService.get(hunter).get(BodyPart.TORSO).fractured();
			arm = strike(hunter, breaker, BodyPart.LEFT_ARM);
		} finally {
			EliteService.certain = false;
		}
		boolean bled = WoundService.get(hunter).get(BodyPart.LEFT_ARM).bleeding();
		plain.discard();
		breaker.discard();
		hunter.level().getServer().getPlayerList().remove(hunter);
		helper.assertFalse(ordinary, "another elite's blow breaks nothing");
		helper.assertFalse(chest, "there is no limb to break in the chest");
		helper.assertTrue(arm, "a bonebreaker's breaks the arm it lands on");
		helper.assertFalse(bled, "and opens no wound besides");
		helper.succeed();
	}

	/** Lands a light blow of this creature's on a part, and says whether that part is broken after it. */
	private static boolean strike(final ServerPlayer hunter, final Mob mob, final BodyPart part) {
		EliteService.struck(hunter, BodyService.Hit.on(part, false), hunter.damageSources().mobAttack(mob), 1.0F);
		return WoundService.get(hunter).get(part).fractured();
	}

	private static Mob elite(final GameTestHelper helper, final Affix affix) {
		Mob mob = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, new BlockPos(3, 2, 3));
		EliteService.make(mob, List.of(affix));
		return mob;
	}
}
