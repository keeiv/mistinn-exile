package life.shizune.mistinn.client.hunt;

import java.util.List;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.awakening.Awakening;
import life.shizune.mistinn.awakening.Trait;
import life.shizune.mistinn.awakening.Unbinding;
import life.shizune.mistinn.grid.Carried;
import life.shizune.mistinn.registry.MistinnAttachments;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * 醒刃台 as it is read: on the left the five steps of the weapon in hand, three traits to each and the one it has marked; on the
 * right the one picked, what it does and what it costs. The server decides.
 */
public final class UnbindingScreen extends Screen {
	private static final int WIDTH = 312;
	private static final int HEIGHT = 196;
	private static final int LIST = 118;
	/** The room the words on the right have. */
	public static final int PAGE = WIDTH - LIST - 20;
	/** How many lines a trait's sentence may take before it meets what the trait costs. */
	public static final int LINES = 7;
	private static final int ROW = 33;
	private static final int CELL = 28;
	private static final int ICON = 16;
	private static final int PANEL = 0xF0101014;
	private static final int EDGE = 0xFF7A5C28;
	private static final int TITLE = 0xFFE8B84A;
	private static final int TEXT = 0xFFEDE6D8;
	private static final int DIM = 0xFF9A948A;
	private static final int RED = 0xFFD8453C;
	private static final int CLOSED = 0x60FFFFFF;

	private final BlockPos stand;
	private Trait picked = Trait.at(1).getFirst();
	private int left;
	private int top;
	private Button take;

	public UnbindingScreen(final BlockPos stand) {
		super(Component.translatable("block.mistinn.unbinding_stand"));
		this.stand = stand;
	}

	@Override
	protected void init() {
		this.left = (this.width - WIDTH) / 2;
		this.top = Math.max(2, (this.height - HEIGHT) / 2);
		this.take = this.addRenderableWidget(Button.builder(Component.empty(), b -> ClientPlayNetworking.send(new Unbinding.AskPayload(this.stand, this.picked)))
			.bounds(this.left + WIDTH - 98, this.top + HEIGHT - 28, 90, 20).build());
		this.pick(this.next());
	}

	/** The first trait of the step that comes next, or the last one taken. */
	private Trait next() {
		List<Trait> traits = Awakening.traits(this.weapon());
		return traits.size() < Unbinding.MOST ? Trait.at(traits.size() + 1).getFirst() : traits.getLast();
	}

	private ItemStack weapon() {
		return this.minecraft.player == null ? ItemStack.EMPTY : this.minecraft.player.getMainHandItem();
	}

	public void pick(final Trait trait) {
		this.picked = trait;
		this.tick();
	}

	@Override
	public void tick() {
		Player hunter = this.minecraft.player;
		if (hunter == null || !Awakening.takes(hunter.getMainHandItem())) {
			this.onClose();
			return;
		}
		List<Trait> traits = Awakening.traits(hunter.getMainHandItem());
		Unbinding.Result result = Unbinding.allowed(hunter, this.picked);
		this.take.active = result == Unbinding.Result.DONE;
		String word = result == Unbinding.Result.SAME ? "has" : traits.size() >= this.picked.step ? "anew" : "take";
		this.take.setMessage(Component.translatable("gui.mistinn.unbinding." + word));
	}

	private int cellX(final int i) {
		return this.left + 28 + i * CELL;
	}

	private int cellY(final int step) {
		return this.top + 26 + (step - 1) * ROW;
	}

	@Override
	public boolean mouseClicked(final MouseButtonEvent event, final boolean doubled) {
		for (int step = 1; step <= Unbinding.MOST; step++) {
			List<Trait> three = Trait.at(step);
			for (int i = 0; i < three.size(); i++) {
				if (event.x() >= this.cellX(i) && event.x() < this.cellX(i) + CELL - 2 && event.y() >= this.cellY(step) && event.y() < this.cellY(step) + CELL - 2) {
					this.pick(three.get(i));
					this.minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1.4F));
					return true;
				}
			}
		}
		return super.mouseClicked(event, doubled);
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float a) {
		g.fill(this.left - 1, this.top - 1, this.left + WIDTH + 1, this.top + HEIGHT + 1, EDGE);
		g.fill(this.left, this.top, this.left + WIDTH, this.top + HEIGHT, PANEL);
		g.text(this.font, this.title, this.left + 8, this.top + 7, TITLE, false);
		Component name = this.weapon().getHoverName();
		g.text(this.font, name, this.left + WIDTH - 8 - this.font.width(name), this.top + 7, DIM, false);
		g.fill(this.left + 6, this.top + 19, this.left + WIDTH - 6, this.top + 20, EDGE);
		g.fill(this.left + LIST + 2, this.top + 24, this.left + LIST + 3, this.top + HEIGHT - 6, EDGE);
		List<Trait> traits = Awakening.traits(this.weapon());
		for (int step = 1; step <= Unbinding.MOST; step++) {
			this.row(g, step, traits);
		}
		this.page(g, traits);
		super.extractRenderState(g, mouseX, mouseY, a);
	}

	private void row(final GuiGraphicsExtractor g, final int step, final List<Trait> traits) {
		boolean open = step <= traits.size() + 1;
		g.text(this.font, String.valueOf(step), this.left + 12, this.cellY(step) + 9, open ? TITLE : DIM, false);
		List<Trait> three = Trait.at(step);
		for (int i = 0; i < three.size(); i++) {
			Trait trait = three.get(i);
			int x = this.cellX(i);
			int y = this.cellY(step);
			boolean has = traits.contains(trait);
			if (has || trait == this.picked) {
				g.fill(x, y, x + CELL - 2, y + CELL - 2, trait == this.picked ? TEXT : TITLE);
				g.fill(x + 1, y + 1, x + CELL - 3, y + CELL - 3, has ? 0xFF6A4E1C : 0xFF1C1C24);
			}
			g.blit(RenderPipelines.GUI_TEXTURED, Mistinn.id("textures/gui/trait/" + trait.id() + ".png"), x + 5, y + 5, 0.0F, 0.0F, ICON, ICON, ICON, ICON,
				open && (has || traits.size() < step) ? 0xFFFFFFFF : open ? 0xB0FFFFFF : CLOSED);
		}
	}

	private void page(final GuiGraphicsExtractor g, final List<Trait> traits) {
		int x = this.left + LIST + 11;
		g.text(this.font, this.picked.title(), x, this.top + 27, TITLE, false);
		int y = this.top + 41;
		for (FormattedCharSequence line : this.font.split(this.picked.told(this.minecraft.player.getMainHandItem()), PAGE)) {
			g.text(this.font, line, x, y, TEXT, false);
			y += 10;
		}
		Player hunter = this.minecraft.player;
		if (hunter == null || traits.contains(this.picked)) {
			return;
		}
		int foot = this.top + HEIGHT - 80;
		if (traits.size() < this.picked.step - 1) {
			g.text(this.font, Component.translatable("gui.mistinn.unbinding.closed"), x, foot, DIM, false);
		}
		Unbinding.Cost cost = Unbinding.cost(this.weapon(), this.picked);
		int salt = hunter.getAttachedOrElse(MistinnAttachments.SALT, 0);
		g.text(this.font, Component.translatable("gui.mistinn.unbinding.salt", cost.salt()), x, this.top + HEIGHT - 22, salt >= cost.salt() || hunter.isCreative() ? TEXT : RED, false);
		if (cost.ofKind() > 0) {
			int have = Carried.count(hunter, cost.kind().item());
			this.need(g, x, foot + 12, new ItemStack(cost.kind().item()), new ItemStack(cost.kind().item()).getHoverName(), have, cost.ofKind());
			int others = Math.max(0, Unbinding.hearts(hunter) - Math.min(have, cost.ofKind()));
			this.need(g, x, foot + 30, ItemStack.EMPTY, Component.translatable("gui.mistinn.unbinding.any"), others, cost.ofAny());
		}
	}

	/** One line of what is asked for: what it is, how many the hunter has and how many it takes. */
	private void need(final GuiGraphicsExtractor g, final int x, final int y, final ItemStack stack, final Component name, final int have, final int need) {
		if (!stack.isEmpty()) {
			g.item(stack, x - 2, y);
		}
		g.text(this.font, name, x + 18, y + 4, TEXT, false);
		String count = Math.min(have, 99) + "/" + need;
		g.text(this.font, count, this.left + WIDTH - 8 - this.font.width(count), y + 4, have >= need ? TEXT : RED, false);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
