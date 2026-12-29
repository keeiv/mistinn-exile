package life.shizune.mistinn.dragon;

import life.shizune.mistinn.hunt.BeastPart;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** What the white dragon does under what is done to it: when it gives, when a leg goes from under it, and what it is like when something breaks. */
final class DragonFeeling {
	/** How much of its health it must lose within a while to give under it, and how long before it will again. */
	private static final float GIVES = 0.035F;
	private static final int GIVES_AGAIN = 100;
	private static final int FORGETS = 60;
	/** A leg does not go from under it again within this many ticks. */
	private static final int FALLS_AGAIN = 500;
	/** How far off a hunter is told what has broken, in blocks. */
	private static final double TOLD = 96.0;

	private final WhiteDragon dragon;
	private float taken;
	private int takenAt = -FORGETS;
	private int gaveAt = -GIVES_AGAIN;
	private int fellAt = -FALLS_AGAIN;

	DragonFeeling(final WhiteDragon dragon) {
		this.dragon = dragon;
	}

	/** A blow has come from here, and cost it this much. */
	void took(final @Nullable BeastPart part, final Vec3 from, final float harm) {
		int now = this.dragon.tickCount;
		if (now - this.takenAt > FORGETS) {
			this.taken = 0.0F;
		}
		this.takenAt = now;
		this.taken += harm;
		if (this.taken >= GIVES * this.dragon.getMaxHealth() && now - this.gaveAt >= GIVES_AGAIN && this.open()) {
			this.taken = 0.0F;
			this.gaveAt = now;
			this.dragon.perform(this.under(part, from));
		}
	}

	/** Whether a common blow may break in on what it does: it only stands, or the last of its own blow is past. */
	private boolean open() {
		DragonMove move = this.dragon.doing();
		if (!this.dragon.isAlive() || this.dragon.aloft() || move.suffered()) {
			return false;
		}
		float[] when = DragonBlows.when(move);
		return move == DragonMove.NONE || move.ordinal() >= DragonMove.LOOK_LEFT.ordinal() || when != null && this.dragon.moment() > when[1] + 0.15F;
	}

	private DragonMove under(final @Nullable BeastPart part, final Vec3 from) {
		return switch (part == null ? DragonQuarter.CHEST : DragonQuarter.of(part)) {
			case HEAD, NECK -> DragonMove.FLINCH_HEAD;
			case HIND, TAIL -> DragonMove.FLINCH_BACK;
			default -> BeastPart.toLocal(this.dragon, from).x > 0.0 ? DragonMove.FLINCH_LEFT : DragonMove.FLINCH_RIGHT;
		};
	}

	/** Whether whoever struck it last stands to its left. */
	boolean struckLeft() {
		LivingEntity by = this.dragon.getLastHurtByMob();
		return by == null || BeastPart.toLocal(this.dragon, by.position()).x > 0.0;
	}

	/** A quarter of it breaks. */
	void breaks(final DragonQuarter quarter) {
		this.dragon.loses(quarter.ordinal());
		boolean left = this.struckLeft();
		if (quarter == DragonQuarter.HEAD && left) {
			this.dragon.loses(WhiteDragon.LEFT_HORN);
		}
		this.tell(quarter);
		if (this.dragon.doing().down()) {
			return;
		}
		if (this.dragon.aloft()) {
			this.dragon.shotDown(quarter);
			return;
		}
		this.dragon.perform(switch (quarter) {
			case HEAD -> left ? DragonMove.HORN_LEFT : DragonMove.HORN_RIGHT;
			case WING_LEFT -> DragonMove.WING_LEFT;
			case WING_RIGHT -> DragonMove.WING_RIGHT;
			case FORE_LEFT -> DragonMove.LEG_LEFT;
			case FORE_RIGHT -> DragonMove.LEG_RIGHT;
			case TAIL -> DragonMove.TAIL;
			default -> DragonMove.CHEST;
		});
	}

	private void tell(final DragonQuarter quarter) {
		Component said = Component.translatable("message.mistinn.hunt.part_broken", this.dragon.getDisplayName(),
			Component.translatable("hunt.mistinn.white_dragon.part." + quarter.id)).withStyle(ChatFormatting.GOLD);
		for (Entity each : this.dragon.level().players()) {
			if (each instanceof ServerPlayer hunter && hunter.distanceToSqr(this.dragon) < TOLD * TOLD) {
				hunter.sendOverlayMessage(said);
			}
		}
	}

	/** Its legs have had enough: it goes over on the side of the one that gave. Whether it did. */
	boolean legGives(final DragonQuarter quarter) {
		int now = this.dragon.tickCount;
		if (!this.dragon.isAlive() || this.dragon.aloft() || this.dragon.doing().suffered() || now - this.fellAt < FALLS_AGAIN) {
			return false;
		}
		this.fellAt = now;
		boolean left = quarter == DragonQuarter.FORE_LEFT || quarter == DragonQuarter.HIND && this.struckLeft();
		this.dragon.perform(left ? DragonMove.FALL_LEFT : DragonMove.FALL_RIGHT);
		return true;
	}
}
