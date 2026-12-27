package life.shizune.mistinn.enemy;

import io.netty.buffer.ByteBuf;
import java.util.Collections;
import java.util.Iterator;
import java.util.Set;
import java.util.WeakHashMap;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.net.Synced;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.phys.Vec3;

/**
 * 踉蹌: a fully charged heavy blow rocks an ordinary creature back on its heels. For a moment it
 * does nothing at all: the blow it was winding up is lost, a bow half drawn goes slack, a creeper's
 * fuse burns back, and it stands where it was knocked; the hunter has earned that moment with a
 * long, costly charge. Keepers keep their feet (they have their own
 * balance to break), and so do the great bosses.
 */
public final class StaggerService {
	/** How long a creature is rocked back: 0.8 seconds. */
	public static final int TICKS = 16;

	/** What a staggered creature looks like. */
	public enum Way {
		/** Rocked back on its heels. */
		ROCKED,
		/** Lying on its back, legs in the air. */
		ON_ITS_BACK,
		/** Tugging at an axe that is fast in a tree. */
		AXE_STUCK,
		/** On its feet, but its head is going round. */
		DAZED,
		/** Fallen to the ground, with no wind left to carry it. */
		WINDLESS;

		static final StreamCodec<ByteBuf, Way> STREAM_CODEC = ByteBufCodecs.VAR_INT.map(id -> values()[Math.floorMod(id, values().length)], Way::ordinal);
	}

	/**
	 * A stagger: when it began, how long it lasts, which way the blow rocked the creature, from
	 * -1 (toward its left) to 1 (toward its right), and what it looks like.
	 */
	public record Stagger(long start, int length, float side, Way way) {
		public static final StreamCodec<ByteBuf, Stagger> STREAM_CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_LONG, Stagger::start,
			ByteBufCodecs.VAR_INT, Stagger::length,
			ByteBufCodecs.FLOAT, Stagger::side,
			Way.STREAM_CODEC, Stagger::way,
			Stagger::new
		);
	}

	public static final AttachmentType<Stagger> STAGGER = Synced.of(AttachmentRegistry.<Stagger>create(Mistinn.id("stagger"), builder -> builder
		.syncWith(Stagger.STREAM_CODEC, AttachmentSyncPredicate.all())), Stagger.STREAM_CODEC, Synced.Reach.ALL);

	private static final Set<Mob> ACTIVE = Collections.newSetFromMap(new WeakHashMap<>());

	private StaggerService() {
	}

	public static void init() {
		ServerTickEvents.END_LEVEL_TICK.register(StaggerService::tick);
	}

	/** Whether a heavy blow can rock this creature: one with a rig, that is no keeper or great boss. */
	public static boolean staggers(final Mob mob) {
		return EnemyRig.of(mob.getType()) != null && !(mob instanceof life.shizune.mistinn.keeper.Keeper)
			&& !(mob instanceof EnderDragon) && !(mob instanceof WitherBoss);
	}

	/**
	 * Rocks the creature back for {@code ticks}, away from a blow travelling along {@code blow}
	 * (flat): leaning toward whichever of its sides the blow pushes it. A creature already rocked
	 * is rocked afresh, never for less than it still had to come.
	 */
	public static void stagger(final Mob mob, final int ticks, final Vec3 blow) {
		stagger(mob, ticks, blow, Way.ROCKED);
	}

	/** As {@link #stagger(Mob, int, Vec3)}, but in a way of its own; one already down in such a way only stays down for longer. */
	public static void stagger(final Mob mob, final int ticks, final Vec3 blow, final Way way) {
		if (!staggers(mob) || !(mob.level() instanceof ServerLevel level)) {
			return;
		}
		float yaw = mob.getYRot() * Mth.DEG_TO_RAD;
		// the creature's right, as it faces: yaw 0 faces south, and its right is to the west
		double side = Mth.clamp(blow.x * -Mth.cos(yaw) + blow.z * -Mth.sin(yaw), -1.0, 1.0);
		WindupService.interrupt(mob);
		life.shizune.mistinn.elite.SaltCrust.crack(mob);
		Stagger now = staggered(mob) ? mob.getAttached(STAGGER) : null;
		int length = Math.max(ticks, remaining(mob));
		mob.setAttached(STAGGER, now != null && now.way() != Way.ROCKED
			? new Stagger(now.start(), (int) (level.getGameTime() - now.start()) + length, now.side(), now.way())
			: new Stagger(level.getGameTime(), length, (float) side, way));
		mob.getNavigation().stop();
		mob.stopUsingItem();
		if (mob instanceof Creeper creeper) {
			creeper.setSwellDir(-1);
		}
		ACTIVE.add(mob);
	}

	/** Whether the creature is rocked back right now. */
	public static boolean staggered(final Mob mob) {
		return remaining(mob) > 0;
	}

	/** Ticks of the stagger still to come, or 0. */
	public static int remaining(final Mob mob) {
		Stagger stagger = mob.getAttached(STAGGER);
		if (stagger == null) {
			return 0;
		}
		return (int) Math.max(0L, stagger.start() + stagger.length() - mob.level().getGameTime());
	}

	/** Leaves it no more than {@code ticks} of the stagger it is in. */
	static void shorten(final Mob mob, final int ticks) {
		Stagger now = mob.getAttached(STAGGER);
		if (now != null && remaining(mob) > ticks) {
			mob.setAttached(STAGGER, new Stagger(now.start(), (int) (mob.level().getGameTime() - now.start()) + ticks, now.side(), now.way()));
		}
	}

	/** Runs in place of the creature's own AI each tick: a rocked creature goes nowhere and does nothing. */
	public static void holdStance(final Mob mob) {
		if (!staggered(mob)) {
			return;
		}
		mob.getNavigation().stop();
		mob.setXxa(0.0F);
		mob.setZza(0.0F);
		mob.setSpeed(0.0F);
		mob.setJumping(false);
	}

	private static void tick(final ServerLevel level) {
		for (Iterator<Mob> it = ACTIVE.iterator(); it.hasNext();) {
			Mob mob = it.next();
			if (mob.level() != level) {
				continue;
			}
			if (mob.isRemoved() || !staggered(mob)) {
				mob.removeAttached(STAGGER);
				it.remove();
			}
		}
	}
}
