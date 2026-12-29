package life.shizune.mistinn.client.comrade;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import life.shizune.mistinn.client.anim.Clip;
import life.shizune.mistinn.client.path.ApostleRenderState;
import life.shizune.mistinn.comrade.ComradeArm;
import life.shizune.mistinn.comrade.ComradeMove;
import life.shizune.mistinn.comrade.ComradeWho;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * One of those who come along, as drawn: 3412's way of being posed, with what they do and how they stand told by their own
 * takes, and with that whatever is out of their hands at the moment and where in the air it is.
 */
public final class ComradeRenderState extends ApostleRenderState {
	/** What of a take is no weapon: the shield, an arrow, and the bare end of a line; below them are the arms they brought. */
	static final int SHIELD = 3;
	static final int ARROW = 4;
	static final int BARE = 5;
	private static final int MOST = 6;
	/** How near what goes to something is still to the hand, and how far on it is drawn out or in to where that is. */
	private static final float HAND = 1.2F;
	private static final float GOES = 3.0F;
	/** How far the bow is drawn before each picture of it, and what each is in the ticks of a hunter's own draw. */
	private static final float[] DRAWN = {0.2F, 0.5F, 0.85F};
	private static final float[] TICKS = {2.0F, 14.0F, 28.0F};
	private static final Map<String, Optional<Clip>> TAKES = new ConcurrentHashMap<>();

	/** Something out of the hand, in the ground space they stand in: what it is, where, how it is turned, and whether a line runs to it. */
	static final class Loose {
		final int what;
		final Vector3f at = new Vector3f();
		final Quaternionf turned = new Quaternionf();
		boolean silk;
		final ItemStackRenderState item = new ItemStackRenderState();

		Loose(final int what) {
			this.what = what;
		}
	}

	public ComradeWho who = ComradeWho.APOSTLE;
	public ComradeArm arm = ComradeArm.LONGSWORD;
	public @Nullable ComradeMove act;
	/** Whoever has the other end of their line, or null for nobody. */
	public @Nullable Vec3 hauled;
	/** How far off what they are at is. */
	public float far;
	/** Which of what they brought is in the hand, -1 for none; and whether the shield is on the arm. */
	int held;
	boolean shielded;
	final List<Loose> loose = new ArrayList<>();
	/** Whether an arrow is on the string, and how far that is drawn, 0 to 1. */
	boolean nocked;
	float drawn;
	/** Whether the long sword is one of the things in the air. */
	boolean out;

	private static @Nullable Clip take(final String name) {
		return TAKES.computeIfAbsent(name, each -> Optional.ofNullable(Clip.find("comrade/" + each))).orElse(null);
	}

	@Override
	protected @Nullable Clip stance() {
		Clip own = take("ready_" + this.arm.id + "_" + this.who.id);
		return own != null ? own : take("ready_" + this.arm.id);
	}

	@Override
	protected @Nullable Enum<?> doing() {
		return this.act;
	}

	@Override
	protected @Nullable Clip doingIt() {
		return this.act == null ? null : TAKES.computeIfAbsent(this.act.clip(this.who), each -> Optional.ofNullable(Clip.find(each))).orElse(null);
	}

	@Override
	protected float lasts() {
		Clip clip = this.doingIt();
		return clip == null ? 1.0F : clip.number("length", 1.0F);
	}

	@Override
	protected boolean told() {
		return false;
	}

	@Override
	protected float shows() {
		return this.act == null ? 1.0F : this.act.kind == ComradeMove.Kind.DOWN || this.act.kind == ComradeMove.Kind.TEND ? 0.0F : 0.3F;
	}

	@Override
	public boolean home() {
		return !this.out && super.home();
	}

	/** What the take has to say of anything but the body, at this moment of it. */
	void tells() {
		this.loose.clear();
		this.take = null;
		this.held = 0;
		this.shielded = this.arm == ComradeArm.SHIELD;
		this.nocked = false;
		this.drawn = 0.0F;
		this.out = false;
		Clip clip = this.doingIt();
		if (clip == null || this.act == null) {
			return;
		}
		if (this.act == ComradeMove.DOWN && this.moveTicks >= this.lasts()) {
			// down for as long as it takes, breathing
			this.take = take("down_hold");
			if (this.take != null) {
				float round = this.take.number("length", 60.0F);
				this.takeAt = (this.moveTicks - this.lasts()) % round / round;
			}
			return;
		}
		float p = Mth.clamp(this.moveTicks / this.lasts(), 0.0F, 1.0F);
		this.held = clip.has("hold.item") ? Mth.floor(clip.at("hold.item", p) + 0.01F) : 0;
		this.shielded &= !clip.has("hold.off") || clip.at("hold.off", p) > 0.5F;
		this.nocked = clip.has("bow.arrow") && clip.at("bow.arrow", p) > 0.5F;
		this.drawn = clip.at("bow.draw", p);
		for (int i = 0; i < MOST; i++) {
			String prop = "prop" + i;
			if (clip.has(prop + ".on") && clip.at(prop + ".on", p) > 0.5F) {
				this.loose.add(this.laid(clip, prop, p));
			}
		}
	}

	private Loose laid(final Clip clip, final String prop, final float p) {
		Loose one = new Loose((int) clip.number(prop + "_item", 0.0F));
		one.at.set(clip.at(prop + ".x", p), clip.at(prop + ".y", p), clip.at(prop + ".z", p));
		one.turned.set(clip.at(prop + ".qx", p), clip.at(prop + ".qy", p), clip.at(prop + ".qz", p), clip.at(prop + ".qw", p)).normalize();
		one.silk = clip.at(prop + ".silk", p) > 0.5F;
		this.out |= one.what < SHIELD && this.brought(one.what) == ComradeArm.LONGSWORD;
		if (this.act != null && this.act.nominal() > 0.0 && this.far > 0.0F) {
			// thrown at something nearer or further than it was composed for
			float drawnOut = this.far / (float) this.act.nominal();
			float gone = clip.at("way.z", p);
			float there = one.at.z + gone;
			float on = Mth.clamp((there - HAND) / GOES, 0.0F, 1.0F);
			on = on * on * (3.0F - 2.0F * on);
			one.at.z = there * (1.0F + (drawnOut - 1.0F) * on) - gone * (this.act == ComradeMove.PIN_SHADOW ? drawnOut : 1.0F);
		}
		return one;
	}

	/** Which arm that is, of those they had when they began. */
	ComradeArm brought(final int place) {
		return this.hands[Mth.clamp(place, 0, this.hands.length - 1)];
	}

	final ComradeArm[] hands = {ComradeArm.LONGSWORD, ComradeArm.LONGSWORD, ComradeArm.LONGSWORD};

	/** The bow's picture, told in the ticks of a hunter's own draw. */
	float ticks() {
		float ticks = 0.0F;
		for (int i = 0; i < DRAWN.length; i++) {
			ticks = this.drawn >= DRAWN[i] ? TICKS[i] : ticks;
		}
		return ticks;
	}
}
