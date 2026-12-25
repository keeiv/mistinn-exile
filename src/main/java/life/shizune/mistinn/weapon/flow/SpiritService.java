package life.shizune.mistinn.weapon.flow;

import java.util.Map;
import java.util.UUID;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.body.Blows;
import life.shizune.mistinn.fix.Fleeting;
import life.shizune.mistinn.skill.SlideService;
import life.shizune.mistinn.weapon.HeavyService;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;

/** Keeps each hunter's {@link Spirit}: gathered by plain blows, spent by the moves, let go of once the fight is over. */
public final class SpiritService {
	/** What a plain blow gathers at the sword's own pace, and the ticks that pace takes; a hurried one gathers less. */
	public static final float LIGHT = 16.0F;
	private static final int PACE = 12;
	/** Ticks out of a fight before spirit begins to go, and how much goes a second. */
	public static final int QUIET = 100;
	public static final float LEAK = 5.0F;
	/** What a drawn cut that landed goes on giving, how much at a time and how many times. */
	private static final float FLOWS = 2.0F;
	private static final int TIMES = 15;
	private static final int EVERY = 4;
	private static final Identifier EDGE = Mistinn.id("keen_edge");

	/** The sword a hunter's spirit is in, and when they last fought, last gathered and until when it still flows. */
	private static final class Fight {
		Item sword;
		long fought;
		long gathered;
		int flows;

		Fight(final Item sword, final long now) {
			this.sword = sword;
			this.fought = now;
			this.gathered = now - PACE;
		}
	}

	private static final Map<UUID, Fight> FIGHTS = Fleeting.byHunter();

	private SpiritService() {
	}

	static void register() {
		ServerTickEvents.END_SERVER_TICK.register(SpiritService::tick);
		ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, base, taken, blocked) -> {
			if (entity instanceof ServerPlayer hurt) {
				fought(hurt);
			}
			if (source.getDirectEntity() instanceof ServerPlayer hunter && entity != hunter && Blows.byHand(source) && FlowRules.wields(hunter)
				&& HeavyService.landing() == null && !SlideService.kicking()) {
				struck(hunter);
			}
		});
	}

	/** A plain blow has landed: once a swing, however many it swept. */
	private static void struck(final ServerPlayer hunter) {
		Fight fight = fight(hunter);
		long now = hunter.level().getGameTime();
		long since = now - fight.gathered;
		if (since <= 1) {
			return;
		}
		fight.gathered = now;
		life.shizune.mistinn.weapon.WeaponMaterial scabbard = Scabbards.metal(hunter);
		if (scabbard != null) {
			gain(hunter, LIGHT * Scabbards.gathers(scabbard) * Math.min(1.0F, (float) since / PACE));
		}
	}

	private static Fight fight(final ServerPlayer hunter) {
		return FIGHTS.computeIfAbsent(hunter.getUUID(), id -> new Fight(hunter.getMainHandItem().getItem(), hunter.level().getGameTime()));
	}

	private static void fought(final ServerPlayer hunter) {
		Fight fight = FIGHTS.get(hunter.getUUID());
		if (fight != null) {
			fight.fought = hunter.level().getGameTime();
		}
	}

	/** Gives the hunter spirit, or takes it, in a fight. */
	public static void gain(final ServerPlayer hunter, final float much) {
		fight(hunter).fought = hunter.level().getGameTime();
		set(hunter, Spirit.of(hunter).with(much));
	}

	/** A drawn cut has landed: spirit goes on gathering by itself for a while. */
	static void flows(final ServerPlayer hunter) {
		fight(hunter).flows = TIMES;
	}

	/** Sets what the hunter has, and how keen it makes the sword in their hand. */
	public static void set(final ServerPlayer hunter, final Spirit asked) {
		// a blade with nothing to keep it in keeps nothing
		Spirit spirit = FlowRules.bare(hunter) ? Spirit.NONE : asked;
		if (spirit.equals(Spirit.of(hunter))) {
			return;
		}
		if (spirit.equals(Spirit.NONE)) {
			hunter.removeAttached(Spirit.HELD);
		} else {
			hunter.setAttached(Spirit.HELD, spirit);
		}
		edge(hunter, spirit);
	}

	private static void edge(final ServerPlayer hunter, final Spirit spirit) {
		AttributeInstance attack = hunter.getAttribute(Attributes.ATTACK_DAMAGE);
		if (attack == null) {
			return;
		}
		if (spirit.level() > 0 && FlowRules.wields(hunter)) {
			attack.addOrUpdateTransientModifier(new AttributeModifier(EDGE, spirit.level() * Spirit.KEENER, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
		} else if (attack.hasModifier(EDGE)) {
			attack.removeModifier(EDGE);
		}
	}

	private static void tick(final MinecraftServer server) {
		for (ServerPlayer hunter : server.getPlayerList().getPlayers()) {
			Spirit spirit = Spirit.of(hunter);
			Fight fight = FIGHTS.get(hunter.getUUID());
			if (fight == null) {
				continue;
			}
			long now = hunter.level().getGameTime();
			if (FlowRules.wields(hunter) && hunter.getMainHandItem().getItem() != fight.sword) {
				// another sword: what was gathered stays with the one it was gathered in
				FIGHTS.put(hunter.getUUID(), new Fight(hunter.getMainHandItem().getItem(), now));
				set(hunter, Spirit.NONE);
				continue;
			}
			if (fight.flows > 0 && now % EVERY == 0) {
				fight.flows--;
				spirit = spirit.with(FLOWS);
			}
			if (now - fight.fought > QUIET && now % 20 == 0) {
				spirit = spirit.with(-LEAK);
			}
			if (spirit.level() > 0 && (now >= spirit.until() || FlowRules.wields(hunter) && spirit.level() > Scabbards.keenest(hunter))) {
				spirit = spirit.duller(now);
			}
			set(hunter, spirit);
			// a sword put away or taken out changes the hand, not the spirit
			edge(hunter, spirit);
		}
	}
}
