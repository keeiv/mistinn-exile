package life.shizune.mistinn.skill;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import life.shizune.mistinn.body.Body;
import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.registry.MistinnAttachments;
import life.shizune.mistinn.body.LostLimbs;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/**
 * The knacks and capstones of the two constitution roads. Bone: 硬骨 (bones break less often), 忍痛 (a broken leg slows
 * less), 厚皮 (falls and blasts hurt less), 護心 (blows to the head and chest hurt less) and the capstone 鐵骨 (blows
 * never break a bone, only falls and blasts). Blood: 止血 (wounds bleed slower), 耐飢 (hunger comes slower), 回氣 (out
 * of a fight, parts mend twice as fast), 熱血 (with the body nearly spent, blows go deeper) and the capstone 不屈 (once in
 * ten minutes, a blow that would kill leaves the hunter standing on the last of their strength).
 */
public final class BodyPerks {
	public static final String HARD = "bone_hard";
	public static final String GRIT = "bone_grit";
	public static final String THICK = "bone_thick";
	public static final String HEART = "bone_heart";
	public static final String IRON = "bone_capstone";
	public static final String CLOT = "blood_clot";
	public static final String FAST = "blood_hunger";
	public static final String MEND = "blood_mend";
	public static final String FURY = "blood_fury";
	public static final String UNYIELDING = "blood_capstone";

	/** 硬骨: of the chance a bone breaks, what is left. */
	public static final float HARD_BREAK = 0.75F;
	/** 忍痛: how much of a limp a broken leg still gives. */
	public static final double GRIT_LIMP = 0.5;
	/** 厚皮: of a fall's or a blast's harm, what is left. */
	public static final float THICK_TAKEN = 0.85F;
	/** 護心: of a blow to the head or chest, what is left. */
	public static final float HEART_TAKEN = 0.9F;
	/** 止血: of the bleeding, what is left. */
	public static final float CLOT_BLEED = 0.7F;
	/** 耐飢: of hunger, what is left. */
	public static final float FAST_HUNGER = 0.8F;
	/** 回氣: ticks without harm before the body counts as out of a fight. */
	public static final int MEND_CALM = 200;
	/** 熱血: below this share of the whole body, blows go {@link #FURY_BONUS} deeper. */
	public static final float FURY_BELOW = 0.3F;
	public static final float FURY_BONUS = 0.15F;
	/** 不屈: how often it holds, and the resistance it leaves, in ticks. */
	public static final long UNYIELDING_EVERY = 20L * 60L * 10L;
	public static final int UNYIELDING_GUARD = 60;

	/** When each hunter was last hurt, for 回氣. */
	private static final Map<UUID, Long> HURT_AT = new HashMap<>();

	private BodyPerks() {
	}

	public static void register() {
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> HURT_AT.clear());
	}

	private static boolean has(final Player player, final String id) {
		return SkillService.get(player).has(id);
	}

	// ── Bone ───────────────────────────────────────────────────────

	/** 硬骨 and 鐵骨: the chance a hit breaks a bone, for this hunter; {@code blow} is a blow, not a fall or a blast. */
	public static float breakChance(final Player player, final float chance, final boolean blow) {
		if (blow && has(player, IRON)) {
			return 0.0F;
		}
		return has(player, HARD) ? chance * HARD_BREAK : chance;
	}

	/** 忍痛: how much of a limp a broken leg gives this hunter, one being a whole limp. */
	public static double brokenLeg(final Player player) {
		return has(player, GRIT) ? GRIT_LIMP : 1.0;
	}

	/** 厚皮 and 護心: what is left of harm from this source landing on this part ({@code null}: the legs or the whole body). */
	public static float taken(final ServerPlayer player, final DamageSource source, final @Nullable BodyPart part) {
		HURT_AT.put(player.getUUID(), player.level().getGameTime());
		float taken = 1.0F;
		if ((source.is(DamageTypeTags.IS_FALL) || source.is(DamageTypeTags.IS_EXPLOSION)) && has(player, THICK)) {
			taken *= THICK_TAKEN;
		}
		if ((part == BodyPart.HEAD || part == BodyPart.TORSO) && has(player, HEART)) {
			taken *= HEART_TAKEN;
		}
		return taken;
	}

	// ── Blood ──────────────────────────────────────────────────────

	/** 止血: a second's bleeding for this hunter. */
	public static float bleed(final Player player, final float bleed) {
		return has(player, CLOT) ? bleed * CLOT_BLEED : bleed;
	}

	/** 耐飢: hunger for this hunter. */
	public static float hunger(final Player player, final float exhaustion) {
		return has(player, FAST) ? exhaustion * FAST_HUNGER : exhaustion;
	}

	/** 回氣: points a part mends each time the body mends, for this hunter now. */
	public static float mending(final ServerPlayer player) {
		if (!has(player, MEND)) {
			return 1.0F;
		}
		Long hurt = HURT_AT.get(player.getUUID());
		return hurt == null || player.level().getGameTime() - hurt >= MEND_CALM ? 2.0F : 1.0F;
	}

	/** 熱血: what a blow of this hunter's gains, with their body nearly spent. */
	public static float fury(final ServerPlayer player) {
		if (!has(player, FURY)) {
			return 0.0F;
		}
		Body body = BodyService.get(player);
		return body.total() < FURY_BELOW * BodyService.max(player) * BodyPart.values().length ? FURY_BONUS : 0.0F;
	}

	/**
	 * 不屈: a body about to kill the hunter, held instead at the last of its strength once in ten minutes, with a moment's
	 * resistance after. Any other body passes through.
	 */
	public static Body unyielding(final ServerPlayer player, final Body body) {
		if (!body.lethal() || !has(player, UNYIELDING)) {
			return body;
		}
		long now = player.level().getGameTime();
		long last = player.getAttachedOrElse(MistinnAttachments.UNYIELDING, Long.MIN_VALUE / 2);
		if (now - last < UNYIELDING_EVERY && now >= last) {
			return body;
		}
		Body held = body;
		for (BodyPart part : BodyPart.values()) {
			if (!held.lethal()) {
				break;
			}
			if (held.destroyed(part) && !LostLimbs.lost(player, part)) {
				held = held.with(part, 1.0F);
			}
		}
		if (held.lethal()) {
			return body;
		}
		player.setAttached(MistinnAttachments.UNYIELDING, now);
		player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, UNYIELDING_GUARD, 2, false, true));
		player.sendOverlayMessage(Component.translatable("message.mistinn.skill.unyielding"));
		return held;
	}

	/** Ticks until 不屈 holds again, for tests and the chart. */
	public static long unyieldingIn(final ServerPlayer player) {
		long last = player.getAttachedOrElse(MistinnAttachments.UNYIELDING, Long.MIN_VALUE / 2);
		return Math.max(0L, UNYIELDING_EVERY - (player.level().getGameTime() - last));
	}
}
