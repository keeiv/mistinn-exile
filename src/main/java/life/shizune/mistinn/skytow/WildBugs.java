package life.shizune.mistinn.skytow;

import life.shizune.mistinn.registry.MistinnSounds;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

/**
 * 野蟲: skytow bugs are bred from the ones that gather in firefly bushes on dark nights. A hunter who carries a case and
 * reaches into a bush at night with an empty hand coaxes one in: a third bug for a while, which leaves when its time
 * is up. Reaching in again keeps it longer.
 */
public final class WildBugs {
	/** How long after one is coaxed in before reaching in again keeps it longer: a hand held in the bush is not a call. */
	public static final int AGAIN_TICKS = 10 * 20;

	private WildBugs() {
	}

	/**
	 * Whether this reach into a block would coax a wild bug: an empty hand, a firefly bush, a dark night, a case carried,
	 * and no bug coaxed in a moment ago.
	 */
	public static boolean coaxes(final Player player, final Level level, final InteractionHand hand, final BlockPos pos) {
		Skytow bugs = Skytow.of(player);
		return hand == InteractionHand.MAIN_HAND && player.getMainHandItem().isEmpty() && level.getBlockState(pos).is(Blocks.FIREFLY_BUSH)
			&& level.isDarkOutside() && bugs.held() > 0 && bugs.wild() <= SkytowService.WILD_TICKS - AGAIN_TICKS && !player.isSpectator()
			&& (!(player instanceof ServerPlayer hunter) || SkytowService.carriesCase(hunter));
	}

	/** A wild bug into the case (or the one there kept longer), with the bush's glow drawn after the hand. */
	public static void coax(final ServerPlayer player, final BlockPos pos) {
		Skytow bugs = Skytow.of(player);
		boolean fresh = bugs.wild() <= 0;
		// counted into the case at once, not at the next look; the bugs still out keep their own clocks
		player.setAttached(Skytow.BUGS, new Skytow(bugs.held() > 0 ? SkytowService.home(player) + 1 : 0, bugs.away(), SkytowService.WILD_TICKS, bugs.strung()));
		ServerLevel level = player.level();
		level.sendParticles(ParticleTypes.FIREFLY, pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5, 6, 0.3, 0.3, 0.3, 0.0);
		level.playSound(null, pos, MistinnSounds.SKYTOW_BACK, SoundSource.PLAYERS, 0.6F, 1.2F);
		player.sendOverlayMessage(Component.translatable(fresh ? "message.mistinn.skytow.wild" : "message.mistinn.skytow.wild_again"));
	}

	public static void register() {
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			if (!coaxes(player, level, hand, hit.getBlockPos())) {
				return InteractionResult.PASS;
			}
			if (player instanceof ServerPlayer server) {
				coax(server, hit.getBlockPos());
			}
			return InteractionResult.SUCCESS;
		});
	}
}
