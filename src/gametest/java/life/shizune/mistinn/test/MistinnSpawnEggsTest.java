package life.shizune.mistinn.test;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.board.BoardUnit;
import life.shizune.mistinn.dawn.DawnShade;
import life.shizune.mistinn.dragon.WhiteDragon;
import life.shizune.mistinn.edition.Vanished;
import life.shizune.mistinn.registry.DragonEntities;
import life.shizune.mistinn.registry.MistinnTab;
import life.shizune.mistinn.registry.SpawnEggs;
import life.shizune.mistinn.rouge.RougeHollow;
import life.shizune.mistinn.rouge.Rougeveil;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Every creature has its egg: none is forgotten, each is in both creative tabs, and each brings out the creature it is named after. */
public final class MistinnSpawnEggsTest {
	private static final BlockPos AT = new BlockPos(1, 1, 1);

	@GameTest(maxTicks = 20)
	public void noCreatureIsWithoutAnEgg(final GameTestHelper helper) {
		List<String> without = new ArrayList<>();
		for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
			if (!BuiltInRegistries.ENTITY_TYPE.getKey(type).getNamespace().equals(Mistinn.MOD_ID) || Vanished.is(type) || type == DragonEntities.COMRADE) {
				continue;
			}
			Entity one = type.create(helper.getLevel(), EntitySpawnReason.LOAD);
			if (one instanceof Mob && !(one instanceof BoardUnit) && !(one instanceof WhiteDragon) && !(one instanceof DawnShade)
				&& !(one instanceof Rougeveil) && !(one instanceof RougeHollow) && SpawnEggItem.byId(type).isEmpty()) {
				without.add(BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath());
			}
		}
		helper.assertTrue(without.isEmpty(), "add these to SpawnEggs, each with an icon and a name: " + without);
		helper.succeed();
	}

	@GameTest(maxTicks = 20)
	public void bothTabsShowThemAll(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		CreativeModeTab.ItemDisplayParameters shown = new CreativeModeTab.ItemDisplayParameters(level.enabledFeatures(), false, level.registryAccess());
		for (CreativeModeTab tab : List.of(MistinnTab.TAB, BuiltInRegistries.CREATIVE_MODE_TAB.getValueOrThrow(CreativeModeTabs.SPAWN_EGGS))) {
			tab.buildContents(shown);
			Collection<ItemStack> items = tab.getDisplayItems();
			for (Item egg : SpawnEggs.all()) {
				helper.assertTrue(items.stream().anyMatch(stack -> stack.is(egg)), egg + " is missing from the tab " + tab.getDisplayName().getString());
			}
		}
		helper.succeed();
	}

	@GameTest(maxTicks = 40)
	public void eachBringsOutItsCreature(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		helper.setBlock(AT, Blocks.STONE);
		BlockPos at = helper.absolutePos(AT);
		BlockHitResult top = new BlockHitResult(Vec3.atCenterOf(at).add(0.0, 0.5, 0.0), Direction.UP, at, false);
		for (Item egg : SpawnEggs.all()) {
			hunter.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(egg));
			EntityType<?> type = SpawnEggItem.getType(hunter.getMainHandItem());
			hunter.getMainHandItem().useOn(new UseOnContext(hunter, InteractionHand.MAIN_HAND, top));
			List<Entity> came = level.getEntities((Entity) null, new AABB(at).inflate(3.0), one -> one.getType() == type);
			helper.assertTrue(came.size() == 1, egg + " brought out " + came.size());
			helper.assertTrue(hunter.getMainHandItem().isEmpty(), egg + " is used up");
			came.forEach(Entity::discard);
		}
		helper.succeed();
	}
}
