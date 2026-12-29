package life.shizune.mistinn.stamina;

import life.shizune.mistinn.body.Body;
import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.body.UsableBody;
import life.shizune.mistinn.registry.MistinnAttachments;
import life.shizune.mistinn.skill.SkillService;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * 精力: what swings, sprints and rolls are paid with. Spending stops recovery for a moment; at
 * zero the hunter is spent, cannot sprint, and recovers only after a longer pause.
 */
public final class StaminaService {
	/** Stamina with no constitution; see {@link #max}. */
	public static final float MAX = 100.0F;
	/** Recovery per tick once it starts. */
	public static final float REGEN = 1.4F;
	/** Ticks after spending before recovery starts; longer when spent to nothing. */
	public static final int REGEN_DELAY = 20;
	public static final int SPENT_DELAY = 40;
	/** Sprinting costs this per tick in a fight; the road takes less ({@link Stride}). */
	public static final float SPRINT = 0.22F;
	public static final float ROLL = 22.0F;
	public static final float DIVE = 28.0F;
	/** A swing with no weapon of the mod's. */
	public static final float FIST = 4.0F;

	private StaminaService() {
	}

	/** What a swing of this weapon costs: the heavier the weapon, the more. */
	public static float swingCost(final ItemStack stack) {
		WeaponStyle style = WeaponStyle.of(stack);
		if (style == null) {
			return FIST;
		}
		return switch (style) {
			case FLURRY -> 10.0F;
			case SLASH -> 11.0F;
			case THRUST -> 12.0F;
			case CLEAVE -> 19.0F;
			case SMASH -> 20.0F;
			case REAP -> 14.0F;
			case DRAW -> 12.0F;
		};
	}

	public static boolean applies(final Player player) {
		return BodyService.applies(player);
	}

	public static float get(final Player player) {
		Float stamina = player.getAttached(MistinnAttachments.STAMINA);
		return stamina != null ? stamina : max(player);
	}

	/** What this hunter's stamina holds: more with constitution. */
	public static float max(final Player player) {
		return SkillService.staminaCeiling(player);
	}

	/** Brings stamina above the hunter's ceiling (constitution lost) down to it. */
	public static void fitCeiling(final ServerPlayer player) {
		if (get(player) > max(player)) {
			set(player, max(player));
		}
	}

	private static void set(final ServerPlayer player, final float value) {
		float clamped = Math.max(0.0F, Math.min(max(player), value));
		if (clamped != get(player)) {
			player.setAttached(MistinnAttachments.STAMINA, clamped);
		}
	}

	/** Pays {@code cost}; going below zero empties the bar and delays recovery further. */
	public static void spend(final ServerPlayer player, final float cost) {
		float left = get(player) - life.shizune.mistinn.comrade.ComradeSongs.spends(player, cost);
		set(player, left);
		int delay = life.shizune.mistinn.skill.SpeedPerks.breathDelay(player, left <= 0.0F ? SPENT_DELAY : REGEN_DELAY);
		DELAY.put(player.getUUID(), life.shizune.mistinn.trial.BoonSteps.breathDelay(player, delay, left <= 0.0F));
	}

	/** Gives back {@code amount}, up to the ceiling; unlike spending, it does not hold recovery back. */
	public static void restore(final ServerPlayer player, final float amount) {
		set(player, get(player) + amount);
	}

	/** Whether the hunter has at least {@code cost} to spend (rolls need the full price). */
	public static boolean has(final Player player, final float cost) {
		return get(player) >= cost;
	}

	private static final java.util.Map<java.util.UUID, Integer> DELAY = life.shizune.mistinn.fix.Fleeting.byHunter();

	public static void tick(final MinecraftServer server) {
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			if (!applies(player) || player.isDeadOrDying()) {
				continue;
			}
			if (player.isSprinting()) {
				float cost = life.shizune.mistinn.skill.SpeedPerks.sprintCost(player, Stride.cost(player, SPRINT * legStrain(player)));
				spend(player, life.shizune.mistinn.trial.BoonSteps.sprintCost(player, cost));
				// running feet carry; the service lets one through every half second
				life.shizune.mistinn.enemy.NoiseService.emit(player, life.shizune.mistinn.enemy.NoiseService.Noise.SPRINT);
				if (get(player) <= 0.0F) {
					player.setSprinting(false);
				}
				continue;
			}
			// holding a heavy blow back is no rest, nor is a drawn bow
			if (player.isUsingItem() && player.getUseItem().getItem() instanceof life.shizune.mistinn.weapon.WeaponItem
				|| life.shizune.mistinn.weapon.bow.BowDraw.drawing(player)) {
				continue;
			}
			int delay = DELAY.getOrDefault(player.getUUID(), 0);
			if (delay > 0) {
				DELAY.put(player.getUUID(), delay - 1);
				continue;
			}
			if (get(player) < max(player)) {
				set(player, get(player) + rate(player));
			}
		}
	}

	/** How much the hunter gets back each tick of recovery. */
	public static float rate(final ServerPlayer player) {
		Body body = UsableBody.of(player);
		// a destroyed torso breathes badly
		float rate = body.destroyed(BodyPart.TORSO) ? REGEN * 0.6F : REGEN;
		// light gear lets the hunter breathe, heavy gear sits on the chest
		rate *= life.shizune.mistinn.gear.GearBurden.stamina(player);
		// a plate over the mouth is a plate over the breath
		if (life.shizune.mistinn.gear.MouthPlate.is(life.shizune.mistinn.grid.GridService.get(player).mouth())) {
			rate *= life.shizune.mistinn.gear.MouthPlate.BREATH;
		}
		// and the air on the transit station's mountaintop, above the clouds, is thin
		if (player.level().dimension() == life.shizune.mistinn.expedition.Grounds.STATION) {
			rate *= life.shizune.mistinn.expedition.StationGround.THIN_AIR;
		}
		if (life.shizune.mistinn.hunt.HuntTrip.warm(player)) {
			rate *= life.shizune.mistinn.work.HotSpring.WARMTH;
		}
		rate = life.shizune.mistinn.comrade.ComradeSongs.breathes(player, rate);
		return life.shizune.mistinn.trial.BoonSteps.breath(player, life.shizune.mistinn.skill.SpeedPerks.breath(player, rate));
	}

	/** Sprinting on a destroyed leg costs half again as much per dead leg. */
	private static float legStrain(final ServerPlayer player) {
		Body body = UsableBody.of(player);
		int dead = (body.destroyed(BodyPart.LEFT_LEG) ? 1 : 0) + (body.destroyed(BodyPart.RIGHT_LEG) ? 1 : 0);
		return 1.0F + 0.5F * dead;
	}
}
