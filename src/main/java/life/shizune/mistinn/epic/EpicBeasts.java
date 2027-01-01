package life.shizune.mistinn.epic;

import life.shizune.mistinn.domain.Domain;
import life.shizune.mistinn.domain.DomainService;
import life.shizune.mistinn.registry.MistinnEntities;
import life.shizune.mistinn.udasru.UdasruPlaces;
import life.shizune.mistinn.udasru.UdasruSites;
import life.shizune.mistinn.world.Land;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jspecify.annotations.Nullable;
import static life.shizune.mistinn.epic.EpicService.AskNamePayload;
import static life.shizune.mistinn.epic.EpicService.BEAST_HEALTH;
import static life.shizune.mistinn.epic.EpicService.BEAST_SCALE;
import static life.shizune.mistinn.epic.EpicService.HELM_TAG;
import static life.shizune.mistinn.epic.EpicService.active;
import static life.shizune.mistinn.epic.EpicService.advance;
import static life.shizune.mistinn.epic.EpicService.cardAll;
import static life.shizune.mistinn.epic.EpicService.playAll;
import static life.shizune.mistinn.epic.EpicService.set;
import static life.shizune.mistinn.epic.EpicService.state;

/** The epic's great beasts, the rift that opens when the last falls, and the Helm raised on the crown's deck. */
public final class EpicBeasts {
	private EpicBeasts() {
	}

	/** The beast a great bell's ground is kept by, and the type it is. */
	private static net.minecraft.world.entity.EntityType<?> beast(final UdasruPlaces.GreatBell bell) {
		return switch (bell) {
			case SALT -> MistinnEntities.SUNKEN_BELL;
			case WOODS -> MistinnEntities.SNUFFER;
			case RUST -> MistinnEntities.RUST_WHEEL;
			case CRYSTAL -> MistinnEntities.CRYSTAL_ELDER;
		};
	}

	/**
	 * How much larger a beast stands in the epic: as large as its ground holds. The Sunken Bell keeps its size, for it
	 * stands under the great bell's lip as it always has (and fights by it); the others grow.
	 */
	public static double beastScale(final UdasruPlaces.GreatBell bell) {
		return bell == UdasruPlaces.GreatBell.SALT ? 1.0 : BEAST_SCALE;
	}

	/** Makes the beasts near a great bell's ground the epic's size, once each. */
	static void grow(final ServerLevel level, final UdasruPlaces.GreatBell bell) {
		if (!level.isLoaded(new BlockPos(bell.x, 64, bell.z))) {
			return;
		}
		net.minecraft.world.phys.AABB around = new net.minecraft.world.phys.AABB(bell.x - 80, level.getMinY(), bell.z - 80, bell.x + 80, level.getMaxY(), bell.z + 80);
		for (LivingEntity living : level.getEntitiesOfClass(LivingEntity.class, around, e -> e.getType() == beast(bell) && !e.entityTags().contains("mistinn.epic_grown"))) {
			living.addTag("mistinn.epic_grown");
			net.minecraft.world.entity.ai.attributes.AttributeInstance scale = living.getAttribute(Attributes.SCALE);
			if (scale != null) {
				scale.setBaseValue(beastScale(bell));
			}
			net.minecraft.world.entity.ai.attributes.AttributeInstance health = living.getAttribute(Attributes.MAX_HEALTH);
			if (health != null) {
				health.setBaseValue(health.getBaseValue() * BEAST_HEALTH);
				living.setHealth(living.getMaxHealth());
			}
		}
	}

	static void died(final LivingEntity entity, final DamageSource source) {
		brought(entity);
	}

	/** One is out of the way, brought down or taken alive. */
	public static void brought(final LivingEntity entity) {
		if (!(entity.level() instanceof ServerLevel level) || !active(level.getServer()) || level != level.getServer().overworld()) {
			return;
		}
		MinecraftServer server = level.getServer();
		if (entity.entityTags().contains(HELM_TAG)) {
			set(server, state(server).with(EpicState.HELM_RISEN, false));
			playAll(server, EpicScript.HELM_DOWN);
			advance(server, EpicStep.NAME);
			cardAll(server, EpicScript.NAME_CARD);
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				ServerPlayNetworking.send(player, new AskNamePayload(true));
			}
			return;
		}
		for (UdasruPlaces.GreatBell bell : UdasruPlaces.GreatBell.values()) {
			if (entity.getType() == beast(bell) && Math.hypot(entity.getX() - bell.x, entity.getZ() - bell.z) < 300 && (state(server).beasts() & bell.bit()) == 0) {
				set(server, state(server).withBeast(bell.bit()));
				playAll(server, EpicScript.beastDown(bell));
				return;
			}
		}
	}

	/** Where the rift beside the capital tears; its height is the ground's. */
	public static final BlockPos RIFT = new BlockPos(UdasruPlaces.CAPITAL.getX() + 190, 0, UdasruPlaces.CAPITAL.getZ() + 40);

	/** The rift tears beside the capital, and the epic turns back to hold it. */
	static void openRift(final MinecraftServer server) {
		ServerLevel level = server.overworld();
		if (Land.ahead(() -> Land.chunk(level, RIFT.getX() >> 4, RIFT.getZ() >> 4)) == null) {
			// asked for now, and there the next time round
			return;
		}
		life.shizune.mistinn.rift.RiftService.tearAt(level, RIFT);
		set(server, state(server).with(EpicState.RIFT_OPEN, true));
		playAll(server, EpicScript.RIFT);
		EpicState state = state(server);
		set(server, state.at(EpicStep.DEFEND));
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			player.sendSystemMessage(Component.translatable("epic.mistinn.new_step", Component.translatable(EpicStep.DEFEND.key())).withStyle(ChatFormatting.RED), true);
		}
	}

	static boolean riftOpen(final MinecraftServer server) {
		for (Domain domain : DomainService.of(server, Domain.Kind.RIFT)) {
			if (domain.open() && domain.distance(UdasruPlaces.CAPITAL.getX(), UdasruPlaces.CAPITAL.getZ()) < 400) {
				return true;
			}
		}
		return false;
	}

	/** Where the crown's deck is, if its chunk is loaded. */
	public static @Nullable BlockPos crownDeck(final ServerLevel level) {
		BlockPos crown = UdasruPlaces.ANCHOR_CROWN;
		if (!level.isLoaded(crown) || !UdasruSites.built(level.getServer()).contains("crown")) {
			return null;
		}
		// by most of its corners, so that a pillar put up on one, or a hole in another, does not move the deck
		int[] tops = new int[4];
		for (int i = 0; i < tops.length; i++) {
			tops[i] = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, crown.getX() + (i % 2 == 0 ? 3 : -3), crown.getZ() + (i < 2 ? 3 : -3));
		}
		java.util.Arrays.sort(tops);
		return new BlockPos(crown.getX(), tops[1], crown.getZ());
	}

	/** The Helm stands up on the crown's deck: hunter No. 0001, the anchor's voice, and the last to be fought. */
	static void raiseHelm(final MinecraftServer server, final BlockPos deck) {
		ServerLevel level = server.overworld();
		life.shizune.mistinn.path.RustApostle helm = MistinnEntities.RUST_APOSTLE.create(level, EntitySpawnReason.EVENT);
		if (helm == null) {
			return;
		}
		helm.addTag(HELM_TAG);
		helm.becomeHelm();
		// in the middle of the deck, facing where the chain comes up: under the anchor's ring there is no room for its head
		helm.snapTo(deck.getX() + 0.5, deck.getY(), deck.getZ() + 0.5, 180.0F, 0.0F);
		level.addFreshEntity(helm);
		set(server, state(server).with(EpicState.HELM_RISEN, true));
		advance(server, EpicStep.HELM);
		playAll(server, EpicScript.HELM_RISES);
		cardAll(server, EpicScript.HELM_CARD);
	}
}
