package life.shizune.mistinn.hunt;

import com.mojang.serialization.Codec;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.achievement.Achievement;
import life.shizune.mistinn.achievement.AchievementService;
import life.shizune.mistinn.board.Board;
import life.shizune.mistinn.duel.DuelService;
import life.shizune.mistinn.expedition.Grounds;
import life.shizune.mistinn.story.WorldMode;
import life.shizune.mistinn.team.DownService;
import life.shizune.mistinn.training.TrainingGround;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/**
 * 天下潔: paralysis once threw whoever jumped in it into the sky, and one time in a hundred it still does. The hunter
 * goes up like a petal and comes down like a stone. That fall kills, whatever breaks it, but it costs nothing: no
 * gravestone, nothing dropped, no salt lost, no gear worn.
 */
public final class Hirari {
	public static final ResourceKey<DamageType> HIRARI = ResourceKey.create(Registries.DAMAGE_TYPE, Mistinn.id("hirari"));
	private static final float CHANCE = 0.01F;
	/** Blocks a tick. Under ten, past which a server takes the hunter for a cheat; it still carries them over two hundred blocks up. */
	private static final double UP = 9.5;
	/** Ticks a hunter is given to be off the ground, and the tick at which they are well and truly flying. */
	private static final int LEAVES = 10;
	private static final int FLYING = 20;

	/** How many ticks this hunter has been flying. Saved, so leaving in the air does not turn it into an ordinary fall. Death ends it. */
	private static final AttachmentType<Integer> ALOFT = AttachmentRegistry.<Integer>create(Mistinn.id("hirari"), builder -> builder.persistent(Codec.INT));

	private Hirari() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				if (is(player) && player.isAlive()) {
					fly(player);
				}
			}
		});
	}

	/** Whether this hunter is up there, or has just come down from it: their death, if this is one, costs nothing. */
	public static boolean is(final Player player) {
		return player.hasAttached(ALOFT);
	}

	/** Paralysis has caught a hunter: whether, this once, it throws them instead of holding them. */
	static boolean takes(final ServerPlayer player) {
		if (player.getRandom().nextFloat() >= CHANCE || !can(player)) {
			return false;
		}
		fling(player);
		return true;
	}

	/** Not under a roof, nor where a death is not theirs alone to pay: a duel, the board, an expedition, a world that ends with them. */
	private static boolean can(final ServerPlayer player) {
		ServerLevel level = player.level();
		return player.isAlive() && player.gameMode() == GameType.SURVIVAL && player.onGround() && !player.isPassenger() && !is(player) && !DownService.isDown(player)
			&& level.canSeeSky(player.blockPosition().above()) && !level.getServer().isHardcore() && !DuelService.practice(level) && !Board.is(level)
			&& !Grounds.is(level) && !level.dimension().equals(TrainingGround.KEY) && WorldMode.of(level.getServer()) != WorldMode.PATH;
	}

	/** Up they go. */
	public static void fling(final ServerPlayer player) {
		ServerLevel level = player.level();
		player.setAttached(ALOFT, 0);
		player.setDeltaMovement(new Vec3(0.0, UP, 0.0));
		player.syncVelocity = true;
		level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.PLAYERS, 1.6F, 1.3F);
	}

	private static void fly(final ServerPlayer player) {
		int ticks = player.getAttachedOrElse(ALOFT, 0) + 1;
		if (player.isCreative() || player.isSpectator()) {
			player.removeAttached(ALOFT);
			return;
		}
		player.setAttached(ALOFT, ticks);
		// the landing is dealt with below: the game's own would spend a totem on it, or only put them down
		player.resetFallDistance();
		ServerLevel level = player.level();
		if (ticks % 2 == 0) {
			level.sendParticles(ParticleTypes.CHERRY_LEAVES, true, true, player.getX(), player.getY() + 0.6, player.getZ(), 3, 0.5, 0.6, 0.5, 0.0);
		}
		boolean landed = ticks > LEAVES && (player.onGround() || player.isInWater() || player.isInLava() || player.isPassenger());
		if (landed && ticks <= FLYING) {
			// something was in the way after all
			player.removeAttached(ALOFT);
		} else if (landed) {
			DamageSource fall = level.damageSources().source(HIRARI);
			// what is told of a death is read off the last blow taken
			player.getCombatTracker().recordDamage(fall, player.getHealth());
			// and their own screen has to know what it was
			level.broadcastDamageEvent(player, fall);
			DownService.dieOutright(player, fall);
		} else if (ticks == FLYING) {
			AchievementService.grant(player, Achievement.HIRARI);
		}
	}
}
