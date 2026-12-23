package life.shizune.mistinn.naval;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import life.shizune.mistinn.registry.MistinnEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.phys.Vec3;
import static life.shizune.mistinn.naval.NavalService.ACTIVE;
import static life.shizune.mistinn.naval.NavalService.BATTLES;
import static life.shizune.mistinn.naval.NavalService.Battle;
import static life.shizune.mistinn.naval.NavalService.GUN_FAR;
import static life.shizune.mistinn.naval.NavalService.GUN_GAP;
import static life.shizune.mistinn.naval.NavalService.GUN_NEAR;
import static life.shizune.mistinn.naval.NavalService.LOST;
import static life.shizune.mistinn.naval.NavalService.MAX_NOTORIETY;
import static life.shizune.mistinn.naval.NavalService.PART;
import static life.shizune.mistinn.naval.NavalService.Pending;
import static life.shizune.mistinn.naval.NavalService.SET_ASIDE;
import static life.shizune.mistinn.naval.NavalService.Sea;
import static life.shizune.mistinn.naval.NavalService.Ship;
import static life.shizune.mistinn.naval.NavalService.TAKEN;
import static life.shizune.mistinn.naval.NavalService.VOLLEY;
import static life.shizune.mistinn.naval.NavalService.WAKE;
import static life.shizune.mistinn.naval.NavalService.save;
import static life.shizune.mistinn.naval.NavalService.sea;
import static life.shizune.mistinn.naval.NavalService.ship;

/** A pirate ship's fight: its crew on the boss bar, its guns' volleys, and how the fight ends. */
public final class NavalFight {
	private NavalFight() {
	}

	static void fight(final ServerLevel level, final Ship ship) {
		ShipFrame frame = ship.frame();
		Vec3 middle = frame.middle();
		if (!level.isLoaded(BlockPos.containing(middle))) {
			Battle left = BATTLES.get(ship.id());
			if (left != null) {
				left.bar.removeAllPlayers();
			}
			return;
		}
		Battle battle = BATTLES.computeIfAbsent(ship.id(), id -> new Battle(ship));
		battle.age++;
		List<ServerPlayer> near = new ArrayList<>();
		for (ServerPlayer player : level.players()) {
			if (player.isAlive() && !player.isSpectator() && player.position().distanceTo(middle) < (battle.asleep ? WAKE : PART)) {
				near.add(player);
			}
		}
		if (near.isEmpty()) {
			battle.bar.removeAllPlayers();
			if (++battle.quiet > SET_ASIDE && !battle.asleep) {
				battle.asleep = true;
			}
			return;
		}
		battle.quiet = 0;
		battle.asleep = false;
		Set<ServerPlayer> shown = new HashSet<>(battle.bar.getPlayers());
		for (ServerPlayer player : near) {
			if (!shown.remove(player)) {
				battle.bar.addPlayer(player);
			}
		}
		shown.forEach(battle.bar::removePlayer);

		crewOnBar(level, ship, frame, battle);
		Pirate captain = ship.captain().map(uuid -> level.getEntity(uuid) instanceof Pirate pirate ? pirate : null).orElse(null);
		if (captain != null && captain.isAlive()) {
			battle.missing = 0;
			battle.bar.setProgress(Mth.clamp(captain.getHealth() / captain.getMaxHealth(), 0.0F, 1.0F));
		} else if (!level.isPositionEntityTicking(frame.world(ShipPlan.CAPTAIN))) {
			// his end of the ship is out of the world just now, and he with it
			battle.missing = 0;
		} else if (++battle.missing > 200) {
			// the captain is gone with no one seeing him fall (a command, peaceful): the fight is over, with no prize
			end(level, ship, LOST);
			return;
		}
		guns(level, ship, frame, battle, near);
	}

	/** The bar names the ship and its captain, and counts the crew still standing: ◆ for each, ◇ for each lost. */
	private static void crewOnBar(final ServerLevel level, final Ship ship, final ShipFrame frame, final Battle battle) {
		if (battle.age % 10 != 1) {
			return;
		}
		int standing = level.getEntitiesOfClass(Pirate.class, frame.box().inflate(24.0), p -> p.isAlive() && p.ship() == ship.id() && !p.fleeing()).size();
		battle.most = Math.max(battle.most, standing);
		if (standing == battle.shown) {
			return;
		}
		battle.shown = standing;
		battle.bar.setName(barName(ship, standing, battle.most));
	}

	/**
	 * What a ship's bar reads: the ship and its captain, how hard the hunters' name among the
	 * pirates has made its crew (★ for each ship taken before it, ☆ up to the most), and the crew
	 * still standing (◆ for each, ◇ for each lost; nothing until any are counted).
	 */
	public static Component barName(final Ship ship, final int standing, final int most) {
		int notoriety = Mth.clamp(ship.notoriety(), 0, MAX_NOTORIETY);
		MutableComponent name = Component.empty().append(ship.shipName()).append(" · ").append(ship.captainName()).append("  ")
			.append(Component.translatable("hud.mistinn.naval.notoriety", "★".repeat(notoriety) + "☆".repeat(MAX_NOTORIETY - notoriety)));
		if (most > 0) {
			name.append("  ").append(Component.translatable("hud.mistinn.naval.crew", "◆".repeat(standing) + "◇".repeat(Math.max(0, most - standing))));
		}
		return name;
	}

	/** The broadsides: while a gunner lives, each side's guns fire in turn at a hunter off that side. */
	private static void guns(final ServerLevel level, final Ship ship, final ShipFrame frame, final Battle battle, final List<ServerPlayer> near) {
		for (Pending shot : List.copyOf(battle.volley)) {
			if (--shot.delay <= 0) {
				battle.volley.remove(shot);
				ServerPlayer target = level.getServer().getPlayerList().getPlayer(shot.target);
				if (target != null && target.isAlive() && target.level() == level) {
					fire(level, ship, frame, ShipPlan.guns().get(shot.gun), target);
				}
			}
		}
		for (int s = 0; s < 2; s++) {
			if (battle.side[s] > 0) {
				battle.side[s]--;
			}
		}
		boolean manned = !level.getEntitiesOfClass(Pirate.class, frame.box().inflate(4.0),
			p -> p.isAlive() && p.ship() == ship.id() && p.role() == PirateRole.GUNNER && !p.fleeing()).isEmpty();
		if (!manned) {
			return;
		}
		for (ServerPlayer player : near) {
			if (player.isCreative() || frame.aboard(player.position())) {
				continue;
			}
			double distance = player.position().distanceTo(frame.middle());
			if (distance < GUN_NEAR || distance > GUN_FAR) {
				continue;
			}
			int s = frame.local(player.position()).z >= 0.5 ? 0 : 1;
			if (battle.side[s] > 0) {
				continue;
			}
			battle.side[s] = Math.max(80, VOLLEY - 15 * ship.notoriety());
			// the three guns of that side, one after another
			int first = s == 0 ? 0 : 3;
			for (int g = 0; g < 3; g++) {
				battle.volley.add(new Pending(1 + g * GUN_GAP, first + g, player.getUUID()));
			}
		}
	}

	/** One gun fires at a hunter: a flash and a cloud from the gunport, and the shot on its arc to where they will be. */
	private static void fire(final ServerLevel level, final Ship ship, final ShipFrame frame, final ShipPlan.Gun gun, final ServerPlayer target) {
		Vec3 out = Vec3.atLowerCornerOf(frame.world(gun.out()).getUnitVec3i());
		Vec3 muzzle = frame.centre(gun.muzzle()).add(0.0, 0.5, 0.0).add(out.scale(0.9));
		Vec3 aim = target.position();
		double distance = aim.distanceTo(muzzle);
		int ticks = Mth.clamp((int) Math.round(distance / 1.5), 16, 40);
		// where they will be when it lands, give or take
		Entity moving = target.getVehicle() != null ? target.getVehicle() : target;
		RandomSource random = level.getRandom();
		double spread = 2.2 - 0.25 * ship.notoriety();
		Vec3 lead = aim.add(moving.getDeltaMovement().multiply(ticks, 0.0, ticks))
			.add(random.nextGaussian() * spread, 0.0, random.nextGaussian() * spread);
		CannonShot shot = MistinnEntities.CANNON_SHOT.create(level, EntitySpawnReason.TRIGGERED);
		if (shot == null) {
			return;
		}
		shot.setPos(muzzle);
		shot.aim(new Vec3(lead.x, Math.max(lead.y - 0.6, level.getSeaLevel() - 0.2), lead.z), ticks);
		level.addFreshEntity(shot);
		level.playSound(null, muzzle.x, muzzle.y, muzzle.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 8.0F, 0.5F + random.nextFloat() * 0.1F);
		NavalFx.send(level, NavalFx.CANNON, muzzle, muzzle.add(out));
	}

	/** The captain is dead: the ship is taken. */
	public static void captainFell(final ServerLevel level, final Pirate captain) {
		Ship ship = ship(level.getServer(), captain.ship());
		if (ship != null && ship.state() == ACTIVE) {
			end(level, ship, TAKEN);
		}
	}

	private static void end(final ServerLevel level, final Ship ship, final int state) {
		MinecraftServer server = level.getServer();
		Sea sea = sea(server);
		List<Ship> ships = new ArrayList<>();
		for (Ship other : sea.ships()) {
			ships.add(other.id() == ship.id() ? other.withState(state) : other);
		}
		save(server, new Sea(ships, sea.next(), sea.taken() + (state == TAKEN ? 1 : 0)));
		Battle battle = BATTLES.remove(ship.id());
		List<ServerPlayer> hunters = new ArrayList<>();
		for (ServerPlayer player : level.players()) {
			if (player.position().distanceTo(ship.frame().middle()) < PART) {
				hunters.add(player);
			}
		}
		if (battle != null) {
			battle.bar.removeAllPlayers();
		}
		// the crew give up the ship and go over the side, one after another
		int delay = 10;
		for (Pirate pirate : level.getEntitiesOfClass(Pirate.class, ship.frame().box().inflate(16.0), p -> p.ship() == ship.id() && p.isAlive())) {
			pirate.abandon(delay);
			delay += 6 + level.getRandom().nextInt(10);
		}
		if (state == TAKEN) {
			boolean third = sea(server).taken() >= 3;
			for (ServerPlayer hunter : hunters) {
				life.shizune.mistinn.achievement.AchievementService.grant(hunter, life.shizune.mistinn.achievement.AchievementService.PIRATE_SHIP);
				if (third) {
					life.shizune.mistinn.achievement.AchievementService.grant(hunter, life.shizune.mistinn.achievement.AchievementService.FLEET_BREAKER);
				}
				hunter.sendSystemMessage(Component.translatable("message.mistinn.naval.taken", ship.shipName()));
				level.playSound(null, hunter.getX(), hunter.getY(), hunter.getZ(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.8F, 1.0F);
			}
		}
	}
}
