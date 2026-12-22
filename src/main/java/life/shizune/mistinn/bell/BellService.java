package life.shizune.mistinn.bell;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import life.shizune.mistinn.block.GoldenBellBlock;
import life.shizune.mistinn.registry.MistinnAttachments;
import life.shizune.mistinn.registry.MistinnSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Blocks;
import life.shizune.mistinn.story.StoryObjectives;

/** Resting at a golden bell, and coming back to it after death. */
public final class BellService {
	private BellService() {
	}

	/**
	 * Binds the hunter to a bell that is ready for them, and the bell restores them: every part
	 * whole again (a lost limb stays lost), wounds closed, fed, the fire out, and every harmful
	 * effect gone. Each hunter has their own cooldown and their own claim on a one-time bell.
	 * One who has rested elsewhere since may bind again to a bell that is still cooling, or to a one-time bell that still
	 * holds them, but is not restored again.
	 */
	public static boolean rest(final ServerPlayer player, final BlockPos pos) {
		ServerLevel level = player.level();
		if (!(level.getBlockState(pos).getBlock() instanceof GoldenBellBlock block)
			|| !(level.getBlockEntity(pos) instanceof BellBlockEntity bell)) {
			return false;
		}
		boolean oneTime = block.isOneTime();
		GlobalPos here = GlobalPos.of(level.dimension(), pos);
		boolean bound = RestService.bound(player, here, oneTime);
		long now = System.currentTimeMillis();
		boolean mends = true;
		if (oneTime) {
			if (!bound && bell.holds(player.getUUID())) {
				// bound elsewhere since: it still owes them their one return, but mends no one twice
				return bindAgain(player, level, here, true, Component.translatable("message.mistinn.bell.rest_again"));
			}
			if (!bell.mayClaim(player.getUUID())) {
				player.sendSystemMessage(Component.translatable("message.mistinn.bell.claimed"), true);
				return false;
			}
			bell.claim(player.getUUID());
			mends = RestService.oneTimeMends(player, now);
		} else {
			long remaining = bell.remainingCooldown(player, now);
			if (remaining > 0L) {
				long minutes = Math.ceilDiv(remaining, TimeUnit.MINUTES.toMillis(1));
				if (!bound) {
					// the way back is theirs at once; only the mending has to wait
					return bindAgain(player, level, here, false, Component.translatable("message.mistinn.bell.rest_cooling", minutes));
				}
				player.sendSystemMessage(Component.translatable("message.mistinn.bell.cooldown", minutes), true);
				// other hunters can complete the lighthouse objective while the bell is quiet
				StoryObjectives.rested(player);
				return false;
			}
			bell.startCooldown(player.getUUID(), now);
		}
		RestService.bind(player, here, oneTime);
		if (mends) {
			restore(player);
			if (oneTime) {
				RestService.set(player, RestService.get(player).withMended(now));
			}
		}
		level.playSound(null, pos, MistinnSounds.GOLDEN_BELL_REST, SoundSource.BLOCKS, oneTime ? 0.35F : 1.0F, oneTime ? 1.12F : 1.0F);
		level.sendParticles(oneTime ? ParticleTypes.WAX_ON : ParticleTypes.END_ROD,
			pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5, oneTime ? 6 : 24, 0.4, 0.5, 0.4, 0.02);
		player.sendSystemMessage(Component.translatable(!oneTime ? "message.mistinn.bell.rest"
			: mends ? "message.mistinn.bell.rest_once" : "message.mistinn.bell.rest_once_unmended"), true);
		StoryObjectives.rested(player);
		life.shizune.mistinn.achievement.AchievementService.grant(player, life.shizune.mistinn.achievement.Achievement.BELL);
		// the bell carries over the shore, and the dead come to it
		life.shizune.mistinn.enemy.NoiseService.emit(player, life.shizune.mistinn.enemy.NoiseService.Noise.BELL);
		return true;
	}

	/** Rung again after resting elsewhere: the bell takes the hunter back, softly, and mends nothing. */
	private static boolean bindAgain(final ServerPlayer player, final ServerLevel level, final GlobalPos here, final boolean oneTime, final Component said) {
		RestService.bind(player, here, oneTime);
		level.playSound(null, here.pos(), MistinnSounds.GOLDEN_BELL_REST, SoundSource.BLOCKS, 0.3F, 1.2F);
		player.sendSystemMessage(said, true);
		StoryObjectives.rested(player);
		return true;
	}

	/** What a bell's ring restores: parts, wounds, hunger, fire and harmful effects. */
	public static void restore(final ServerPlayer player) {
		life.shizune.mistinn.body.BodyService.restoreAll(player);
		life.shizune.mistinn.body.WoundService.clearAll(player);
		player.getFoodData().setFoodLevel(20);
		player.getFoodData().setSaturation(5.0F);
		player.clearFire();
		for (net.minecraft.world.effect.MobEffectInstance effect : java.util.List.copyOf(player.getActiveEffects())) {
			if (effect.getEffect().value().getCategory() == net.minecraft.world.effect.MobEffectCategory.HARMFUL) {
				player.removeEffect(effect.getEffect());
			}
		}
	}

	/** Respawned players waiting to be moved to their bell, with the ticks left to wait. */
	private static final Map<UUID, Integer> PENDING = new HashMap<>();
	/**
	 * Vanilla finishes placing a respawned player after the respawn event, so moving them inside
	 * the event is undone; wait a couple of ticks first.
	 */
	private static final int RESPAWN_DELAY_TICKS = 2;

	public static void queueRespawn(final ServerPlayer player) {
		PENDING.put(player.getUUID(), RESPAWN_DELAY_TICKS);
	}

	/** Clears any pending bell respawns when a world closes. */
	public static void clear() {
		PENDING.clear();
	}

	/** Called at the end of every server tick. */
	public static void tick(final MinecraftServer server) {
		if (PENDING.isEmpty()) {
			return;
		}
		Iterator<Map.Entry<UUID, Integer>> entries = PENDING.entrySet().iterator();
		while (entries.hasNext()) {
			Map.Entry<UUID, Integer> entry = entries.next();
			int left = entry.getValue() - 1;
			if (left > 0) {
				entry.setValue(left);
				continue;
			}
			entries.remove();
			ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
			if (player != null && player.isAlive()) {
				onRespawn(player);
			}
		}
	}

	/**
	 * After a death, bring the player back to the bell they rested at, if it still stands. One whose bed came last is
	 * already beside it; a bed that is gone leaves them to the bell.
	 */
	static void onRespawn(final ServerPlayer player) {
		boolean bedLast = RestService.refresh(player).bedLast();
		GlobalPos bell = player.getAttached(MistinnAttachments.BELL);
		if (bell == null || bedLast) {
			return;
		}
		ServerLevel level = player.level().getServer().getLevel(bell.dimension());
		if (level == null || !(level.getBlockState(bell.pos()).getBlock() instanceof GoldenBellBlock block)
			|| !matchesBinding(player, level, bell.pos(), block)) {
			player.sendSystemMessage(Component.translatable("message.mistinn.bell.gone"), false);
			if (RestService.release(player)) {
				// the bell a one-time bell stood in front of is still theirs
				onRespawn(player);
			}
			return;
		}
		BlockPos stand = standingSpot(level, bell.pos());
		if (!player.teleportTo(level, stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, Set.of(), player.getYRot(), 0.0F, true)) {
			return;
		}
		if (block.isOneTime()) {
			// each hunter it took is brought back once; it cracks when the last of them has been
			boolean last = !(level.getBlockEntity(bell.pos()) instanceof BellBlockEntity entity) || entity.spend(player.getUUID());
			boolean another = RestService.release(player);
			if (last) {
				level.setBlockAndUpdate(bell.pos(), Blocks.AIR.defaultBlockState());
				level.playSound(null, bell.pos(), MistinnSounds.ORE_BELL_BREAK, SoundSource.BLOCKS, 1.0F, 1.0F);
				level.sendParticles(ParticleTypes.WAX_OFF, bell.pos().getX() + 0.5, bell.pos().getY() + 0.5, bell.pos().getZ() + 0.5, 30, 0.3, 0.4, 0.3, 0.05);
				player.sendSystemMessage(Component.translatable("message.mistinn.bell.cracked"), false);
			} else {
				level.playSound(null, bell.pos(), MistinnSounds.GOLDEN_BELL_REST, SoundSource.BLOCKS, 0.3F, 1.2F);
				player.sendSystemMessage(Component.translatable("message.mistinn.bell.spent"), false);
			}
			if (another) {
				player.sendSystemMessage(Component.translatable("message.mistinn.bell.before"), false);
			}
		} else {
			level.playSound(null, bell.pos(), MistinnSounds.GOLDEN_BELL_REST, SoundSource.BLOCKS, 0.6F, 0.8F);
			player.sendSystemMessage(Component.translatable("message.mistinn.bell.returned"), true);
		}
	}

	private static boolean matchesBinding(final ServerPlayer player, final ServerLevel level, final BlockPos pos, final GoldenBellBlock block) {
		boolean oneTimeBinding = player.getAttachedOrElse(MistinnAttachments.ONE_TIME_BELL, false);
		if (!block.isOneTime()) {
			return !oneTimeBinding;
		}
		return level.getBlockEntity(pos) instanceof BellBlockEntity bell && bell.canReturn(player.getUUID(), !oneTimeBinding);
	}

	/** A free spot beside the bell with room for a player, or above it as a last resort. */
	private static BlockPos standingSpot(final ServerLevel level, final BlockPos bell) {
		for (Direction direction : Direction.Plane.HORIZONTAL) {
			for (int dy = 0; dy <= 1; dy++) {
				BlockPos feet = bell.relative(direction).above(dy);
				boolean room = level.getBlockState(feet).getCollisionShape(level, feet).isEmpty()
					&& level.getBlockState(feet.above()).getCollisionShape(level, feet.above()).isEmpty();
				boolean floor = !level.getBlockState(feet.below()).getCollisionShape(level, feet.below()).isEmpty();
				if (room && floor) {
					return feet;
				}
			}
		}
		return bell.above();
	}
}
