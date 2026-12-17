package life.shizune.mistinn.terra;

import java.util.List;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.salt.SaltService;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** What moves a taken commission on: creatures brought down, tides held, the pay when it is done, and its time running out. */
public final class CommissionProgress {
	private CommissionProgress() {
	}

	/** A creature brought down: it counts for the hunter's hunt, and for each teammate near on the same hunt. */
	public static void killed(final ServerPlayer killer, final LivingEntity creature) {
		String what = EntityType.getKey(creature.getType()).toString();
		for (ServerPlayer player : killer.level().getServer().getPlayerList().getPlayers()) {
			boolean near = player == killer || player.level() == creature.level() && !player.isSpectator() && player.distanceTo(creature) <= Commissions.SHARE;
			Commissions.Taken taken = player.getAttached(Commissions.TAKEN);
			if (near && taken != null && taken.commission().kind() == Commissions.Kind.HUNT && taken.commission().what().equals(what)) {
				progress(player, taken.with(1));
			}
		}
	}

	/** A crystal tide held at a homestead: the guard of it, done, for each hunter there who took it. */
	public static void held(final ServerPlayer player, final int domain) {
		Commissions.Taken taken = player.getAttached(Commissions.TAKEN);
		if (taken != null && taken.commission().kind() == Commissions.Kind.GUARD && taken.domain() == domain) {
			progress(player, taken.with(1));
		}
	}

	/** Whether a hunter near a homestead at nightfall has taken its guard: then the tide comes that night. */
	public static boolean guarding(final List<ServerPlayer> near, final int domain) {
		return near.stream().anyMatch(player -> {
			Commissions.Taken taken = player.getAttached(Commissions.TAKEN);
			return taken != null && taken.commission().kind() == Commissions.Kind.GUARD && taken.domain() == domain;
		});
	}

	private static void progress(final ServerPlayer player, final Commissions.Taken now) {
		player.setAttached(Commissions.TAKEN, now);
		if (now.done() >= now.commission().count()) {
			done(player, now);
		} else {
			player.sendSystemMessage(Component.translatable("message.mistinn.commission.progress", now.commission().describe(), now.done(),
				now.commission().count()).withStyle(ChatFormatting.AQUA), true);
		}
	}

	/** Done: the pay, the tillers' trust one more, and the commission off the hunter's hands. */
	static void done(final ServerPlayer player, final Commissions.Taken taken) {
		player.removeAttached(Commissions.TAKEN);
		Commissions.Commission commission = taken.commission();
		SaltService.add(player, commission.salt());
		life.shizune.mistinn.achievement.AchievementService.grant(player, life.shizune.mistinn.achievement.Achievement.COMMISSION_DONE);
		if (commission.cores() > 0) {
			ItemStack cores = new ItemStack(MistinnItems.CRYSTAL_CORE, commission.cores());
			if (!player.getInventory().add(cores)) {
				player.spawnAtLocation(player.level(), cores);
			}
		}
		MinecraftServer server = player.level().getServer();
		Commissions.State state = Commissions.state(server);
		Commissions.set(server, new Commissions.State(state.boards(), state.trust() + 1, state.issued()));
		player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8F, 1.2F);
		player.sendSystemMessage(Component.translatable("message.mistinn.commission.done", commission.describe(), commission.salt())
			.withStyle(ChatFormatting.GOLD));
	}

	/** Commissions held past their time are let go, with a word. */
	static void expire(final MinecraftServer server) {
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			Commissions.Taken taken = player.getAttached(Commissions.TAKEN);
			if (taken != null && player.level().getGameTime() > taken.until()) {
				player.removeAttached(Commissions.TAKEN);
				player.sendSystemMessage(Component.translatable("message.mistinn.commission.expired", taken.commission().describe())
					.withStyle(ChatFormatting.GRAY));
			}
		}
	}
}
