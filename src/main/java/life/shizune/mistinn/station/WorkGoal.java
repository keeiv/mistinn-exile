package life.shizune.mistinn.station;

import java.util.EnumSet;
import java.util.Map;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/**
 * A member of the station's staff at work at their post, between their rounds: the smith hammers in short bursts with a
 * ring of the anvil, the cook stirs the pot, the quartermaster and the archivist turn the pages of their books, the dock
 * workers heave at the barrels. Only while they stand (a round takes them away from it), and never while called
 * together for an occasion. What they work with is put in their hand the first time, if it is empty.
 */
public final class WorkGoal extends Goal {
	/** One kind of work: what is held, how often a stroke comes, how many strokes to a burst, and what it sounds like. */
	record Work(@Nullable Item held, int every, int burst, int rest, SoundEvent sound, float volume) {
	}

	private static final Map<StaffRole, Work> WORK = Map.of(
		StaffRole.SMITH, new Work(Items.MACE, 12, 5, 60, SoundEvents.ANVIL_USE, 0.25F),
		StaffRole.COOK, new Work(Items.BOWL, 30, 3, 70, SoundEvents.CAMPFIRE_CRACKLE, 0.5F),
		StaffRole.QUARTERMASTER, new Work(Items.WRITABLE_BOOK, 40, 2, 120, SoundEvents.BOOK_PAGE_TURN, 0.6F),
		StaffRole.ARCHIVIST, new Work(Items.BOOK, 50, 2, 140, SoundEvents.BOOK_PAGE_TURN, 0.6F),
		StaffRole.DOCK_WORKER_1, new Work(null, 25, 3, 140, SoundEvents.BARREL_CLOSE, 0.35F),
		StaffRole.DOCK_WORKER_2, new Work(null, 25, 3, 160, SoundEvents.BARREL_CLOSE, 0.35F),
		StaffRole.DOCK_WORKER_3, new Work(null, 25, 3, 150, SoundEvents.BARREL_CLOSE, 0.35F),
		StaffRole.DOCK_WORKER_4, new Work(null, 25, 3, 170, SoundEvents.BARREL_CLOSE, 0.35F)
	);

	private final StationHand hand;
	private int wait;
	private int strokes;

	public WorkGoal(final StationHand hand) {
		this.hand = hand;
		this.setFlags(EnumSet.noneOf(Goal.Flag.class));
	}

	/** What this member works at, if anything. */
	static @Nullable Work of(final StaffRole role) {
		return WORK.get(role);
	}

	@Override
	public boolean canUse() {
		return of(this.hand.role()) != null && this.hand.getNavigation().isDone() && !this.hand.entityTags().contains(StationHand.GATHERED);
	}

	@Override
	public boolean canContinueToUse() {
		return this.canUse();
	}

	@Override
	public void start() {
		Work work = of(this.hand.role());
		if (work != null && work.held() != null && this.hand.getMainHandItem().isEmpty()) {
			this.hand.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(work.held()));
			this.hand.setDropChance(EquipmentSlot.MAINHAND, 0.0F);
		}
		this.wait = this.hand.getRandom().nextInt(40);
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		Work work = of(this.hand.role());
		if (work == null || --this.wait > 0) {
			return;
		}
		this.hand.swing(InteractionHand.MAIN_HAND, this.hand.getMainHandItem().getAttackAnimation(), true);
		if (this.hand.level() instanceof ServerLevel level) {
			level.playSound(null, this.hand.blockPosition(), work.sound(), SoundSource.NEUTRAL, work.volume(), 0.9F + this.hand.getRandom().nextFloat() * 0.2F);
		}
		if (++this.strokes >= work.burst()) {
			this.strokes = 0;
			this.wait = work.rest() + this.hand.getRandom().nextInt(work.rest() / 2 + 1);
		} else {
			this.wait = work.every();
		}
	}
}
