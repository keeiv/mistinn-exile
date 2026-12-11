package life.shizune.mistinn.board;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/**
 * 鹽棋子: a piece off the inn's board, pressed from a pinch of salt. Turned over in the hand anywhere in the world it
 * sets the board: who else is to play and how. On the board itself it is the lid of one's own box: what has been
 * earned, what it can be spent on, and the way to get up from the game.
 */
public class SaltPieceItem extends Item {
	/** Opens the table or the box, whichever the hunter is at; the client sets it. */
	public static Runnable opener = () -> {
	};

	public SaltPieceItem(final Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(final Level level, final Player player, final InteractionHand hand) {
		if (level.isClientSide()) {
			opener.run();
		}
		return InteractionResult.SUCCESS;
	}
}
