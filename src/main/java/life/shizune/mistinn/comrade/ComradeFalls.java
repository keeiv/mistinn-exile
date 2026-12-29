package life.shizune.mistinn.comrade;

import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.registry.ComradeSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;

/** How one of them goes down, and gets up again: by themselves, in a while, and with half of what they had. */
final class ComradeFalls {
	/** How long they are down the first time, how much longer each time after, and the longest it comes to, in ticks. */
	private static final int DOWN = 240;
	private static final int LONGER = 60;
	private static final int LONGEST = 420;
	/** What share of its whole health every part is back to when they get up, and how much breath they have for it. */
	private static final float SHARE = 0.5F;
	private static final float BREATH = 60.0F;
	private final Comrade self;
	private int times;
	private @Nullable LivingEntity helper;

	ComradeFalls(final Comrade self) {
		this.self = self;
	}

	/** They go down where they are, and will be up again by themselves. */
	void down(final ServerLevel level) {
		int lasts = Math.min(LONGEST, DOWN + LONGER * this.times);
		this.times++;
		this.helper = null;
		this.self.setHealth(Math.max(1.0F, this.self.getHealth()));
		this.self.lies(level.getGameTime() + lasts);
		this.self.feet.halt();
		this.self.mind.forgets();
		this.self.begins(ComradeMove.DOWN, this.self.faces());
		level.playSound(null, this.self, ComradeSounds.DOWN, SoundSource.NEUTRAL, 1.0F, 1.0F);
	}

	void up() {
		this.self.lies(0L);
		for (BodyPart part : BodyPart.values()) {
			this.self.flesh.operate(this.self, part, 0.0F);
			this.self.flesh.set(this.self, part, BodyPart.MAX * SHARE);
		}
		this.self.setHealth(this.self.getMaxHealth() * SHARE);
		this.self.breath.give(BREATH);
		this.self.begins(ComradeMove.RISE, this.self.faces());
		this.self.level().playSound(null, this.self, ComradeSounds.UP, SoundSource.NEUTRAL, 1.0F, 1.0F);
	}

	/** Somebody has them by the arm. */
	void helped(final LivingEntity by) {
		this.helper = by;
	}

	/** Who it was that had them up, if it was anybody but themselves. */
	@Nullable LivingEntity helper() {
		return this.helper;
	}

	/** How often they have gone down. */
	int times() {
		return this.times;
	}
}
