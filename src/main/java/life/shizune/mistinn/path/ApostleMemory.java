package life.shizune.mistinn.path;

import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.boss.PlayerModel;
import life.shizune.mistinn.duel.Duel;
import life.shizune.mistinn.net.Synced;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/**
 * 3412 remembers every fight. What they came to believe of a hunter (how that hunter answers each blow, when they roll,
 * what they do with an opening, the distance they keep) is not gone when the fight is: it is kept on the hunter, through
 * death, and brought to the next fight, wherever it is and however hard. So is how many fights there have been and how
 * each ended. Once there has been enough of it, the 3412 who has seen it all can be met in the duel ground: 歷戰. The
 * other great ones fought there (the duel ground's foes are all 歷戰, every one of them remembering) keep their own.
 */
public final class ApostleMemory {
	/** Fights, won or lost, before there is enough to go on. */
	public static final int FIGHTS = 5;
	/** And blows answered in front of them, over all of those. */
	public static final int ANSWERS = 40;
	/** Ticks after one fight is remembered in which its end is not remembered again (the death, then the duel's close). */
	private static final int ONCE = 100;

	/** Everything kept: the counts and what was believed. Not told to the client: it is large and only theirs to use. */
	public static final AttachmentType<CompoundTag> MEMORY = AttachmentRegistry.<CompoundTag>builder()
		.persistent(CompoundTag.CODEC)
		.copyOnDeath()
		.buildAndRegister(Mistinn.id("apostle_memory"));

	/** Whether there is enough: told to the hunter's own client, which offers 歷戰 by it. */
	public static final AttachmentType<Boolean> OPEN = Synced.of(AttachmentRegistry.<Boolean>builder()
		.persistent(Codec.BOOL)
		.syncWith(ByteBufCodecs.BOOL, AttachmentSyncPredicate.targetOnly())
		.copyOnDeath()
		.buildAndRegister(Mistinn.id("veteran_apostle")), ByteBufCodecs.BOOL, Synced.Reach.SELF);

	/**
	 * Each great one's record with this hunter, for the list in the duel ground: for every fight there, in order, how
	 * many there have been, how many the hunter won, and how many of their answers it remembers. Told to their own client.
	 */
	public static final AttachmentType<List<Integer>> RECORD = Synced.of(AttachmentRegistry.<List<Integer>>builder()
		.persistent(Codec.INT.listOf())
		.syncWith(ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()), AttachmentSyncPredicate.targetOnly())
		.copyOnDeath()
		.buildAndRegister(Mistinn.id("duel_record")), ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()), Synced.Reach.SELF);

	private ApostleMemory() {
	}

	/** Loads the class with the mod, and remembers the fights that end in a death. */
	public static void register() {
		java.util.Objects.requireNonNull(OPEN);
		java.util.Objects.requireNonNull(RECORD);
		// a hunter whose fights were kept before the record was told still sees them counted
		net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> told(handler.player));
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			if (entity instanceof RustApostle apostle && apostle.quarry() instanceof ServerPlayer hunter) {
				remember(apostle, hunter, true);
			} else if (entity instanceof ServerPlayer hunter && source.getEntity() instanceof RustApostle apostle && apostle.hunts(hunter)) {
				remember(apostle, hunter, false);
			}
		});
	}

	/** What was believed of this hunter at the end of the last fight, given to a study that has just begun on them. */
	public static void recall(final ServerPlayer hunter, final PlayerModel model) {
		model.load(hunter.getAttachedOrElse(MEMORY, new CompoundTag()).getCompoundOrEmpty("model"));
	}

	/**
	 * A fight with this hunter is over, {@code won} by the hunter or not: what was believed of them now is kept, the fight
	 * counted, and 歷戰 opened if there is now enough. A second end within a few seconds of the first is the same fight's.
	 */
	public static void remember(final RustApostle apostle, final ServerPlayer hunter, final boolean won) {
		remember(hunter, apostle.mind.model(hunter), won);
	}

	/** The same, with what was believed of them; null if they were never studied, and what was kept before stays. */
	public static void remember(final ServerPlayer hunter, final @Nullable PlayerModel model, final boolean won) {
		CompoundTag kept = hunter.getAttachedOrElse(MEMORY, new CompoundTag()).copy();
		long now = hunter.level().getGameTime();
		long last = kept.getLongOr("at", Long.MIN_VALUE / 2);
		if (now >= last && now - last < ONCE) {
			return;
		}
		kept.putLong("at", now);
		kept.putInt("fights", kept.getIntOr("fights", 0) + 1);
		kept.putInt(won ? "won" : "lost", kept.getIntOr(won ? "won" : "lost", 0) + 1);
		if (model != null) {
			kept.put("model", model.save());
		}
		hunter.setAttached(MEMORY, kept);
		told(hunter);
		if (kept.getIntOr("fights", 0) >= FIGHTS && kept.getCompoundOrEmpty("model").getIntOr("answered", 0) >= ANSWERS) {
			hunter.setAttached(OPEN, true);
		}
	}

	/**
	 * The great ones met in the duel ground remember too, each its own: what {@code foe} believed of this hunter at the end
	 * of their last fight there, given to a brain that has just seen them.
	 */
	public static void recallFoe(final ServerPlayer hunter, final String foe, final PlayerModel model) {
		model.load(hunter.getAttachedOrElse(MEMORY, new CompoundTag()).getCompoundOrEmpty("foes").getCompoundOrEmpty(foe).getCompoundOrEmpty("model"));
	}

	/** A fight in the duel ground with {@code foe} is over: what it believed of the hunter is kept for the next one, and the fight counted. */
	public static void keepFoe(final ServerPlayer hunter, final String foe, final PlayerModel model, final boolean won) {
		CompoundTag kept = hunter.getAttachedOrElse(MEMORY, new CompoundTag()).copy();
		CompoundTag foes = kept.getCompoundOrEmpty("foes").copy();
		CompoundTag one = foes.getCompoundOrEmpty(foe).copy();
		one.putInt("fights", one.getIntOr("fights", 0) + 1);
		one.putInt(won ? "won" : "lost", one.getIntOr(won ? "won" : "lost", 0) + 1);
		one.put("model", model.save());
		foes.put(foe, one);
		kept.put("foes", foes);
		hunter.setAttached(MEMORY, kept);
		told(hunter);
	}

	/** Tells the hunter's client the record it shows, from everything kept. */
	public static void told(final ServerPlayer hunter) {
		CompoundTag kept = hunter.getAttachedOrElse(MEMORY, new CompoundTag());
		List<Integer> record = new ArrayList<>();
		for (Duel duel : Duel.values()) {
			// 3412's own count is of every fight anywhere; the others' of their fights in the duel ground
			CompoundTag one = duel == Duel.RUST_APOSTLE ? kept : kept.getCompoundOrEmpty("foes").getCompoundOrEmpty(duel.id);
			record.add(one.getIntOr("fights", 0));
			record.add(one.getIntOr("won", 0));
			record.add(one.getCompoundOrEmpty("model").getIntOr("answered", 0));
		}
		hunter.setAttached(RECORD, List.copyOf(record));
	}

	/** Fights, fights won, and answers remembered, of this hunter with the great one of {@code duel}, as their client was told. */
	public static int[] record(final Player player, final Duel duel) {
		List<Integer> record = player.getAttachedOrElse(RECORD, List.of());
		int at = duel.ordinal() * 3;
		return record.size() < at + 3 ? new int[3] : new int[] {record.get(at), record.get(at + 1), record.get(at + 2)};
	}

	/** How many fights in the duel ground this hunter has had with {@code foe}. */
	public static int fights(final ServerPlayer hunter, final String foe) {
		return hunter.getAttachedOrElse(MEMORY, new CompoundTag()).getCompoundOrEmpty("foes").getCompoundOrEmpty(foe).getIntOr("fights", 0);
	}

	/** How many of their tells this 3412 has seen the hunter answer, counting every fight remembered; -1 if not studying them. */
	public static int known(final RustApostle apostle, final ServerPlayer hunter) {
		PlayerModel model = apostle.mind.model(hunter);
		return model == null ? -1 : model.answered();
	}

	/** How many fights with 3412 this hunter has had. */
	public static int fights(final ServerPlayer hunter) {
		return hunter.getAttachedOrElse(MEMORY, new CompoundTag()).getIntOr("fights", 0);
	}

	/** Whether there is enough of this hunter remembered to meet the 3412 who has seen it all. */
	public static boolean open(final Player player) {
		return player.getAttachedOrElse(OPEN, false);
	}
}
