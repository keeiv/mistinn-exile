package life.shizune.mistinn.client.music;

import java.util.Set;

import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.client.comrade.ComradeChord;
import life.shizune.mistinn.client.enemy.Pressure;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;

/**
 * The mod's music as it plays. Its pieces are made to loop: what rings past the last bar is folded over the first, so the
 * end runs straight on into the start. The game would play such a piece to its end and start it again, a breath of
 * silence between, cut off mid-note at both sides of the seam (a crack, and a stumble in the tune). Here a looping piece is
 * one unbroken stream that comes round without a seam; it rises in over a moment, and when other music is wanted it falls
 * away rather than being cut. The pieces that are played once (they begin and end in silence) are left as the game plays
 * them, falling away all the same. The game's music manager still chooses what plays and when.
 *
 * <p>The calm pieces (the game's own, a land's air, the inn's morning) give way to the hunter's heart while they are
 * hunted hard ({@link Pressure}), and come back as it ebbs; the music of a fight plays on.
 */
public final class MistinnMusic extends AbstractTickableSoundInstance {
	/** The pieces played once, beginning and ending in silence: the epic's swell and its ending, the keeper's turn, the shore. */
	private static final Set<String> ONCE = Set.of("music.epic_end", "music.epic_reveal", "music.keeper_turn", "music.shore");
	/** Ticks a piece takes to rise in, and to fall away. */
	private static final int RISE = 16;
	private static final int FALL = 30;
	private static final float SILENT = 0.001F;
	/** The mod's calm pieces, which give way to pressure; every piece of the game's own does too. */
	private static final Set<String> CALM = Set.of("music.terra", "music.rift_scar", "music.epic_field", "music.epic_capital", "music.inn_morning",
		"music.expedition_station");
	/** From this pressure the calm pieces start to give way, and how far down they go at most. */
	private static final float GIVES_WAY = 0.35F;
	private static final float LOWEST = 0.25F;

	/** How loud the piece is in its rise and fall, before it gives way to anything. */
	private float voice;
	private final boolean calm;

	private int risen;
	/** Ticks into its fall, or -1 while it plays on. */
	private int falling = -1;

	private MistinnMusic(final SoundEvent event, final boolean loop, final boolean rise) {
		super(event, SoundSource.MUSIC, SoundInstance.createUnseededRandom());
		this.looping = loop;
		this.delay = 0;
		this.attenuation = Attenuation.NONE;
		this.relative = true;
		this.x = 0.0;
		this.y = 0.0;
		this.z = 0.0;
		this.pitch = 1.0F;
		this.risen = rise ? 0 : RISE;
		this.voice = rise ? SILENT : 1.0F;
		this.volume = this.voice;
		Identifier id = event.location();
		this.calm = !Mistinn.MOD_ID.equals(id.getNamespace()) || CALM.contains(id.getPath());
	}

	/** How much of a calm piece is left at this pressure: all of it until the hunter is hunted, a quarter at the worst. */
	public static float share(final float tension) {
		return 1.0F - (1.0F - LOWEST) * Mth.clamp((tension - GIVES_WAY) / (1.0F - GIVES_WAY), 0.0F, 1.0F);
	}

	/** Whether this piece gives way to pressure. */
	public boolean calm() {
		return this.calm;
	}

	/**
	 * What the game made to play a piece of music, as it will play: the mod's looping pieces go round without a seam; every
	 * piece (the game's own too) rises in and falls away rather than being cut. A piece that starts while the game is paused
	 * starts at once at full voice, for a paused game does not move its sounds on (a rise would wait, silent, until it ran
	 * again).
	 */
	public static @Nullable SoundInstance of(final @Nullable SoundInstance made) {
		if (made == null || made instanceof MistinnMusic) {
			return made;
		}
		Identifier id = made.getIdentifier();
		boolean loop = Mistinn.MOD_ID.equals(id.getNamespace()) && id.getPath().startsWith("music.") && !ONCE.contains(id.getPath());
		return new MistinnMusic(SoundEvent.createVariableRangeEvent(id), loop, !Minecraft.getInstance().isPaused());
	}

	/** Lets whatever music plays now fall away (or stops it, if the game is paused or it is not one of these). */
	public static void fadeOutCurrent() {
		Minecraft mc = Minecraft.getInstance();
		SoundInstance current = ((life.shizune.mistinn.client.mixin.MusicManagerAccessor) mc.getMusicManager()).mistinn$current();
		if (current instanceof MistinnMusic ours && !mc.isPaused()) {
			ours.fallAway();
		} else if (current != null) {
			mc.getMusicManager().stopPlaying();
		}
	}

	/** Whether this piece goes round without end (and so must be replaced to give way). */
	public boolean loops() {
		return this.looping;
	}

	/** Falls away to silence and stops; asked again while falling, it goes on falling. */
	public void fallAway() {
		if (this.falling < 0) {
			// from wherever its rise had reached, so a piece barely begun is gone the sooner
			this.falling = Math.round((1.0F - this.voice) * FALL);
		}
	}

	/** Wanted again while it falls away: it rises back instead of stopping. */
	public void keep() {
		if (this.falling >= 0) {
			this.risen = Math.round(this.voice * RISE);
			this.falling = -1;
		}
	}

	public boolean fallingAway() {
		return this.falling >= 0;
	}

	@Override
	public boolean canStartSilent() {
		return true;
	}

	@Override
	public void tick() {
		if (this.falling >= 0) {
			this.falling++;
			this.voice = Math.max(SILENT, 1.0F - (float) this.falling / FALL);
			if (this.falling >= FALL) {
				this.stop();
			}
		} else if (this.risen < RISE) {
			this.risen++;
			this.voice = Math.max(SILENT, (float) this.risen / RISE);
		}
		this.volume = Math.max(SILENT, this.voice * ComradeChord.hush() * (this.calm ? share(Pressure.tension()) : 1.0F));
	}
}
