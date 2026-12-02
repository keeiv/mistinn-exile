package life.shizune.mistinn.client.title;

import life.shizune.mistinn.client.ClientSettings;
import life.shizune.mistinn.client.ContentLevel;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.CommonComponents;

/** 霧岸設定: the hunter's own switches for this mod: how much of the horror they want, whether the camera swings,
 * whether sound is heard as the place makes it, and whether a light in the hand lights the ground. */
public class MistinnSettingsScreen extends Screen {
	private static final int W = 220;
	private final Screen parent;

	public MistinnSettingsScreen(final Screen parent) {
		super(Component.translatable("settings.mistinn.title"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		int x = (this.width - W) / 2;
		// six rows and the title, kept within a screen as short as the game allows (240 high at its largest scale)
		int y = this.height / 2 - 58;
		this.addRenderableWidget(CycleButton.builder((ContentLevel level) -> Component.translatable(level.key()), ContentLevel.current())
			.withValues(ContentLevel.values())
			.withTooltip(level -> Tooltip.create(Component.translatable(level.about())))
			.create(x, y, W, 20, Component.translatable("settings.mistinn.content"), (button, level) -> ContentLevel.set(level)));
		this.addRenderableWidget(switchFor(ClientSettings.SWING_CAMERA, "settings.mistinn.swing_camera", x, y + 26));
		this.addRenderableWidget(switchFor(ClientSettings.ACOUSTICS, "settings.mistinn.acoustics", x, y + 52));
		this.addRenderableWidget(switchFor(ClientSettings.HELD_LIGHT, "settings.mistinn.held_light", x, y + 78));
		this.addRenderableWidget(switchFor(ClientSettings.PRESSURE, "settings.mistinn.pressure", x, y + 104));
		this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> this.onClose()).bounds(x, y + 134, W, 20).build());
	}

	private static CycleButton<Boolean> switchFor(final String key, final String label, final int x, final int y) {
		return CycleButton.onOffBuilder(ClientSettings.on(key))
			.withTooltip(on -> Tooltip.create(Component.translatable(label + ".tooltip")))
			.create(x, y, W, 20, Component.translatable(label), (button, on) -> ClientSettings.set(key, on));
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float a) {
		super.extractRenderState(g, mouseX, mouseY, a);
		g.text(this.font, this.title, (this.width - this.font.width(this.title)) / 2, this.height / 2 - 76, 0xFFE4DED0, true);
	}

	@Override
	public void onClose() {
		if (this.minecraft != null) {
			this.minecraft.gui.setScreen(this.parent);
		}
	}
}
