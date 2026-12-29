package life.shizune.mistinn.dragon;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * A stretch of the salt that is going to burn: where, from when, and until when. Whoever is there and whoever only watches
 * work it out from these same numbers, so what is seen to crack is what will burn, and nothing else does.
 *
 * <p>Moments are in ticks from {@code begun}, a game time. {@code way} and {@code lane} are ways to face in the world, in
 * degrees, and {@code half} is how far it goes to either side: degrees for a fan, blocks for a line.
 */
public record SaltFire(Shape shape, int dragon, long begun, Vec3 at, float way, float half, float near, float far, float lane, float cracks, float burns, float ends, Vec3 eye) {
	/** What it is that burns. */
	public enum Shape {
		/** 俯首: all before it but for one lane through to its brow. */
		FAN(20.0F, 0.16F),
		/** 照海: what its light has lain on, but for what something stood in the way of. */
		LIT(14.0F, 0.1F),
		/** 直線吐息: a line along the ground. */
		LINE(15.0F, 0.42F);

		private static final Shape[] ALL = values();
		public final float harm;
		/** How many ticks later it burns for every block further out. */
		private final float runs;

		Shape(final float harm, final float runs) {
			this.harm = harm;
			this.runs = runs;
		}
	}

	public static final StreamCodec<RegistryFriendlyByteBuf, SaltFire> CODEC = StreamCodec.of((buf, fire) -> fire.write(buf), SaltFire::read);
	/** How wide the lane is to either side of its middle. */
	public static final float LANE = 2.5F;
	/** How high the flames stand: whoever is above that is above them. */
	public static final double HIGH = 2.3;
	/** How long the salt that has been lit lies dark again before it burns. */
	public static final float DARKENS = 17.0F;
	/** No lane. */
	public static final float NONE = Float.NaN;
	private static final float REACH = 22.0F;
	private static final float REACH_FED = 26.0F;
	private static final float SPREAD = 77.5F;
	/** Where its brow comes down for 俯首, and where the mouth is for the line, ahead of its feet. */
	static final double BROW = 14.4;
	static final double MOUTH = 13.0;
	/** What it lights each time it stops, to either side, and how far off that begins and ends. */
	private static final float LIGHTS = 21.0F;
	private static final float LIGHTS_TO = 36.0F;
	/** The way it faces each time it stops, for the first side being its left, and the ticks from and to which it stops there. */
	private static final float[] TURNED = {39.0F, -39.0F, 0.0F};
	private static final float[][] STOPS = {{21.0F, 45.0F}, {57.0F, 79.0F}, {91.0F, 114.0F}};
	/** Where the light comes from as it stops there. */
	private static final Vec3[] EYES = {new Vec3(5.2, 10.0, 11.3), new Vec3(-5.1, 9.6, 11.4), new Vec3(0.1, 9.1, 12.3)};

	private void write(final RegistryFriendlyByteBuf buf) {
		buf.writeByte(this.shape.ordinal());
		buf.writeVarInt(this.dragon);
		buf.writeVarLong(this.begun);
		Vec3.STREAM_CODEC.encode(buf, this.at);
		for (float each : new float[] {this.way, this.half, this.near, this.far, this.lane, this.cracks, this.burns, this.ends}) {
			buf.writeFloat(each);
		}
		Vec3.STREAM_CODEC.encode(buf, this.eye);
	}

	private static SaltFire read(final RegistryFriendlyByteBuf buf) {
		return new SaltFire(Shape.ALL[Math.clamp(buf.readByte(), 0, Shape.ALL.length - 1)], buf.readVarInt(), buf.readVarLong(), Vec3.STREAM_CODEC.decode(buf), buf.readFloat(),
			buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat(), Vec3.STREAM_CODEC.decode(buf));
	}

	// ── The three of them ──────────────────────────────────────────

	/** A place this far ahead of its feet and to its left, for something that faces this way. */
	static Vec3 from(final Vec3 feet, final float yaw, final double left, final double ahead) {
		double sin = Math.sin(yaw * Mth.DEG_TO_RAD);
		double cos = Math.cos(yaw * Mth.DEG_TO_RAD);
		return feet.add(left * cos - ahead * sin, 0.0, left * sin + ahead * cos);
	}

	/** 俯首, begun now: the lane goes out this way from its brow. */
	static SaltFire bow(final int dragon, final long now, final Vec3 feet, final float yaw, final float lane, final boolean fed) {
		return new SaltFire(Shape.FAN, dragon, now, from(feet, yaw, 0.0, BROW), yaw, SPREAD, 1.5F, fed ? REACH_FED : REACH, lane, 50.0F, 76.0F, 94.0F, Vec3.ZERO);
	}

	/** One of the places 照海 stops at, begun now; {@code left} is whether it looks to its left first. */
	static SaltFire light(final int dragon, final long now, final Vec3 feet, final float yaw, final int stop, final boolean left) {
		float side = left ? 1.0F : -1.0F;
		Vec3 eye = EYES[stop];
		float darkens = STOPS[stop][1] + DARKENS;
		return new SaltFire(Shape.LIT, dragon, now, from(feet, yaw, 0.0, 4.0), yaw - TURNED[stop] * side, LIGHTS, stop == 2 ? 0.0F : 3.0F, LIGHTS_TO, NONE, STOPS[stop][0], darkens,
			darkens + 16.0F, from(feet, yaw, eye.x * side, eye.z).add(0.0, eye.y, 0.0));
	}

	/** 直線吐息, begun now, this way and this far. */
	static SaltFire line(final int dragon, final long now, final Vec3 feet, final float yaw, final float way, final float far) {
		return new SaltFire(Shape.LINE, dragon, now, from(feet, yaw, 0.0, MOUTH), way, 1.7F, 0.0F, far, NONE, 17.0F, 35.0F, 58.0F, Vec3.ZERO);
	}

	// ── Where and when ─────────────────────────────────────────────

	/** How far out of it a place is along the way the fire runs. */
	public double out(final double x, final double z) {
		double dx = x - this.at.x;
		double dz = z - this.at.z;
		return this.shape == Shape.LINE ? -dx * Math.sin(this.way * Mth.DEG_TO_RAD) + dz * Math.cos(this.way * Mth.DEG_TO_RAD) : Math.sqrt(dx * dx + dz * dz);
	}

	/** Whether it is ever going to burn here; a margin of more than nothing asks for a place that far inside it. */
	public boolean covers(final double x, final double z, final double margin) {
		double dx = x - this.at.x;
		double dz = z - this.at.z;
		double sin = Math.sin(this.way * Mth.DEG_TO_RAD);
		double cos = Math.cos(this.way * Mth.DEG_TO_RAD);
		double ahead = dz * cos - dx * sin;
		double left = dx * cos + dz * sin;
		double out = this.out(x, z);
		if (out < this.near + (this.near > 0.0F ? margin : 0.0) || out > this.far - margin) {
			return false;
		}
		if (this.shape == Shape.LINE) {
			return Math.abs(left) <= this.half - margin;
		}
		// how far round inside its side a place is, and by that how far from it
		double off = this.half * Mth.DEG_TO_RAD - Math.abs(Math.atan2(left, ahead));
		double within = out * Math.sin(Math.clamp(off, -Math.PI * 0.5, Math.PI * 0.5));
		if (within < margin) {
			return false;
		}
		return !this.inLane(x, z, margin);
	}

	/** Whether a place lies in the lane, or, with a margin, no further than that from it. */
	public boolean inLane(final double x, final double z, final double margin) {
		if (Float.isNaN(this.lane)) {
			return false;
		}
		double dx = x - this.at.x;
		double dz = z - this.at.z;
		double sin = Math.sin(this.lane * Mth.DEG_TO_RAD);
		double cos = Math.cos(this.lane * Mth.DEG_TO_RAD);
		return dz * cos - dx * sin > 0.0 && Math.abs(dx * cos + dz * sin) < LANE + margin;
	}

	/** The tick at which the salt this far out cracks, or is lit. */
	public double cracksAt(final double out) {
		return this.shape == Shape.LIT ? this.cracks : this.cracks + (this.burns - this.cracks) * 0.72 * out / this.far;
	}

	/** The tick at which it begins to burn this far out, and that at which it is burnt out there. */
	public double burnsAt(final double out) {
		return this.burns + out * this.shape.runs;
	}

	public double endsAt(final double out) {
		return this.ends + out * this.shape.runs;
	}

	/** The tick from which there is no more of it. */
	public double over() {
		return this.endsAt(this.far);
	}

	/** Whether it burns here at this tick, for somebody who has to stand this far inside it to be burnt. */
	public boolean burns(final double x, final double z, final double tick, final double margin) {
		double out = this.out(x, z);
		return tick >= this.burnsAt(out) && tick < this.endsAt(out) && this.covers(x, z, margin);
	}

	/** Whether its light lies on the salt at this tick. */
	public boolean lights(final double tick) {
		return this.shape == Shape.LIT && tick >= this.cracks && tick < this.burns - DARKENS;
	}

	/** Whether something stands between a place on the ground and where the light comes from, so that the salt there stays cold. */
	public boolean shaded(final Level level, final Entity asks, final double x, final double y, final double z) {
		return this.shape == Shape.LIT
			&& level.clip(new ClipContext(this.eye, new Vec3(x, y + 0.6, z), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, asks)).getType() != HitResult.Type.MISS;
	}

	/**
	 * The way the lane of a bow has to go out so that its middle passes this far from somebody who stands there, on their one
	 * side or the other as the dragon sees them; as far round as the fan leaves room for.
	 */
	static float lane(final Vec3 brow, final float yaw, final Vec3 stands, final double aside, final boolean left) {
		double dx = stands.x - brow.x;
		double dz = stands.z - brow.z;
		double far = Math.max(0.5, Math.sqrt(dx * dx + dz * dz));
		double to = Mth.wrapDegrees(Math.toDegrees(Math.atan2(-dx, dz)) - yaw);
		double off = Math.toDegrees(Math.asin(Math.min(1.0, aside / far)));
		// turning to the left is a smaller way to face
		return yaw + (float) Math.clamp(to + (left ? -off : off), -SPREAD + 16.0, SPREAD - 16.0);
	}
}
