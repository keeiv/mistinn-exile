package life.shizune.mistinn.test;

import life.shizune.mistinn.enemy.StruckMatter;
import life.shizune.mistinn.enemy.StruckMatter.Matter;
import life.shizune.mistinn.registry.MistinnEntities;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** What a blow is told to land on. */
public final class MistinnStruckMatterTest {
	private static void is(final GameTestHelper helper, final EntityType<? extends Mob> type, final @Nullable Matter matter) {
		Mob mob = helper.spawnWithNoFreeWill(type, new Vec3(3.0, 2.0, 3.0));
		mob.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
		mob.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
		helper.assertTrue(StruckMatter.of(mob) == matter, Component.literal(EntityType.getKey(type) + " is made of " + matter + ", not " + StruckMatter.of(mob)));
		mob.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
		helper.assertTrue(StruckMatter.of(mob) == null, Component.literal("a blow on armour does not reach what is under it"));
		mob.discard();
	}

	@GameTest
	public void eachIsWhatItIsMadeOf(final GameTestHelper helper) {
		is(helper, EntityTypes.SKELETON, Matter.BONE);
		is(helper, EntityTypes.SPIDER, Matter.SHELL);
		is(helper, EntityTypes.CREAKING, Matter.WOOD);
		is(helper, EntityTypes.IRON_GOLEM, Matter.IRON);
		is(helper, EntityTypes.SLIME, Matter.JELLY);
		is(helper, MistinnEntities.SALT_CORPSE, Matter.SALT);
		is(helper, MistinnEntities.SALT_CRAB, Matter.SHELL);
		is(helper, EntityTypes.ZOMBIE, null);
		is(helper, EntityTypes.COW, null);
		helper.succeed();
	}
}
