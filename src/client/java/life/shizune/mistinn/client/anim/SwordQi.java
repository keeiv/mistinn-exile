package life.shizune.mistinn.client.anim;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.path.RustApostle;
import life.shizune.mistinn.weapon.HeavyService;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.fabricmc.fabric.api.client.rendering.v1.FabricRenderState;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import life.shizune.mistinn.weapon.HeavyNumbers;

/**
 * 劍氣: every swing leaves a cut of pixel light in the air at its contact, turned to the blow's direction, whoever swings it. A blow that
 * sweeps, level or on a slant, leaves the very arc the game's own sword does, in the branch's colour; a chop straight down
 * and a thrust's line have sprites of their own ({@code textures/effect/qi_*.png}). Heavy blows leave bigger, brighter ones
 * (a full charge adds a white core). All the sprites are white and grey and tinted here.
 */
public final class SwordQi {
	private static final RenderStateDataKey<List<Cut>> CUTS = RenderStateDataKey.create(() -> "Mistinn sword qi");
	private static final RenderType ARC = RenderTypes.entityTranslucentEmissive(Mistinn.id("textures/effect/qi_arc.png"));
	/** The game's own sweep of a sword, a texture to a frame. */
	private static final List<RenderType> SWEEP = IntStream.range(0, 8)
		.mapToObj(i -> RenderTypes.entityTranslucentEmissive(Identifier.withDefaultNamespace("textures/particle/sweep_" + i + ".png"))).toList();
	private static final RenderType LINE = RenderTypes.entityTranslucentEmissive(Mistinn.id("textures/effect/qi_thrust.png"));
	private static final Vec3 UP = new Vec3(0.0, 1.0, 0.0);
	/** Frames in each sprite sheet, and how many ticks a cut lasts. */
	public static final int FRAMES = 8;
	public static final float LIGHT_TICKS = 6.0F;
	public static final float HEAVY_TICKS = 8.0F;

	/**
	 * How a branch's cut is laid: {@code roll} turns the sprite in the view plane (degrees, the cut
	 * travelling from the sprite's right end to its left), {@code drop} lowers it, {@code width}
	 * and {@code height} in blocks, {@code line} for a thrust.
	 */
	public record Lay(float roll, double drop, double width, double height, boolean line, int color) {
		/** Whether it goes across more than it goes up or down: anything but a thrust or a chop. */
		public boolean sweeps() {
			return !this.line && Math.abs(Math.cos(Math.toRadians(this.roll))) >= 0.5;
		}

		/** The same, a sweep in the colour of {@code style}'s own; a thrust and a chop keep theirs. */
		Lay tinted(final WeaponStyle style) {
			return this.sweeps() ? new Lay(this.roll, this.drop, this.width, this.height, false, style.cutColor()) : this;
		}
	}

	/** One cut to draw this frame: where, which way, which frame of the sheet. */
	public record Cut(Vec3 centre, Vec3 across, Vec3 up, int frame, int color, Shape shape) {
	}

	/** Which sprite a cut is drawn with. */
	public enum Shape {
		CHOP, SWEEP, LINE
	}

	/** How far up a body a sweep is seen from outside, as a share of its height. */
	private static final double CHEST = 0.66;

	/** Whoever is looking: from where, which way right and up are for them, and the body whose own eyes it is through, if any. */
	record Eye(Vec3 at, Vec3 right, Vec3 up, @Nullable Entity own) {
		static Eye of(final Camera camera, final Entity viewer) {
			return new Eye(camera.position(), new Vec3(camera.leftVector()).scale(-1.0), new Vec3(camera.upVector()), camera.isDetached() ? null : viewer);
		}

		boolean outside(final Entity entity) {
			return entity != this.own;
		}
	}

	/** For the effect sheet test only: when 0 or more, every cut is drawn frozen at this share of its life. */
	public static float preview = -1.0F;

	private SwordQi() {
	}

	/** A branch's cut laid the way the clip's own cut {@code cut} goes ({@code cut<n>_roll}, {@code _drop}, {@code _line}). */
	public static Lay lay(final WeaponStyle style, final boolean heavy, final Clip clip, final int cut) {
		Lay plain = lay(style, heavy);
		String name = "cut" + Math.min(cut, Math.max(0, (int) clip.number("cuts", 1.0F) - 1));
		boolean line = clip.flag(name + "_line");
		// a branch that stabs once in its chain cuts the air as a thrust does then, and one that thrusts sweeps
		double width = line && !plain.line() ? plain.width() * 1.1 : !line && plain.line() ? plain.width() * 0.9 : plain.width();
		double height = line && !plain.line() ? plain.height() * 0.4 : !line && plain.line() ? plain.height() * 2.2 : plain.height();
		return new Lay(clip.number(name + "_roll", plain.roll()), clip.number(name + "_drop", (float) plain.drop()), width, height, line, plain.color()).tinted(style);
	}

	private static Lay lay(final WeaponStyle style, final boolean heavy) {
		return switch (style) {
			case SLASH -> new Lay(35.0F, 0.15, heavy ? 3.4 : 2.2, heavy ? 1.7 : 1.1, false, 0xDEC38C);
			case CLEAVE -> new Lay(90.0F, 0.1, heavy ? 3.6 : 2.4, heavy ? 1.6 : 1.1, false, 0xF1AA62);
			case THRUST -> new Lay(0.0F, 0.35, heavy ? 3.8 : 2.6, heavy ? 0.75 : 0.5, true, 0xABDED6);
			case FLURRY -> new Lay(30.0F, 0.15, heavy ? 2.8 : 1.8, heavy ? 1.4 : 0.9, false, 0xECD9AF);
			case SMASH -> new Lay(0.0F, 0.25, heavy ? 4.4 : 2.9, heavy ? 1.8 : 1.2, false, 0xCC8A53);
			case DRAW -> new Lay(35.0F, 0.15, heavy ? 4.4 : 2.9, heavy ? 1.8 : 1.2, false, 0xC9DCEB);
			case REAP -> heavy ? new Lay(0.0F, 0.65, 4.6, 1.6, false, 0xC9D7B2) : new Lay(205.0F, 0.2, 2.5, 1.2, false, 0xC9D7B2);
		};
	}

	public static void extract(final LevelExtractionContext context) {
		FabricRenderState frame = (FabricRenderState) context.levelState();
		net.minecraft.client.player.LocalPlayer viewer = Minecraft.getInstance().player;
		if (viewer == null) {
			frame.setData(CUTS, List.of());
			return;
		}
		float partial = context.deltaTracker().getGameTimeDeltaPartialTick(false);
		List<Cut> cuts = new ArrayList<>();
		Eye eye = Eye.of(context.camera(), viewer);
		for (Entity entity : context.level().entitiesForRendering()) {
			// the apostle's moves send what they leave in the air themselves
			if (!(entity instanceof LivingEntity hunter) || entity instanceof RustApostle || WeaponStyle.of(hunter.getMainHandItem()) == null
				|| hunter.isInvisibleTo(viewer) || hunter.distanceToSqr(eye.at()) > 1024.0) {
				continue;
			}
			int side = hunter.getMainArm() == HumanoidArm.RIGHT ? 1 : -1;
			HeavyClient.Pose heavy = HeavyClient.sample(hunter, partial);
			if (heavy != null && heavy.flow() != null) {
				FlowArcs.add(cuts, eye, hunter, partial, heavy.flow(), side);
				continue;
			}
			if (heavy != null && heavy.phase() == HeavyClient.Phase.STRIKE) {
				int strike = HeavyClient.strikeTicks(heavy.style());
				float since = heavy.progress() * strike - HeavyNumbers.shape(heavy.style(), null).landTicks() + 1.0F;
				addHeavy(cuts, eye, hunter, partial, heavy.style(), side, since, heavy.charge());
				continue;
			}
			Blow swing = SwingChain.sample(hunter, partial);
			WeaponStyle style = swing == null ? null : SwingChain.style(hunter);
			if (style == null) {
				continue;
			}
			for (int cut = 0; cut < (int) swing.clip().number("cuts", 1.0F); cut++) {
				float since = swing.tick() - swing.clip().number("cut" + cut + "_at", 0.0F) + 1.0F;
				add(cuts, eye, hunter, partial, lay(style, false, swing.clip(), cut), false, cut, swing.side(), since / LIGHT_TICKS, 0xFF);
			}
		}
		frame.setData(CUTS, cuts);
	}

	private static void addHeavy(final List<Cut> cuts, final Eye eye, final LivingEntity hunter, final float partial, final WeaponStyle style,
		final int side, final float since, final float charge) {
		Clip clip = HeavyClient.strikeClip(style);
		add(cuts, eye, hunter, partial, lay(style, true, clip, 0), true, 0, side, since / HEAVY_TICKS, 0xFF);
		if (style == WeaponStyle.FLURRY) {
			add(cuts, eye, hunter, partial, lay(style, true, clip, 1), true, 1, side, (since - HeavyService.FLURRY_GAP) / HEAVY_TICKS, 0xFF);
		}
		if (style == WeaponStyle.CLEAVE) {
			// the chop meets the ground and a level wave runs out from it
			add(cuts, eye, hunter, partial, lay(WeaponStyle.SMASH, true).tinted(WeaponStyle.SMASH), true, 0, side, (since - 1.0F) / HEAVY_TICKS, 0xFF);
		}
		if (charge >= 0.999F) {
			add(cuts, eye, hunter, partial, lay(style, true, clip, 0), true, -1, side, since / HEAVY_TICKS, 0xFFFFFF);
		}
	}

	/**
	 * Adds one cut {@code life} of the way through (0..1). {@code cut} 1 is the second of two;
	 * -1 is a full charge's white core, drawn smaller over the first.
	 */
	static void add(final List<Cut> cuts, final Eye eye, final LivingEntity hunter, final float partial, final Lay lay,
		final boolean heavy, final int cut, final int side, final float life, final int tint) {
		float at = preview >= 0.0F ? preview : life;
		if (at < 0.0F || at >= 1.0F) {
			return;
		}
		Vec3 forward = hunter.getViewVector(partial);
		Vec3 right = forward.cross(UP);
		right = right.lengthSqr() < 1.0E-6 ? Vec3.directionFromRotation(0.0F, hunter.getYRot(partial) + 90.0F) : right.normalize();
		Vec3 up = right.cross(forward).normalize();
		Vec3 from = hunter.getEyePosition(partial);
		double scale = cut < 0 ? 0.6 : 1.0;
		int color = cut < 0 ? 0xFFFFFF : (tint == 0xFF ? lay.color() : tint);
		int frame = Math.min(FRAMES - 1, (int) (at * FRAMES));
		if (lay.line()) {
			// a thrust: the streak runs out along the look from below and to the weapon side of the eye,
			// its face turned to the eye so it reads as a line driven forward, tip away from the hunter
			Vec3 aside = right.scale(0.28 * side).add(up.scale(-lay.drop()));
			Vec3 centre = from.add(aside).add(forward.scale(0.6 + lay.width() / 2.0));
			Vec3 across = forward.cross(aside).normalize();
			cuts.add(new Cut(centre, forward.scale(lay.width() * scale / 2.0), across.scale(lay.height() * scale / 2.0), frame, color, Shape.LINE));
			return;
		}
		double distance = heavy ? 1.6 : 1.25;
		double roll = Math.toRadians(lay.roll());
		if (lay.sweeps()) {
			// turned to whoever is looking, as the game's own is, and the other way about when seen from in front
			boolean before = right.dot(eye.right()) < 0.0;
			right = before ? eye.right().scale(-1.0) : eye.right();
			up = eye.up();
			from = eye.outside(hunter) ? hunter.getPosition(partial).add(0.0, hunter.getBbHeight() * CHEST, 0.0) : from;
		}
		// the sprite's right end is where the cut starts; mirrored for a left-handed blow
		Vec3 across = right.scale(Math.cos(roll) * side).add(up.scale(Math.sin(roll)));
		Vec3 sprUp = right.scale(-Math.sin(roll) * side).add(up.scale(Math.cos(roll)));
		if (lay.sweeps() && Math.cos(roll) < 0.0) {
			// one going back the other way is the same arc mirrored, not stood on its head
			sprUp = sprUp.scale(-1.0);
		}
		Vec3 centre = from.add(forward.scale(distance)).add(up.scale(-lay.drop()));
		// the game's sweep is square, with the arc across the middle of it
		double tall = lay.sweeps() ? lay.width() : lay.height();
		cuts.add(new Cut(centre, across.scale(lay.width() * scale / 2.0), sprUp.scale(tall * scale / 2.0), frame, color, lay.sweeps() ? Shape.SWEEP : Shape.CHOP));
	}

	public static void submit(final LevelRenderContext context) {
		List<Cut> cuts = ((FabricRenderState) context.levelState()).getData(CUTS);
		if (cuts == null || cuts.isEmpty()) {
			return;
		}
		Vec3 camera = context.levelState().cameraRenderState.pos;
		submit(context, camera, ARC, cuts.stream().filter(cut -> cut.shape() == Shape.CHOP).toList());
		submit(context, camera, LINE, cuts.stream().filter(cut -> cut.shape() == Shape.LINE).toList());
		for (int i = 0; i < SWEEP.size(); i++) {
			int frame = i;
			submit(context, camera, SWEEP.get(i), cuts.stream().filter(cut -> cut.shape() == Shape.SWEEP && cut.frame() == frame).toList());
		}
	}

	/** A cut that is nobody's swing: one a scene lays where it wants it. */
	public static void one(final LevelRenderContext context, final Cut cut) {
		submit(context, context.levelState().cameraRenderState.pos, cut.shape() == Shape.SWEEP ? SWEEP.get(cut.frame()) : cut.shape() == Shape.LINE ? LINE : ARC, List.of(cut));
	}

	private static void submit(final LevelRenderContext context, final Vec3 camera, final RenderType sprite, final List<Cut> cuts) {
		if (!cuts.isEmpty()) {
			context.submitNodeCollector().submitCustomGeometry(context.poseStack(), sprite, (pose, buffer) -> cuts.forEach(cut -> draw(pose, buffer, camera, cut)));
		}
	}

	/** One quad, both faces, showing frame {@code cut.frame} of its sheet (frames stacked top to bottom); a sweep has a texture to itself. */
	private static void draw(final PoseStack.Pose pose, final VertexConsumer buffer, final Vec3 camera, final Cut cut) {
		Vec3 c = cut.centre().subtract(camera);
		boolean whole = cut.shape() == Shape.SWEEP;
		float v0 = whole ? 0.0F : cut.frame() / (float) FRAMES;
		float v1 = whole ? 1.0F : (cut.frame() + 1) / (float) FRAMES;
		int color = 0xF0000000 | (cut.color() & 0xFFFFFF);
		// the sprite's x runs from its left (u 0) to its right (u 1); its top is v0
		Vec3 topLeft = c.subtract(cut.across()).add(cut.up());
		Vec3 topRight = c.add(cut.across()).add(cut.up());
		Vec3 bottomRight = c.add(cut.across()).subtract(cut.up());
		Vec3 bottomLeft = c.subtract(cut.across()).subtract(cut.up());
		EffectVertex.put(pose, buffer, topLeft, color, 0.0F, v0);
		EffectVertex.put(pose, buffer, bottomLeft, color, 0.0F, v1);
		EffectVertex.put(pose, buffer, bottomRight, color, 1.0F, v1);
		EffectVertex.put(pose, buffer, topRight, color, 1.0F, v0);
		EffectVertex.put(pose, buffer, topRight, color, 1.0F, v0);
		EffectVertex.put(pose, buffer, bottomRight, color, 1.0F, v1);
		EffectVertex.put(pose, buffer, bottomLeft, color, 0.0F, v1);
		EffectVertex.put(pose, buffer, topLeft, color, 0.0F, v0);
	}
}
