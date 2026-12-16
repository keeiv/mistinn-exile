package life.shizune.mistinn.test;

import java.util.List;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.edition.Edition;
import life.shizune.mistinn.edition.Exclusives;
import life.shizune.mistinn.forge.GoggleBenchMenu;
import life.shizune.mistinn.forge.Liberation;
import life.shizune.mistinn.forge.MountedGoggles;
import life.shizune.mistinn.registry.HuntItems;
import life.shizune.mistinn.registry.HuntTools;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.tier.Tier;
import life.shizune.mistinn.tier.Tiers;
import life.shizune.mistinn.weapon.WeaponMaterial;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;

/**
 * The vanilla sword and tools in the high-carbon lines, and the forge taking vanilla and the mod's own gear alike: each
 * tool is a step past netherite and still the vanilla tool it was; a netherite sword or tool forges over at the smithing
 * table, enchantments kept, and so do the mod's own netherite-grade armour and the vanilla netherite spear; the liberated
 * tools carry the potential; the goggle bench takes vanilla, mod and high-carbon helmets. A last picture shows the tools.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnCarbonToolsTest implements FabricClientGameTest {
	private static final List<TagKey<Item>> SHAPES = List.of(ItemTags.SWORDS, ItemTags.PICKAXES, ItemTags.AXES, ItemTags.SHOVELS, ItemTags.HOES);
	private static final Item[] NETHERITE = {Items.NETHERITE_SWORD, Items.NETHERITE_PICKAXE, Items.NETHERITE_AXE, Items.NETHERITE_SHOVEL, Items.NETHERITE_HOE};

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("gamerule spawn_mobs false");
			world.getServer().runOnServer(server -> {
				tools(server);
				smithing(server);
				potential(server);
				goggles();
			});
			showcase(context, world);
		}
	}

	/** Every tool past netherite in what it does, and still the vanilla tool in what it is. */
	private static void tools(final MinecraftServer server) {
		for (WeaponMaterial material : HuntTools.MATERIALS) {
			HuntTools.Kind[] kinds = HuntTools.Kind.values();
			for (int i = 0; i < kinds.length; i++) {
				ItemStack tool = new ItemStack(HuntTools.TOOLS.get(material).get(kinds[i]));
				ItemStack netherite = new ItemStack(NETHERITE[i]);
				String name = BuiltInRegistries.ITEM.getKey(tool.getItem()).getPath();
				check(name.equals(material.prefix + "_" + kinds[i].id), "the tool is named for its line: " + name);
				check(tool.is(SHAPES.get(i)), name + " counts as the vanilla shape, for enchanting and the rest");
				check(tool.getMaxDamage() > netherite.getMaxDamage(), name + " outlasts netherite");
				check(Tiers.of(tool) == Tier.VI, name + " is tier VI");
				check(tool.has(DataComponents.ENCHANTABLE) && tool.has(DataComponents.REPAIRABLE), name + " takes enchanting and mending");
				check(tool.isCorrectToolForDrops(Blocks.OBSIDIAN.defaultBlockState()) || kinds[i] != HuntTools.Kind.PICKAXE, name + " mines obsidian");
				if (kinds[i] != HuntTools.Kind.HOE) {
					check(damage(tool) > damage(netherite), name + " hits harder than netherite: " + damage(tool) + " / " + damage(netherite));
				}
				if (kinds[i] == HuntTools.Kind.AXE || kinds[i] == HuntTools.Kind.SHOVEL || kinds[i] == HuntTools.Kind.HOE) {
					check(tool.has(DataComponents.BLOCK_TRANSFORMER), name + " still strips, paths or tills");
				}
			}
			ItemStack pick = new ItemStack(HuntTools.TOOLS.get(material).get(HuntTools.Kind.PICKAXE));
			check(pick.getDestroySpeed(Blocks.STONE.defaultBlockState()) > new ItemStack(Items.NETHERITE_PICKAXE).getDestroySpeed(Blocks.STONE.defaultBlockState()),
				"a high-carbon pickaxe digs quicker than netherite");
		}
		Holder<Enchantment> sharpness = server.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SHARPNESS);
		check(sharpness.value().canEnchant(new ItemStack(HuntTools.TOOLS.get(WeaponMaterial.CARBON_GOLD).get(HuntTools.Kind.SWORD))),
			"sharpness goes on a high-carbon sword");
	}

	private static double damage(final ItemStack stack) {
		return stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, net.minecraft.world.item.component.ItemAttributeModifiers.EMPTY).modifiers().stream()
			.filter(entry -> entry.attribute().is(Attributes.ATTACK_DAMAGE)).mapToDouble(entry -> entry.modifier().amount()).sum();
	}

	/** At a real smithing table, vanilla and the mod's own gear both forge over; a gilded hunter forges gold and not silver. */
	private static void smithing(final MinecraftServer server) {
		for (String kind : List.of("sword", "pickaxe", "axe", "shovel", "hoe")) {
			for (String line : List.of("carbon_gold_", "liberated_")) {
				ResourceKey<Recipe<?>> key = recipe(line + kind);
				check(server.getRecipeManager().byKey(key).isPresent(), "the smithing step " + key.identifier());
				check(Exclusives.allows(Edition.GOLD, key) && !Exclusives.allows(Edition.SILVER, key), "only a gilded hunter forges " + key.identifier());
			}
			for (String line : List.of("carbon_silver_", "liberated_silver_")) {
				ResourceKey<Recipe<?>> key = recipe(line + kind);
				check(server.getRecipeManager().byKey(key).isPresent(), "the smithing step " + key.identifier());
				check(Exclusives.allows(Edition.SILVER, key) && !Exclusives.allows(Edition.GOLD, key), "only a frostsilver hunter forges " + key.identifier());
			}
		}

		ServerPlayer hunter = server.getPlayerList().getPlayers().getFirst();
		Item template = HuntItems.CARBON_STONE_TEMPLATE;
		for (int i = 0; i < NETHERITE.length; i++) {
			HuntTools.Kind kind = HuntTools.Kind.values()[i];
			Item carbon = HuntTools.TOOLS.get(WeaponMaterial.CARBON_GOLD).get(kind);
			check(forged(hunter, template, new ItemStack(NETHERITE[i]), HuntItems.CARBON_GOLD).is(carbon), "a netherite " + kind.id + " forges into high-carbon gold");
			check(forged(hunter, template, new ItemStack(carbon), HuntItems.REFINED_DIAMOND).is(HuntTools.TOOLS.get(WeaponMaterial.LIBERATED).get(kind)),
				"and that into liberated");
			check(forged(hunter, HuntItems.CARBON_SILVER_TEMPLATE, new ItemStack(NETHERITE[i]), HuntItems.CARBON_SILVER).isEmpty(),
				"a gilded hunter forges no high-carbon silver " + kind.id);
		}

		// enchantments go over with it
		Holder<Enchantment> sharpness = server.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SHARPNESS);
		ItemStack sword = new ItemStack(Items.NETHERITE_SWORD);
		sword.enchant(sharpness, 5);
		ItemStack out = forged(hunter, template, sword, HuntItems.CARBON_GOLD);
		check(EnchantmentHelper.getItemEnchantmentLevel(sharpness, out) == 5, "a sharpness V sword keeps it forged over");

		// the mod's own armour of tier V and VI, and the vanilla netherite spear, forge over as vanilla netherite does
		String[][] bases = {{"helmet_5", "0"}, {"helmet_light_5", "0"}, {"helmet_heavy_5", "0"}, {"helmet_heavy_6", "0"},
			{"armor_5", "1"}, {"armor_light_6", "1"}, {"armor_heavy_5", "1"}, {"leggings_5", "2"}, {"boots_5", "3"}};
		for (String[] base : bases) {
			Item piece = BuiltInRegistries.ITEM.getValue(Mistinn.id(base[0]));
			Item carbon = HuntItems.CARBON_GOLD_ARMOR.get(Integer.parseInt(base[1]));
			check(forged(hunter, template, new ItemStack(piece), HuntItems.CARBON_GOLD).is(carbon), "the mod's " + base[0] + " forges into high-carbon gold");
		}
		for (Item piece : new Item[] {Items.NETHERITE_HELMET, Items.NETHERITE_CHESTPLATE, Items.NETHERITE_LEGGINGS, Items.NETHERITE_BOOTS}) {
			check(!forged(hunter, template, new ItemStack(piece), HuntItems.CARBON_GOLD).isEmpty(), "vanilla " + piece + " still forges over");
		}
		check(forged(hunter, template, new ItemStack(BuiltInRegistries.ITEM.getValue(Mistinn.id("helmet_heavy_4"))), HuntItems.CARBON_GOLD).isEmpty(),
			"a tier IV helmet is not enough");
		Item spear = MistinnItems.WEAPONS.get(WeaponStyle.THRUST).get(WeaponMaterial.CARBON_GOLD);
		check(forged(hunter, template, new ItemStack(Items.NETHERITE_SPEAR), HuntItems.CARBON_GOLD).is(spear), "the vanilla netherite spear forges into the high-carbon spear");
		check(forged(hunter, template, new ItemStack(MistinnItems.WEAPONS.get(WeaponStyle.THRUST).get(WeaponMaterial.NETHERITE)), HuntItems.CARBON_GOLD).is(spear),
			"and the mod's netherite spear still does");
	}

	private static ResourceKey<Recipe<?>> recipe(final String name) {
		return ResourceKey.create(Registries.RECIPE, Mistinn.id(name + "_smithing"));
	}

	private static ItemStack forged(final ServerPlayer hunter, final Item template, final ItemStack base, final Item addition) {
		net.minecraft.world.inventory.SmithingMenu menu = new net.minecraft.world.inventory.SmithingMenu(0, hunter.getInventory(),
			net.minecraft.world.inventory.ContainerLevelAccess.create(hunter.level(), hunter.blockPosition()));
		menu.getSlot(net.minecraft.world.inventory.SmithingMenu.TEMPLATE_SLOT).set(new ItemStack(template));
		menu.getSlot(net.minecraft.world.inventory.SmithingMenu.BASE_SLOT).set(base.copy());
		menu.getSlot(net.minecraft.world.inventory.SmithingMenu.ADDITIONAL_SLOT).set(new ItemStack(addition));
		menu.createResult();
		ItemStack out = menu.getSlot(net.minecraft.world.inventory.SmithingMenu.RESULT_SLOT).getItem().copy();
		for (int slot = 0; slot < 3; slot++) {
			menu.getSlot(slot).set(ItemStack.EMPTY);
		}
		return out;
	}

	/** A liberated axe's tenth blow bursts hot; a liberated silver sword's runs cold; a high-carbon tool carries nothing. */
	private static void potential(final MinecraftServer server) {
		check(!Liberation.weapon(new ItemStack(HuntTools.TOOLS.get(WeaponMaterial.CARBON_GOLD).get(HuntTools.Kind.SWORD))), "high-carbon tools carry no potential");
		check(Liberation.frost(new ItemStack(HuntTools.TOOLS.get(WeaponMaterial.LIBERATED_SILVER).get(HuntTools.Kind.SWORD))), "a liberated silver sword runs cold");
		ServerLevel level = server.overworld();
		ServerPlayer hunter = server.getPlayerList().getPlayers().getFirst();
		hunter.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(HuntTools.TOOLS.get(WeaponMaterial.LIBERATED).get(HuntTools.Kind.AXE)));
		check(Liberation.weapon(hunter.getMainHandItem()) && !Liberation.frost(hunter.getMainHandItem()), "a liberated axe carries the hot potential");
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
		check(zombie.getRemainingFireTicks() > 0, "the tenth blow sets it alight");
		zombie.discard();
		hunter.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
	}

	/** The goggle bench lashes goggles to a vanilla helmet, the mod's own and a high-carbon one alike. */
	private static void goggles() {
		ItemStack goggles = new ItemStack(MistinnItems.NIGHT_VISION);
		for (Item helmet : new Item[] {Items.NETHERITE_HELMET, Items.TURTLE_HELMET, Items.IRON_HELMET, BuiltInRegistries.ITEM.getValue(Mistinn.id("helmet_heavy_5")),
			BuiltInRegistries.ITEM.getValue(Mistinn.id("helmet_light_1")), HuntItems.CARBON_GOLD_ARMOR.get(0), HuntItems.LIBERATED_SILVER_ARMOR.get(0)}) {
			ItemStack made = GoggleBenchMenu.make(new ItemStack(helmet), new ItemStack(Items.LEAD), goggles);
			check(made.is(helmet) && !MountedGoggles.of(made).isEmpty(), "goggles lash onto " + helmet);
		}
	}

	/** The tools as a hunter sees them: hung in frames on a wall, a row to each material. */
	private static void showcase(final ClientGameTestContext context, final TestSingleplayerContext world) {
		world.getServer().runCommand("time set noon");
		world.getServer().runCommand("weather clear");
		world.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			ServerPlayer hunter = server.getPlayerList().getPlayers().getFirst();
			BlockPos base = hunter.blockPosition().offset(0, 0, 4);
			for (BlockPos pos : BlockPos.betweenClosed(base.offset(-4, -1, -4), base.offset(4, 6, 3))) {
				level.setBlockAndUpdate(pos, pos.getY() < base.getY() || pos.getZ() == base.getZ() + 3
					? Blocks.SMOOTH_STONE.defaultBlockState() : Blocks.AIR.defaultBlockState());
			}
			for (int row = 0; row < HuntTools.MATERIALS.size(); row++) {
				HuntTools.Kind[] kinds = HuntTools.Kind.values();
				for (int col = 0; col < kinds.length; col++) {
					// the hunter faces south, so east is on the left of the picture: sword first, reading left to right
					ItemFrame frame = new ItemFrame(level, base.offset(2 - col, 4 - row, 2), Direction.NORTH);
					frame.setItem(new ItemStack(HuntTools.TOOLS.get(HuntTools.MATERIALS.get(row)).get(kinds[col])));
					level.addFreshEntity(frame);
				}
			}
			List<Item> belt = HuntTools.all();
			for (int i = 0; i < 9; i++) {
				hunter.getInventory().setItem(i, new ItemStack(belt.get(i * 2)));
			}
			hunter.getInventory().setSelectedSlot(1);
			hunter.teleportTo(level, base.getX() + 0.5, base.getY(), base.getZ() - 2.5, java.util.Set.of(), 0.0F, -22.0F, true);
		});
		context.waitTicks(10);
		context.runOnClient(client -> client.player.getInventory().setSelectedSlot(1));
		context.waitTicks(30);
		context.takeScreenshot(TestScreenshotOptions.of("carbon_tools_hotbar").disableCounterPrefix().withDestinationDir(java.nio.file.Path.of("hunt")));
		// the frames whole, with nothing laid over the lowest row
		context.runOnClient(client -> {
			if (!client.gui.hud.isHidden()) {
				client.gui.hud.toggle();
			}
		});
		context.waitTicks(2);
		context.takeScreenshot(TestScreenshotOptions.of("carbon_tools").disableCounterPrefix().withDestinationDir(java.nio.file.Path.of("hunt")));
		context.runOnClient(client -> {
			if (client.gui.hud.isHidden()) {
				client.gui.hud.toggle();
			}
		});
	}

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError("failed: " + what);
		}
	}
}
