package life.shizune.mistinn.test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import life.shizune.mistinn.salt.SaltService;
import life.shizune.mistinn.shore.SaltCorpse;
import life.shizune.mistinn.tide.CorpseRoad;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/**
 * 屍骸之路: a column of salt corpses crosses the road ahead by night. Left alone it marches to its end and is gone. A
 * hunter who only kept away has nothing for it; one who came near enough to watch it by, unnoticed, has a little salt.
 * Left behind, it is gone and pays nothing. A hunter who creeps up on it crouched is not noticed where one walking is;
 * noticed, the column turns to fight, and the road cleared pays more.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnCorpseRoadTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("gamerule spawn_mobs false");
			world.getServer().runCommand("gamerule advance_time false");
			world.getServer().runCommand("difficulty normal");
			world.getServer().runCommand("time set 18000");
			context.waitTicks(40);
			Vec3 home = world.getServer().computeOnServer(server -> {
				ServerPlayer player = player(server);
				player.setGameMode(GameType.SURVIVAL);
				player.getAbilities().flying = false;
				player.onUpdateAbilities();
				SaltService.set(player, 0);
				return player.position();
			});
			context.waitTicks(20);

			// let pass
			check(summon(context, world, home), "by night, a column forms on the road ahead");
			int marching = world.getServer().computeOnServer(server -> CorpseRoad.members().size());
			check(marching == 7, "for one hunter: six that walk and one that guards them: " + marching);
			double nearest = world.getServer().computeOnServer(server -> nearest(server));
			check(nearest > CorpseRoad.ALERT_UPRIGHT, "it forms well off: " + nearest);
			context.waitTicks(40);
			check(world.getServer().computeOnServer(server -> CorpseRoad.active() && !CorpseRoad.alerted()), "a hunter who keeps back is not noticed");
			world.getServer().runOnServer(server -> CorpseRoad.hasten());
			context.waitTicks(20);
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				check(!CorpseRoad.active(), "its march over, it is gone into the mist");
				check(left(server) == 0, "every one of it");
				check(SaltService.get(player) == 0 && !player.hasEffect(MobEffects.SPEED), "a hunter who never came near it has nothing for it: " + SaltService.get(player));
			});

			// watched by, from near
			check(summon(context, world, home), "another column");
			world.getServer().runOnServer(server -> {
				// off to one side of it, nearer than a witness has to be and further than it notices a hunter on their feet
				SaltCorpse near = living(server).getFirst();
				double off = (CorpseRoad.ALERT_UPRIGHT + CorpseRoad.WITNESS_RANGE) / 2.0;
				player(server).teleportTo(server.overworld(), near.getX(), near.getY(), near.getZ() - off, Set.of(), 0.0F, 0.0F, true);
			});
			context.waitTicks(20);
			check(world.getServer().computeOnServer(server -> CorpseRoad.active() && !CorpseRoad.alerted()), "a hunter standing off to watch is not noticed");
			world.getServer().runOnServer(server -> CorpseRoad.hasten());
			context.waitTicks(20);
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				check(!CorpseRoad.active(), "it goes by");
				check(SaltService.get(player) == CorpseRoad.PASS_SALT, "the hunter who watched it by has a little salt for it: " + SaltService.get(player));
				check(player.hasEffect(MobEffects.SPEED), "and a lighter step");
				SaltService.set(player, 0);
				player.removeAllEffects();
			});

			// left behind
			check(summon(context, world, home), "another night, another column");
			world.getServer().runOnServer(server -> player(server).teleportTo(server.overworld(), home.x, home.y, home.z - 160.0, Set.of(), 0.0F, 0.0F, true));
			context.waitTicks(30);
			world.getServer().runOnServer(server -> {
				check(!CorpseRoad.active(), "with no hunter anywhere near, it does not wait");
				check(SaltService.get(player(server)) == 0, "and pays nothing to one who was not there");
			});

			// crept up on, then walked up to
			check(summon(context, world, home), "a third");
			Vec3 first = world.getServer().computeOnServer(MistinnCorpseRoadTest::middle);
			context.waitTicks(40);
			Vec3 way = world.getServer().computeOnServer(MistinnCorpseRoadTest::middle).subtract(first);
			check(way.horizontalDistance() > 0.5, "it marches: " + way.horizontalDistance());
			Vec3 along = new Vec3(way.x, 0.0, way.z).normalize();
			context.runOnClient(mc -> mc.options.keyShift.setDown(true));
			context.waitTicks(5);
			world.getServer().runOnServer(server -> {
				// behind the last of them, so it walks away from the hunter and not onto them
				Vec3 tail = null;
				for (SaltCorpse corpse : living(server)) {
					if (tail == null || corpse.position().dot(along) < tail.dot(along)) {
						tail = corpse.position();
					}
				}
				Vec3 at = tail.subtract(along.scale(CorpseRoad.ALERT_CROUCH + 1.5));
				player(server).teleportTo(server.overworld(), at.x, tail.y, at.z, Set.of(), 0.0F, 0.0F, true);
			});
			context.waitTicks(15);
			check(world.getServer().computeOnServer(server -> CorpseRoad.active() && !CorpseRoad.alerted()), "a hunter crouched, a few steps behind it, is not noticed");
			context.runOnClient(mc -> mc.options.keyShift.setDown(false));
			boolean alerted = false;
			for (int i = 0; i < 30 && !alerted; i++) {
				context.waitTick();
				alerted = world.getServer().computeOnServer(server -> CorpseRoad.alerted());
			}
			check(alerted, "standing up there, they are");
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				ServerPlayer player = player(server);
				List<SaltCorpse> column = living(server);
				check(column.size() == 7, "all seven turn: " + column.size());
				for (SaltCorpse corpse : column) {
					check(corpse.getAttributeValue(Attributes.FOLLOW_RANGE) >= 16.0, "and see as far as a salt corpse sees again: " + corpse.getAttributeValue(Attributes.FOLLOW_RANGE));
				}
				SaltService.set(player, 0);
				for (SaltCorpse corpse : column) {
					corpse.hurtServer(level, level.damageSources().playerAttack(player), 10000.0F);
				}
				check(CorpseRoad.active() && living(server).size() == 7, "a salt corpse gets up once: struck down, the column is not yet cleared");
				check(SaltService.get(player) == 0, "and nothing is paid for a road that is not");
			});
			context.waitTicks(15);
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				ServerPlayer player = player(server);
				for (SaltCorpse corpse : living(server)) {
					corpse.hurtServer(level, level.damageSources().playerAttack(player), 10000.0F);
				}
				check(!CorpseRoad.active(), "finished where they lie, the road is clear");
				check(SaltService.get(player) >= CorpseRoad.CLEAR_SALT_BASE, "and pays what a road cleared pays: " + SaltService.get(player));
				player.setGameMode(GameType.CREATIVE);
			});
		}
	}

	private static boolean summon(final ClientGameTestContext context, final TestSingleplayerContext world, final Vec3 home) {
		world.getServer().runOnServer(server -> {
			ServerPlayer player = player(server);
			life.shizune.mistinn.body.BodyService.restoreAll(player);
			player.teleportTo(server.overworld(), home.x, home.y, home.z, Set.of(), 0.0F, 0.0F, true);
		});
		// the road ahead has to be there before anything can be stood on it
		context.waitTicks(40);
		world.getConnection().waitForChunksRender();
		return world.getServer().computeOnServer(server -> CorpseRoad.summon(server.overworld(), player(server)));
	}

	private static List<SaltCorpse> living(final MinecraftServer server) {
		List<SaltCorpse> out = new ArrayList<>();
		for (UUID id : CorpseRoad.members()) {
			if (server.overworld().getEntity(id) instanceof SaltCorpse corpse && corpse.isAlive()) {
				out.add(corpse);
			}
		}
		return out;
	}

	/** Salt corpses of a procession still in the world, whether or not one is under way. */
	private static int left(final MinecraftServer server) {
		ServerPlayer player = player(server);
		return server.overworld().getEntitiesOfClass(SaltCorpse.class, player.getBoundingBox().inflate(128.0),
			corpse -> corpse.entityTags().contains(CorpseRoad.WALKER_TAG) || corpse.entityTags().contains(CorpseRoad.ESCORT_TAG)).size();
	}

	private static double nearest(final MinecraftServer server) {
		double least = Double.MAX_VALUE;
		for (SaltCorpse corpse : living(server)) {
			least = Math.min(least, corpse.distanceTo(player(server)));
		}
		return least;
	}

	private static Vec3 middle(final MinecraftServer server) {
		Vec3 sum = Vec3.ZERO;
		List<SaltCorpse> column = living(server);
		for (SaltCorpse corpse : column) {
			sum = sum.add(corpse.position());
		}
		return sum.scale(1.0 / Math.max(1, column.size()));
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError("failed: " + what);
		}
		System.out.println("[mistinn corpse road] ok: " + what);
	}
}
