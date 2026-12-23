package life.shizune.mistinn.dev;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;
import life.shizune.mistinn.domain.Domain;
import life.shizune.mistinn.domain.DomainService;
import life.shizune.mistinn.elite.EliteService;
import life.shizune.mistinn.enemy.StaggerService;
import life.shizune.mistinn.enemy.WindupService;
import life.shizune.mistinn.faction.Faction;
import life.shizune.mistinn.hunt.GreatBeast;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The inspector: what is under the crosshair, read out on the screen a few times a second. A creature's life, quarry, what it is
 * about and what the mod has laid on it; a block's state and whose land it is in. And every blow a developer deals, as a number.
 */
public final class DevInspector {
	/** On a practice dummy. */
	static final String DUMMY = "mistinn.dev_dummy";
	private static final int EVERY = 4;
	private static final double REACH = 48.0;
	/** A dummy left alone this long is whole again, and the count of blows on it begins anew. */
	private static final int RESTS = 60;

	/** The blows dealt one after another: how many, how much, and since when. */
	private record Tally(int blows, float sum, long from, long last) {
	}

	private static final List<BiConsumer<Entity, List<Component>>> READERS = new ArrayList<>();
	private static final Map<UUID, Tally> TALLIES = new HashMap<>();
	private static final Map<UUID, List<Component>> SAID = new HashMap<>();

	private DevInspector() {
	}

	/** Adds something to read off a creature: a system with a state of its own says it here. */
	public static void reads(final BiConsumer<Entity, List<Component>> reader) {
		READERS.add(reader);
	}

	static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % EVERY == 0 && DevWorld.is(server)) {
				server.getPlayerList().getPlayers().forEach(DevInspector::read);
				rest(server);
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			TALLIES.clear();
			SAID.clear();
		});
		ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, base, taken, blocked) -> {
			if (source.getEntity() instanceof ServerPlayer player && DevWorld.is(player.level().getServer())) {
				struck(player, taken, player.level().getGameTime());
			}
		});
		reads((entity, lines) -> {
			if (entity instanceof Mob mob) {
				line(lines, "winding", WindupService.winding(mob));
				line(lines, "staggered", StaggerService.staggered(mob));
			}
			List<String> affixes = entity.getAttached(EliteService.ELITE);
			if (affixes != null) {
				lines.add(said("affixes", String.join(", ", affixes)));
			}
			Faction faction = Faction.of(entity);
			if (faction != null) {
				lines.add(said("faction", faction.title()));
			}
			if (entity instanceof GreatBeast beast) {
				lines.add(said("move", beast.move(), (int) beast.moveAge(0.0F)));
			}
		});
	}

	private static void struck(final ServerPlayer player, final float taken, final long now) {
		Tally before = TALLIES.get(player.getUUID());
		Tally tally = before == null || now - before.last() > RESTS ? new Tally(1, taken, now, now) : new Tally(before.blows() + 1, before.sum() + taken, before.from(), now);
		TALLIES.put(player.getUUID(), tally);
		if (DevHand.of(player).inspect) {
			float seconds = Math.max(1.0F, (tally.last() - tally.from()) / 20.0F);
			player.sendOverlayMessage(Component.translatable("dev.mistinn.blow", number(taken), tally.blows(), number(tally.sum()), number(tally.sum() / seconds)).withStyle(ChatFormatting.GOLD));
		}
	}

	private static void rest(final MinecraftServer server) {
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			for (Mob mob : player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(32.0), mob -> mob.entityTags().contains(DUMMY))) {
				if (mob.getHealth() < mob.getMaxHealth() && mob.tickCount - mob.getLastHurtByMobTimestamp() > RESTS) {
					mob.setHealth(mob.getMaxHealth());
				}
			}
		}
	}

	private static void read(final ServerPlayer player) {
		List<Component> lines = DevHand.of(player).inspect ? lines(player) : List.of();
		if (!lines.equals(SAID.get(player.getUUID())) && ServerPlayNetworking.canSend(player, DevPayloads.Reading.TYPE)) {
			SAID.put(player.getUUID(), lines);
			ServerPlayNetworking.send(player, new DevPayloads.Reading(lines));
		}
	}

	private static List<Component> lines(final ServerPlayer player) {
		Vec3 eye = player.getEyePosition();
		Vec3 end = eye.add(player.getViewVector(1.0F).scale(REACH));
		BlockHitResult block = player.level().clip(new ClipContext(eye, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
		Vec3 stop = block.getType() == HitResult.Type.MISS ? end : block.getLocation();
		EntityHitResult body = ProjectileUtil.getEntityHitResult(player.level(), player, eye, stop, player.getBoundingBox().expandTowards(stop.subtract(eye)).inflate(1.0),
			entity -> !entity.isSpectator() && entity.isPickable(), 0.0F);
		if (body != null) {
			return creature(body.getEntity());
		}
		return block.getType() == HitResult.Type.MISS ? List.of() : block(player.level(), block.getBlockPos());
	}

	private static List<Component> creature(final Entity entity) {
		List<Component> lines = new ArrayList<>();
		lines.add(entity.getName().copy().withStyle(ChatFormatting.GOLD));
		lines.add(Component.literal(DevContent.id(entity.getType()).toString()).withStyle(ChatFormatting.DARK_GRAY));
		if (DevWorld.exhibit(entity)) {
			lines.add(said("exhibit"));
		}
		if (entity instanceof LivingEntity living) {
			lines.add(said("life", number(living.getHealth()), number(living.getMaxHealth()), living.getArmorValue()));
		}
		if (entity instanceof Mob mob) {
			lines.add(said("body", number((float) read(mob, Attributes.ATTACK_DAMAGE)), String.format(Locale.ROOT, "%.3f", read(mob, Attributes.MOVEMENT_SPEED)),
				number((float) read(mob, Attributes.FOLLOW_RANGE))));
			LivingEntity quarry = mob.getTarget();
			if (quarry != null) {
				lines.add(said("quarry", quarry.getName(), number(mob.distanceTo(quarry))));
			}
			if (mob.isNoAi()) {
				lines.add(said("no_ai"));
			} else {
				String about = String.join(", ", mob.getGoalSelector().getAvailableGoals().stream().filter(WrappedGoal::isRunning)
					.map(goal -> goal.getGoal().getClass().getSimpleName()).filter(name -> !name.isEmpty()).toList());
				if (!about.isEmpty()) {
					lines.add(said("about", about));
				}
			}
		}
		for (BiConsumer<Entity, List<Component>> reader : READERS) {
			reader.accept(entity, lines);
		}
		return lines;
	}

	private static List<Component> block(final ServerLevel level, final BlockPos at) {
		List<Component> lines = new ArrayList<>();
		DevGalleries.Shown shown = DevGalleries.shown(at);
		if (shown != null) {
			lines.add(shown.title().copy().withStyle(ChatFormatting.GOLD));
			lines.add(Component.literal(shown.id().toString()).withStyle(ChatFormatting.DARK_GRAY));
			lines.add(said("take"));
			return lines;
		}
		BlockState state = level.getBlockState(at);
		lines.add(state.getBlock().getName().withStyle(ChatFormatting.GOLD));
		lines.add(Component.literal(BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString()).withStyle(ChatFormatting.DARK_GRAY));
		for (Property<?> property : state.getProperties()) {
			lines.add(Component.literal(property.getName() + " = " + state.getValue(property)).withStyle(ChatFormatting.GRAY));
		}
		lines.add(said("place", at.getX(), at.getY(), at.getZ(), level.getBrightness(LightLayer.BLOCK, at.above()), level.getBrightness(LightLayer.SKY, at.above())));
		level.getBiome(at).unwrapKey().ifPresent(key -> lines.add(said("biome", key.identifier().toString())));
		if (level == level.getServer().overworld()) {
			for (Domain domain : DomainService.all(level.getServer())) {
				if (domain.covers(at.getX(), at.getZ(), 0.0)) {
					lines.add(said("domain", domain.kind().name(), domain.phase().name(), domain.spread(), domain.radius()));
				}
			}
		}
		return lines;
	}

	private static double read(final Mob mob, final net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribute) {
		return mob.getAttributes().hasAttribute(attribute) ? mob.getAttributeValue(attribute) : 0.0;
	}

	private static void line(final List<Component> lines, final String key, final boolean when) {
		if (when) {
			lines.add(said(key));
		}
	}

	private static Component said(final String key, final @Nullable Object... with) {
		return Component.translatable("dev.mistinn.read." + key, with);
	}

	private static String number(final float value) {
		return Mth.equal(value, Math.round(value)) ? Integer.toString(Math.round(value)) : String.format(Locale.ROOT, "%.1f", value);
	}
}
