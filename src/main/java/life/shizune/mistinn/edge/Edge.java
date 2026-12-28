package life.shizune.mistinn.edge;

import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.elite.Affix;
import life.shizune.mistinn.elite.EliteService;
import life.shizune.mistinn.elite.SaltCrust;
import life.shizune.mistinn.hardship.Hardship;
import life.shizune.mistinn.hardship.RustAnchorWeapons;
import life.shizune.mistinn.grid.QuickUse;
import life.shizune.mistinn.home.PracticeRounds;
import life.shizune.mistinn.registry.MistinnComponents;
import life.shizune.mistinn.registry.MistinnSounds;
import life.shizune.mistinn.skill.StrengthPerks;
import life.shizune.mistinn.terra.TillerTools;
import life.shizune.mistinn.trial.Boon;
import life.shizune.mistinn.trial.Boons;
import life.shizune.mistinn.weapon.Weapons;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/**
 * 銳利: every melee weapon, the mod's and the game's own alike, has an edge beside its durability, and the two have nothing to
 * do with each other. The edge goes with each blow that lands on something alive; down to {@link #KEEN} of it the weapon hits
 * as hard as ever, and from there it falls away until a weapon with none left does {@link #BLUNT} of what it did. It never
 * breaks a weapon and never goes below nothing. A whetstone brings it back whole ({@link WhetstoneItem}), and so does whatever
 * mends the weapon itself: a bench, an anvil, a grindstone.
 */
public final class Edge {
	/** Down to this share of its edge a weapon hits as hard as ever. */
	public static final float KEEN = 0.5F;
	/** What a weapon with no edge left still does of its damage. */
	public static final float BLUNT = 0.4F;
	/** And in the hand of a hunter who has learnt to use one. */
	public static final float DULL_TEETH = 0.75F;
	/** What a blow takes: a light hit, and a heavy blow however many it reaches. A hard hide takes it twice. */
	public static final int LIGHT = 1;
	public static final int HEAVY = 2;
	/** The kinds an edge is dulled on twice as fast: stone, crystal and iron. */
	public static final TagKey<EntityType<?>> HARD = TagKey.create(Registries.ENTITY_TYPE, Mistinn.id("dulls_blades"));
	/** The most edge a weapon has, for each root of its durability, and the step it is told in. */
	private static final double PER_ROOT = 6.0;
	private static final int STEP = 5;
	private static final int LEAST = 30;
	private static final Identifier BLUNT_ID = Mistinn.id("blunt");

	private Edge() {
	}

	/** Whether this is a weapon with an edge to lose: a melee weapon that wears at all. */
	public static boolean has(final ItemStack stack) {
		return !stack.isEmpty() && stack.isDamageableItem() && (Weapons.profile(stack) != null || stack.is(ItemTags.SWORDS) || stack.is(ItemTags.AXES)
			|| stack.is(ItemTags.SPEARS) || stack.is(Items.TRIDENT) || stack.is(Items.MACE));
	}

	/** The most edge this weapon can have: the longer it lasts, the longer it stays sharp, but far from in step. */
	public static int most(final ItemStack stack) {
		return most(stack.getMaxDamage());
	}

	public static int most(final int durability) {
		return Math.max(LEAST, STEP * (int) Math.round(PER_ROOT * Math.sqrt(durability) / STEP));
	}

	/** How much of its edge is gone; 0 for a sharp weapon, and for whatever has none. */
	public static int lost(final ItemStack stack) {
		Integer lost = stack.get(MistinnComponents.EDGE_LOST);
		return lost == null || lost <= 0 || !has(stack) ? 0 : Math.min(lost, most(stack));
	}

	public static int left(final ItemStack stack) {
		return most(stack) - lost(stack);
	}

	/** How much of its edge is left, 0 to 1. */
	public static float share(final ItemStack stack) {
		return left(stack) / (float) most(stack);
	}

	/** What a weapon does of its damage with this share of its edge left. */
	public static float strength(final float share) {
		return strength(share, BLUNT);
	}

	private static float strength(final float share, final float blunt) {
		return share >= KEEN ? 1.0F : Mth.lerp(Math.max(0.0F, share) / KEEN, blunt, 1.0F);
	}

	/** The same in this hunter's hand: 鈍也是刀 gets more out of a blunt weapon. */
	public static float strength(final @Nullable Player holder, final ItemStack stack) {
		return strength(share(stack), holder != null && Boons.has(holder, Boon.DULL_TEETH) ? DULL_TEETH : BLUNT);
	}

	/** What this weapon does of its damage now, in this hunter's hand, in whole percent. */
	public static int percent(final @Nullable Player holder, final ItemStack stack) {
		return lost(stack) == 0 ? 100 : Math.round(strength(holder, stack) * 100.0F);
	}

	/** Whole again. */
	public static void sharpen(final ItemStack stack) {
		stack.remove(MistinnComponents.EDGE_LOST);
	}

	/**
	 * Whether this creature dulls an edge twice as fast as another would: its whole kind does, or it is an elite clad in
	 * iron (鐵皮) or in a crust of salt still whole (鹽殼). Asked before the blow, which may be the one that cracks the crust.
	 */
	public static boolean hard(final LivingEntity creature) {
		return creature.is(HARD) || EliteService.has(creature, Affix.IRONCLAD) || SaltCrust.whole(creature);
	}

	/** A blow with {@code weapon} has landed on {@code struck}: its edge is the worse for it, by {@code units} and by what it struck. */
	public static void landed(final ServerPlayer hunter, final ItemStack weapon, final LivingEntity struck, final int units) {
		landed(hunter, weapon, units, hard(struck));
	}

	/** As above, for a blow that may have reached several; {@code hard} when any of them was hard. */
	public static void landed(final ServerPlayer hunter, final ItemStack weapon, final int units, final boolean hard) {
		if (units <= 0 || hunter.hasInfiniteMaterials() || !has(weapon) || PracticeRounds.at(hunter)) {
			return;
		}
		// a blade dressed with crystal grit is made for what is hard
		int amount = hard && !TillerTools.edged(hunter) ? units * 2 : units;
		// what wears a weapon faster or slower does the same to its edge
		amount = Hardship.rustAnchor(hunter) ? RustAnchorWeapons.wear(weapon, amount, hunter.getRandom()) : amount;
		amount = StrengthPerks.weaponWear(hunter, weapon, amount);
		if (Boons.has(hunter, Boon.DULL_TEETH)) {
			// half, and an odd one as the dice fall
			amount = (amount + hunter.getRandom().nextInt(2)) / 2;
		}
		if (amount <= 0) {
			return;
		}
		int most = most(weapon);
		int before = lost(weapon);
		int after = Math.min(most, before + amount);
		if (after == before) {
			return;
		}
		weapon.set(MistinnComponents.EDGE_LOST, after);
		if (after == most) {
			hunter.sendSystemMessage((onTheWheel(hunter) ? Component.translatable("message.mistinn.edge.blunt.wheel", weapon.getHoverName(), percent(hunter, weapon), wheel())
				: Component.translatable("message.mistinn.edge.blunt", weapon.getHoverName(), percent(hunter, weapon))).withStyle(ChatFormatting.RED), true);
			cue(hunter, MistinnSounds.EDGE_BLUNT);
		} else if (most - after < most * KEEN && most - before >= most * KEEN) {
			hunter.sendSystemMessage((onTheWheel(hunter) ? Component.translatable("message.mistinn.edge.dulling.wheel", weapon.getHoverName(), wheel())
				: Component.translatable("message.mistinn.edge.dulling", weapon.getHoverName())).withStyle(ChatFormatting.YELLOW), true);
			cue(hunter, MistinnSounds.EDGE_DULLING);
		}
	}

	/** Whether a whetstone lies where the hunter's quick-use wheel reaches it. */
	private static boolean onTheWheel(final ServerPlayer hunter) {
		return QuickUse.spots(hunter).stream().anyMatch(spot -> QuickUse.at(hunter, spot).getItem() instanceof WhetstoneItem);
	}

	/** The key the wheel is on, as the hunter has it. */
	private static Component wheel() {
		return Component.keybind("key.mistinn.quick_use");
	}

	/** For the hunter alone, over the noise of the blow itself: their eyes are on what they are fighting. */
	private static void cue(final ServerPlayer hunter, final SoundEvent sound) {
		hunter.connection.send(new ClientboundSoundPacket(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(sound), SoundSource.PLAYERS,
			hunter.getX(), hunter.getEyeY(), hunter.getZ(), 0.9F, 1.0F, hunter.getRandom().nextLong()));
	}

	/** A thrown trident strikes with the edge it has, and loses some. */
	public static float thrown(final LivingEntity struck, final DamageSource source, final float amount) {
		if (!(source.getDirectEntity() instanceof ThrownTrident trident) || !(source.getEntity() instanceof ServerPlayer hunter)) {
			return amount;
		}
		ItemStack weapon = trident.getWeaponItem();
		float strength = strength(hunter, weapon);
		landed(hunter, weapon, struck, LIGHT);
		return amount * strength;
	}

	/** Every tick: the edge of what is in the hand sets how hard the hunter hits with it, light or heavy. */
	private static void tick(final MinecraftServer server) {
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			settle(player);
		}
	}

	/** Brings a hunter's strength into line with the weapon now in their hand. */
	public static void settle(final ServerPlayer player) {
		AttributeInstance attack = player.getAttribute(Attributes.ATTACK_DAMAGE);
		if (attack == null) {
			return;
		}
		ItemStack held = player.getMainHandItem();
		double change = percent(player, held) / 100.0 - 1.0;
		AttributeModifier current = attack.getModifier(BLUNT_ID);
		if (change >= 0.0) {
			if (current != null) {
				attack.removeModifier(BLUNT_ID);
			}
		} else if (current == null || current.amount() != change) {
			attack.addOrUpdateTransientModifier(new AttributeModifier(BLUNT_ID, change, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
		}
	}

	/** A blunt weapon held to a grindstone comes off it sharp; for anything else the wheel is the game's own. */
	private static InteractionResult atTheWheel(final Player player, final Level level, final InteractionHand hand, final BlockHitResult hit) {
		BlockPos pos = hit.getBlockPos();
		ItemStack held = player.getItemInHand(hand);
		if (hand != InteractionHand.MAIN_HAND || player.isSpectator() || player.isSecondaryUseActive() || lost(held) == 0 || !level.getBlockState(pos).is(Blocks.GRINDSTONE)) {
			return InteractionResult.PASS;
		}
		if (level instanceof ServerLevel server) {
			sharpen(held);
			server.playSound(null, pos, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 1.0F, 1.1F);
			server.sendParticles(ParticleTypes.ELECTRIC_SPARK, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 10, 0.15, 0.1, 0.15, 0.1);
			player.sendOverlayMessage(Component.translatable("message.mistinn.sharpen.done", held.getHoverName()));
		}
		return InteractionResult.SUCCESS;
	}

	public static void init() {
		ServerTickEvents.START_SERVER_TICK.register(Edge::tick);
		UseBlockCallback.EVENT.register(Edge::atTheWheel);
	}
}
