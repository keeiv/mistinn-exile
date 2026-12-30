package life.shizune.mistinn.hunt;

import life.shizune.mistinn.forge.FacingBlock;
import life.shizune.mistinn.work.Work;
import life.shizune.mistinn.work.WorkService;
import life.shizune.mistinn.work.WorksPostBlockEntity;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** 狩獵桌: the hunters' ledger, open on a desk: which beast to go after next, and how far into its frenzy ({@link Departure}). */
public class HuntersLedgerBlock extends FacingBlock {
	public HuntersLedgerBlock(final Properties properties) {
		super(properties);
	}

	@Override
	protected InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult hitResult) {
		if (player instanceof ServerPlayer hunter) {
			ServerPlayNetworking.send(hunter, new Departure.OpenPayload(pos, Writ.now(), WorksPostBlockEntity.near(level, pos, Work.LODGE, WorkService.REACH), ThornLetter.open(hunter)));
		}
		return InteractionResult.SUCCESS;
	}
}
