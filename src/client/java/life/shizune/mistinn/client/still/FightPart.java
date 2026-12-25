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
	private static final int LENGTH = 928;

	private static final int SLAMS = 110;
	private static final int CUTS = 174;
	/** One after another they come up, this long from the first to the last, and each is up for so long before it reaches. */
	private static final int COME_UP = 24;
	private static final int PUT_OUT = 38;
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
	private static final int MET = 744;
	private static final int BREAKS = 749;
	private static final int LIFTS = 776;
	private static final int SNAPS = 862;
	private static final int CAUGHT = 885;
	private static final int DARKENS = 910;

	/** Everything 3412 and the hand do, and the hand getting up before it. */
	private static final StillTake TAKE = StillTake.of("fight");
	private static final StillTake RISE = StillTake.of("rise");
	private static final Track APART = Track.of(BREAKS, 0, 771, 1);

	/** What the eye has to do with 3412: nothing, or it keeps beside them, or stands and turns after them, or goes after them. */
	private enum Way {
		STANDS, FOLLOWS, WATCHES, CHASES
	}

	/** One view: from which tick, where the eye is at its start and its end, what it is on, and how it goes with 3412. */
	private record Cut(int from, Vec3 eye, Vec3 eyeEnd, Vec3 look, Vec3 lookEnd, Way way) {
	}

	private static final List<Cut> VIEWS = List.of(
		new Cut(0, at(1.5, 1.2, -4.6), at(1.4, 1.1, -4.2), at(0, 5, 10), at(0, 6.2, 10), Way.STANDS),
		new Cut(29, at(2.5, 1.0, 2.0), at(2.1, 1.1, 1.8), at(0.1, 1.0, 0), at(0, 1.25, 0), Way.STANDS),
		new Cut(62, at(1.7, 0.9, -4.0), at(1.4, 0.8, -3.6), at(0, 5.6, 8), at(0, 6.6, 7), Way.STANDS),
		new Cut(92, at(-11.6, 1.5, -6.4), at(-11.0, 1.2, -6.4), at(-3.4, 3.2, 0), at(-5.0, 1.5, -1.6), Way.STANDS),
		new Cut(127, at(-6.2, 1.5, -8.4), at(-5.6, 1.1, -7.8), at(-4.0, 1.5, -3.6), at(-3.5, 1.4, -3.6), Way.STANDS),
		new Cut(156, at(-7.4, 0.9, -8.8), at(-6.7, 0.8, -8.2), at(-4.0, 2.7, -3.6), at(-3.8, 1.5, -3.6), Way.STANDS),
		new Cut(182, at(-6.0, 1.3, -9.4), at(-4.6, 1.2, -9.0), at(-0.8, 5.6, 8), at(-0.6, 6.0, 9), Way.STANDS),
		new Cut(250, at(0.9, 1.6, -9.2), at(0.5, 1.4, -8.8), at(-1.6, 5.0, 4), at(-1.7, 2.6, 0), Way.STANDS),
		new Cut(288, at(3.0, 1.0, -6.4), at(2.7, 0.9, -6.2), at(-1.7, 1.5, -3.6), at(-1.7, 1.6, -3.4), Way.STANDS),
		new Cut(301, at(4.6, 2.0, -14.5), at(2.8, 1.3, -17), at(0, 1, 0), at(0, 0.8, 0), Way.FOLLOWS),
		new Cut(346, at(1.7, 0.7, -17.4), at(1.4, 1.0, -17.6), at(0, 0.7, 0), at(0, 1.25, 0), Way.FOLLOWS),
		new Cut(400, at(1.7, 1.6, -4.4), at(1.5, 1.4, -3.9), at(0, 2.8, 6), at(0, 2.2, 6), Way.FOLLOWS),
		new Cut(443, at(-4.3, 0.5, -14.6), at(-4.5, 0.7, -11.0), at(0, 0.8, 0.5), at(0, 0.8, 1.2), Way.WATCHES),
		new Cut(464, at(-2.5, 1.2, -2.6), at(-2.3, 1.0, -2.2), at(0, 1.8, 0.4), at(0, 1.9, 0.4), Way.FOLLOWS),
		new Cut(490, at(2.9, 0.6, 1.5), at(2.6, 0.4, 1.4), at(-0.3, 1.2, 0), at(-0.3, 1.5, 0), Way.FOLLOWS),
		new Cut(TEARS + 1, at(1.6, 1.1, 3.9), at(1.3, 0.9, 3.0), at(0, 1, 0), at(0, 0.9, 0), Way.FOLLOWS),
		new Cut(602, at(-2.1, 1.0, 2.5), at(-2.3, 1.0, 2.9), at(0.3, 0.9, 0.2), at(0.2, 1.2, 0.2), Way.FOLLOWS),
		new Cut(646, at(-3.2, 0.4, -6.6), at(-4.6, 0.5, -6.2), at(0, 0.9, 0.3), at(0, 0.9, 0), Way.WATCHES),
		new Cut(657, at(-0.5, 1.5, -1.5), at(1.4, 1.5, 2.2), at(0, 0.9, 0), at(0, 0.9, 0), Way.CHASES),
		new Cut(676, at(3.2, 9.6, -6.0), at(1.8, 3.0, -4.9), at(0, 0.9, 0), at(0, 0.7, 0), Way.WATCHES),
		new Cut(CUTS_AGAIN, at(3.4, 0.7, -3.4), at(3.0, 0.8, -3.0), at(-0.4, 2.1, 0.4), at(-0.5, 1.0, 0.4), Way.STANDS),
		new Cut(709, at(-3.4, 1.5, -2.6), at(-3.7, 1.2, -3.1), at(0.6, 1.3, 0.8), at(0.4, 1.9, 0.8), Way.STANDS),
		new Cut(738, at(4.3, 0.8, -4.0), at(4.0, 0.7, -3.8), at(0.3, 2.2, 0.6), at(0.2, 1.4, -0.4), Way.STANDS),
		new Cut(751, at(-4.6, 1.5, -12.6), at(-3.6, 0.9, -13.0), at(-0.2, 1.3, -6), at(0, 0.8, -9.8), Way.STANDS),
		new Cut(LIFTS - 4, at(3.0, 0.8, -13.0), at(2.6, 0.7, -12.8), at(0, 1.2, -10), at(0, 3.6, -9.6), Way.STANDS),
		new Cut(LIFTS + 4, at(1.1, 2.6, -2.0), at(2.0, 8.4, -3.2), at(0, 0.8, 0), at(0, 0.6, 0), Way.CHASES),
		new Cut(SNAPS, at(1.5, 2.9, -1.9), at(1.2, 3.4, -1.6), at(0, 0.4, 0), at(0, -0.4, 0), Way.FOLLOWS),
		new Cut(879, at(2.1, 7.0, -7.6), at(1.4, 6.0, -6.2), at(-0.5, 4.6, -0.6), at(-0.4, 3.9, -0.6), Way.STANDS));
	/** No nearer to them than this, whichever way they turn. */
	private static final double NEAREST = 3.5;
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
		StillActor.enter(mc, TAKE);
		StillWorld.hand(partial -> StillWorld.held(TAKE.at(StillClient.time(partial))));
		StillClient.sound(MistinnSounds.STILL_FIGHT, 0.85F, 1.0F);
	}

	@Override
	void end(final Minecraft mc) {
		StillClient.silence();
		StillWorld.clear(mc);
	}

	/** The hand getting up out of the salt, before the fight. */
	static StillWorld.Hand rising(final float t) {
		return StillWorld.held(RISE.at(t));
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
		StillActor.step(t, gone);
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
			case SLAMS -> {
				this.hit(MistinnSounds.STILL_SLAM, 1.0F, at(0, 0, 0), 160);
				StillHud.drop(Math.max(0, StillHud.food - 2));
			}
			case 140, 146, 153, 202 -> {
				StillClient.sound(MistinnSounds.STILL_CUT, 0.8F, 1.0F + (t - 140) * 0.01F);
				if (t < 160) {
					StillWorld.dust(o.add(-2.4, 1.3, -3.7), 24, 0.5, 0.2);
				}
				StillHud.breath = Math.max(0.0F, StillHud.breath - 0.09F);
			}
			case CUTS -> {
				this.hit(MistinnSounds.STILL_SEVER, 0.6F, at(-2.2, 1.0, -4), 90);
				// it was made of them, and comes apart into them
				for (int i = 0; i < 7; i++) {
					Vec3 from = o.add(-2.6 + (Track.chance(i) - 0.5) * 1.0, 0.7 + Track.chance(i + 9) * 0.8, -3.9 - i * 0.4);
					StillWorld.figures().add(new Figure(from, Track.chance(i + 20) * 360.0F, i % 3 == 0, 900 + i).in(i % 2 == 0 ? Motion.DROP : Motion.FALL, 4.0F));
				}
			}
			case 184 -> StillClient.sound(MistinnSounds.STILL_MOAN, 1.0F, 1.0F);
			case REGROWS -> StillClient.sound(MistinnSounds.STILL_GROW, 1.0F, 1.0F);
			case FLICKS -> {
				// it is cut as it comes, and comes all the same
				StillClient.sound(MistinnSounds.STILL_CUT, 1.0F, 0.86F);
				this.hit(MistinnSounds.STILL_SLAM, 1.0F, at(-2, 1, -4), 60);
				StillHud.hurt(BodyPart.TORSO, 0.34F);
				StillHud.hurt(BodyPart.HEAD, 0.62F);
				StillHud.crack(StillHud.armour / 3);
				StillHud.breath = Math.min(StillHud.breath, 0.3F);
			}
			case LANDS -> {
				this.hit(MistinnSounds.STILL_FALLS, 0.5F, at(-1.6, 0, -17.6), 50);
				StillHud.hurt(BodyPart.LEFT_ARM, 0.6F);
			}
			default -> {
			}
		}
	}

	/** Something that is not there with them has hold of the picture. */
	private void taken(final int t) {
		if (t == 445) {
			StillClient.sound(MistinnSounds.STILL_THREAD, 0.9F, 1.1F);
		} else if (t == 450) {
			this.torn(StillClient.origin().add(-1.8, 0.1, -16.6));
			StillClient.sound(MistinnSounds.STILL_SWEEP, 0.6F, 1.5F);
		} else if (t == REACHES) {
			StillClient.sound(MistinnSounds.STILL_REACH, 0.8F, 0.8F);
		} else if (t == PINCHES) {
			StillClient.sound(MistinnSounds.STILL_KEY, 1.0F, 0.4F);
			StillHud.shake(4.0F);
		} else if (t == 471 || t == 499) {
			StillClient.sound(MistinnSounds.STILL_STRAIN, 0.9F, t == 471 ? 1.0F : 1.15F);
		} else if (t == TEARS) {
			StillClient.silence();
			StillClient.sound(MistinnSounds.STILL_TEAR, 1.0F, 1.0F);
			StillHud.shake(16.0F);
			StillWorld.dust(StillActor.at(1.0F).add(-0.5, 1.5, 0.0), 60, 0.4, 0.25);
			StillHud.hurt(BodyPart.TORSO, 0.2F);
		} else if (t == SCREAMS) {
			StillClient.sound(MistinnSounds.STILL_SCREAM, 1.0F, 1.0F);
			StillClient.sound(MistinnSounds.STILL_FIGHT, 0.85F, 0.94F);
			this.shaken = 0.8F;
			StillHud.shake(10.0F);
		} else if (t == TAKES_UP) {
			StillClient.sound(MistinnSounds.STILL_BLADE, 0.8F, 1.0F);
		}
		if (t == TEARS + 26) {
			StillHud.lose(BodyPart.RIGHT_ARM);
		}
	}

	/** The arm of the figure goes where the fingers take it, just as the one on the plain does. */
	private static void pulled(final float t) {
		if (t < PINCHES || t >= TEARS + 26) {
			return;
		}
		if (t < TEARS) {
			float pull = TAKE.at(t).value("pinch.pull");
			float tremble = (Track.chance((int) (t * 1.6F)) - 0.5F) * Math.min(1.0F, pull * 0.14F);
			StillHud.pull(BodyPart.RIGHT_ARM, pull + tremble, -pull * 0.6F - tremble * 0.5F);
		} else {
			// it gives, all at once, and is drawn back with whatever has it
			float off = t - TEARS;
			StillHud.pull(BodyPart.RIGHT_ARM, 16.4F + 9.0F * Track.ease(off / 2.5F) + off * off * 1.1F, -9.8F - 3.0F * Track.ease(off / 2.5F) - off * 0.9F);
		}
	}

	private void last(final int t) {
		Vec3 o = StillClient.origin();
		switch (t) {
			case 650 -> {
				StillClient.sound(MistinnSounds.STILL_THREAD, 0.9F, 1.15F);
				this.bug();
			}
			case 653 -> this.torn(o.add(-1.5, 0.1, -8.6));
			case 658 -> StillClient.sound(MistinnSounds.STILL_SWEEP, 0.6F, 1.5F);
			// let go of at the top: a breath, and down
			case 683 -> StillClient.sound(MistinnSounds.STILL_SNAP, 0.7F, 1.3F);
			case 686 -> StillClient.sound(MistinnSounds.STILL_SWEEP, 0.7F, 1.7F);
			case SWEEPS -> this.hit(MistinnSounds.STILL_SWEEP, 0.4F, at(0, 0, 2), 70);
			case CUTS_AGAIN, 700, 706, 716, 722 -> {
				StillClient.sound(MistinnSounds.STILL_CUT, 0.9F, 0.94F);
				StillWorld.dust(o.add(0.2, 1.3, 1.3), 26, 0.5, 0.2);
				StillHud.breath = Math.max(0.02F, StillHud.breath - 0.07F);
				if (t == CUTS_AGAIN) {
					// all the way from the top is in the first of them
					this.hit(MistinnSounds.STILL_SLAM, 0.6F, at(0, 0, -0.4), 90);
				}
				if (t == CUTS_AGAIN || t == 706) {
					this.bug();
				}
			}
			case MET -> {
				// it is held up, on one arm and one blade, for as long as there is breath to
				this.hit(MistinnSounds.STILL_SLAM, 0.7F, at(0.4, 0, 0.4), 70);
				StillClient.sound(MistinnSounds.STILL_STRAIN, 1.0F, 1.1F);
				StillHud.breath = 0.04F;
			}
			case BREAKS -> {
				this.hit(MistinnSounds.STILL_SLAM, 1.0F, at(0, 0, 0), 160);
				StillClient.sound(MistinnSounds.STILL_BONE, 1.0F, 0.8F);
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
				this.torn(o.add(0.0, 0.1, -10.0));
				this.spell();
			}
			case LIFTS + 3, LIFTS + 13 -> StillClient.sound(MistinnSounds.STILL_SWEEP, 0.7F, t == LIFTS + 3 ? 1.35F : 1.6F);
			case 787, 796 -> {
				// at the thread, over the shoulder: it does not part for them
				StillClient.sound(MistinnSounds.STILL_CUT, 0.7F, 1.2F);
				StillHud.shake(2.0F);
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

	/** The line goes tight, and they are off the ground before the salt they stood on is down. */
	private void torn(final Vec3 from) {
		this.shaken = Math.max(this.shaken, 0.45F);
		StillHud.shake(4.0F);
		StillWorld.dust(from, 90, 1.1, 0.4);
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
			figure.size = 1.35F;
			// they come up where they are wanted, one after another, and after a while one after another put out their hands
			StillWorld.figures().add(figure.in(Motion.RISE, -2.0F - i * (float) COME_UP / places.size()));
		}
	}

	private void spilt(final Figure figure, final int t) {
		if (figure.seed < 900) {
			if (t == LIFTS + PUT_OUT + figure.seed * COME_UP / StillWorld.figures().size() + (int) (Track.chance(figure.seed) * 8.0F)) {
				figure.begin(Motion.REACH, 5);
			}
			return;
		}
		double floor = StillClient.origin().y;
		float since = t - CUTS;
		// they drop as they are, and by and by the salt has them
		double drops = Math.max(floor, figure.at.y - since * 0.05);
		figure.at = new Vec3(figure.at.x - 0.05 * Math.max(0.0F, 10.0F - since) / 10.0, since > 60.0F ? floor - (since - 60.0F) * 0.03 : drops, figure.at.z);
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
		if (now.way == Way.WATCHES || now.way == Way.CHASES) {
			return this.after(t, now.way, eye, look, shake);
		}
		if (now.way == Way.FOLLOWS) {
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

	/** Turned after them, or on their own way behind them, late at every turn; and the faster they go, the wider it opens. */
	private StillClient.View after(final float t, final Way way, final Vec3 eye, final Vec3 look, final Vec3 shake) {
		Vec3 from = way == Way.WATCHES ? StillClient.origin() : Vec3.ZERO;
		for (int i = 0; way == Way.CHASES && i < 4; i++) {
			from = from.add(TAKE.at(t - 0.6F - i * 0.6F).place("path").scale(0.25));
		}
		float rush = StillRush.rush(TAKE, t);
		Vec3 trembles = shake.add(new Vec3(this.sway(t, 0), this.sway(t, 40), this.sway(t, 80)).scale(rush * 0.06));
		Vec3 on = TAKE.at(t - 0.4F).place("path").add(look);
		Vec3 back = from.add(eye).subtract(on);
		if (back.length() < NEAREST) {
			back = back.normalize().scale(NEAREST);
		}
		Vec3 stands = on.add(back).add(trembles);
		on = on.subtract(0.0, back.length() * 0.16, 0.0);
		return new StillClient.View(stands, on.add(trembles), StillClient.LENS + (way == Way.CHASES ? 22.0F : 8.0F) * rush);
	}

	/** A tremble that runs on without a jump. */
	private double sway(final float t, final int which) {
		return Math.sin(t * 2.3 + which) * 0.6 + Math.sin(t * 3.7 + which * 1.7) * 0.4;
	}

	private double rattle(final int beat) {
		return (Track.chance(beat) - 0.5) * this.shaken;
	}

	@Override
	void over(final GuiGraphicsExtractor g, final float t) {
		pulled(t);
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
			// most of the way at once, and then it takes its time over the last of it
			float left = 1.0F - 0.88F * Track.ease(Track.part(t, REACHES, PINCHES - 13)) - 0.12F * Track.ease(Track.part(t, PINCHES - 9, PINCHES - 2));
			float which = t < PINCHES - 12 ? 2.0F : t < PINCHES - 4 ? 2.9F - (t - PINCHES + 12) * 0.6F : (t - PINCHES + 4) * 1.4F;
			StillHands.PINCH_OPEN.draw(g, which, wrist[0] + off * left, wrist[1] - 34.0F * scale * left * left, scale);
			return;
		}
		float[] pulled = StillHud.pulled(BodyPart.RIGHT_ARM);
		// the harder it pulls, the harder it holds; and what it has is let hang once it has it
		float hard = t < TEARS ? pulled[0] * 0.24F : 3.0F - (t - TEARS) * 0.4F;
		StillHands.PINCH.draw(g, hard, wrist[0] + pulled[0] * grown, wrist[1] + pulled[1] * grown, scale);
	}
}
