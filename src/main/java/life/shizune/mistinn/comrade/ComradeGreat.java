package life.shizune.mistinn.comrade;

import io.netty.buffer.ByteBuf;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.dragon.DragonOmen;
import life.shizune.mistinn.dragon.DragonPhase;
import life.shizune.mistinn.dragon.WhiteDragon;
import life.shizune.mistinn.registry.ComradeSounds;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * 弒神合奏: three notes from the three of them, one upon another, and the fourth is left to the hunter. Struck in time it
 * brings the dragon to its knees; not struck, nothing is lost by it but the wait for the next. What so many blows of a horn
 * come to between them is kept here too, for it brings the dragon down the same way.
 */
public final class ComradeGreat {
	/** When the first of them sounds, how far apart they are, and for how long the hunter has after the last, in ticks. */
	private static final int FIRST = 14;
	public static final int APART = 8;
	private static final int OPENS = FIRST + 2 * APART;
	public static final int LASTS = 60;
	/** How long into it a horn sounds that is put to somebody's lips for it, and anything else that is struck. */
	private static final int LIPS = 14;
	private static final int STRUCK = 8;
	/** How long until they think of it again: after one that was not answered, one that was broken into, and one there was no time for. */
	private static final int AGAIN = 900;
	private static final int BROKEN = 300;
	private static final int LATER = 160;
	/** How long they wait for one another, how long it is between two things that bring the dragon down, and how long before the first. */
	private static final int GATHERS = 80;
	private static final int REELS = 400;
	private static final int SOONEST = 500;
	/** For how long nothing may be coming, in seconds, and how near to some part of the dragon the hunter has to be. */
	private static final float QUIET = 2.2F;
	private static final double NEAR = 8.0;
	/** For how long the dragon is down for that and nothing else, in ticks. */
	private static final int JUST = 10;
	/** A blow already on its way when the third note sounds is no answer to it. */
	private static final int NEW = 4;
	/** What the blows of a horn come to before the dragon goes down for them, what one counts for anywhere but on its head, and how it is forgotten. */
	private static final float BRINGS_DOWN = 150.0F;
	private static final float ELSEWHERE = 0.35F;
	private static final float FORGETS = 0.9992F;

	/** What the hunter is told of it. */
	public enum Told {
		/** It is broken off, or was not answered. */
		OVER,
		/** The first of the three notes sounds. */
		BEGUN,
		/** The fourth has been struck. */
		ANSWERED;

		private static final Told[] ALL = values();
	}

	/** What the hunter is told of it, as it is sent. */
	public record Payload(int told) implements CustomPacketPayload {
		public static final Type<Payload> TYPE = new Type<>(Mistinn.id("comrade_chord"));
		public static final StreamCodec<ByteBuf, Payload> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Payload::told, Payload::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}

		public Told what() {
			return Told.ALL[Math.floorMod(this.told, Told.ALL.length)];
		}
	}

	private final ComradeBand band;
	private final Set<DragonPhase> answered = EnumSet.noneOf(DragonPhase.class);
	private final Set<DragonPhase> stunned = EnumSet.noneOf(DragonPhase.class);
	private long next;
	private long called;
	private long begun;
	private long reeled = -REELS;
	private float blunt;
	/** What came of it, for the tests. */
	int times;
	int struck;
	int lost;
	int brokenInto;
	int stuns;

	ComradeGreat(final ComradeBand band) {
		this.band = band;
	}

	public static void init() {
		PayloadTypeRegistry.clientboundPlay().register(Payload.TYPE, Payload.CODEC);
	}

	private List<Comrade> all() {
		return this.band.all().stream().filter(each -> !each.isRemoved()).sorted(Comparator.comparing(Comrade::who)).toList();
	}

	private static ComradeMove move(final Comrade one) {
		return ComradeMove.of(one.arm() == ComradeArm.HORN ? ComradeMove.Kind.PLAY : ComradeMove.Kind.NOTE, one.who(), one.arm());
	}

	/** Whether this one has been called to it, and is to begin nothing else. */
	boolean holds(final Comrade self, final long now) {
		return this.called != 0L || this.begun != 0L && now - this.begun <= FIRST + (long) APART * this.all().indexOf(self);
	}

	/** Whether there is to be one: all three on their feet with a horn in somebody's hands, and the hunter where they could answer it. */
	private boolean may(final WhiteDragon dragon, final long now) {
		if (this.next == 0L) {
			this.next = now + SOONEST;
		}
		List<Comrade> all = this.all();
		if (now < this.next || now - this.reeled < REELS || this.answered.contains(dragon.phase()) || all.size() < 3 || dragon.aloft() || dragon.reeling() || DragonOmen.waits(dragon)) {
			return false;
		}
		if (all.stream().anyMatch(each -> each.fallen() || each.leaving()) || all.stream().noneMatch(each -> each.arm() == ComradeArm.HORN) || !this.band.calm(now) || this.band.standing() == null) {
			return false;
		}
		Vec3 hunter = this.band.hunter().position();
		return this.band.archer() || DragonOmen.spots(dragon).stream().anyMatch(spot -> spot.box().distanceToSqr(hunter) < NEAR * NEAR);
	}

	/** Whether nothing comes to this one for as long as it takes. */
	private static boolean quiet(final Comrade one, final long now) {
		DragonOmen omen = one.eyes.omen();
		return one.move() == null && (omen == null || !omen.comes(now) || !omen.great() && omen.first(new ComradeWays.Stand(one.position()), now, 0.4) > QUIET);
	}

	void tick(final long now) {
		this.blunt *= FORGETS;
		WhiteDragon dragon = this.band.dragon();
		if (dragon == null || !(dragon.level() instanceof ServerLevel level)) {
			this.called = 0L;
			this.begun = 0L;
			return;
		}
		if (this.begun != 0L) {
			this.goes(level, dragon, (int) (now - this.begun), now);
			return;
		}
		if (!this.may(dragon, now)) {
			this.called = 0L;
		} else if (this.called == 0L) {
			this.called = now;
		} else if (now - this.called > GATHERS) {
			this.called = 0L;
			this.next = now + LATER;
		} else if (this.all().stream().allMatch(each -> quiet(each, now))) {
			this.called = 0L;
			this.begun = now;
			this.times++;
			this.calls(now);
			this.goes(level, dragon, 0, now);
		}
	}

	/** One of the two who do not begin it tells the hunter what is wanted of them: at more length the first time it ever comes to it. */
	private void calls(final long now) {
		List<Comrade> later = this.all().stream().filter(each -> each.who() != ComradeWho.APOSTLE).toList();
		boolean first = ComradeLog.times(this.band.hunter(), "chord_first.clare") + ComradeLog.times(this.band.hunter(), "chord_first.maren") == 0;
		this.band.voice().says(first ? ComradeWord.CHORD_FIRST : ComradeWord.CHORD, later, List.of(), now);
	}

	/** Whether it is sounding, and whether it has only now brought the dragon down. */
	boolean sounds() {
		return this.begun != 0L;
	}

	boolean just(final long now) {
		return this.struck > 0 && now - this.reeled < JUST && !this.sounds();
	}

	/** One tick of it: whoever's turn it is begins, whoever's note it is strikes it, and then it is the hunter's. */
	private void goes(final ServerLevel level, final WhiteDragon dragon, final int tick, final long now) {
		List<Comrade> all = this.all();
		for (int i = 0; i < all.size() && tick <= OPENS; i++) {
			Comrade one = all.get(i);
			ComradeMove move = move(one);
			int sounds = FIRST + APART * i;
			int from = sounds - (move.kind == ComradeMove.Kind.PLAY ? LIPS : STRUCK);
			if (tick == from && one.move() == null && !one.fallen()) {
				one.begins(move, dragon.position().subtract(one.position()));
			} else if (tick >= from && tick <= sounds && one.move() != move) {
				this.brokenInto++;
				this.over(now + BROKEN);
				return;
			}
			if (tick == sounds) {
				this.sounds(level, one, i);
			}
		}
		if (tick > OPENS + LASTS) {
			this.lost++;
			ServerPlayer hunter = this.band.hunter();
			level.playSound(null, hunter, ComradeSounds.GREAT_LOST, SoundSource.NEUTRAL, 1.0F, 1.0F);
			this.over(now + AGAIN);
			this.band.voice().says(ComradeWord.MISSED, now);
		}
	}

	private void sounds(final ServerLevel level, final Comrade one, final int which) {
		boolean horn = one.arm() == ComradeArm.HORN;
		SoundEvent sound = switch (one.who()) {
			case APOSTLE -> horn ? ComradeSounds.GREAT_A : ComradeSounds.GREAT_A_BLADE;
			case CLARE -> horn ? ComradeSounds.GREAT_B : ComradeSounds.GREAT_B_ARROW;
			case MAREN -> horn ? ComradeSounds.GREAT_C : ComradeSounds.GREAT_C_SHIELD;
		};
		level.playSound(null, one, sound, SoundSource.NEUTRAL, 1.0F, 1.0F);
		Vec3 at = one.position().add(one.faces().scale(horn ? 1.4 : 0.6)).add(0.0, horn ? 2.6 : 1.4, 0.0);
		level.sendParticles(ParticleTypes.NOTE, at.x, at.y, at.z, 0, (which * 5 + 3) / 24.0, 0.0, 0.0, 1.0);
		level.sendParticles(ParticleTypes.END_ROD, at.x, at.y, at.z, 8, 0.3, 0.3, 0.3, 0.05);
		if (which == 0) {
			this.tells(Told.BEGUN);
		}
	}

	private void over(final long until) {
		this.begun = 0L;
		this.called = 0L;
		this.next = until;
		this.tells(Told.OVER);
	}

	private void tells(final Told what) {
		if (ServerPlayNetworking.canSend(this.band.hunter(), Payload.TYPE)) {
			ServerPlayNetworking.send(this.band.hunter(), new Payload(what.ordinal()));
		}
	}

	/** The hunter has struck the dragon, or sent a lamp back to it. */
	void answers(final Entity by, final long now) {
		WhiteDragon dragon = this.band.dragon();
		if (by != this.band.hunter() || this.begun == 0L || now - this.begun < OPENS + NEW || dragon == null || dragon.aloft() || !(dragon.level() instanceof ServerLevel level)) {
			return;
		}
		this.struck++;
		this.answered.add(dragon.phase());
		this.over(now + REELS);
		this.tells(Told.ANSWERED);
		level.playSound(null, by, ComradeSounds.GREAT_FOURTH, SoundSource.NEUTRAL, 1.0F, 1.0F);
		this.down(dragon, now);
		this.band.voice().says(ComradeWord.ANSWERED, now);
	}

	/** A horn has been brought down on it, on the head or somewhere else. */
	void blunt(final WhiteDragon dragon, final boolean head, final float harm, final long now) {
		this.blunt += head ? harm : harm * ELSEWHERE;
		if (this.blunt < BRINGS_DOWN || this.begun != 0L || now - this.reeled < REELS || dragon.aloft() || dragon.reeling() || !this.stunned.add(dragon.phase())) {
			return;
		}
		this.stuns++;
		this.blunt = 0.0F;
		dragon.level().playSound(null, dragon, ComradeSounds.HORN_HIT_LOW, SoundSource.NEUTRAL, 1.0F, 0.6F);
		this.down(dragon, now);
	}

	private void down(final WhiteDragon dragon, final long now) {
		this.reeled = now;
		dragon.reel();
		for (int i = 0; i < 32; i++) {
			double turn = i * Math.PI / 16.0;
			dragon.scuff(dragon.getX() + Math.cos(turn) * 6.0, dragon.getY(), dragon.getZ() + Math.sin(turn) * 6.0, 5, 0.4, 0.2);
		}
	}
}
