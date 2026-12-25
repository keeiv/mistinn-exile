package life.shizune.mistinn.test;

import java.util.List;
import java.util.Optional;
import life.shizune.mistinn.achievement.Achievement;
import life.shizune.mistinn.achievement.AchievementService;
import life.shizune.mistinn.letter.LetterService;
import life.shizune.mistinn.registry.MistinnComponents;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.salt.SaltService;
import life.shizune.mistinn.tier.Tier;
import life.shizune.mistinn.tier.Tiers;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ServerboundEditBookPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.Filterable;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WritableBookContent;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** The letter: what it is made of, where and for how long somebody has to stand, and that nothing they wrote is lost by it. */
public final class MistinnLetterTest {
	private static final int UP = 24;

	private static ItemStack book(final String... pages) {
		ItemStack book = new ItemStack(Items.WRITABLE_BOOK);
		book.set(DataComponents.WRITABLE_BOOK_CONTENT, new WritableBookContent(List.of(pages).stream().map(Filterable::passThrough).toList()));
		return book;
	}

	private static List<String> written(final ItemStack stack) {
		return stack.getOrDefault(DataComponents.WRITABLE_BOOK_CONTENT, WritableBookContent.EMPTY).getPages(false).toList();
	}

	/** Stands there for so many ticks, all of them at once. */
	private static void waits(final ServerPlayer hunter, final int ticks) {
		hunter.setOnGround(true);
		for (int i = 0; i < ticks; i++) {
			LetterService.tick(hunter);
		}
	}

	private static Vec3 platform(final GameTestHelper helper) {
		BlockPos middle = helper.absolutePos(new BlockPos(1, UP, 1));
		for (BlockPos floor : BlockPos.betweenClosed(middle.offset(-6, -1, -2), middle.offset(6, -1, 2))) {
			helper.getLevel().setBlockAndUpdate(floor, Blocks.SMOOTH_STONE.defaultBlockState());
		}
		return Vec3.atBottomCenterOf(middle);
	}

	private static void clear(final GameTestHelper helper) {
		BlockPos middle = helper.absolutePos(new BlockPos(1, UP, 1));
		for (BlockPos floor : BlockPos.betweenClosed(middle.offset(-6, -1, -2), middle.offset(6, 3, 2))) {
			helper.getLevel().setBlockAndUpdate(floor, Blocks.AIR.defaultBlockState());
		}
	}

	@GameTest(maxTicks = 60)
	public void theWindTakesTheBook(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		SaltService.set(hunter, 0);
		// the tests' own floors hang in the air: down to the ground itself, out from under them
		BlockPos ground = helper.getLevel().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, helper.absolutePos(new BlockPos(1, 2, -24)));
		helper.assertTrue(helper.getLevel().canSeeSky(ground.above()) && !LetterService.high(helper.getLevel(), ground), "flat ground is not high: " + ground);
		hunter.snapTo(Vec3.atBottomCenterOf(ground));
		hunter.setItemInHand(InteractionHand.MAIN_HAND, book("a line"));
		waits(hunter, LetterService.STANDS + 40);
		helper.assertTrue(hunter.getMainHandItem().is(Items.WRITABLE_BOOK), "not down on the ground");

		Vec3 high = platform(helper);
		hunter.snapTo(high);
		hunter.setItemInHand(InteractionHand.MAIN_HAND, book(" ", "\n"));
		waits(hunter, LetterService.STANDS + 40);
		helper.assertTrue(hunter.getMainHandItem().is(Items.WRITABLE_BOOK), "nor with nothing written");
		hunter.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WRITABLE_BOOK));
		waits(hunter, LetterService.STANDS + 40);
		helper.assertTrue(hunter.getMainHandItem().is(Items.WRITABLE_BOOK), "nor with a new one");

		hunter.setItemInHand(InteractionHand.MAIN_HAND, book("first page", "", "third"));
		waits(hunter, LetterService.STANDS - 10);
		hunter.snapTo(high.add(5.0, 0.0, 0.0));
		waits(hunter, LetterService.STANDS - 10);
		helper.assertTrue(hunter.getMainHandItem().is(Items.WRITABLE_BOOK), "somebody who walks off begins again");
		hunter.snapTo(high.add(3.5, 0.0, 0.5));
		waits(hunter, 10);
		ItemStack letter = hunter.getMainHandItem();
		helper.assertTrue(letter.is(MistinnItems.HUNTER_LETTER), "two minutes, and a step or two aside: " + letter);
		helper.assertTrue(written(letter).equals(List.of("first page", "", "third")), "every word is on it: " + written(letter));
		helper.assertTrue(Tiers.of(letter) == Tier.VII, "of the seventh tier");
		helper.assertTrue(letter.has(MistinnComponents.UNFALLEN), "it does not speak of a fall there never was");
		helper.assertTrue(AchievementService.has(hunter, Achievement.MESSENGER) && SaltService.get(hunter) == 1119, "earned and paid: " + SaltService.get(hunter));

		// another, in the other hand: a letter, and no salt a second time
		hunter.setItemInHand(InteractionHand.OFF_HAND, book("again"));
		hunter.awardStat(Stats.DEATHS);
		hunter.snapTo(high);
		waits(hunter, LetterService.STANDS + 1);
		helper.assertTrue(hunter.getOffhandItem().is(MistinnItems.HUNTER_LETTER) && SaltService.get(hunter) == 1119, "the first may be lost: " + hunter.getOffhandItem());
		helper.assertTrue(!hunter.getOffhandItem().has(MistinnComponents.UNFALLEN), "and this one may speak of a fall");
		helper.assertTrue(written(hunter.getMainHandItem()).size() == 3, "and the first is as it was");

		// a roof over them
		hunter.setItemInHand(InteractionHand.OFF_HAND, book("under a roof"));
		helper.getLevel().setBlockAndUpdate(BlockPos.containing(high).above(3), Blocks.SMOOTH_STONE.defaultBlockState());
		// the light takes a moment to know of it
		helper.runAfterDelay(20, () -> {
			hunter.snapTo(high);
			waits(hunter, LetterService.STANDS + 40);
			helper.assertTrue(hunter.getOffhandItem().is(Items.WRITABLE_BOOK), "not under a roof");
			clear(helper);
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 60)
	public void aBookStillOpenIsSigned(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		hunter.snapTo(helper.absoluteVec(new Vec3(1.5, 2.0, 1.5)));
		ItemStack letter = new ItemStack(MistinnItems.HUNTER_LETTER);
		letter.set(DataComponents.WRITABLE_BOOK_CONTENT, new WritableBookContent(List.of(Filterable.passThrough("before"))));
		int slot = hunter.getInventory().getSelectedSlot();
		hunter.setItemInHand(InteractionHand.MAIN_HAND, letter);
		hunter.connection.handleEditBook(new ServerboundEditBookPacket(slot, List.of("before", "after"), Optional.of("signed")));
		helper.runAfterDelay(20, () -> {
			ItemStack held = hunter.getMainHandItem();
			helper.assertTrue(held.is(MistinnItems.HUNTER_LETTER) && written(held).equals(List.of("before", "after")), "still a letter, and the last words are on it: " + held + written(held));
			helper.succeed();
		});
	}
}
