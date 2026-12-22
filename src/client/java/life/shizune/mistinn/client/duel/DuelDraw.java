package life.shizune.mistinn.client.duel;

import life.shizune.mistinn.client.anim.Blow;
import life.shizune.mistinn.client.anim.Clip;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 亮兵器: how the hunter draws at the end of a fight's opening, one way to a weapon branch
 * ({@code anim/duel/draw/<branch>.json}): the hand goes back over the shoulder to the hilt, brings the weapon over, and
 * stands with it the way that weapon is waited in. The clip has the body from the waist up and is laid over the
 * opening's own, which keeps the feet. An opening whose draw is a blow in itself (its script says no {@code draws}) keeps its own.
 */
public final class DuelDraw {
	/** The draw this staged body is in, for the renderer. */
	public static final RenderStateDataKey<Blow> KEY = RenderStateDataKey.create(() -> "mistinn:duel_draw");
	/** How long before the weapon is in the hand the clip begins, in ticks. */
	private static final float REACH = 6.0F;

	private DuelDraw() {
	}

	/** The draw a staged body is in at the picture's time, or null. */
	public static @Nullable Blow sample(final LivingEntity entity, final DuelStage.@Nullable Pose staged) {
		DuelCutscene scene = DuelCutscene.current();
		if (staged == null || scene == null || !scene.script.draws || !(entity instanceof Player)) {
			return null;
		}
		WeaponStyle style = WeaponStyle.of(weapon(entity));
		float tick = staged.tick() - scene.script.draw + REACH;
		if (style == null || tick <= 0.0F) {
			return null;
		}
		Clip clip = clip(style);
		float in = Math.min(1.0F, tick / clip.number("blend_in", 3.0F));
		return new Blow(clip, Math.min(tick, clip.number("length", 20.0F)), null, 0.0F, 1.0F, in * in * (3.0F - 2.0F * in), false, 0.0F, 1);
	}

	/** What the hunter came to fight with: in the hand, or else the first weapon at their belt; a plain blade for one who has none. */
	public static ItemStack weapon(final LivingEntity entity) {
		if (WeaponStyle.of(entity.getMainHandItem()) != null) {
			return entity.getMainHandItem();
		}
		if (entity instanceof Player player) {
			for (int slot = 0; slot < Inventory.getSelectionSize(); slot++) {
				if (WeaponStyle.of(player.getInventory().getItem(slot)) != null) {
					return player.getInventory().getItem(slot);
				}
			}
		}
		return new ItemStack(MistinnItems.ANCHOR_BLADE);
	}

	public static Clip clip(final WeaponStyle style) {
		return Clip.get("duel/draw/" + style.id);
	}

	/** A heavy weapon comes down on the floor on its way: what is heard and seen of it on its tick. */
	static void tick(final Minecraft mc, final DuelScript script, final int shown) {
		if (!script.draws || mc.player == null || mc.level == null) {
			return;
		}
		WeaponStyle style = WeaponStyle.of(weapon(mc.player));
		if (style == null) {
			return;
		}
		Clip clip = clip(style);
		float lands = clip.number("lands", -1.0F);
		if (lands < 0.0F || shown != Math.round(script.draw - REACH + lands)) {
			return;
		}
		Vec3 at = mc.player.position().add(Vec3.directionFromRotation(0.0F, mc.player.getYRot()).scale(1.7)).add(0.0, 0.08, 0.0);
		mc.level.playLocalSound(at.x, at.y, at.z, SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.35F, 0.6F, false);
		mc.level.playLocalSound(at.x, at.y, at.z, SoundEvents.STONE_FALL, SoundSource.PLAYERS, 1.0F, 0.6F, false);
		for (int i = 0; i < 8; i++) {
			double a = i * 0.785;
			mc.level.addParticle(ParticleTypes.CRIT, at.x, at.y, at.z, Math.cos(a) * 0.2, 0.1 + (i % 3) * 0.05, Math.sin(a) * 0.2);
		}
	}
}
