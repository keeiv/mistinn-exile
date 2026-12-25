package life.shizune.mistinn.client.still;

import java.util.List;
import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.registry.MistinnSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 3412 against the hand. Nothing here is asked of the hunter: they watch, and the figure at the bottom of the picture
 * keeps the count. They dodge it, and cut a finger from it, and it grows another; it strikes them down, and they get up.
 * Then a hand comes into the picture that is not on the plain at all, and takes the right arm off the figure, and 3412
 * loses it. They go on with the left. At the end the last thread lifts them out, and lets go.
 */
final class FightPart extends StillPart {
	/** Where the hand gets up, ahead of the hunter; and how large it is. */
	static final double FAR = 20.0;
	private static final float SIZE = 2.6F;
	private static final int LENGTH = 928;

	private static final int ROLLS = 98;
	private static final int SLAMS = 110;
	private static final int CUTS = 167;
	private static final int REGROWS = 214;
	private static final int FLICKS = 300;
	private static final int LANDS = 322;
	private static final int REACHES = 432;
	private static final int PINCHES = 458;
	private static final int TEARS = 520;
	private static final int SCREAMS = 552;
	private static final int TAKES_UP = 616;
	private static final int SWEEPS = 668;
	private static final int CUTS_AGAIN = 690;
	private static final int BREAKS = 744;
	private static final int LIFTS = 776;
	private static final int SNAPS = 862;
	private static final int CAUGHT = 885;
	private static final int DARKENS = 910;

	private static final Track HAND_X = Track.of(0, 0, 262, 0, 290, -2, 345, -2, 380, 0, 640, 0, 668, 0, 716, 0, 740, -2.5F, 860, 0);
	private static final Track HAND_Y = Track.of(0, -1, 100, -1, SLAMS, 1.3F, 182, 1.3F, 206, -1, 262, -1, 290, -3, 326, -3, 350, -1, 640, -1, 660, 0.6F, 684, 0.6F,
		700, -1, 732, -1, BREAKS, 0.5F, 756, 0.5F,
		790, -24, 860, -24, 880, 2);
	private static final Track HAND_Z = Track.of(0, 20, 80, 11, 104, 8, 182, 8, 210, 16, 262, 16, 290, 10, 326, 10, 360, 16, 640, 14, 660, 6, 690, 6, 716, 4, 736, 0,
		760, 0, 790, 0, 800, -7.3F, 930, -7.3F);
	private static final Track LEAN = Track.of(0, 0, 60, -16, 98, -26, SLAMS, 88, 182, 88, 202, 18, 222, 0, 262, 0, 288, 75, 296, 67, FLICKS, 80, 322, 74, 350, 6, 400,
		-6, 640, 0, 660, 82, 684, 82, 706, 10, 730, -20,
		BREAKS, 86, 756, 80, 790, 30, 800, -82, 930, -82);
	private static final Track FACES = Track.of(0, 180, 640, 180, 656, 252, 684, 96, 704, 180, 930, 180);
	private static final Track SHUT = Track.of(0, 0.12F, 60, 0.05F, SLAMS, 0.0F, 182, 0.0F, 196, 0.75F, 222, 0.35F, 262, 0.2F, 400, 0.1F, 712, 0.15F, 730, 0.95F, 770,
		0.95F, 800, 0.05F, CAUGHT, 0.12F, 906, 1.0F);
	private static final Track FLICK = Track.of(262, 0, 288, 1, 297, 1, FLICKS, -0.12F, 330, 0);
	private static final Track FIRST = Track.of(166, 1, CUTS, 0, REGROWS, 0, 252, 1);

	private static final Track X = Track.of(0, 0, ROLLS, 0, SLAMS, -6, 124, -6.5F, 136, -4.3F, 176, -4.3F, 200, -2, 640, -2, 684, -2, 700, 0.6F, BREAKS, 0.6F, 762, -3,
		770, 0);
	private static final Track Y = Track.of(FLICKS, 0, 311, 5.4F, LANDS, 0, 652, 0, 670, 7.5F, 684, 7.5F, 698, 0, BREAKS, 0, 752, 1.6F, 762, 0, LIFTS, 0, 806, 30,
		SNAPS, 31, CAUGHT, 4.7F);
	private static final Track Z = Track.of(0, 0, ROLLS, 0, 124, -1, 136, -3.6F, 176, -3.6F, 200, -4, FLICKS, -4, LANDS, -18, 332, -19.6F, 398, -19.6F, PINCHES, -9,
		640, -9, 684, -4, 700, 0.6F, BREAKS, 0.4F, 762, -10, 772, -8,
		LIFTS, -8, 806, 0);
	private static final Track FALLEN = Track.of(FLICKS, 0, 306, -0.6F, LANDS, -1, 366, -1, 388, 0, 746, 0, 754, 0.8F, 762, 0.5F, 774, 0, 864, 0, 878, 0.95F);
	private static final Track KNEELS = Track.of(378, 0, 380, 1, 392, 1, 393, 0, TEARS, 0, 526, 1, 632, 1, 633, 0);
	private static final Track LIFTED = Track.of(PINCHES, 0, 474, 0.45F, 484, 0.35F, 506, 0.92F, TEARS, 1);
	private static final Track HANGS = Track.of(LIFTS - 4, 0, LIFTS + 2, 1, SNAPS, 1, SNAPS + 6, 0);
	private static final Track APART = Track.of(BREAKS, 0, 766, 1);

	/** One view: from which tick, where the eye is at its start and its end, what it is on, and whether that goes with 3412. */
	private record Cut(int from, Vec3 eye, Vec3 eyeEnd, Vec3 look, Vec3 lookEnd, boolean follows) {
	}

	private static final List<Cut> VIEWS = List.of(
		new Cut(0, at(1.7, 1.3, -5.2), at(1.4, 1.1, -4.4), at(0, 5, 10), at(0, 7.4, 10), false),
		new Cut(92, at(-14.5, 2.6, -6), at(-13, 2.2, -5), at(-1, 3.2, 1), at(-2, 1.6, 0), false),
		new Cut(130, at(-8.8, 2.4, -8), at(-7.6, 1.8, -7.2), at(-3.4, 1, -3), at(-3, 1.1, -3), false),
		new Cut(182, at(-7.5, 1.6, -11), at(-6, 1.4, -10), at(0, 6.4, 10), at(0, 7, 10), false),
		new Cut(262, at(1.6, 1.9, -9.6), at(1.0, 1.6, -9.0), at(-1.6, 4.2, 4), at(-1.8, 2.0, -2), false),
		new Cut(301, at(4.6, 2.0, -14.5), at(2.8, 1.3, -17), at(0, 1, 0), at(0, 0.8, 0), true),
		new Cut(348, at(1.2, 0.8, -16.8), at(0.9, 1.1, -17.1), at(0, 0.5, 0), at(0, 1.3, 0), true),
		new Cut(400, at(2.6, 2.3, -5.6), at(2.2, 2.0, -4.6), at(0, 2.6, 6), at(0, 2.2, 6), true),
		new Cut(464, at(1.9, 1.7, -3.5), at(1.4, 1.5, -2.7), at(-0.3, 1.5, 0), at(-0.3, 1.7, 0), true),
		new Cut(TEARS + 1, at(1.6, 1.1, 3.9), at(1.3, 0.9, 3.0), at(0, 1, 0), at(0, 0.9, 0), true),
		new Cut(648, at(8.2, 3.4, -12.5), at(6.2, 3.0, -9.5), at(-1.6, 4.4, -4), at(0, 4.6, -1), false),
		new Cut(706, at(-4.6, 1.7, -3.6), at(-6.0, 1.9, -5.2), at(0.5, 1.5, 0.8), at(0, 2.2, 0), false),
		new Cut(736, at(-12.5, 2.8, -7.5), at(-10.5, 1.5, -13), at(-1.4, 2.2, -2.5), at(-2.6, 0.8, -9), false),
		new Cut(LIFTS - 8, at(5, 1.1, -14), at(4, 1.4, -13), at(0, 2, -7), at(0, 24, -2), false),
		new Cut(SNAPS, at(8.5, 6.8, 7.5), at(6.6, 7.4, 6.2), at(0, 8, 0), at(0, 4.6, -1), false));
	/** From when to when they are looked at from over their head. */
	private static final int OVERHEAD = 800;

	private final String name;
	private final double high;
	private final double apart;
	private float shaken;

	FightPart() {
		Minecraft mc = Minecraft.getInstance();
		this.name = mc.player == null ? "" : mc.player.getGameProfile().name();
		int[] size = Letters.size(this.name);
		this.apart = Mth.clamp(30.0 / Math.max(size[0], size[1] * 1.6), 0.8, 1.5);
		// high enough for the whole name, at the widest lens and the narrowest the game has
		this.high = Math.max(size[0] * this.apart * 0.62, size[1] * this.apart * 1.05) + 5.0;
	}

	private static Vec3 at(final double x, final double y, final double z) {
		return new Vec3(x, y, z);
	}

	@Override
	int length() {
		return LENGTH;
	}

	@Override
	void begin(final Minecraft mc) {
		StillActor.enter(mc, StillClient.origin(), 0.0F);
		StillWorld.hand(partial -> held(StillClient.time(partial)));
		StillClient.sound(MistinnSounds.STILL_FIGHT, 0.85F, 1.0F);
	}

	@Override
	void end(final Minecraft mc) {
		StillClient.silence();
		StillWorld.clear(mc);
	}

	/** The hand getting up out of the salt, before the fight. */
	static StillWorld.Hand rising(final float t) {
		float up = Track.ease(Track.part(t, 0, 62));
		float open = 1.0F - Track.ease(Track.part(t, 34, 78)) * 0.88F;
		return new StillWorld.Hand(StillClient.origin().add(0.0, -17.0 + 16.0 * up, FAR), 180.0F, (1.0F - up) * 20.0F, Mth.sin(t * 0.21F) * 2.0F * (1.0F - up), SIZE,
			new HandModel.Grip(open, open, open, open, open, 0.8F, 1.0F, 0.0F));
	}

	private static StillWorld.Hand held(final float t) {
		float breath = Mth.sin(t * 0.09F) * 0.035F;
		float shut = SHUT.at(t) + breath;
		float flick = FLICK.at(t);
		HandModel.Grip grip = new HandModel.Grip(shut, flick != 0.0F ? flick : shut + breath, shut - breath, shut, Math.max(shut, flick * 0.8F), 1.0F - shut, FIRST.at(t),
		0.0F);
		return new StillWorld.Hand(StillClient.origin().add(HAND_X.at(t), HAND_Y.at(t), HAND_Z.at(t)), FACES.at(t), LEAN.at(t) + breath * 20.0F, Mth.sin(t * 0.05F) * 2.0F, SIZE, grip);
	}

	private void hit(final SoundEvent sound, final float hard, final @Nullable Vec3 where, final int dust) {
		StillClient.sound(sound, 1.0F, 1.0F);
		this.shaken = Math.max(this.shaken, hard);
		StillHud.shake(hard * 9.0F);
		if (where != null) {
			StillWorld.dust(StillClient.origin().add(where), dust, 3.0, 0.45);
		}
	}

	@Override
	void tick(final Minecraft mc, final int t) {
		StillInput.taken();
		this.shaken *= 0.84F;
		StillHud.gathered = 1.0F;
		int gone = t >= TEARS ? StillActor.mask(BodyPart.RIGHT_ARM) : 0;
		float yaw = t >= 126 && t < 180 ? -90.0F : t >= 684 && t < 740 ? -20.0F : 0.0F;
		StillActor.step(StillClient.origin().add(X.at(t), Y.at(t), Z.at(t)), yaw, new StillActor.Acting(t < TEARS ? LIFTED.at(t) : 0.0F, FALLEN.at(t), KNEELS.at(t),
		HANGS.at(t), gone));
		StillWorld.figures().forEach(Figure::keep);
		this.first(t);
		this.taken(t);
		this.last(t);
		for (Figure figure : StillWorld.figures()) {
			this.spilt(figure, t);
		}
	}

	/** It strikes, they roll and cut; it strikes them down. */
	private void first(final int t) {
		Vec3 o = StillClient.origin();
		switch (t) {
			case ROLLS -> StillActor.roll(90.0F);
			case SLAMS -> {
				this.hit(MistinnSounds.STILL_SLAM, 1.0F, at(0, 0, 0), 160);
				StillHud.drop(Math.max(0, StillHud.food - 2));
			}
			case 140, 152 -> {
				StillActor.swing();
				StillClient.sound(MistinnSounds.STILL_CUT, 0.8F, 1.0F + (t - 140) * 0.01F);
				StillWorld.dust(o.add(-2.2, 1.2, -3.4), 24, 0.6, 0.2);
				StillHud.breath = Math.max(0.0F, StillHud.breath - 0.12F);
			}
			case CUTS - 6 -> StillActor.heavy();
			case CUTS -> {
				this.hit(MistinnSounds.STILL_SEVER, 0.6F, at(-2.2, 1.0, -4), 90);
				// it was made of them, and comes apart into them
				for (int i = 0; i < 7; i++) {
					Vec3 from = o.add(-2.2 + (Track.chance(i) - 0.5) * 1.4, 1.0 + Track.chance(i + 9) * 1.2, -1.8 - i * 0.7);
					StillWorld.figures().add(new Figure(from, Track.chance(i + 20) * 360.0F, i % 3 == 0, 900 + i));
				}
			}
			case 184 -> StillClient.sound(MistinnSounds.STILL_MOAN, 1.0F, 1.0F);
			case REGROWS -> StillClient.sound(MistinnSounds.STILL_GROW, 1.0F, 1.0F);
			case FLICKS -> {
				this.hit(MistinnSounds.STILL_SLAM, 1.0F, at(-2, 1, -4), 60);
				StillHud.hurt(BodyPart.TORSO, 0.34F);
				StillHud.hurt(BodyPart.HEAD, 0.62F);
				StillHud.crack(StillHud.armour / 3);
				StillHud.breath = Math.min(StillHud.breath, 0.3F);
			}
			case LANDS -> {
				this.hit(MistinnSounds.STILL_FALLS, 0.5F, at(-2, 0, -18), 50);
				StillHud.hurt(BodyPart.LEFT_ARM, 0.6F);
			}
			default -> {
			}
		}
	}

	/** Something that is not there with them has hold of the picture. */
	private void taken(final int t) {
		if (t == REACHES) {
			StillClient.sound(MistinnSounds.STILL_REACH, 0.8F, 0.8F);
		} else if (t == PINCHES) {
			StillClient.sound(MistinnSounds.STILL_KEY, 1.0F, 0.4F);
			StillHud.shake(4.0F);
		} else if (t == 470 || t == 498) {
			StillClient.sound(MistinnSounds.STILL_STRAIN, 0.9F, t == 470 ? 1.0F : 1.15F);
		} else if (t == TEARS) {
			StillClient.silence();
			StillClient.sound(MistinnSounds.STILL_TEAR, 1.0F, 1.0F);
			StillHud.shake(16.0F);
			StillWorld.dust(StillActor.at(1.0F).add(-0.5, 1.5, 0.0), 60, 0.4, 0.25);
			StillActor.arm(false);
			StillHud.hurt(BodyPart.TORSO, 0.2F);
		} else if (t == SCREAMS) {
			StillClient.sound(MistinnSounds.STILL_SCREAM, 1.0F, 1.0F);
			StillClient.sound(MistinnSounds.STILL_FIGHT, 0.85F, 0.94F);
			this.shaken = 0.8F;
			StillHud.shake(10.0F);
		} else if (t == TAKES_UP) {
			StillActor.arm(true);
			StillClient.sound(MistinnSounds.STILL_BLADE, 0.8F, 1.0F);
		}
		float pull = Track.ease(Track.part(t, 462, 482)) * 7.0F - Track.part(t, 484, 490) * 3.0F + Track.ease(Track.part(t, 492, TEARS - 2)) * 9.0F;
		if (t >= PINCHES && t < TEARS) {
			float shake = (Track.chance(t) - 0.5F) * 1.5F;
			StillHud.pull(BodyPart.RIGHT_ARM, pull + shake, -pull * 0.6F);
		} else if (t >= TEARS && t < TEARS + 26) {
			float off = t - TEARS;
			StillHud.pull(BodyPart.RIGHT_ARM, 16.0F + off * off * 1.6F, -8.0F - off * 1.5F);
		} else if (t == TEARS + 26) {
			StillHud.lose(BodyPart.RIGHT_ARM);
		}
	}

	private void last(final int t) {
		Vec3 o = StillClient.origin();
		switch (t) {
			case 652 -> {
				StillActor.thread(true);
				StillClient.sound(MistinnSounds.STILL_THREAD, 0.9F, 1.0F);
				this.bug();
			}
			case SWEEPS -> this.hit(MistinnSounds.STILL_SWEEP, 0.4F, at(0, 0, 2), 70);
			case 684 -> StillActor.thread(false);
			case CUTS_AGAIN, 702, 714 -> {
				StillActor.swing();
				StillClient.sound(MistinnSounds.STILL_CUT, 0.9F, 0.94F);
				StillWorld.dust(o.add(0.4, 1.6, 2.4), 30, 0.8, 0.22);
				StillHud.breath = Math.max(0.02F, StillHud.breath - 0.09F);
				this.bug();
			}
			case BREAKS -> {
				this.hit(MistinnSounds.STILL_SLAM, 1.0F, at(0, 0, -3), 160);
				StillHud.breath = 0.0F;
				StillHud.hurt(BodyPart.LEFT_LEG, 0.14F);
				StillHud.snap(BodyPart.LEFT_LEG);
				StillHud.hurt(BodyPart.HEAD, 0.3F);
				StillHud.crack(0);
				StillHud.drop(Math.min(StillHud.food, 3));
			}
			case LIFTS -> {
				StillActor.thread(true);
				StillClient.sound(MistinnSounds.STILL_THREAD, 1.0F, 0.85F);
				this.spell();
			}
			case SNAPS -> {
				StillClient.silence();
				StillActor.thread(false);
				StillClient.sound(MistinnSounds.STILL_SNAP, 1.0F, 1.0F);
				StillHud.bugsHome = 0;
				StillWorld.figures().clear();
			}
			case CAUGHT -> this.hit(MistinnSounds.STILL_FALLS, 0.6F, at(0, 4, 0), 30);
			case CAUGHT + 9, CAUGHT + 17 -> {
				BodyPart leg = t == CAUGHT + 9 ? BodyPart.LEFT_LEG : BodyPart.RIGHT_LEG;
				StillClient.sound(MistinnSounds.STILL_CRUSH, 1.0F, 0.8F);
				StillHud.lose(leg);
				StillHud.shake(9.0F);
			}
			default -> {
			}
		}
		if (t >= BREAKS) {
			StillHud.snapped = APART.at(t);
		}
	}

	/** One of the bugs goes out; the last never does here. */
	private void bug() {
		StillHud.bugsHome = Math.max(Math.min(1, StillHud.bugs), StillHud.bugsHome - 1);
	}

	/** They lie down on the salt under 3412, one by one, in the shape of a name. */
	private void spell() {
		StillWorld.figures().clear();
		List<Vec3> places = Letters.spell(this.name, StillClient.origin(), this.apart);
		for (int i = 0; i < places.size(); i++) {
			Figure figure = new Figure(places.get(i), 0.0F, i % 9 == 0, i);
			figure.arm = Track.chance(i) * 0.5F;
			figure.nod = -30.0F;
			figure.size = 1.35F;
			StillWorld.figures().add(figure);
		}
	}

	private void spilt(final Figure figure, final int t) {
		if (figure.seed >= 900 && t < LIFTS) {
			Vec3 o = StillClient.origin();
			float since = t - CUTS;
			figure.fallen = Track.ease(since / 9.0F);
			double floor = o.y + 0.1;
			figure.at = new Vec3(figure.at.x - 0.04 * Math.max(0.0F, 10.0F - since) / 10.0, Math.max(floor - Math.max(0.0F, since - 60.0F) * 0.03, figure.at.y - since * 0.05), figure.at.z);
		}
	}

	@Override
	StillClient.View view(final float t) {
		Vec3 o = StillClient.origin();
		Vec3 shake = new Vec3(this.rattle((int) (t * 2.0F)), this.rattle((int) (t * 2.0F) + 300), this.rattle((int) (t * 2.0F) + 600));
		if (t >= OVERHEAD && t < SNAPS) {
			// straight down past them, on what is written there
			double drift = (t - OVERHEAD) * 0.03;
			double low = this.high * 0.2;
			return new StillClient.View(o.add(0.0, this.high + drift, -low - 0.9).add(shake), o.add(0.0, 0.0, -low).add(shake));
		}
		Cut now = VIEWS.getFirst();
		int until = LENGTH;
		for (Cut each : VIEWS) {
			if (t >= each.from) {
				now = each;
				until = LENGTH;
			} else {
				until = Math.min(until, each.from);
			}
		}
		float along = Track.part(t, now.from, until);
		Vec3 eye = now.eye.lerp(now.eyeEnd, along);
		Vec3 look = now.look.lerp(now.lookEnd, Track.ease(along));
		if (now.follows) {
			Vec3 them = StillActor.at(t - (int) t).subtract(o);
			look = look.add(them);
			if (now.from >= 400) {
				eye = eye.add(them);
			} else {
				eye = eye.add(them.x, 0.0, 0.0);
			}
		}
		// a little low, so that what is looked at stands clear of the figure at the bottom of the picture
		return new StillClient.View(o.add(eye).add(shake), o.add(look.x, look.y - eye.distanceTo(look) * 0.16, look.z).add(shake));
	}

	private double rattle(final int beat) {
		return (Track.chance(beat) - 0.5) * this.shaken;
	}

	@Override
	void over(final GuiGraphicsExtractor g, final float t) {
		StillHud.draw(g, t - (int) t);
		this.pinch(g, t);
		StillText.line(g, "together", t, 24, 92);
		StillText.line(g, "stands", t, 352, 412);
		StillText.line(g, "not_moving", t, 470, 518);
		StillText.line(g, "left", t, 580, 646);
		StillText.line(g, "above", t, 820, 861);
		StillText.dark(g, Track.part(t, DARKENS, DARKENS + 8));
	}

	/** Not on the plain, and not on the figure's side of the glass either. */
	private void pinch(final GuiGraphicsExtractor g, final float t) {
		if (t < REACHES || t > TEARS + 30) {
			return;
		}
		float scale = Math.max(1.0F, g.guiHeight() / 300.0F);
		float[] wrist = StillHud.on(61, 58);
		float grown = StillHud.on(62, 58)[0] - wrist[0];
		float off = g.guiWidth() - wrist[0] + 60.0F * scale;
		if (t < PINCHES) {
			float left = 1.0F - Track.ease(Track.part(t, REACHES, PINCHES - 5));
			StillHands.PINCH_OPEN.draw(g, wrist[0] + off * left, wrist[1], scale);
			return;
		}
		float[] pulled = StillHud.pulled(BodyPart.RIGHT_ARM);
		StillHands.PINCH.draw(g, wrist[0] + pulled[0] * grown, wrist[1] + pulled[1] * grown, scale);
	}
}
