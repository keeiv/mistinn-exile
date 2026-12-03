package life.shizune.mistinn.client.title.portrait;

import it.unimi.dsi.fastutil.doubles.DoubleConsumer;
import java.util.function.DoubleSupplier;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/** A slider over a number from one end to another, shown as a percentage, reading and writing it through two hooks. */
final class PortraitSlider extends AbstractSliderButton {
	private final String key;
	private final double min;
	private final double max;
	private final DoubleSupplier get;
	private final DoubleConsumer set;

	PortraitSlider(final int x, final int y, final int w, final String key, final double min, final double max, final DoubleSupplier get,
		final DoubleConsumer set) {
		super(x, y, w, 20, Component.empty(), 0.0);
		this.key = key;
		this.min = min;
		this.max = max;
		this.get = get;
		this.set = set;
		this.sync();
	}

	/** Takes the number as it is now, after it was changed some other way (dragging the picture, the wheel). */
	void sync() {
		this.value = Mth.clamp((this.get.getAsDouble() - this.min) / (this.max - this.min), 0.0, 1.0);
		this.updateMessage();
	}

	@Override
	protected void updateMessage() {
		double number = this.min + this.value * (this.max - this.min);
		this.setMessage(Component.translatable(this.key, Math.round(number * 100.0) + "%"));
	}

	@Override
	protected void applyValue() {
		this.set.accept(this.min + this.value * (this.max - this.min));
	}
}
