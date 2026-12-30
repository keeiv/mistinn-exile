package life.shizune.mistinn.thorn;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import life.shizune.mistinn.hunt.GreatBeast;
import net.minecraft.server.level.ServerPlayer;

/** Sets down, tick by tick, what an uninvited one makes of a hunt: one line whenever it takes up something else. */
public final class ThornTale {
	private final Thorncrown crown;
	private final GreatBeast prey;
	private final ServerPlayer hunter;
	private final List<String> lines = new ArrayList<>();
	private String was = "";
	private int tick;
	private float had;
	private int own;
	private float took;

	public ThornTale(final Thorncrown crown, final GreatBeast prey, final ServerPlayer hunter) {
		this.crown = crown;
		this.prey = prey;
		this.hunter = hunter;
		this.had = prey.getHealth();
	}

	/** One tick has gone by; {@code hunted} is what the hunter has just taken off the beast. */
	public void step(final float hunted) {
		this.tick++;
		float left = this.prey.getHealth();
		float byIt = this.had - left - hunted;
		this.had = left;
		if (byIt > 0.5F) {
			this.own++;
			this.took += byIt;
			this.lines.add(String.format(Locale.ROOT, "%5d   takes %.1f off it with %s at %.2f, %.0f left", this.tick, byIt, this.crown.doing(), this.crown.moment(), left));
		}
		String now = (this.crown.isRemoved() ? "GONE" : this.crown.errand().about().name() + " " + this.crown.doing());
		if (!now.equals(this.was)) {
			this.was = now;
			this.lines.add(String.format(Locale.ROOT, "%5d %-28s from the beast %.1f, from the hunter %.1f, beast %.0f, hunter %.0f, itself %.0f, score %s",
				this.tick, now, this.crown.distanceTo(this.prey),
				this.crown.distanceTo(this.hunter), left, this.hunter.getHealth(), this.crown.getHealth(), this.crown.will().ears().now()));
		}
	}

	public int blows() {
		return this.own;
	}

	public float took() {
		return this.took;
	}

	public String told(final String name) {
		return "[thorn tale] " + name + "\n  " + String.join("\n  ", this.lines);
	}
}
