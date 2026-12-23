package life.shizune.mistinn.epic;

import life.shizune.mistinn.story.StoryService;
import life.shizune.mistinn.udasru.UdasruPlaces;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.LevelData;
import org.jspecify.annotations.Nullable;

/** A hunter comes into the epic's world: dressed and sent to the inn the first time, or, late, to the others by a rung tower. */
final class EpicArrival {
	private EpicArrival() {
	}

	static void joined(final ServerPlayer player) {
		MinecraftServer server = player.level().getServer();
		if (!EpicService.active(server)) {
			return;
		}
		if (!player.getAttachedOrElse(EpicService.DRESSED, false)) {
			player.setAttached(EpicService.DRESSED, true);
			EpicKit.give(player);
			BlockPos inn = server.overworld().getAttached(EpicService.INN);
			BlockPos joining = joiningAt(server, player);
			if (joining != null) {
				// the tale is well under way: the late hunter comes to the others, by a rung tower, and wakes there after a fall
				player.teleportTo(server.overworld(), joining.getX() + 0.5, joining.getY(), joining.getZ() + 0.5, java.util.Set.of(), 180.0F, 0.0F, true);
				player.setRespawnPosition(new ServerPlayer.RespawnConfig(new LevelData.RespawnData(GlobalPos.of(Level.OVERWORLD, joining), 180.0F, 0.0F), true),
					false);
				horse(server.overworld(), player, joining);
				player.sendSystemMessage(Component.translatable("epic.mistinn.joined_late").withStyle(ChatFormatting.GOLD));
			} else if (inn != null) {
				BlockPos in = inn.offset(life.shizune.mistinn.udasru.UdasruInn.BED).above();
				player.teleportTo(server.overworld(), in.getX() + 0.5, in.getY(), in.getZ() + 0.5, java.util.Set.of(), 180.0F, 0.0F, true);
				horse(server.overworld(), player, inn.offset(life.shizune.mistinn.udasru.UdasruInn.DOOR));
			}
			if (EpicService.state(server).at() == EpicStep.WAKE) {
				ServerPlayNetworking.send(player, new StoryService.CardPayload(EpicScript.WAKE.id()));
				EpicService.HAND.put(player.getUUID(), (long) server.getTickCount() + EpicService.HAND_AFTER);
			}
		}
		life.shizune.mistinn.achievement.ApostleService.consider(player);
	}

	/**
	 * Where a hunter who joins once the tale is under way (past the fog wall) comes in: before the door of the rung tower
	 * nearest the hunters already playing, on the path that leads up to it. Null while the tale is still at the inn and
	 * the fog wall (a late hunter starts there too), or when no tower has rung.
	 */
	private static @Nullable BlockPos joiningAt(final MinecraftServer server, final ServerPlayer joining) {
		EpicState state = EpicService.state(server);
		if (state.at().ordinal() <= EpicStep.FOG_WALL.ordinal() || state.towers() == 0) {
			return null;
		}
		ServerLevel level = server.overworld();
		double sx = 0.0;
		double sz = 0.0;
		int count = 0;
		for (ServerPlayer other : level.players()) {
			if (other != joining && other.getAttachedOrElse(EpicService.DRESSED, false)) {
				sx += other.getX();
				sz += other.getZ();
				count++;
			}
		}
		UdasruPlaces.Tower best = null;
		double bestDistance = Double.MAX_VALUE;
		for (UdasruPlaces.Tower tower : UdasruPlaces.Tower.values()) {
			if (!state.rungTower(tower.bit())) {
				continue;
			}
			double distance = count == 0 ? 0.0 : Math.hypot(tower.x - sx / count, tower.z - sz / count);
			if (distance < bestDistance) {
				bestDistance = distance;
				best = tower;
			}
		}
		if (best == null) {
			return null;
		}
		int x = best.x;
		int z = best.z + EpicService.JOIN_BEFORE_DOOR;
		level.getChunk(x >> 4, z >> 4);
		return new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
	}

	/** The inn's old horse, tied by the door for the hunter it woke: tame to them, saddled, sound in wind and leg. The land is wide. */
	private static void horse(final ServerLevel level, final ServerPlayer player, final BlockPos door) {
		net.minecraft.world.entity.animal.equine.Horse horse = net.minecraft.world.entity.EntityTypes.HORSE.create(level, EntitySpawnReason.EVENT);
		if (horse == null) {
			return;
		}
		int x = door.getX() + 4;
		int z = door.getZ() + 2;
		level.getChunk(x >> 4, z >> 4);
		horse.snapTo(x + 0.5, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z + 0.5, 90.0F, 0.0F);
		horse.tameWithName(player);
		horse.setItemSlot(net.minecraft.world.entity.EquipmentSlot.SADDLE, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.SADDLE));
		horse.setCustomName(Component.translatable("epic.mistinn.horse"));
		horse.setPersistenceRequired();
		net.minecraft.world.entity.ai.attributes.AttributeInstance speed = horse.getAttribute(Attributes.MOVEMENT_SPEED);
		if (speed != null) {
			speed.setBaseValue(0.3);
		}
		net.minecraft.world.entity.ai.attributes.AttributeInstance jump = horse.getAttribute(Attributes.JUMP_STRENGTH);
		if (jump != null) {
			jump.setBaseValue(0.85);
		}
		net.minecraft.world.entity.ai.attributes.AttributeInstance health = horse.getAttribute(Attributes.MAX_HEALTH);
		if (health != null) {
			health.setBaseValue(30.0);
			horse.setHealth(30.0F);
		}
		level.addFreshEntity(horse);
	}
}
