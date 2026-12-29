package life.shizune.mistinn.dragon;

import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** What a test may see of the white dragon that nobody else is told. */
public final class DragonWatch {
	/** The middle of its skull, as it lies at rest. */
	private static final Vector3f SKULL = new Vector3f(0.0F, 12.1F, 12.4F);

	private DragonWatch() {
	}

	/** How far each quarter is toward breaking, in their own order. */
	public static double[] worn(final WhiteDragon dragon) {
		double[] all = new double[DragonQuarter.values().length];
		for (DragonQuarter quarter : DragonQuarter.values()) {
			all[quarter.ordinal()] = dragon.broken(quarter) ? 1.0 : dragon.wounds().toward(quarter);
		}
		return all;
	}

	/** Sets it to fight as it does at this stretch of the fight, with its lamps lit. */
	public static void fights(final WhiteDragon dragon, final DragonPhase phase) {
		dragon.fate(phase);
		dragon.light(phase.lamps);
	}

	/** Lets it at whoever is there, as the breath before a fight ends. */
	public static void begins(final WhiteDragon dragon) {
		dragon.rouse(4, 2, 1.0F);
	}

	/** Lets nothing of it break however long it is struck: what breaks goes by shares of its whole health. */
	public static void hardens(final WhiteDragon dragon) {
		dragon.getAttribute(Attributes.MAX_HEALTH).setBaseValue(life.shizune.mistinn.team.PartyScale.CEILING);
		dragon.setHealth(dragon.getMaxHealth());
	}

	/** What it is about, in a few words. */
	public static String told(final WhiteDragon dragon) {
		return dragon.doing() + " at " + dragon.position() + (dragon.aloft() ? " aloft" : "") + ", health " + dragon.getHealth();
	}

	/** Where its skull is drawn. */
	public static Vec3 skull(final WhiteDragon dragon) {
		return dragon.where(dragon.body().pose.bones.find("head"), SKULL);
	}
}
