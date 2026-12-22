package life.shizune.mistinn.path;

import java.util.Map;
import life.shizune.mistinn.forge.Liberation;
import life.shizune.mistinn.registry.HuntItems;
import life.shizune.mistinn.registry.MistinnAttachments;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.skytow.SkytowService;
import life.shizune.mistinn.weapon.WeaponMaterial;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;

/**
 * What {@link RustApostle} carries. On the road they have the station's best; met head on they come with the liberated
 * arms, its chestplate and the skytow case on the belt, and those do for them what the set does for a hunter: every tenth
 * blow that lands lets go the heat banked in the steel, and the first time they are brought under a quarter of their
 * strength the armour gives its own back as a shell. What it turns of a blow is already in the terms they fight on, so
 * the plate itself turns nothing. The blade drips gold when the next blow is the hot one: it can be seen coming.
 */
public final class ApostleArms {
	/** How much of all their health the shell is worth, and how long it holds. */
	private static final float SHELL = 0.05F;
	/** Where the chestplate comes in the set. */
	private static final int CHESTPLATE = 1;
	private static final DustParticleOptions GOLD = new DustParticleOptions(0xFFC14A, 1.0F);

	private final RustApostle self;
	private WeaponMaterial material = WeaponMaterial.NETHERITE;
	private int heat;
	private boolean shelled;

	ApostleArms(final RustApostle self) {
		this.self = self;
	}

	/** Takes the branch in hand, in the metal they carry. */
	void take(final WeaponStyle branch) {
		Map<WeaponMaterial, Item> weapons = MistinnItems.WEAPONS.get(branch);
		this.self.setItemSlot(EquipmentSlot.MAINHAND, weapons == null ? ItemStack.EMPTY : new ItemStack(weapons.get(this.material)));
		this.self.setDropChance(EquipmentSlot.MAINHAND, 0.0F);
	}

	/** Takes up the liberated arms for a fight between equals. */
	void wake() {
		this.material = WeaponMaterial.LIBERATED;
		dress(this.self);
		WeaponStyle held = this.self.held();
		this.take(held == null ? WeaponStyle.SLASH : held);
		this.self.setDropChance(EquipmentSlot.CHEST, 0.0F);
	}

	/** The liberated blade and chestplate and the case, both bugs at home, on whoever is to look like them, in the world or drawn beside the list of fights. */
	public static void dress(final LivingEntity who) {
		ItemStack plate = new ItemStack(HuntItems.LIBERATED_ARMOR.get(CHESTPLATE));
		plate.set(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
		who.setItemSlot(EquipmentSlot.CHEST, plate);
		who.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(MistinnItems.WEAPONS.get(WeaponStyle.SLASH).get(WeaponMaterial.LIBERATED)));
		who.setAttached(MistinnAttachments.WORN_CASE, SkytowService.BUGS);
	}

	/** Whether the next blow that lands is the hot one. */
	public boolean hot() {
		return this.material == WeaponMaterial.LIBERATED && this.heat >= Liberation.BURST_EVERY - 1;
	}

	/** What a blow made now does, of what it would. */
	float bite() {
		return this.hot() ? 1.0F + Liberation.BURST_SHARE : 1.0F;
	}

	/** A blow landed: its heat is banked, or let go into the one it found. */
	void landed(final ServerLevel level, final ServerPlayer target) {
		if (this.material != WeaponMaterial.LIBERATED) {
			return;
		}
		if (!this.hot()) {
			this.heat++;
			return;
		}
		this.heat = 0;
		target.igniteForSeconds(Liberation.BURST_FIRE);
		double y = target.getY() + target.getBbHeight() * 0.5;
		level.sendParticles(ParticleTypes.LAVA, target.getX(), y, target.getZ(), 8, 0.3, 0.3, 0.3, 0.0);
		level.sendParticles(GOLD, target.getX(), y, target.getZ(), 24, 0.5, 0.5, 0.5, 0.05);
		level.playSound(null, target.getX(), y, target.getZ(), SoundEvents.BLAZE_SHOOT, SoundSource.HOSTILE, 0.8F, 0.7F);
	}

	/** A blow reached them: the first to leave them under a quarter of their strength is met by the shell. */
	void struck(final ServerLevel level) {
		if (this.shelled || this.material != WeaponMaterial.LIBERATED || !this.self.isAlive()
			|| this.self.getHealth() >= this.self.getMaxHealth() * Liberation.UNBOWED_AT) {
			return;
		}
		this.shelled = true;
		// each step of the effect is worth four
		int steps = Math.max(1, Math.round(this.self.getMaxHealth() * SHELL / 4.0F));
		this.self.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, Liberation.UNBOWED_TIME, steps - 1, false, false));
		level.playSound(null, this.self.blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 0.6F, 1.6F);
		level.sendParticles(GOLD, this.self.getX(), this.self.getY() + 1.0, this.self.getZ(), 40, 0.4, 0.6, 0.4, 0.02);
	}

	/** What shows of it each tick: gold running off a blade that is ready to let go, and off armour that still holds its shell. */
	void tick(final ServerLevel level) {
		if (this.self.tickCount % 4 != 0) {
			return;
		}
		if (this.hot() && this.self.drawn()) {
			net.minecraft.world.phys.Vec3 at = this.self.getEyePosition().add(this.self.getForward().multiply(1.0, 0.0, 1.0).scale(0.9));
			level.sendParticles(GOLD, at.x, at.y - 0.5, at.z, 3, 0.25, 0.25, 0.25, 0.0);
		}
		if (this.self.getAbsorptionAmount() > 0.0F) {
			level.sendParticles(GOLD, this.self.getX(), this.self.getY() + 1.0, this.self.getZ(), 2, 0.35, 0.6, 0.35, 0.0);
		}
	}
}
