package life.shizune.mistinn.test;

import java.util.List;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.edition.Edition;
import life.shizune.mistinn.edition.Exclusives;
import life.shizune.mistinn.forge.CarbonFurnaceBlockEntity;
import life.shizune.mistinn.forge.CarbonFurnaceRecipes;
import life.shizune.mistinn.forge.Liberation;
import life.shizune.mistinn.registry.HuntBlocks;
import life.shizune.mistinn.registry.HuntItems;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.weapon.WeaponMaterial;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.feature.Feature;

/**
 * The frostsilver edition's silver and its high-carbon line: silver ore is laid down only in a frostsilver world and
 * gives raw silver; the carbon furnace makes the world's edition's metal and not the other's; each edition's hunters
 * forge only their own line at the smithing table; a liberated silver blade's burst freezes, and two liberated silver
 * pieces keep the cold off. A last picture shows the line as a hunter sees it.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnSilverTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("gamerule spawn_mobs false");
			world.getServer().runOnServer(server -> {
				smithing(server);
				ore(server);
				furnace(server);
				frost(server);
			});
			showcase(context, world);
		}
	}

	/** The silver line as a hunter sees it: the four blocks, both sets worn, and the icons along the hotbar. */
	private static void showcase(final ClientGameTestContext context, final TestSingleplayerContext world) {
		world.getServer().runCommand("time set noon");
		world.getServer().runCommand("weather clear");
		world.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			ServerPlayer hunter = server.getPlayerList().getPlayers().getFirst();
			BlockPos base = hunter.blockPosition().offset(0, 0, 4);
			for (BlockPos pos : BlockPos.betweenClosed(base.offset(-4, -1, -4), base.offset(4, 3, 3))) {
				level.setBlockAndUpdate(pos, pos.getY() < base.getY() ? Blocks.SMOOTH_STONE.defaultBlockState() : Blocks.AIR.defaultBlockState());
			}
			Block[] wall = {HuntBlocks.SILVER_ORE, HuntBlocks.DEEPSLATE_SILVER_ORE, HuntBlocks.RAW_SILVER_BLOCK, HuntBlocks.SILVER_BLOCK};
			for (int i = 0; i < wall.length; i++) {
				level.setBlockAndUpdate(base.offset(i * 2 - 3, 0, 3), wall[i].defaultBlockState());
				level.setBlockAndUpdate(base.offset(i * 2 - 3, 1, 3), wall[i].defaultBlockState());
			}
			stand(level, base.offset(-1, 0, 1), HuntItems.CARBON_SILVER_ARMOR);
			stand(level, base.offset(1, 0, 1), HuntItems.LIBERATED_SILVER_ARMOR);
			Item[] belt = {HuntItems.RAW_SILVER, HuntItems.SILVER_NUGGET, HuntItems.SILVER_INGOT, HuntItems.CARBON_SILVER,
				HuntItems.CARBON_SILVER_TEMPLATE, MistinnItems.WEAPONS.get(WeaponStyle.CLEAVE).get(WeaponMaterial.CARBON_SILVER),
				MistinnItems.WEAPONS.get(WeaponStyle.THRUST).get(WeaponMaterial.LIBERATED_SILVER),
				MistinnItems.WEAPONS.get(WeaponStyle.SMASH).get(WeaponMaterial.LIBERATED_SILVER),
				MistinnItems.WEAPONS.get(WeaponStyle.SLASH).get(WeaponMaterial.LIBERATED_SILVER)};
			for (int i = 0; i < belt.length; i++) {
				hunter.getInventory().setItem(i, new ItemStack(belt[i]));
			}
			hunter.getInventory().setSelectedSlot(8);
			hunter.teleportTo(level, base.getX() + 0.5, base.getY(), base.getZ() - 2.5, java.util.Set.of(), 0.0F, 12.0F, true);
		});
		context.waitTicks(10);
		context.runOnClient(client -> client.player.getInventory().setSelectedSlot(8));
		context.waitTicks(30);
		context.takeScreenshot(TestScreenshotOptions.of("silver_line").disableCounterPrefix().withDestinationDir(java.nio.file.Path.of("hunt")));
	}

	private static void stand(final ServerLevel level, final BlockPos at, final List<Item> set) {
		ArmorStand stand = EntityTypes.ARMOR_STAND.create(level, EntitySpawnReason.EVENT);
		stand.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 180.0F, 0.0F);
		EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
		for (int i = 0; i < slots.length; i++) {
			stand.setItemSlot(slots[i], new ItemStack(set.get(i)));
		}
		level.addFreshEntity(stand);
	}

	private static void smithing(final MinecraftServer server) {
		for (String piece : List.of("helmet", "chestplate", "leggings", "boots", "blade", "greatsword", "spear", "dagger", "hammer", "scythe")) {
			for (String line : List.of("carbon_silver_", "liberated_silver_")) {
				ResourceKey<Recipe<?>> key = ResourceKey.create(Registries.RECIPE, Mistinn.id(line + piece + "_smithing"));
				check(server.getRecipeManager().byKey(key).isPresent(), "the smithing step " + key.identifier());
				check(Exclusives.allows(Edition.SILVER, key) && !Exclusives.allows(Edition.GOLD, key), "only a frostsilver hunter forges " + key.identifier());
			}
			ResourceKey<Recipe<?>> gold = ResourceKey.create(Registries.RECIPE, Mistinn.id("carbon_gold_" + piece + "_smithing"));
			check(Exclusives.allows(Edition.GOLD, gold) && !Exclusives.allows(Edition.SILVER, gold), "and only a gilded one " + gold.identifier());
		}
		for (String name : List.of("silver_ingot_from_smelting_raw_silver", "silver_ingot_from_blasting_raw_silver",
			"silver_ingot_from_smelting_deepslate_silver_ore", "silver_block", "silver_ingot_from_silver_block", "silver_ingot_from_nuggets",
			"silver_nugget", "raw_silver_block", "raw_silver")) {
			check(server.getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE, Mistinn.id(name))).isPresent(), "silver is worked like gold: " + name);
		}

		// at a real smithing table: a gilded hunter (as every hunter in a test is) forges gold and never silver
		ServerPlayer hunter = server.getPlayerList().getPlayers().getFirst();
		check(forged(hunter, HuntItems.CARBON_SILVER_TEMPLATE, Items.NETHERITE_HELMET, HuntItems.CARBON_SILVER).isEmpty(),
			"a gilded hunter's smithing table shows nothing for high-carbon silver");
		check(forged(hunter, HuntItems.CARBON_STONE_TEMPLATE, Items.NETHERITE_HELMET, HuntItems.CARBON_GOLD).is(HuntItems.CARBON_GOLD_ARMOR.get(0)),
			"and the high-carbon gold helmet for gold");
	}

	private static ItemStack forged(final ServerPlayer hunter, final Item template, final Item base, final Item addition) {
		net.minecraft.world.inventory.SmithingMenu menu = new net.minecraft.world.inventory.SmithingMenu(0, hunter.getInventory(),
			net.minecraft.world.inventory.ContainerLevelAccess.create(hunter.level(), hunter.blockPosition()));
		menu.getSlot(net.minecraft.world.inventory.SmithingMenu.TEMPLATE_SLOT).set(new ItemStack(template));
		menu.getSlot(net.minecraft.world.inventory.SmithingMenu.BASE_SLOT).set(new ItemStack(base));
		menu.getSlot(net.minecraft.world.inventory.SmithingMenu.ADDITIONAL_SLOT).set(new ItemStack(addition));
		menu.createResult();
		ItemStack out = menu.getSlot(net.minecraft.world.inventory.SmithingMenu.RESULT_SLOT).getItem().copy();
		for (int slot = 0; slot < 3; slot++) {
			menu.getSlot(slot).set(ItemStack.EMPTY);
		}
		return out;
	}

	/** In a frostsilver world the placed feature lays silver ore down deep; in a gilded one, never. */
	private static void ore(final MinecraftServer server) {
		ServerLevel level = server.overworld();
		ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
		// well away from where the hunter stands, so the stone laid for it buries nothing they need
		BlockPos at = new BlockPos(player.getBlockX() + 96, -40, player.getBlockZ() + 96);
		check(laid(level, at, Edition.GOLD) == 0, "a gilded world's stone holds no silver");
		int frost = laid(level, at, Edition.SILVER);
		check(frost > 0, "a frostsilver world's does: " + frost + " ores");

		List<ItemStack> drops = Block.getDrops(HuntBlocks.DEEPSLATE_SILVER_ORE.defaultBlockState(), level, at, null, player, new ItemStack(Items.IRON_PICKAXE));
		check(drops.size() == 1 && drops.getFirst().is(HuntItems.RAW_SILVER), "silver ore gives raw silver: " + drops);
		for (Block block : new Block[] {HuntBlocks.RAW_SILVER_BLOCK, HuntBlocks.SILVER_BLOCK}) {
			List<ItemStack> self = Block.getDrops(block.defaultBlockState(), level, at, null, player, new ItemStack(Items.IRON_PICKAXE));
			check(self.size() == 1 && self.getFirst().is(block.asItem()), "a silver block drops itself: " + self);
		}
	}

	private static int laid(final ServerLevel level, final BlockPos at, final Edition edition) {
		Edition.remember(level.getServer(), edition);
		try {
			// clear stone and deepslate to lay into, fresh each time
			for (BlockPos pos : BlockPos.betweenClosed(at.offset(-24, -20, -24), at.offset(24, 20, 24))) {
				level.setBlock(pos, pos.getY() < 0 ? Blocks.DEEPSLATE.defaultBlockState() : Blocks.STONE.defaultBlockState(), 2);
			}
			check(level.registryAccess().lookupOrThrow(Registries.PLACED_FEATURE)
				.get(ResourceKey.create(Registries.PLACED_FEATURE, Mistinn.id("silver_ore_lower"))).isPresent(), "both silver placements are there");
			// the ore itself, without the placement's biome check (which only a chunk being made answers)
			Feature silver = level.registryAccess().lookupOrThrow(Registries.FEATURE)
				.getValueOrThrow(ResourceKey.create(Registries.FEATURE, Mistinn.id("silver_ore")));
			RandomSource random = RandomSource.create(11);
			for (int i = 0; i < 30; i++) {
				silver.place(level, level.getChunkSource().getGenerator(), random, at.offset(random.nextInt(17) - 8, random.nextInt(17) - 8, random.nextInt(17) - 8));
			}
			int count = 0;
			for (BlockPos pos : BlockPos.betweenClosed(at.offset(-24, -20, -24), at.offset(24, 20, 24))) {
				if (level.getBlockState(pos).is(HuntBlocks.SILVER_ORE) || level.getBlockState(pos).is(HuntBlocks.DEEPSLATE_SILVER_ORE)) {
					count++;
				}
			}
			return count;
		} finally {
			Edition.remember(level.getServer(), Edition.GOLD);
		}
	}

	/** A frostsilver world's furnace makes high-carbon silver from a silver block, and nothing from a gold one; a gilded world's the other way. */
	private static void furnace(final MinecraftServer server) {
		ItemStack heart = new ItemStack(HuntItems.CINDER_HEART);
		ItemStack coal = new ItemStack(Items.COAL_BLOCK, 4);
		CarbonFurnaceRecipes.Recipe silver = CarbonFurnaceRecipes.find(Edition.SILVER, new ItemStack(HuntItems.SILVER_BLOCK), heart, coal);
		check(silver != null && silver.result() == HuntItems.CARBON_SILVER, "a frostsilver forge makes high-carbon silver");
		check(CarbonFurnaceRecipes.find(Edition.SILVER, new ItemStack(Items.GOLD_BLOCK), heart, coal) == null, "and no high-carbon gold");
		check(CarbonFurnaceRecipes.find(Edition.GOLD, new ItemStack(HuntItems.SILVER_BLOCK), heart, coal) == null, "a gilded forge no high-carbon silver");
		CarbonFurnaceRecipes.Recipe template = CarbonFurnaceRecipes.find(Edition.SILVER, new ItemStack(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE),
			new ItemStack(HuntItems.CARBON_SILVER), new ItemStack(HuntItems.REFINED_DIAMOND));
		check(template != null && template.result() == HuntItems.CARBON_SILVER_TEMPLATE, "and the silver template from high-carbon silver");

		// the real block, in a frostsilver world, burns it through
		ServerLevel level = server.overworld();
		Edition.remember(server, Edition.SILVER);
		try {
			BlockPos at = server.getPlayerList().getPlayers().getFirst().blockPosition().offset(3, 0, 0);
			level.setBlockAndUpdate(at, HuntBlocks.CARBON_FURNACE.defaultBlockState());
			CarbonFurnaceBlockEntity forge = (CarbonFurnaceBlockEntity) level.getBlockEntity(at);
			forge.setItem(CarbonFurnaceBlockEntity.BASE, new ItemStack(HuntItems.SILVER_BLOCK, 1));
			forge.setItem(CarbonFurnaceBlockEntity.CATALYST, new ItemStack(HuntItems.CINDER_HEART, 1));
			forge.setItem(CarbonFurnaceBlockEntity.ADDITIVE, new ItemStack(Items.COAL_BLOCK, 4));
			forge.setItem(CarbonFurnaceBlockEntity.FUEL, new ItemStack(Items.COAL_BLOCK, 64));
			for (int i = 0; i < CarbonFurnaceRecipes.CARBON_GOLD_TIME + 4; i++) {
				CarbonFurnaceBlockEntity.tick(level, at, level.getBlockState(at), forge);
			}
			check(forge.getItem(CarbonFurnaceBlockEntity.OUTPUT).is(HuntItems.CARBON_SILVER), "out comes high-carbon silver");
			level.removeBlock(at, false);
		} finally {
			Edition.remember(server, Edition.GOLD);
		}
	}

	/** Ten blows from a liberated silver blade: the tenth freezes the creature through; two silver pieces shed the cold. */
	private static void frost(final MinecraftServer server) {
		ServerLevel level = server.overworld();
		ServerPlayer hunter = server.getPlayerList().getPlayers().getFirst();
		hunter.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(MistinnItems.WEAPONS.get(WeaponStyle.SLASH).get(WeaponMaterial.LIBERATED_SILVER)));
		check(Liberation.frost(hunter.getMainHandItem()), "the liberated silver blade runs cold");
		Zombie zombie = EntityTypes.ZOMBIE.create(level, EntitySpawnReason.EVENT);
		zombie.snapTo(hunter.getX() + 2.0, hunter.getY(), hunter.getZ(), 0.0F, 0.0F);
		zombie.setNoAi(true);
		zombie.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000.0);
		zombie.setHealth(1000.0F);
		level.addFreshEntity(zombie);
		for (int i = 0; i < Liberation.BURST_EVERY; i++) {
			zombie.damageCooldownTime = 0;
			zombie.hurtServer(level, level.damageSources().playerAttack(hunter), 2.0F);
		}
		check(zombie.getTicksFrozen() >= zombie.getTicksRequiredToFreeze(), "the tenth blow freezes it through: " + zombie.getTicksFrozen());
		check(zombie.hasEffect(net.minecraft.world.effect.MobEffects.SLOWNESS), "and slows it");
		check(zombie.getRemainingFireTicks() <= 0, "and sets nothing alight");
		zombie.discard();

		hunter.setItemSlot(EquipmentSlot.HEAD, new ItemStack(HuntItems.LIBERATED_SILVER_ARMOR.get(0)));
		hunter.setItemSlot(EquipmentSlot.CHEST, new ItemStack(HuntItems.LIBERATED_SILVER_ARMOR.get(1)));
		check(Liberation.pieces(hunter) == 2, "two liberated silver pieces count as liberated");
		hunter.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
	}

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError("failed: " + what);
		}
	}
}
