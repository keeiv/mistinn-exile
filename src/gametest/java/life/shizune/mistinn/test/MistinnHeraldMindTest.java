package life.shizune.mistinn.test;

import java.util.Set;
import life.shizune.mistinn.registry.MistinnEntities;
import life.shizune.mistinn.rift.HeraldMind;
import life.shizune.mistinn.rift.RiftHerald;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/**
 * The Rift Herald watches its quarry: its ring falls where they are going, another on the side they keep going to, and a
 * hunter whose hands are full is hauled in then.
 */
public final class MistinnHeraldMindTest {
	/** A hunter on the move has the ring laid ahead of them, most of the way they are going and never far. */
	@GameTest(maxTicks = 20)
	public void leadsTheWay(final GameTestHelper helper) {
		HeraldMind mind = new HeraldMind();
		Vec3 at = Vec3.ZERO;
		helper.assertTrue(mind.lead(at, 30).equals(at), "one seen nowhere yet is struck where they stand");
		for (int i = 0; i < HeraldMind.TRAIL; i++) {
			at = new Vec3(0.2 * i, 64.0, 0.0);
			mind.watch(at);
		}
		Vec3 ahead = mind.lead(at, 30);
		helper.assertTrue(Math.abs(ahead.x - at.x - 0.2 * 30 * HeraldMind.LEAD) < 1.0E-6 && ahead.y == at.y && ahead.z == at.z,
			"walking east at a fifth of a block a tick, the ring is laid 4.8 east: " + ahead.subtract(at));
		HeraldMind fast = new HeraldMind();
		for (int i = 0; i < HeraldMind.TRAIL; i++) {
			fast.watch(new Vec3(0.0, 64.0, 0.6 * i));
		}
		Vec3 far = fast.lead(new Vec3(0.0, 64.0, 5.4), 30);
		helper.assertTrue(Math.abs(far.z - 5.4 - HeraldMind.LEAD_MOST) < 1.0E-6, "and a sprint is led no further than six: " + far);
		helper.succeed();
	}

	/** Where a hunter goes from a ring under them is kept, and once it is a habit a ring is laid there to meet them. */
	@GameTest(maxTicks = 20)
	public void meetsTheHabit(final GameTestHelper helper) {
		Vec3 herald = Vec3.ZERO;
		Vec3 centre = new Vec3(0.0, 0.0, 10.0);
		// looking south from the Herald, its left is east
		helper.assertTrue(HeraldMind.way(centre, herald, new Vec3(3.0, 0.0, 10.0)) == HeraldMind.Way.LEFT
			&& HeraldMind.way(centre, herald, new Vec3(-3.0, 0.0, 10.0)) == HeraldMind.Way.RIGHT
			&& HeraldMind.way(centre, herald, new Vec3(0.0, 0.0, 13.0)) == HeraldMind.Way.AWAY
			&& HeraldMind.way(centre, herald, new Vec3(0.0, 0.0, 7.0)) == HeraldMind.Way.IN
			&& HeraldMind.way(centre, herald, new Vec3(0.5, 0.0, 10.3)) == HeraldMind.Way.STAY, "the five ways read right");
		HeraldMind mind = new HeraldMind();
		mind.struck(centre, herald, new Vec3(3.0, 0.0, 10.0));
		helper.assertTrue(mind.meet(centre, herald) == null, "once is not a habit");
		mind.struck(centre, herald, new Vec3(2.5, 0.0, 9.0));
		Vec3 meet = mind.meet(centre, herald);
		helper.assertTrue(meet != null && Math.abs(meet.x - HeraldMind.SIDE_REACH) < 1.0E-6 && Math.abs(meet.z - 10.0) < 1.0E-6,
			"twice to its left, and the next ring waits there: " + meet);
		mind.struck(centre, herald, new Vec3(0.0, 0.0, 13.0));
		mind.struck(centre, herald, new Vec3(0.0, 0.0, 13.5));
		mind.struck(centre, herald, new Vec3(0.2, 0.0, 14.0));
		helper.assertTrue(mind.habit() == HeraldMind.Way.AWAY, "and a hunter who changes their ways is followed: " + mind.habit());
		// a ring laid three ahead of a walking hunter, who then only stopped where they stood: not a dodge
		HeraldMind still = new HeraldMind();
		Vec3 stood = new Vec3(0.0, 0.0, 10.0);
		for (int i = 0; i < 3; i++) {
			still.struck(stood, herald, stood.add(0.2, 0.0, 0.1));
		}
		helper.assertTrue(still.habit() == null, "one who only stopped is not taken to dodge: " + still.habit());
		helper.assertTrue(!HeraldMind.acts(life.shizune.mistinn.hardship.Ferocity.MADE) && !HeraldMind.acts(life.shizune.mistinn.hardship.Ferocity.GENTLE)
			&& HeraldMind.acts(life.shizune.mistinn.hardship.Ferocity.MERCILESS) && HeraldMind.acts(life.shizune.mistinn.hardship.Ferocity.VETERAN),
			"and all of it is acted on only in Rust Anchor and at 歷戰");
		helper.succeed();
	}

	/**
	 * In a world that fights as made, a hunter drinking a few blocks off is not hauled in for it: the Herald waits as it
	 * always has (Rust Anchor's haul is the same rule, read by {@link HeraldMind#acts}; the world's hardship is not changed
	 * here, as the tests beside this one share it).
	 */
	@GameTest(maxTicks = 80)
	public void notHauledAsMade(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		Vec3 at = helper.absoluteVec(new Vec3(1.5, 1.0, 1.5));
		hunter.teleportTo(helper.getLevel(), at.x, at.y, at.z, Set.of(), 0.0F, 0.0F, true);
		hunter.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.POTION));
		hunter.startUsingItem(InteractionHand.MAIN_HAND);
		RiftHerald herald = MistinnEntities.RIFT_HERALD.create(helper.getLevel(), EntitySpawnReason.COMMAND);
		helper.assertTrue(herald != null, "a Herald can be made");
		herald.snapTo(at.x, at.y, at.z + 5.0, 180.0F, 0.0F);
		herald.setTarget(hunter);
		helper.getLevel().addFreshEntity(herald);
		boolean[] hauled = new boolean[1];
		helper.onEachTick(() -> {
			hauled[0] |= herald.cast() == RiftHerald.Cast.DRAG;
			if (!hunter.isUsingItem()) {
				// a heavy blow of its own broke the drink off: they drink again
				hunter.startUsingItem(InteractionHand.MAIN_HAND);
			}
		});
		helper.runAfterDelay(60, () -> {
			helper.assertTrue(HeraldMind.acts(life.shizune.mistinn.hardship.Ferocity.of(helper.getLevel())) || !hauled[0],
				"a world as made has no haul for a hunter caught drinking: target " + (herald.getTarget() == hunter) + ", drinking " + hunter.isUsingItem());
			helper.assertTrue(herald.getTarget() == hunter, "the hunter was its quarry all along: " + herald.getTarget());
			helper.succeed();
		});
	}
}
