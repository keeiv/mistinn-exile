package life.shizune.mistinn.cunning;

import com.mojang.serialization.Codec;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.hardship.Hardship;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.zombie.Drowned;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/**
 * 武裝: from the fifteenth day some of the walking dead come with a weapon in the hand, and from the twenty-fifth some
 * with something in the other: a shield, a fishing rod or a handful of blocks. A creature is looked over once for each
 * of those days, as it comes into the world, so a chunk loaded again does not arm it twice; what it already held (a
 * sword, a drowned's trident or shell) it keeps. What it holds is plain to see, so a hunter knows what it can do before
 * it does it. The weapons are a creature's own, plain and worn: rarely dropped, and the other hand's never, so the
 * dead are no armoury.
 */
public final class Arming {
	/** Which of the days a creature has been looked over for: 1 the weapon's, 2 the other hand's too. */
	public static final AttachmentType<Integer> LOOKED = AttachmentRegistry.<Integer>builder()
		.persistent(Codec.INT)
		.buildAndRegister(Mistinn.id("cunning_armed"));
	/** The chance a weapon is dropped. */
	public static final float WEAPON_DROP = 0.05F;
	/**
	 * The weapons, weakest first: the more the dead have learnt, the further along they reach. No axes, whose blow is
	 * too heavy to come charged out of a crowd.
	 */
	private static final Item[] WEAPONS = {Items.STONE_SHOVEL, Items.WOODEN_SWORD, Items.IRON_SHOVEL, Items.STONE_SWORD, Items.IRON_SWORD};
	/** The blocks a builder carries: what lies about anywhere. */
	private static final Item[] BLOCKS = {Items.COBBLESTONE, Items.DIRT, Items.COBBLED_DEEPSLATE};

	/** What the other hand can hold, each a trick of its own. */
	public enum Craft {
		SHIELD, BLOCKS, ROD
	}

	private Arming() {
	}

	public static void register() {
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (entity instanceof Mob mob && Cunning.walkingDead(mob) && !mob.isNoAi()) {
				lookOver(mob, level);
			}
		});
	}

	/** The chance a creature is given a weapon, by how much the world has learnt. */
	public static float weaponChance(final float learnt, final float share) {
		return (0.2F + 0.4F * learnt) * share;
	}

	/** The chance a creature is given something for the other hand. */
	public static float craftChance(final float learnt, final float share) {
		return (0.1F + 0.3F * learnt) * share;
	}

	/** Arms a creature for the days the world has come to that it has not been looked over for yet. */
	static void lookOver(final Mob mob, final ServerLevel level) {
		MinecraftServer server = level.getServer();
		int looked = mob.getAttachedOrElse(LOOKED, 0);
		if (looked >= 2 || !Cunning.reached(level, Cunning.ARMED)) {
			return;
		}
		int day = Cunning.day(server);
		float learnt = Cunning.learnt(day);
		float share = Cunning.share(Hardship.of(server));
		RandomSource random = mob.getRandom();
		if (looked < 1) {
			if (mob.getMainHandItem().isEmpty() && random.nextFloat() < weaponChance(learnt, share)) {
				arm(mob, weapon(learnt, random));
			}
			looked = 1;
		}
		if (day >= Cunning.OFF_HAND) {
			// a child is quick enough already; it is not given a shield or a rod to go with it
			if (!mob.isBaby() && mob.getOffhandItem().isEmpty() && random.nextFloat() < craftChance(learnt, share)) {
				give(mob, craft(mob, random));
			}
			looked = 2;
		}
		mob.setAttached(LOOKED, looked);
	}

	/** A weapon for a creature of a world that has learnt this much: never past iron, never enchanted. */
	public static Item weapon(final float learnt, final RandomSource random) {
		int reach = Math.max(2, Math.round(2 + learnt * (WEAPONS.length - 2)));
		return WEAPONS[random.nextInt(Math.min(reach, WEAPONS.length))];
	}

	/** What the other hand holds: a drowned, in the water, only ever a shield. */
	public static Craft craft(final Mob mob, final RandomSource random) {
		if (mob instanceof Drowned) {
			return Craft.SHIELD;
		}
		float roll = random.nextFloat();
		return roll < 0.4F ? Craft.SHIELD : roll < 0.75F ? Craft.BLOCKS : Craft.ROD;
	}

	/** Puts a weapon in the creature's hand. */
	public static void arm(final Mob mob, final Item weapon) {
		mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(weapon));
		mob.setDropChance(EquipmentSlot.MAINHAND, WEAPON_DROP);
	}

	/** Puts the thing for a trick in the creature's other hand. */
	public static void give(final Mob mob, final Craft craft) {
		ItemStack stack = switch (craft) {
			case SHIELD -> new ItemStack(Items.SHIELD);
			case ROD -> new ItemStack(Items.FISHING_ROD);
			case BLOCKS -> new ItemStack(BLOCKS[mob.getRandom().nextInt(BLOCKS.length)], 6 + mob.getRandom().nextInt(5));
		};
		mob.setItemSlot(EquipmentSlot.OFFHAND, stack);
		mob.setDropChance(EquipmentSlot.OFFHAND, 0.0F);
	}

	/** Whether a block is of the kind the dead carry and lay. */
	public static boolean laidBlock(final net.minecraft.world.level.block.Block block) {
		for (Item item : BLOCKS) {
			if (item instanceof net.minecraft.world.item.BlockItem blockItem && blockItem.getBlock() == block) {
				return true;
			}
		}
		return false;
	}

	/** What the creature's other hand is for, if anything. */
	public static @Nullable Craft held(final Mob mob) {
		ItemStack off = mob.getOffhandItem();
		if (off.is(Items.SHIELD)) {
			return Craft.SHIELD;
		}
		if (off.is(Items.FISHING_ROD)) {
			return Craft.ROD;
		}
		for (Item block : BLOCKS) {
			if (off.is(block)) {
				return Craft.BLOCKS;
			}
		}
		return null;
	}
}
