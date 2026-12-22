package life.shizune.mistinn.test;

import life.shizune.mistinn.hardship.Hardship;
import life.shizune.mistinn.registry.MistinnAttachments;
import life.shizune.mistinn.registry.MistinnBlocks;
import life.shizune.mistinn.residue.DeathMark;
import life.shizune.mistinn.residue.OldStones;
import life.shizune.mistinn.residue.ResidueService;
import life.shizune.mistinn.salt.SaltService;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** A second fall takes the salt of the first stone, never the way back to what is in it. */
public final class MistinnOldStonesTest {
	@GameTest(maxTicks = 40)
	public void theOldStoneKeepsItsMark(final GameTestHelper helper) {
		ServerPlayer player = MockHunter.in(helper, GameType.SURVIVAL);
		player.getInventory().setItem(0, new ItemStack(Items.DIAMOND_SWORD));
		SaltService.set(player, 300);
		DeathMark first = fall(helper, player, new Vec3(1.5, 2.0, 1.5));
		helper.assertTrue(OldStones.of(player).isEmpty(), "the newest stone is marked as residue, not as an old one");

		// on the way back, with nothing but a little salt
		SaltService.set(player, 20);
		DeathMark second = fall(helper, player, new Vec3(5.5, 2.0, 5.5));
		helper.assertTrue(OldStones.of(player).size() == 1 && OldStones.of(player).getFirst().equals(first), "the first stone is still marked: " + OldStones.of(player));

		helper.assertTrue(second.salt() == 20 + OldStones.kept(Hardship.of(player), first.salt()) && second.salt() > 20, "part of the first's salt came along: " + second.salt());
		helper.assertTrue(OldStones.kept(Hardship.EASY, 80) == 40 && OldStones.kept(Hardship.RUST_ANCHOR, 80) == 0, "more on easy, none at the Rust Anchor");

		// the third had nothing in it either: only stones with things are kept in mind
		fall(helper, player, new Vec3(1.5, 2.0, 5.5));
		helper.assertTrue(OldStones.of(player).size() == 1, "an empty stone is not: " + OldStones.of(player));

		BlockPos old = first.pos().pos();
		helper.assertTrue(helper.getLevel().getBlockState(old).is(MistinnBlocks.GRAVESTONE), "it still stands");
		int salt = SaltService.get(player);
		ResidueService.open(player, old);
		helper.assertTrue(SaltService.get(player) == salt, "its salt is gone");
		helper.assertItemEntityPresent(Items.DIAMOND_SWORD, helper.relativePos(old), 3.0);
		helper.assertTrue(OldStones.of(player).isEmpty(), "and opened, it is marked no more");
		helper.assertTrue(second.serial() == first.serial() + 1, "each fall its own stone");
		helper.killAllEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class);
		helper.assertEntityNotPresent(EntityTypes.ITEM);
		helper.succeed();
	}

	/** The hunter's things and salt go into a stone where they stand, as at a fall. */
	private static DeathMark fall(final GameTestHelper helper, final ServerPlayer player, final Vec3 at) {
		player.snapTo(helper.absoluteVec(at));
		ResidueService.collect(player);
		ResidueService.onDeath(player);
		ResidueService.placeNow();
		return player.getAttachedOrThrow(MistinnAttachments.DEATH_MARK);
	}
}
