package life.shizune.mistinn.registry;

import com.mojang.serialization.Codec;
import java.util.List;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.awakening.Trait;
import life.shizune.mistinn.grid.Placed;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;

/** The mod's data components: what its items carry with them. */
public final class MistinnComponents {
	/** What a backpack holds, laid out in its grid. Travels with the backpack item. */
	public static final DataComponentType<List<Placed>> BACKPACK_CONTENTS = Registry.register(
		BuiltInRegistries.DATA_COMPONENT_TYPE,
		Mistinn.id("backpack_contents"),
		DataComponentType.<List<Placed>>builder().persistent(Placed.LIST_CODEC).networkSynchronized(Placed.LIST_STREAM_CODEC).build()
	);

	/** 維修磨損: points of maximum durability repairs have worn away for good. Shown in the tooltip. */
	public static final DataComponentType<Integer> REPAIR_WEAR = Registry.register(
		BuiltInRegistries.DATA_COMPONENT_TYPE,
		Mistinn.id("repair_wear"),
		DataComponentType.<Integer>builder().persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT).build()
	);

	/** 銳利: how much of its edge a weapon has lost; one that has none of this is sharp. The hand does not bob for it. */
	public static final DataComponentType<Integer> EDGE_LOST = Registry.register(
		BuiltInRegistries.DATA_COMPONENT_TYPE,
		Mistinn.id("edge_lost"),
		DataComponentType.<Integer>builder().persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT).ignoreSwapAnimation().build()
	);

	/** 武器覺醒: the traits a liberated weapon has been awakened to, a step each from the first. */
	public static final DataComponentType<List<Trait>> AWAKENING = Registry.register(
		BuiltInRegistries.DATA_COMPONENT_TYPE,
		Mistinn.id("awakening"),
		DataComponentType.<List<Trait>>builder().persistent(Trait.CODEC.listOf()).networkSynchronized(Trait.STREAM_CODEC.apply(ByteBufCodecs.list())).build()
	);

	/** 狩獵銘牌: the records cut into a plaque. */
	public static final DataComponentType<life.shizune.mistinn.hunt.HuntPlaque> HUNT_PLAQUE = Registry.register(
		BuiltInRegistries.DATA_COMPONENT_TYPE,
		Mistinn.id("hunt_plaque"),
		DataComponentType.<life.shizune.mistinn.hunt.HuntPlaque>builder().persistent(life.shizune.mistinn.hunt.HuntPlaque.CODEC)
			.networkSynchronized(life.shizune.mistinn.hunt.HuntPlaque.STREAM_CODEC).build()
	);

	/** 工樁: the work a builder's stake was taken up with, and how far it had come. */
	public static final DataComponentType<life.shizune.mistinn.work.WorkSite> WORK_SITE = Registry.register(
		BuiltInRegistries.DATA_COMPONENT_TYPE,
		Mistinn.id("work_site"),
		DataComponentType.<life.shizune.mistinn.work.WorkSite>builder().persistent(life.shizune.mistinn.work.WorkSite.CODEC)
			.networkSynchronized(life.shizune.mistinn.work.WorkSite.STREAM_CODEC).build()
	);

	/** A long sword whose scabbard is a thing of its own by now: it was made without one, or has handed over the one it was found in. */
	public static final DataComponentType<net.minecraft.util.Unit> UNSHEATHED = Registry.register(
		BuiltInRegistries.DATA_COMPONENT_TYPE,
		Mistinn.id("unsheathed"),
		DataComponentType.<net.minecraft.util.Unit>builder().persistent(net.minecraft.util.Unit.CODEC)
			.networkSynchronized(net.minecraft.util.Unit.STREAM_CODEC).ignoreSwapAnimation().build()
	);

	/** A letter that came to a hunter who had never fallen: it does not speak of the time they did. */
	public static final DataComponentType<net.minecraft.util.Unit> UNFALLEN = Registry.register(
		BuiltInRegistries.DATA_COMPONENT_TYPE,
		Mistinn.id("unfallen"),
		DataComponentType.<net.minecraft.util.Unit>builder().persistent(net.minecraft.util.Unit.CODEC)
			.networkSynchronized(net.minecraft.util.Unit.STREAM_CODEC).build()
	);

	/** 予願圖騰項鍊: how many deaths it will still see its hunter through. Not durability: nothing mends it, and no fall wears it. */
	public static final DataComponentType<Integer> WISHES = Registry.register(
		BuiltInRegistries.DATA_COMPONENT_TYPE,
		Mistinn.id("wishes"),
		DataComponentType.<Integer>builder().persistent(Codec.intRange(0, life.shizune.mistinn.hunt.WishPendant.WISHES))
			.networkSynchronized(ByteBufCodecs.VAR_INT).build()
	);

	private MistinnComponents() {
	}

	public static void init() {
		// loading the class registers the fields above
	}
}
