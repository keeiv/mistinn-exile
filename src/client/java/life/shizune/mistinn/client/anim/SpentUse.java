package life.shizune.mistinn.client.anim;

import net.minecraft.client.Minecraft;

/**
 * A use key still held after the blow it was drawing has been broken off by a roll, a slide or a silk art. The weapon may
 * be drawn again with it; what the other hand holds (a torch, a block, a drink) is not used by a press never meant for it.
 */
public final class SpentUse {
	private static boolean spent;

	private SpentUse() {
	}

	/** The charge has just been broken off, its key perhaps still down. */
	public static void begin() {
		spent = Minecraft.getInstance().options.keyUse.isDown();
	}

	/** Whether the press now down belonged to a charge that is over; forgotten once the key has been let go. */
	public static boolean held() {
		if (spent && !Minecraft.getInstance().options.keyUse.isDown()) {
			spent = false;
		}
		return spent;
	}

	/** Called every tick, so that letting go between two uses is not missed. */
	public static void tick() {
		held();
	}
}
