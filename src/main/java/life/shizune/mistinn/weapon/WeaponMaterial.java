package life.shizune.mistinn.weapon;

import life.shizune.mistinn.registry.MistinnSounds;
import life.shizune.mistinn.tier.Tier;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

/**
 * The materials ordinary weapons are made of, one for each stage of the game: the same ladder as
 * vanilla tools, so a hunter always has a weapon of every branch at hand.
 */
public enum WeaponMaterial {
	WOOD("wooden", 0.0, 59, Tier.N, "wooden_tool_materials", 1.08F),
	STONE("stone", 1.0, 131, Tier.N, "stone_tool_materials", 1.0F),
	IRON("iron", 2.0, 250, Tier.I, "iron_tool_materials", 1.0F),
	DIAMOND("diamond", 3.0, 1561, Tier.IV, "diamond_tool_materials", 1.04F),
	NETHERITE("netherite", 4.0, 2031, Tier.V, "netherite_tool_materials", 0.92F),
	/** 高碳金: netherite steeped in carbon and gold in the refinery, then forged over at the smithing table. */
	CARBON_GOLD("carbon_gold", 5.0, 2600, Tier.VI, "mistinn:carbon_gold_repair", 0.9F),
	/** 解放: high-carbon gold opened up with refined diamond; it carries the liberated potential. */
	LIBERATED("liberated", 5.5, 3100, Tier.VI, "mistinn:liberated_repair", 0.88F),
	/** 高碳銀: the frostsilver edition's high-carbon metal, forged over netherite in place of high-carbon gold. */
	CARBON_SILVER("carbon_silver", 5.0, 2600, Tier.VI, "mistinn:carbon_silver_repair", 0.94F),
	/** 解放銀: high-carbon silver opened up with refined diamond; its potential runs cold. */
	LIBERATED_SILVER("liberated_silver", 5.5, 3100, Tier.VI, "mistinn:liberated_silver_repair", 0.92F),
	/** 予願: nobody makes it and nobody finds it. It is far past the rest on purpose, for a hunter who only wants to enjoy themself. */
	MELLOW_WISH("mellow_wish", 16.0, 7200, Tier.VII, "mistinn:liberated_repair", 0.98F);

	/** Item id prefix: wooden_blade, stone_blade, ... */
	public final String prefix;
	/** Damage added on top of the branch's base. */
	public final double bonus;
	public final int durability;
	public final Tier tier;
	public final TagKey<Item> repair;
	/** Swing pitch: light wood whistles higher, netherite drags lower. */
	public final float pitch;

	WeaponMaterial(final String prefix, final double bonus, final int durability, final Tier tier, final String repairTag, final float pitch) {
		this.prefix = prefix;
		this.bonus = bonus;
		this.durability = durability;
		this.tier = tier;
		this.repair = TagKey.create(Registries.ITEM, repairTag.contains(":") ? net.minecraft.resources.Identifier.parse(repairTag)
			: net.minecraft.resources.Identifier.withDefaultNamespace(repairTag));
		this.pitch = pitch;
	}

	/** Whether a hunter can ever come by it in play; what they cannot is only lent for a head-on fight, or taken from the creative pack. */
	public boolean obtainable() {
		return this != MELLOW_WISH;
	}

	/** Each material sounds different on impact: wood thuds, stone cracks, metal rings. */
	public SoundEvent hitSound() {
		return switch (this) {
			case WOOD -> MistinnSounds.HIT_WOOD;
			case STONE -> MistinnSounds.HIT_STONE;
			case IRON -> MistinnSounds.HIT_IRON;
			case DIAMOND -> MistinnSounds.HIT_DIAMOND;
			case NETHERITE, CARBON_GOLD, LIBERATED, CARBON_SILVER, LIBERATED_SILVER, MELLOW_WISH -> MistinnSounds.HIT_NETHERITE;
		};
	}
}
