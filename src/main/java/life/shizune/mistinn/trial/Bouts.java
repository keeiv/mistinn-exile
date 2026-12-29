package life.shizune.mistinn.trial;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import life.shizune.mistinn.body.Blows;
import life.shizune.mistinn.duel.Duel;
import life.shizune.mistinn.duel.DuelLevel;
import life.shizune.mistinn.duel.DuelService;
import life.shizune.mistinn.edge.Edge;
import life.shizune.mistinn.fix.Fleeting;
import life.shizune.mistinn.grid.GridInventory;
import life.shizune.mistinn.grid.GridService;
import life.shizune.mistinn.hunt.BeastMark;
import life.shizune.mistinn.hunt.Frenzy;
import life.shizune.mistinn.hunt.GreatBeast;
import life.shizune.mistinn.hunt.WishPendant;
import life.shizune.mistinn.registry.HuntItems;
import life.shizune.mistinn.rift.RiftChild;
import life.shizune.mistinn.skill.SlideService;
import life.shizune.mistinn.skytow.SkytowService;
import life.shizune.mistinn.stamina.RollService;
import life.shizune.mistinn.weapon.ParryService;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * Follows each hunter's fight with each great foe ({@link ParryService#great}) from its first blow to its last, and says
 * what kind of fight it was: whether anything touched the hunter, what they had on, who helped, how long it took. The
 * challenges that ask for one fight done a certain way ({@link Trial}) are settled here when the foe falls.
 */
public final class Bouts {
	/** A fight left alone this long, with the foe whole again, is another fight. */
	private static final long LEFT = 1200L;
	/** Told no more often than this. */
	private static final long QUIET = 200L;
	/** A foe with this share of its health or more has not been worn down by anyone yet. */
	private static final float WHOLE = 0.97F;
	/** How soon a great beast at the last of its frenzy must fall. */
	private static final long FOUR_MINUTES = 4800L;
	/** Blows of the one who was trained whole to be turned aside in one fight. */
	private static final int WORDS = 12;
	private static final EquipmentSlot[] ARMOUR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
	/** What is told apart by name alone: worn or held, it makes a fight too easy to count. */
	private static final String EXEMPT = "mellow_wish";

	/** One hunter's fight with one great foe. */
	private static final class Bout {
		private final LivingEntity foe;
		private final long began;
		/** Begun with the foe whole, in a world where it counts. */
		private final boolean fair;
		private long last;
		/** Something hurt the hunter, whatever became of it. */
		private boolean touched;
		/** Rolled, guarded, slid or was towed. */
		private boolean dodged;
		private boolean mended;
		private boolean armoured;
		private boolean exempt;
		/** Another hunter struck it, or one who came along to the fight. */
		private boolean helped;
		/** Something thrown, fired or set off hurt it, or someone else did. */
		private boolean shot;
		/** A weapon with some edge left hurt it. */
		private boolean keen;
		private int turned;

		private Bout(final LivingEntity foe, final long now, final boolean fair) {
			this.foe = foe;
			this.began = now;
			this.last = now;
			this.fair = fair;
		}
	}

	private static final Map<UUID, List<Bout>> BOUTS = Fleeting.byHunter();
	/** When a fight with something exempt on was last won, and when a hunter was last told that it does not count. */
	private static final Map<UUID, Long> EXEMPTED = Fleeting.byHunter();
	private static final Map<UUID, Long> TOLD = Fleeting.byHunter();

	private Bouts() {
	}

	static void register() {
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
			if (amount > 0.0F && !entity.level().isClientSide() && ParryService.great(entity)) {
				struck(entity, source);
			}
			return true;
		});
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			if (ParryService.great(entity) && !DuelService.practice(entity.level())) {
				for (ServerPlayer hunter : entity.level().getServer().getPlayerList().getPlayers()) {
					Bout bout = of(hunter, entity);
					if (bout != null && hunter.isAlive()) {
						settle(hunter, bout, null, DuelLevel.VETERAN);
					}
				}
			}
			if (entity instanceof ServerPlayer hunter) {
				BOUTS.remove(hunter.getUUID());
			}
		});
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			for (ServerPlayer hunter : server.getPlayerList().getPlayers()) {
				watch(hunter);
			}
		});
	}

	// ── The fight's course ────────────────────────────────────────

	private static @Nullable Bout of(final ServerPlayer hunter, final LivingEntity foe) {
		for (Bout bout : BOUTS.getOrDefault(hunter.getUUID(), List.of())) {
			if (bout.foe == foe) {
				return bout;
			}
		}
		return null;
	}

	/** The fight between these two, begun now if there was none, or none lately. */
	private static Bout met(final ServerPlayer hunter, final LivingEntity foe) {
		long now = foe.level().getGameTime();
		boolean whole = foe.getHealth() >= foe.getMaxHealth() * WHOLE;
		Bout bout = of(hunter, foe);
		if (bout != null && whole && now - bout.last > LEFT) {
			BOUTS.get(hunter.getUUID()).remove(bout);
			bout = null;
		}
		if (bout == null) {
			bout = new Bout(foe, now, whole && (Trials.afield(hunter) || Trials.headOn(hunter, DuelLevel.NIGHTMARE)));
			BOUTS.computeIfAbsent(hunter.getUUID(), id -> new ArrayList<>()).add(bout);
			look(hunter, bout);
		}
		bout.last = now;
		return bout;
	}

	/** Something is about to hurt a great foe. */
	private static void struck(final LivingEntity foe, final DamageSource source) {
		ServerPlayer striker = source.getEntity() instanceof ServerPlayer hunter ? hunter : null;
		if (striker != null) {
			Bout bout = met(striker, foe);
			bout.shot |= !Blows.byHand(source) && (source.getDirectEntity() != striker || source.is(DamageTypeTags.IS_EXPLOSION));
			ItemStack weapon = striker.getMainHandItem();
			bout.keen |= !Edge.has(weapon) || Edge.left(weapon) > 0;
		}
		// what does harm by itself is nobody's doing; another hunter's hand, or another creature's, is
		if (source.getEntity() == null || source.getEntity() == foe) {
			return;
		}
		for (Map.Entry<UUID, List<Bout>> each : BOUTS.entrySet()) {
			for (Bout bout : each.getValue()) {
				if (bout.foe == foe && (striker == null || !striker.getUUID().equals(each.getKey()))) {
					bout.shot = true;
					bout.helped |= striker != null || source.getEntity() instanceof life.shizune.mistinn.dragon.DragonAlly;
				}
			}
		}
	}

	/** What the hunter does and wears while a fight is on. */
	private static void watch(final ServerPlayer hunter) {
		List<Bout> bouts = BOUTS.get(hunter.getUUID());
		if (bouts == null || bouts.isEmpty()) {
			return;
		}
		if (!DuelService.practice(hunter.level())) {
			bouts.removeIf(bout -> bout.foe.isRemoved() || bout.foe.level() != hunter.level());
		}
		bouts.forEach(bout -> look(hunter, bout));
	}

	private static void look(final ServerPlayer hunter, final Bout bout) {
		bout.dodged |= RollService.dodging(hunter) || ParryService.guarding(hunter) || SlideService.sliding(hunter) || SkytowService.towed(hunter)
			|| hunter.isBlocking();
		for (EquipmentSlot slot : ARMOUR) {
			bout.armoured |= !hunter.getItemBySlot(slot).isEmpty();
		}
		bout.exempt |= exempt(hunter);
	}

	/** Whether the hunter has anything on them that would do a challenge for them. */
	private static boolean exempt(final ServerPlayer hunter) {
		GridInventory grid = GridService.get(hunter);
		if (WishPendant.is(grid.necklace()) || exempt(grid.rig()) || exempt(grid.backpack()) || exempt(hunter.getMainHandItem()) || exempt(hunter.getOffhandItem())) {
			return true;
		}
		for (EquipmentSlot slot : ARMOUR) {
			if (HuntItems.MELLOW_WISH_ARMOR.contains(hunter.getItemBySlot(slot).getItem())) {
				return true;
			}
		}
		return false;
	}

	private static boolean exempt(final ItemStack stack) {
		return !stack.isEmpty() && BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().contains(EXEMPT);
	}

	/** Whether what a hunter is doing counts with what they have on; whoever wears something exempt is told so. */
	static boolean fair(final ServerPlayer hunter) {
		if (!exempt(hunter)) {
			return true;
		}
		told(hunter);
		return false;
	}

	private static void told(final ServerPlayer hunter) {
		long now = hunter.level().getGameTime();
		Long last = TOLD.get(hunter.getUUID());
		if (last != null && now - last < QUIET) {
			return;
		}
		TOLD.put(hunter.getUUID(), now);
		hunter.sendSystemMessage(Component.translatable("message.mistinn.trial.exempt").withStyle(ChatFormatting.GRAY));
	}

	/** Whether a fight won since then was won with something exempt on. */
	static boolean exemptSince(final ServerPlayer hunter, final long began) {
		return EXEMPTED.getOrDefault(hunter.getUUID(), Long.MIN_VALUE) >= began;
	}

	// ── What happens to the hunter ────────────────────────────────

	/**
	 * A blow has reached the hunter: asked where it would have landed, before anything takes from it, so that a blow that
	 * comes to nothing has still touched them.
	 */
	public static void touched(final ServerPlayer hunter, final DamageSource source) {
		if (ParryService.lettingThrough()) {
			// turned aside as well as it can be: what a great foe's blow leaves behind is not a blow taken
			return;
		}
		if (source.getEntity() instanceof LivingEntity foe && foe != hunter && ParryService.great(foe)) {
			met(hunter, foe);
		}
		for (Bout bout : BOUTS.getOrDefault(hunter.getUUID(), List.of())) {
			if (!bout.touched) {
				bout.touched = true;
				if (hardest(hunter, bout)) {
					Tally.lose(hunter, Trial.THREE_CLEAN);
				}
			}
		}
		Trials.harmed(hunter);
		TrialFeet.harmed(hunter);
	}

	/** A great foe's blow was turned aside as well as it can be. */
	static void turned(final ServerPlayer hunter, final LivingEntity foe) {
		met(hunter, foe).turned++;
	}

	/** A great foe's blow went past them. */
	static void slipped(final ServerPlayer hunter, final LivingEntity foe) {
		met(hunter, foe);
	}

	/** They were treated, or ate or drank something. */
	public static void mended(final Entity patient) {
		if (patient instanceof ServerPlayer hunter) {
			BOUTS.getOrDefault(hunter.getUUID(), List.of()).forEach(bout -> bout.mended = true);
		}
	}

	// ── How it ends ───────────────────────────────────────────────

	/** Whether this is one of the hardest there are: head on at 歷戰, or in the wild one that is, or one at the last of its frenzy. */
	private static boolean hardest(final ServerPlayer hunter, final Bout bout) {
		return DuelService.practice(hunter.level()) ? Trials.headOn(hunter, DuelLevel.VETERAN) : worst(bout.foe);
	}

	private static boolean worst(final LivingEntity foe) {
		return foe instanceof GreatBeast beast && (beast.mark() == BeastMark.VETERAN || last(beast));
	}

	private static boolean last(final LivingEntity foe) {
		return foe instanceof GreatBeast beast && Frenzy.of(beast) >= Frenzy.MOST;
	}

	/** A head-on fight is over, won or not. */
	public static void headOn(final ServerPlayer hunter, final Duel duel, final DuelLevel level, final boolean won) {
		List<Bout> bouts = BOUTS.remove(hunter.getUUID());
		if (!won) {
			Trials.headOnLost(hunter);
		} else if (bouts != null && !bouts.isEmpty() && level.compareTo(DuelLevel.NIGHTMARE) >= 0) {
			// only ever one there
			settle(hunter, bouts.getLast(), duel, level);
		}
	}

	/** The foe is down: what kind of fight it was. */
	private static void settle(final ServerPlayer hunter, final Bout bout, final @Nullable Duel duel, final DuelLevel level) {
		if (duel == null) {
			BOUTS.get(hunter.getUUID()).remove(bout);
		}
		look(hunter, bout);
		if (!bout.fair || duel == null && !Trials.afield(hunter)) {
			return;
		}
		if (bout.exempt) {
			EXEMPTED.put(hunter.getUUID(), hunter.level().getGameTime());
		}
		Set<Trial> done = done(bout, duel, level);
		boolean veteran = duel != null && level == DuelLevel.VETERAN;
		boolean clean = (veteran || duel == null && worst(bout.foe)) && !bout.touched && !bout.helped;
		if (bout.exempt) {
			if (!done.isEmpty() || clean || veteran) {
				told(hunter);
			}
			return;
		}
		done.forEach(trial -> Trials.met(hunter, trial));
		if (clean) {
			Tally.add(hunter, Trial.THREE_CLEAN, 1);
		}
		if (veteran) {
			Trials.headOnWon(hunter, duel);
		}
	}

	/** The challenges a fight like this one meets by itself. */
	private static Set<Trial> done(final Bout bout, final @Nullable Duel duel, final DuelLevel level) {
		Set<Trial> done = EnumSet.noneOf(Trial.class);
		boolean alone = !bout.helped;
		boolean whole = duel == Duel.RUST_APOSTLE;
		if (whole && bout.turned >= WORDS) {
			done.add(Trial.TWELVE_WORDS);
		}
		if (duel != null && level != DuelLevel.VETERAN) {
			return done;
		}
		if (whole && !bout.mended) {
			done.add(Trial.EMPTY_POUCH);
		}
		if (whole && !bout.touched) {
			done.add(Trial.NOT_A_MARK);
		}
		boolean hardest = duel != null || worst(bout.foe);
		if (hardest && alone && !bout.touched) {
			done.add(Trial.CLEAN_TEN);
			if (!bout.dodged) {
				done.add(Trial.ONLY_WALK);
			}
		}
		if (hardest && duel == null && alone && !bout.keen && !bout.shot) {
			done.add(Trial.BLUNT_TEN);
		}
		if (duel == null && last(bout.foe) && alone && bout.last - bout.began <= FOUR_MINUTES) {
			done.add(Trial.FOUR_MINUTES);
		}
		if (bout.foe instanceof Warden && !bout.shot && !bout.touched) {
			done.add(Trial.WARDEN);
		}
		if (bout.foe instanceof RiftChild && alone && !bout.armoured) {
			done.add(Trial.BARE_RIFT);
		}
		return done;
	}
}
