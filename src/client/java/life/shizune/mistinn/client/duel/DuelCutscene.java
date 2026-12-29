package life.shizune.mistinn.client.duel;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import life.shizune.mistinn.client.anim.Clip;
import life.shizune.mistinn.duel.Duel;
import life.shizune.mistinn.duel.DuelService;

/**
 * 開場: a fight's opening, played on the game's own ticks. Three clips run side by side, a key to a tick: the
 * hunter's body, the other's, and the view. Each body's clip carries where it stands as well as how ({@code path}:
 * from the middle of the place's floor), so the bodies are really where they are seen, shadows and all; both clips
 * end on the fight's marks, where the server has had the two standing all along, so the fight is handed over with
 * nothing to snap. Esc skips to exactly that end.
 */
public final class DuelCutscene {
	/** How long the picture takes to come up out of black at the start. */
	private static final float FADE_IN = 14.0F;

	/** How near the hunter's head the view may come and still show them, in blocks. */
	private static final double NEAR = 0.8;
	private static @Nullable DuelCutscene current;
	/** Whether the last opening to end was skipped. */
	private static boolean lastSkipped;

	public final Duel duel;
	/** What the fight stands at while it plays: what the world is asked to be past when it is cut short. */
	private final int phase;
	private final int foeId;
	private final Clip hunter;
	/** Null when the other goes through it by itself. */
	private final @Nullable Clip foe;
	private final Clip camera;
	public final DuelScript script;
	/** Whether its screen is gone already. */
	private boolean closed;
	/** Ticks run; the picture shows one behind this, between the last two places the bodies were put. */
	private int ticks;
	/** How many views it has gone over in the black before it begins. */
	private int looks;
	private @Nullable CameraType cameraBefore;
	private boolean hudWasHidden;

	private DuelCutscene(final Duel duel, final String clip, final int phase, final int foeId, final int ticks) {
		this.duel = duel;
		this.phase = phase;
		this.foeId = foeId;
		this.ticks = ticks;
		this.hunter = Clip.get("duel/" + clip + "/hunter");
		this.camera = Clip.get("duel/" + clip + "/camera");
		this.script = DuelScript.get(clip);
		this.foe = this.script.itself ? null : Clip.get("duel/" + clip + "/foe");
	}

	public static @Nullable DuelCutscene current() {
		return current;
	}

	/** Whether the last opening to end was cut short by the hunter. */
	public static boolean skipped() {
		return lastSkipped;
	}

	/** Begins the scene {@code clip} of a fight, that is seen while the fight stands at {@code phase} and whose first tick is at game time {@code start}. */
	public static void begin(final Minecraft mc, final Duel duel, final String clip, final int phase, final int foeId, final long start) {
		if (current != null || mc.level == null) {
			return;
		}
		DuelCutscene scene = new DuelCutscene(duel, clip, phase, foeId, (int) Math.max(-40L, Math.min(0L, mc.level.getGameTime() - start)));
		current = scene;
		// a new opening is not yet cut short, whatever the last one was
		lastSkipped = false;
		CameraType held = life.shizune.mistinn.client.path.BindClient.takeCamera();
		scene.cameraBefore = held != null ? held : mc.options.getCameraType();
		// third person: the hunter's body is drawn, and no hand hangs in the picture
		mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
		scene.hudWasHidden = mc.gui.hud.isHidden();
		if (!scene.hudWasHidden) {
			mc.gui.hud.toggle();
		}
		mc.gui.setScreen(new DuelCutsceneScreen(scene));
		scene.place(mc);
	}

	public static void tick(final Minecraft mc) {
		DuelCutscene scene = current;
		if (scene == null) {
			return;
		}
		if (mc.level == null || mc.player == null) {
			scene.end(mc, false);
			return;
		}
		scene.ticks++;
		scene.place(mc);
		int shown = scene.ticks - 1;
		for (DuelScript.Cue cue : scene.script.cues) {
			if (cue.tick() == shown) {
				scene.fire(mc, cue);
			}
		}
		DuelDraw.tick(mc, scene.script, shown);
		if (shown >= scene.script.length) {
			scene.end(mc, false);
		}
	}

	/** The picture's time, in ticks into the opening. */
	public float time(final float partial) {
		return Mth.clamp(this.ticks - 1 + partial, 0.0F, this.script.length);
	}

	/** Ticks run, for the game test. */
	public int ticks() {
		return this.ticks;
	}

	// ── The bodies ───────────────────────────────────────────────

	/** Puts both bodies where their clips have them this tick, coming from where they had them the tick before. */
	private void place(final Minecraft mc) {
		LocalPlayer player = mc.player;
		if (player == null || mc.level == null) {
			return;
		}
		put(player, this.hunter, this.ticks);
		Entity other = mc.level.getEntity(this.foeId);
		if (other != null && this.foe != null) {
			put(other, this.foe, this.ticks);
		}
	}

	private void put(final Entity entity, final Clip clip, final int tick) {
		// the picture shows the tick before, coming up to this one: where the clip had the body then, and where it
		// has it just short of now, so a body moved at a cut is never seen crossing the floor between the two
		Vec3 before = this.spot(clip, tick - 0.999F);
		Vec3 now = this.spot(clip, tick - 0.001F);
		float yaw = clip.at("path.yaw", this.p(tick - 0.001F));
		entity.setPos(now.x, now.y, now.z);
		entity.xo = before.x;
		entity.yo = before.y;
		entity.zo = before.z;
		entity.xOld = before.x;
		entity.yOld = before.y;
		entity.zOld = before.z;
		entity.setDeltaMovement(Vec3.ZERO);
		entity.setYRot(yaw);
		entity.yRotO = yaw;
		entity.setXRot(0.0F);
		entity.xRotO = 0.0F;
		if (entity instanceof LivingEntity living) {
			living.yBodyRot = yaw;
			living.yBodyRotO = yaw;
			living.yHeadRot = yaw;
			living.yHeadRotO = yaw;
		}
	}

	private float p(final float tick) {
		return Mth.clamp(tick / this.script.length, 0.0F, 1.0F);
	}

	/** Where a body's clip has it at a tick, in the world. */
	public Vec3 spot(final Clip clip, final float tick) {
		float p = this.p(tick);
		return this.duel.centre().add(clip.at("path.x", p), 1.0 + clip.at("path.y", p), clip.at("path.z", p));
	}

	/** The pose a body of the opening is staged in, or null for any other body. */
	public DuelStage.@Nullable Pose pose(final Entity entity, final float partial) {
		Minecraft mc = Minecraft.getInstance();
		float time = this.time(partial);
		if (entity == mc.player && !this.script.lies) {
			return new DuelStage.Pose(this.hunter, time, this.script.length, this.hunter.at("path.yaw", this.p(time)),
				time >= this.script.draw, time < this.script.drop);
		}
		if (entity.getId() == this.foeId && this.foe != null) {
			return new DuelStage.Pose(this.foe, time, this.script.length, this.foe.at("path.yaw", this.p(time)), true, false);
		}
		return null;
	}

	// ── The view ─────────────────────────────────────────────────

	/** Where the view stands. */
	public Vec3 eye(final float partial) {
		return this.point("cam.x", "cam.y", "cam.z", this.time(partial));
	}

	/**
	 * One more frame is about to be drawn: where its view stands, and what it looks at. In the black before the opening
	 * begins it goes over every shot there will be, first as each begins and then as each ends. Ground nobody has looked at
	 * yet is only then made ready to be drawn, and after a cut it would come in late, a piece at a time.
	 */
	public Vec3[] frame(final float partial) {
		if (this.ticks - 1 + partial >= 0.0F) {
			return new Vec3[] {this.eye(partial), this.look(partial)};
		}
		int shots = this.script.cuts.size() + 1;
		int shot = this.looks % shots;
		float begins = shot == 0 ? 0.0F : this.script.cuts.get(shot - 1) + 0.5F;
		float ends = (shot == shots - 1 ? this.script.length : this.script.cuts.get(shot)) - 1.5F;
		float at = this.looks / shots % 2 == 0 ? begins : ends;
		this.looks++;
		return new Vec3[] {this.point("cam.x", "cam.y", "cam.z", at), this.point("cam.tx", "cam.ty", "cam.tz", at)};
	}

	/** Whether the view is so near the hunter's head, on its way into it, that they are better left out of the picture. */
	public static boolean hides(final Entity entity, final double x, final double y, final double z) {
		return current != null && entity == Minecraft.getInstance().player && !current.script.lies && entity.position().add(0.0, 1.62, 0.0).distanceToSqr(x, y, z) < NEAR * NEAR;
	}

	/** What the view looks at. */
	public Vec3 look(final float partial) {
		return this.point("cam.tx", "cam.ty", "cam.tz", this.time(partial));
	}

	private Vec3 point(final String x, final String y, final String z, final float time) {
		float p = this.p(time);
		return this.duel.centre().add(this.camera.at(x, p), 1.0 + this.camera.at(y, p), this.camera.at(z, p));
	}

	/** The lens: the angle the view takes in from top to bottom, in degrees. */
	public float fov(final float partial) {
		float fov = this.camera.at("cam.fov", this.p(this.time(partial)));
		return fov <= 1.0F ? 70.0F : fov;
	}

	/** How far the black bars are in, 0 to 1. */
	public float bars(final float partial) {
		return this.camera.at("cam.bars", this.p(this.time(partial)));
	}

	/** How dark the whole picture is, 0 to 1: it comes up out of black, and goes back to it where the view's clip says so. */
	public float dark(final float partial) {
		float since = this.ticks - 1 + partial;
		return Math.max(1.0F - Mth.clamp(since / FADE_IN, 0.0F, 1.0F), Mth.clamp(this.camera.at("cam.dark", this.p(this.time(partial))), 0.0F, 1.0F));
	}

	// ── What happens on a tick ───────────────────────────────────

	private void fire(final Minecraft mc, final DuelScript.Cue cue) {
		if (mc.level == null || mc.player == null) {
			return;
		}
		Entity other = mc.level.getEntity(this.foeId);
		Vec3 at = switch (cue.at()) {
			case "foe" -> other == null ? this.duel.foeMark() : other.position().add(0.0, other.getBbHeight() * 0.6, 0.0);
			case "foe_feet" -> other == null ? this.duel.foeMark() : other.position().add(0.0, 0.1, 0.0);
			case "lamp" -> this.duel.centre().add(0.0, 4.0, 0.0);
			case "hunter", "ui" -> mc.player.position().add(0.0, 1.0, 0.0);
			default -> this.at(cue.at());
		};
		switch (cue.kind()) {
			case "sound" -> {
				SoundEvent sound = SoundEvent.createVariableRangeEvent(Identifier.parse(cue.what()));
				if (cue.at().equals("ui")) {
					mc.getSoundManager().play(SimpleSoundInstance.forUI(sound, cue.pitch(), cue.volume()));
				} else {
					mc.level.playLocalSound(at.x, at.y, at.z, sound, SoundSource.HOSTILE, cue.volume(), cue.pitch(), false);
				}
			}
			case "smoke" -> {
				for (int i = 0; i < 18; i++) {
					double a = i * 0.35;
					mc.level.addParticle(i % 3 == 0 ? ParticleTypes.LARGE_SMOKE : ParticleTypes.SMOKE,
						at.x + Math.cos(a) * 0.35, at.y + (i % 4) * 0.12, at.z + Math.sin(a) * 0.35, Math.cos(a) * 0.01, 0.03 + (i % 5) * 0.008, Math.sin(a) * 0.01);
				}
			}
			case "sparks" -> {
				for (int i = 0; i < 10; i++) {
					double a = i * 0.63;
					mc.level.addParticle(ParticleTypes.CRIT, at.x, at.y, at.z, Math.cos(a) * 0.25, 0.12 + (i % 3) * 0.06, Math.sin(a) * 0.25);
				}
			}
			case "salt" -> {
				for (int i = 0; i < 9; i++) {
					double a = i * 0.7;
					mc.level.addParticle(new BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.CALCITE.defaultBlockState()),
						at.x + Math.cos(a) * 0.05 * i, at.y + (i % 4) * 0.16, at.z + Math.sin(a) * 0.05 * i, 0.0, 0.0, 0.0);
				}
			}
			case "burst" -> DuelFx.burst(mc.level, at, cue.what(), cue.volume(), cue.pitch());
			case "ring" -> DuelFx.ring(mc.level, at, cue.what(), cue.volume(), cue.pitch());
			default -> {
			}
		}
	}

	/** A place written out in a cue: east, up from the floor and south of the floor's middle, with commas between. */
	private Vec3 at(final String place) {
		String[] parts = place.split(",");
		try {
			return this.duel.centre().add(Double.parseDouble(parts[0]), 1.0 + Double.parseDouble(parts[1]), Double.parseDouble(parts[2]));
		} catch (RuntimeException e) {
			return this.duel.centre().add(0.0, 2.0, 0.0);
		}
	}

	// ── The end ──────────────────────────────────────────────────

	/** Skips to the end: asked of the server, which stands both on their marks and hands the fight over. */
	public static void skip(final Minecraft mc) {
		DuelCutscene scene = current;
		if (scene != null) {
			scene.end(mc, true);
		}
	}

	/** Its screen was taken away by something else, a lost connection among them: the opening ends, and leaves the screens to whoever is changing them. */
	void left(final Minecraft mc) {
		this.closed = true;
		this.end(mc, true);
	}

	/** Ends the opening where it stands: the bodies go to their marks, the view and the HUD back to the hunter. */
	public void end(final Minecraft mc, final boolean skipped) {
		if (current != this) {
			return;
		}
		this.ticks = this.script.length + 1;
		// past the end both the place and the one before it are the mark: nothing glides in
		this.place(mc);
		current = null;
		lastSkipped = skipped;
		if (this.cameraBefore != null) {
			mc.options.setCameraType(this.cameraBefore);
		}
		if (!this.hudWasHidden && mc.gui.hud.isHidden()) {
			mc.gui.hud.toggle();
		}
		if (!this.closed && mc.gui.screen() instanceof DuelCutsceneScreen) {
			mc.gui.setScreen(null);
		}
		if (skipped && mc.getConnection() != null) {
			ClientPlayNetworking.send(new DuelService.PassPayload(this.phase));
		}
	}
}
