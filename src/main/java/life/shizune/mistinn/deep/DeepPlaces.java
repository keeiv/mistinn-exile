package life.shizune.mistinn.deep;

import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.Mistinn;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import org.jspecify.annotations.Nullable;

/**
 * Where the two places below and beyond lie in a world, drawn from its seed so that every world has them, story or not:
 * the Salt Embers in the Nether, where the Rust God's salt has risen through the rock, and the Rust Reef in the End,
 * where the anchor's rust ran into the islands like a tide. One reef always lies beside the End's landing, round the
 * anchor; the others lie out among the far islands.
 */
public final class DeepPlaces {
	public static final ResourceKey<Biome> SALT_EMBERS = ResourceKey.create(Registries.BIOME, Mistinn.id("salt_embers"));
	public static final ResourceKey<Biome> RUST_REEF = ResourceKey.create(Registries.BIOME, Mistinn.id("rust_reef"));

	/** What a place is. */
	public enum Kind {
		SALT_EMBERS(Level.NETHER, DeepPlaces.SALT_EMBERS),
		RUST_REEF(Level.END, DeepPlaces.RUST_REEF);

		private final ResourceKey<Level> dimension;
		private final ResourceKey<Biome> biome;

		Kind(final ResourceKey<Level> dimension, final ResourceKey<Biome> biome) {
			this.dimension = dimension;
			this.biome = biome;
		}

		public ResourceKey<Level> dimension() {
			return this.dimension;
		}

		public ResourceKey<Biome> biome() {
			return this.biome;
		}
	}

	/** One place: its middle across the ground, and how far it reaches. */
	public record Place(Kind kind, int x, int z, int radius) {
		public double distance(final double px, final double pz) {
			return Math.hypot(px - this.x - 0.5, pz - this.z - 0.5);
		}

		/** Its middle at {@code y}. */
		public BlockPos centre(final int y) {
			return new BlockPos(this.x, y, this.z);
		}
	}

	/** How many Salt Embers a Nether holds, how far from its middle, and how wide. */
	static final int EMBERS = 4;
	static final int EMBERS_NEAR = 160;
	static final int EMBERS_FAR = 520;
	static final int EMBERS_RADIUS = 80;
	/** The reef round the anchor, beside the landing. */
	public static final int ANCHOR_REEF_X = 132;
	public static final int ANCHOR_REEF_RADIUS = 44;
	/** How many reefs lie out among the far islands, how far, and how wide. */
	static final int FAR_REEFS = 4;
	static final int REEF_NEAR = 1100;
	static final int REEF_FAR = 2200;
	static final int REEF_RADIUS = 110;

	private static long seedOf = Long.MIN_VALUE;
	private static List<Place> places = List.of();

	private DeepPlaces() {
	}

	/** Every place of this world. */
	public static synchronized List<Place> all(final long seed) {
		if (seed != seedOf) {
			places = draw(seed);
			seedOf = seed;
		}
		return places;
	}

	/** The places of one kind. */
	public static List<Place> of(final long seed, final Kind kind) {
		return all(seed).stream().filter(p -> p.kind() == kind).toList();
	}

	/** The place this column lies in, if any. */
	public static @Nullable Place at(final long seed, final ResourceKey<Level> dimension, final double x, final double z) {
		for (Place place : all(seed)) {
			if (place.kind().dimension() == dimension && place.distance(x, z) <= place.radius()) {
				return place;
			}
		}
		return null;
	}

	/** The place of a kind nearest to a column. */
	public static Place nearest(final long seed, final Kind kind, final double x, final double z) {
		Place best = null;
		for (Place place : of(seed, kind)) {
			if (best == null || place.distance(x, z) < best.distance(x, z)) {
				best = place;
			}
		}
		return best;
	}

	/** The reef round the anchor. */
	public static Place anchorReef(final long seed) {
		return of(seed, Kind.RUST_REEF).getFirst();
	}

	private static List<Place> draw(final long seed) {
		RandomSource random = RandomSource.create(seed ^ 0x44656570L);
		List<Place> drawn = new ArrayList<>();
		double turn = random.nextDouble() * Math.PI * 2.0;
		for (int i = 0; i < EMBERS; i++) {
			// spread round the middle, each in its own quarter so they never crowd
			double angle = turn + i * Math.PI * 2.0 / EMBERS + (random.nextDouble() - 0.5) * 0.9;
			double far = EMBERS_NEAR + random.nextDouble() * (EMBERS_FAR - EMBERS_NEAR);
			drawn.add(new Place(Kind.SALT_EMBERS, (int) Math.round(Math.cos(angle) * far), (int) Math.round(Math.sin(angle) * far), EMBERS_RADIUS));
		}
		drawn.add(new Place(Kind.RUST_REEF, ANCHOR_REEF_X, 0, ANCHOR_REEF_RADIUS));
		turn = random.nextDouble() * Math.PI * 2.0;
		for (int i = 0; i < FAR_REEFS; i++) {
			double angle = turn + i * Math.PI * 2.0 / FAR_REEFS + (random.nextDouble() - 0.5) * 0.9;
			double far = REEF_NEAR + random.nextDouble() * (REEF_FAR - REEF_NEAR);
			drawn.add(new Place(Kind.RUST_REEF, (int) Math.round(Math.cos(angle) * far), (int) Math.round(Math.sin(angle) * far), REEF_RADIUS));
		}
		return List.copyOf(drawn);
	}
}
