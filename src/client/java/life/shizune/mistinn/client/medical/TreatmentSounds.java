package life.shizune.mistinn.client.medical;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import life.shizune.mistinn.medical.Treatment;
import life.shizune.mistinn.medical.TreatmentService;
import life.shizune.mistinn.registry.MistinnSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.EntityBoundSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;

/**
 * 處置音效: the sounds of a timed use, laid on the beats of its animation. Each use has one-off
 * cues (the injector's cap, the needle going in) and repeated beats (hammer blows, stitches)
 * that follow the work rhythm: in one's own first-person view the faster first-person beat
 * ({@code first_person_loop}), otherwise the body's loop seen from outside. The sounds follow
 * the hunter, and a use broken off cuts them short.
 */
public final class TreatmentSounds {
	/** A one-off sound {@code at} seconds into the use; a negative time counts back from its end. */
	private record Cue(float at, SoundEvent sound, float volume) {
	}

	/**
	 * A repeated sound: from {@code from} seconds, every {@code period} at {@code phase} into
	 * the period, until {@code tail} seconds before the end.
	 */
	private record Beat(float from, float period, float phase, SoundEvent sound, float volume, float tail) {
	}

	/** What a treatment sounds like: the same beat timed for one's own view and for others. */
	private record Score(List<Cue> cues, List<Beat> ownView, List<Beat> seen) {
	}

	private static final Map<Treatment, Score> SCORES = Map.of(
		// the injector (3 s): the cap off, the needle in as it is driven into the forearm (keys 0.32
		// to 0.4), the serum pushed while it is held there, and out again (keys 0.8 to 0.9)
		Treatment.INJECT, new Score(List.of(
			new Cue(0.05F, MistinnSounds.INJECT_CAP, 0.7F),
			new Cue(1.0F, MistinnSounds.INJECT_STAB, 0.9F),
			new Cue(1.18F, MistinnSounds.INJECT_PUSH, 0.75F),
			new Cue(2.5F, MistinnSounds.INJECT_OUT, 0.8F)
		), List.of(), List.of()),
		// painkillers (2 s): the cap twisted off, shaken on the way up, tipped with the head back
		// (keys 0.25 to 0.45), swallowed; the cap goes back on as the use completes (server side)
		Treatment.PILLS, new Score(List.of(
			new Cue(0.0F, MistinnSounds.PILLS_CAP, 0.7F),
			new Cue(0.2F, MistinnSounds.PILLS_RATTLE, 0.6F),
			new Cue(0.6F, MistinnSounds.PILLS_POUR, 0.7F),
			new Cue(1.2F, MistinnSounds.PILLS_SWALLOW, 0.8F)
		), List.of(), List.of()),
		// the surgery kit (8 s): the cloth roll opened and the instruments picked out, three cuts
		// through the ruined flesh, then stitch after stitch with an instrument laid down now and
		// then, and a bandage torn off at the end; the roll is tied shut on completion (server side)
		Treatment.SURGERY, new Score(List.of(
			new Cue(0.0F, MistinnSounds.SURGERY_OPEN, 0.7F),
			new Cue(0.4F, MistinnSounds.SURGERY_CLINK, 0.6F),
			new Cue(0.55F, MistinnSounds.SURGERY_CUT, 0.9F),
			new Cue(1.1F, MistinnSounds.SURGERY_CUT, 0.9F),
			new Cue(1.6F, MistinnSounds.SURGERY_CUT, 0.9F),
			new Cue(1.9F, MistinnSounds.SURGERY_CLINK, 0.6F),
			new Cue(-1.1F, MistinnSounds.SURGERY_TEAR, 0.8F)
		),
			// one's own view: a stitch on every other quick dip of the hand (0.5 s beat, dip at 0.22)
			List.of(
				new Beat(2.1F, 1.0F, 0.11F, MistinnSounds.SURGERY_STITCH, 0.8F, 1.3F),
				new Beat(2.1F, 3.0F, 1.6F, MistinnSounds.SURGERY_CLINK, 0.5F, 1.3F)
			),
			// seen from outside: the needle drawn up and out (2 s loop, key 0.3)
			List.of(
				new Beat(2.1F, 2.0F, 0.6F, MistinnSounds.SURGERY_STITCH, 0.8F, 1.3F),
				new Beat(2.1F, 4.0F, 1.6F, MistinnSounds.SURGERY_CLINK, 0.5F, 1.3F)
			)),
		// armour: the canvas pouch opened, the splint drawn out, then a light hammer tap on each
		// press of the hand; the pouch is buckled shut on completion (server side)
		Treatment.ARMOR_REPAIR, new Score(List.of(
			new Cue(0.0F, MistinnSounds.REPAIR_OPEN, 0.7F),
			new Cue(0.35F, MistinnSounds.REPAIR_PLATE, 0.8F)
		),
			// own view: the press down of the 0.6 s beat (key 0.14)
			List.of(new Beat(0.8F, 0.6F, 0.084F, MistinnSounds.REPAIR_HAMMER, 0.75F, 0.25F)),
			// from outside: the tap of the 1.2 s loop (key 0.35)
			List.of(new Beat(0.8F, 1.2F, 0.42F, MistinnSounds.REPAIR_HAMMER, 0.75F, 0.25F))),
		// the helmet: the pouch opened, the splint drawn out, then a strap pulled tight and a rivet
		// tapped home, over and over
		Treatment.HELMET_REPAIR, new Score(List.of(
			new Cue(0.0F, MistinnSounds.REPAIR_OPEN, 0.7F),
			new Cue(0.35F, MistinnSounds.REPAIR_PLATE, 0.8F)
		),
			List.of(
				new Beat(0.8F, 1.2F, 0.084F, MistinnSounds.REPAIR_STRAP, 0.7F, 0.25F),
				new Beat(0.8F, 1.2F, 0.684F, MistinnSounds.REPAIR_HAMMER, 0.5F, 0.25F)
			),
			List.of(
				new Beat(0.8F, 1.4F, 0.49F, MistinnSounds.REPAIR_STRAP, 0.7F, 0.25F),
				new Beat(0.8F, 1.4F, 0.91F, MistinnSounds.REPAIR_HAMMER, 0.5F, 0.25F)
			)),
		// the tourniquet (2 s): the strap torn free of its wrap and slipped up the forearm (key 0.32),
		// the windlass wrenched round (key 0.68), then wrenched tight (key 0.8)
		Treatment.TOURNIQUET, new Score(List.of(
			new Cue(0.0F, MistinnSounds.SURGERY_TEAR, 0.6F),
			new Cue(0.6F, MistinnSounds.REPAIR_STRAP, 0.6F),
			new Cue(1.3F, MistinnSounds.REPAIR_STRAP, 0.6F),
			new Cue(1.6F, MistinnSounds.REPAIR_STRAP, 0.9F)
		), List.of(), List.of()),
		// the splint (3 s): the boards knocked together as they are laid along the limb, the
		// binding torn off its roll, then a turn pulled tight on each beat of the winding
		Treatment.SPLINT, new Score(List.of(
			new Cue(0.0F, MistinnSounds.HIT_WOOD, 0.35F),
			new Cue(0.3F, MistinnSounds.SURGERY_TEAR, 0.6F)
		),
			// own view: each pull of the 0.5 s beat (key 0.6)
			List.of(new Beat(0.7F, 0.5F, 0.3F, MistinnSounds.REPAIR_STRAP, 0.6F, 0.3F)),
			// from outside: the pull of the 1.0 s loop (key 0.8)
			List.of(new Beat(0.7F, 1.0F, 0.8F, MistinnSounds.REPAIR_STRAP, 0.6F, 0.3F))),
		// the whetstone (2 s): cloth as the hunter sits, the weapon off the belt, then the stone along it on each of the
		// three strokes (keys 0.28, 0.46 and 0.64); the edge is tried on completion (server side)
		Treatment.SHARPEN, new Score(List.of(
			new Cue(0.04F, SoundEvents.ARMOR_EQUIP_LEATHER.value(), 0.5F),
			new Cue(0.26F, MistinnSounds.SURGERY_CLINK, 0.4F),
			new Cue(0.56F, MistinnSounds.SHARPEN_STROKE, 0.8F),
			new Cue(0.92F, MistinnSounds.SHARPEN_STROKE, 0.8F),
			new Cue(1.28F, MistinnSounds.SHARPEN_STROKE, 0.9F)
		), List.of(), List.of())
	);
	/** The seconds the cues of {@link Treatment#SHARPEN} are written for: its clip is stretched over the whole use, however quick the hands are. */
	private static final float SHARPENING = 2.0F;

	/** A use being scored: how far it has been heard, and the sounds still playing. */
	private static final class Heard {
		final Treatment treatment;
		final float duration;
		final long start = System.nanoTime();
		float last = -1.0F;
		final List<SoundInstance> playing = new ArrayList<>();

		Heard(final Treatment treatment, final float duration) {
			this.treatment = treatment;
			this.duration = duration;
		}
	}

	private static final Map<Integer, Heard> HEARD = new HashMap<>();
	/** For the client game test: the last sounds scored, by id path, newest last. */
	public static final java.util.Deque<String> LOG = new java.util.ArrayDeque<>();

	private TreatmentSounds() {
	}

	/** A use began (or ended) for {@code entity}, as the server said. */
	public static void received(final TreatmentService.TreatmentPayload payload) {
		if (payload.treatment() >= 0) {
			stop(HEARD.remove(payload.entity()));
			HEARD.put(payload.entity(), new Heard(Treatment.byId(payload.treatment()), payload.ticks() / 20.0F));
			return;
		}
		Heard heard = HEARD.remove(payload.entity());
		if (payload.result() == TreatmentService.RESULT_INTERRUPTED) {
			// broken off: whatever was mid-sound stops with the hands, and the kit is fumbled away
			stop(heard);
			Minecraft mc = Minecraft.getInstance();
			Entity entity = mc.level == null ? null : mc.level.getEntity(payload.entity());
			if (heard != null && entity != null) {
				play(mc, heard, entity, MistinnSounds.TREATMENT_INTERRUPT, 0.8F);
			}
		}
	}

	public static void tick(final Minecraft mc) {
		if (mc.level == null || mc.player == null || TreatmentClient.preview >= 0.0F) {
			HEARD.values().forEach(TreatmentSounds::stop);
			HEARD.clear();
			return;
		}
		long now = System.nanoTime();
		HEARD.entrySet().removeIf(entry -> {
			Entity entity = mc.level.getEntity(entry.getKey());
			Heard heard = entry.getValue();
			if (entity == null) {
				stop(heard);
				return true;
			}
			float seconds = Math.min(heard.duration, (now - heard.start) / 1.0E9F);
			Score score = SCORES.get(heard.treatment);
			if (score != null) {
				boolean ownView = entity == mc.player && mc.options.getCameraType().isFirstPerson();
				for (Cue cue : score.cues()) {
					float at = cue.at() < 0.0F ? heard.duration + cue.at() : cue.at() * (heard.treatment == Treatment.SHARPEN ? heard.duration / SHARPENING : 1.0F);
					if (at > heard.last && at <= seconds) {
						play(mc, heard, entity, cue.sound(), cue.volume());
					}
				}
				for (Beat beat : ownView ? score.ownView() : score.seen()) {
					float until = heard.duration - beat.tail();
					// every beat time in (last, seconds]
					long first = (long) Math.ceil((Math.max(heard.last, beat.from() - 1.0E-4F) - beat.phase()) / beat.period());
					for (long k = Math.max(0, first); ; k++) {
						float at = beat.phase() + k * beat.period();
						if (at > seconds || at > until) {
							break;
						}
						if (at > heard.last && at >= beat.from()) {
							play(mc, heard, entity, beat.sound(), beat.volume());
						}
					}
				}
			}
			heard.last = seconds;
			heard.playing.removeIf(sound -> !mc.getSoundManager().isActive(sound));
			return seconds >= heard.duration && heard.playing.isEmpty();
		});
	}

	private static void play(final Minecraft mc, final Heard heard, final Entity entity, final SoundEvent sound, final float volume) {
		float pitch = 0.95F + entity.getRandom().nextFloat() * 0.1F;
		SoundInstance instance = new EntityBoundSoundInstance(sound, SoundSource.PLAYERS, volume, pitch, entity, entity.getRandom().nextLong());
		mc.getSoundManager().play(instance);
		heard.playing.add(instance);
		LOG.add(sound.location().getPath());
		while (LOG.size() > 64) {
			LOG.poll();
		}
	}

	private static void stop(final Heard heard) {
		if (heard == null) {
			return;
		}
		Minecraft mc = Minecraft.getInstance();
		heard.playing.forEach(mc.getSoundManager()::stop);
		heard.playing.clear();
	}
}
