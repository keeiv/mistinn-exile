package life.shizune.mistinn.duel;

import life.shizune.mistinn.Mistinn;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.fabric.api.resource.v1.pack.PackActivationType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/**
 * The duel ground: a sea of its own under a late dusk, where each fight's place stands apart. A world made for
 * head-on fights carries the data pack that adds it; the hunter waits in 神火村 between fights ({@link DuelVillage}).
 */
public final class DuelGround {
	public static final String PACK_ID = "mistinn:duel";
	public static final ResourceKey<Level> KEY = ResourceKey.create(Registries.DIMENSION, Mistinn.id("duel_ground"));
	/** Where a hunter comes to 神火村: on the road in, at the mountain's door, well away from every place. */
	public static final BlockPos QUAY = new BlockPos(0, 97, 1280);

	private DuelGround() {
	}

	public static void init() {
		boolean registered = ResourceLoader.registerBuiltinPack(Mistinn.id("duel"),
			FabricLoader.getInstance().getModContainer(Mistinn.MOD_ID).orElseThrow(),
			Component.translatable("mode.mistinn.duel"), PackActivationType.NORMAL);
		if (!registered) {
			Mistinn.LOGGER.error("Could not register the head-on data pack");
		}
	}
}
