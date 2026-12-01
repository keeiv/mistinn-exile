package life.shizune.mistinn.client.sound;

import net.minecraft.util.Mth;

/**
 * The ring a place gives to every sound in it, worked out from the place's shape rather than picked from a list. Lines
 * cast out from the listener in every direction find the walls, floor and ceiling (or find nothing, and the sound is
 * gone into the open); each that meets a face is sent once more off it, as a mirror would. From that: how much of the
 * place is closed in, how far a sound goes between faces, and how much each face gives back.
 *
 * <p>The ring lasts as long as a room's size over what its faces swallow (the old rule of thumb for halls: about a
 * twenty-fifth of a second per block of free path, divided by the share swallowed at each face). A stone cave rings for
 * seconds, a timber room for a fraction of one, a woollen one hardly at all, and the open field barely. The first
 * echoes come back after the time a sound takes to reach the faces and return, so a far cliff answers late and on its
 * own, as an echo; close walls blur into the ring. Soft faces swallow the high notes first, so the ring darkens.
 *
 * <p>Pure numbers: nothing here touches the world or the sound device, so a test can check it as it is. What the
 * walls between a sound and the listener do to it is {@link Muffle}.
 */
public record Reverb(float decay, float decayHf, float reflections, float reflectionsDelay, float late, float lateDelay, float density,
	float diffusion, float wet) {
	/** Blocks are taken as metres, and sound goes about three hundred and forty-three of them a second. */
	private static final float SPEED = 343.0F;
	/** The longest and shortest ring the device is asked for, in seconds. */
	private static final float LONGEST = 6.0F;
	private static final float SHORTEST = 0.1F;
	/** No ring at all, as before anything is heard. */
	public static final Reverb NONE = new Reverb(SHORTEST, 1.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.1F, 1.0F, 0.0F);

	/**
	 * What the lines cast out from the listener found: the share of them that met a face; the share of those that met
	 * another after coming back off it; the average distance to the first face; the average distance between faces over
	 * both legs; and how much the faces met give back, on average.
	 */
	public record Room(float enclosed, float bounced, float firstDistance, float freePath, float reflect) {
		/** The open sky over flat ground and nothing else. */
		public static final Room OPEN = new Room(0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
	}

	/** The ring of a place as its lines found it. */
	public static Reverb of(final Room room) {
		if (room.enclosed() <= 0.0F) {
			return NONE;
		}
		// how closed in: a cave keeps the sound between its faces, the open sends most of it away for good
		float kept = room.enclosed() * (0.4F + 0.6F * room.bounced());
		float swallowed = Mth.clamp(1.0F - room.reflect() * kept, 0.03F, 1.0F);
		float decay = Mth.clamp(0.04F * room.freePath() / swallowed, SHORTEST, LONGEST);
		float decayHf = Mth.clamp(0.25F + 0.85F * room.reflect(), 0.1F, 2.0F);
		float reflectionsDelay = Mth.clamp(2.0F * room.firstDistance() / SPEED, 0.0F, 0.3F);
		float lateDelay = Mth.clamp(1.5F * room.freePath() / SPEED, 0.0F, 0.1F);
		float reflections = Mth.clamp(room.reflect() * room.enclosed() * 1.2F, 0.0F, 3.16F);
		float late = Mth.clamp(0.3F + 1.3F * room.reflect() * room.bounced(), 0.0F, 10.0F);
		float density = Mth.clamp(room.freePath() / 16.0F, 0.1F, 1.0F);
		// the open gives single echoes off what stands in it; a closed room smears them into one ring
		float diffusion = Mth.clamp(0.3F + 0.7F * room.bounced(), 0.0F, 1.0F);
		float wet = Mth.clamp(room.enclosed() * (0.25F + 0.75F * room.bounced()), 0.0F, 1.0F);
		return new Reverb(decay, decayHf, reflections, reflectionsDelay, late, lateDelay, density, diffusion, wet);
	}

	/** A step of the way from this ring to another, so a place changing does not jump. */
	public Reverb toward(final Reverb next, final float share) {
		return new Reverb(Mth.lerp(share, this.decay, next.decay), Mth.lerp(share, this.decayHf, next.decayHf),
			Mth.lerp(share, this.reflections, next.reflections), Mth.lerp(share, this.reflectionsDelay, next.reflectionsDelay),
			Mth.lerp(share, this.late, next.late), Mth.lerp(share, this.lateDelay, next.lateDelay), Mth.lerp(share, this.density, next.density),
			Mth.lerp(share, this.diffusion, next.diffusion), Mth.lerp(share, this.wet, next.wet));
	}
}
