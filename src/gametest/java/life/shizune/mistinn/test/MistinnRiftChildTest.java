package life.shizune.mistinn.test;

import java.util.Set;
import java.util.function.BooleanSupplier;
import life.shizune.mistinn.registry.MistinnEntities;
import life.shizune.mistinn.rift.RiftChild;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * The rift's child, on a wide platform high up. Set to keep the platform's middle, it hangs over it at its height; its
 * first work is the skyfall, and a hunter who stays in the ring is struck; the next is the pull, which drags a hunter
 * standing off towards it, and one crouching a third as far; spent after it, its core lies open and a blow struck close
 * lands twice as hard, while closed only half gets through. Wounded past half it calls two hounds down, once. Brought down, the hunter has Under the Tear. Pictures of it
 * hanging, and spent.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnRiftChildTest implements FabricClientGameTest {
	private static final int Y = 200;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("gamemode survival @a");
			world.getServer().runCommand("gamerule spawn_mobs false");
			world.getServer().runCommand("gamerule advance_time false");
			world.getServer().runCommand("time set 18000");
			RiftChild[] child = new RiftChild[1];
			BlockPos[] at = new BlockPos[1];
			world.getServer().runOnServer(server -> {
				server.setDifficulty(Difficulty.NORMAL, true);
				ServerLevel level = server.overworld();
				ServerPlayer player = player(server);
				at[0] = player.blockPosition().atY(Y);
				for (int x = -16; x <= 16; x++) {
					for (int z = -16; z <= 16; z++) {
						level.setBlock(at[0].offset(x, -1, z), Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState(), 2);
					}
				}
				player.teleportTo(level, at[0].getX() + 0.5, Y, at[0].getZ() + 8.5, Set.of(), 180.0F, 0.0F, true);
				player.setHealth(player.getMaxHealth());
				RiftChild made = MistinnEntities.RIFT_CHILD.create(level, EntitySpawnReason.COMMAND);
				made.snapTo(at[0].getX() + 0.5, Y + 20.0, at[0].getZ() + 0.5, 0.0F, 0.0F);
				made.post(Vec3.atBottomCenterOf(at[0]));
				level.addFreshEntity(made);
				child[0] = made;
			});
			BlockPos p = at[0];
			check(eventually(context, () -> world.getServer().computeOnServer(server -> Math.abs(child[0].getY() - (Y + RiftChild.HANG)) < 1.0), 200),
				"it comes down to hang over the platform: " + world.getServer().computeOnServer(server -> child[0].position()));
			check(world.getServer().computeOnServer(server -> child[0].getMaxHealth() >= 300.0F && child[0].isNoGravity()), "a great foe, held up by nothing");
			check(eventually(context, () -> context.computeOnClient(mc -> mc.player.getAttachedOrElse(life.shizune.mistinn.enemy.Hunted.CHASE,
				life.shizune.mistinn.enemy.Hunted.Chase.NONE).count() >= 1 && life.shizune.mistinn.client.enemy.Pressure.target() > 0.0F), 60),
				"the hunter it hangs over is its mark, and feels hunted");
			context.runOnClient(mc -> {
				if (!mc.gui.hud.isHidden()) {
					mc.gui.hud.toggle();
				}
			});
			look(context, world, child[0], "rift-child");

			// the skyfall: rings under the hunter, and a moment later the shards
			check(eventually(context, () -> world.getServer().computeOnServer(server -> child[0].move() == RiftChild.Move.SKYFALL), 120),
				"its first work is the skyfall");
			float before = world.getServer().computeOnServer(server -> player(server).getHealth());
			context.waitTicks(RiftChild.SKYFALL_WARNING + 4);
			float after = world.getServer().computeOnServer(server -> player(server).getHealth());
			check(after < before, "a hunter who stays in the ring is struck: " + before + " -> " + after);
			world.getServer().runOnServer(server -> player(server).setHealth(player(server).getMaxHealth()));

			// the pull: dragged towards it, standing; a third as far, crouching
			check(eventually(context, () -> world.getServer().computeOnServer(server -> child[0].move() == RiftChild.Move.PULL_WINDUP), 160),
				"its next work is the pull");
			double[] dragged = new double[2];
			for (int round = 0; round < 2; round++) {
				boolean crouch = round == 1;
				if (round == 1) {
					check(eventually(context, () -> world.getServer().computeOnServer(server -> child[0].move() == RiftChild.Move.PULL_WINDUP), 400),
						"the pull comes round again");
				}
				world.getServer().runOnServer(server -> {
					ServerPlayer player = player(server);
					player.teleportTo(server.overworld(), p.getX() + 0.5, Y, p.getZ() + 12.5, Set.of(), 180.0F, 0.0F, true);
					player.setShiftKeyDown(crouch);
				});
				check(eventually(context, () -> world.getServer().computeOnServer(server -> child[0].move() == RiftChild.Move.PULL), 60), "it pulls");
				Vec3 from = world.getServer().computeOnServer(server -> player(server).position());
				check(eventually(context, () -> world.getServer().computeOnServer(server -> child[0].move() == RiftChild.Move.SPENT), 60),
					"and is spent after it");
				Vec3 to = world.getServer().computeOnServer(server -> player(server).position());
				Vec3 boss = world.getServer().computeOnServer(server -> child[0].position());
				dragged[round] = Math.hypot(from.x - boss.x, from.z - boss.z) - Math.hypot(to.x - boss.x, to.z - boss.z);
				if (round == 0) {
					check(dragged[0] > 2.0, "standing, the hunter is dragged towards it: " + dragged[0] + " blocks");
					// spent: the core open, a blow struck close lands twice as hard
					context.waitTicks(16);
					look(context, world, child[0], "rift-child-spent");
					float[] taken = world.getServer().computeOnServer(server -> {
						ServerPlayer player = player(server);
						ServerLevel level = server.overworld();
						float a = child[0].getHealth();
						child[0].setInvulnerableTime(0);
						child[0].hurtServer(level, level.damageSources().playerAttack(player), 10.0F);
						return new float[] {a - child[0].getHealth(), child[0].open() ? 1.0F : 0.0F};
					});
					check(taken[1] == 1.0F && taken[0] > 12.0F, "spent, its core is open and a blow lands twice as hard: " + taken[0]);
				}
				world.getServer().runOnServer(server -> player(server).setShiftKeyDown(false));
			}
			check(dragged[1] < dragged[0] * 0.6, "crouching and holding on, the hunter is dragged less: " + dragged[1] + " against " + dragged[0]);
			check(eventually(context, () -> world.getServer().computeOnServer(server -> !child[0].open()), 120), "the core closes again");
			float closed = world.getServer().computeOnServer(server -> {
				ServerLevel level = server.overworld();
				float a = child[0].getHealth();
				child[0].setInvulnerableTime(0);
				child[0].hurtServer(level, level.damageSources().playerAttack(player(server)), 10.0F);
				return a - child[0].getHealth();
			});
			check(closed > 0.0F && closed < 7.0F, "closed, a blow only half gets through: " + closed);
			context.runOnClient(mc -> {
				if (mc.gui.hud.isHidden()) {
					mc.gui.hud.toggle();
				}
			});
			// wounded past half: its tether cracks and it calls hounds down onto the platform, once
			world.getServer().runOnServer(server -> child[0].setHealth(child[0].getMaxHealth() * 0.4F));
			context.waitTicks(10);
			world.getServer().runOnServer(server -> {
				check(child[0].wounded() && child[0].called(), "wounded past half, it calls down out of the tear");
				java.util.List<life.shizune.mistinn.rift.RiftHound> hounds = server.overworld().getEntitiesOfClass(life.shizune.mistinn.rift.RiftHound.class,
					new net.minecraft.world.phys.AABB(p).inflate(12.0));
				check(hounds.size() == RiftChild.CALLED, "two hounds onto the platform: " + hounds.size());
				hounds.forEach(h -> h.discard());
			});
			context.waitTicks(20);
			check(world.getServer().computeOnServer(server -> server.overworld().getEntitiesOfClass(life.shizune.mistinn.rift.RiftHound.class,
				new net.minecraft.world.phys.AABB(p).inflate(12.0)).isEmpty()), "and only once");

			// brought down by the hunter: under the tear
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				child[0].setHealth(1.0F);
				child[0].setInvulnerableTime(0);
				child[0].hurtServer(level, level.damageSources().playerAttack(player(server)), 50.0F);
			});
			context.waitTicks(30);
			world.getServer().runOnServer(server -> {
				check(!child[0].isAlive(), "brought down");
				java.util.List<net.minecraft.world.entity.item.ItemEntity> drops = server.overworld().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
					child[0].getBoundingBox().inflate(8.0));
				check(drops.stream().anyMatch(d -> d.getItem().is(life.shizune.mistinn.registry.MistinnItems.RIFT_SHARD)),
					"it leaves rift shards: " + drops.stream().map(d -> d.getItem().toString()).toList());
				check(drops.stream().anyMatch(d -> d.getItem().is(life.shizune.mistinn.registry.MistinnItems.CRYSTAL_CORE)), "and crystal cores");
				check(life.shizune.mistinn.achievement.AchievementService.has(player(server), life.shizune.mistinn.achievement.Achievement.RIFT_CHILD_SLAIN),
					"and the hunter who did it has Under the Tear");
				player(server).setGameMode(GameType.CREATIVE);
			});
		}
	}

	/** A picture of it from a little way off, the hunter put back where they stood after. */
	private static void look(final ClientGameTestContext context, final TestSingleplayerContext world, final RiftChild child, final String name) {
		Vec3 back = world.getServer().computeOnServer(server -> {
			ServerPlayer player = player(server);
			Vec3 was = player.position();
			Vec3 at = child.position().add(0.0, 2.2, 0.0);
			Vec3 from = at.add(7.0, -0.5, 7.0);
			double dx = at.x - from.x;
			double dz = at.z - from.z;
			float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
			float pitch = (float) -Math.toDegrees(Math.atan2(at.y - (from.y + 1.62), Math.hypot(dx, dz)));
			player.setGameMode(GameType.SPECTATOR);
			player.teleportTo(server.overworld(), from.x, from.y, from.z, Set.of(), yaw, pitch, true);
			return was;
		});
		context.waitTicks(4);
		context.takeScreenshot(TestScreenshotOptions.of(name).disableCounterPrefix().withDestinationDir(java.nio.file.Path.of("rift_child")));
		world.getServer().runOnServer(server -> {
			ServerPlayer player = player(server);
			player.setGameMode(GameType.SURVIVAL);
			player.teleportTo(server.overworld(), back.x, back.y, back.z, Set.of(), 180.0F, 0.0F, true);
		});
	}

	private static boolean eventually(final ClientGameTestContext context, final BooleanSupplier test, final int ticks) {
		for (int i = 0; i < ticks; i++) {
			if (test.getAsBoolean()) {
				return true;
			}
			context.waitTick();
		}
		return test.getAsBoolean();
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError("failed: " + what);
		}
		System.out.println("[mistinn rift child] ok: " + what);
	}
}
