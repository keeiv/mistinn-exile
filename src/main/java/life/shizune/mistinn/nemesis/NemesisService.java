package life.shizune.mistinn.nemesis;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.achievement.Achievement;
import life.shizune.mistinn.achievement.AchievementService;
import life.shizune.mistinn.board.Board;
import life.shizune.mistinn.bounty.BountyService;
import life.shizune.mistinn.duel.DuelService;
import life.shizune.mistinn.elite.Affix;
import life.shizune.mistinn.elite.EliteService;
import life.shizune.mistinn.epic.EpicHunts;
import life.shizune.mistinn.expedition.Grounds;
import life.shizune.mistinn.salt.Spoils;
import life.shizune.mistinn.story.WorldMode;
import life.shizune.mistinn.team.DownService;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import org.jspecify.annotations.Nullable;

/**
 * 宿敵: a creature that brings a hunter down is not one of the many any more. It becomes an elite, or a worse one than it
 * was, takes a name of its own and stays in the world until it is dealt with. A hunter has one at a time; each further
 * time it fells them it gains an affix, up to {@link #MOST}. Kept with the world rather than the hunter, so that it can
 * be settled while they are away.
 */
public final class NemesisService {
	/** The most affixes one can come to. */
	public static final int MOST = 3;
	/** What settling one pays, for each time it felled its hunter besides, and how many of those count. */
	public static final int PRIZE = 100;
	public static final int PRIZE_EACH = 60;
	public static final int COUNTED = 5;
	/** Those this near when it falls share in it, like a bounty. */
	public static final double SHARE_RANGE = BountyService.SHARE_RANGE;

	/** A hunter's nemesis: the creature, how many times it has felled them, and where it last did. */
	public record Foe(UUID creature, int felled, GlobalPos grave) {
		public static final Codec<Foe> CODEC = RecordCodecBuilder.create(i -> i.group(
			UUIDUtil.CODEC.fieldOf("creature").forGetter(Foe::creature),
			Codec.INT.fieldOf("felled").forGetter(Foe::felled),
			GlobalPos.CODEC.fieldOf("grave").forGetter(Foe::grave)
		).apply(i, Foe::new));
	}

	/** Every hunter's nemesis, on the overworld. */
	public static final AttachmentType<Map<UUID, Foe>> FOES = AttachmentRegistry.<Map<UUID, Foe>>create(Mistinn.id("nemeses"), builder -> builder
		.persistent(Codec.unboundedMap(UUIDUtil.STRING_CODEC, Foe.CODEC)));
	/** On the creature: the hunter it felled. */
	public static final AttachmentType<UUID> OF = AttachmentRegistry.<UUID>create(Mistinn.id("nemesis_of"), builder -> builder
		.persistent(UUIDUtil.CODEC));

	private NemesisService() {
	}

	public static void register() {
		ServerLivingEntityEvents.AFTER_DEATH.register(NemesisService::died);
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (entity instanceof Mob mob && isNemesis(mob)) {
				haunt(mob);
			}
		});
		ServerEntityEvents.ENTITY_UNLOAD.register((entity, level) -> {
			// taken out of the world unbeaten (peace, a tide's end): there is nothing left to settle
			if (entity.getRemovalReason() == Entity.RemovalReason.DISCARDED && isNemesis(entity)) {
				forget(level.getServer(), entity);
			}
		});
	}

	// ── Whose is whose ──────────────────────────────────────────────

	/** This hunter's nemesis, if they have one. */
	public static @Nullable Foe of(final MinecraftServer server, final UUID hunter) {
		return server.overworld().getAttachedOrElse(FOES, Map.<UUID, Foe>of()).get(hunter);
	}

	/** Whether this creature is some hunter's nemesis now. */
	public static boolean isNemesis(final Entity entity) {
		UUID hunter = entity.getAttached(OF);
		if (hunter == null || !(entity.level() instanceof ServerLevel level)) {
			return false;
		}
		Foe foe = of(level.getServer(), hunter);
		return foe != null && foe.creature().equals(entity.getUUID());
	}

	/** Where this nemesis last felled its hunter; null for any other creature. */
	static @Nullable GlobalPos grave(final Entity entity) {
		return isNemesis(entity) ? of(((ServerLevel) entity.level()).getServer(), entity.getAttachedOrThrow(OF)).grave() : null;
	}

	/** It keeps to its hunter's grave while it has nobody to fight. */
	private static void haunt(final Mob mob) {
		if (mob instanceof PathfinderMob walker) {
			// behind a sound to look into (4), before a stroll (5 and up)
			mob.getGoalSelector().addGoal(5, new GraveGoal(walker));
		}
	}

	private static void set(final MinecraftServer server, final UUID hunter, final @Nullable Foe foe) {
		Map<UUID, Foe> foes = new HashMap<>(server.overworld().getAttachedOrElse(FOES, Map.<UUID, Foe>of()));
		if (foe == null) {
			foes.remove(hunter);
		} else {
			foes.put(hunter, foe);
		}
		server.overworld().setAttached(FOES, Map.copyOf(foes));
	}

	private static void forget(final MinecraftServer server, final Entity creature) {
		set(server, creature.getAttachedOrThrow(OF), null);
	}

	// ── How one comes about ─────────────────────────────────────────

	private static void died(final LivingEntity entity, final DamageSource source) {
		if (!(entity.level() instanceof ServerLevel level)) {
			return;
		}
		if (entity instanceof ServerPlayer hunter) {
			// one who bled out on the ground was killed by whatever put them there, however long ago that was
			LivingEntity killer = source.getEntity() instanceof LivingEntity struck ? struck
				: source.is(DownService.BLED_OUT) ? DownService.broughtDownBy(hunter) : hunter.getKillCredit();
			if (killer instanceof Mob mob) {
				felled(hunter, mob);
			}
		} else if (isNemesis(entity)) {
			settled(level, entity, source);
		}
	}

	/** It is dead: whoever brought it down is paid for what it had come to, and its hunter hears of it wherever they are. */
	private static void settled(final ServerLevel level, final LivingEntity creature, final DamageSource source) {
		MinecraftServer server = level.getServer();
		UUID owner = creature.getAttachedOrThrow(OF);
		int felled = of(server, owner).felled();
		forget(server, creature);
		ServerPlayer hunter = server.getPlayerList().getPlayer(owner);
		ServerPlayer killer = source.getEntity() instanceof ServerPlayer player ? player
			: creature.getLastHurtByPlayer() instanceof ServerPlayer striker ? striker : null;
		if (killer == null) {
			if (hunter != null) {
				hunter.sendSystemMessage(Component.translatable("message.mistinn.nemesis.lost", creature.getDisplayName()));
			}
			return;
		}
		int prize = prize(felled);
		List<ServerPlayer> hunters = Spoils.split(killer, creature, prize, SHARE_RANGE);
		if (hunter != null && hunters.contains(hunter)) {
			AchievementService.grant(hunter, Achievement.NEMESIS);
		}
		List<ServerPlayer> told = new ArrayList<>(hunters);
		if (hunter != null && !told.contains(hunter)) {
			told.add(hunter);
		}
		Component names = ComponentUtils.formatList(hunters, Component.translatable("list.mistinn.comma"), ServerPlayer::getDisplayName);
		Component news = Component.translatable(hunters.size() == 1 ? "message.mistinn.nemesis.settled" : "message.mistinn.nemesis.settled_together",
			names, creature.getDisplayName(), Spoils.share(prize, hunters.size())).withStyle(ChatFormatting.GOLD);
		told.forEach(each -> each.sendSystemMessage(news));
		level.playSound(null, creature.getX(), creature.getY(), creature.getZ(), SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 1.2F, 0.8F);
	}

	/** What settling one pays, on top of an elite's salt: more for each time it felled its hunter, up to {@link #COUNTED}. */
	public static int prize(final int felled) {
		return PRIZE + PRIZE_EACH * Math.min(COUNTED, felled);
	}

	/** This creature has brought the hunter down: it is their nemesis from now on, or a worse one than it was. */
	public static void felled(final ServerPlayer hunter, final Mob mob) {
		ServerLevel level = hunter.level();
		Foe had = of(level.getServer(), hunter.getUUID());
		if (had != null ? !had.creature().equals(mob.getUUID()) : !eligible(level, mob)) {
			return;
		}
		if (!mob.isAlive()) {
			return;
		}
		GlobalPos grave = GlobalPos.of(level.dimension(), hunter.blockPosition());
		grow(mob);
		Recognition.learn(mob);
		mob.setAttached(OF, hunter.getUUID());
		mob.setPersistenceRequired();
		// the sun would settle most of them by the morning
		mob.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, -1, 0, false, false));
		mob.setCustomName(name(mob));
		int times = had == null ? 1 : had.felled() + 1;
		set(level.getServer(), hunter.getUUID(), new Foe(mob.getUUID(), times, grave));
		hunter.setAttached(NemesisMark.FELLED, times);
		if (had == null) {
			haunt(mob);
		}
		hunter.sendSystemMessage(Component.translatable(had == null ? "message.mistinn.nemesis.risen" : "message.mistinn.nemesis.again", name(mob))
			.withStyle(ChatFormatting.RED));
	}

	/**
	 * Whether a creature may become a nemesis: one of the kinds that may be elites, out in the world itself (a practice
	 * ground, the salt board and an expedition's ground are left behind), and nobody's yet: not a bounty's, not the
	 * land's quarry, not one with a name of its own.
	 */
	private static boolean eligible(final ServerLevel level, final Mob mob) {
		if (WorldMode.of(level.getServer()).drill() || DuelService.practice(level) || Board.is(level) || Grounds.is(level) || level.getDifficulty() == Difficulty.PEACEFUL) {
			return false;
		}
		return EliteService.kind(mob.getType()) && !mob.isBaby() && !mob.isPassenger() && !mob.isVehicle() && !mob.hasAttached(OF)
			&& !mob.getAttachedOrElse(BountyService.WANTED, false) && !mob.entityTags().contains(EpicHunts.TAG)
			&& (mob.getCustomName() == null || EliteService.isElite(mob));
	}

	/** One affix more than it had, of those that suit it, and its life full. */
	private static void grow(final Mob mob) {
		List<Affix> affixes = new ArrayList<>(EliteService.affixes(mob));
		if (affixes.size() < MOST) {
			List<Affix> open = new ArrayList<>(EliteService.pick(mob, mob.getRandom(), Affix.values().length));
			open.removeAll(affixes);
			if (!open.isEmpty()) {
				affixes.add(open.get(mob.getRandom().nextInt(open.size())));
				affixes.sort(Comparator.naturalOrder());
			}
		}
		EliteService.make(mob, affixes);
	}

	/** 「【宿敵】迅捷・鐵皮 殭屍」: its titles under a heading of its own. */
	public static Component name(final Mob mob) {
		return Component.translatable("nemesis.mistinn.name", EliteService.name(mob.getType(), EliteService.affixes(mob))).withStyle(ChatFormatting.RED);
	}

	/** What its bar says: its name, and how many times it has felled its hunter. Null for a creature that is nobody's nemesis. */
	public static @Nullable Component tally(final Mob mob) {
		if (!isNemesis(mob)) {
			return null;
		}
		Foe foe = of(((ServerLevel) mob.level()).getServer(), mob.getAttachedOrThrow(OF));
		return Component.translatable("nemesis.mistinn.bar", mob.getDisplayName(), foe.felled()).withStyle(ChatFormatting.RED);
	}

	/** It turned into another kind (a husk soaked, a zombie drowned): it is still the one that felled them. */
	public static void turned(final Mob from, final Mob to) {
		if (!isNemesis(from) || !(from.level() instanceof ServerLevel level)) {
			return;
		}
		UUID hunter = from.getAttachedOrThrow(OF);
		Foe foe = of(level.getServer(), hunter);
		set(level.getServer(), hunter, new Foe(to.getUUID(), foe.felled(), foe.grave()));
		to.setAttached(OF, hunter);
		to.setPersistenceRequired();
		to.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, -1, 0, false, false));
		to.setCustomName(name(to));
	}
}
