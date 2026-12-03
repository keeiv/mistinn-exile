package life.shizune.mistinn.test;

import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.animal.nautilus.AbstractNautilus;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The leak tour's containers that one block cannot open: a large chest (two chests joined) and the inventories of the
 * mounts a hunter tames, the horse and the nautilus.
 */
@SuppressWarnings("UnstableApiUsage")
final class LeakMounts {
	private LeakMounts() {
	}

	/** Two chests side by side, joined as one, used as the hunter would. */
	static void largeChest(final ClientGameTestContext context, final TestSingleplayerContext world) {
		LeakLog.stop = "container large_chest";
		boolean used = world.getServer().computeOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			ServerLevel level = server.overworld();
			Direction ahead = player.getDirection();
			BlockPos left = player.blockPosition().relative(ahead, 2);
			// a left half joins the chest on its facing's clockwise side
			Direction facing = ahead.getOpposite();
			BlockPos right = left.relative(facing.getClockWise());
			BlockState chest = Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, facing);
			for (BlockPos pos : new BlockPos[] {left, right}) {
				level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
				level.setBlockAndUpdate(pos.above(), Blocks.AIR.defaultBlockState());
			}
			level.setBlockAndUpdate(left, chest.setValue(ChestBlock.TYPE, ChestType.LEFT));
			level.setBlockAndUpdate(right, chest.setValue(ChestBlock.TYPE, ChestType.RIGHT));
			BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(left), Direction.UP, left, false);
			return player.gameMode.useItemOn(player, level, ItemStack.EMPTY, InteractionHand.MAIN_HAND, hit).consumesAction();
		});
		context.waitTicks(6);
		photograph(context, "large_chest", used);
		world.getServer().runOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			Direction ahead = player.getDirection();
			BlockPos left = player.blockPosition().relative(ahead, 2);
			server.overworld().setBlockAndUpdate(left, Blocks.AIR.defaultBlockState());
			server.overworld().setBlockAndUpdate(left.relative(ahead.getOpposite().getClockWise()), Blocks.AIR.defaultBlockState());
		});
	}

	/** Summons the mount still and tame beside the hunter and opens its inventory, as riding it and pressing the key would. */
	static void mount(final ClientGameTestContext context, final TestSingleplayerContext world, final String name) {
		LeakLog.stop = "container " + name;
		boolean opened = world.getServer().computeOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			ServerLevel level = server.overworld();
			EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.withDefaultNamespace(name));
			Entity mount = type.create(level, EntitySpawnReason.COMMAND);
			if (mount == null) {
				return false;
			}
			BlockPos pos = player.blockPosition().relative(player.getDirection(), 2);
			mount.snapTo(pos, 0.0F, 0.0F);
			if (mount instanceof Mob mob) {
				mob.setNoAi(true);
			}
			if (mount instanceof AbstractHorse horse) {
				horse.setTamed(true);
				level.addFreshEntity(horse);
				horse.openCustomInventoryScreen(player);
				return true;
			}
			if (mount instanceof AbstractNautilus nautilus) {
				nautilus.tame(player);
				level.addFreshEntity(nautilus);
				nautilus.openCustomInventoryScreen(player);
				return true;
			}
			return false;
		});
		context.waitTicks(8);
		photograph(context, name, opened);
		world.getServer().runCommand("kill @e[type=minecraft:" + name + "]");
		context.waitTicks(4);
	}

	private static void photograph(final ClientGameTestContext context, final String name, final boolean used) {
		String opened = MistinnVanillaLeakTest.current(context);
		if (!used || opened.isEmpty()) {
			LeakLog.NOTES.add("using " + name + " opened nothing");
		} else {
			LeakCrawl.shot(context, "container-" + name, opened);
			context.runOnClient(mc -> LayoutLog.record(name, mc.gui.screen()));
		}
		MistinnVanillaLeakTest.closeAll(context);
	}
}
