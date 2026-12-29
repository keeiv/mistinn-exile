package life.shizune.mistinn.awakening;

import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import life.shizune.mistinn.fix.Fleeting;
import life.shizune.mistinn.hunt.BeastPart;
import life.shizune.mistinn.hunt.BeastTrips;
import life.shizune.mistinn.hunt.GreatBeast;
import life.shizune.mistinn.stamina.StaminaService;
import life.shizune.mistinn.weapon.bow.BowDraw;
import life.shizune.mistinn.weapon.bow.HuntingBowItem;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** The third step's traits: what blow after blow on the same beast comes to. */
public final class TraitMarks {
	/** 拆甲: blows in a row on one part that loosen it, how long there may be between two, how long it stays loose and how much harder it wears. */
	public static final int LOOSENS = 2;
	public static final int BETWEEN = 60;
	public static final int LOOSE = 120;
	public static final float LOOSE_WEAR = 1.5F;
	/** 逐傷: ticks between two breaths taken back. */
	public static final int BREATH = 30;
	/** 震髓: full blows into a beast's own blow that break it off the first time, and how many more each time after. */
	public static final int QUAKES = 2;
	public static final int STEADIER = 1;

	/** The part a hunter keeps striking, how often in a row, when last, and until when it is loose. */
	private record Focus(UUID beast, String part, int count, long last, long loose) {
	}

	/** How far a beast is shaken, and how often it has been brought down by it. */
	private record Shaken(int count, int downs) {
	}

	private static final Map<UUID, Focus> FOCUS = Fleeting.byHunter();
	private static final Map<UUID, Long> BREATHED = Fleeting.byHunter();
	private static final Map<GreatBeast, Shaken> SHAKEN = new WeakHashMap<>();

	private TraitMarks() {
	}

	/** 拆甲: a blow on an unbroken part; returns how much harder it wears at it. */
	static float loosened(final ServerPlayer hunter, final GreatBeast beast, final BeastPart part) {
		if (!Awakening.works(hunter, Trait.UNRIVETER)) {
			return 1.0F;
		}
		long now = hunter.level().getGameTime();
		Focus before = FOCUS.get(hunter.getUUID());
		boolean same = before != null && before.beast().equals(beast.getUUID()) && before.part().equals(part.id());
		boolean loose = same && now <= before.loose();
		int count = same && now - before.last() <= BETWEEN ? before.count() + 1 : 1;
		long until = same ? before.loose() : 0L;
		if (count >= LOOSENS && !loose) {
			until = now + LOOSE;
			count = 0;
			Vec3 at = part.centre(beast, beast.size());
			hunter.level().sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 18, 0.4, 0.4, 0.4, 0.3);
			hunter.level().playSound(null, at.x, at.y, at.z, SoundEvents.CHAIN_BREAK, SoundSource.PLAYERS, 1.2F, 0.7F);
		}
		FOCUS.put(hunter.getUUID(), new Focus(beast.getUUID(), part.id(), count, now, until));
		return loose ? LOOSE_WEAR : 1.0F;
	}

	/** 逐傷: a blow on a broken part gives back the breath of a light one. */
	static void wounded(final ServerPlayer hunter) {
		long now = hunter.level().getGameTime();
		if (Awakening.works(hunter, Trait.OPEN_WOUND) && now - BREATHED.getOrDefault(hunter.getUUID(), -(long) BREATH) >= BREATH) {
			BREATHED.put(hunter.getUUID(), now);
			ItemStack weapon = hunter.getMainHandItem();
			StaminaService.restore(hunter, HuntingBowItem.material(weapon) == null ? StaminaService.swingCost(weapon) : BowDraw.breath(2));
		}
	}

	/** 震髓: a full heavy blow into a beast in the middle of its own; enough of them break it off, and each time it takes more. */
	static void quaked(final ServerPlayer hunter, final GreatBeast beast) {
		if (!Awakening.works(hunter, Trait.MARROW_QUAKE) || !BeastTrips.blow(beast, beast.move()) || !(beast.level() instanceof ServerLevel level)) {
			return;
		}
		Shaken before = SHAKEN.getOrDefault(beast, new Shaken(0, 0));
		int count = before.count() + 1;
		level.sendParticles(ParticleTypes.SONIC_BOOM, beast.getX(), beast.getY() + beast.getBbHeight() * 0.6, beast.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
		if (count < QUAKES + STEADIER * before.downs()) {
			SHAKEN.put(beast, new Shaken(count, before.downs()));
			return;
		}
		SHAKEN.put(beast, new Shaken(0, before.downs() + 1));
		BeastTrips.trip(beast, level);
	}
}
