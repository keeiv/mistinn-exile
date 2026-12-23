package life.shizune.mistinn.client.mixin;

import life.shizune.mistinn.client.death.MissionEndScreen;
import life.shizune.mistinn.client.grid.GridPanel;
import life.shizune.mistinn.client.grid.HunterScreen;
import life.shizune.mistinn.client.multiplayer.HostRoomScreen;
import life.shizune.mistinn.client.title.MistinnTitleScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.WorldOptionsScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Swaps vanilla screens for the mod's own wherever the game opens them: the title screen always, and
 * for hunters (not creative) the inventory and the death screen, which plays the death scene.
 */
@Mixin(Gui.class)
public abstract class ScreenSwapMixin {
	@ModifyVariable(method = "setScreen", at = @At("HEAD"), argsOnly = true)
	private Screen mistinn$ourScreens(final Screen screen) {
		return mistinn$ours(screen);
	}

	/** Asked for no screen while the hunter is dead, the game makes its own death screen in here. */
	@ModifyVariable(method = "setScreen", at = @At("STORE"), argsOnly = true)
	private Screen mistinn$madeHere(final Screen screen) {
		return mistinn$ours(screen);
	}

	@Unique
	private static Screen mistinn$ours(final Screen screen) {
		if (screen == null) {
			return null;
		}
		if (screen.getClass() == TitleScreen.class) {
			return new MistinnTitleScreen();
		}
		Minecraft mc = Minecraft.getInstance();
		if (screen.getClass() == WorldOptionsScreen.class && mc.gui.screen() instanceof PauseScreen pause
			&& mc.getSingleplayerServer() != null) {
			return new HostRoomScreen(pause, mc.getSingleplayerServer());
		}
		// the thirteenth has no death screen: its face, then dark
		if (screen.getClass() == DeathScreen.class && mc.player != null && life.shizune.mistinn.client.path.ThirteenthClient.dying()) {
			return life.shizune.mistinn.client.path.ThirteenthClient.death();
		}
		// death plays its scene, then ends the mission
		if (screen.getClass() == DeathScreen.class && mc.player != null && GridPanel.active()) {
			DeathScreenAccessor vanilla = (DeathScreenAccessor) screen;
			return new MissionEndScreen(vanilla.mistinn$cause(), vanilla.mistinn$hardcore(), mc.player);
		}
		if (screen.getClass() == InventoryScreen.class && mc.player != null && GridPanel.active()) {
			return new HunterScreen(mc.player);
		}
		return screen;
	}
}
