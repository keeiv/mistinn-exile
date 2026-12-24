package life.shizune.mistinn.awakening;

import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import life.shizune.mistinn.fix.Fleeting;
import life.shizune.mistinn.hunt.BeastTrips;
import life.shizune.mistinn.hunt.GreatBeast;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec3;

/** The last step's traits: what a hunt well fought comes to. */
public final class TraitCrowns {
	/** 逆鱗: parries in a row, unhurt between them, that charge the next heavy blow in full, how long apart they may be, and how long it is kept. */
	public static final int PARRIES = 2;
	public static final int APART = 400;
	public static final int KEPT = 100;
	/** 追獵: how long a broken part keeps the hunter on its heels, in ticks, and how far a sidestep goes. */
	public static final int CHASE = 200;
	public static final double SIDESTEP = 2.0;
	/** 斷山: how often one beast can be brought down by it. */
	public static final int FALLS = 2;

	private record Row(int count, long last) {
	}

	private static final Map<UUID, Row> ROWS = Fleeting.byHunter();
	private static final Map<GreatBeast, Integer> FALLEN = new WeakHashMap<>();

	private TraitCrowns() {
	}

	/** 逆鱗: another blow turned aside at the last moment. */
	static void parried(final ServerPlayer hunter) {
		if (!Awakening.works(hunter, Trait.REVERSED_SCALE)) {
			return;
		}
		long now = hunter.level().getGameTime();
		Row before = ROWS.get(hunter.getUUID());
		int count = before == null || now - before.last() > APART ? 1 : before.count() + 1;
		if (count < PARRIES) {
			ROWS.put(hunter.getUUID(), new Row(count, now));
			return;
		}
		ROWS.put(hunter.getUUID(), new Row(0, now));
		HeadStart.give(hunter, Trait.REVERSED_SCALE, 1.0F, KEPT);
		hunter.level().sendParticles(ParticleTypes.ELECTRIC_SPARK, hunter.getX(), hunter.getY() + 1.0, hunter.getZ(), 24, 0.4, 0.6, 0.4, 0.2);
		hunter.level().playSound(null, hunter.blockPosition(), SoundEvents.TRIDENT_RETURN, SoundSource.PLAYERS, 1.0F, 0.7F);
	}

	/** 逆鱗: a great beast has hurt the hunter; what comes through a parry of this very tick does not break the row. */
	static void hurt(final ServerPlayer hunter) {
		ROWS.computeIfPresent(hunter.getUUID(), (id, row) -> row.last() == hunter.level().getGameTime() ? row : null);
	}

	/** A part broke under the hunter's own blow, full and heavy or not: 追獵 begins, and 斷山 brings the beast down. */
	static void broke(final ServerPlayer hunter, final GreatBeast beast, final boolean full) {
		TraitMoments.open(hunter, Trait.RELENTLESS, CHASE);
		int falls = FALLEN.getOrDefault(beast, 0);
		if (full && falls < FALLS && Awakening.works(hunter, Trait.MOUNTAIN_BREAKER) && beast.level() instanceof ServerLevel level) {
			FALLEN.put(beast, falls + 1);
			BeastTrips.trip(beast, level);
			level.sendParticles(ParticleTypes.EXPLOSION, beast.getX(), beast.getY() + 0.3, beast.getZ(), 4, beast.getBbWidth() / 3.0, 0.1, beast.getBbWidth() / 3.0, 0.0);
		}
	}

	/** 追獵: a light blow has landed; a hunter holding to one side is carried that way. */
	static void light(final ServerPlayer hunter) {
		Input held = hunter.getLastClientInput();
		if (held.left() == held.right() || !TraitMoments.isOpen(hunter, Trait.RELENTLESS)) {
			return;
		}
		float yaw = hunter.getYRot() * Mth.DEG_TO_RAD;
		Vec3 left = new Vec3(Mth.cos(yaw), 0.0, Mth.sin(yaw));
		TraitSteps.push(hunter, left.scale(held.left() ? SIDESTEP : -SIDESTEP));
	}
}
