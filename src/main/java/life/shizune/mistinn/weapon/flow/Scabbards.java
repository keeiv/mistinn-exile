package life.shizune.mistinn.weapon.flow;

import life.shizune.mistinn.grid.GridInventory;
import life.shizune.mistinn.grid.GridRules;
import life.shizune.mistinn.grid.GridService;
import life.shizune.mistinn.registry.MistinnAttachments;
import life.shizune.mistinn.registry.MistinnComponents;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.registry.MistinnSounds;
import life.shizune.mistinn.weapon.WeaponMaterial;
import life.shizune.mistinn.weapon.WeaponStyle;
import life.shizune.mistinn.weapon.Weapons;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * 刀與鞘: the scabbard at the hunter's hip, and what it and the long sword drawn from it make of each other. The blade gives every cut its weight; the scabbard
 * gives a drawn one its speed, holds the spirit plain blows gather and lets the edge be sharpened only as far as it can keep it.
 * Metals that do not match wear on one another.
 */
public final class Scabbards {
	/** What each step the scabbard is harder than the blade, or softer, makes of a drawn cut, and the most either comes to. */
	private static final double HARDER = 0.06;
	private static final double HARDEST = 0.12;
	private static final double SOFTER = 0.08;
	private static final double SOFTEST = -0.32;
	/** A pair made of one metal. */
	private static final double PAIRED = 0.04;
	/** A cut with the blade out already has this much of what a drawn one has. */
	private static final double OUT = 0.5;

	private Scabbards() {
	}

	/** Whether this is a long sword, of whatever make. */
	public static boolean sword(final ItemStack stack) {
		return WeaponStyle.of(stack) == WeaponStyle.DRAW;
	}

	/** What this hunter's scabbard is made of, or null for one who wears none. A builder in creative never lacks one of the sword's own. */
	public static @Nullable WeaponMaterial metal(final Player hunter) {
		return metal(hunter, blade(hunter.getMainHandItem()));
	}

	/** The same, for a builder whose sword has a blade of this metal. */
	public static @Nullable WeaponMaterial metal(final Player hunter, final @Nullable WeaponMaterial blade) {
		int worn = hunter.getAttachedOrElse(MistinnAttachments.WORN_SCABBARD, -1);
		if (worn >= 0 && worn < WeaponMaterial.values().length) {
			return WeaponMaterial.values()[worn];
		}
		return GridRules.usesGrid(hunter) ? null : blade;
	}

	/** What the blade of this long sword is made of, or null where it is none. */
	private static @Nullable WeaponMaterial blade(final ItemStack sword) {
		Weapons.Profile profile = sword(sword) ? Weapons.profile(sword) : null;
		return profile == null ? null : profile.material();
	}

	/**
	 * A long sword that was found, or is from before scabbards were things of their own, comes in one of its own metal: it goes to the
	 * hunter's hip, or into the pack where there is one already. With room for neither it stays with the sword until there is.
	 */
	public static void unpack(final ServerPlayer hunter, final ItemStack sword) {
		if (!sword(sword) || sword.has(MistinnComponents.UNSHEATHED) || !GridRules.usesGrid(hunter) || !hunter.isAlive()) {
			return;
		}
		WeaponMaterial blade = blade(sword);
		GridInventory grid = GridService.get(hunter);
		if (blade != null) {
			ItemStack scabbard = new ItemStack(MistinnItems.SCABBARDS.get(blade));
			boolean free = grid.scabbard().isEmpty();
			if (free) {
				GridService.set(hunter, grid.withScabbard(scabbard));
			} else if (hunter.tickCount % 20 != 0 || !GridService.insert(hunter, scabbard)) {
				return;
			}
			hunter.sendSystemMessage(Component.translatable(free ? "message.mistinn.scabbard.worn" : "message.mistinn.scabbard.stowed"), true);
		}
		sword.set(MistinnComponents.UNSHEATHED, Unit.INSTANCE);
	}

	// ── What the pair is worth ────────────────────────────────────

	/** How many steps harder than its blade a sword's scabbard is, below nothing where it is softer. */
	private static double harder(final WeaponMaterial scabbard, final WeaponMaterial blade) {
		return scabbard.bonus - blade.bonus;
	}

	/** What the hunter's scabbard adds to a cut drawn out of it, for its share of the blow: below nothing where it is too soft for the blade. */
	public static double drawn(final Player hunter, final ItemStack sword) {
		WeaponMaterial blade = blade(sword);
		WeaponMaterial scabbard = metal(hunter);
		if (scabbard == null || blade == null) {
			return 0.0;
		}
		if (scabbard == blade) {
			return PAIRED;
		}
		double harder = harder(scabbard, blade);
		return harder > 0.0 ? Math.min(HARDEST, harder * HARDER) : Math.max(SOFTEST, harder * SOFTER);
	}

	/** The same for the cuts that spend spirit with the blade already out. */
	public static double spirited(final Player hunter, final ItemStack sword) {
		return drawn(hunter, sword) * OUT;
	}

	/** What a move's blow comes to with the scabbard it was made from, against the blade alone. */
	static double share(final Player hunter, final FlowMove move) {
		ItemStack sword = hunter.getMainHandItem();
		if (move.draws()) {
			return 1.0 + drawn(hunter, sword);
		}
		return move.bare() ? 1.0 : 1.0 + spirited(hunter, sword);
	}

	/** What a scabbard keeps of the spirit a plain blow gathers. */
	public static float gathers(final WeaponMaterial scabbard) {
		return switch (scabbard) {
			case WOOD -> 0.8F;
			case STONE -> 0.9F;
			case IRON -> 1.0F;
			case DIAMOND -> 1.05F;
			case NETHERITE -> 1.1F;
			case CARBON_GOLD, CARBON_SILVER, LIBERATED, LIBERATED_SILVER -> 1.15F;
			case MELLOW_WISH -> 2.0F;
		};
	}

	/** How keen an edge a scabbard can keep. */
	public static int keenest(final WeaponMaterial scabbard) {
		return switch (scabbard) {
			case WOOD -> 1;
			case STONE -> 2;
			default -> Spirit.KEENEST;
		};
	}

	/** How keen the sword in this hunter's hand may get. */
	static int keenest(final Player hunter) {
		WeaponMaterial scabbard = metal(hunter);
		return scabbard == null ? 0 : keenest(scabbard);
	}

	// ── What it costs them ────────────────────────────────────────

	/** What drawing the blade does to its scabbard: more, the harder the blade is. */
	public static int worn(final WeaponMaterial scabbard, final WeaponMaterial blade) {
		return 1 + (int) Math.ceil(Math.max(0.0, -harder(scabbard, blade)));
	}

	/** Whether the hunter's scabbard is hard enough to take something off the edge drawn along it. */
	static boolean rubs(final Player hunter, final ItemStack sword) {
		WeaponMaterial blade = blade(sword);
		WeaponMaterial scabbard = metal(hunter);
		return scabbard != null && blade != null && harder(scabbard, blade) > 0.0;
	}

	/** The blade has been drawn: the scabbard is the worse for it, and one worn through leaves the hunter with a bare blade. */
	static void drew(final ServerPlayer hunter, final ItemStack sword) {
		WeaponMaterial blade = blade(sword);
		GridInventory grid = GridService.get(hunter);
		if (hunter.hasInfiniteMaterials() || blade == null || !(grid.scabbard().getItem() instanceof ScabbardItem made)) {
			return;
		}
		ItemStack scabbard = grid.scabbard().copy();
		scabbard.hurtAndBreak(worn(made.material, blade), hunter.level(), hunter, broken -> {
			hunter.level().playSound(null, hunter.blockPosition(), MistinnSounds.HIT_WOOD, SoundSource.PLAYERS, 1.0F, 0.6F);
			hunter.sendSystemMessage(Component.translatable("message.mistinn.scabbard.broken"), true);
		});
		GridService.set(hunter, grid.withScabbard(scabbard));
	}
}
