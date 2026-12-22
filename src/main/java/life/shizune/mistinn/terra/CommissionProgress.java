package life.shizune.mistinn.terra;

import com.mojang.serialization.Codec;
import java.util.List;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.salt.SaltService;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** What moves a taken commission on: creatures brought down, tides held, the pay when it is done, and its time running out. */
public final class CommissionProgress {
	/** When the hunter left the world, while they are out of it. Not kept through death: nobody dies while away. */
	private static final AttachmentType<Long> LEFT = AttachmentRegistry.create(Mistinn.id("commission_left"), builder -> builder.persistent(Codec.LONG));

	private CommissionProgress() {
	}

	/** The days a commission is held for are the hunter's own: the time they are out of the world is not counted. */
	static void register() {
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> left(handler.getPlayer()));
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> back(handler.getPlayer()));
	}

	/** A hunter with a commission leaves the world: its clock stands still from here. */
	public static void left(final ServerPlayer player) {
		if (player.hasAttached(Commissions.TAKEN)) {
			player.setAttached(LEFT, player.level().getGameTime());
		}
	}

	/** They are back: the time they were gone goes onto the end of it. */
	public static void back(final ServerPlayer player) {
		Long since = player.removeAttached(LEFT);
		Commissions.Taken taken = player.getAttached(Commissions.TAKEN);
		if (since != null && taken != null) {
			player.setAttached(Commissions.TAKEN, taken.later(Math.max(0L, player.level().getGameTime() - since)));
		}
	}

	/** What was handed over for a delivery that never came to its end goes back to whoever brought it. */
	static void returnGoods(final ServerPlayer player, final Commissions.Taken taken) {
		if (taken.commission().kind() != Commissions.Kind.DELIVER || taken.done() <= 0) {
			return;
		}
		ItemStack goods = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(taken.commission().what())), taken.done());
		player.sendSystemMessage(Component.translatable("message.mistinn.commission.returned", goods.getHoverName(), taken.done()).withStyle(ChatFormatting.GRAY));
		while (!goods.isEmpty()) {
			ItemStack some = goods.split(goods.getMaxStackSize());
			if (!player.getInventory().add(some)) {
				player.spawnAtLocation(player.level(), some);
			}
		}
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
				returnGoods(player, taken);
			}
		}
	}
}
