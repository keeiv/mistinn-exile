package life.shizune.mistinn.comrade;

import java.util.List;
import java.util.Map;
import life.shizune.mistinn.dragon.WhiteDragon;
import life.shizune.mistinn.registry.DragonEntities;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** How those who were asked along come into a fight and go out of it again. */
public final class ComradeParty {
	/** How much more the dragon can take for every one of them, none first. */
	private static final double[] TOUGHER = {1.0, 1.2, 1.33, 1.45};
	/** Where each of them walks in from, behind the hunter and to the hunter's right. */
	private static final double[][] FROM = {{8.5, 2.2}, {9.5, -2.6}, {11.5, 0.4}};
	/** How long they have to be gone once it is over. */
	private static final int GONE = 100;
	private final ComradeBand band;
	private int leaves = -1;

	private ComradeParty(final ComradeBand band) {
		this.band = band;
	}

	/** How much more it can take for so many who come along. */
	public static double tougher(final int many) {
		return TOUGHER[Math.clamp(many, 0, TOUGHER.length - 1)];
	}

	/** It is to be fought by so many: it can take as much more. */
	public static void hardens(final WhiteDragon dragon, final ServerPlayer hunter) {
		AttributeInstance health = dragon.getAttribute(Attributes.MAX_HEALTH);
		if (health != null) {
			health.setBaseValue(health.getBaseValue() * tougher(ComradePick.of(hunter).size()));
			dragon.setHealth(dragon.getMaxHealth());
		}
	}

	/** They walk in behind the hunter, or null if nobody was asked. {@code again} is whether they were all here only a moment ago, and have nothing to say to it. */
	public static @Nullable ComradeParty comes(final ServerPlayer hunter, final WhiteDragon dragon, final float taken, final boolean again) {
		Map<ComradeWho, List<ComradeArm>> asked = ComradePick.of(hunter);
		if (asked.isEmpty() || !(hunter.level() instanceof ServerLevel level)) {
			return null;
		}
		ComradeBand band = new ComradeBand(dragon, hunter, taken);
		Vec3 back = Vec3.directionFromRotation(0.0F, hunter.getYRot()).scale(-1.0);
		Vec3 right = new Vec3(back.z, 0.0, -back.x);
		int at = 0;
		for (Map.Entry<ComradeWho, List<ComradeArm>> each : asked.entrySet()) {
			Comrade one = DragonEntities.COMRADE.create(level, EntitySpawnReason.EVENT);
			if (one == null) {
				continue;
			}
			Vec3 from = hunter.position().add(back.scale(FROM[at][0])).add(right.scale(FROM[at][1]));
			one.snapTo(from.x, from.y, from.z, hunter.getYRot(), 0.0F);
			one.setYHeadRot(hunter.getYRot());
			one.setYBodyRot(hunter.getYRot());
			one.comes(each.getKey(), each.getValue(), band);
			level.addFreshEntity(one);
			at++;
		}
		if (!again) {
			band.voice().comes(level.getGameTime());
		}
		return new ComradeParty(band);
	}

	public ComradeBand band() {
		return this.band;
	}

	/** How it went is kept for the next time they meet; and if it was won they go. */
	public void ended(final ServerPlayer hunter, final boolean won) {
		ComradeSaid.hush(hunter);
		ComradeLog.ended(hunter, this.who(), won);
		if (won) {
			this.leaves(false);
		}
	}

	/** What they have to say when all of it is over. */
	public void after(final ServerPlayer hunter, final boolean won) {
		ComradeVoice.after(hunter, this.who(), won);
	}

	private List<ComradeWho> who() {
		return this.band.all().stream().map(Comrade::who).sorted().toList();
	}

	/** It is over: they put up what they hold and go back the way they came, or are gone at once. */
	public void leaves(final boolean atOnce) {
		this.band.songs().ends();
		if (atOnce) {
			this.band.all().forEach(Comrade::discard);
		} else {
			this.leaves = GONE;
			this.band.all().forEach(Comrade::leaves);
		}
	}

	/** One tick after it: whoever the hunter does not see any more is gone. */
	public void tick(final ServerPlayer hunter) {
		if (this.leaves < 0) {
			return;
		}
		this.leaves--;
		for (Comrade each : this.band.all()) {
			Vec3 toward = each.getEyePosition().subtract(hunter.getEyePosition());
			boolean seen = toward.normalize().dot(hunter.getLookAngle()) > 0.35;
			if (!each.isRemoved() && (this.leaves <= 0 || !seen && this.leaves < GONE - 10)) {
				each.discard();
			}
		}
	}
}
