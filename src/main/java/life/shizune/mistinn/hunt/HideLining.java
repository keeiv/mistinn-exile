package life.shizune.mistinn.hunt;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.registry.HuntItems;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * 獸皮內襯: a great beast's hide, scale or shell sewn inside a piece of armour at the smithing table. A beast is hardly
 * touched by the element it carries, and what it wore keeps some of that: each lined piece takes a share off the mark that
 * element leaves ({@link BeastElement#afflict}), the four together most of it. The blow itself lands as hard as ever.
 */
public final class HideLining {
	/** The hide a piece of armour is lined with. */
	public static final DataComponentType<Holder<Item>> COMPONENT = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
		Mistinn.id("hide_lining"),
		DataComponentType.<Holder<Item>>builder().persistent(BuiltInRegistries.ITEM.holderByNameCodec())
			.networkSynchronized(ByteBufCodecs.holderRegistry(Registries.ITEM)).build());
	/** What one piece takes off its beast's element: the common kinds, the rare and the elders. A second element gets half. */
	public static final float COMMON = 0.15F;
	public static final float RARE = 0.18F;
	public static final float ELDER = 0.2F;
	/** A mark left weaker than this is no mark at all. */
	public static final float SHRUGGED = 0.1F;

	private static final EquipmentSlot[] WORN = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
	private static @Nullable Map<Item, List<Guard>> guards;

	/** What a hide takes off one element, from 0 to 1. */
	public record Guard(BeastElement element, float share) {
	}

	private HideLining() {
	}

	/** What this hide guards against, its beast's own element first; empty for anything that is no hide. */
	public static List<Guard> guards(final Item hide) {
		if (guards == null) {
			Map<Item, List<Guard>> made = new IdentityHashMap<>();
			made.put(HuntItems.CINDER_SCALE, List.of(new Guard(BeastElement.FIRE, COMMON)));
			made.put(HuntItems.GRINDMAW_SHELL, List.of(new Guard(BeastElement.EARTH, COMMON)));
			for (BeastKind kind : HuntKinds.all()) {
				float share = switch (kind.rank()) {
					case BASE, SUBSPECIES -> COMMON;
					case RARE -> RARE;
					case ELDER -> ELDER;
				};
				BeastElement second = kind.second();
				made.put(kind.hideItem(), second == null ? List.of(new Guard(kind.element(), share))
					: List.of(new Guard(kind.element(), share), new Guard(second, share * 0.5F)));
			}
			guards = made;
		}
		return guards.getOrDefault(hide, List.of());
	}

	/** The hide this piece is lined with, or null. */
	public static @Nullable Item of(final ItemStack armour) {
		Holder<Item> hide = armour.get(COMPONENT);
		return hide == null ? null : hide.value();
	}

	/** This piece lined with that hide, whatever lined it before thrown away. */
	public static ItemStack line(final ItemStack armour, final ItemStack hide) {
		ItemStack out = armour.copyWithCount(1);
		out.set(COMPONENT, hide.getItem().builtInRegistryHolder());
		return out;
	}

	/** How much of an element's mark gets through to someone in what they wear: 1 for all of it. */
	public static float through(final LivingEntity victim, final BeastElement element) {
		float taken = 0.0F;
		for (EquipmentSlot slot : WORN) {
			Item hide = of(victim.getItemBySlot(slot));
			if (hide == null) {
				continue;
			}
			for (Guard guard : guards(hide)) {
				if (guard.element() == element) {
					taken += guard.share();
				}
			}
		}
		return Math.max(0.0F, 1.0F - taken);
	}

	/** Sets someone alight for this long, less what their lining keeps off. */
	static void burn(final LivingEntity victim, final float seconds) {
		float through = through(victim, BeastElement.FIRE);
		if (through >= SHRUGGED) {
			victim.igniteForSeconds(seconds * through);
		}
	}

	public static void init() {
		// loading the class registers the component
		HideLiningRecipe.init();
	}
}
