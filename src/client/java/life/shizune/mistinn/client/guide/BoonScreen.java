package life.shizune.mistinn.client.guide;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.client.achievement.ClientAchievements;
import life.shizune.mistinn.client.tier.TierText;
import life.shizune.mistinn.tier.Tier;
import life.shizune.mistinn.trial.Boon;
import life.shizune.mistinn.trial.Boons;
import life.shizune.mistinn.trial.Tally;
import life.shizune.mistinn.trial.Trial;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import org.jspecify.annotations.Nullable;

/**
 * The skills that are not on the chart: one from each of the hardest challenges, a row to a road and the last below them.
 * What each does, where it comes from and how far the hunter has come is under the pointer; a click lays one aside, or
 * takes it up again.
 */
public class BoonScreen extends Screen {
	private static final int CELL = 26;
	private static final int STEP = 30;
	private static final int ROW = 44;
	/** From a row's name to its pictures. */
	private static final int UNDER_NAME = 12;
	private static final int BAND = 20;
	private static final int BACKGROUND = 0xF0141210;
	private static final int BAND_FILL = 0xC0000000;
	private static final int WORDS = 0xFFE8DCC0;
	private static final int FADED = 0xFF9A9080;
	private static final int IN_USE = 0xFFFFFFFF;
	private static final int ASIDE = 0xFF9C9C9C;
	private static final int UNKNOWN = 0xFF4C4C4C;
	private static final int GOOD = 0x9FD08A;

	private final @Nullable Screen back;

	public BoonScreen(final @Nullable Screen back) {
		super(Component.translatable("gui.mistinn.boons.title"));
		this.back = back;
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void onClose() {
		this.minecraft.gui.setScreen(this.back);
	}

	/** Where a challenge's skill is, from the left and from the top. */
	public int[] place(final Trial trial) {
		int perRow = Trial.Road.BLADE.trials().size();
		int left = (this.width - (perRow - 1) * STEP - CELL) / 2;
		int all = Trial.Road.values().length * ROW + CELL;
		int top = BAND + Math.max(4, (this.height - 2 * BAND - all) / 2);
		if (trial.road == null) {
			return new int[] {(this.width - CELL) / 2, top + Trial.Road.values().length * ROW};
		}
		return new int[] {left + trial.road.trials().indexOf(trial) * STEP, top + trial.road.ordinal() * ROW + UNDER_NAME};
	}

	private @Nullable Trial under(final double mx, final double my) {
		for (Trial trial : Trial.values()) {
			int[] at = this.place(trial);
			if (mx >= at[0] && mx < at[0] + CELL && my >= at[1] && my < at[1] + CELL) {
				return trial;
			}
		}
		return null;
	}

	private static boolean earned(final Trial trial) {
		return ClientAchievements.has(trial.advancement());
	}

	@Override
	public boolean mouseClicked(final MouseButtonEvent event, final boolean doubleClick) {
		Trial trial = this.under(event.x(), event.y());
		LocalPlayer player = this.minecraft.player;
		if (trial == null || player == null || !earned(trial)) {
			return super.mouseClicked(event, doubleClick);
		}
		boolean up = !Boons.has(player, trial.boon);
		ClientPlayNetworking.send(new Boons.TakePayload(trial.boon.id, up));
		this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK.value(), up ? 1.1F : 0.8F));
		return true;
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float a) {
		LocalPlayer player = this.minecraft.player;
		if (player == null) {
			return;
		}
		g.fill(0, 0, this.width, this.height, BACKGROUND);
		int known = 0;
		for (Trial trial : Trial.values()) {
			known += earned(trial) ? 1 : 0;
			this.cell(g, player, trial);
		}
		for (Trial.Road road : Trial.Road.values()) {
			int[] at = this.place(road.trials().getFirst());
			g.text(this.font, Component.translatable(road.key()), at[0], at[1] - UNDER_NAME + 1, WORDS, false);
		}
		g.fill(0, 0, this.width, BAND, BAND_FILL);
		g.fill(0, this.height - BAND, this.width, this.height, BAND_FILL);
		g.text(this.font, this.title, 8, 6, WORDS, true);
		Component count = Component.translatable("gui.mistinn.boons.count", known, Trial.values().length);
		g.text(this.font, count, this.width - 8 - this.font.width(count), 6, WORDS, false);
		Component hint = Component.translatable("gui.mistinn.boons.hint");
		g.text(this.font, hint, (this.width - this.font.width(hint)) / 2, this.height - BAND + 6, FADED, false);
		super.extractRenderState(g, mouseX, mouseY, a);
		Trial over = this.under(mouseX, mouseY);
		if (over != null) {
			g.setTooltipForNextFrame(this.font, describe(player, over), Optional.empty(), mouseX, mouseY);
		}
	}

	private void cell(final GuiGraphicsExtractor g, final LocalPlayer player, final Trial trial) {
		int[] at = this.place(trial);
		boolean used = Boons.has(player, trial.boon);
		Identifier frame = Mistinn.id("trial/" + (trial.road == null ? "last" : "frame") + (used ? "_done" : ""));
		g.blitSprite(RenderPipelines.GUI_TEXTURED, frame, at[0], at[1], CELL, CELL);
		g.blit(RenderPipelines.GUI_TEXTURED, Mistinn.id("textures/item/trial/" + trial.id + ".png"), at[0] + 5, at[1] + 5, 0.0F, 0.0F, 16, 16, 16, 16, 16, 16,
			used ? IN_USE : earned(trial) ? ASIDE : UNKNOWN);
	}

	private static List<Component> describe(final LocalPlayer player, final Trial trial) {
		Boon boon = trial.boon;
		List<Component> lines = new ArrayList<>();
		lines.add(TierText.run("", Component.translatable(boon.key()), Tier.VII));
		lines.add(Component.translatable(boon.descriptionKey()).withColor(Tier.VII.along(1.0F)));
		if (!earned(trial)) {
			lines.add(Component.translatable("gui.mistinn.boons.from", Component.translatable(trial.key())).withStyle(ChatFormatting.WHITE));
			lines.add(Component.translatable(trial.descriptionKey()).withStyle(ChatFormatting.GRAY));
			Component progress = trial.progress(Tally.of(player, trial));
			if (progress != null) {
				lines.add(Component.translatable("gui.mistinn.boons.progress", progress).withStyle(ChatFormatting.GRAY));
			}
		} else if (Boons.dormant(player)) {
			lines.add(Component.translatable("gui.mistinn.boons.still").withStyle(ChatFormatting.GRAY));
		} else {
			boolean used = Boons.has(player, boon);
			lines.add(Component.translatable(used ? "gui.mistinn.boons.on" : "gui.mistinn.boons.off").withColor(used ? GOOD : ASIDE));
		}
		return lines;
	}
}
