package life.shizune.mistinn.awakening;

import life.shizune.mistinn.forge.FacingBlock;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** 醒刃台: where a liberated weapon, held in the hand, is awakened ({@link Unbinding}). */
public class UnbindingStandBlock extends FacingBlock {
	public UnbindingStandBlock(final Properties properties) {
		super(properties);
	}

	@Override
	protected InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult hitResult) {
		if (player instanceof ServerPlayer hunter) {
			if (Awakening.takes(hunter.getMainHandItem())) {
				ServerPlayNetworking.send(hunter, new Unbinding.OpenPayload(pos));
			} else {
				Unbinding.refuse(hunter, Unbinding.Result.WEAPON);
			}
		}
		return InteractionResult.SUCCESS;
	}
}
