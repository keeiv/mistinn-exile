package life.shizune.mistinn.weapon.bow;

import java.util.List;
import life.shizune.mistinn.awakening.HeadStart;
import life.shizune.mistinn.awakening.TraitSteps;
import life.shizune.mistinn.body.Hands;
import life.shizune.mistinn.enemy.NoiseService;
import life.shizune.mistinn.stamina.StaminaService;
import life.shizune.mistinn.weapon.WeaponMaterial;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 獵弓: a bow for things larger than a house. It is drawn in three stages ({@link BowDraw}) and what an arrow does is
 * settled by the stage it left at, not by chance. It is no blade: it has no swing, no edge and no heavy blow of its own.
 */
public class HuntingBowItem extends BowItem {
	/** What a material makes of a bow beyond its strength: how quickly it is drawn, how long the arms hold it full. */
	public record Temper(float pace, float steady) {
		private static final Temper PLAIN = new Temper(1.0F, 1.0F);
	}

	public final WeaponMaterial material;

	public HuntingBowItem(final WeaponMaterial material, final Properties properties) {
		super(properties);
		this.material = material;
	}

	/** The material of a hunting bow, or null for anything else. */
	public static @Nullable WeaponMaterial material(final ItemStack stack) {
		return stack.getItem() instanceof HuntingBowItem bow ? bow.material : null;
	}

	public static boolean liberated(final ItemStack stack) {
		WeaponMaterial material = material(stack);
		return material == WeaponMaterial.LIBERATED || material == WeaponMaterial.LIBERATED_SILVER;
	}

	/** Gold draws light, netherite is stiff but stands long at full draw. */
	public static Temper temper(final ItemStack stack) {
		return switch (material(stack)) {
			case CARBON_GOLD, LIBERATED -> new Temper(1.12F, 1.0F);
			case NETHERITE -> new Temper(0.96F, 3.0F);
			case null, default -> Temper.PLAIN;
		};
	}

	@Override
	public InteractionResult use(final Level level, final Player player, final InteractionHand hand) {
		ItemStack bow = player.getItemInHand(hand);
		if (hand != InteractionHand.MAIN_HAND || BowDraw.refused(player)) {
			return InteractionResult.PASS;
		}
		if (!player.hasInfiniteMaterials() && player.getProjectile(bow).isEmpty()) {
			return InteractionResult.FAIL;
		}
		if (player instanceof ServerPlayer hunter) {
			Hands.take(hunter);
			BowStep.fresh(hunter);
			TraitSteps.charging(hunter);
		}
		player.startUsingItem(hand);
		return InteractionResult.CONSUME;
	}

	@Override
	public void onUseTick(final Level level, final LivingEntity entity, final ItemStack stack, final int remaining) {
		if (!(entity instanceof ServerPlayer hunter) || !(level instanceof ServerLevel world)) {
			return;
		}
		int held = this.getUseDuration(stack, entity) - remaining;
		float drawn = BowDraw.drawn(hunter, stack, held);
		int stage = BowDraw.stage(drawn);
		if (held > 0 && stage > BowDraw.stage(BowDraw.drawn(hunter, stack, held - 1))) {
			// each stage is heard, a little higher than the one before
			sound(world, hunter, SoundEvents.CROSSBOW_LOADING_MIDDLE.value(), 0.7F, 0.7F + 0.25F * stage);
		}
		if (BowDraw.strained(stack, drawn) > 0.0F && StaminaService.applies(hunter)) {
			StaminaService.spend(hunter, BowDraw.STRAIN);
			if (StaminaService.get(hunter) <= 0.0F) {
				// the arms give: the arrow is not lost, but there is little behind it
				hunter.stopUsingItem();
				this.loose(world, hunter, stack, 1, BowDraw.SHAKE);
			}
		}
	}

	@Override
	public boolean releaseUsing(final ItemStack stack, final Level level, final LivingEntity entity, final int remaining) {
		if (!(entity instanceof Player player)) {
			return false;
		}
		float drawn = BowDraw.drawn(player, stack, this.getUseDuration(stack, entity) - remaining);
		int stage = BowDraw.stage(drawn);
		if (stage == 0) {
			return false;
		}
		if (player instanceof ServerPlayer hunter && level instanceof ServerLevel world) {
			return this.loose(world, hunter, stack, stage, BowDraw.spread(hunter, stack, stage, drawn));
		}
		player.getCooldowns().addCooldown(stack, BowDraw.recovery(player));
		BowVolley.after(player, stage);
		BowLeap.loosed(player);
		return true;
	}

	/** Lets one arrow go at this stage; false if there was none to let go. */
	private boolean loose(final ServerLevel level, final ServerPlayer hunter, final ItemStack bow, final int stage, final float spread) {
		ItemStack ammo = hunter.getProjectile(bow);
		List<ItemStack> arrows = ammo.isEmpty() ? List.of() : draw(bow, ammo, hunter);
		if (arrows.isEmpty()) {
			return false;
		}
		if (StaminaService.applies(hunter)) {
			StaminaService.spend(hunter, BowDraw.breath(stage));
		}
		this.send(level, hunter, bow, arrows.getFirst(), new BowShot(stage, BowDraw.power(stage), hunter.getEyePosition()), 0.0F, spread);
		HeadStart.spend(hunter);
		TraitSteps.loosed(hunter);
		hunter.getCooldowns().addCooldown(bow, BowDraw.recovery(hunter));
		BowVolley.after(hunter, stage);
		BowLeap.loosed(hunter);
		sound(level, hunter, SoundEvents.ARROW_SHOOT, 1.0F, 1.15F - 0.12F * stage);
		sound(level, hunter, SoundEvents.CROSSBOW_SHOOT, 0.25F + 0.2F * stage, 0.6F);
		NoiseService.emit(hunter, NoiseService.Noise.SWING);
		hunter.awardStat(Stats.ITEM_USED.get(this));
		return true;
	}

	/** Three arrows go on the string together. */
	static void nocked(final ServerPlayer hunter) {
		sound(hunter.level(), hunter, SoundEvents.CROSSBOW_LOADING_MIDDLE.value(), 0.8F, 1.5F);
	}

	/** Lets them go: what is on the string in the middle, a plain arrow to each side of it if there are any. */
	void abreast(final ServerLevel level, final ServerPlayer hunter, final ItemStack bow) {
		ItemStack ammo = hunter.getProjectile(bow);
		List<ItemStack> middle = ammo.isEmpty() ? List.of() : draw(bow, ammo, hunter);
		if (middle.isEmpty()) {
			return;
		}
		BowLeap.loosed(hunter);
		BowShot shot = new BowShot(BowVolley.LEAST, BowVolley.SHARE, hunter.getEyePosition());
		this.send(level, hunter, bow, middle.getFirst(), shot, 0.0F, 0.0F);
		for (int side = -1; side <= 1 && !bow.isEmpty(); side += 2) {
			ItemStack plain = plain(hunter);
			List<ItemStack> beside = plain.isEmpty() ? List.of() : draw(bow, plain, hunter);
			if (!beside.isEmpty()) {
				this.send(level, hunter, bow, beside.getFirst(), shot, side * BowVolley.APART, 0.0F);
			}
		}
		sound(level, hunter, SoundEvents.ARROW_SHOOT, 1.0F, 0.75F);
		sound(level, hunter, SoundEvents.CROSSBOW_SHOOT, 0.8F, 0.85F);
		NoiseService.emit(hunter, NoiseService.Noise.SWING);
	}

	/** The next plain arrow this hunter has: in the other hand, on the belt, or packed away. */
	private static ItemStack plain(final ServerPlayer hunter) {
		return hunter.hasInfiniteMaterials() ? new ItemStack(Items.ARROW) : BowString.find(hunter, there -> there.is(Items.ARROW));
	}

	/** Puts one arrow in the air, {@code aside} degrees off where the hunter looks. */
	void send(final ServerLevel level, final ServerPlayer hunter, final ItemStack bow, final ItemStack ammo, final BowShot shot, final float aside,
		final float spread) {
		Projectile arrow = this.createProjectile(level, hunter, bow, ammo, false);
		float speed = BowDraw.speed(shot.stage());
		if (arrow instanceof AbstractArrow shaft) {
			shot.mark(shaft);
			shaft.setBaseDamage(BowDraw.damage(this.material) / speed);
		}
		Projectile.spawnProjectile(arrow, level, ammo, sent -> {
			if (BowDraw.astride(hunter)) {
				// at a run the pace under them would carry it wide of all they aim at: it goes where they look
				Vec3 looks = Vec3.directionFromRotation(hunter.getXRot(), hunter.getYRot() + aside);
				sent.shoot(looks.x, looks.y, looks.z, speed, spread);
			} else {
				sent.shootFromRotation(hunter, hunter.getXRot(), hunter.getYRot() + aside, 0.0F, speed, spread);
			}
		});
		bow.hurtAndBreak(this.getDurabilityUse(ammo), hunter, InteractionHand.MAIN_HAND.asEquipmentSlot());
	}

	private static void sound(final ServerLevel level, final ServerPlayer hunter, final SoundEvent sound, final float volume, final float pitch) {
		level.playSound(null, hunter.getX(), hunter.getEyeY(), hunter.getZ(), sound, SoundSource.PLAYERS, volume, pitch);
	}
}
