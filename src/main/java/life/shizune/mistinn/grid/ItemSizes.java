package life.shizune.mistinn.grid;

import java.util.IdentityHashMap;
import java.util.Map;
import life.shizune.mistinn.gear.Gear;
import life.shizune.mistinn.registry.MistinnItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;

/**
 * How many cells an item takes in a grid, as {width, height} lying upright. Small things (gems,
 * ingots, food) take one cell, long things (sticks, tools, weapons) a column, and a block as much
 * of a 2x2 square as its shape fills: a whole block the square, a slab half of it, a post or a
 * pane a column of two, a lantern or a carpet a cell. Specific items are listed; everything else
 * follows the rules in {@link #of}.
 */
public final class ItemSizes {
	private static final Map<Item, int[]> OVERRIDES = new IdentityHashMap<>();
	/** Each block's size, worked out from its shape once. */
	private static final Map<Block, int[]> BLOCKS = new java.util.concurrent.ConcurrentHashMap<>();

	static {
		put(1, 1, Items.DIAMOND, Items.EMERALD, Items.LAPIS_LAZULI, Items.AMETHYST_SHARD, Items.QUARTZ,
			Items.IRON_INGOT, Items.GOLD_INGOT, Items.COPPER_INGOT, Items.NETHERITE_INGOT, Items.NETHERITE_SCRAP,
			Items.RAW_IRON, Items.RAW_GOLD, Items.RAW_COPPER, Items.COAL, Items.CHARCOAL, Items.REDSTONE, Items.ARROW);
		put(1, 2, Items.STICK, Items.BLAZE_ROD, Items.BREEZE_ROD, Items.BONE, Items.TOTEM_OF_UNDYING, Items.END_ROD);
		put(1, 3, Items.BOW, Items.FISHING_ROD, Items.CARROT_ON_A_STICK, Items.WARPED_FUNGUS_ON_A_STICK);
		put(1, 4, Items.TRIDENT);
		put(2, 2, Items.CROSSBOW, Items.SHIELD, Items.CAKE, Items.MACE);
		put(2, 3, Items.ELYTRA);
		// shears are small for a tool; an armour stand is as tall as a hunter
		put(1, 2, Items.SHEARS, Items.BRUSH);
		put(1, 3, Items.ARMOR_STAND, life.shizune.mistinn.registry.HomeEntities.PRACTICE_POST_ITEM);

		put(1, 1, MistinnItems.SALT);
		put(1, 2, MistinnItems.LAMP_OIL);
		put(1, 1, MistinnItems.SKYTOW_CASE, MistinnItems.FOX_TAIL, MistinnItems.MELLOW_WISH_PENDANT, MistinnItems.HUNTER_LETTER);
		put(1, 4, MistinnItems.FLINTLOCK);
		put(1, 2, MistinnItems.FLINTLOCK_PISTOL);
		put(1, 1, MistinnItems.PAPER_CARTRIDGE, MistinnItems.CANNONBALL);
		put(1, 1, MistinnItems.GILT_DUST, MistinnItems.RIME_SHARD);
		put(1, 2, life.shizune.mistinn.registry.GearBlocks.SINKSTAKE.asItem(), life.shizune.mistinn.registry.GearBlocks.STORMWIRE.asItem());
		put(1, 2, life.shizune.mistinn.registry.GearBlocks.BLOODY_HAUNCH.asItem());
		put(2, 2, life.shizune.mistinn.registry.GearBlocks.BREACHING_CASK.asItem());
		put(1, 1, MistinnItems.SALT_BOMB, MistinnItems.FLARE, MistinnItems.BELL_LURE, MistinnItems.FLASHBANG, MistinnItems.RING_SMOKE, MistinnItems.HUSHSMOKE);
		put(2, 2, MistinnItems.RUST_GOD_SALT, MistinnItems.GOLDEN_BELL, MistinnItems.FROST_BELL, MistinnItems.ORE_BELL);
		put(1, 3, MistinnItems.ANCHOR_BLADE);
		put(1, 4, MistinnItems.BELL_GREATSWORD);
		put(1, 5, MistinnItems.MIST_SPEAR);
		put(1, 2, MistinnItems.SALT_FANG);
		put(2, 4, MistinnItems.SNUFFER_HOOK);
		put(1, 5, MistinnItems.LANTERN_STAFF);
		put(2, 4, MistinnItems.TIDE_MAUL);
		put(1, 3, MistinnItems.BELL_CLAPPER);
		put(1, 4, MistinnItems.RUST_RIM);
		// repair kits grow with their tier (III, IV, V, VI); the surgery roll is long, the injector
		// and the bottle fit a cell
		int[][] armorKits = {{1, 2}, {1, 3}, {2, 2}, {2, 2}};
		int[][] helmetKits = {{1, 2}, {1, 2}, {1, 3}, {2, 2}};
		for (int i = 0; i < MistinnItems.ARMOR_REPAIR_KITS.size(); i++) {
			put(armorKits[i][0], armorKits[i][1], MistinnItems.ARMOR_REPAIR_KITS.get(i));
			put(helmetKits[i][0], helmetKits[i][1], MistinnItems.HELMET_REPAIR_KITS.get(i));
		}
		put(1, 2, MistinnItems.SURGERY_KIT, MistinnItems.SPLINT);
		put(1, 3, MistinnItems.IRON_LIMB);
		put(1, 1, MistinnItems.TOURNIQUET, MistinnItems.WHETSTONE);
		put(1, 1, MistinnItems.POTENT_INJECTOR, MistinnItems.PAINKILLERS);
		MistinnItems.WEAPONS.forEach((style, byMaterial) -> {
			int[] size = switch (style) {
				case SLASH -> new int[] {1, 3};
				case CLEAVE, THRUST, DRAW -> new int[] {1, 4};
				case FLURRY -> new int[] {1, 2};
				case SMASH -> new int[] {2, 3};
				case REAP -> new int[] {2, 4};
			};
			byMaterial.values().forEach(item -> put(size[0], size[1], item));
		});
		MistinnItems.SCABBARDS.values().forEach(item -> put(1, 4, item));
		life.shizune.mistinn.registry.BowItems.HUNTING_BOWS.values().forEach(item -> put(2, 3, item));
		for (int i = 0; i < Gear.BACKPACKS.size(); i++) {
			Gear.Backpack pack = Gear.BACKPACKS.get(i);
			put(pack.itemWidth(), pack.itemHeight(), MistinnItems.BACKPACKS.get(i));
		}
		for (int i = 0; i < Gear.RIGS.size(); i++) {
			Gear.ChestRig rig = Gear.RIGS.get(i);
			put(rig.itemWidth(), rig.itemHeight(), MistinnItems.RIGS.get(i));
		}
		// a mask over the whole face is a square; one over half of it, half that (as the goggles and the plate)
		for (int i = 0; i < Gear.MASKS.size(); i++) {
			boolean whole = Gear.MASKS.get(i).face() == Gear.Face.FULL;
			put(2, whole ? 2 : 1, MistinnItems.MASKS.get(i));
		}
		put(2, 1, MistinnItems.NIGHT_VISION, MistinnItems.MOUTH_PLATE);
		for (int i = 0; i < life.shizune.mistinn.expedition.Salvage.KINDS.size(); i++) {
			life.shizune.mistinn.expedition.Salvage.Kind kind = life.shizune.mistinn.expedition.Salvage.KINDS.get(i);
			put(kind.w(), kind.h(), MistinnItems.SALVAGE.get(i));
		}
		put(1, 2, MistinnItems.GATE_CASSETTE, MistinnItems.LAUNCH_KEY, MistinnItems.SHIDA_NOTEBOOK);
		MistinnItems.LEGGINGS.forEach(item -> put(2, 3, item));
		MistinnItems.BOOTS.forEach(item -> put(2, 2, item));
	}

	private ItemSizes() {
	}

	private static void put(final int width, final int height, final Item... items) {
		for (Item item : items) {
			OVERRIDES.put(item, new int[] {width, height});
		}
	}

	/** {width, height} of the stack when it is not rotated. */
	public static int[] of(final ItemStack stack) {
		if (stack.isEmpty()) {
			return new int[] {1, 1};
		}
		int[] fixed = OVERRIDES.get(stack.getItem());
		if (fixed != null) {
			return fixed;
		}
		Item item = stack.getItem();
		// a block is as big as its shape (a head, a carpet and a pumpkin go by their shape, not as worn things)
		if (item instanceof BlockItem blockItem) {
			return BLOCKS.computeIfAbsent(blockItem.getBlock(), ItemSizes::block);
		}
		if (item instanceof net.minecraft.world.item.BoatItem) {
			return new int[] {2, 3};
		}
		if (item instanceof net.minecraft.world.item.MinecartItem) {
			return new int[] {2, 2};
		}
		Equippable equippable = stack.get(DataComponents.EQUIPPABLE);
		if (equippable != null) {
			EquipmentSlot slot = equippable.slot();
			// leggings as long as the station's own
			if (slot == EquipmentSlot.CHEST || slot == EquipmentSlot.LEGS) {
				return new int[] {2, 3};
			}
			// a helmet, boots, a horse's or a wolf's armour
			if (slot == EquipmentSlot.HEAD || slot == EquipmentSlot.FEET || slot == EquipmentSlot.BODY) {
				return new int[] {2, 2};
			}
			if (slot == EquipmentSlot.SADDLE) {
				return new int[] {2, 1};
			}
		}
		if (stack.has(DataComponents.KINETIC_WEAPON)) {
			return new int[] {1, 4};
		}
		if (stack.has(DataComponents.WEAPON) || stack.has(DataComponents.TOOL)) {
			return new int[] {1, 3};
		}
		return new int[] {1, 1};
	}

	/**
	 * A block's size from its shape, as a share of a whole block: from six tenths of one (a whole block, stairs, a
	 * chest) the 2x2 square; from three tenths (a slab, a campfire) half of it; anything thinner a column of two when it
	 * stands tall (a fence post, a wall, a pane, a ladder, a gate), half the square when it lies flat and board-thick (a
	 * trapdoor), and one cell otherwise (a carpet, a lantern, a candle, a head). What can be walked through (a torch, a
	 * flower, a rail) is one cell, but for a banner (a column of two); a door a column of two, a bed the square.
	 */
	private static int[] block(final Block block) {
		if (block instanceof DoorBlock || block instanceof net.minecraft.world.level.block.BannerBlock
			|| block instanceof net.minecraft.world.level.block.WallBannerBlock) {
			return new int[] {1, 2};
		}
		if (block instanceof net.minecraft.world.level.block.BedBlock) {
			return new int[] {2, 2};
		}
		try {
			net.minecraft.world.level.block.state.BlockState state = block.defaultBlockState();
			if (state.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isEmpty()) {
				return new int[] {1, 1};
			}
			net.minecraft.world.phys.shapes.VoxelShape shape = state.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
			if (shape.isEmpty()) {
				return new int[] {2, 2};
			}
			double volume = 0.0;
			for (net.minecraft.world.phys.AABB box : shape.toAabbs()) {
				volume += box.getXsize() * box.getYsize() * box.getZsize();
			}
			net.minecraft.world.phys.AABB bounds = shape.bounds();
			if (volume >= 0.6) {
				return new int[] {2, 2};
			}
			if (volume >= 0.3) {
				return new int[] {2, 1};
			}
			if (bounds.getYsize() >= 0.75) {
				return new int[] {1, 2};
			}
			if (bounds.getXsize() * bounds.getZsize() >= 0.5 && bounds.getYsize() >= 0.15) {
				return new int[] {2, 1};
			}
			return new int[] {1, 1};
		} catch (RuntimeException unusual) {
			// a block whose shape needs a real world round it: as a whole block
			return new int[] {2, 2};
		}
	}
}
