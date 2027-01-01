package life.shizune.mistinn.hunt;

import life.shizune.mistinn.duel.DuelService;
import life.shizune.mistinn.trap.HaunchBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Meat left out for a great beast ({@link HaunchBlockEntity}). One with nobody to fight comes to it, and one out of breath
 * breaks off its fight for it. It stands over it with its head down, does nothing else, and has its breath back when it is
 * done; struck, it leaves the rest. What was stuck into the meat is in the beast by the time it is half through. An elder,
 * one that is riven, and one the mist has eaten are not to be had this way.
 */
public final class BeastMeal {
	/** How far off it smells one, in blocks. */
	public static final double SMELLS = 28.0;
	/** How long it is at one, in ticks, and how many bites it takes to be done. */
	public static final int EATS = 160;
	public static final int BITES = 3;
	/** How long it tries to get to one, how long it wants no more once it has had one, and once it was driven off it. */
	private static final int TRIES = 400;
	private static final int FED = 2400;
	private static final int PUT_OFF = 200;
	/** How near a hunter must come for one that is not tired to look up from it, in blocks. */
	private static final double WARY = 6.0;
	private static final int CHEWS = 14;

	private final GreatBeast beast;
	private final BeastWay path = new BeastWay();
	private @Nullable BlockPos at;
	private int way;
	private int eaten;
	private int full;

	BeastMeal(final GreatBeast beast) {
		this.beast = beast;
	}

	/** Whether it is one that can be had with meat. */
	public boolean eats() {
		return (this.beast instanceof HuntBeast || this.beast instanceof Cinderback || this.beast instanceof Grindmaw) && !BeastTraps.crushes(this.beast)
			&& this.beast.mark() != BeastMark.MISTBITTEN && !DuelService.practice(this.beast.level());
	}

	/** The smell of one lying here has reached it. */
	public void smells(final BlockPos meat) {
		if (this.at == null && this.full == 0 && this.eats() && !this.beast.sleeping() && !this.beast.limping()
			&& (this.beast.getTarget() == null || this.beast.ailments().wind().tired())) {
			this.at = meat;
			this.way = 0;
			this.eaten = 0;
		}
	}

	/** Whether it is at one now. */
	public boolean eating() {
		return this.at != null && this.eaten > 0;
	}

	/** Each tick nothing holds it; whether it is about its meal, and does nothing else. */
	boolean tick(final ServerLevel level, final @Nullable LivingEntity target) {
		this.full = Math.max(0, this.full - 1);
		if (this.at == null || this.beast.move() != 0 || this.beast.ailments().wind().stopped() || this.beast.isNoGravity()) {
			return false;
		}
		boolean seen = target != null && !this.beast.ailments().wind().tired() && target.distanceTo(this.beast) - this.beast.getBbWidth() * 0.5 < WARY;
		if (!(level.getBlockEntity(this.at) instanceof HaunchBlockEntity meat) || seen || this.beast.limping() || this.eaten > 0 && this.beast.hurtTime > 0
			|| this.eaten == 0 && ++this.way > TRIES) {
			this.leave();
			return false;
		}
		Vec3 food = Vec3.atBottomCenterOf(this.at);
		Vec3 to = food.subtract(this.beast.position()).multiply(1.0, 0.0, 1.0);
		if (this.eaten == 0 && to.length() > this.beast.measured() * 0.45 + 0.6) {
			if (this.way % 10 == 1) {
				this.path.toward(this.beast, food, 1.0);
			}
			if (this.beast.getNavigation().isDone()) {
				// as near as a path takes one so wide: the rest of the way it shoulders straight on
				this.beast.getMoveControl().setWantedPosition(food.x, food.y, food.z, 1.0);
			}
			return true;
		}
		this.beast.getNavigation().stop();
		if (to.lengthSqr() > 0.25) {
			float yaw = Mth.approachDegrees(this.beast.getYRot(), (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90.0F, 6.0F);
			this.beast.setYRot(yaw);
			this.beast.yBodyRot = yaw;
			this.beast.yHeadRot = yaw;
		}
		this.bite(level, meat, food);
		return true;
	}

	private void bite(final ServerLevel level, final HaunchBlockEntity meat, final Vec3 food) {
		if (this.eaten++ == 0) {
			this.beast.ailments().wind().eats(true);
		}
		if (this.eaten % CHEWS == 0) {
			this.beast.playSound(SoundEvents.GENERIC_EAT.value(), 2.0F, 0.5F);
			level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, Items.BEEF), food.x, food.y + 0.4, food.z, 9, 0.3, 0.15, 0.3, 0.06);
		}
		if (this.eaten % (EATS / BITES) == 0 && this.eaten < EATS - CHEWS) {
			meat.bitten(level);
		}
		if (this.eaten == EATS / 2) {
			meat.takes(level, this.beast);
		}
		if (this.eaten >= EATS) {
			meat.gone(level);
			this.at = null;
			this.eaten = 0;
			this.full = FED;
			this.beast.ailments().wind().recover();
		}
	}

	/** It leaves it where it is, whatever is left of it, and wants none for a while. */
	void leave() {
		if (this.at == null) {
			return;
		}
		if (this.eaten > 0) {
			this.beast.ailments().wind().eats(false);
		}
		this.at = null;
		this.eaten = 0;
		this.full = PUT_OFF;
	}
}
