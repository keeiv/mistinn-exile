package life.shizune.mistinn.medical;

import life.shizune.mistinn.registry.MistinnComponents;
import life.shizune.mistinn.registry.MistinnSounds;
import life.shizune.mistinn.tier.Tier;
import life.shizune.mistinn.tier.Tiers;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * 護甲維修包 / 頭盔維修包: mends the worn body armour or helmet ({@link RepairRules} has the
 * numbers). One kit, one repair. Masks sit in the grid, not on the head, and are not mended.
 */
public class RepairKitItem extends TreatmentItem {
	public final Tier tier;
	public final EquipmentSlot slot;

	public RepairKitItem(final Properties properties, final Tier tier, final EquipmentSlot slot) {
		super(properties);
		this.tier = tier;
		this.slot = slot;
	}

	@Override
	public Treatment treatment(final ServerPlayer player, final ItemStack stack) {
		return this.slot == EquipmentSlot.HEAD ? Treatment.HELMET_REPAIR : Treatment.ARMOR_REPAIR;
	}

	@Override
	public ItemStack target(final ServerPlayer player) {
		return player.getItemBySlot(this.slot);
	}

	@Override
	public @Nullable String refusal(final ServerPlayer player, final ItemStack stack) {
		ItemStack worn = this.target(player);
		if (worn.isEmpty() || !worn.isDamageableItem()) {
			return this.slot == EquipmentSlot.HEAD ? "message.mistinn.repair.no_helmet" : "message.mistinn.repair.no_armor";
		}
		if (!worn.isDamaged()) {
			return "message.mistinn.repair.whole";
		}
		return null;
	}

	@Override
	public int ticks(final ServerPlayer player, final ItemStack stack) {
		return RepairRules.ticks(this.tier, Tiers.of(this.target(player)));
	}

	/** Each hunter mends their own gear. */
	@Override
	public boolean helps(final ServerPlayer patient, final ItemStack stack) {
		return false;
	}

	@Override
	public boolean stillValid(final ServerPlayer player, final ItemStack stack) {
		ItemStack worn = this.target(player);
		return !worn.isEmpty() && worn.isDamageableItem() && TreatmentService.sameTarget(player, worn);
	}

	@Override
	public void finish(final ServerPlayer player, final ItemStack stack, final InteractionHand hand) {
		ItemStack worn = this.target(player);
		RepairRules.Plan plan = apply(this.tier, worn, player);
		// the pouch buckled shut; the heavier kits of the higher tiers sit a little lower
		float pitch = 1.08F - 0.03F * this.tier.ordinal();
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), MistinnSounds.REPAIR_FINISH, SoundSource.PLAYERS, 0.8F, pitch);
		// with 百工 nothing was worn down, so the plain words are the true ones
		boolean kept = life.shizune.mistinn.skill.MindPerks.keepsMax(player);
		String key = kept ? "message.mistinn.repair.done"
			: this.tier == Tier.VI ? "message.mistinn.repair.red" : plan.poor() ? "message.mistinn.repair.poor" : "message.mistinn.repair.done";
		player.sendSystemMessage(Component.translatable(key, worn.getHoverName(), worn.getMaxDamage() - worn.getDamageValue(), worn.getMaxDamage()), true);
		stack.consume(1, player);
	}

	/** Mends {@code worn} with a kit of {@code kit}'s tier, wearing its maximum down where the rules say. */
	public static RepairRules.Plan apply(final Tier kit, final ItemStack worn) {
		return apply(kit, worn, null);
	}

	/** As {@link #apply(Tier, ItemStack)}, by a hunter whose craft knacks (巧手, 百工) count. */
	public static RepairRules.Plan apply(final Tier kit, final ItemStack worn, final @Nullable ServerPlayer player) {
		int base = baseMax(worn);
		boolean keeps = player != null && life.shizune.mistinn.skill.MindPerks.keepsMax(player);
		RepairRules.Plan plain = RepairRules.plan(kit, Tiers.of(worn), base, worn.getMaxDamage(), keeps);
		int restore = player == null ? plain.restore() : life.shizune.mistinn.skill.MindPerks.mends(player, plain.restore());
		RepairRules.Plan plan = new RepairRules.Plan(plain.ticks(), restore, plain.newMax(), plain.poor(), plain.wears());
		if (plan.newMax() != worn.getMaxDamage()) {
			worn.set(DataComponents.MAX_DAMAGE, plan.newMax());
			worn.set(MistinnComponents.REPAIR_WEAR, base - plan.newMax());
		}
		worn.setDamageValue(RepairRules.damageAfter(plan, worn.getDamageValue()));
		return plan;
	}

	/** The piece's maximum before any repair wore it down. */
	public static int baseMax(final ItemStack stack) {
		Integer base = stack.getItem().components().get(DataComponents.MAX_DAMAGE);
		return base == null ? stack.getMaxDamage() : base;
	}
}
