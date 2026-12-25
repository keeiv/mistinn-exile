package life.shizune.mistinn.letter;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import life.shizune.mistinn.achievement.Achievement;
import life.shizune.mistinn.achievement.AchievementService;
import life.shizune.mistinn.board.Board;
import life.shizune.mistinn.dev.DevWorld;
import life.shizune.mistinn.duel.DuelService;
import life.shizune.mistinn.registry.MistinnComponents;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.registry.MistinnParticles;
import life.shizune.mistinn.registry.MistinnSounds;
import life.shizune.mistinn.still.StillGround;
import life.shizune.mistinn.training.TrainingGround;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.util.Mth;
import net.minecraft.util.Unit;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.WritableBookContent;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * 隨風而去的信使: a hunter who has written something in a book and quill, and stands with it somewhere high under the open
 * sky for two minutes, has it carried off by the wind. What is in their hand then is a letter to them. What they wrote is
 * not lost: it is kept on the letter, and read after its last page.
 */
public final class LetterService {
	/** Ticks a hunter stands there; in the developer world a few seconds do. */
	public static final int STANDS = 20 * 120;
	private static final int STANDS_DEV = 20 * 8;
	/** They may look about and shift their feet this far, and be off the ground for this many ticks (a hop). */
	private static final double SHIFTED = 3.0;
	private static final int HOP = 20;
	/** How far down the ground must lie around them, at how many of the places looked at; or how far above the sea they are. */
	private static final int DROP = 16;
	private static final int PLACES = 6;
	private static final int ABOVE_SEA = 64;
	/** The sea of an ordinary world: a flat one has its own far below its ground, which would make a hill of every field. */
	private static final int SEA = 63;
	private static final int[] RINGS = {10, 20};
	private static final int WAYS = 8;

	/** One hunter's wait: where it began, for how long, and since when they have been in the air. */
	private static final class Wait {
		private Vec3 at = Vec3.ZERO;
		private int ticks;
		private int aloft;
	}

	private static final Map<UUID, Wait> WAITS = new HashMap<>();

	private LetterService() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				tick(player);
			}
		});
		ServerPlayerEvents.LEAVE.register(player -> WAITS.remove(player.getUUID()));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> WAITS.clear());
	}

	/** One tick of a hunter's day, whatever they have in hand. */
	public static void tick(final ServerPlayer player) {
		InteractionHand hand = holding(player);
		if (hand == null) {
			WAITS.remove(player.getUUID());
			return;
		}
		Wait wait = WAITS.computeIfAbsent(player.getUUID(), id -> new Wait());
		wait.aloft = player.onGround() ? 0 : wait.aloft + 1;
		boolean stays = wait.ticks > 0 && player.position().distanceToSqr(wait.at) <= SHIFTED * SHIFTED && wait.aloft <= HOP;
		if (!stays) {
			wait.ticks = 0;
			wait.at = player.position();
			if (!player.onGround()) {
				return;
			}
		}
		// the look around is the dear part, and nothing about it changes from one tick to the next
		if ((wait.ticks == 0 || wait.ticks % 20 == 0) && !may(player)) {
			wait.ticks = 0;
			return;
		}
		wait.ticks++;
		int whole = DevWorld.is(player.level().getServer()) ? STANDS_DEV : STANDS;
		if (wait.ticks >= whole) {
			WAITS.remove(player.getUUID());
			arrive(player, hand);
		} else if (wait.ticks > whole / 2 && wait.ticks % (wait.ticks > whole * 5 / 6 ? 4 : 14) == 0) {
			// it is on its way: petals, on a wind there was none of
			player.level().sendParticles(MistinnParticles.ORANGE_BLOSSOM, player.getX(), player.getY() + 3.0, player.getZ(), 1, 2.5, 0.6, 2.5, 0.0);
		}
	}

	/** The hand with a book and quill in it that something is written in, or null. */
	private static @org.jspecify.annotations.Nullable InteractionHand holding(final ServerPlayer player) {
		for (InteractionHand hand : InteractionHand.values()) {
			if (written(player.getItemInHand(hand))) {
				return hand;
			}
		}
		return null;
	}

	/** Whether this is a book and quill, unsigned, with more than blanks in it. */
	public static boolean written(final ItemStack stack) {
		if (!stack.is(net.minecraft.world.item.Items.WRITABLE_BOOK)) {
			return false;
		}
		WritableBookContent content = stack.get(DataComponents.WRITABLE_BOOK_CONTENT);
		return content != null && content.getPages(false).anyMatch(page -> !page.isBlank());
	}

	private static boolean may(final ServerPlayer player) {
		ServerLevel level = player.level();
		return player.isAlive() && !player.isSpectator() && !player.isPassenger() && !DuelService.practice(level) && !Board.is(level) && !StillGround.is(level)
			&& !level.dimension().equals(TrainingGround.KEY) && high(level, player.blockPosition());
	}

	/** Somewhere high: the sky is open above, and the ground falls away around it, or the sea is far below. */
	public static boolean high(final ServerLevel level, final BlockPos at) {
		if (!level.canSeeSky(at.above())) {
			return false;
		}
		if (at.getY() >= Math.max(SEA, level.getSeaLevel()) + ABOVE_SEA) {
			return true;
		}
		int below = 0;
		for (int ring : RINGS) {
			for (int way = 0; way < WAYS; way++) {
				float turn = Mth.TWO_PI * way / WAYS;
				int x = at.getX() + Math.round(Mth.cos(turn) * ring);
				int z = at.getZ() + Math.round(Mth.sin(turn) * ring);
				if (level.hasChunk(x >> 4, z >> 4) && at.getY() - level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) >= DROP) {
					below++;
				}
			}
		}
		return below >= PLACES;
	}

	/** The book is a letter now. A hunter who has had one before gets another the same way, for the first may be lost. */
	private static void arrive(final ServerPlayer player, final InteractionHand hand) {
		ItemStack letter = new ItemStack(MistinnItems.HUNTER_LETTER);
		letter.set(DataComponents.WRITABLE_BOOK_CONTENT, player.getItemInHand(hand).get(DataComponents.WRITABLE_BOOK_CONTENT));
		if (player.getStats().getValue(Stats.CUSTOM.get(Stats.DEATHS)) == 0) {
			letter.set(MistinnComponents.UNFALLEN, Unit.INSTANCE);
		}
		player.setItemInHand(hand, letter);
		ServerLevel level = player.level();
		level.sendParticles(MistinnParticles.ORANGE_BLOSSOM, player.getX(), player.getY() + 2.2, player.getZ(), 44, 1.6, 0.9, 1.6, 0.0);
		level.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 0.2, player.getZ(), 14, 0.5, 0.05, 0.5, 0.06);
		// the first time, the achievement brings the sound with it
		if (!AchievementService.grant(player, Achievement.MESSENGER.id)) {
			level.playSound(null, player.getX(), player.getY(), player.getZ(), MistinnSounds.LETTER_ARRIVES, SoundSource.PLAYERS, 0.8F, 1.0F);
		}
	}
}
