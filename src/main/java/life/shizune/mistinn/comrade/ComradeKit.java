package life.shizune.mistinn.comrade;

import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.dragon.DragonFalls;
import life.shizune.mistinn.medical.InjectorItem;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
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
	private static final float REVIVED = 35.0F;
	/** How much there is for a needle to mend before they think of one, in all and in any one part. */
	private static final float MUCH = 150.0F;
	private static final float BAD = 60.0F;
	private final Comrade self;
	private int needles = NEEDLES;
	private int sutures = SUTURES;

	ComradeKit(final Comrade self) {
		this.self = self;
	}

	/** What they would be the better for, if they have it with them: a part seen to that has given out, or a needle. */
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
		return this.needles > 0 && (much > MUCH || most > BAD) ? ComradeMove.INJECT : null;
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
			level.playSound(null, this.self.blockPosition(), SoundEvents.BOTTLE_FILL, SoundSource.NEUTRAL, 0.5F, 1.5F);
		} else if (move == ComradeMove.SEW && tick == SEWN) {
			BodyPart part = this.gone();
			if (part != null) {
				this.sutures--;
				this.self.flesh.operate(this.self, part, REVIVED);
			}
		} else if (move == ComradeMove.HELP) {
			ServerPlayer down = this.self.band() == null ? null : this.self.band().down();
			if (down == null || down.distanceTo(this.self) > 2.8F) {
				this.self.ends();
			} else {
				DragonFalls.helps(down, this.self);
			}
		}
	}
}
