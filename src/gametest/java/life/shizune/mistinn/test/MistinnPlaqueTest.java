package life.shizune.mistinn.test;

import java.util.List;
import java.util.Map;
import life.shizune.mistinn.grid.Carried;
import life.shizune.mistinn.hunt.GreatBeast;
import life.shizune.mistinn.hunt.HuntLog;
import life.shizune.mistinn.hunt.HuntPlaque;
import life.shizune.mistinn.hunt.HuntPlaqueBlockEntity;
import life.shizune.mistinn.registry.HuntBlocks;
import life.shizune.mistinn.registry.HuntItems;
import life.shizune.mistinn.registry.MistinnComponents;
import life.shizune.mistinn.salt.SaltService;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;

/** 狩獵銘牌: cut only for whoever has all four of a kind's marks, and what is cut stays cut, on the wall and off it. */
public final class MistinnPlaqueTest {
	/** All four marks of a kind. */
	static final HuntLog.Line MARKED = new HuntLog.Line(GreatBeast.LARGEST, GreatBeast.SMALLEST, 2400, 3000, 2, 5, 6000);

	@GameTest
	public void onlyForAllFourMarks(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		SaltService.set(hunter, HuntPlaque.SALT);
		HuntLog.Line three = new HuntLog.Line(MARKED.largest(), MARKED.smallest(), MARKED.quickest(), MARKED.alone(), 0, 5, 6000);
		hunter.setAttached(HuntLog.LOG, new HuntLog.Log(Map.of("cinderback", three, "stormhide", MARKED)));
		helper.assertTrue(HuntPlaque.cut(hunter, "cinderback") == HuntPlaque.Result.MARKS && HuntPlaque.cut(hunter, "no_such_beast") == HuntPlaque.Result.MARKS, "three will not do");
		helper.assertTrue(HuntPlaque.cut(hunter, "stormhide") == HuntPlaque.Result.DONE && SaltService.get(hunter) == 0, "four will, for salt");
		helper.assertTrue(HuntPlaque.cut(hunter, "stormhide") == HuntPlaque.Result.SALT && Carried.count(hunter, HuntItems.HUNT_PLAQUE) == 1, "and salt every time");
		ItemStack plaque = hunter.getInventory().getNonEquipmentItems().stream().filter(each -> each.is(HuntItems.HUNT_PLAQUE)).findFirst().orElseThrow();
		HuntPlaque cut = plaque.get(MistinnComponents.HUNT_PLAQUE);
		helper.assertTrue(cut.line().equals(MARKED) && cut.length() > 2.0F && cut.hunter().equals(hunter.getGameProfile().name()), "the records as they stood: " + cut);
		helper.succeed();
	}

	@GameTest
	public void itKeepsWhatIsCut(final GameTestHelper helper) {
		BlockPos at = helper.absolutePos(new BlockPos(3, 2, 3));
		HuntPlaque plaque = new HuntPlaque("cinderback", MARKED, 9.0F, "somebody", 20000);
		ItemStack stack = new ItemStack(HuntItems.HUNT_PLAQUE);
		stack.set(MistinnComponents.HUNT_PLAQUE, plaque);
		helper.getLevel().setBlockAndUpdate(at, HuntBlocks.HUNT_PLAQUE.defaultBlockState());
		HuntPlaqueBlockEntity there = (HuntPlaqueBlockEntity) helper.getLevel().getBlockEntity(at);
		there.applyComponentsFromItemStack(stack);
		helper.assertTrue(plaque.equals(there.plaque()), "hung");
		helper.getLevel().destroyBlock(at, true);
		List<ItemEntity> dropped = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(at).inflate(2.0));
		helper.assertTrue(dropped.size() == 1 && plaque.equals(dropped.getFirst().getItem().get(MistinnComponents.HUNT_PLAQUE)), "and taken down: " + dropped);
		helper.succeed();
	}
}
