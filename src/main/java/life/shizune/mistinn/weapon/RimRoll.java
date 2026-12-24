package life.shizune.mistinn.weapon;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import life.shizune.mistinn.registry.MistinnSounds;
import life.shizune.mistinn.weapon.HeavyService.Shape;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import static life.shizune.mistinn.weapon.HeavyReach.attackable;
import static life.shizune.mistinn.weapon.HeavyReach.flat;
import static life.shizune.mistinn.weapon.HeavyReach.flatLook;

/** 鏽輪緣的滾行: what follows its full heavy blow, the hunter carried on behind the rim over whatever is in the way. */
public final class RimRoll {
	/** 鏽輪緣: how many ticks its full heavy blow rolls the hunter on, how fast, and how far either side of the path it runs over. */
	public static final int RIM_TICKS = 7;
	public static final double RIM_SPEED = 0.9;
	public static final double RIM_PATH = 1.3;
	/** The share of the blow each one run over takes, and how long a hunter who rolls into a wall is dazed. */
	public static final double RIM_SHARE = 0.6;
	public static final int RIM_DAZE = 40;
	private static final List<Roll> ROLLS = new ArrayList<>();

	private RimRoll() {
	}

	/** Sets a hunter rolling the way they face; what the blow itself struck is not run over again. */
	static void start(final ServerPlayer player, final ItemStack weapon, final double blow, final Shape shape, final Set<Integer> struck) {
		ROLLS.add(new Roll(player.getUUID(), weapon, flatLook(player), blow * RIM_SHARE, shape, struck, player.position()));
	}

	/**
	 * A hunter rolling on behind the rim: which way, how hard it runs over, what it already struck, how long yet, and
	 * where the roll has got to. The roll keeps its own place: the server hears where the hunter is a tick or two late.
	 */
	private static final class Roll {
		final UUID player;
		final ItemStack weapon;
		final Vec3 dir;
		final double damage;
		final Shape shape;
		final Set<Integer> struck;
		int left = RIM_TICKS;
		Vec3 at;

		Roll(final UUID player, final ItemStack weapon, final Vec3 dir, final double damage, final Shape shape, final Set<Integer> struck, final Vec3 at) {
			this.player = player;
			this.weapon = weapon;
			this.dir = dir;
			this.damage = damage;
			this.shape = shape;
			this.struck = struck;
			this.at = at;
		}
	}

	/**
	 * 鏽輪緣: each hunter still rolling is carried on along the way they faced; everything on the path is run over, once,
	 * and thrown aside. A wall ahead (one a step will not climb) stops the roll and dazes the hunter.
	 */
	static void tick(final MinecraftServer server) {
		for (Iterator<Roll> it = ROLLS.iterator(); it.hasNext();) {
			Roll roll = it.next();
			ServerPlayer player = server.getPlayerList().getPlayer(roll.player);
			if (player == null || player.isDeadOrDying()) {
				it.remove();
				continue;
			}
			if (roll.left-- <= 0) {
				// the roll is spent: it stops where it got to, not coasting on
				player.setDeltaMovement(0.0, player.getDeltaMovement().y, 0.0);
				player.syncVelocity = true;
				it.remove();
				continue;
			}
			if (life.shizune.mistinn.path.Floored.bound(player)) {
				it.remove();
				continue;
			}
			ServerLevel level = player.level();
			// up a stair or down a slope the ground it rolls on is the hunter's own
			roll.at = new Vec3(roll.at.x, player.getY(), roll.at.z);
			Vec3 step = roll.dir.scale(RIM_SPEED);
			AABB here = player.getBoundingBox().move(roll.at.subtract(player.position()));
			AABB ahead = here.move(step).deflate(0.05, 0.0, 0.05).move(0.0, 0.01, 0.0);
			if (!level.noCollision(player, ahead) && !level.noCollision(player, ahead.move(0.0, player.maxUpStep(), 0.0))) {
				crash(player, level);
				it.remove();
				continue;
			}
			player.setDeltaMovement(step.x, player.getDeltaMovement().y, step.z);
			player.syncVelocity = true;
			Vec3 from = flat(roll.at);
			Vec3 to = from.add(step);
			roll.at = roll.at.add(step);
			Vec3 side = new Vec3(-roll.dir.z, 0.0, roll.dir.x);
			for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, here.expandTowards(step).inflate(RIM_PATH + 0.5, 1.0, RIM_PATH + 0.5),
				e -> attackable(player, e) && !HeavyReach.bystander(player, e) && !roll.struck.contains(e.getId()))) {
				if (alongPath(from, to, flat(target.position())) - target.getBbWidth() / 2.0 > RIM_PATH) {
					continue;
				}
				roll.struck.add(target.getId());
				if (HeavyService.blow(player, roll.weapon, target, roll.damage, roll.shape, false, SpecialWeapon.RUST_RIM)) {
					// run over and thrown to the side it was on, as the wheel does
					double away = Math.signum(side.dot(flat(target.position()).subtract(from)));
					Footing.hurl(target, side.scale((away == 0.0 ? 1.0 : away) * 0.6).add(0.0, 0.3, 0.0));
				}
			}
		}
	}

	/** The distance from {@code at} to the segment {@code from}-{@code to}. */
	private static double alongPath(final Vec3 from, final Vec3 to, final Vec3 at) {
		Vec3 line = to.subtract(from);
		double t = line.lengthSqr() < 1.0E-6 ? 0.0 : Mth.clamp(at.subtract(from).dot(line) / line.lengthSqr(), 0.0, 1.0);
		return at.distanceTo(from.add(line.scale(t)));
	}

	/** The roll runs into a wall: the hunter stops dead, rattled, as the wheel is when it jams. */
	private static void crash(final ServerPlayer player, final ServerLevel level) {
		player.setDeltaMovement(0.0, player.getDeltaMovement().y, 0.0);
		player.syncVelocity = true;
		player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.SLOWNESS, RIM_DAZE, 1));
		level.playSound(null, player.getX(), player.getY(), player.getZ(), MistinnSounds.RUST_WHEEL_CRASH, SoundSource.PLAYERS, 0.7F, 1.4F);
		Vec3 at = player.position().add(flatLook(player).scale(0.6));
		level.sendParticles(ParticleTypes.CRIT, at.x, at.y + 1.0, at.z, 12, 0.3, 0.4, 0.3, 0.2);
	}

	static void forget(final UUID player) {
		ROLLS.removeIf(roll -> roll.player.equals(player));
	}

	static void forgetAll() {
		ROLLS.clear();
	}
}
