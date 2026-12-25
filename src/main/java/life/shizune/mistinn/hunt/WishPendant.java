package life.shizune.mistinn.hunt;

import com.mojang.serialization.Codec;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.grid.Carried;
import life.shizune.mistinn.grid.GridInventory;
import life.shizune.mistinn.grid.GridRules;
import life.shizune.mistinn.grid.GridService;
import life.shizune.mistinn.registry.MistinnComponents;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.residue.ResidueService;
import life.shizune.mistinn.skytow.FoxTail;
import life.shizune.mistinn.training.TrainingGround;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * 予願圖騰項鍊: while it hangs at a hunter's neck, a death leaves no gravestone and takes nothing they carry. It answers
 * {@link #WISHES} times, and is gone with the last.
 *
 * <p>No recipe makes it and no page of the guide speaks of it. Whoever comes down out of the sky ({@link Hirari}) with the
 * fox's tail on their belt and a totem of undying in hand has the totem taken from them; on the third time something is
 * given back.
 */
public final class WishPendant {
	/** How many deaths one sees its hunter through. */
	public static final int WISHES = 10;
	/** Totems let go of up there before one is answered. */
	public static final int TOTEMS = 3;

	/** This death has been answered. On the body that died alone: the one that rises knows nothing of it. */
	private static final AttachmentType<Boolean> ANSWERED = AttachmentRegistry.create(Mistinn.id("wish_answered"));
	/** This fall took a totem with it. Likewise. */
	private static final AttachmentType<Boolean> LET_GO = AttachmentRegistry.create(Mistinn.id("wish_let_go"));
	/** How many totems have been let go of. Kept through death, which each of them ends in. */
	private static final AttachmentType<Integer> ASKED = AttachmentRegistry.<Integer>create(Mistinn.id("wish_asked"), builder -> builder.persistent(Codec.INT).copyOnDeath());

	private WishPendant() {
	}

	public static void register() {
		ServerPlayerEvents.AFTER_RESPAWN.register(Mistinn.RISEN, (old, hunter, alive) -> {
			if (alive) {
				return;
			}
			if (answered(old)) {
				boolean gone = GridService.get(hunter).necklace().isEmpty();
				hunter.sendSystemMessage(Component.translatable(gone ? "message.mistinn.mellow_wish.last" : "message.mistinn.mellow_wish.kept"));
			} else if (old.hasAttached(LET_GO)) {
				woke(hunter);
			}
		});
	}

	public static boolean is(final ItemStack stack) {
		return stack.is(MistinnItems.MELLOW_WISH_PENDANT);
	}

	/** How many more deaths this one will answer. */
	public static int left(final ItemStack stack) {
		return is(stack) ? stack.getOrDefault(MistinnComponents.WISHES, WISHES) : 0;
	}

	/** Whether the death this hunter is dying, or has died, costs them nothing they carry. */
	public static boolean answered(final Player player) {
		return player.hasAttached(ANSWERED);
	}

	/**
	 * A hunter is dying: settled here, once, before anything of theirs is touched, whether the necklace answers it. One
	 * wish goes for it, and the necklace with the last. A death that costs nothing anyway asks nothing of it, and neither
	 * does the one the station's course is taught with: there has to be a stone to go back to.
	 */
	public static void answer(final ServerPlayer player) {
		GridInventory grid = GridService.get(player);
		int left = left(grid.necklace());
		if (left <= 0 || !GridRules.usesGrid(player) || ResidueService.spared(player) || player.level().dimension().equals(TrainingGround.KEY)) {
			return;
		}
		player.setAttached(ANSWERED, true);
		ItemStack after = ItemStack.EMPTY;
		if (left > 1) {
			after = grid.necklace().copy();
			after.set(MistinnComponents.WISHES, left - 1);
		}
		GridService.set(player, grid.withNecklace(after));
	}

	/** A hunter has come down out of the sky, and is about to die of it: a totem in hand goes, if the tail is on their belt. */
	static void letGo(final ServerPlayer player) {
		if (!FoxTail.is(GridService.get(player).belt())) {
			return;
		}
		for (InteractionHand hand : InteractionHand.values()) {
			ItemStack held = player.getItemInHand(hand);
			if (held.is(Items.TOTEM_OF_UNDYING)) {
				held.shrink(1);
				player.setAttached(LET_GO, true);
				return;
			}
		}
	}

	/** Up from the fall a totem went with: on the third there is something at the neck. */
	private static void woke(final ServerPlayer hunter) {
		int asked = hunter.getAttachedOrElse(ASKED, 0) + 1;
		if (asked < TOTEMS) {
			hunter.setAttached(ASKED, asked);
			hunter.sendSystemMessage(Component.translatable("message.mistinn.mellow_wish.asked"));
			return;
		}
		hunter.removeAttached(ASKED);
		ItemStack pendant = new ItemStack(MistinnItems.MELLOW_WISH_PENDANT);
		GridInventory grid = GridService.get(hunter);
		if (grid.necklace().isEmpty()) {
			GridService.set(hunter, grid.withNecklace(pendant));
		} else {
			Carried.give(hunter, pendant);
		}
		hunter.sendSystemMessage(Component.translatable("message.mistinn.mellow_wish.given"));
	}
}
