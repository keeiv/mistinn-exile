package life.shizune.mistinn.client.dragon;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import org.jspecify.annotations.Nullable;

import life.shizune.mistinn.client.duel.DuelCutscene;
import life.shizune.mistinn.duel.Duel;

/** The lamp a hunter carries through the opening lights what it comes near, on their own screen alone and for as long as it burns. */
final class CarriedLight {
	private static final int GIVES = 11;

	private static @Nullable BlockPos lit;

	private CarriedLight() {
	}

	static void tick(final Minecraft mc) {
		if (mc.level == null || mc.player == null) {
			lit = null;
			return;
		}
		DuelCutscene scene = DuelCutscene.current();
		boolean burns = scene != null && scene.duel == Duel.WHITE_DRAGON && scene.time(1.0F) < scene.script.drop;
		BlockPos at = burns ? BlockPos.containing(mc.player.getX(), mc.player.getY() + 1.2, mc.player.getZ()) : null;
		if (at != null && at.equals(lit)) {
			return;
		}
		if (lit != null && mc.level.getBlockState(lit).is(Blocks.LIGHT)) {
			mc.level.setBlock(lit, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
		}
		lit = null;
		if (at != null && mc.level.getBlockState(at).isAir()) {
			mc.level.setBlock(at, Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, GIVES), Block.UPDATE_CLIENTS);
			lit = at;
		}
	}
}
