package life.shizune.mistinn.test;

import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.registry.PotterySherds;
import life.shizune.mistinn.world.Builder;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BrushableBlockEntity;
import net.minecraft.world.level.block.entity.PotDecorations;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

/** Sherds are hidden in open ground only, come out under a brush, and go into the side of a pot they were set in. */
public final class MistinnSherdTest {
	private static final BlockPos MIDDLE = new BlockPos(4, 1, 4);

	@GameTest(maxTicks = 40, skyAccess = true)
	public void sherdsComeOutUnderABrush(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos origin = helper.absolutePos(MIDDLE);
		for (BlockPos at : BlockPos.betweenClosed(origin.offset(-4, -1, -4), origin.offset(4, 0, 4))) {
			level.setBlockAndUpdate(at, (at.getY() < origin.getY() || at.getX() > origin.getX() ? Blocks.STONE : Blocks.SAND).defaultBlockState());
		}
		new Builder(level, origin, RandomSource.create(7)).bury(4, 1, 4, "archaeology/anchor_wreck");
		List<BlockPos> hidden = new ArrayList<>();
		for (BlockPos at : BlockPos.betweenClosed(origin.offset(-4, -1, -4), origin.offset(4, 0, 4))) {
			if (level.getBlockState(at).is(Blocks.SUSPICIOUS_SAND)) {
				hidden.add(at.immutable());
			}
		}
		helper.assertTrue(hidden.size() == 4 && hidden.stream().allMatch(at -> at.getX() <= origin.getX() && at.getY() == origin.getY()), "four in the sand and none in the stone: " + hidden);
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		BlockPos dig = hidden.getFirst();
		boolean done = false;
		for (int i = 0; i < 40 && !done; i++) {
			done = level.getBlockEntity(dig) instanceof BrushableBlockEntity brushed && brushed.brush(level.getGameTime() + i * 20L, level, hunter, Direction.UP, new ItemStack(Items.BRUSH));
		}
		helper.assertTrue(done && level.getBlockState(dig).is(Blocks.SAND), "brushed clean, it is sand again");
		List<ItemEntity> found = level.getEntitiesOfClass(ItemEntity.class, new net.minecraft.world.phys.AABB(dig).inflate(2.0));
		helper.assertTrue(found.size() == 1, "and one thing comes out of it: " + found);
		found.forEach(ItemEntity::discard);
		helper.succeed();
	}

	@GameTest(maxTicks = 40)
	public void eachSiteHasItsSherdAndEachSherdItsSide(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		LootParams params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, hunter.position()).withParameter(LootContextParams.THIS_ENTITY, hunter)
			.withParameter(LootContextParams.TOOL, new ItemStack(Items.BRUSH)).create(LootContextParamSets.ARCHAEOLOGY);
		Item[][] sites = {{PotterySherds.ANCHOR}, {PotterySherds.BELL}, {PotterySherds.HERON}};
		String[] tables = {"anchor_wreck", "watchpost", "salt_cairn"};
		for (int i = 0; i < tables.length; i++) {
			int count = 0;
			for (int roll = 0; roll < 200; roll++) {
				List<ItemStack> out = level.getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, Mistinn.id("archaeology/" + tables[i])))
					.getRandomItems(params);
				helper.assertTrue(out.size() == 1, "one thing to a block: " + out);
				count += out.getFirst().is(sites[i][0]) ? 1 : 0;
			}
			helper.assertTrue(count > 35 && count < 110, "about a third are the " + tables[i] + "'s sherd: " + count);
		}
		ItemStack none = ItemStack.EMPTY;
		CraftingInput input = CraftingInput.of(3, 3, List.of(none, new ItemStack(PotterySherds.BELL), none, new ItemStack(PotterySherds.ANCHOR), none, new ItemStack(Items.BRICK), none,
			new ItemStack(PotterySherds.HERON), none));
		ItemStack pot = level.getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level).map(found -> found.value().assemble(input)).orElse(none);
		PotDecorations sides = pot.get(DataComponents.POT_DECORATIONS);
		helper.assertTrue(pot.is(Items.DECORATED_POT) && sides != null, "they make a pot: " + pot);
		helper.assertTrue(sides.back().orElseThrow().create().is(PotterySherds.BELL) && sides.left().orElseThrow().create().is(PotterySherds.ANCHOR)
			&& sides.front().orElseThrow().create().is(PotterySherds.HERON), "each on the side it was set in: " + sides);
		helper.succeed();
	}
}
