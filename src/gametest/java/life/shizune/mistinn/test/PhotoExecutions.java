package life.shizune.mistinn.test;

import java.util.Set;
import life.shizune.mistinn.body.Body;
import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.grid.GridService;
import life.shizune.mistinn.registry.MistinnBlocks;
import life.shizune.mistinn.registry.MistinnItems;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.levelgen.Heightmap;
import static life.shizune.mistinn.test.MistinnPhotoTest.HUNTER_Z;
import static life.shizune.mistinn.test.MistinnPhotoTest.player;
import static life.shizune.mistinn.test.MistinnPhotoTest.shot;

/** The photo run's execution shots: five finishers caught by the execution camera on a cleared stage at sunset. */
public final class PhotoExecutions {
	private PhotoExecutions() {
	}

	/**
	 * Five finishers at sunset on a clearing north of the drop station, each taken by the execution camera at the
	 * moment that reads best, and the mission-end screen after one. A husk stands in for the zombies (it does not
	 * burn in the last light) and the archer wears an iron helmet for the same reason; nothing else spawns.
	 */
	static void executions(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos station) {
		world.getServer().runCommand("difficulty normal");
		world.getServer().runCommand("gamerule spawn_mobs false");
		world.getServer().runCommand("time set 12950");
		BlockPos stage = world.getServer().computeOnServer(server -> clearing(server.overworld(), station.offset(0, 0, -18)));
		execution(context, world, stage, "execution-grapple", net.minecraft.world.entity.EntityTypes.HUSK, mob -> { }, 34, true);
		execution(context, world, stage, "execution-fist-slam", net.minecraft.world.entity.EntityTypes.WARDEN, mob -> { }, 21, false);
		execution(context, world, stage, "execution-charge", net.minecraft.world.entity.EntityTypes.RAVAGER, mob -> { }, 23, false);
		execution(context, world, stage, "execution-neck-twist", net.minecraft.world.entity.EntityTypes.ENDERMAN, mob -> { }, 33, false);
		execution(context, world, stage, "execution-headshot", net.minecraft.world.entity.EntityTypes.SKELETON, mob -> {
			mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
			mob.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
		}, 30, false);
		world.getServer().runCommand("gamerule spawn_mobs true");
	}

	/** Levels a grass clearing around a spot (the camera needs room on every side) and returns its middle, on the grass. */
	private static BlockPos clearing(final ServerLevel level, final BlockPos near) {
		level.getChunk(near);
		int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, near.getX(), near.getZ());
		for (int dx = -8; dx <= 8; dx++) {
			for (int dz = -8; dz <= 8; dz++) {
				BlockPos column = new BlockPos(near.getX() + dx, y, near.getZ() + dz);
				level.setBlockAndUpdate(column.below(2), net.minecraft.world.level.block.Blocks.DIRT.defaultBlockState());
				level.setBlockAndUpdate(column.below(), net.minecraft.world.level.block.Blocks.GRASS_BLOCK.defaultBlockState());
				for (int up = 0; up <= 24; up++) {
					level.setBlockAndUpdate(column.above(up), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
				}
			}
		}
		// whole trees round the edge too, so no crown is left hanging over a cut trunk
		for (BlockPos at : BlockPos.betweenClosed(near.offset(-14, y - near.getY() - 3, -14), near.offset(14, y - near.getY() + 24, 14))) {
			net.minecraft.world.level.block.state.BlockState state = level.getBlockState(at);
			if (state.is(net.minecraft.tags.BlockTags.LEAVES) || state.is(net.minecraft.tags.BlockTags.LOGS)) {
				level.setBlockAndUpdate(at, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
			}
		}
		return new BlockPos(near.getX(), y - 1, near.getZ());
	}

	private static void execution(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos station, final String name,
		final net.minecraft.world.entity.EntityType<? extends net.minecraft.world.entity.Mob> type,
		final java.util.function.Consumer<net.minecraft.world.entity.Mob> dress, final int at, final boolean missionEnd) {
		world.getServer().runOnServer(server -> {
			ServerPlayer player = player(server);
			ServerLevel level = server.overworld();
			clearPad(level, station);
			gearUp(player);
			player.getAbilities().flying = false;
			player.getAbilities().mayfly = false;
			player.onUpdateAbilities();
			player.teleportTo(level, station.getX() + 0.5, station.getY() + 1, station.getZ() + HUNTER_Z, Set.of(), -90.0F, 0.0F, true);
			player.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
			BodyService.set(player, Body.FULL.with(BodyPart.LEFT_LEG, 0.0F).with(BodyPart.RIGHT_LEG, 0.0F));
			life.shizune.mistinn.body.WoundService.clearAll(player);
		});
		context.waitTicks(60);
		boolean archer = type == net.minecraft.world.entity.EntityTypes.SKELETON;
		world.getServer().runOnServer(server -> {
			ServerPlayer player = player(server);
			ServerLevel level = server.overworld();
			net.minecraft.world.entity.Mob mob = type.create(level, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
			dress.accept(mob);
			life.shizune.mistinn.enemy.ExecutionMove move = life.shizune.mistinn.enemy.ExecutionMove.of(mob);
			// from the east: a blow lands from its reach and the move slides it out to its own spacing; an archer
			// stands well back and takes its aim
			double reach = archer ? 5.0 : Math.min(move.spacing(mob) + 0.3, 0.3 + mob.getBbWidth() / 2.0 + 0.45);
			mob.snapTo(player.getX() + reach, player.getY(), player.getZ(), 90.0F, 0.0F);
			mob.addTag("mistinn.photo_striker");
			if (!archer) {
				mob.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.FOLLOW_RANGE).setBaseValue(0.0);
			}
			level.addFreshEntity(mob);
			if (archer) {
				mob.setTarget(player);
			} else {
				life.shizune.mistinn.enemy.WindupService.land(level, mob, player);
			}
		});
		// the moment that reads best
		for (int tick = 0; tick < 600; tick++) {
			long elapsed = world.getServer().computeOnServer(server -> {
				life.shizune.mistinn.enemy.ExecutionService.Sequence sequence = player(server).getAttached(life.shizune.mistinn.enemy.ExecutionService.SEQUENCE);
				return sequence == null ? -1L : server.overworld().getGameTime() - sequence.start();
			});
			if (elapsed >= at) {
				break;
			}
			context.waitTick();
		}
		shot(context, name, true);
		context.waitForScreen(life.shizune.mistinn.client.death.MissionEndScreen.class);
		context.waitTicks(130);
		if (missionEnd) {
			shot(context, "mission-end-execution", true);
		}
		double[] back = context.computeOnClient(mc -> {
			double[] gui = ((life.shizune.mistinn.client.death.MissionEndScreen) mc.gui.screen()).choiceCentre(0);
			double scale = mc.getWindow().getGuiScale();
			return new double[] {gui[0] * scale, gui[1] * scale};
		});
		context.getInput().setCursorPos(back[0], back[1]);
		context.waitTicks(2);
		context.getInput().pressMouse(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT);
		context.waitFor(mc -> mc.player != null && mc.player.isAlive() && mc.gui.screen() == null, 400);
		world.getServer().runOnServer(server -> clearPad(server.overworld(), station));
		// long enough for the respawn message to fade before the next photo
		context.waitTicks(100);
	}

	/** Takes the last scene's striker, its gravestone and anything dropped. */
	private static void clearPad(final ServerLevel level, final BlockPos station) {
		java.util.List<net.minecraft.world.entity.Entity> gone = new java.util.ArrayList<>();
		level.getAllEntities().forEach(entity -> {
			if (entity.entityTags().contains("mistinn.photo_striker") || entity instanceof net.minecraft.world.entity.item.ItemEntity
				|| entity instanceof net.minecraft.world.entity.projectile.arrow.AbstractArrow) {
				gone.add(entity);
			}
		});
		// and any monster that wandered in
		level.getEntitiesOfClass(net.minecraft.world.entity.monster.Monster.class, new net.minecraft.world.phys.AABB(station).inflate(40.0)).forEach(gone::add);
		gone.forEach(net.minecraft.world.entity.Entity::discard);
		for (BlockPos at : BlockPos.betweenClosed(station.offset(-10, -2, -10), station.offset(10, 4, 10))) {
			if (level.getBlockState(at).is(MistinnBlocks.GRAVESTONE)) {
				level.setBlockAndUpdate(at, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
			}
		}
	}

	/** The gear of the hunter photo, which a death takes into its gravestone. */
	private static void gearUp(final ServerPlayer player) {
		player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(MistinnItems.HELMETS.get(6)));
		player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(MistinnItems.ARMORS.get(6)));
		player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(MistinnItems.LEGGINGS.get(5)));
		player.setItemSlot(EquipmentSlot.FEET, new ItemStack(MistinnItems.BOOTS.get(5)));
		GridService.set(player, GridService.get(player).withMask(new ItemStack(MistinnItems.MASKS.get(6)))
			.withRig(new ItemStack(MistinnItems.RIGS.get(6)))
			.withBackpack(new ItemStack(MistinnItems.BACKPACKS.get(6))));
	}
}
