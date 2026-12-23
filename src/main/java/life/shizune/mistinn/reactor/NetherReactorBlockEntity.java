package life.shizune.mistinn.reactor;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import life.shizune.mistinn.hunt.GreatBeast;
import life.shizune.mistinn.registry.ReactorBlocks;
import life.shizune.mistinn.world.Present;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.clock.ClockTimeMarkers;
import net.minecraft.world.clock.WorldClocks;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A reactor's reaction, from the first tap to its end. Lit, it raises its tower a layer a tick, then burns through
 * three stages: 升溫, the nether's creatures coming into the hall in waves while glowstone and quartz fall; 過載, the
 * blazes, wither skeletons and magma cubes besides, the gold of the frame turned to glowing obsidian; and 核心甦醒, a
 * great beast drawn to the heat. Creatures crowding the core shake it, and if its steadiness runs out the reaction
 * melts down for nothing. It ends well when the beast falls, ill when the core melts, time runs out, the hall stands
 * empty of hunters for half a minute, or the core is broken out; whatever it brought is taken away again either way.
 */
public class NetherReactorBlockEntity extends BlockEntity {
	/** Where a reaction stands: not burning, its tower rising, or one of its three stages. */
	public enum Phase {
		IDLE,
		RISING,
		HEAT,
		SURGE,
		CORE
	}

	/** When each stage begins, in ticks from the tap; a reaction not ended by {@link #LIMIT} melts down. */
	public static final int HEAT_AT = ReactorSpire.LAYERS;
	public static final int SURGE_AT = HEAT_AT + 1_200;
	public static final int CORE_AT = SURGE_AT + 1_200;
	public static final int LIMIT = CORE_AT + 3_600;
	/** How steady the core starts, and how long the hall may stand empty of hunters. */
	public static final float STEADY = 100.0F;
	public static final int ABANDON = 600;
	/** Hunters this near the core count as in the fight. */
	public static final double FIGHT = 28.0;

	/** The hour the clock's own night begins. */
	private static final long DUSK = 13000L;

	private Phase phase = Phase.IDLE;
	private int ticks;
	private float steadiness = STEADY;
	private long lastSeen;
	private boolean beastCalled;
	private @Nullable UUID pendingFrom;
	private long pendingUntil;
	/** When the core was last tapped, and within how many ticks a tap is still the same press. */
	private long tapped;
	private static final int HELD = 8;
	private @Nullable ServerBossEvent bar;

	public NetherReactorBlockEntity(final BlockPos pos, final BlockState state) {
		super(ReactorBlocks.CORE_ENTITY, pos, state);
	}

	public Phase phase() {
		return this.phase;
	}

	public int ticks() {
		return this.ticks;
	}

	public float steadiness() {
		return this.steadiness;
	}

	/** A hunter tapped the core: the first tap warns, a second soon after lights it. */
	public void tap(final ServerLevel level, final ServerPlayer player) {
		if (this.phase != Phase.IDLE) {
			NetherReactor.tell(player, "running", ChatFormatting.RED);
			return;
		}
		String refusal = NetherReactor.refusal(level, this.worldPosition, player);
		if (refusal != null) {
			NetherReactor.tell(player, refusal, ChatFormatting.RED);
			return;
		}
		if (player.isCreative()) {
			NetherReactor.tell(player, "creative", ChatFormatting.GRAY);
			return;
		}
		long now = level.getGameTime();
		// a button held down goes on tapping, and is no answer to the warning
		boolean held = player.getUUID().equals(this.pendingFrom) && now - this.tapped <= HELD;
		this.tapped = now;
		if (held) {
			return;
		}
		if (!player.getUUID().equals(this.pendingFrom) || now > this.pendingUntil) {
			this.pendingFrom = player.getUUID();
			this.pendingUntil = now + NetherReactor.CONFIRM;
			NetherReactor.tell(player, "confirm", ChatFormatting.GOLD);
			return;
		}
		this.pendingFrom = null;
		this.light(level);
	}

	/** Lights the reaction, whoever asked. */
	public void light(final ServerLevel level) {
		this.phase = Phase.RISING;
		this.ticks = 0;
		this.steadiness = STEADY;
		this.lastSeen = level.getGameTime();
		this.beastCalled = false;
		level.setBlockAndUpdate(this.worldPosition, this.getBlockState().setValue(NetherReactorBlock.STAGE, ReactorStage.INITIALIZED));
		ReactorPattern.turn(level, ReactorPattern.parts(this.worldPosition, ReactorPattern.Part.COBBLE), Blocks.COBBLESTONE,
			ReactorBlocks.GLOWING_OBSIDIAN);
		level.playSound(null, this.worldPosition, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 2.0F, 0.6F);
		level.playSound(null, this.worldPosition, SoundEvents.PORTAL_TRIGGER, SoundSource.BLOCKS, 1.0F, 0.8F);
		NetherReactor.tell(this.hunters(level), "active", ChatFormatting.GOLD);
		this.setChanged();
	}

	public static void tick(final Level level, final BlockPos pos, final BlockState state, final NetherReactorBlockEntity reactor) {
		if (level instanceof ServerLevel server && reactor.phase != Phase.IDLE) {
			reactor.run(server);
		}
	}

	private void run(final ServerLevel level) {
		BlockPos core = this.worldPosition;
		this.ticks++;
		if (this.phase == Phase.RISING) {
			ReactorSpire.raise(level, core, this.ticks - 1);
			if (this.ticks >= HEAT_AT) {
				this.enter(level, Phase.HEAT, "heat");
			}
			return;
		}
		if (this.ticks == SURGE_AT) {
			ReactorPattern.turn(level, ReactorPattern.parts(core, ReactorPattern.Part.GOLD), Blocks.GOLD_BLOCK, ReactorBlocks.GLOWING_OBSIDIAN);
			this.enter(level, Phase.SURGE, "surge");
		} else if (this.ticks == CORE_AT) {
			this.enter(level, Phase.CORE, "core");
		}
		if (this.ticks % (this.phase == Phase.CORE ? 60 : 25) == 0) {
			ReactorWaves.scatter(level, core);
		}
		List<ServerPlayer> hunters = this.hunters(level);
		this.waves(level, hunters.size());
		if (this.ticks % 20 != 0) {
			return;
		}
		ReactorWaves.rouse(level, core, hunters);
		this.steadiness = Math.max(0.0F, this.steadiness - ReactorWaves.strain(level, core));
		this.show(level, hunters);
		if (!hunters.isEmpty()) {
			this.lastSeen = level.getGameTime();
		}
		this.setChanged();
		if (this.steadiness <= 0.0F) {
			this.fail(level, "meltdown", true);
		} else if (this.ticks >= LIMIT) {
			this.fail(level, "spent", true);
		} else if (level.getGameTime() - this.lastSeen > ABANDON) {
			this.fail(level, "abandoned", true);
		} else if (this.beastCalled && Present.around(level, core, ReactorSpire.HALL) && ReactorWaves.alive(level, core, GreatBeast.class).isEmpty()) {
			this.succeed(level);
		}
	}

	/** Who comes into the hall this tick: more, and harder, as the stages go on, and more for more hunters. */
	private void waves(final ServerLevel level, final int hunters) {
		BlockPos core = this.worldPosition;
		int more = Math.max(0, hunters - 1);
		switch (this.phase) {
			case HEAT -> {
				if (this.ticks % 80 == 0 && ReactorWaves.count(level, core, EntityTypes.ZOMBIFIED_PIGLIN) < 10 + 2 * more) {
					for (int i = 0; i < 2 + more; i++) {
						ReactorWaves.bring(level, core, EntityTypes.ZOMBIFIED_PIGLIN, false);
					}
				}
			}
			case SURGE -> {
				if (this.ticks % 100 == 0) {
					if (ReactorWaves.count(level, core, EntityTypes.BLAZE) < 3 + more) {
						ReactorWaves.bring(level, core, EntityTypes.BLAZE, true);
					}
					if (ReactorWaves.count(level, core, EntityTypes.WITHER_SKELETON) < 4 + more) {
						ReactorWaves.bring(level, core, EntityTypes.WITHER_SKELETON, false);
					}
					if (ReactorWaves.count(level, core, EntityTypes.MAGMA_CUBE) < 4 + more) {
						ReactorWaves.bring(level, core, EntityTypes.MAGMA_CUBE, false);
					}
					if (ReactorWaves.count(level, core, EntityTypes.ZOMBIFIED_PIGLIN) < 6 + more) {
						ReactorWaves.bring(level, core, EntityTypes.ZOMBIFIED_PIGLIN, false);
					}
				}
			}
			case CORE -> {
				if (!this.beastCalled) {
					if (ReactorWaves.beast(level, core) != null) {
						this.beastCalled = true;
						level.playSound(null, core, SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.HOSTILE, 2.0F, 0.5F);
						NetherReactor.tell(this.hunters(level), "beast", ChatFormatting.RED);
					}
				} else if (this.ticks % 200 == 0 && ReactorWaves.count(level, core, EntityTypes.PIGLIN_BRUTE) < 1 + more) {
					ReactorWaves.bring(level, core, EntityTypes.PIGLIN_BRUTE, false);
				}
			}
			default -> {
			}
		}
	}

	private void enter(final ServerLevel level, final Phase next, final String message) {
		this.phase = next;
		level.playSound(null, this.worldPosition, SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.BLOCKS, 1.5F, 0.7F + next.ordinal() * 0.1F);
		NetherReactor.tell(this.hunters(level), message, ChatFormatting.GOLD);
		this.setChanged();
	}

	/** The beast is down: the reaction pays, cools to obsidian, and the tower crumbles as night comes on. */
	private void succeed(final ServerLevel level) {
		BlockPos core = this.worldPosition;
		List<ServerPlayer> hunters = this.hunters(level);
		ReactorWaves.sweep(level, core);
		ReactorWaves.reward(level, core, hunters.size());
		this.cool(level, true, 0.3F);
		level.playSound(null, core, SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 2.0F, 0.6F);
		NetherReactor.tell(hunters, "success", ChatFormatting.GOLD);
	}

	/** The reaction ends for nothing; whether the frame cools to obsidian depends on whether the core is still there. */
	private void fail(final ServerLevel level, final String why, final boolean coreStands) {
		List<ServerPlayer> hunters = this.hunters(level);
		ReactorWaves.sweep(level, this.worldPosition);
		if (coreStands) {
			this.cool(level, false, 0.55F);
			level.playSound(null, this.worldPosition, SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), SoundSource.BLOCKS, 2.0F, 0.6F);
		} else {
			this.phase = Phase.IDLE;
			this.hide();
		}
		NetherReactor.tell(hunters, why, ChatFormatting.RED);
	}

	private void cool(final ServerLevel level, final boolean well, final float crumble) {
		BlockPos core = this.worldPosition;
		List<BlockPos> frame = new ArrayList<>(ReactorPattern.parts(core, ReactorPattern.Part.COBBLE));
		frame.addAll(ReactorPattern.parts(core, ReactorPattern.Part.GOLD));
		ReactorPattern.turn(level, frame, ReactorBlocks.GLOWING_OBSIDIAN, Blocks.OBSIDIAN);
		ReactorSpire.crumble(level, core, crumble);
		this.phase = Phase.IDLE;
		this.hide();
		BlockState state = level.getBlockState(core);
		if (state.is(ReactorBlocks.CORE)) {
			level.setBlockAndUpdate(core, state.setValue(NetherReactorBlock.STAGE, well ? ReactorStage.FINISHED : ReactorStage.NORMAL));
		}
		// night comes on, unless it is here already: the next one would be a whole day gone
		if (Math.floorMod(level.getOverworldClockTime(), 24000L) < DUSK) {
			level.registryAccess().lookupOrThrow(Registries.WORLD_CLOCK).get(WorldClocks.OVERWORLD)
				.ifPresent(clock -> level.getServer().overworld().clockManager().moveToTimeMarker(clock, ClockTimeMarkers.NIGHT));
		}
		this.setChanged();
	}

	/** The core was broken out mid-reaction: everything stops where it is, and the frame keeps its glow. */
	public void brokenOut(final ServerLevel level) {
		if (this.phase != Phase.IDLE) {
			this.fail(level, "broken", false);
		}
	}

	/** The hunters in the fight: alive, playing, and near enough the core. */
	public List<ServerPlayer> hunters(final ServerLevel level) {
		Vec3 c = Vec3.atCenterOf(this.worldPosition);
		List<ServerPlayer> out = new ArrayList<>();
		for (ServerPlayer player : level.players()) {
			if (player.isAlive() && !player.isSpectator() && player.position().closerThan(c, FIGHT)) {
				out.add(player);
			}
		}
		return out;
	}

	private void show(final ServerLevel level, final List<ServerPlayer> hunters) {
		if (this.bar == null) {
			this.bar = new ServerBossEvent(UUID.randomUUID(), Component.empty(), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.NOTCHED_10);
		}
		this.bar.setName(Component.translatable("bar.mistinn.reactor", Component.translatable("bar.mistinn.reactor." + this.phase.name()
			.toLowerCase(java.util.Locale.ROOT)), Math.round(this.steadiness)));
		this.bar.setProgress(this.steadiness / STEADY);
		for (ServerPlayer player : List.copyOf(this.bar.getPlayers())) {
			if (!hunters.contains(player)) {
				this.bar.removePlayer(player);
			}
		}
		for (ServerPlayer player : hunters) {
			this.bar.addPlayer(player);
		}
	}

	private void hide() {
		if (this.bar != null) {
			this.bar.removeAllPlayers();
		}
	}

	@Override
	public void setRemoved() {
		super.setRemoved();
		this.hide();
	}

	@Override
	public void preRemoveSideEffects(final BlockPos pos, final BlockState state) {
		super.preRemoveSideEffects(pos, state);
		if (this.level instanceof ServerLevel server) {
			this.brokenOut(server);
		}
	}

	@Override
	protected void loadAdditional(final ValueInput input) {
		super.loadAdditional(input);
		int saved = input.getIntOr("phase", 0);
		this.phase = saved >= 0 && saved < Phase.values().length ? Phase.values()[saved] : Phase.IDLE;
		this.ticks = input.getIntOr("ticks", 0);
		this.steadiness = input.getFloatOr("steadiness", STEADY);
		this.lastSeen = input.getLongOr("last_seen", 0L);
		this.beastCalled = input.getBooleanOr("beast_called", false);
	}

	@Override
	protected void saveAdditional(final ValueOutput output) {
		super.saveAdditional(output);
		output.putInt("phase", this.phase.ordinal());
		output.putInt("ticks", this.ticks);
		output.putFloat("steadiness", this.steadiness);
		output.putLong("last_seen", this.lastSeen);
		output.putBoolean("beast_called", this.beastCalled);
	}
}
