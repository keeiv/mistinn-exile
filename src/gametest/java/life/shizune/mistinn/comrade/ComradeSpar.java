package life.shizune.mistinn.comrade;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import life.shizune.mistinn.dragon.DragonOmen;
import life.shizune.mistinn.dragon.WhiteDragon;
import life.shizune.mistinn.registry.DragonEntities;
import life.shizune.mistinn.stamina.StaminaService;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Those who come along, put beside a hunter in a sparring match against the white dragon, with all that they do written down. */
public final class ComradeSpar {
	/** Everything they think with. */
	public static final List<String> THINKS = List.of("comrade/Comrade", "comrade/ComradeActs", "comrade/ComradeArts", "comrade/ComradeBand", "comrade/ComradeBreath", "comrade/ComradeDodge",
		"comrade/ComradeEyes", "comrade/ComradeFalls", "comrade/ComradeHorn", "comrade/ComradeSongs", "comrade/ComradeGreat", "comrade/ComradeAids",
		"comrade/ComradeFeet", "comrade/ComradeKit", "comrade/ComradeMind", "comrade/ComradeMove", "comrade/ComradePost", "comrade/ComradeWays", "comrade/ComradeWho",
		"comrade/ComradeVoice", "comrade/ComradeWatch", "comrade/ComradeWord", "comrade/ComradeLog", "comrade/ComradeLines", "comrade/ComradeSaid",
		"comrade/ComradeShow", "comrade/ComradeTake", "comrade/ComradeArrow", "comrade/ComradeArm", "comrade/ComradeParty",
		"dragon/DragonOmen", "dragon/DragonCrowd");

	/** What one of them came to. */
	private static final class Told {
		final Map<ComradeMove, Integer> moves = new EnumMap<>(ComradeMove.class);
		final List<String> lines = new ArrayList<>();
		final List<ComradeArm> arms = new ArrayList<>();
		ComradeMove last;
		int start = -1;
		int running;
		int walking;
		int down;
		int stuck;
		int longest;
		int near;
		double breath;
		Vec3 was = Vec3.ZERO;
	}

	public final ComradeBand band;
	public final List<String> wrong = new ArrayList<>();
	private final WhiteDragon dragon;
	private final ServerPlayer hunter;
	private final Map<Comrade, Told> all = new java.util.LinkedHashMap<>();
	/** Whether the hunter strikes as well, and whether they never have any breath. */
	public boolean answers;
	public boolean breathless;
	/** Whether it is to run its course, and not be kept at the same stretch of the fight. */
	public boolean whole;
	private int tick;
	private int times = -1;
	private int hunters;
	private int others;
	private float health;
	private float done;

	public ComradeSpar(final WhiteDragon dragon, final ServerPlayer hunter) {
		this.dragon = dragon;
		this.hunter = hunter;
		this.band = new ComradeBand(dragon, hunter, 1.0F);
		this.health = dragon.getHealth();
	}

	/** What of the takes does not go with the moves they are of. */
	public static List<String> takes() {
		List<String> wrong = new ArrayList<>();
		for (ComradeMove move : ComradeMove.values()) {
			for (ComradeWho who : ComradeWho.values()) {
				if (move.who != null && move.who != who || move.arm != null && !who.may(List.of(move.arm))) {
					continue;
				}
				ComradeTake take = ComradeTake.of(move.clip(who));
				if (take.length <= 1.0F) {
					wrong.add(move + " has no take for " + who);
				} else if (move.kind != ComradeMove.Kind.DOWN && Math.abs(take.length - move.length) > 0.5F) {
					wrong.add(move + " is " + move.length + " long, and its take for " + who + " " + take.length);
				} else if (move.kind != ComradeMove.Kind.DOWN && take.held((int) take.length) < 0) {
					wrong.add(move + " ends with nothing in hand for " + who);
				}
				for (ComradeMove.Hit hit : move.hits) {
					if (hit.near() && hit.of() != ComradeMove.Of.SHOVE && move != ComradeMove.HORN_BELL && take.held(hit.tick()) < 0) {
						wrong.add(move + " strikes with nothing in hand at " + hit.tick());
					}
				}
			}
		}
		return wrong;
	}

	public Comrade joins(final ServerLevel level, final ComradeWho who, final ComradeArm... arms) {
		Comrade one = DragonEntities.COMRADE.create(level, EntitySpawnReason.COMMAND);
		Vec3 at = this.hunter.position().add(2.0 * this.all.size() - 2.0, 0.0, 4.0);
		one.snapTo(at.x, at.y, at.z, 180.0F, 0.0F);
		one.comes(who, List.of(arms), this.band);
		level.addFreshEntity(one);
		this.all.put(one, new Told());
		this.all.get(one).arms.addAll(List.of(arms));
		return one;
	}

	/** Whether the hunter has struck back in time, how often the dragon has been brought down between them, and how often they were hauled out. */
	public int answered() {
		return this.band.chord().struck;
	}

	public int stuns() {
		return this.band.chord().stuns;
	}

	public int hauls() {
		return this.band.aids().hauls;
	}

	/** How many songs were blown to the end. */
	public int blown() {
		return this.all.keySet().stream().mapToInt(one -> one.horn.blown.size()).sum();
	}

	/** How much of its health the hunter took, and how much they did. */
	public String dealt() {
		float theirs = this.dragon.getMaxHealth() * -DragonOmen.owed(this.dragon, 0.0F, 0.0F);
		return String.format(Locale.ROOT, "the hunter %.0f, they %.0f", this.dragon.getMaxHealth() - theirs, theirs);
	}

	/** What a blow of theirs is worth just now, beside a hunter's. */
	public float share() {
		return this.band.share();
	}

	/** One tick looked at. */
	public void goes(final ServerLevel level) {
		this.tick++;
		if (this.breathless) {
			StaminaService.spend(this.hunter, 200.0F);
		}
		if (this.answers && this.tick % 12 == 0) {
			// a hunter who goes on striking, as one does
			float before = this.dragon.getHealth();
			this.dragon.damageCooldownTime = 0;
			this.dragon.hurtServer(level, this.hunter.damageSources().playerAttack(this.hunter), 1.0F);
			this.health -= before - this.dragon.getHealth();
		}
		// whoever fights it has their eyes on it
		this.hunter.lookAt(EntityAnchorArgument.Anchor.EYES, this.dragon.where("head"));
		this.done += Math.max(0.0F, this.health - this.dragon.getHealth());
		if (!this.whole && this.dragon.getHealth() < this.dragon.getMaxHealth() * 0.9F) {
			// it is kept at the same stretch of the fight all along
			this.dragon.setHealth(this.dragon.getMaxHealth() * 0.95F);
		}
		this.health = this.dragon.getHealth();
		if (this.dragon.times() != this.times) {
			this.times = this.dragon.times();
			LivingEntity meant = DragonOmen.of(this.dragon).meant;
			if (meant instanceof Player) {
				this.hunters++;
			} else if (meant instanceof Comrade) {
				this.others++;
			}
		}
		this.all.forEach((one, told) -> {
			ComradeMove move = one.move();
			if (move != null && one.moveStart() != told.start) {
				told.start = one.moveStart();
				told.moves.merge(move, 1, Integer::sum);
				told.lines.add(String.format(Locale.ROOT, "%5d %s at %s, the dragon at %s %.2f, %.1f off, breath %.0f, health %.0f", this.tick, move, one.mind.post.quarter(), this.dragon.doing(),
					this.dragon.moment(), one.position().subtract(this.dragon.position()).horizontalDistance(), one.breath.left(), one.getHealth()));
			}
			if (one.fallen()) {
				told.down++;
			}
			if (!told.arms.contains(one.arm())) {
				this.wrong.add(this.tick + ": " + one.who() + " has a " + one.arm() + " they never brought");
			}
			double went = one.position().subtract(told.was).horizontalDistance();
			told.running += one.feet.running() ? 1 : 0;
			told.walking += move == null && !one.feet.running() && went > 0.05 ? 1 : 0;
			told.stuck = move == null && one.feet.to() != null && went < 0.02 && one.mind.post.quarter() != null ? told.stuck + 1 : 0;
			told.longest = Math.max(told.longest, told.stuck);
			told.near += one.distanceTo(this.hunter) < 1.6F ? 1 : 0;
			told.breath += one.breath.left();
			told.was = one.position();
			if (one.position().y < this.hunter.getY() - 1.5 || Double.isNaN(one.getX())) {
				this.wrong.add(this.tick + ": " + one.who() + " has gone through the ground");
			}
			if (!DragonOmen.inside(this.dragon, one.position().lerp(DragonOmen.middle(this.dragon), 0.08))) {
				this.wrong.add(this.tick + ": " + one.who() + " has left the ground of the fight");
			}
		});
	}

	/** What there is to say of it all. */
	public String told(final int lines) {
		StringBuilder out = new StringBuilder();
		out.append(String.format(Locale.ROOT, "%d ticks, meant for the hunter %d, for the others %d; done to it %.1f, %.2f a minute%n", this.tick, this.hunters, this.others, this.done,
			this.done * 1200.0 / this.tick));
		this.all.forEach((one, told) -> {
			ComradeMind.Score score = one.mind.score;
			out.append(String.format(Locale.ROOT, "  %s: blows %d landed %d, shown %d, answers %d, struck %d, fell %d, needles left %d, helped %d;"
				+ " ran %.2f, walked %.2f, down %.2f of the time, stood still %d at most, by the hunter %.2f, breath %.0f on the whole%n  %s%n",
				one.who(), score.blows, score.landed, score.shows, score.answers, score.hurts, one.fell(),
				one.kit.needles(), score.helps, told.running / (double) this.tick, told.walking / (double) this.tick, told.down / (double) this.tick, told.longest,
				told.near / (double) this.tick, told.breath / this.tick, told.moves));
			ComradeGreat chord = one.band().chord();
			ComradeAids aids = one.band().aids();
			out.append(String.format(Locale.ROOT, "    hauled %d, offered %d, lifted %d, warded %d%n", aids.hauls, aids.offers, aids.lifts, aids.wards));
			out.append(String.format(Locale.ROOT, "    blew %s, broke off %d; together %d, answered %d, lost %d, broken into %d, brought down %d%n", one.horn.blown, one.horn.broken,
				chord.times, chord.struck, chord.lost, chord.brokenInto, chord.stuns));
			told.lines.stream().limit(lines).forEach(line -> out.append("    ").append(line).append(System.lineSeparator()));
		});
		ComradeVoice voice = this.band.voice();
		out.append(String.format(Locale.ROOT, "  said %d, spoken over %d, talk broken off %d%n", voice.told.size(), voice.cut, voice.broken));
		voice.told.forEach(line -> out.append("    ").append(line).append(System.lineSeparator()));
		return out.toString();
	}

	/** What share of all that was meant for anybody was meant for the hunter. */
	public double hunters() {
		return this.hunters / (double) Math.max(1, this.hunters + this.others);
	}

	public int landed() {
		return this.all.keySet().stream().mapToInt(one -> one.mind.score.landed).sum();
	}

	public int hurts() {
		return this.all.keySet().stream().mapToInt(one -> one.mind.score.hurts).sum();
	}

	/** What they did to it between them, in points of its health. */
	public float done() {
		return this.done;
	}

	public void ends() {
		this.all.keySet().forEach(Comrade::discard);
	}
}
