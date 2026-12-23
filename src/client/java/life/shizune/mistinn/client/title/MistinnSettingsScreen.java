package life.shizune.mistinn.client.title;

import java.util.List;
import java.util.function.Consumer;
import life.shizune.mistinn.client.ClientSettings;
import life.shizune.mistinn.client.ContentLevel;
import life.shizune.mistinn.client.path.ThoughtClient;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/** 霧岸設定: the hunter's own switches for this mod: how much of the horror they want, whether the camera swings,
 * whether sound is heard as the place makes it, whether a light in the hand lights the ground, whether being hunted is
 * felt, whether the minimap is up, and the way to the title screen's hunter (主選單立繪). Opened from the title screen
 * and from the pause menu. */
public class MistinnSettingsScreen extends Screen {
	private static final int W = 300;
	private static final int HALF = 148;
	/** As wide as the pause menu's own widest buttons. */
	private static final int PAUSE_W = 204;
	private final Screen parent;

	public MistinnSettingsScreen(final Screen parent) {
		super(Component.translatable("settings.mistinn.title"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		int x = (this.width - W) / 2;
		// six rows and the title, kept within a screen as short as the game allows (240 high at its largest scale)
		int y = this.height / 2 - 70;
		this.addRenderableWidget(CycleButton.builder((ContentLevel level) -> Component.translatable(level.key()), ContentLevel.current())
			.withValues(ContentLevel.values())
			.withTooltip(level -> Tooltip.create(Component.translatable(level.about())))
			.create(x, y, W, 20, Component.translatable("settings.mistinn.content"), (button, level) -> ContentLevel.set(level)));
		this.addRenderableWidget(switchFor(ClientSettings.SWING_CAMERA, "settings.mistinn.swing_camera", x, y + 26));
		this.addRenderableWidget(switchFor(ClientSettings.ACOUSTICS, "settings.mistinn.acoustics", x + W - HALF, y + 26));
		this.addRenderableWidget(switchFor(ClientSettings.HELD_LIGHT, "settings.mistinn.held_light", x, y + 52));
		this.addRenderableWidget(switchFor(ClientSettings.PRESSURE, "settings.mistinn.pressure", x + W - HALF, y + 52));
		this.addRenderableWidget(switchFor(ThoughtClient.on(), "settings.mistinn.developer", x, y + 78, ThoughtClient::set));
		this.addRenderableWidget(switchFor(ThoughtClient.plain(), "settings.mistinn.plain_words", x + W - HALF, y + 78, on -> ClientSettings.set(ClientSettings.PLAIN_WORDS, on)));
		this.addRenderableWidget(Button.builder(Component.translatable("portrait.mistinn.open"),
			b -> this.minecraft.gui.setScreen(new life.shizune.mistinn.client.title.portrait.PortraitScreen(this))).bounds(x + W - HALF, y + 104, HALF, 20).build());
		this.addRenderableWidget(switchFor(ClientSettings.MINIMAP, "settings.mistinn.minimap", x, y + 104));
		this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> this.onClose()).bounds(x, y + 134, W, 20).build());
	}

	/** Puts the way in under the pause menu's last button, so nothing here needs the world left to be changed. */
	public static void register() {
		ScreenEvents.AFTER_INIT.register((minecraft, screen, width, height) -> {
			if (screen instanceof PauseScreen pause && pause.showsPauseMenu()) {
				List<AbstractWidget> widgets = Screens.getWidgets(screen);
				int foot = widgets.stream().filter(widget -> widget instanceof Button).mapToInt(AbstractWidget::getBottom).max().orElse(height / 2);
				widgets.add(Button.builder(Component.translatable("settings.mistinn.title"), b -> minecraft.gui.setScreen(new MistinnSettingsScreen(screen)))
					.bounds(width / 2 - PAUSE_W / 2, Math.min(foot + 4, height - 22), PAUSE_W, 20).build());
			}
		});
	}

	private static CycleButton<Boolean> switchFor(final String key, final String label, final int x, final int y) {
		return switchFor(ClientSettings.on(key), label, x, y, on -> ClientSettings.set(key, on));
	}

	private static CycleButton<Boolean> switchFor(final boolean now, final String label, final int x, final int y, final Consumer<Boolean> set) {
		return CycleButton.onOffBuilder(now)
			.withTooltip(on -> Tooltip.create(life.shizune.mistinn.text.KeyNames.say(label + ".tooltip")))
			.create(x, y, HALF, 20, Component.translatable(label), (button, on) -> set.accept(on));
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float a) {
		super.extractRenderState(g, mouseX, mouseY, a);
		g.text(this.font, this.title, (this.width - this.font.width(this.title)) / 2, this.height / 2 - 88, 0xFFE4DED0, true);
	}

	@Override
	public void onClose() {
		if (this.minecraft != null) {
			this.minecraft.gui.setScreen(this.parent);
		}
	}
}
