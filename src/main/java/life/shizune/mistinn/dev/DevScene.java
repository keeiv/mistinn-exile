package life.shizune.mistinn.dev;

import java.util.Locale;
import life.shizune.mistinn.enemy.WindupService;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRules;

/** The stage itself: the hour, the weather, how fast time goes, what comes of itself, and clearing it all away again. */
final class DevScene {
	private static final int[] SPEEDS = {2, 5, 10, 20, 40, 100};

	private DevScene() {
	}

	static void fill() {
		DevCatalog.page(DevCatalog.WORLD, DevScene::world);
	}

	private static void rule(final DevCatalog.Page page, final MinecraftServer server, final String id, final GameRule<Boolean> rule) {
		page.turn(id, player -> server.overworld().getGameRules().get(rule), (player, count) -> {
			server.overworld().getGameRules().set(rule, !server.overworld().getGameRules().get(rule), server);
			return null;
		});
	}

	private static void world(final MinecraftServer server, final DevCatalog.Page page) {
		page.turn("inspector", player -> DevHand.of(player).inspect, (player, count) -> {
			DevHand.of(player).inspect ^= true;
			return null;
		});
		page.add("clear_creatures", (player, count) -> {
			int gone = 0;
			for (ServerLevel level : server.getAllLevels()) {
				for (Entity entity : level.getAllEntities()) {
					if (entity instanceof Mob mob && !DevWorld.exhibit(mob)) {
						mob.discard();
						gone++;
					}
				}
			}
			return DevCatalog.said("cleared", gone);
		});
		page.add("clear_drops", (player, count) -> {
			int gone = 0;
			for (Entity entity : player.level().getAllEntities()) {
				if (entity instanceof ItemEntity || entity instanceof ExperienceOrb || entity instanceof Projectile) {
					entity.discard();
					gone++;
				}
			}
			return DevCatalog.said("cleared", gone);
		});
		page.add("galleries", (player, count) -> {
			DevGalleries.lay(server.overworld());
			return DevCatalog.said("laying");
		});
		for (String[] hour : new String[][] {{"dawn", "0"}, {"noon", "6000"}, {"dusk", "12500"}, {"midnight", "18000"}}) {
			page.add("time_" + hour[0], (player, count) -> {
				DevWorld.time(server, Long.parseLong(hour[1]));
				return null;
			});
		}
		rule(page, server, "time_runs", GameRules.ADVANCE_TIME);
		for (String sky : new String[] {"clear", "rain", "thunder"}) {
			page.add("sky_" + sky, (player, count) -> {
				server.setWeatherParameters(sky.equals("clear") ? 1_000_000 : 0, sky.equals("clear") ? 0 : 1_000_000, !sky.equals("clear"), sky.equals("thunder"));
				return null;
			});
		}
		page.turn("comes", player -> server.overworld().isSpawningMonsters(), (player, count) -> {
			boolean comes = !server.overworld().isSpawningMonsters();
			GameRules rules = server.overworld().getGameRules();
			rules.set(GameRules.SPAWN_MOBS, comes, server);
			rules.set(GameRules.SPAWN_MONSTERS, comes, server);
			return DevCatalog.said(comes ? "comes" : "still");
		});
		rule(page, server, "griefing", GameRules.MOB_GRIEFING);
		rule(page, server, "keeps", GameRules.KEEP_INVENTORY);
		page.turn("frozen", player -> server.tickRateManager().isFrozen(), (player, count) -> {
			server.tickRateManager().setFrozen(!server.tickRateManager().isFrozen());
			return null;
		});
		page.add("step", (player, count) -> server.tickRateManager().stepGameIfPaused(count) ? null : DevCatalog.failed("not_frozen"));
		for (int speed : SPEEDS) {
			page.turn("speed_" + speed, net.minecraft.network.chat.Component.translatable("dev.mistinn.speed", speed),
				player -> Math.round(server.tickRateManager().tickrate()) == speed, (player, count) -> {
					server.tickRateManager().setTickRate(speed);
					return null;
				});
		}
		page.add("windup_any", (player, count) -> {
			WindupService.force(null);
			return null;
		});
		for (WindupService.Kind kind : WindupService.Kind.values()) {
			page.add("windup_" + kind.name().toLowerCase(Locale.ROOT), (player, count) -> {
				WindupService.force(kind);
				return null;
			});
		}
	}
}
