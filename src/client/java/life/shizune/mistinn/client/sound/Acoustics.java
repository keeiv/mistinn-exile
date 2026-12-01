package life.shizune.mistinn.client.sound;

import com.mojang.blaze3d.audio.Channel;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import life.shizune.mistinn.client.ClientSettings;
import life.shizune.mistinn.client.ledger.Haunting;
import life.shizune.mistinn.client.mixin.ChannelAccessor;
import life.shizune.mistinn.client.mixin.SoundEngineAccessor;
import life.shizune.mistinn.client.mixin.SoundManagerAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.ChannelAccess;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Sound as the place makes it. A few times a second lines are cast out from the listener's ears in every direction and
 * sent once more off whatever they meet, and the place's ring is worked out from what they found ({@link Reverb}): a
 * cave rings long and bright, a timber room briefly, a woollen one hardly, and a far cliff answers on its own. Every
 * sound in the world is then heard through what stands between it and the listener ({@link Muffle}), by the best of
 * three ways: straight through the blocks; round an edge, through a doorway or past a corner near the sound; or off a
 * wall the listener's lines have found, which the sound can reach. So a creature behind a wall is heard dull and low,
 * one round the corner of a corridor nearly clear, and one in the next cave by its echo.
 *
 * <p>All looking at blocks is done here, on the game's thread, a little each tick; the sound device is only told the
 * numbers, on the sound thread, through the channel each sound plays on (a channel's own number may already belong to
 * another sound by the time anything else reaches it). A sound's depth moves toward what was last found rather than
 * jumping, so a door closing is heard closing. Left as the game plays them: sounds that sit in the listener's head
 * (the screens' clicks, the voice on the radio), the music, and the frights, which are heard exactly as they were made.
 * Sounds at the listener's own feet ring in the room but are never muffled. After a blast close by, everything is
 * heard through deafened ears for a while ({@link Deafness}).
 *
 * <p>Switched in the mod's settings ({@link ClientSettings#ACOUSTICS}); on a sound device without the effects extension
 * nothing changes at all.
 */
public final class Acoustics {
	/** The lines cast out from the listener, how far they reach, and how often the place is looked at again. */
	private static final int LINES = 32;
	private static final double REACH = 64.0;
	private static final int PLACE_EVERY = 5;
	/** How often each sound's way to the listener is looked at again, and how many sounds at most a tick. */
	private static final int SOUND_EVERY = 2;
	private static final int SOUNDS_A_TICK = 48;
	/** Sounds this close are the listener's own; past this far a sound is out of hearing and left clear. */
	private static final double OWN = 1.5;
	private static final double FAR = 96.0;
	/** How far from a sound an edge is looked for, and the depth a sound loses by bending round one. */
	private static final double EDGE = 2.0;
	private static final float BEND = 0.6F;
	/** The depth of a sound heard only off a wall, and how far from the sound such a wall can be. */
	private static final float OFF_A_WALL = 0.9F;
	private static final double WALL_REACH = 40.0;
	/** How much of the way to what was last found a sound's depth goes each tick; the ring each time the place is looked at. */
	private static final float SETTLE = 0.5F;
	private static final float RING_SETTLE = 0.5F;

	private static final Vec3[] WAYS = ways(LINES);
	private static final Vec3[] AROUND = {new Vec3(EDGE, 0, 0), new Vec3(-EDGE, 0, 0), new Vec3(0, 0, EDGE), new Vec3(0, 0, -EDGE),
		new Vec3(0, EDGE, 0), new Vec3(0, -EDGE, 0), new Vec3(EDGE, 0, EDGE), new Vec3(-EDGE, 0, EDGE), new Vec3(EDGE, 0, -EDGE),
		new Vec3(-EDGE, 0, -EDGE)};
	private static final SoundRays RAYS = new SoundRays();
	private static final Map<SoundInstance, Heard> HEARD = new IdentityHashMap<>();
	/** Points just off the faces the listener's lines met: where a sound can come off a wall to the listener. */
	private static final List<Vec3> WALLS = new ArrayList<>();
	private static Reverb.Room room = Reverb.Room.OPEN;
	private static Reverb ring = Reverb.NONE;
	private static boolean placed;
	private static boolean was;
	private static long ticks;

	/** One sound as it is heard now: its depth, the depth last found, when, and what the device was last told. */
	private static final class Heard {
		float depth;
		float found;
		long at;
		boolean underWater;
		float deaf;
		Muffle muffle = Muffle.CLEAR;
	}

	private Acoustics() {
	}

	/** Whether the acoustics are switched on. */
	public static boolean enabled() {
		return ClientSettings.on(ClientSettings.ACOUSTICS);
	}

	/** Whether this sound device can do any of it. */
	public static boolean ready() {
		return Efx.ready();
	}

	/** Whether this sound device lends sounds a way into the ring as well as the filters. */
	public static boolean ringing() {
		return Efx.ringing();
	}

	/** How many errors the sound device has given back; there should be none. */
	public static int errors() {
		return Efx.errors();
	}

	/** What the listener's lines last found of the place. */
	public static Reverb.Room room() {
		return room;
	}

	/** The ring the place gives now. */
	public static Reverb ring() {
		return ring;
	}

	/** How a playing sound is heard now, or null if it is left as the game plays it (or not playing). */
	public static @Nullable Muffle heard(final SoundInstance instance) {
		Heard heard = HEARD.get(instance);
		return heard == null ? null : heard.muffle;
	}

	/** How deep (in whole solid blocks) a sound at a point is from the listener's ears, by the best way there. */
	public static float depth(final BlockGetter level, final Vec3 ear, final Vec3 at) {
		double far = ear.distanceToSqr(at);
		// past this far a sound is out of hearing anyway; a server could send one from anywhere, so it is not walked to
		if (far < OWN * OWN || !(far <= FAR * FAR)) {
			return 0.0F;
		}
		float best = RAYS.through(level, ear, at);
		if (best < 0.02F) {
			return best;
		}
		// round an edge: a point near the sound it can reach, which is nearer the listener's side
		for (Vec3 offset : AROUND) {
			Vec3 edge = at.add(offset);
			if (RAYS.clear(level, at, edge)) {
				best = Math.min(best, RAYS.through(level, ear, edge) + BEND);
			}
		}
		// off a wall: a face the listener's lines met, which the sound can reach
		if (best > OFF_A_WALL) {
			for (int i = 0; i < WALLS.size(); i++) {
				Vec3 wall = WALLS.get(i);
				if (wall.distanceToSqr(at) < WALL_REACH * WALL_REACH && RAYS.clear(level, wall, at)) {
					best = OFF_A_WALL;
					break;
				}
			}
		}
		return best;
	}

	/** Looks at the place round the listener: the ring, and the walls a sound can come off. */
	public static void place(final BlockGetter level, final Vec3 ear) {
		int met = 0;
		int bounced = 0;
		int legs = 0;
		int faces = 0;
		double first = 0.0;
		double path = 0.0;
		float back = 0.0F;
		WALLS.clear();
		for (Vec3 way : WAYS) {
			SoundRays.Hit hit = RAYS.cast(level, ear, way, REACH);
			if (hit == null) {
				continue;
			}
			met++;
			first += hit.distance();
			path += hit.distance();
			legs++;
			back += hit.reflect();
			faces++;
			WALLS.add(hit.off());
			SoundRays.Hit again = RAYS.cast(level, hit.off(), hit.bounce(way), REACH);
			if (again != null) {
				bounced++;
				path += again.distance();
				legs++;
				back += again.reflect();
				faces++;
			}
		}
		room = new Reverb.Room((float) met / LINES, met == 0 ? 0.0F : (float) bounced / met, met == 0 ? 0.0F : (float) (first / met),
			legs == 0 ? 0.0F : (float) (path / legs), faces == 0 ? 0.0F : back / faces);
	}

	/** A blast of a radius went off at a point: the hunter's ears take it, less for every block between. */
	public static void blast(final Minecraft mc, final Vec3 at, final float radius) {
		if (mc.level == null || !Efx.ready() || !enabled()) {
			return;
		}
		SoundEngine engine = ((SoundManagerAccessor) mc.getSoundManager()).mistinn$engine();
		Vec3 ear = engine.getListenerTransform().position();
		Deafness.blast(mc, at, radius, depth(mc.level, ear, at));
	}

	/** The sound device has just opened: the filters and the ring are made on it, and every sound is looked at afresh. */
	public static void opened() {
		Efx.open();
		HEARD.clear();
		ring = Reverb.NONE;
		placed = false;
	}

	/** The sound device is closing, and the filters and the ring with it. */
	public static void closed() {
		Efx.close();
		HEARD.clear();
		placed = false;
	}

	/**
	 * A sound has just been set up to play, and has not started: it is given its filters now, on its channel, so they
	 * are in place before its first instant is heard. On the game's thread.
	 */
	public static void started(final SoundEngine engine, final SoundInstance instance) {
		Minecraft mc = Minecraft.getInstance();
		if (!Efx.ready() || !mc.isSameThread()) {
			return;
		}
		ChannelAccess.ChannelHandle handle = ((SoundEngineAccessor) engine).mistinn$channels().get(instance);
		if (handle == null) {
			return;
		}
		if (!enabled() || mc.level == null || plain(instance)) {
			HEARD.remove(instance);
			int when = Efx.opened();
			// channels are lent from sound to sound: one that last carried a muffled sound is cleared
			handle.execute(channel -> Efx.plain(source(channel), when));
			return;
		}
		Vec3 ear = engine.getListenerTransform().position();
		if (!placed) {
			place(mc.level, ear);
			settle(engine, 1.0F);
		}
		Heard heard = new Heard();
		heard.found = depth(mc.level, ear, at(instance));
		heard.depth = heard.found;
		heard.at = ticks;
		heard.underWater = underWater(mc);
		HEARD.put(instance, heard);
		tell(handle, heard, Deafness.now(mc));
	}

	/** Each tick: the place looked at again now and then, and each sound's way to the listener, a few sounds at a time. */
	public static void tick(final Minecraft mc) {
		if (!Efx.ready()) {
			return;
		}
		SoundEngine engine = ((SoundManagerAccessor) mc.getSoundManager()).mistinn$engine();
		Map<SoundInstance, ChannelAccess.ChannelHandle> channels = ((SoundEngineAccessor) engine).mistinn$channels();
		HEARD.keySet().removeIf(instance -> !channels.containsKey(instance));
		if (!enabled() || mc.level == null) {
			Deafness.clear();
			if (was) {
				// switched off: every sound playing is let go back to how the game plays it
				int when = Efx.opened();
				for (ChannelAccess.ChannelHandle handle : channels.values()) {
					handle.execute(channel -> Efx.plain(source(channel), when));
				}
				HEARD.clear();
				ring = Reverb.NONE;
				Reverb none = ring;
				((SoundEngineAccessor) engine).mistinn$executor().execute(() -> Efx.ring(none, when));
				placed = false;
				was = false;
			}
			return;
		}
		if (mc.isPaused()) {
			return;
		}
		was = true;
		ticks++;
		Vec3 ear = engine.getListenerTransform().position();
		if (!placed || ticks % PLACE_EVERY == 0) {
			place(mc.level, ear);
			settle(engine, placed ? RING_SETTLE : 1.0F);
		}
		boolean underWater = underWater(mc);
		float deaf = Deafness.now(mc);
		int looked = 0;
		for (Map.Entry<SoundInstance, ChannelAccess.ChannelHandle> entry : channels.entrySet()) {
			SoundInstance instance = entry.getKey();
			if (plain(instance)) {
				continue;
			}
			Heard heard = HEARD.get(instance);
			if (heard == null) {
				// it began before the acoustics were switched on
				heard = new Heard();
				heard.found = depth(mc.level, ear, at(instance));
				heard.depth = heard.found;
				heard.at = ticks;
				heard.underWater = underWater;
				HEARD.put(instance, heard);
				tell(entry.getValue(), heard, deaf);
				looked++;
				continue;
			}
			if (ticks - heard.at >= SOUND_EVERY && looked < SOUNDS_A_TICK) {
				heard.found = depth(mc.level, ear, at(instance));
				heard.at = ticks;
				looked++;
			}
			float before = heard.depth;
			heard.depth += (heard.found - heard.depth) * SETTLE;
			if (Math.abs(heard.depth - before) > 0.01F || heard.underWater != underWater || Math.abs(heard.deaf - deaf) > 0.02F) {
				heard.underWater = underWater;
				tell(entry.getValue(), heard, deaf);
			}
		}
	}

	/** Moves the ring a step toward what the place gives now, and tells the device. */
	private static void settle(final SoundEngine engine, final float share) {
		ring = ring.toward(Reverb.of(room), share);
		placed = true;
		Reverb now = ring;
		int when = Efx.opened();
		((SoundEngineAccessor) engine).mistinn$executor().execute(() -> Efx.ring(now, when));
	}

	private static void tell(final ChannelAccess.ChannelHandle handle, final Heard heard, final float deaf) {
		Muffle muffle = Muffle.of(heard.depth, heard.underWater).deafened(deaf);
		heard.muffle = muffle;
		heard.deaf = deaf;
		int when = Efx.opened();
		handle.execute(channel -> Efx.hear(source(channel), muffle, when));
	}

	/** Sounds left exactly as the game plays them. */
	private static boolean plain(final SoundInstance instance) {
		return instance.isRelative() || instance.getAttenuation() == SoundInstance.Attenuation.NONE || instance.getSource() == SoundSource.MUSIC
			|| Haunting.frightening(instance.getIdentifier());
	}

	private static Vec3 at(final SoundInstance instance) {
		return new Vec3(instance.getX(), instance.getY(), instance.getZ());
	}

	private static boolean underWater(final Minecraft mc) {
		return mc.gameRenderer.mainCamera().getFluidInCamera() == FogType.WATER;
	}

	private static int source(final Channel channel) {
		return ((ChannelAccessor) channel).mistinn$source();
	}

	/** Ways spread evenly over every direction, as the seeds of a sunflower spread over its head. */
	private static Vec3[] ways(final int count) {
		Vec3[] ways = new Vec3[count];
		double turn = Math.PI * (3.0 - Math.sqrt(5.0));
		for (int i = 0; i < count; i++) {
			double y = 1.0 - (i + 0.5) * 2.0 / count;
			double across = Math.sqrt(1.0 - y * y);
			ways[i] = new Vec3(Math.cos(turn * i) * across, y, Math.sin(turn * i) * across);
		}
		return ways;
	}
}
