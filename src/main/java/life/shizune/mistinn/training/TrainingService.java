package life.shizune.mistinn.training;

import io.netty.buffer.ByteBuf;
import java.util.EnumSet;
import java.util.Set;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.body.WoundService;
import life.shizune.mistinn.grid.GridInventory;
import life.shizune.mistinn.grid.GridService;
import life.shizune.mistinn.medical.TreatmentService;
import life.shizune.mistinn.net.Synced;
import life.shizune.mistinn.registry.MistinnAttachments;
import life.shizune.mistinn.registry.MistinnEntities;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.salt.SaltService;
import life.shizune.mistinn.skill.SkillService;
import life.shizune.mistinn.station.StaffRole;
import life.shizune.mistinn.station.StationHand;
import life.shizune.mistinn.story.StoryService;
import life.shizune.mistinn.story.WorldMode;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import static life.shizune.mistinn.training.TrainingTargets.tagged;
import static life.shizune.mistinn.training.TrainingPod.board;
import static life.shizune.mistinn.training.TrainingPod.inSeat;
import static life.shizune.mistinn.training.TrainingPod.move;

/** The integrated-server owner's course, from the first radio call to the launch seat. */
public final class TrainingService {
	public static final AttachmentType<TrainingLesson> LESSON = Synced.of(AttachmentRegistry.<TrainingLesson>create(Mistinn.id("training_lesson"), builder -> builder
		.persistent(TrainingLesson.CODEC)
		.syncWith(TrainingLesson.STREAM_CODEC, AttachmentSyncPredicate.targetOnly())
		.copyOnDeath()), TrainingLesson.STREAM_CODEC, Synced.Reach.SELF);

	private static final BlockPos ENTRY = TrainingGround.ENTRY;
	static final BlockPos SEAT = TrainingLesson.DEPLOY.target;
	static final String STRIKE_TARGET = "mistinn.training_target";
	static final String KEEPER_TARGET = "mistinn.training_keeper";
	static final String POD_SEAT = "mistinn.training_seat";
	private static final String STAFF = "mistinn.training_staff";
	static final String DUMMY = "mistinn.training_dummy";
	static final String SPARRING = "mistinn.training_sparring";
	static final String CAGED = "mistinn.training_caged";
	static final int PRACTICE_SKILL_SALT = 300;
	/** Whether each sparring husk was winding up last tick. */
	static final java.util.Map<Integer, Boolean> WINDING = new java.util.HashMap<>();
	/** Hunters the cook has given their soup. */
	private static final java.util.Set<java.util.UUID> FED = new java.util.HashSet<>();
	/** Where the forge's dummies stand, from the heavy blow lesson's spot: in an arc a full slash reaches. */
	static final double[][] DUMMIES = {{-1.2, 0.0}, {0.0, -0.5}, {1.2, 0.0}};
	/** The listeners' cages in the pen. */
	static final BlockPos[] CAGES = {new BlockPos(1, 77, -73), new BlockPos(9, 77, -73), new BlockPos(17, 77, -73)};
	static final int PRACTICE_SALT = 20;
	private static final int COURSE_REACH = 8;

	private TrainingService() {
	}

	public static void init() {
		TrainingGround.init();
		StationCeremony.init();
		StationArrival.init();
		PayloadTypeRegistry.serverboundPlay().register(DeployPayload.TYPE, DeployPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(DeployPayload.TYPE, (payload, context) ->
			finish(context.player(), payload.story() ? WorldMode.STORY : WorldMode.FREE));
		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			ServerLevel range = server.getLevel(TrainingGround.KEY);
			if (range != null && WorldMode.of(server) == WorldMode.TRAINING) {
				TrainingGround.ensureBuilt(range);
			}
		});
		ServerTickEvents.END_SERVER_TICK.register(TrainingService::tick);
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (entity instanceof StationHand hand && level.dimension().equals(TrainingGround.KEY)) {
				dedupe(hand, level);
			}
		});
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
			life.shizune.mistinn.station.StationBarks.forgetAll();
			life.shizune.mistinn.station.StationBroadcast.forgetAll();
			StationCeremony.forgetAll();
			WINDING.clear();
			FED.clear();
		});
		ServerLivingEntityEvents.AFTER_DEATH.register(TrainingService::fallen);
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			if (level.dimension().equals(TrainingGround.KEY) && player instanceof ServerPlayer hunter
				&& (hit.getBlockPos().equals(TrainingLesson.SNEAK.target) || hit.getBlockPos().equals(TrainingLesson.SNEAK.target.above()))) {
				if (at(hunter, TrainingLesson.SNEAK)) {
					hunter.level().playSound(null, hit.getBlockPos(), SoundEvents.LANTERN_BREAK, SoundSource.BLOCKS, 0.6F, 1.2F);
					announce(hunter, TrainingLesson.BELT);
				}
				return InteractionResult.SUCCESS;
			}
			if (!level.dimension().equals(TrainingGround.KEY) || !hit.getBlockPos().equals(TrainingLesson.BOARD_BUTTON)) {
				return InteractionResult.PASS;
			}
			if (player instanceof ServerPlayer hunter && at(hunter, TrainingLesson.BOARD)) {
				if (StationCeremony.seenOff(hunter)) {
					board(hunter);
				} else {
					hunter.sendSystemMessage(Component.translatable("training.mistinn.board.wait"), true);
				}
			}
			return InteractionResult.SUCCESS;
		});
	}

	/** The seat is the server's second check behind a client choosing its destination. */
	public record DeployPayload(boolean story) implements CustomPacketPayload {
		public static final Type<DeployPayload> TYPE = new Type<>(Mistinn.id("training_deploy"));
		public static final StreamCodec<ByteBuf, DeployPayload> CODEC = ByteBufCodecs.BOOL.map(DeployPayload::new, DeployPayload::story);

		@Override
		public Type<DeployPayload> type() {
			return TYPE;
		}
	}

	private static boolean owner(final ServerPlayer player) {
		MinecraftServer server = player.level().getServer();
		return server.isSingleplayerOwner(player.nameAndId()) && WorldMode.of(server) == WorldMode.TRAINING;
	}

	static boolean at(final ServerPlayer player, final TrainingLesson lesson) {
		return on(player, lesson) && near(player, lesson.target, COURSE_REACH);
	}

	/** Whether the hunter is on this lesson, wherever on the course they stand. */
	static boolean on(final ServerPlayer player, final TrainingLesson lesson) {
		return player.getAttached(LESSON) == lesson && player.isAlive() && owner(player)
			&& player.level().dimension().equals(TrainingGround.KEY);
	}

	static boolean near(final ServerPlayer player, final BlockPos pos, final double radius) {
		return player.distanceToSqr(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5) <= radius * radius;
	}

	static void announce(final ServerPlayer player, final TrainingLesson next) {
		player.setAttached(LESSON, next);
		retire(player.level(), next);
		if (next == TrainingLesson.CRAFT) {
			player.awardRecipesByKey(java.util.List.of(ResourceKey.create(Registries.RECIPE, Mistinn.id("ore_bell"))));
		}
	}

	private static void tick(final MinecraftServer server) {
		if (WorldMode.of(server) != WorldMode.TRAINING) {
			return;
		}
		ServerLevel range = server.getLevel(TrainingGround.KEY);
		if (range == null) {
			return;
		}
		if (server.getTickCount() % 20 == 0) {
			staff(range);
		}
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			if (player.isAlive() && server.isSingleplayerOwner(player.nameAndId())) {
				train(player, range);
				TrainingLesson now = player.getAttached(LESSON);
				if (player.level() == range && now != null) {
					StationCeremony.tick(player, range);
					// the drop has its own calls; the day's chatter stops for it
					boolean drop = now == TrainingLesson.BOARD || now == TrainingLesson.DEPLOY;
					if (!drop) {
						life.shizune.mistinn.station.StationBroadcast.tick(player);
						if (server.getTickCount() % 5 == 0) {
							life.shizune.mistinn.station.StationBarks.tick(range, player);
						}
					}
				}
			}
		}
	}

	/** Puts back any member of the staff missing from a loaded post. */
	private static void staff(final ServerLevel level) {
		// who is about, looked up once for every post: the whole station is a wide box to search
		Set<StaffRole> present = null;
		for (TrainingGround.Post post : TrainingGround.POSTS) {
			// anywhere in the station counts: some walk rounds, all gather for the drop; those who left stay gone
			if (StationCeremony.departed(post.role()) || !level.isPositionEntityTicking(post.pos())) {
				continue;
			}
			if (present == null) {
				present = EnumSet.noneOf(StaffRole.class);
				for (StationHand hand : level.getEntitiesOfClass(StationHand.class, new AABB(BlockPos.ZERO).inflate(256.0))) {
					present.add(hand.role());
				}
			}
			if (present.contains(post.role())) {
				continue;
			}
			StationHand hand = MistinnEntities.STATION_HAND.create(level, EntitySpawnReason.STRUCTURE);
			if (hand != null) {
				hand.setRole(post.role());
				hand.addTag(STAFF);
				hand.setCustomName(Component.translatable(post.role().key()));
				hand.snapTo(post.pos().getX() + 0.5, post.pos().getY(), post.pos().getZ() + 0.5, post.yaw(), 0.0F);
				hand.setYHeadRot(post.yaw());
				hand.setYBodyRot(post.yaw());
				if (post.role() == StaffRole.DOCK_WORKER_4) {
					hand.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.FISHING_ROD));
				}
				level.addFreshEntity(hand);
			}
		}
	}

	/**
	 * A save built on the old quays, rebuilt as the station: the course starts over from the
	 * barracks, without the old bell, death mark or creatures; the staff come back to their posts.
	 */
	private static void startOver(final ServerPlayer player, final ServerLevel range) {
		TrainingGround.clearUpgraded(range);
		player.setAttached(LESSON, TrainingLesson.ARRIVAL);
		player.removeAttached(MistinnAttachments.BELL);
		player.removeAttached(MistinnAttachments.ONE_TIME_BELL);
		player.removeAttached(life.shizune.mistinn.skytow.Skytow.BUGS);
		player.removeAttached(MistinnAttachments.DEATH_MARK);
		player.removeAttached(life.shizune.mistinn.residue.OldStones.STONES);
		for (Mob mob : range.getEntitiesOfClass(Mob.class, new AABB(BlockPos.ZERO).inflate(256.0),
			mob -> mob instanceof StationHand || mob.entityTags().stream().anyMatch(tag -> tag.startsWith("mistinn.training")))) {
			mob.discard();
		}
		move(player, range, ENTRY);
	}

	/** The staff member speaks to the hunter: the cook hands over the soup the greeting offers, once: fish, and kelp. */
	public static void greeted(final ServerPlayer player, final StaffRole role) {
		if (role == StaffRole.COOK && player.level().dimension().equals(TrainingGround.KEY) && FED.add(player.getUUID())) {
			player.getInventory().add(new ItemStack(MistinnItems.FOODS.get(life.shizune.mistinn.food.StationFood.OFFAL_SOUP)));
		}
	}

	/** One of each member: a second copy loading from a part of the station left behind is let go. */
	private static void dedupe(final StationHand hand, final ServerLevel level) {
		if (StationCeremony.departed(hand.role())) {
			hand.discard();
			return;
		}
		for (StationHand other : level.getEntitiesOfClass(StationHand.class, new AABB(BlockPos.ZERO).inflate(256.0),
			h -> h != hand && h.role() == hand.role() && !h.isRemoved())) {
			if (other.entityTags().contains(StationHand.GATHERED)) {
				hand.discard();
				return;
			}
			other.discard();
		}
	}

	/** What a member of the staff opens with: the topic of the lesson they lead, if it is the hunter's now. */
	public static @Nullable String opening(final ServerPlayer player, final StaffRole role) {
		TrainingLesson lesson = player.getAttached(LESSON);
		return lesson != null && lesson.staff == role && owner(player) ? lesson.talk : null;
	}

	/** The hunter heard a topic out; the lesson it completes moves on. */
	public static void heard(final ServerPlayer player, final StaffRole role, final String topic) {
		TrainingLesson lesson = player.getAttached(LESSON);
		if (lesson != null && lesson.staff == role && topic.equals(lesson.talk) && at(player, lesson)) {
			announce(player, TrainingLesson.values()[lesson.ordinal() + 1]);
		}
	}

	private static void train(final ServerPlayer player, final ServerLevel range) {
		if (StationCeremony.dropping(player)) {
			// the drop has the hunter now: falling into the sea is not falling off a deck
			return;
		}
		if (TrainingGround.upgraded(range)) {
			startOver(player, range);
		}
		StationRefit.resume(player, range);
		if (range.getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL) {
			// nothing to practise on stays in a peaceful world
			range.getServer().setDifficulty(net.minecraft.world.Difficulty.EASY, true);
		}
		TrainingLesson lesson = player.getAttached(LESSON);
		if (player.gameMode() != GameType.SURVIVAL) {
			// training saves made before the interaction change still have Adventure on the hunter
			player.setGameMode(GameType.SURVIVAL);
		}
		if (player.level() != range || player.getY() < 61.0) {
			GlobalPos bell = player.getAttached(MistinnAttachments.BELL);
			BlockPos checkpoint = bell == null ? ENTRY : bell.pos().south(2);
			if (!move(player, range, lesson == TrainingLesson.DEPLOY ? SEAT : checkpoint)) {
				return;
			}
		} else if (player.isInWater() && lesson != TrainingLesson.DEPLOY) {
			// fallen off a deck: fished out onto the nearest one
			move(player, range, TrainingGround.landing(player.position()));
		}
		if (lesson == null) {
			// the first objective is sent once the client has entered the range, where its new player receives it
			lesson = TrainingLesson.ARRIVAL;
			announce(player, lesson);
		}
		if (lesson == TrainingLesson.DEPLOY) {
			if (!inSeat(player) || !near(player, SEAT, 3.0)) {
				// left hanging where a drop was broken off, too
				player.stopRiding();
				if (near(player, SEAT, 3.0) || move(player, range, SEAT)) {
					board(player);
				}
			}
			return;
		}
		// the stone lies wherever they fell, which may be far from the end of the course
		if (lesson == TrainingLesson.RECOVER || near(player, lesson.target, COURSE_REACH)) {
			TrainingLessons.run(player, range, lesson);
		}
	}

	/** Practice creatures go once their lesson is behind the hunter. */
	private static void retire(final ServerLevel level, final TrainingLesson next) {
		if (!level.dimension().equals(TrainingGround.KEY)) {
			return;
		}
		if (next.ordinal() > TrainingLesson.HEAVY.ordinal()) {
			tagged(level, TrainingLesson.HEAVY.target, DUMMY).forEach(Mob::discard);
		}
		if (next.ordinal() > TrainingLesson.SILK.ordinal()) {
			tagged(level, TrainingLesson.SILK.target, DUMMY).forEach(Mob::discard);
		}
		if (next.ordinal() > TrainingLesson.WINDUP.ordinal()) {
			tagged(level, TrainingLesson.WINDUP.target, SPARRING).forEach(Mob::discard);
		}
		if (next.ordinal() > TrainingLesson.SNEAK.ordinal()) {
			tagged(level, TrainingLesson.SNEAK.target, CAGED).forEach(Mob::discard);
		}
	}

	/** Only the server which carried out a cast can credit the corresponding drill. */
	public static void pulled(final ServerPlayer hunter, final Vec3 anchor) {
		if (!at(hunter, TrainingLesson.TOW)) {
			return;
		}
		// the white arrows run south, with room for a diagonal pull
		double forward = anchor.z - hunter.getZ();
		if (forward > 1.0 && forward >= Math.abs(anchor.x - hunter.getX())) {
			announce(hunter, TrainingLesson.SILK);
		} else {
			hunter.sendSystemMessage(Component.translatable("training.mistinn.tow.retry"), true);
		}
	}

	public static void silkArt(final ServerPlayer hunter, final boolean struck) {
		if (!at(hunter, TrainingLesson.SILK)) {
			return;
		}
		if (struck && TrainingTargets.struck(hunter.level(), TrainingLesson.SILK.target) > 0) {
			announce(hunter, TrainingLesson.CRAFT);
		} else {
			hunter.sendSystemMessage(Component.translatable("training.mistinn.silk.retry"), true);
		}
	}

	public static void snared(final ServerPlayer hunter, final Vec3 end) {
		if (!at(hunter, TrainingLesson.SNARE)) {
			return;
		}
		// start from either lamp and span the middle three blocks, with room to aim off centre
		Vec3 middle = Vec3.atBottomCenterOf(TrainingLesson.SNARE.target);
		double startX = hunter.getX() - middle.x;
		double endX = end.x - middle.x;
		if (Math.min(startX, endX) <= -1.5 && Math.max(startX, endX) >= 1.5
			&& Math.abs(hunter.getZ() - middle.z) <= 2.5 && Math.abs(end.z - middle.z) <= 2.5) {
			announce(hunter, StationRefit.afterSnare(hunter.level()));
		} else {
			hunter.sendSystemMessage(Component.translatable("training.mistinn.snare.retry"), true);
		}
	}

	/** A blow passed through the hunter's roll: the windup lesson is learned. */
	public static void dodged(final ServerPlayer hunter) {
		if (at(hunter, TrainingLesson.WINDUP)) {
			announce(hunter, TrainingLesson.SNEAK);
		}
	}

	private static void fallen(final LivingEntity entity, final net.minecraft.world.damagesource.DamageSource cause) {
		if (!entity.level().dimension().equals(TrainingGround.KEY)) {
			return;
		}
		if (entity instanceof ServerPlayer hunter && hunter.getAttached(LESSON) == TrainingLesson.FALL && owner(hunter)) {
			announce(hunter, TrainingLesson.RECOVER);
		} else if (cause.getEntity() instanceof ServerPlayer hunter) {
			if (entity.entityTags().contains(STRIKE_TARGET) && at(hunter, TrainingLesson.STRIKE)) {
				announce(hunter, TrainingLesson.SALT);
			} else if (entity.entityTags().contains(KEEPER_TARGET) && at(hunter, TrainingLesson.KEEPER)) {
				announce(hunter, TrainingLesson.REPORT);
			}
		}
	}

	/** The report console accepts the exercise trophy; the repair console still uses its own logic. */
	public static boolean deliver(final ServerPlayer player, final BlockPos radio) {
		if (at(player, TrainingLesson.REPORT) && radio.equals(TrainingLesson.REPORT.target)) {
			announce(player, TrainingLesson.BOARD);
			return true;
		}
		return false;
	}

	/** The hunter chose where to go from the seat: the drop begins, three bells before they go. */
	private static void finish(final ServerPlayer player, final WorldMode next) {
		if (at(player, TrainingLesson.DEPLOY) && inSeat(player)) {
			StationCeremony.drop(player, next);
		}
	}

	/**
	 * Under the sea, the drop sends the hunter on to the world they chose: they come out of the dark
	 * falling over it ({@link StationArrival}), or, with no room for a fall, are set down on its pad.
	 */
	static void complete(final ServerPlayer player, final WorldMode next) {
		// by now the seat is down in the sea, far from the pod: only the lesson and the station are asked after
		if (player.getAttached(LESSON) != TrainingLesson.DEPLOY || !player.level().dimension().equals(TrainingGround.KEY)) {
			Mistinn.LOGGER.warn("The drop could not send {} on: not seated for it", player.getName().getString());
			return;
		}
		MinecraftServer server = player.level().getServer();
		ServerLevel overworld = server.overworld();
		Entity seat = player.getVehicle();
		player.stopRiding();
		boolean falling = StationArrival.begin(player, overworld, next == WorldMode.STORY);
		if (!falling && !move(player, overworld, overworld.getRespawnData().pos())) {
			return;
		}
		if (seat != null && seat.entityTags().contains(POD_SEAT)) {
			seat.discard();
		}
		player.removeAttached(LESSON);
		player.getInventory().clearContent();
		player.containerMenu.setCarried(ItemStack.EMPTY);
		player.getInventory().setItem(0, new ItemStack(MistinnItems.HUNTER_GUIDE));
		GridService.set(player, GridInventory.EMPTY);
		if (life.shizune.mistinn.hardship.Hardship.rustAnchor(player)) {
			// the larger safe box of that hardship is theirs from the first day
			life.shizune.mistinn.hardship.RustAnchorDeath.joined(player);
		}
		player.removeAttached(MistinnAttachments.BELL);
		player.removeAttached(MistinnAttachments.ONE_TIME_BELL);
		player.removeAttached(life.shizune.mistinn.skytow.Skytow.BUGS);
		player.removeAttached(MistinnAttachments.DEATH_MARK);
		player.removeAttached(life.shizune.mistinn.residue.OldStones.STONES);
		player.removeAttached(MistinnAttachments.PAINKILLER);
		SaltService.set(player, 0);
		// the lent slide, practice stat points and achievements earned in training do not go down with the hunter
		SkillService.set(player, life.shizune.mistinn.skill.Skills.EMPTY);
		life.shizune.mistinn.achievement.AchievementService.clear(player);
		TreatmentService.reset(player);
		WoundService.clearAll(player);
		BodyService.restoreAll(player);
		player.removeEffect(MobEffects.DARKNESS);
		player.setHealth(player.getMaxHealth());
		player.getFoodData().setFoodLevel(20);
		player.getFoodData().setSaturation(5.0F);
		player.setGameMode(server.getWorldData().getGameType());
		overworld.setAttached(WorldMode.ATTACHMENT, next);
		// a hunter who has been here before, in another world, is dropped again
		life.shizune.mistinn.ledger.LedgerService.again(player);
		if (!falling && next == WorldMode.STORY) {
			// the story waits for the landing when there is a fall
			StoryService.beginAfterTraining(server);
		}
	}
}
