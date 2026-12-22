package life.shizune.mistinn.expedition;

import static life.shizune.mistinn.expedition.ExpeditionBuilds.BUILDS;
import static life.shizune.mistinn.expedition.ExpeditionBuilds.hold;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import life.shizune.mistinn.block.GravestoneBlockEntity;
import life.shizune.mistinn.team.DownService;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;

/** A gathered party leaving for its ground: the ground built or restocked, and each hunter there sent across. */
final class ExpeditionDeparture {
	private ExpeditionDeparture() {
	}

	static void depart(final MinecraftServer server, final Expedition.Muster muster) {
		ServerLevel from = server.getLevel(muster.hub().dimension());
		ServerLevel there = server.getLevel(muster.ground());
		Layout layout = Expedition.LAYOUTS.get(muster.ground());
		ServerPlayer leader = server.getPlayerList().getPlayer(muster.leader());
		if (from == null || there == null || layout == null) {
			return;
		}
		if (server.overworld().getDifficulty() == Difficulty.PEACEFUL) {
			if (leader != null) {
				leader.sendSystemMessage(Component.translatable("message.mistinn.expedition.refused.peaceful").withStyle(ChatFormatting.GRAY));
			}
			return;
		}
		if (BUILDS.containsKey(muster.ground())) {
			// the ground is not built yet: the party waits by the hub, and is told so once
			long now = server.overworld().getGameTime();
			hold(there, layout, now + Expedition.WAIT + Expedition.HOLD_AFTER);
			Expedition.MUSTERS.add(new Expedition.Muster(muster.leader(), muster.ground(), muster.hub(), now + Expedition.WAIT, true));
			if (!muster.waited()) {
				Component word = Component.translatable("message.mistinn.expedition.preparing", Expedition.name(muster.ground())).withStyle(ChatFormatting.GRAY);
				for (ServerPlayer player : Expedition.near(from, muster.hub().pos())) {
					player.sendSystemMessage(word);
				}
			}
			return;
		}
		List<ServerPlayer> party = new ArrayList<>();
		for (ServerPlayer player : Expedition.near(from, muster.hub().pos())) {
			if (!player.hasAttached(Expedition.AWAY) && !DownService.isDown(player)) {
				party.add(player);
			}
		}
		if (party.isEmpty()) {
			if (leader != null) {
				leader.sendSystemMessage(Component.translatable("message.mistinn.expedition.nobody").withStyle(ChatFormatting.GRAY));
			}
			return;
		}
		Expedition.Ground standing = Expedition.ground(server, muster.ground());
		if (standing.inside().isEmpty()) {
			standing = restock(there, layout, standing);
		}
		long now = server.overworld().getGameTime();
		List<BlockPos> starts = layout.starts();
		for (int i = 0; i < party.size(); i++) {
			ServerPlayer hunter = party.get(i);
			BlockPos start = starts.get(i % starts.size());
			Expedition.Away away = new Expedition.Away(muster.ground(), muster.hub(), now + Expedition.LIMIT, standing.serial(), 0L);
			hunter.teleportTo(there, start.getX() + 0.5, start.getY(), start.getZ() + 0.5, Set.of(), hunter.getYRot(), 0.0F, true);
			hunter.setAttached(Expedition.AWAY, away);
			Lapse.setOut(hunter);
			standing = standing.in(hunter.getUUID(), away.ends());
			Expedition.protect(hunter);
			hunter.sendSystemMessage(Component.translatable("message.mistinn.expedition.arrived", Expedition.name(muster.ground()),
				Expedition.LIMIT / 1200L).withStyle(ChatFormatting.AQUA));
		}
		Expedition.set(server, muster.ground(), standing);
	}

	/**
	 * Sweeps a ground nobody is in and stocks it again: every creature and thing lying loose in it goes, and every
	 * gravestone; whoever left one there and is here now has their map mark taken away (the rest, when they come back).
	 */
	static Expedition.Ground restock(final ServerLevel level, final Layout layout, final Expedition.Ground standing) {
		BoundingBox box = layout.bounds();
		for (int cx = box.minX() >> 4; cx <= box.maxX() >> 4; cx++) {
			for (int cz = box.minZ() >> 4; cz <= box.maxZ() >> 4; cz++) {
				LevelChunk chunk = level.getChunk(cx, cz);
				List<BlockPos> stones = new ArrayList<>();
				for (BlockEntity entity : chunk.getBlockEntities().values()) {
					if (entity instanceof GravestoneBlockEntity stone) {
						stone.release();
						stones.add(entity.getBlockPos());
					}
				}
				for (BlockPos stone : stones) {
					level.setBlock(stone, Blocks.AIR.defaultBlockState(), 3);
				}
			}
		}
		for (Entity entity : level.getEntities((Entity) null, AABB.of(box).inflate(16.0), e -> !(e instanceof Player))) {
			entity.discard();
		}
		List<UUID> stale = new ArrayList<>(standing.stale());
		for (UUID hunter : standing.graved()) {
			ServerPlayer player = level.getServer().getPlayerList().getPlayer(hunter);
			if (player != null) {
				Expedition.forget(player, level.dimension());
			} else if (!stale.contains(hunter)) {
				stale.add(hunter);
			}
		}
		layout.stock(level, level.getRandom());
		return new Expedition.Ground(true, standing.serial() + 1, standing.inside(), List.of(), List.copyOf(stale));
	}
}
