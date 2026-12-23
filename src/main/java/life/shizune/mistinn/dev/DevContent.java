package life.shizune.mistinn.dev;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import life.shizune.mistinn.elite.Affix;
import life.shizune.mistinn.elite.EliteService;
import life.shizune.mistinn.grid.GridService;
import life.shizune.mistinn.world.Builder;
import life.shizune.mistinn.world.MistinnWorld;
import life.shizune.mistinn.world.MistInn;
import life.shizune.mistinn.world.Structures;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Everything there is to put down or hand over, read off the registries: every creature, every item, every building. */
final class DevContent {
	/** How far off something can be put down. */
	private static final double REACH = 64.0;
	/** The life of a practice dummy: more than any one fight takes off it. */
	static final float DUMMY = 1024.0F;

	/** Buildings no land-shaping knows of, because the mod puts them up itself. */
	static final Map<String, Consumer<Builder>> RAISED = new LinkedHashMap<>();

	static {
		RAISED.put("mist_inn", MistInn::build);
		RAISED.put("station_broken", b -> Structures.station(b, Structures.Station.BROKEN));
		RAISED.put("station_counterfeit", b -> Structures.station(b, Structures.Station.COUNTERFEIT));
		RAISED.put("supply_pod", Structures::supplyPod);
	}

	/** How deep what will not stand on the ground is tried beneath it. */
	private static final int BURIED = 6;

	private DevContent() {
	}

	static void fill() {
		DevCatalog.page(DevCatalog.CREATURES, DevContent::creatures);
		DevCatalog.page(DevCatalog.ITEMS, DevContent::items);
		DevCatalog.page(DevCatalog.BUILDS, DevContent::builds);
	}

	// ── Where things go ───────────────────────────────────────────

	/** The spot looked at, on top of what is there; a little way ahead on the ground when nothing is. */
	static BlockPos spot(final ServerPlayer player) {
		ServerLevel level = player.level();
		Vec3 eye = player.getEyePosition();
		BlockHitResult hit = level.clip(new ClipContext(eye, eye.add(player.getViewVector(1.0F).scale(REACH)), ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
		if (hit.getType() == HitResult.Type.BLOCK) {
			return hit.getBlockPos().relative(hit.getDirection());
		}
		Vec3 ahead = player.position().add(Vec3.directionFromRotation(0.0F, player.getYRot()).scale(8.0));
		BlockPos at = BlockPos.containing(ahead);
		while (at.getY() > level.getMinY() && level.getBlockState(at.below()).getCollisionShape(level, at.below()).isEmpty()) {
			at = at.below();
		}
		return at;
	}

	// ── Creatures ─────────────────────────────────────────────────

	/** Every kind of creature the mod has, of those with a body and a mind, by name. */
	static List<EntityType<?>> kinds(final ServerLevel level) {
		Set<String> spaces = DevCatalog.spaces();
		List<EntityType<?>> kinds = new ArrayList<>();
		for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
			if (spaces.contains(id(type).getNamespace()) && type.create(level, EntitySpawnReason.LOAD) instanceof Mob) {
				kinds.add(type);
			}
		}
		kinds.sort(Comparator.comparing(DevContent::id));
		return kinds;
	}

	static Identifier id(final EntityType<?> type) {
		return BuiltInRegistries.ENTITY_TYPE.getKey(type);
	}

	private static void creatures(final MinecraftServer server, final DevCatalog.Page page) {
		page.turn("still", player -> DevHand.of(player).still, (player, count) -> {
			DevHand.of(player).still ^= true;
			return null;
		});
		for (Affix affix : Affix.values()) {
			page.turn("affix_" + affix.id, Component.translatable("dev.mistinn.affix", affix.title()), player -> DevHand.of(player).affixes.contains(affix), (player, count) -> {
				if (!DevHand.of(player).affixes.remove(affix)) {
					DevHand.of(player).affixes.add(affix);
				}
				return null;
			});
		}
		page.add("dummy", (player, count) -> dummy(player));
		for (EntityType<?> type : kinds(server.overworld())) {
			creature(page, type);
		}
		// the game's own that the mod makes elites of
		BuiltInRegistries.ENTITY_TYPE.stream().filter(EliteService::kind).sorted(Comparator.comparing(DevContent::id)).forEach(type -> creature(page, type));
	}

	private static void creature(final DevCatalog.Page page, final EntityType<?> type) {
		String egg = SpawnEggItem.byId(type).map(item -> BuiltInRegistries.ITEM.getKey(item.value()).toString()).orElse("");
		page.add(id(type), type.getDescription(), Component.empty(), egg, (player, count) -> call(player, type, count));
	}

	/** Calls a creature to the spot looked at, in the way the developer has set. */
	static Component call(final ServerPlayer player, final EntityType<?> type, final int count) {
		ServerLevel level = player.level();
		BlockPos at = spot(player);
		DevHand hand = DevHand.of(player);
		int came = 0;
		boolean plain = false;
		for (int i = 0; i < count; i++) {
			int across = (int) Math.ceil(Math.sqrt(count));
			int apart = Math.max(1, (int) Math.ceil(type.getWidth()));
			BlockPos stand = at.offset((i % across - across / 2) * apart, 0, (i / across - across / 2) * apart);
			Entity entity = type.spawn(level, stand, EntitySpawnReason.COMMAND);
			if (entity == null) {
				continue;
			}
			came++;
			if (entity instanceof Mob mob) {
				mob.setPersistenceRequired();
				mob.setNoAi(hand.still);
				List<Affix> affixes = hand.affixes().stream().filter(affix -> affix.fits(mob)).toList();
				if (!affixes.isEmpty() && EliteService.kind(type)) {
					EliteService.make(mob, affixes);
				} else {
					plain |= !affixes.isEmpty();
				}
			}
		}
		if (came == 0) {
			return DevCatalog.failed("not_here", type.getDescription());
		}
		return DevCatalog.said(plain ? "came_plain" : "came", type.getDescription(), came);
	}

	/** A body to strike: it stands, takes what it is given and is whole again soon after; the inspector reads each blow. */
	private static Component dummy(final ServerPlayer player) {
		Entity entity = EntityTypes.HUSK.spawn(player.level(), spot(player), EntitySpawnReason.COMMAND);
		if (!(entity instanceof Mob body)) {
			return DevCatalog.failed("not_here", DevCatalog.words("dummy"));
		}
		body.setNoAi(true);
		body.setPersistenceRequired();
		body.setBaby(false);
		body.setSilent(true);
		body.setCustomName(DevCatalog.words("dummy"));
		AttributeInstance life = body.getAttribute(Attributes.MAX_HEALTH);
		if (life != null) {
			life.setBaseValue(DUMMY);
		}
		body.setHealth(body.getMaxHealth());
		body.addTag(DevInspector.DUMMY);
		return null;
	}

	// ── Items ─────────────────────────────────────────────────────

	static List<Item> things() {
		Set<String> spaces = DevCatalog.spaces();
		return BuiltInRegistries.ITEM.stream().filter(item -> spaces.contains(BuiltInRegistries.ITEM.getKey(item).getNamespace())).toList();
	}

	private static void items(final MinecraftServer server, final DevCatalog.Page page) {
		for (Item item : things()) {
			Identifier id = BuiltInRegistries.ITEM.getKey(item);
			page.add(id, new ItemStack(item).getHoverName(), Component.empty(), id.toString(), (player, count) -> {
				give(player, new ItemStack(item, count));
				return null;
			});
		}
	}

	/** Into the hand's reach first, then the packs, and what fits nowhere at the feet. */
	static void give(final ServerPlayer player, final ItemStack all) {
		while (!all.isEmpty()) {
			ItemStack stack = all.split(all.getMaxStackSize());
			if (!player.getInventory().add(stack)) {
				GridService.insert(player, stack);
			}
			if (!stack.isEmpty()) {
				player.drop(stack, false, Prediction.SERVER_ONLY);
			}
		}
	}

	// ── Buildings ─────────────────────────────────────────────────

	/** Every building and patch of land the mod knows how to lay, by name. */
	static Map<Identifier, Feature> lays(final MinecraftServer server) {
		Set<String> spaces = DevCatalog.spaces();
		Map<Identifier, Feature> lays = new LinkedHashMap<>();
		server.registryAccess().lookupOrThrow(Registries.FEATURE).listElements().filter(lay -> spaces.contains(lay.key().identifier().getNamespace()))
			.sorted(Comparator.comparing(lay -> lay.key().identifier())).forEach((Holder.Reference<Feature> lay) -> lays.put(lay.key().identifier(), lay.value()));
		return lays;
	}

	static Component build(final Identifier id) {
		return Component.translatableWithFallback("dev.mistinn.build." + id.getPath(), id.toString());
	}

	private static void builds(final MinecraftServer server, final DevCatalog.Page page) {
		RAISED.forEach((name, raise) -> page.add(life.shizune.mistinn.Mistinn.id(name), build(life.shizune.mistinn.Mistinn.id(name)), Component.empty(), "", (player, count) -> {
			raise.accept(new Builder(player.level(), spot(player).below(), player.level().getRandom()));
			return DevCatalog.said("built", build(life.shizune.mistinn.Mistinn.id(name)));
		}));
		lays(server).forEach((id, lay) -> page.add(id, build(id), Component.empty(), "", (player, count) -> {
			ServerLevel level = player.level();
			DevPlaces.ready(player);
			return raise(level, spot(player), id, lay) ? DevCatalog.said("built", build(id)) : DevCatalog.failed("not_built", build(id));
		}));
	}

	/** On the ground looked at, in its topmost block, or below it as an ore lies; and a building stands wherever a developer asks for it. */
	private static boolean raise(final ServerLevel level, final BlockPos at, final Identifier id, final Feature lay) {
		for (int down : new int[] {0, 1, BURIED}) {
			if (lay.place(level, level.getChunkSource().getGenerator(), level.getRandom(), at.below(down))) {
				return true;
			}
		}
		Consumer<Builder> build = id.getNamespace().equals(life.shizune.mistinn.Mistinn.MOD_ID) ? MistinnWorld.raiser(id.getPath()) : null;
		if (build == null) {
			return false;
		}
		build.accept(new Builder(level, at.below(), level.getRandom()));
		return true;
	}
}
