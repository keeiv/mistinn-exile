package life.shizune.mistinn.body;

import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.enemy.ExecutionService;
import life.shizune.mistinn.grid.GridRules;
import life.shizune.mistinn.hardship.Hardship;
import life.shizune.mistinn.medical.TreatmentService;
import life.shizune.mistinn.mixin.LivingEntityInvoker;
import life.shizune.mistinn.registry.MistinnAttachments;
import life.shizune.mistinn.registry.MistinnSounds;
import life.shizune.mistinn.skill.SkillService;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Health split into body parts. Outside creative, every hit lands on a part (or spreads over
 * several), each part is protected only by the gear that covers it, and three destroyed parts
 * kill. Vanilla health is kept in step as a hidden summary so that the rest of the game (death,
 * mobs, effects) keeps working.
 */
public final class BodyService {
	/** Part health per point of vanilla damage: a zombie's 3-point blow takes 18 from a part. */
	public static final float DAMAGE_SCALE = 6.0F;
	/** Damage that reaches a destroyed part spreads over the others at this rate. */
	public static final float OVERFLOW = 0.7F;
	/** Natural recovery: every this many ticks, each damaged but living part regains one point. */
	public static final int REGEN_INTERVAL = 100;
	/** Natural recovery needs at least this much food. */
	public static final int REGEN_FOOD = 6;
	/** Extra exhaustion per tick while the torso is destroyed: hunger runs about three times as fast. */
	public static final float TORSO_HUNGER = 0.01F;
	/** A totem saves a hunter with three dead parts by bringing them back to this. */
	public static final float TOTEM_REVIVE = 8.0F;
	/** The highest share of a hunter's height a blow is aimed at, before the spread: a zombie's reach. */
	public static final double HIGHEST_AIM = 0.75;

	private static final Identifier LEGS_ID = Mistinn.id("body_legs");
	private static final Identifier ARMS_ID = Mistinn.id("body_arms");

	/** True while {@link #hurt} runs: vanilla's own death check follows it. */
	private static boolean hurting;
	private static boolean held;
	/** The blow being taken while {@link #hurting}: whether it may put the hunter down instead of killing them. */
	private static @Nullable DamageSource hurtingSource;

	private BodyService() {
	}

	// ── State ────────────────────────────────────────────────────

	public static boolean applies(final Player player) {
		return GridRules.usesGrid(player);
	}

	public static Body get(final Player player) {
		Body body = player.getAttached(MistinnAttachments.BODY);
		return body != null ? body : Body.whole(max(player));
	}

	/** What each of this hunter's parts holds when whole: more with constitution. */
	public static float max(final Player player) {
		return SkillService.partCeiling(player);
	}

	/** Brings parts above the hunter's ceiling (constitution lost) down to it. */
	public static void fitCeiling(final ServerPlayer player) {
		if (!applies(player) || player.isDeadOrDying()) {
			return;
		}
		Body body = player.getAttached(MistinnAttachments.BODY);
		if (body == null) {
			syncHealth(player, get(player));
			return;
		}
		float max = max(player);
		Body fitted = body;
		for (BodyPart part : BodyPart.values()) {
			if (fitted.get(part) > max) {
				fitted = fitted.with(part, max);
			}
		}
		if (fitted.equals(body)) {
			syncHealth(player, body);
		} else {
			set(player, fitted);
		}
	}

	/** Stores the body and brings vanilla health and the part penalties in line with it. */
	public static void set(final ServerPlayer player, final Body mended) {
		// a lost limb stays at nothing, whatever tried to mend it
		Body body = life.shizune.mistinn.path.Thirteenth.held(player, LostLimbs.hold(player, mended));
		Body before = get(player);
		if (body.lethal() && (life.shizune.mistinn.duel.DuelService.spares(player) || life.shizune.mistinn.board.BoardService.spares(player))) {
			// a practice fight is lost, not died in: the hunter is whole again on the quay
			held = true;
			return;
		}
		// 不屈: once in ten minutes the blow that would kill leaves the hunter on the last of their strength;
		// not for one already down (going down holds them anyway), and not against a finisher's last blow
		boolean finisher = hurting && hurtingSource != null && hurtingSource.is(ExecutionService.DAMAGE);
		if (!finisher && !life.shizune.mistinn.team.DownService.isDown(player)) {
			Body stood = life.shizune.mistinn.skill.BodyPerks.unyielding(player, body);
			// then the one thing that answers after it, though not out of the world
			if (!(hurting && hurtingSource != null && hurtingSource.is(DamageTypeTags.BYPASSES_INVULNERABILITY))) {
				stood = life.shizune.mistinn.trial.BoonGuards.answered(player, stood);
			}
			held |= stood != body;
			body = stood;
		}
		if (body.lethal()) {
			// with a teammate on their feet the hunter goes down instead; once down, nothing here kills them
			boolean down = life.shizune.mistinn.team.DownService.isDown(player);
			if (down || life.shizune.mistinn.team.DownService.goesDown(player, hurting ? hurtingSource : null)) {
				Body last = life.shizune.mistinn.team.DownService.held(player, body);
				if (!last.lethal()) {
					held = true;
					player.setAttached(MistinnAttachments.BODY, last);
					syncHealth(player, last);
					if (!down) {
						life.shizune.mistinn.team.DownService.knockDown(player, hurting ? hurtingSource : null);
					}
					if (!last.equals(before)) {
						applyPenalties(player, last);
					}
					return;
				}
			}
		}
		player.setAttached(MistinnAttachments.BODY, body);
		if (body.lethal()) {
			player.setHealth(0.0F);
			if (!hurting && !player.isRemoved()) {
				// outside a hit nothing else would notice: die properly (drops, residue, death screen)
				DamageSource worn = player.damageSources().generic();
				if (!((LivingEntityInvoker) player).mistinn$checkTotemDeathProtection(worn)) {
					player.die(worn);
				}
			}
		} else {
			syncHealth(player, body);
			if (body.destroyedCount() > before.destroyedCount()) {
				// a part gives out: a crack of bone and a sharp breath
				player.level().playSound(null, player.getX(), player.getY(), player.getZ(), MistinnSounds.LIMB_DESTROYED, SoundSource.PLAYERS, 1.0F, 0.95F + player.getRandom().nextFloat() * 0.1F);
			}
		}
		if (!body.equals(before)) {
			applyPenalties(player, body);
		}
	}

	private static void syncHealth(final ServerPlayer player, final Body body) {
		float share = Math.min(1.0F, body.total() / (max(player) * BodyPart.values().length));
		player.setHealth(Math.max(1.0F, player.getMaxHealth() * share));
	}

	/** Restore every body part. */
	public static void restoreAll(final ServerPlayer player) {
		set(player, Body.whole(max(player)));
	}

	// ── Where a hit lands ─────────────────────────────────────────

	/**
	 * A hit on one part (with the face as a zone of the head, in two halves: {@code lower} is the mouth and the jaw), on
	 * both legs, or on the whole body.
	 */
	public record Hit(@Nullable BodyPart part, boolean face, boolean lower, boolean legs, boolean whole) {
		public static Hit on(final BodyPart part, final boolean face) {
			return new Hit(part, face, false, false, false);
		}

		/** The face: its upper half (the eyes and the brow) or its lower half (the mouth and the jaw). */
		public static Hit face(final boolean lower) {
			return new Hit(BodyPart.HEAD, true, lower, false, false);
		}

		public static final Hit LEGS = new Hit(null, false, false, true, false);
		public static final Hit WHOLE = new Hit(null, false, false, false, true);
	}

	/**
	 * Where the lower face ends, as a share of the body's height. A blow that lands on the head (from 0.8 up) is spread
	 * over the head's eight rows of pixels to the crown (1.0); the mouth and the jaw are the bottom two rows. Blows
	 * aimed a little below an attacker's eyes land there about one face hit in four.
	 */
	public static final double LOWER_FACE = 0.85;

	/** Hits aimed by an attacker that knows where it strikes; used once, by the next hit on that hunter. */
	private static final java.util.Map<java.util.UUID, Hit> AIMED = life.shizune.mistinn.fix.Fleeting.byHunter();

	/**
	 * Aims the next hit on this hunter at a part. A tall keeper would otherwise land every blow
	 * on the head; its moves choose their target (a sweep at the body, a slam at the legs).
	 */
	public static void aim(final ServerPlayer player, final Hit hit) {
		AIMED.put(player.getUUID(), hit);
	}

	/** Drops an aim that was not used (the hit was blocked or ignored). */
	public static void clearAim(final ServerPlayer player) {
		AIMED.remove(player.getUUID());
	}

	public static Hit locate(final ServerPlayer player, final DamageSource source) {
		Hit aimed = AIMED.remove(player.getUUID());
		if (aimed != null) {
			return aimed;
		}
		if (source.is(DamageTypeTags.IS_FALL) || source.is(DamageTypes.STALAGMITE)) {
			return Hit.LEGS;
		}
		if (Ailments.airless(source)) {
			return Hit.on(Ailments.breathless(get(player)), false);
		}
		if (source.is(DamageTypes.FLY_INTO_WALL)) {
			return Hit.on(BodyPart.HEAD, false);
		}
		if (source.is(DamageTypeTags.IS_FIRE) || source.is(DamageTypeTags.IS_EXPLOSION) || source.is(DamageTypeTags.IS_FREEZING)
			|| source.is(DamageTypeTags.IS_LIGHTNING) || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
			return Hit.WHOLE;
		}
		Entity direct = source.getDirectEntity();
		Vec3 from = source.getSourcePosition();
		if (direct == null && from == null) {
			// starving, poison, wither and the like
			return Hit.on(BodyPart.TORSO, false);
		}
		RandomSource random = player.getRandom();
		double height;
		if (direct instanceof LivingEntity attacker && direct == source.getEntity()) {
			// a blow lands a little below the attacker's eyes, give or take
			height = blowHeight(attacker.getEyeY(), player) + random.nextGaussian() * 0.35;
		} else if (direct != null) {
			height = direct.getY() + direct.getBbHeight() / 2.0;
		} else {
			height = from.y;
		}
		Vec3 origin = direct != null ? direct.position() : from;
		return locate(player, (height - player.getY()) / player.getBbHeight(), origin, random);
	}

	/** Where a blow is aimed, before the spread: below the attacker's eyes, never above a man-high reach (a tall one strikes the body too). */
	public static double blowHeight(final double attackerEyeY, final Player hunter) {
		return Math.min(attackerEyeY - 0.4, hunter.getY() + hunter.getBbHeight() * HIGHEST_AIM);
	}

	/** Picks the part from where on the body (0 feet, 1 crown) and from which side the hit came. */
	public static Hit locate(final ServerPlayer player, final double heightShare, final Vec3 origin, final RandomSource random) {
		return HitPlace.locate(player.getX(), player.getZ(), player.getYRot(), heightShare, origin, random);
	}

	// ── Taking damage ─────────────────────────────────────────────

	/** Replaces vanilla's {@code actuallyHurt} for hunters: armour by part, then parts. */
	public static void hurt(final ServerPlayer player, final ServerLevel level, final DamageSource source, final float incoming) {
		// taken first: a blow that comes to nothing here leaves no aim behind for the next one
		Hit aimed = AIMED.remove(player.getUUID());
		if (player.isInvulnerableTo(level, source) || ExecutionService.holdsBlow(player, source) || ExecutionService.headshotLands(player, source)) {
			return;
		}
		if (life.shizune.mistinn.team.DownService.isDown(player)) {
			if (!life.shizune.mistinn.team.DownService.killsOutright(source)) {
				// no part gives out further on the ground; each hit costs them time instead
				life.shizune.mistinn.team.DownService.hitWhileDown(player, source);
				return;
			}
			// the void, /kill or a finisher's last blow: no more lying there, it ends now
			life.shizune.mistinn.team.DownService.letUp(player);
		}
		float damage = Math.min(incoming, 1.0E6F);
		boolean execution = ExecutionService.finalBlow(player, source);
		Hit hit = execution ? Hit.on(BodyPart.TORSO, false) : aimed != null ? aimed : locate(player, source);
		if (!source.is(DamageTypeTags.BYPASSES_ARMOR)) {
			EquipmentSlot[] slots = Covering.slots(hit);
			float armor = life.shizune.mistinn.path.PathTraits.armour(player);
			float toughness = 0.0F;
			for (EquipmentSlot slot : slots) {
				armor += attribute(player.getItemBySlot(slot), slot, Attributes.ARMOR);
				toughness += attribute(player.getItemBySlot(slot), slot, Attributes.ARMOR_TOUGHNESS);
			}
			if (hit.face()) {
				armor += BodyGear.faceArmor(player, hit.lower());
				BodyGear.wearMask(player, damage, hit.lower());
			}
			if (slots.length > 0) {
				life.shizune.mistinn.skill.Masteries.wear(player, source, damage, slots);
			}
			damage = CombatRules.getDamageAfterAbsorb(player, damage, source, armor, toughness);
		}
		damage = ((LivingEntityInvoker) player).mistinn$getDamageAfterMagicAbsorb(source, damage);
		if (damage > 0.0F) {
			life.shizune.mistinn.trial.Bouts.touched(player, source);
		}
		if (!execution && damage > 0.0F && life.shizune.mistinn.trial.BoonGuards.nothing(player, source)) {
			return;
		}
		float lent = Math.min(damage, player.getAbsorptionAmount());
		player.setAbsorptionAmount(player.getAbsorptionAmount() - lent);
		player.awardStat(Stats.DAMAGE_ABSORBED, Math.round(lent * 10.0F));
		damage -= lent;
		if (damage <= 0.0F) {
			return;
		}
		if (!execution && ExecutionService.begins(player, source)) {
			return;
		}
		// the world's hardship: softer blows when easy, harder ones at Rust Anchor; in a practice fight, the level picked for it
		damage *= Hardship.of(player).damageTaken * life.shizune.mistinn.duel.DuelService.taken(player) * life.shizune.mistinn.board.BoardService.taken(player);
		// a creature's blow lands twice as hard on a hunter in the night-vision goggles' stalking mode
		if (source.getEntity() instanceof net.minecraft.world.entity.monster.Enemy && life.shizune.mistinn.gear.NightVision.stalking(player)) {
			damage *= life.shizune.mistinn.gear.NightVision.STALK_DAMAGE;
		}
		// and a little softer for the Rust Anchor's apostle
		damage *= life.shizune.mistinn.achievement.ApostleService.taken(player);
		// and softer for one hardened by many fights
		damage *= life.shizune.mistinn.skill.Masteries.hardened(player);
		damage *= life.shizune.mistinn.path.Thirteenth.taken(player);
		// the constitution roads: a thick hide against falls and blasts, a guarded heart against blows to the head and chest
		damage *= life.shizune.mistinn.skill.BodyPerks.taken(player, source, hit.part());
		// and by what the hardest challenges taught
		damage *= life.shizune.mistinn.trial.BoonGuards.taken(player, source, Covering.bared(hit));
		damage = life.shizune.mistinn.gear.WishArmor.met(player, source, hit, damage);
		damage = life.shizune.mistinn.comrade.ComradeSongs.taken(player, source, hit.part(), damage);
		player.causeFoodExhaustion(source.getFoodExhaustion());
		// a heavy blow breaks off whatever the hunter was treating or mending
		TreatmentService.hurt(player, damage);
		player.getCombatTracker().recordDamage(source, damage);
		player.awardStat(Stats.DAMAGE_TAKEN, Math.round(Math.min(damage, 1.0E5F) * 10.0F));
		hurting = true;
		hurtingSource = source;
		held = false;
		Body body = get(player);
		try {
			set(player, execution ? body.with(BodyPart.TORSO, 0.0F) : apply(body, hit, damage * DAMAGE_SCALE));
		} finally {
			hurting = false;
			hurtingSource = null;
		}
		// a blow held at the last (gone down, unyielding, a practice fight lost) has done all it does
		if (player.isAlive() && !held) {
			// blows may open a bleeding wound, falls and crushing blows may break a limb
			WoundService.afterHit(player, hit, source, damage * DAMAGE_SCALE);
			// and in a Rust Anchor world, out in the field, take one off
			LostLimbs.afterHit(player, hit, source, damage * DAMAGE_SCALE, body);
			// a bloodthirsty elite's blow always bleeds, and feeds it
			life.shizune.mistinn.elite.EliteService.struck(player, hit, source, damage);
		}
		player.gameEvent(GameEvent.ENTITY_DAMAGE);
	}

	private static float attribute(final ItemStack stack, final EquipmentSlot slot, final Holder<Attribute> attribute) {
		float[] sum = {0.0F};
		stack.forEachModifier(slot, (holder, modifier) -> {
			if (holder.equals(attribute) && modifier.operation() == AttributeModifier.Operation.ADD_VALUE) {
				sum[0] += (float) modifier.amount();
			}
		});
		return sum[0];
	}

	/** Spreads part damage according to the hit. */
	public static Body apply(final Body before, final Hit hit, final float amount) {
		Body body = before;
		if (hit.whole()) {
			float each = amount / BodyPart.values().length;
			for (BodyPart part : BodyPart.values()) {
				body = damage(body, part, each);
			}
			return body;
		}
		if (hit.legs()) {
			body = damage(body, BodyPart.LEFT_LEG, amount / 2.0F);
			return damage(body, BodyPart.RIGHT_LEG, amount / 2.0F);
		}
		return damage(body, hit.part() == null ? BodyPart.TORSO : hit.part(), amount);
	}

	/** Damages one part; what a destroyed part cannot take spreads over the living ones, weakened. */
	public static Body damage(final Body before, final BodyPart part, final float amount) {
		Body body = before;
		float left = body.get(part);
		float spill;
		if (left <= 0.0F) {
			spill = amount;
		} else {
			body = body.with(part, left - amount);
			spill = Math.max(0.0F, amount - left);
		}
		if (spill <= 0.0F) {
			return body;
		}
		int living = BodyPart.values().length - body.destroyedCount();
		if (living == 0) {
			return body;
		}
		float each = spill * OVERFLOW / living;
		for (BodyPart other : BodyPart.values()) {
			if (!body.destroyed(other)) {
				body = body.with(other, body.get(other) - each);
			}
		}
		return body;
	}

	/**
	 * Strain the legs cannot take any more (a dive on destroyed legs) is shared equally over the
	 * living parts of the upper body: head, torso and arms.
	 */
	public static void strainUpper(final ServerPlayer player, final float amount) {
		Body body = get(player);
		java.util.List<BodyPart> upper = new java.util.ArrayList<>();
		for (BodyPart part : BodyPart.values()) {
			if (!part.isLeg() && !body.destroyed(part)) {
				upper.add(part);
			}
		}
		if (upper.isEmpty()) {
			upper.add(BodyPart.TORSO);
		}
		for (BodyPart part : upper) {
			body = damage(body, part, amount / upper.size());
		}
		set(player, body);
	}

	/** Strain spread evenly over every living part: a roll on destroyed parts the hunter cannot feel under painkillers. */
	public static void strainWhole(final ServerPlayer player, final float amount) {
		Body body = get(player);
		java.util.List<BodyPart> living = new java.util.ArrayList<>();
		for (BodyPart part : BodyPart.values()) {
			if (!body.destroyed(part)) {
				living.add(part);
			}
		}
		if (living.isEmpty()) {
			return;
		}
		for (BodyPart part : living) {
			body = damage(body, part, amount / living.size());
		}
		set(player, body);
	}

	// ── Healing ───────────────────────────────────────────────────

	/** Vanilla healing (potions, golden apples) mends living parts, most hurt first; never a destroyed one. */
	public static void heal(final ServerPlayer player, final float vanillaAmount) {
		if (vanillaAmount <= 0.0F || player.isDeadOrDying()) {
			return;
		}
		set(player, mend(get(player), vanillaAmount * DAMAGE_SCALE, max(player)));
	}

	/** Mends living parts up to the base ceiling, most hurt first. */
	public static Body mend(final Body body, final float amount) {
		return mend(body, amount, BodyPart.MAX);
	}

	/** Mends living parts up to {@code ceiling}, most hurt first, at most 4 at a time per part. */
	public static Body mend(final Body before, final float total, final float ceiling) {
		Body body = before;
		float amount = total;
		while (amount > 0.01F) {
			BodyPart lowest = null;
			for (BodyPart part : BodyPart.values()) {
				float value = body.get(part);
				if (value > 0.0F && value < ceiling && (lowest == null || value < body.get(lowest))) {
					lowest = part;
				}
			}
			if (lowest == null) {
				break;
			}
			float give = Math.min(amount, Math.min(ceiling - body.get(lowest), 4.0F));
			body = body.with(lowest, body.get(lowest) + give);
			amount -= give;
		}
		return body;
	}

	// ── Every tick ────────────────────────────────────────────────

	public static void tick(final MinecraftServer server) {
		// the world's hardship sets how often a part regains a point
		int interval = Math.max(1, Math.round(REGEN_INTERVAL * Hardship.of(server).recovery));
		boolean regenTick = server.getTickCount() % interval == 0;
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			if (!applies(player) || player.isDeadOrDying()) {
				continue;
			}
			Body body = get(player);
			if (body.lethal()) {
				// alive with three dead parts: a totem caught the fall
				set(player, TotemCatch.revived(body));
				continue;
			}
			if (UsableBody.of(player).destroyed(BodyPart.TORSO)) {
				player.causeFoodExhaustion(TORSO_HUNGER);
			}
			if (regenTick && player.level().getGameRules().get(GameRules.NATURAL_HEALTH_REGENERATION) && player.getFoodData().getFoodLevel() >= REGEN_FOOD) {
				Body mended = body;
				float max = max(player);
				for (BodyPart part : BodyPart.values()) {
					float value = mended.get(part);
					// an open wound or a starved limb does not mend by itself
					if (value > 0.0F && value < max && !WoundService.drains(player, part)) {
						mended = mended.with(part, Math.min(max, value + life.shizune.mistinn.skill.BodyPerks.mending(player)
							* life.shizune.mistinn.trial.BoonGuards.mending(player) * life.shizune.mistinn.home.Fireside.mending(player)));
						player.causeFoodExhaustion(0.05F);
					}
				}
				if (!mended.equals(body)) {
					set(player, mended);
					continue;
				}
			}
			if (server.getTickCount() % 20 == 0) {
				// something else (a max health change, another mod) may have moved vanilla health
				syncHealth(player, body);
			}
		}
	}

	// ── Destroyed parts ───────────────────────────────────────────

	/**
	 * Each dead leg slows and weighs down; each dead arm weakens blows and work. A broken limb not
	 * held by a splint counts as dead. Painkillers hide all of it while they last, all but a lost
	 * leg ({@link LostLimbs}): that takes the jump and half the pace, and with both gone the hunter
	 * crawls. An iron limb ({@link IronLimbs}) is a part of that burden, and its weight is no pain.
	 */
	public static void applyPenalties(final ServerPlayer player, final Body body) {
		boolean numb = TreatmentService.numb(player);
		int lost = LostLimbs.mask(player);
		int iron = IronLimbs.mask(player);
		double legs = felt(player, body, numb, lost, iron, BodyPart.LEFT_LEG) + felt(player, body, numb, lost, iron, BodyPart.RIGHT_LEG);
		double arms = felt(player, body, numb, lost, iron, BodyPart.LEFT_ARM) + felt(player, body, numb, lost, iron, BodyPart.RIGHT_ARM);
		int lostLegs = LostLimbs.legs(player);
		// both legs lost: crawling, which is slow of itself (see the pose), a little slower still
		double pace = lostLegs == 2 ? -0.5 : lostLegs == 1 ? Math.min(-0.5, -0.25 * legs) : -0.25 * legs;
		penalty(player, Attributes.MOVEMENT_SPEED, LEGS_ID, pace);
		penalty(player, Attributes.JUMP_STRENGTH, LEGS_ID, lostLegs > 0 ? -1.0 : -0.25 * legs);
		penalty(player, Attributes.ATTACK_DAMAGE, ARMS_ID, -0.25 * arms);
		penalty(player, Attributes.ATTACK_SPEED, ARMS_ID, -0.2 * arms);
		penalty(player, Attributes.BLOCK_BREAK_SPEED, ARMS_ID, -0.3 * arms);
	}

	/** How much of a limb's burden is felt: one for a dead, broken or lost limb, less for an iron one, none for pain that is numbed. */
	private static double felt(final ServerPlayer player, final Body body, final boolean numb, final int lost, final int iron, final BodyPart part) {
		if (LostLimbs.lost(iron, part)) {
			return IronLimbs.BURDEN;
		}
		if (numb) {
			// there is no leg to stand on; a lost arm only aches, and the other strikes as hard as ever
			return LostLimbs.lost(lost, part) && part.isLeg() ? 1 : 0;
		}
		if (LostLimbs.lost(lost, part) || body.destroyed(part)) {
			return 1;
		}
		// 忍痛: one who bears the pain limps less on a broken leg
		return !WoundService.broken(player, part) ? 0 : part.isLeg() ? life.shizune.mistinn.skill.BodyPerks.brokenLeg(player) : 1;
	}

	private static void penalty(final ServerPlayer player, final Holder<Attribute> attribute, final Identifier id, final double amount) {
		AttributeInstance instance = player.getAttribute(attribute);
		if (instance == null) {
			return;
		}
		if (amount == 0.0) {
			instance.removeModifier(id);
		} else {
			instance.addOrUpdateTransientModifier(new AttributeModifier(id, amount, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
		}
	}
}
