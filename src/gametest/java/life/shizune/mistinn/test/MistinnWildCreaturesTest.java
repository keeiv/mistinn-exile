package life.shizune.mistinn.test;

import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import life.shizune.mistinn.domain.Domain;
import life.shizune.mistinn.domain.DomainService;
import life.shizune.mistinn.registry.MistinnBlocks;
import life.shizune.mistinn.registry.MistinnEntities;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.terra.TerraFauna;
import life.shizune.mistinn.wild.ChalkTortoise;
import life.shizune.mistinn.wild.LanternToad;
import life.shizune.mistinn.wild.WildService;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;

/**
 * The wilds' animals. A lantern toad comes of itself on the fen's peat (not on bare stone), follows lantern moss and two
 * fed it have a toadlet; brought down it leaves lantern moss. A chalk tortoise comes of itself on ochre grit; struck, it
 * draws into its shell, stops, and the next blow reaches it far less; it puts its head out again after a while. A fen and
 * a stand of spires laid down near the hunter are stocked with their animals once their ground is turned. Pictures: a
 * toad at night, its lantern shining (wild-toad.png), and a tortoise out and drawn in (wild-tortoise.png,
 * wild-tortoise-tucked.png).
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnWildCreaturesTest implements FabricClientGameTest {
	private static final int Y = 100;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("gamemode creative @a");
			world.getServer().runCommand("gamerule spawn_mobs false");
			world.getServer().runCommand("gamerule advance_time false");
			world.getServer().runCommand("time set 6000");
			context.waitTicks(20);

			// the wilds stocked with their animals once their ground is turned
			BlockPos fen = lay(context, world, Domain.Kind.FEN, 70);
			BlockPos spires = lay(context, world, Domain.Kind.SPIRES, -70);
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				int toads = stock(server, level, fen, LanternToad.class);
				int tortoises = stock(server, level, spires, ChalkTortoise.class);
				check(toads > 0, "the fen is stocked with lantern toads: " + toads);
				int leeches = level.getEntitiesOfClass(life.shizune.mistinn.wild.MireLeech.class, new AABB(fen).inflate(64.0, 40.0, 64.0)).size();
				check(leeches > 0, "and with mire leeches lying in its mire: " + leeches);
				check(tortoises > 0, "the spires are stocked with chalk tortoises: " + tortoises);
			});

			BlockPos[] at = new BlockPos[1];
			LanternToad[] toads = new LanternToad[2];
			ChalkTortoise[] tortoise = new ChalkTortoise[1];
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				ServerPlayer player = player(server);
				at[0] = player.blockPosition().atY(Y).offset(0, 0, 200);
				BlockPos p = at[0];
				for (int x = -10; x <= 10; x++) {
					for (int z = -10; z <= 10; z++) {
						level.setBlock(p.offset(x, -1, z), (x < 0 ? MistinnBlocks.FEN_PEAT : MistinnBlocks.OCHRE_GRIT).defaultBlockState(), 2);
						for (int y = 0; y <= 4; y++) {
							level.setBlock(p.offset(x, y, z), Blocks.AIR.defaultBlockState(), 2);
						}
					}
				}
				level.setBlock(p.offset(-6, -1, 6), Blocks.STONE.defaultBlockState(), 2);
				// stand there first, so the ground is loaded and the animals set down stay
				player.teleportTo(level, p.getX() + 0.5, Y, p.getZ() - 6.5, Set.of(), 0.0F, 20.0F, true);
			});
			context.waitTicks(40);
			world.getConnection().waitForChunksRender();
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				ServerPlayer player = player(server);
				BlockPos p = at[0];
				RandomSource random = RandomSource.create(1L);
				check(LanternToad.checkSpawnRules(MistinnEntities.LANTERN_TOAD, level, EntitySpawnReason.NATURAL, p.offset(-4, 0, 0), random), "a toad comes of itself on peat");
				check(!LanternToad.checkSpawnRules(MistinnEntities.LANTERN_TOAD, level, EntitySpawnReason.NATURAL, p.offset(-6, 0, 6), random), "not on bare stone");
				check(ChalkTortoise.checkSpawnRules(MistinnEntities.CHALK_TORTOISE, level, EntitySpawnReason.NATURAL, p.offset(4, 0, 0), random),
					"a tortoise comes of itself on ochre grit in the light");
				for (int i = 0; i < 2; i++) {
					toads[i] = MistinnEntities.LANTERN_TOAD.create(level, EntitySpawnReason.EVENT);
					toads[i].snapTo(p.getX() - 4.5, Y, p.getZ() + 0.5 + i * 1.2, 0.0F, 0.0F);
					level.addFreshEntity(toads[i]);
				}
				check(toads[0].isFood(new ItemStack(MistinnItems.LANTERN_MOSS)) && !toads[0].isFood(new ItemStack(Items.WHEAT)), "lantern moss is a toad's food");
				toads[0].setInLove(player);
				toads[1].setInLove(player);
				tortoise[0] = MistinnEntities.CHALK_TORTOISE.create(level, EntitySpawnReason.EVENT);
				tortoise[0].snapTo(p.getX() + 4.5, Y, p.getZ() + 0.5, 0.0F, 0.0F);
				level.addFreshEntity(tortoise[0]);
				check(tortoise[0].isFood(new ItemStack(MistinnItems.DRY_TUSSOCK)), "dry tussock is a tortoise's food");
			});
			boolean toadlet = false;
			for (int i = 0; i < 300 && !toadlet; i++) {
				context.waitTick();
				toadlet = world.getServer().computeOnServer(server -> server.overworld()
					.getEntitiesOfClass(LanternToad.class, new AABB(at[0]).inflate(16.0), LanternToad::isBaby).size() > 0);
			}
			check(toadlet, "two toads fed lantern moss have a toadlet");

			// a picture of the tortoise out and about
			picture(context, world, at[0].offset(4, 0, 0), 3.2, 1.0F, "wild-tortoise");
			// struck, it draws in; the next blow reaches it far less
			float[] lost = new float[2];
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				ChalkTortoise t = tortoise[0];
				float before = t.getHealth();
				t.hurtServer(level, level.damageSources().playerAttack(player(server)), 6.0F);
				lost[0] = before - t.getHealth();
				check(t.isTucked(), "struck, it draws into its shell");
				check(t.getNavigation().isDone(), "and stops");
			});
			// past the moment a blow cannot land again
			context.waitTicks(25);
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				ChalkTortoise t = tortoise[0];
				float before = t.getHealth();
				t.hurtServer(level, level.damageSources().playerAttack(player(server)), 6.0F);
				lost[1] = before - t.getHealth();
				check(lost[1] > 0.0F && lost[1] < lost[0] * 0.6F, "drawn in, the next blow reaches it far less: " + lost[0] + " then " + lost[1]);
			});
			context.waitTicks(20);
			picture(context, world, at[0].offset(4, 0, 0), 3.2, 1.0F, "wild-tortoise-tucked");
			boolean out = false;
			for (int i = 0; i < ChalkTortoise.TUCK + 40 && !out; i++) {
				context.waitTick();
				out = world.getServer().computeOnServer(server -> !tortoise[0].isTucked());
			}
			check(out, "it puts its head out again after a while");

			// brought down: what each leaves
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				toads[1].kill(level);
				check(dropped(level, toads[1].blockPosition(), MistinnItems.LANTERN_MOSS), "a toad brought down leaves lantern moss");
				tortoise[0].kill(level);
				check(dropped(level, tortoise[0].blockPosition(), Items.BONE_MEAL), "a tortoise brought down leaves bone meal");
			});

			// a toad at night, its lantern shining
			world.getServer().runCommand("time set 18000");
			world.getServer().runCommand("kill @e[type=item]");
			picture(context, world, toads[0].blockPosition(), 2.4, 0.5F, "wild-toad");
		}
	}

	/** Lays a wild of this kind beside the hunter and waits for its ground to be turned. */
	private static BlockPos lay(final ClientGameTestContext context, final TestSingleplayerContext world, final Domain.Kind kind, final int dx) {
		BlockPos[] centre = new BlockPos[1];
		world.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			centre[0] = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, player(server).blockPosition().offset(dx, 0, 0));
			WildService.settleAt(level, kind, centre[0], 48);
		});
		for (int i = 0; i < 80; i++) {
			context.waitTicks(10);
			if (world.getServer().computeOnServer(server -> DomainService.waiting() == 0) && i > 3) {
				break;
			}
		}
		context.waitTicks(20);
		return centre[0];
	}

	/** Stocks the chunks around a wild's middle and counts the animals of its kind there. */
	private static int stock(final MinecraftServer server, final ServerLevel level, final BlockPos centre, final Class<? extends net.minecraft.world.entity.Mob> kind) {
		Domain domain = DomainService.at(server, centre.getX(), centre.getZ());
		check(domain != null, "a wild lies at " + centre);
		for (int cx = -3; cx <= 3; cx++) {
			for (int cz = -3; cz <= 3; cz++) {
				LevelChunk chunk = level.getChunk((centre.getX() >> 4) + cx, (centre.getZ() >> 4) + cz);
				TerraFauna.stock(level, chunk, domain);
			}
		}
		return level.getEntitiesOfClass(kind, new AABB(centre).inflate(64.0, 40.0, 64.0)).size();
	}

	/** A picture from in front of this spot, a little above, looking down at it. */
	private static void picture(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos target, final double back,
		final float up, final String name) {
		world.getServer().runOnServer(server -> {
			ServerPlayer player = player(server);
			player.getAbilities().flying = true;
			player.onUpdateAbilities();
			double eye = 1.62 + up;
			float pitch = (float) Math.toDegrees(Math.atan2(eye - 0.3, back));
			player.teleportTo(server.overworld(), target.getX() + 0.5 - back * 0.7, target.getY() + up, target.getZ() + 0.5 - back * 0.7, Set.of(), -45.0F, pitch, true);
		});
		context.waitTicks(20);
		world.getConnection().waitForChunksRender();
		context.takeScreenshot(TestScreenshotOptions.of(name).disableCounterPrefix().withDestinationDir(Path.of("photos")));
	}

	private static boolean dropped(final ServerLevel level, final BlockPos at, final net.minecraft.world.item.Item item) {
		List<ItemEntity> items = level.getEntitiesOfClass(ItemEntity.class, new AABB(at).inflate(3.0));
		return items.stream().anyMatch(e -> e.getItem().is(item));
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError("failed: " + what);
		}
		System.out.println("[mistinn wild creatures] ok: " + what);
	}
}
