package life.shizune.mistinn.test;

import java.util.List;
import java.util.Set;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.boss.BossMove;
import life.shizune.mistinn.keeper.Snuffer;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;

/** The lamp-room checks of MistinnBossTest: the lamps make the rooms, and a cornered hunter is still reached. */
final class BossRoomChecks {
	private BossRoomChecks() {
	}

	/** Its four lamps are its room's, wherever in the room it stands: lit while it is off to one side, they still stagger it. */
	static void lampsAreTheRooms(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos stage) {
		List<BlockPos> lamps = List.of(stage.offset(-8, 0, -8), stage.offset(8, 0, -8), stage.offset(-8, 0, 8), stage.offset(8, 0, 8));
		world.getServer().runOnServer(server -> {
			for (BlockPos lamp : lamps) {
				server.overworld().setBlockAndUpdate(lamp, life.shizune.mistinn.registry.MistinnBlocks.LAMP_STAND.defaultBlockState());
			}
			MistinnBossTest.keeper(server, stage).setHealth(Snuffer.MAX_HEALTH * 0.4F);
		});
		context.waitTicks(5);
		world.getServer().runOnServer(server -> {
			Snuffer keeper = MistinnBossTest.keeper(server, stage);
			MistinnBossTest.check(keeper.dark(), "below half, the room has gone dark");
			String bar = keeper.barName().getString();
			MistinnBossTest.check(bar.contains("◇◇◇◇"), "in the dark its health bar shows its lamps, none lit: " + bar);
			// off to one side of its room: the far lamps are more than twelve blocks from where it stands
			keeper.teleportTo(stage.getX() + 6.5, stage.getY(), stage.getZ() + 6.5);
			for (BlockPos lamp : lamps) {
				server.overworld().setBlockAndUpdate(lamp, server.overworld().getBlockState(lamp).setValue(life.shizune.mistinn.keeper.LampStandBlock.LIT, true));
			}
		});
		context.waitTicks(3);
		world.getServer().runOnServer(server -> {
			MistinnBossTest.check(MistinnBossTest.keeper(server, stage).staggered(), "four lit lamps stagger it, wherever in its room it stands");
			String bar = MistinnBossTest.keeper(server, stage).barName().getString();
			MistinnBossTest.check(bar.contains("◆◆◆◆"), "and its bar shows all four lit: " + bar);
		});
		context.waitTicks(Snuffer.STAGGER_TICKS + 10);
		world.getServer().runOnServer(server -> {
			MistinnBossTest.check(!MistinnBossTest.keeper(server, stage).staggered(), "but the same four throw it off balance only once: it is on its feet again");
			for (BlockPos lamp : lamps) {
				server.overworld().setBlockAndUpdate(lamp, Blocks.AIR.defaultBlockState());
			}
			MistinnBossTest.clear(server, stage);
		});
	}

	/** A hunter standing in a far corner of the room is walked down and struck, not thrust at from out of reach. */
	static void reachesACorneredHunter(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos stage) {
		world.getServer().runOnServer(server -> {
			for (BlockPos floor : BlockPos.betweenClosed(stage.offset(9, -1, 9), stage.offset(14, -1, 14))) {
				server.overworld().setBlockAndUpdate(floor, Blocks.STONE.defaultBlockState());
			}
			ServerPlayer player = MistinnBossTest.player(server);
			player.teleportTo(server.overworld(), stage.getX() + 12.5, stage.getY(), stage.getZ() + 12.5, Set.of(), 0.0F, 0.0F, true);
			BodyService.restoreAll(player);
			MistinnBossTest.keeper(server, stage).getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(40.0);
		});
		boolean struck = false;
		List<String> moves = new java.util.ArrayList<>();
		for (int i = 0; i < 20 && !struck; i++) {
			context.waitTicks(10);
			struck = world.getServer().computeOnServer(server -> {
				ServerPlayer player = MistinnBossTest.player(server);
				// pinned in the corner: the hunter does not move
				player.teleportTo(server.overworld(), stage.getX() + 12.5, stage.getY(), stage.getZ() + 12.5, Set.of(), player.getYRot(), player.getXRot(), true);
				BossMove move = MistinnBossTest.keeper(server, stage).currentMove();
				moves.add((move == null ? "-" : move.id()) + "@" + String.format("%.1f", MistinnBossTest.keeper(server, stage).distanceTo(player)));
				return BodyService.get(player).total() < life.shizune.mistinn.body.Body.FULL.total();
			});
		}
		MistinnBossTest.check(struck, "a cornered hunter is reached and struck within ten seconds: " + moves);
		world.getServer().runOnServer(server -> {
			for (BlockPos floor : BlockPos.betweenClosed(stage.offset(11, -1, 11), stage.offset(14, -1, 14))) {
				server.overworld().setBlockAndUpdate(floor, Blocks.AIR.defaultBlockState());
			}
			MistinnBossTest.clear(server, stage);
		});
	}
}
