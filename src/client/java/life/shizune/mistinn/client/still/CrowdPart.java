package life.shizune.mistinn.client.still;

import java.util.List;
import life.shizune.mistinn.client.ledger.LedgerClient;
import life.shizune.mistinn.registry.MistinnSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Out on the salt, among everyone who was left standing. Their backs are turned. The hunter may look about a little
 * here; each time they do, one of the nearest looks round. Then all of them do, and lie down together, and what they
 * make gets up.
 */
final class CrowdPart extends StillPart {
	private static final int MANY = 300;
	private static final double NEAREST = 3.4;
	private static final double FARTHEST = 50.0;
	private static final int ALL = 236;
	private static final int FALL = 330;
	private static final int RISES = 392;
	private static final int LENGTH = 470;
	/** Lying down takes them this long, and then they are taken away. */
	private static final int LIES = 17;
	/** One that lies on its side has its head this far round from the way it faces. */
	private static final float ASIDE = 78.0F;
	/** How far the hunter may turn the view, and the way back. */
	private static final float LEEWAY = 46.0F;

	private float yaw;
	private float pitch;
	private double stirred;
	private int looked;

	@Override
	int length() {
		return LENGTH;
	}

	@Override
	void begin(final Minecraft mc) {
		StillClient.sound(MistinnSounds.STILL_WIND, 0.9F, 1.0F);
		Vec3 o = StillClient.origin();
		// as many in the hunter's own clothes as there are worlds they went into and never saw the end of: one at the least, this one
		int yours = Mth.clamp(LedgerClient.ledger().drops() - LedgerClient.ledger().endings(), 1, 24);
		List<Figure> all = StillWorld.figures();
		for (int i = 0; i < MANY; i++) {
			double far = NEAREST + (FARTHEST - NEAREST) * Math.sqrt((i + 0.5) / MANY);
			double turn = i * 2.399963 + Track.chance(i) * 0.5;
			float away = (float) Math.toDegrees(Math.atan2(-Math.sin(turn), Math.cos(turn)));
			Vec3 at = o.add(Math.sin(turn) * far, 0.0, Math.cos(turn) * far);
			// facing away from the hunter: out along the line that goes through both
			Figure figure = new Figure(at, away, i < yours * 3 && i % 3 == 0, i);
			figure.blank = false;
			figure.size = 0.96F + Track.chance(i + 700) * 0.08F;
			all.add(figure);
		}
	}

	@Override
	void end(final Minecraft mc) {
		StillWorld.figures().clear();
	}

	@Override
	void tick(final Minecraft mc, final int t) {
		LocalPlayer player = mc.player;
		if (player == null) {
			return;
		}
		double[] moved = StillInput.taken();
		if (t < ALL) {
			this.yaw = Mth.clamp((this.yaw + (float) moved[0] * 0.06F) * 0.985F, -LEEWAY, LEEWAY);
			this.pitch = Mth.clamp((this.pitch + (float) moved[1] * 0.06F) * 0.97F, -18.0F, 14.0F);
			this.stirred += Math.hypot(moved[0], moved[1]) + 1.2;
		} else {
			this.yaw *= 0.86F;
			this.pitch *= 0.86F;
		}
		float drift = t < ALL ? 26.0F * Mth.sin(t * 0.021F) : 0.0F;
		float to = this.yaw + (t < ALL ? drift : Mth.lerp(Track.part(t, ALL, ALL + 20), 26.0F * Mth.sin(ALL * 0.021F), 0.0F));
		player.setYRot(to);
		player.setYHeadRot(to);
		player.setXRot(this.pitch + (t > RISES ? -14.0F * Track.ease(Track.part(t, RISES, RISES + 50)) : 0.0F));
		List<Figure> all = StillWorld.figures();
		all.forEach(Figure::keep);
		if (t > 60 && t < ALL - 20 && this.stirred > 60.0 && this.looked < 14) {
			this.stirred = 0.0;
			this.look(player, all);
		}
		for (Figure figure : all) {
			this.move(figure, t);
		}
		if (t == ALL) {
			StillClient.sound(MistinnSounds.STILL_TURN, 1.0F, 1.0F);
		} else if (t == FALL) {
			StillClient.sound(MistinnSounds.STILL_FALL, 1.0F, 1.0F);
		} else if (t == RISES) {
			StillClient.sound(MistinnSounds.STILL_RUMBLE, 1.0F, 1.0F);
			StillWorld.hand(partial -> FightPart.rising(StillClient.time(partial) - RISES));
		}
		if (t > RISES && t % 3 == 0) {
			StillWorld.dust(StillClient.origin().add(0.0, 0.0, FightPart.FAR), 26, 5.0, 0.35);
		}
	}

	/** The nearest in sight that has not yet looks round, over its shoulder. */
	private void look(final LocalPlayer player, final List<Figure> all) {
		Vec3 ahead = Vec3.directionFromRotation(0.0F, player.getYRot());
		for (Figure figure : all) {
			Vec3 to = figure.at.subtract(player.position()).normalize();
			if (figure.does(Motion.STAND) && to.dot(ahead) > 0.72) {
				figure.begin(Motion.LOOK, 4);
				this.looked++;
				StillClient.sound(MistinnSounds.STILL_BONE, figure.at.add(0.0, 1.5, 0.0), 0.5F, 0.9F + Track.chance(figure.seed) * 0.3F);
				return;
			}
		}
	}

	private void move(final Figure figure, final int t) {
		if (t == ALL) {
			// all at once, body and all
			figure.begin(Motion.TURN, 3);
		} else if (t == ALL + 6) {
			figure.blank = true;
		}
		int after = t - FALL - (int) (Track.chance(figure.seed + 5) * 16.0F);
		boolean aside = Track.chance(figure.seed + 41) < 0.42F;
		if (after == 0) {
			figure.begin(aside ? Motion.DROP : Motion.FALL, 2);
		} else if (after == LIES) {
			figure.begin(aside ? Motion.HAUL : Motion.DRAG, 5);
		}
		if (after < LIES) {
			return;
		}
		// and they go, as they lie, by the feet, to where the others go
		Vec3 to = StillClient.origin().add(0.0, -0.4, FightPart.FAR).subtract(figure.at);
		float gone = after - LIES;
		double pace = Math.min(to.length(), 0.2 * gone * (1.0 + 0.3 * Mth.sin(gone * 0.9F + figure.seed)));
		if (to.lengthSqr() > 0.01) {
			figure.at = figure.at.add(to.normalize().scale(pace));
			float trails = (float) Math.toDegrees(Math.atan2(to.x, -to.z)) + (aside ? figure.mirrored ? -ASIDE : ASIDE : 0.0F);
			figure.yaw += Mth.wrapDegrees(trails - figure.yaw) * Math.min(0.5F, 0.06F * gone);
		}
		if (to.length() < 2.0) {
			figure.at = figure.at.add(0.0, -0.3, 0.0);
		}
	}

	@Override
	void over(final GuiGraphicsExtractor g, final float t) {
		StillText.line(g, "backs", t, 70, 150);
		StillText.line(g, "not_me", t, ALL + 22, FALL - 4);
		StillText.dark(g, 1.0F - Track.part(t, 4, 40));
	}
}
