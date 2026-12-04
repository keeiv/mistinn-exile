package life.shizune.mistinn.duel;

import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.world.Builder;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.fabric.api.resource.v1.pack.PackActivationType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

/**
 * The duel ground: a sea of its own under a late dusk, where each fight's place stands apart. A world made for
 * head-on fights carries the data pack that adds it; the hunter waits on a quay between fights.
 */
public final class DuelGround {
	public static final String PACK_ID = "mistinn:duel";
	public static final ResourceKey<Level> KEY = ResourceKey.create(Registries.DIMENSION, Mistinn.id("duel_ground"));
	/** Where the hunter stands between fights: the quay, well away from every place. */
	public static final BlockPos QUAY = new BlockPos(0, 64, 96);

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

	/** The quay: a square of worn stone on the water with a lantern at each corner. Built again each time, as it was. */
	public static void quay(final ServerLevel level) {
		Builder b = new Builder(level, QUAY.below(), RandomSource.create(0x51554159L));
		for (int x = -3; x <= 3; x++) {
			for (int z = -3; z <= 3; z++) {
				boolean edge = Math.abs(x) == 3 || Math.abs(z) == 3;
				b.fill(x, -4, z, x, -1, z, Blocks.STONE_BRICKS);
				b.set(x, 0, z, edge ? Blocks.POLISHED_ANDESITE : (x + z & 1) == 0 ? Blocks.STONE_BRICKS : Blocks.CRACKED_STONE_BRICKS);
				b.clear(x, 1, z, x, 4, z);
			}
		}
		for (int[] corner : new int[][] {{-3, -3}, {3, -3}, {-3, 3}, {3, 3}}) {
			b.set(corner[0], 1, corner[1], Blocks.STONE_BRICK_WALL);
			b.set(corner[0], 2, corner[1], Blocks.LANTERN);
		}
	}
}
