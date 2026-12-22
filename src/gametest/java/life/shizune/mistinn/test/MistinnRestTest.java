package life.shizune.mistinn.test;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import life.shizune.mistinn.bell.BellService;
import life.shizune.mistinn.bell.Rest;
import life.shizune.mistinn.bell.RestService;
import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.body.WoundService;
import life.shizune.mistinn.body.Wounds;
import life.shizune.mistinn.client.death.MissionEndScreen;
import life.shizune.mistinn.registry.MistinnBlocks;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Bells and beds: the last of the two brings a hunter back, the death screen offers both, and a night's sleep counts. */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnRestTest implements FabricClientGameTest {
	/** Where the bed and the bell stand, a good way apart. */
	private BlockPos bed;
	private BlockPos bell;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("gamemode survival @a");
			world.getServer().runCommand("gamerule keep_inventory true");
			world.getServer().runCommand("difficulty easy");
			world.getServer().runCommand("gamerule spawn_mobs false");
			world.getServer().runCommand("kill @e[type=!player]");
			context.waitTicks(10);
			world.getServer().runOnServer(this::build);
			context.waitTicks(10);

			// the bed after the bell
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				goTo(player, this.bell);
				check(BellService.rest(player, this.bell), "the bell rings");
				goTo(player, this.bed);
				use(player, this.bed);
				check(!RestService.bellFirst(player), "a bed used after the bell comes first");
				check(RestService.get(player).bed().equals(Optional.of(GlobalPos.of(player.level().dimension(), this.bed))), "and is known for the bed it is");
			});
			fall(context, world);
			check(context.computeOnClient(mc -> ((MissionEndScreen) mc.gui.screen()).choiceCount()) == 3, "the death screen offers the bed, the bell, and rest");
			context.takeScreenshot("rest-choice");
			choose(context, 0);
			world.getServer().runOnServer(server -> check(near(player(server), this.bed), "the first choice wakes them by the bed"));
			context.takeScreenshot("rest-woke-by-bed");

			// the other way, from the same screen
			fall(context, world);
			choose(context, 1);
			world.getServer().runOnServer(server -> {
				check(near(player(server), this.bell), "the second choice wakes them by the bell");
				check(RestService.bellFirst(player(server)), "and the bell comes first from now on");
			});

			// a bed that is gone leaves them to the bell
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				goTo(player, this.bed);
				use(player, this.bed);
				check(!RestService.bellFirst(player), "back to the bed");
				player.level().setBlockAndUpdate(this.bed, Blocks.AIR.defaultBlockState());
			});
			fall(context, world);
			choose(context, 0);
			world.getServer().runOnServer(server -> {
				check(near(player(server), this.bell), "with the bed broken, the bell brings them back");
				check(RestService.get(player(server)).bed().isEmpty(), "and the bed is forgotten");
			});
			world.getServer().runOnServer(this::anAnchor);
			world.getServer().runOnServer(MistinnRestTest::onlyTheFallenChoose);

			// a night slept through
			world.getServer().runOnServer(server -> {
				this.build(server);
				ServerPlayer player = player(server);
				goTo(player, this.bed);
				BodyService.set(player, BodyService.get(player).with(BodyPart.TORSO, 10.0F).with(BodyPart.LEFT_ARM, 0.0F));
				player.setAttached(life.shizune.mistinn.food.HungerCap.CAP, 12);
				WoundService.set(player, Wounds.NONE.with(BodyPart.LEFT_LEG, Wounds.Wound.NONE.fractured(true).splint(player.level().getGameTime() + WoundService.SPLINT_TICKS)));
			});
			// the test world holds its clock still; a night has to be able to pass
			world.getServer().runCommand("gamerule advance_time true");
			world.getServer().runCommand("time set 14000");
			context.waitTicks(5);
			world.getServer().runOnServer(server -> {
				use(player(server), this.bed);
				check(player(server).isSleeping(), "the hunter lies down");
			});
			context.waitTicks(125);
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				check(!player.isSleeping(), "and wakes in the morning");
				float max = BodyService.max(player);
				float torso = BodyService.get(player).get(BodyPart.TORSO);
				check(torso >= 10.0F + max * RestService.NIGHT_SHARE - 0.01F && torso < max, "a little better, not whole: " + torso);
				check(BodyService.get(player).get(BodyPart.LEFT_ARM) == 0.0F, "a destroyed part is not slept away");
				check(!WoundService.get(player).get(BodyPart.LEFT_LEG).any(), "the leg in the splint has knit: " + WoundService.get(player));
				check(life.shizune.mistinn.food.HungerCap.of(player) == 14, "the stomach has settled by a drumstick: " + life.shizune.mistinn.food.HungerCap.of(player));
				check(RestService.get(player).nights().size() == 1, "one night counted: " + RestService.get(player).nights());
			});
		}
	}

	private void build(final MinecraftServer server) {
		ServerPlayer player = player(server);
		ServerLevel level = server.overworld();
		if (this.bed == null) {
			BlockPos feet = player.blockPosition();
			this.bed = feet.offset(8, 0, 0);
			this.bell = feet.offset(-24, 0, 0);
		}
		for (BlockPos middle : List.of(this.bed, this.bell)) {
			for (BlockPos at : BlockPos.betweenClosed(middle.offset(-3, 0, -3), middle.offset(3, 3, 3))) {
				level.setBlockAndUpdate(at, Blocks.AIR.defaultBlockState());
			}
			for (BlockPos at : BlockPos.betweenClosed(middle.offset(-3, -1, -3), middle.offset(3, -1, 3))) {
				level.setBlockAndUpdate(at, Blocks.STONE.defaultBlockState());
			}
		}
		BlockState foot = net.minecraft.world.level.block.Blocks.BED.red().defaultBlockState()
			.setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, Direction.NORTH);
		level.setBlock(this.bed.south(), foot, 18);
		level.setBlock(this.bed, foot.setValue(net.minecraft.world.level.block.AbstractBedBlock.PART, net.minecraft.world.level.block.state.properties.BedPart.HEAD), 18);
		level.setBlockAndUpdate(this.bell, MistinnBlocks.GOLDEN_BELL.defaultBlockState());
	}

	/** An anchor is a bed of the Nether: it comes after the bell too, and keeps its charge when the bell is what brings them back. */
	private void anAnchor(final MinecraftServer server) {
		ServerPlayer player = player(server);
		ServerLevel level = server.overworld();
		BlockPos pos = this.bell.above(6);
		level.setBlockAndUpdate(pos, Blocks.RESPAWN_ANCHOR.defaultBlockState().setValue(RespawnAnchorBlock.CHARGE, 2));
		ServerPlayer.RespawnConfig config = new ServerPlayer.RespawnConfig(
			net.minecraft.world.level.storage.LevelData.RespawnData.of(level.dimension(), pos, 0.0F, 0.0F), false);
		player.setRespawnPosition(config, true);
		check(!RestService.bellFirst(player), "an anchor used after the bell comes first");
		BellService.rest(player, this.bell);
		check(RestService.bellFirst(player), "the bell rung again comes before it");
		player.findRespawnPositionAndUseSpawnBlock(true, net.minecraft.world.level.portal.TeleportTransition.DO_NOTHING);
		check(level.getBlockState(pos).getValue(RespawnAnchorBlock.CHARGE) == 2, "the anchor spends nothing on a hunter the bell brings back");
		RestService.anchor(player, pos);
		check(!RestService.bellFirst(player), "the same anchor used again takes them back");
		player.setRespawnPosition(null, false);
		level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
	}

	private static void onlyTheFallenChoose(final MinecraftServer server) {
		ServerPlayer player = player(server);
		Rest before = RestService.get(player);
		RestService.choose(player, !before.bedLast());
		check(before.equals(RestService.get(player)), "a choice from someone still standing means nothing");
	}

	/** The hunter dies away from both, and the death screen comes up in full. */
	private static void fall(final ClientGameTestContext context, final TestSingleplayerContext world) {
		context.waitTicks(10);
		world.getServer().runOnServer(server -> player(server).kill(player(server).level()));
		context.waitFor(mc -> mc.gui.screen() instanceof MissionEndScreen, 200);
		context.waitTicks(160);
	}

	private static void choose(final ClientGameTestContext context, final int index) {
		double[] at = context.computeOnClient(mc -> {
			double[] gui = ((MissionEndScreen) mc.gui.screen()).choiceCentre(index);
			double scale = mc.getWindow().getGuiScale();
			return new double[] {gui[0] * scale, gui[1] * scale};
		});
		context.getInput().setCursorPos(at[0], at[1]);
		context.waitTicks(2);
		context.getInput().pressMouse(MistinnClientGameTest.LEFT);
		context.waitFor(mc -> mc.gui.screen() == null && mc.player != null && mc.player.isAlive(), 200);
		context.waitTicks(20);
	}

	private static void goTo(final ServerPlayer player, final BlockPos pos) {
		player.teleportTo(player.level(), pos.getX() + 1.5, pos.getY(), pos.getZ() + 0.5, Set.of(), 90.0F, 20.0F, true);
	}

	/** The hunter uses the block at their feet's side, as a right click would. */
	private static void use(final ServerPlayer player, final BlockPos pos) {
		player.gameMode.useItemOn(player, player.level(), net.minecraft.world.item.ItemStack.EMPTY, InteractionHand.MAIN_HAND,
			new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
	}

	private static boolean near(final ServerPlayer player, final BlockPos pos) {
		return player.isAlive() && player.blockPosition().closerThan(pos, 4.0);
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void check(final boolean condition, final String message) {
		if (!condition) {
			throw new AssertionError(message);
		}
	}
}
