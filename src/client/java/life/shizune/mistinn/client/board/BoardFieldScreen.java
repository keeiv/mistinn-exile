package life.shizune.mistinn.client.board;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import com.mojang.blaze3d.platform.InputConstants;

/**
 * The board as a hunter plays it: the pointer is free, and everything is done with it. The right button sends the
 * place somewhere or at something; Q, W and E do its three skills towards the pointer; B takes it home; S stops it;
 * the wheel brings the view nearer; Y lets the view go or holds it to the place again and the space bar brings it
 * back; P opens the box, Tab holds the table of every place open, and the small field in the corner can be pressed
 * to look or to walk there.
 */
public class BoardFieldScreen extends Screen {
	/** For whoever drives this without a mouse: the pointer stays where {@link #point} put it. */
	public static boolean driven;
	private double pointerX;
	private double pointerY;
	private boolean walking;
	private boolean looking;
	private boolean holding;
	private int held;
	private int away;

	public BoardFieldScreen() {
		super(Component.translatable("ground.mistinn.salt_board"));
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public boolean shouldCloseOnEsc() {
		return false;
	}

	@Override
	public void extractBackground(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float a) {
		// nothing between the hunter and the board
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float a) {
		if (!driven) {
			this.pointerX = mouseX;
			this.pointerY = mouseY;
		}
		BoardHud.draw(g, this.minecraft, (int) this.pointerX, (int) this.pointerY, this.minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false));
	}

	@Override
	public void tick() {
		// the field is a screen, so the game's own pause for a window left behind never comes: it is done here instead
		if (this.minecraft.options.pauseOnLostFocus && !this.minecraft.getWindow().isFocused() && !driven) {
			if (++this.away > 10) {
				this.minecraft.gui.setScreen(new PauseScreen(true));
				return;
			}
		} else {
			this.away = 0;
		}
		BoardView.tick(this.minecraft, this.pointerX, this.pointerY, this.width, this.height, this.holding);
		// the button held down: the place keeps after the pointer, the small field keeps the view under it
		if (this.walking && ++this.held % 4 == 0) {
			this.send(this.pointerX, this.pointerY, false);
		}
		if (this.looking && BoardHud.overMap(this.pointerX, this.pointerY, this.width, this.height)) {
			Vec3 at = BoardHud.fromMap(this.minecraft, this.pointerX, this.pointerY, this.width, this.height);
			BoardView.look(at.x, at.z);
		}
	}

	/** Sends the place where a pointer is: at whatever of the other side is under it, or to the ground there. */
	private void send(final double x, final double y, final boolean mayStrike) {
		if (BoardHud.overMap(x, y, this.width, this.height)) {
			BoardHand.move(BoardHud.fromMap(this.minecraft, x, y, this.width, this.height));
			return;
		}
		if (BoardHud.over(x, y, this.width, this.height)) {
			return;
		}
		LivingEntity under = mayStrike ? BoardHand.under(this.minecraft, x, y, this.width, this.height, 1.0F, true) : null;
		if (under != null) {
			BoardHand.strike(under);
			this.walking = false;
			return;
		}
		Vec3 ground = BoardView.ground(x, y, this.width, this.height, 1.0F);
		if (ground != null) {
			BoardHand.move(ground);
		}
	}

	/** Does as the right button pressed at a place on the screen would. */
	public void order(final double x, final double y) {
		this.send(x, y, true);
	}

	/** Does one of the three skills towards the pointer, as its key would. */
	public boolean skill(final int which) {
		Vec3 ground = BoardView.ground(this.pointerX, this.pointerY, this.width, this.height, 1.0F);
		LivingEntity under = BoardHand.under(this.minecraft, this.pointerX, this.pointerY, this.width, this.height, 1.0F, true);
		Vec3 at = under != null ? under.position() : ground != null ? ground : this.minecraft.player.position();
		return BoardHand.cast(this.minecraft, which, at);
	}

	/** Puts the pointer somewhere, as moving the mouse would: for whoever drives this without one. */
	public void point(final double x, final double y) {
		this.pointerX = x;
		this.pointerY = y;
	}

	@Override
	public boolean mouseClicked(final MouseButtonEvent event, final boolean doubled) {
		this.pointerX = event.x();
		this.pointerY = event.y();
		if (event.button() == InputConstants.MOUSE_BUTTON_RIGHT) {
			this.walking = true;
			this.held = 0;
			this.send(event.x(), event.y(), true);
			return true;
		}
		if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
			int skill = BoardHud.skillAt(event.x(), event.y(), this.width, this.height);
			if (skill == 3) {
				BoardHand.home();
			} else if (skill >= 0) {
				BoardHand.cast(this.minecraft, skill, this.minecraft.player.position().add(this.minecraft.player.getLookAngle().scale(4.0)));
			} else if (BoardHud.overMap(event.x(), event.y(), this.width, this.height)) {
				this.looking = true;
			}
			return true;
		}
		return false;
	}

	@Override
	public boolean mouseReleased(final MouseButtonEvent event) {
		if (event.button() == InputConstants.MOUSE_BUTTON_RIGHT) {
			this.walking = false;
		} else if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
			this.looking = false;
		}
		return true;
	}

	@Override
	public boolean mouseScrolled(final double x, final double y, final double across, final double up) {
		BoardView.nearer(up);
		return true;
	}

	@Override
	public boolean keyPressed(final KeyEvent event) {
		switch (event.key()) {
			case InputConstants.KEY_Q -> this.skill(0);
			case InputConstants.KEY_W -> this.skill(1);
			case InputConstants.KEY_E -> this.skill(2);
			case InputConstants.KEY_B -> BoardHand.home();
			case InputConstants.KEY_S -> BoardHand.stop();
			case InputConstants.KEY_Y -> BoardView.lock(!BoardView.locked());
			case InputConstants.KEY_SPACE -> {
				this.holding = true;
				BoardLesson.centred();
			}
			case InputConstants.KEY_TAB -> BoardHud.table = true;
			case InputConstants.KEY_P -> {
				BoardLesson.boxOpened();
				this.minecraft.gui.setScreen(new BoardBoxScreen());
			}
			case InputConstants.KEY_ESCAPE -> this.minecraft.gui.setScreen(new PauseScreen(true));
			case InputConstants.KEY_RETURN, InputConstants.KEY_T -> this.minecraft.gui.setScreen(new ChatScreen("", false));
			default -> {
				return false;
			}
		}
		return true;
	}

	/** Whatever took the screen took the Tab key's letting go with it: the table is not left held open. */
	@Override
	public void removed() {
		BoardHud.table = false;
	}

	@Override
	public boolean keyReleased(final KeyEvent event) {
		if (event.key() == InputConstants.KEY_SPACE) {
			this.holding = false;
		} else if (event.key() == InputConstants.KEY_TAB) {
			BoardHud.table = false;
		}
		return true;
	}
}
