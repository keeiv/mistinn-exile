package life.shizune.mistinn.test;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import life.shizune.mistinn.domain.Domain;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.salt.SaltService;
import life.shizune.mistinn.terra.CrystalDrake;
import life.shizune.mistinn.terra.CrystalLizard;
import life.shizune.mistinn.terra.Settlements;
import life.shizune.mistinn.terra.Siege;
import life.shizune.mistinn.terra.TerraService;
import life.shizune.mistinn.world.WaveBar;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;

/**
 * A siege of a homestead: the lattice stirs, then three waves come up round the hub (lizards, and
 * drakes with them after the first), each when the last is down; holding all three gives every
 * hunter near salt and a crystal core. A second siege, left standing at dawn, crumbles away.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnSiegeTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("gamemode survival @a");
			world.getServer().runCommand("difficulty normal");
			world.getServer().runCommand("gamerule spawn_mobs false");
			world.getServer().runCommand("time set day");
			context.waitTicks(20);
			Settlements.Settlement[] home = new Settlements.Settlement[1];
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				ServerPlayer player = player(server);
				player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 100000, 4, false, false));
				player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100000, 3, false, false));
				// a highland whose heart is far enough off that its elder sleeps
				BlockPos centre = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, player.blockPosition().offset(180, 0, 0));
				Domain domain = TerraService.settleAt(level, centre, 240);
				Settlements.Settlement built = Settlements.buildNow(level, domain);
				check(built != null, "a settlement is built");
				check(Settlements.light(level, built.hub(), player), "and its hub woken");
				home[0] = Settlements.of(server, domain.id());
				BlockPos hub = home[0].hub();
				player.teleportTo(level, hub.getX() + 3.5, hub.getY() + 1.0, hub.getZ() + 0.5, Set.of(), 0.0F, 0.0F, true);
			});
			context.waitTicks(40);
			world.getServer().runCommand("time set 14000");
			context.waitTicks(30);
			check(world.getServer().computeOnServer(server -> !Siege.watch(server, home[0].domain()).on()), "no siege comes of itself in a test world");

			// the lattice stirs, and three waves come and are held
			int[] salt = new int[1];
			world.getServer().runOnServer(server -> {
				salt[0] = SaltService.get(player(server));
				Siege.begin(server.overworld(), home[0], 20);
				check(Siege.watch(server, home[0].domain()).on(), "the lattice under the homestead stirs");
			});
			for (int wave = 1; wave <= Siege.WAVES; wave++) {
				int expected = wave;
				boolean came = false;
				for (int i = 0; i < 30 && !came; i++) {
					context.waitTicks(10);
					came = world.getServer().computeOnServer(server -> Siege.watch(server, home[0].domain()).wave() == expected);
				}
				check(came, "wave " + wave + " comes");
				world.getServer().runOnServer(server -> {
					ServerLevel level = server.overworld();
					Siege.Watch watch = Siege.watch(server, home[0].domain());
					int lizards = 0;
					int drakes = 0;
					for (UUID id : watch.foes()) {
						Entity foe = level.getEntity(id);
						if (foe instanceof CrystalLizard) {
							lizards++;
						} else if (foe instanceof CrystalDrake) {
							drakes++;
						}
						check(foe == null || foe.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(home[0].hub())) < 60.0 * 60.0, "it comes up round the hub");
					}
					check(lizards >= Siege.lizards(expected, 1) - 1, "wave " + expected + " brings lizards: " + lizards);
					check(drakes == Siege.drakes(expected), "and drakes after the first: " + drakes);
					check(watch.foes().stream().map(level::getEntity).allMatch(e -> !(e instanceof LivingEntity mob) || mob instanceof net.minecraft.world.entity.Mob m && m.getTarget() != null),
						"each goes for the hunter");
				});
				if (wave == 1) {
					theLastShine(context, world, home[0]);
				}
				world.getServer().runOnServer(server -> {
					ServerLevel level = server.overworld();
					Siege.Watch watch = Siege.watch(server, home[0].domain());
					// the hunters bring them all down
					for (UUID id : watch.foes()) {
						if (level.getEntity(id) instanceof LivingEntity foe) {
							foe.hurtServer(level, level.damageSources().playerAttack(player(server)), 10000.0F);
						}
					}
				});
			}
			boolean held = false;
			for (int i = 0; i < 10 && !held; i++) {
				context.waitTicks(10);
				held = world.getServer().computeOnServer(server -> !Siege.watch(server, home[0].domain()).on());
			}
			check(held, "all three held, the siege is over");
			check(WaveBar.text(Siege.fight(home[0].domain())).isEmpty(), "and its bar comes down with it");
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				check(SaltService.get(player) >= salt[0] + Siege.SALT, "the hunter has salt of the tillers' thanks: " + salt[0] + " -> " + SaltService.get(player));
				List<ItemEntity> cores = server.overworld().getEntitiesOfClass(ItemEntity.class, new AABB(player.blockPosition()).inflate(4.0),
					e -> e.getItem().is(MistinnItems.CRYSTAL_CORE));
				boolean carried = player.getInventory().countItem(MistinnItems.CRYSTAL_CORE) > 0;
				check(!cores.isEmpty() || carried, "and a crystal core");
				check(life.shizune.mistinn.achievement.AchievementService.has(player, life.shizune.mistinn.achievement.Achievement.SIEGE_HELD),
					"and holding the fields is remembered");
			});

			// left with nobody to hold it, it waits: its creatures down out of sight do not bring the next wave
			world.getServer().runOnServer(server -> Siege.begin(server.overworld(), home[0], 1));
			for (int i = 0; i < 10 && world.getServer().computeOnServer(server -> Siege.watch(server, home[0].domain()).wave() != 1); i++) {
				context.waitTicks(10);
			}
			BlockPos[] back = new BlockPos[1];
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				ServerPlayer player = player(server);
				back[0] = player.blockPosition();
				for (UUID id : Siege.watch(server, home[0].domain()).foes()) {
					if (level.getEntity(id) instanceof LivingEntity foe) {
						foe.hurtServer(level, level.damageSources().playerAttack(player), 10000.0F);
					}
				}
				BlockPos far = back[0].offset(0, 0, 200);
				player.teleportTo(level, far.getX() + 0.5, level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, far.getX(), far.getZ()) + 1.0,
					far.getZ() + 0.5, Set.of(), 0.0F, 0.0F, true);
			});
			context.waitTicks(60);
			check(world.getServer().computeOnServer(server -> Siege.watch(server, home[0].domain()).wave() == 1), "with nobody near, the next wave does not come");
			world.getServer().runOnServer(server -> player(server).teleportTo(server.overworld(), back[0].getX() + 0.5, back[0].getY(), back[0].getZ() + 0.5,
				Set.of(), 0.0F, 0.0F, true));
			boolean resumed = false;
			for (int i = 0; i < 30 && !resumed; i++) {
				context.waitTicks(10);
				resumed = world.getServer().computeOnServer(server -> Siege.watch(server, home[0].domain()).wave() == 2);
			}
			check(resumed, "back again, the next wave comes");
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				// one of a siege that is over, coming back into the world, crumbles
				CrystalLizard stray = life.shizune.mistinn.registry.MistinnEntities.CRYSTAL_LIZARD.create(level, net.minecraft.world.entity.EntitySpawnReason.LOAD);
				stray.addTag(Siege.MARK);
				stray.snapTo(home[0].hub().getX() + 5.5, home[0].hub().getY() + 1.0, home[0].hub().getZ() + 0.5, 0.0F, 0.0F);
				level.addFreshEntity(stray);
				check(stray.isRemoved(), "a stray of a siege that is over crumbles as it comes back");
				for (UUID id : Siege.watch(server, home[0].domain()).foes()) {
					if (level.getEntity(id) instanceof LivingEntity foe) {
						foe.discard();
					}
				}
			});
			world.getServer().runCommand("time set 6000");
			world.getServer().runCommand("weather thunder");
			context.waitTicks(30);
			world.getServer().runOnServer(server -> check(!Siege.night(server.overworld()), "a daytime storm is not night"));
			world.getServer().runCommand("weather clear");
			world.getServer().runCommand("time set 14000");
			context.waitTicks(30);

			// another, left standing at dawn: it crumbles away
			List<UUID> left = new java.util.ArrayList<>();
			world.getServer().runOnServer(server -> Siege.begin(server.overworld(), home[0], 1));
			boolean came = false;
			for (int i = 0; i < 10 && !came; i++) {
				context.waitTicks(10);
				came = world.getServer().computeOnServer(server -> Siege.watch(server, home[0].domain()).wave() == 1);
			}
			check(came, "a second siege comes");
			world.getServer().runOnServer(server -> left.addAll(Siege.watch(server, home[0].domain()).foes()));
			world.getServer().runCommand("time set 1000");
			context.waitTicks(30);
			world.getServer().runOnServer(server -> {
				check(!Siege.watch(server, home[0].domain()).on(), "at dawn the siege is over");
				for (UUID id : left) {
					Entity foe = server.overworld().getEntity(id);
					check(foe == null || !foe.isAlive(), "and what was left of it has crumbled");
				}
			});
		}
	}

	/** The bar tells the wave and how many are left; the last two shine once the wave has gone on a while. */
	private static void theLastShine(final ClientGameTestContext context, final TestSingleplayerContext world, final Settlements.Settlement home) {
		context.waitTicks(25);
		context.takeScreenshot("mistinn-siege-bar");
		world.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			List<UUID> foes = Siege.watch(server, home.domain()).foes();
			String text = WaveBar.text(Siege.fight(home.domain()));
			check(text.contains(String.valueOf(foes.size())) && text.contains("1"), "a bar tells the wave and how many are left: " + text);
			check(foes.stream().map(level::getEntity).noneMatch(foe -> foe instanceof LivingEntity mob && mob.hasEffect(MobEffects.GLOWING)), "a fresh wave keeps to the dark");
			// the homestead's own guard would bring the last two down first
			foes.subList(0, WaveBar.LAST).forEach(id -> ((LivingEntity) level.getEntity(id)).addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 1200, 4)));
			for (UUID id : foes.subList(WaveBar.LAST, foes.size())) {
				if (level.getEntity(id) instanceof LivingEntity foe) {
					foe.hurtServer(level, level.damageSources().playerAttack(player(server)), 10000.0F);
				}
			}
		});
		context.waitTicks(WaveBar.SOUGHT + 10);
		world.getServer().runOnServer(server -> {
			List<UUID> foes = Siege.watch(server, home.domain()).foes();
			check(!foes.isEmpty() && foes.stream().map(server.overworld()::getEntity).allMatch(foe -> foe instanceof LivingEntity mob && mob.hasEffect(MobEffects.GLOWING)),
				"the last of a wave shine: " + foes.size());
			foes.forEach(id -> ((LivingEntity) server.overworld().getEntity(id)).removeEffect(MobEffects.RESISTANCE));
		});
		context.takeScreenshot("mistinn-siege-last");
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError("failed: " + what);
		}
	}
}
