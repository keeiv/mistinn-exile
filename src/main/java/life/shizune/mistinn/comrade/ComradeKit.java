package life.shizune.mistinn.comrade;

import java.util.EnumMap;
import java.util.Map;
import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.dragon.DragonFalls;
import life.shizune.mistinn.edge.Edge;
import life.shizune.mistinn.medical.InjectorItem;
import life.shizune.mistinn.medical.SurgeryKitItem;
import life.shizune.mistinn.registry.ComradeSounds;
import life.shizune.mistinn.weapon.WeaponMaterial;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import org.jspecify.annotations.Nullable;

/**
 * What they carry to tend themselves with: so many needles, so many times a part that has given out can be seen to, and no
 * more, each of them taken standing still.
 */
final class ComradeKit {
	private static final int NEEDLES = 4;
	private static final int SUTURES = 3;
	/** The tick of it at which the needle goes in. */
	private static final int IN = 18;
	private static final int SEWN = 56;
	/** What a part seen to comes back with: what a hunter's own suture kit gives. */
	private static final float REVIVED = SurgeryKitItem.REVIVE;
	/** When the thread, and the stone, are first heard; and when the edge is whole again. */
	private static final int BEGUN = 8;
	private static final int WHOLE = 52;
	/** All the edge there is on anything they brought. */
	private static final int MOST = Edge.most(WeaponMaterial.LIBERATED.durability);
	/** How much there is for a needle to mend before they think of one, in all and in any one part. */
	private static final float MUCH = 150.0F;
	private static final float BAD = 60.0F;
	/** How near somebody has to be to be given a hand, and how much sooner every tick of it has one of the others up. */
	private static final float HANDS = 2.8F;
	private static final int SOONER = 2;
	private final Comrade self;
	private int needles = NEEDLES;
	private int sutures = SUTURES;
	/** What is gone of the edge of each thing they brought. */
	private final Map<ComradeArm, Integer> worn = new EnumMap<>(ComradeArm.class);

	ComradeKit(final Comrade self) {
		this.self = self;
	}

	/** How much of its edge this has left, 0 to 1: a bow has none to lose. */
	float edge(final ComradeArm arm) {
		return arm == ComradeArm.BOW ? 1.0F : 1.0F - this.worn.getOrDefault(arm, 0) / (float) MOST;
	}

	/** What a blow with it still does of its harm, the same as it would for a hunter. */
	float strength(final ComradeArm arm) {
		return Edge.strength(this.edge(arm));
	}

	void wears(final ComradeArm arm, final int units) {
		this.worn.merge(arm, units, (was, more) -> Math.min(MOST, was + more));
	}

	/** What they would be the better for, if they have it with them: a part seen to that has given out, a needle, or the stone. */
	@Nullable ComradeMove wants() {
		if (this.sutures > 0 && this.gone() != null) {
			return ComradeMove.SEW;
		}
		float much = 0.0F;
		float most = 0.0F;
		for (BodyPart part : BodyPart.values()) {
			float has = this.self.flesh.body().get(part);
			if (has > 0.0F) {
				much += BodyPart.MAX - has;
				most = Math.max(most, BodyPart.MAX - has);
			}
		}
		if (this.needles > 0 && (much > MUCH || most > BAD)) {
			return ComradeMove.INJECT;
		}
		return this.edge(this.self.arm()) < Edge.KEEN ? ComradeMove.WHET : null;
	}

	/** The part that has given out and is missed the most. */
	private @Nullable BodyPart gone() {
		for (BodyPart part : BodyPart.values()) {
			if (this.self.flesh.body().destroyed(part)) {
				return part;
			}
		}
		return null;
	}

	int needles() {
		return this.needles;
	}

	/** One tick of something being done with it. */
	void uses(final ServerLevel level, final ComradeMove move, final int tick) {
		if (move == ComradeMove.INJECT && tick == IN) {
			this.needles--;
			for (BodyPart part : BodyPart.values()) {
				if (this.self.flesh.bleeding(part)) {
					this.self.flesh.operate(this.self, part, 0.0F);
				}
			}
			this.self.flesh.inject(InjectorItem.HEAL);
			level.playSound(null, this.self.blockPosition(), ComradeSounds.DRINK, SoundSource.NEUTRAL, 1.0F, 1.0F);
		} else if (move == ComradeMove.SEW && tick == SEWN) {
			BodyPart part = this.gone();
			if (part != null) {
				this.sutures--;
				this.self.flesh.operate(this.self, part, REVIVED);
			}
		} else if (move == ComradeMove.SEW && tick == BEGUN) {
			level.playSound(null, this.self.blockPosition(), ComradeSounds.MEND, SoundSource.NEUTRAL, 1.0F, 1.0F);
		} else if (move == ComradeMove.WHET && tick == BEGUN) {
			level.playSound(null, this.self.blockPosition(), ComradeSounds.WHET, SoundSource.NEUTRAL, 1.0F, 1.0F);
		} else if (move == ComradeMove.WHET && tick == WHOLE) {
			this.worn.remove(this.self.arm());
		} else if (move == ComradeMove.HELP) {
			if (tick == 1) {
				level.playSound(null, this.self.blockPosition(), ComradeSounds.REACH, SoundSource.NEUTRAL, 1.0F, 1.0F);
			}
			ServerPlayer down = this.self.band() == null ? null : this.self.band().down();
			Comrade other = this.self.band() == null || down != null ? null : this.self.band().lies(this.self);
			if (down != null && down.distanceTo(this.self) <= HANDS) {
				DragonFalls.helps(down, this.self);
			} else if (other != null && other.distanceTo(this.self) <= HANDS) {
				other.helped(SOONER, this.self);
			} else {
				this.self.ends();
			}
		} else if (this.self.band() != null) {
			this.self.band().aids().goes(level, this.self, move, tick);
		}
	}
}
