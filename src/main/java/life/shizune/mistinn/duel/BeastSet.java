package life.shizune.mistinn.duel;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.world.Builder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 佈景: what stands in a great beast's place, and what its opening does to the ground, read from
 * {@code data/mistinn/duel_stage/<body>.json}. Both are written by the take that bakes the opening's clips, so the
 * pillar the beast shoulders through stands exactly where its clip has it pass, and the furrow it leaves opens under it
 * tick by tick. A skipped opening leaves every scar at once: the place the fight is fought in is the same either way.
 */
final class BeastSet {
	/** A box of one block, from the middle of the place's floor. */
	private record Piece(int x0, int y0, int z0, int x1, int y1, int z1, BlockState state) {
	}

	/** One block changed on one tick of the opening. */
	private record Scar(int tick, int x, int y, int z, BlockState state) {
	}

	private static final BeastSet EMPTY = new BeastSet(List.of(), List.of());
	private static final Map<BeastStage, BeastSet> CACHE = new EnumMap<>(BeastStage.class);

	private final List<Piece> pieces;
	private final List<Scar> scars;

	private BeastSet(final List<Piece> pieces, final List<Scar> scars) {
		this.pieces = pieces;
		this.scars = scars;
	}

	static synchronized BeastSet of(final BeastStage stage) {
		return CACHE.computeIfAbsent(stage, BeastSet::load);
	}

	/** Stands the place's set on its new floor. */
	void build(final Builder b) {
		for (Piece piece : this.pieces) {
			for (int x = piece.x0(); x <= piece.x1(); x++) {
				for (int y = piece.y0(); y <= piece.y1(); y++) {
					for (int z = piece.z0(); z <= piece.z1(); z++) {
						b.set(x, y, z, piece.state());
					}
				}
			}
		}
	}

	/** What the opening does to the ground on this tick of it. */
	void scar(final ServerLevel level, final BeastStage stage, final long tick) {
		for (Scar scar : this.scars) {
			if (scar.tick() == tick) {
				put(level, stage, scar);
			}
		}
	}

	/** Everything the opening does to the ground, in its order: how the place is left when the fight begins. */
	void scarAll(final ServerLevel level, final BeastStage stage) {
		for (Scar scar : this.scars) {
			put(level, stage, scar);
		}
	}

	private static void put(final ServerLevel level, final BeastStage stage, final Scar scar) {
		BlockPos pos = stage.origin.offset(scar.x(), scar.y(), scar.z());
		if (!level.getBlockState(pos).equals(scar.state())) {
			level.setBlockAndUpdate(pos, scar.state());
		}
	}

	private static BeastSet load(final BeastStage stage) {
		String path = "/data/mistinn/duel_stage/" + stage.id + ".json";
		try (InputStream in = BeastSet.class.getResourceAsStream(path)) {
			if (in == null) {
				Mistinn.LOGGER.error("Missing duel stage {}", path);
				return EMPTY;
			}
			try (Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
				JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
				List<Piece> pieces = new ArrayList<>();
				for (JsonElement each : json.getAsJsonArray("set")) {
					JsonArray a = each.getAsJsonArray();
					pieces.add(new Piece(a.get(0).getAsInt(), a.get(1).getAsInt(), a.get(2).getAsInt(), a.get(3).getAsInt(), a.get(4).getAsInt(),
						a.get(5).getAsInt(), state(a.get(6).getAsString())));
				}
				List<Scar> scars = new ArrayList<>();
				for (JsonElement each : json.getAsJsonArray("scars")) {
					JsonArray a = each.getAsJsonArray();
					scars.add(new Scar(a.get(0).getAsInt(), a.get(1).getAsInt(), a.get(2).getAsInt(), a.get(3).getAsInt(), state(a.get(4).getAsString())));
				}
				return new BeastSet(List.copyOf(pieces), List.copyOf(scars));
			}
		} catch (IOException | RuntimeException e) {
			Mistinn.LOGGER.error("Broken duel stage {}", path, e);
			return EMPTY;
		}
	}

	/** A block by its id as it stands in a place: leaves that do not fall for want of a trunk. */
	private static BlockState state(final String id) {
		Block block = BuiltInRegistries.BLOCK.getValue(Identifier.parse(id));
		BlockState state = block.defaultBlockState();
		return state.hasProperty(LeavesBlock.PERSISTENT) ? state.setValue(LeavesBlock.PERSISTENT, true) : state;
	}
}
