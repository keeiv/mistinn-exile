package life.shizune.mistinn.comrade;

import java.util.List;
import life.shizune.mistinn.dragon.DragonOmen;
import life.shizune.mistinn.dragon.DragonQuarter;
import life.shizune.mistinn.dragon.WhiteDragon;
import life.shizune.mistinn.edge.Edge;
import life.shizune.mistinn.registry.ComradeSounds;
import life.shizune.mistinn.registry.DragonEntities;
import life.shizune.mistinn.registry.MistinnParticles;
import life.shizune.mistinn.weapon.WeaponMaterial;
import life.shizune.mistinn.weapon.WeaponStyle;
import life.shizune.mistinn.weapon.Weapons;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** What comes of a blow of theirs, whatever it is struck with, and of one that meets their guard. */
final class ComradeActs {
	/** What a blow in the middle of the scale is written as in a move, and what it comes to in anybody's hands, whatever is in them. */
	private static final float WHOLE = 10.0F;
	private static final double BLOW = 1.0 + WeaponStyle.DRAW.damage(WeaponMaterial.LIBERATED);
	/** From how wide on a blow leaves an arc in the air. */
	private static final float WIDE = 100.0F;
	/** How long what was cut can still open. */
	private static final int KEEPS = 100;
	/** When three left in it go off, each after the last, from the start of the move. */
	private static final int BEATS = 50;
	private static final int BEAT = 7;
	private static final double HANDS = 1.35;

	/** Where they last cut it: which box, and where on it from the middle of that. */
	record Cut(int box, Vec3 off, long when) {
	}

	private ComradeActs() {
	}

	/** One blow of a move, on the tick it lands. */
	static void strikes(final ServerLevel level, final Comrade self, final ComradeMove move, final ComradeMove.Hit hit, final Vec3 way) {
		sounds(level, self, move, hit);
		if (hit.of() == ComradeMove.Of.BLUNT) {
			self.horn.struck(move.note(hit));
		}
		WhiteDragon dragon = self.dragon();
		if (dragon == null) {
			return;
		}
		switch (hit.of()) {
			case ARROW, BURST, SALVO, BEAT -> looses(level, self, dragon, move, hit, way);
			case PLANT -> dragon.scuff(self.getX() + way.x * 2.0, self.getY(), self.getZ() + way.z * 2.0, 10, 0.3, 0.12);
			case LATE -> opens(level, self, dragon, hit);
			case RING -> rings(level, self, dragon, hit);
			default -> cuts(level, self, dragon, move, hit, way);
		}
	}

	private static void sounds(final ServerLevel level, final Comrade self, final ComradeMove move, final ComradeMove.Hit hit) {
		ComradeArm arm = self.arm();
		float pitch = 0.95F + 0.02F * (hit.tick() % 6);
		SoundEvent sound = switch (hit.of()) {
			case ARROW, BURST, BEAT, PLANT -> SoundEvents.ARROW_SHOOT;
			case SALVO -> SoundEvents.CROSSBOW_SHOOT;
			case LATE -> null;
			case RING -> move == ComradeMove.HORN_WIND ? ComradeSounds.HORN_WIND : ComradeSounds.HORN_SET;
			case SHOVE -> SoundEvents.PLAYER_ATTACK_KNOCKBACK;
			default -> arm == ComradeArm.HORN ? ComradeSounds.HORN_SWING : arm.style == null ? null : arm.style.swingSound();
		};
		if (sound != null) {
			level.playSound(null, self.blockPosition(), sound, SoundSource.NEUTRAL, 0.9F, arm == ComradeArm.HORN ? 1.0F : pitch);
		}
		if (hit.of() == ComradeMove.Of.EDGE && hit.arc() >= WIDE) {
			Vec3 at = self.position().add(self.faces().scale(1.7)).add(0.0, 1.0 + self.height(hit.tick()), 0.0);
			level.sendParticles(MistinnParticles.sweep(self.getMainHandItem()), at.x, at.y, at.z, 1, 0.0, 0.0, 0.0, 0.0);
		}
	}

	/** Lands on whatever of the dragon is in the way of it: the part they are at, if it is there. */
	private static void cuts(final ServerLevel level, final Comrade self, final WhiteDragon dragon, final ComradeMove move, final ComradeMove.Hit hit, final Vec3 way) {
		ComradeArm arm = self.arm();
		double reach = move.reach(hit, arm);
		Vec3 from = self.position().add(0.0, 1.2 + self.height(hit.tick()), 0.0);
		List<DragonOmen.Spot> spots = DragonOmen.spots(dragon);
		int box = self.mind.post.box();
		Vec3 at = box < 0 || box >= spots.size() ? null : touches(spots.get(box).box(), from, reach, hit.arc(), way);
		if (at == null) {
			double nearest = Double.MAX_VALUE;
			for (int i = 0; i < spots.size(); i++) {
				Vec3 there = touches(spots.get(i).box(), from, reach, hit.arc(), way);
				if (there != null && there.distanceToSqr(from) < nearest) {
					nearest = there.distanceToSqr(from);
					at = there;
					box = i;
				}
			}
		}
		if (at == null) {
			self.mind.cut(false);
			return;
		}
		boolean silk = hit.of() == ComradeMove.Of.SILK;
		float harm = harm(self, hit.harm()) * (silk ? 1.0F : self.kit.strength(arm));
		self.mind.cut(blow(level, self, dragon, spots.get(box).quarter(), self, harm));
		if (hit.of() == ComradeMove.Of.BLUNT && self.band() != null) {
			self.band().chord().blunt(dragon, spots.get(box).quarter() == DragonQuarter.HEAD, hit.harm(), level.getGameTime());
		}
		self.cut = new Cut(box, at.subtract(spots.get(box).box().getCenter()), level.getGameTime());
		if (!silk) {
			self.kit.wears(arm, hit.harm() >= WHOLE * 1.6F ? Edge.HEAVY : Edge.LIGHT);
		}
		lands(level, self, move, hit, at);
	}

	/** What is heard and seen of a blow that has landed here. */
	private static void lands(final ServerLevel level, final Comrade self, final ComradeMove move, final ComradeMove.Hit hit, final Vec3 at) {
		boolean horn = self.arm() == ComradeArm.HORN && hit.of() == ComradeMove.Of.BLUNT;
		if (horn) {
			SoundEvent note = switch (move.note(hit)) {
				case LOW -> ComradeSounds.HORN_HIT_LOW;
				case MID -> ComradeSounds.HORN_HIT_MID;
				case HIGH -> ComradeSounds.HORN_HIT_HIGH;
			};
			level.playSound(null, at.x, at.y, at.z, note, SoundSource.NEUTRAL, 1.0F, 1.0F);
			level.sendParticles(ParticleTypes.POOF, at.x, at.y, at.z, 4, 0.2, 0.2, 0.2, 0.05);
		} else if (hit.of() == ComradeMove.Of.SHOVE) {
			level.playSound(null, at.x, at.y, at.z, SoundEvents.PLAYER_ATTACK_STRONG, SoundSource.NEUTRAL, 0.8F, 0.8F);
		} else if (Weapons.profile(self.getMainHandItem()) != null) {
			level.playSound(null, at.x, at.y, at.z, Weapons.profile(self.getMainHandItem()).hit(), SoundSource.NEUTRAL, 0.8F, 0.95F + 0.02F * (hit.tick() % 6));
		}
		level.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, horn ? 9 : 5, 0.15, 0.15, 0.15, 0.2);
	}

	/** What they cut a while ago opens. */
	private static void opens(final ServerLevel level, final Comrade self, final WhiteDragon dragon, final ComradeMove.Hit hit) {
		Cut cut = self.cut;
		if (cut == null || level.getGameTime() - cut.when > KEEPS) {
			return;
		}
		DragonOmen.Spot spot = DragonOmen.spots(dragon).get(cut.box);
		Vec3 at = spot.box().getCenter().add(cut.off);
		self.mind.cut(blow(level, self, dragon, spot.quarter(), self, harm(self, hit.harm())));
		Vec3 along = new Vec3(-self.faces().z, 0.35, self.faces().x);
		for (int i = -6; i <= 6; i++) {
			Vec3 there = at.add(along.scale(i * 0.22));
			level.sendParticles(ParticleTypes.ELECTRIC_SPARK, there.x, there.y, there.z, 1, 0.02, 0.02, 0.02, 0.05);
		}
		if (Weapons.profile(self.getMainHandItem()) != null) {
			level.playSound(null, at.x, at.y, at.z, Weapons.profile(self.getMainHandItem()).hit(), SoundSource.NEUTRAL, 1.0F, 1.35F);
		}
	}

	/** A ring of sound goes out along the salt. */
	private static void rings(final ServerLevel level, final Comrade self, final WhiteDragon dragon, final ComradeMove.Hit hit) {
		for (int i = 0; i < 24; i++) {
			double turn = i * Math.PI / 12.0;
			dragon.scuff(self.getX() + Math.cos(turn) * hit.more() * 0.5, self.getY(), self.getZ() + Math.sin(turn) * hit.more() * 0.5, 3, 0.2, 0.18);
		}
		List<DragonOmen.Spot> spots = DragonOmen.spots(dragon);
		int box = nearest(spots, self.position());
		if (Math.sqrt(spots.get(box).box().distanceToSqr(self.position())) <= hit.more()) {
			self.mind.cut(blow(level, self, dragon, spots.get(box).quarter(), self, harm(self, hit.harm())));
		}
	}

	private static void looses(final ServerLevel level, final Comrade self, final WhiteDragon dragon, final ComradeMove move, final ComradeMove.Hit hit, final Vec3 way) {
		AABB part = self.mind.post.at(dragon);
		Vec3 from = self.position().add(way.scale(0.5)).add(0.0, HANDS + self.height(hit.tick()), 0.0);
		Vec3 to = part == null ? dragon.where("head") : part.getCenter();
		double takes = to.distanceTo(from) / ComradeArrow.FAST;
		Vec3 toward = to.add(0.0, 0.5 * ComradeArrow.FALLS * takes * takes, 0.0).subtract(from).normalize();
		boolean lit = hit.of() != ComradeMove.Of.ARROW;
		int many = hit.of() == ComradeMove.Of.SALVO ? 3 : 1;
		long due = hit.of() == ComradeMove.Of.BEAT ? level.getGameTime() - hit.tick() + BEATS + BEAT * move.hits.indexOf(hit) : 0L;
		for (int i = 0; i < many; i++) {
			ComradeArrow arrow = new ComradeArrow(DragonEntities.COMRADE_ARROW, level);
			arrow.looses(self, from, many == 1 ? toward : toward.yRot((i - 1) * 0.05F), harm(self, hit.harm()) / many, lit, due);
			level.addFreshEntity(arrow);
		}
	}

	/** What a blow written as so much comes to in these hands, beside the hunter's. */
	private static float harm(final Comrade self, final float written) {
		return (float) (written / WHOLE * BLOW) * self.share() * self.flesh.hurt().power();
	}

	/** Dealt to this quarter of it, whatever they struck it with a moment ago: whether it was hurt by it. */
	static boolean blow(final ServerLevel level, final Comrade self, final WhiteDragon dragon, final DragonQuarter quarter, final Entity with, final float amount) {
		float before = dragon.getHealth();
		dragon.damageCooldownTime = 0;
		dragon.struckAt(level, with == self ? self.damageSources().mobAttack(self) : self.damageSources().thrown(with, self), quarter, amount);
		return dragon.getHealth() < before;
	}

	/** Which of its boxes is nearest to a place. */
	static int nearest(final List<DragonOmen.Spot> spots, final Vec3 at) {
		int best = 0;
		for (int i = 1; i < spots.size(); i++) {
			if (spots.get(i).box().distanceToSqr(at) < spots.get(best).box().distanceToSqr(at)) {
				best = i;
			}
		}
		return best;
	}

	/** Where a blow this long and this wide meets a box, if it does. */
	private static @Nullable Vec3 touches(final AABB box, final Vec3 from, final double reach, final float arc, final Vec3 way) {
		Vec3 at = new Vec3(Mth.clamp(from.x, box.minX, box.maxX), Mth.clamp(from.y, box.minY, box.maxY), Mth.clamp(from.z, box.minZ, box.maxZ));
		Vec3 off = at.subtract(from);
		if (off.length() > reach) {
			return null;
		}
		Vec3 flat = off.multiply(1.0, 0.0, 1.0);
		if (flat.lengthSqr() < 0.04 || arc >= 360.0F) {
			return at;
		}
		// the middle of what is there may be well round to one side of what is nearest of it
		Vec3 middle = box.getCenter().subtract(from).multiply(1.0, 0.0, 1.0);
		double cos = Math.cos(arc * 0.5 * Mth.DEG_TO_RAD);
		return flat.normalize().dot(way) >= cos || middle.lengthSqr() > 1.0E-4 && middle.normalize().dot(way) >= cos ? at : null;
	}

	/** A blow has met their guard. */
	static void guarded(final ServerLevel level, final Comrade self, final boolean timed) {
		Vec3 at = self.getEyePosition().add(self.faces().scale(0.7)).add(0.0, -0.3, 0.0);
		level.playSound(null, self.blockPosition(), SoundEvents.SHIELD_BLOCK.value(), SoundSource.NEUTRAL, 0.9F, timed ? 1.4F : 0.9F);
		level.sendParticles(timed ? ParticleTypes.ELECTRIC_SPARK : ParticleTypes.CRIT, at.x, at.y, at.z, timed ? 14 : 6, 0.15, 0.2, 0.15, 0.3);
	}
}
