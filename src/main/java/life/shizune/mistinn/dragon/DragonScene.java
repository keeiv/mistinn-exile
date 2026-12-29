package life.shizune.mistinn.dragon;

import net.minecraft.server.level.ServerLevel;

/** Something it goes through as it is told to, tick by tick, with its own mind asleep and nothing able to hurt it. */
@FunctionalInterface
public interface DragonScene {
	/** Has it do what it does on this tick of the scene, the first of them 0, or less where nobody sees it yet. */
	void play(ServerLevel level, WhiteDragon dragon, int tick);
}
