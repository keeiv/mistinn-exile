package life.shizune.mistinn.keeper;

import java.util.List;
import java.util.UUID;
import life.shizune.mistinn.achievement.AchievementService;
import life.shizune.mistinn.boss.BossBrain;
import life.shizune.mistinn.boss.BossMove;
import life.shizune.mistinn.boss.MoveRunner;
import life.shizune.mistinn.boss.MoveSet;
import life.shizune.mistinn.boss.Planner;
import life.shizune.mistinn.duel.DuelService;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.salt.Spoils;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 燈守: what every Lighthouse Keeper shares. A health bar for the hunters near it; a mind of its own for the
 * fight ({@link BossBrain}) that picks its moves and chains them; one move at a time run along its timeline
 * ({@link MoveRunner}) and told to the client, so the body plays the move's clip; a room it will not be carried
 * out of; and full heavy blows that, three in a row, throw it off balance. Each keeper writes only its own moves
 * and the rules of its own room.
 */
public abstract class Keeper extends Monster {
	/** The share of its health at which a keeper met at 歷戰 turns to its second half. */
	public static final float VETERAN_TURN = 0.7F;

	/** Players this close to the keeper see its health bar. */
	protected static final double BAR_RANGE = 32.0;
	/** How often it leaves a piece of gear besides. */
	private static final float GEAR = 0.3F;
	/** Off balance: how long, and how much harder it is hit meanwhile. */
	public static final int STAGGER_TICKS = 100;
	/** How far below its room it must have come down to have gone over the edge. */
	private static final double FALLEN = 5.0;
	public static final float STAGGER_DAMAGE = 1.5F;
	/** Full heavy blows that throw it off balance, each landing within {@link #POISE_WINDOW} ticks of the last. */
	public static final int POISE_BREAK = 3;
	public static final int POISE_WINDOW = 200;

	/** The move being run, as its index in the keeper's move set plus one (0: none), for the client. */
	private static final EntityDataAccessor<Byte> DATA_MOVE = SynchedEntityData.defineId(Keeper.class, EntityDataSerializers.BYTE);
	/** How far into the move, in ticks. */
	private static final EntityDataAccessor<Integer> DATA_MOVE_TICKS = SynchedEntityData.defineId(Keeper.class, EntityDataSerializers.INT);
	/** Whether the move's clock stands still (in the air, waiting to land): the client holds the pose. */
	private static final EntityDataAccessor<Boolean> DATA_MOVE_HELD = SynchedEntityData.defineId(Keeper.class, EntityDataSerializers.BOOLEAN);
	/** Steps of the move per tick, for the client to play the clip at the speed the move runs. */
	private static final EntityDataAccessor<Float> DATA_MOVE_RATE = SynchedEntityData.defineId(Keeper.class, EntityDataSerializers.FLOAT);

	private final MoveSet set;
	protected final ServerBossEvent bar;
	protected final MoveRunner runner = new MoveRunner();
	/** Its mind for this fight: kept in memory only, never saved. */
	private final BossBrain brain;
	/** Where its room is: where it first stood since it was loaded. */
	protected @Nullable Vec3 home;
	/** Ticks left of plain walking the brain asked for. */
	private int walking;
	/** Whom the move in hand was aimed at when it began: a move does not change its mind halfway. */
	private @Nullable LivingEntity aimedAt;
	protected int staggered;
	/** Full heavy blows taken in a row, and how long until it has its feet under it again. */
	private int poise;
	private int poiseTimer;
	/** How fiercely it fights: as made, or Rust Anchor's (read from its world every tick). */
	private life.shizune.mistinn.hardship.Ferocity ferocity = life.shizune.mistinn.hardship.Ferocity.MADE;
	/** Met at 歷戰 ({@link #veteran}). */
	private boolean veteran;
	private final KeeperRest rest = new KeeperRest(this);

	protected Keeper(final EntityType<? extends Keeper> type, final Level level, final MoveSet set, final BossEvent.BossBarColor color) {
		super(type, level);
		this.set = set;
		this.brain = new BossBrain(set, new Planner(set, RandomSource.create()));
		this.bar = new ServerBossEvent(UUID.randomUUID(), Component.translatable(type.getDescriptionId()), color, BossEvent.BossBarOverlay.NOTCHED_10);
		this.setPersistenceRequired();
	}

	/** The name its messages go under: {@code message.mistinn.<key>.<what>}. */
	protected abstract String key();

	/** How far from the middle of its room its room reaches. */
	protected abstract int roomRadius();

	/** The phase of the fight, as its moves know it. */
	protected abstract String phase();

	/** Whether its second half has begun. */
	protected abstract boolean turned();

	/** Its room's own rules, each tick before it thinks (the dark, the mist): it may perform or stagger from here. */
	protected void roomRules(final ServerLevel level) {
	}

	/** The room whose way out the mist shuts while a hunter is in it with the keeper, or null when it stands in no such room. */
	protected MistWall.@Nullable Room sealedRoom(final ServerLevel level) {
		return null;
	}

	/** Thrown off balance, by whatever did it: what else its room does about that. */
	protected void staggeredBy(final ServerLevel level) {
	}

	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(0, new FloatGoal(this));
		// whom it goes after is the brain's to decide
		this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 16.0F));
	}

	@Override
	public boolean removeWhenFarAway(final double distance) {
		return false;
	}

	@Override
	protected void defineSynchedData(final SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(DATA_MOVE, (byte) 0);
		builder.define(DATA_MOVE_TICKS, 0);
		builder.define(DATA_MOVE_HELD, false);
		builder.define(DATA_MOVE_RATE, 1.0F);
	}

	/** Its room is where it first stood, and stays there through a save: a keeper reloaded mid-fight is still in its own room. */
	@Override
	protected void addAdditionalSaveData(final ValueOutput output) {
		super.addAdditionalSaveData(output);
		this.rest.save(output);
		if (this.home != null) {
			output.putDouble("KeeperHomeX", this.home.x);
			output.putDouble("KeeperHomeY", this.home.y);
			output.putDouble("KeeperHomeZ", this.home.z);
		}
	}

	@Override
	protected void readAdditionalSaveData(final ValueInput input) {
		super.readAdditionalSaveData(input);
		this.rest.load(input);
		double x = input.getDoubleOr("KeeperHomeX", Double.NaN);
		if (!Double.isNaN(x)) {
			this.leash(new Vec3(x, input.getDoubleOr("KeeperHomeY", 0.0), input.getDoubleOr("KeeperHomeZ", 0.0)), this.roomRadius() * Planner.ROOM_REACH);
		}
	}

	// ── State, for tests and the client ───────────────────────────

	/** Every move the keeper has. */
	public MoveSet moves() {
		return this.set;
	}

	/** The move the body is in, as the client sees it, or null when it only walks or stands. */
	public @Nullable BossMove currentMove() {
		int i = this.entityData.get(DATA_MOVE) - 1;
		return i >= 0 && i < this.set.size() ? this.set.byIndex(i) : null;
	}

	/** Ticks since the current move began. */
	public int moveTicks() {
		return this.entityData.get(DATA_MOVE_TICKS);
	}

	/** Whether the current move's clock stands still. */
	public boolean moveHeld() {
		return this.entityData.get(DATA_MOVE_HELD);
	}

	/** Steps of the current move per tick (1 as made; 0 while it stands still). */
	public float moveRate() {
		return this.entityData.get(DATA_MOVE_RATE);
	}

	/** Named on its bar as the one met at 歷戰, who remembers, and holding nothing back for long: its second half comes sooner. */
	public void veteran() {
		this.veteran = true;
		this.bar.setName(this.plainName());
	}

	/** The share of its health at which its second half begins (the lamp out, the bell cracked, the wheel broken). */
	protected float turnsAt() {
		return this.veteran ? VETERAN_TURN : 0.5F;
	}

	/** How fiercely it fights now, from its world's hardship. */
	public life.shizune.mistinn.hardship.Ferocity ferocity() {
		return this.ferocity;
	}

	protected void syncMove() {
		BossMove move = this.runner.current();
		this.entityData.set(DATA_MOVE, (byte) (move == null ? 0 : this.set.index(move.id()) + 1));
		this.entityData.set(DATA_MOVE_TICKS, this.runner.ticks());
		this.entityData.set(DATA_MOVE_HELD, this.runner.held());
		this.entityData.set(DATA_MOVE_RATE, this.runner.rate());
	}

	public boolean staggered() {
		return this.staggered > 0;
	}

	/** How many full heavy blows it has taken in a row, toward {@link #POISE_BREAK} (four in a Rust Anchor world). */
	public int poise() {
		return this.poise;
	}

	/** Its mind, for the game tests. */
	public BossBrain brain() {
		return this.brain;
	}

	/**
	 * A full heavy blow lands: its frame groans, and the third in a row, each within ten seconds of the last,
	 * throws it off balance. A keeper already off balance takes no count.
	 */
	public void takeHeavyBlow(final ServerLevel level) {
		if (this.staggered > 0 || this.isDeadOrDying()) {
			return;
		}
		this.poise++;
		this.poiseTimer = POISE_WINDOW;
		int needed = life.shizune.mistinn.team.PartyScale.poise(this.ferocity.poise(), life.shizune.mistinn.team.PartyScale.locked(this));
		if (this.poise >= needed) {
			this.poise = 0;
			this.poiseTimer = 0;
			this.stagger(level, "message.mistinn." + this.key() + ".stagger_blows");
			return;
		}
		level.playSound(null, this.blockPosition(), SoundEvents.CHAIN_BREAK, SoundSource.HOSTILE, 1.2F, 0.5F + 0.15F * this.poise);
	}

	// ── Every tick ────────────────────────────────────────────────

	@Override
	protected void customServerAiStep(final ServerLevel level) {
		super.customServerAiStep(level);
		// a Rust Anchor keeper sees sooner, thinks more often, holds longer and runs its moves faster
		this.ferocity = life.shizune.mistinn.hardship.Ferocity.of(level);
		int hunters = life.shizune.mistinn.team.PartyScale.locked(this);
		this.runner.tempo(this.ferocity.tell(), this.ferocity.swing(), this.ferocity.recover() * life.shizune.mistinn.team.PartyScale.recoverScale(hunters));
		this.brain.temper(this.ferocity, this.runner);
		this.bar.setProgress(this.getHealth() / this.getMaxHealth());
		this.updateBarViewers(level);
		MistWall.tick(this, level);
		this.rest.tick(level);
		this.roomRules(level);
		if (this.home == null) {
			this.home = this.position();
			// a dash may carry it into the corners of its room, not out of it
			this.runner.leash(this.home, this.roomRadius() * Planner.ROOM_REACH);
		}
		if (this.tickCount % 20 == 0) {
			this.keepToRoom(level, this.home);
		}
		this.brain.observe(level, this, this.home, this.roomRadius());
		UUID chosen = this.brain.target();
		Player hunter = chosen == null ? null : level.getPlayerByUUID(chosen);
		this.setTarget(hunter);
		LivingEntity target = hunter;
		if (target != null) {
			life.shizune.mistinn.team.PartyScale.engage(this, level, BAR_RANGE, life.shizune.mistinn.team.PartyScale.KEEPER_HP);
		}
		if (this.poiseTimer > 0 && --this.poiseTimer == 0) {
			this.poise = 0;
		}
		if (this.staggered > 0) {
			this.staggered--;
			this.getNavigation().stop();
			level.sendParticles(ParticleTypes.SMOKE, this.getX(), this.getEyeY() + 0.3, this.getZ(), 2, 0.2, 0.2, 0.2, 0.01);
			this.runner.tick(level, this, this.aimed());
			this.syncMove();
			return;
		}
		if (!this.runner.running()) {
			// nothing that hangs it in the air or hides it outlives the move that did it
			this.setNoGravity(false);
			this.setInvisible(false);
		}
		if (this.runner.running()) {
			this.getNavigation().stop();
			if (target != null) {
				this.getLookControl().setLookAt(target, 30.0F, 30.0F);
			}
			// a move in the window where it may hand over: the brain may chain the next one in
			BossBrain.Decision next = this.brain.decide(level, this, this.runner, this.phase());
			if (next != null && next.move() != Planner.WALK) {
				this.strike(next);
			}
			this.runner.tick(level, this, this.aimed());
			this.syncMove();
			return;
		}
		if (target == null || !target.isAlive()) {
			this.walking = 0;
			return;
		}
		this.getLookControl().setLookAt(target, 30.0F, 30.0F);
		if (this.walking > 0) {
			this.walking--;
			this.getNavigation().moveTo(target, this.ferocity.pursuit());
			return;
		}
		BossBrain.Decision decision = this.brain.decide(level, this, this.runner, this.phase());
		if (decision == null || decision.move() == Planner.WALK) {
			this.walking = decision == null ? 5 : decision.move().length();
			this.getNavigation().moveTo(target, this.ferocity.pursuit());
			return;
		}
		this.strike(decision);
	}

	/** Whether it turns to whom it strikes as a move begins; one that turns slowly does not. */
	protected boolean facesToStrike() {
		return true;
	}

	/** A move it has chosen: it turns to the hunter first, or it would strike the way it last walked. */
	private void strike(final BossBrain.Decision decision) {
		LivingEntity target = this.getTarget();
		if (target != null && this.facesToStrike() && this.distanceToSqr(target) > 0.01) {
			float yaw = (float) (Mth.atan2(target.getZ() - this.getZ(), target.getX() - this.getX()) * Mth.RAD_TO_DEG) - 90.0F;
			this.setYRot(yaw);
			this.setYBodyRot(yaw);
			this.setYHeadRot(yaw);
		}
		this.perform(decision.move().id(), decision.delay());
	}

	/** One that has gone over the edge of its room and down is back in the middle of it; its moves are kept to a room whose bounds are known. */
	private void keepToRoom(final ServerLevel level, final Vec3 home) {
		MistWall.Room room = this.sealedRoom(level);
		if (room != null) {
			this.runner.leash(home, Math.min(this.roomRadius() * Planner.ROOM_REACH, room.inside()));
		}
		if (this.isAlive() && this.getY() < home.y - FALLEN && !level.noCollision(this.getType().getSpawnAABB(home.x, home.y - 1.0, home.z))) {
			this.runner.stop();
			level.sendParticles(ParticleTypes.LARGE_SMOKE, this.getX(), this.getY() + 1.0, this.getZ(), 20, 0.4, 0.8, 0.4, 0.02);
			this.teleportTo(home.x, home.y, home.z);
			this.setDeltaMovement(Vec3.ZERO);
			this.resetFallDistance();
			level.sendParticles(ParticleTypes.LARGE_SMOKE, home.x, home.y + 1.0, home.z, 20, 0.4, 0.8, 0.4, 0.02);
		}
	}

	/** The move's target, while it is still there to be struck. */
	private @Nullable LivingEntity aimed() {
		LivingEntity target = this.aimedAt;
		return target != null && target.isAlive() && !target.isRemoved() && target.level() == this.level() ? target : null;
	}

	/** As if no hunter had been near for {@code seconds} past the minute it waits: for the game tests. */
	public void leftAlone(final ServerLevel level, final int seconds) {
		this.rest.close(level, seconds);
	}

	/** Whether a move is being run now. */
	protected boolean busy() {
		return this.runner.running();
	}

	/** Starts a move from its tell, dropping whatever ran before. Public so the game tests can call each one. */
	public void perform(final String id) {
		this.perform(id, 0);
	}

	/** Starts a move, holding its blow {@code delay} ticks at the end of the tell. */
	public void perform(final String id, final int delay) {
		BossMove move = this.set.get(id);
		// a move cut off (by a stagger, by the next move) leaves nothing behind: it is seen and it falls
		this.setInvisible(false);
		this.setNoGravity(false);
		this.runner.start(this, move);
		this.runner.delay(delay);
		this.getNavigation().stop();
		this.walking = 0;
		LivingEntity target = this.getTarget();
		this.aimedAt = target;
		this.brain.started(move, delay, target instanceof Player player ? player.getUUID() : null, this.position(), this.level().getGameTime());
		this.syncMove();
	}

	/** Makes the room round {@code centre} its own, wherever in it the keeper has been stood. */
	public void settle(final Vec3 centre) {
		this.leash(centre, this.roomRadius() * Planner.ROOM_REACH);
	}

	/** Keeps what its moves carry inside a room (the room it first stood in, unless told otherwise). */
	public void leash(final Vec3 centre, final double radius) {
		this.home = centre;
		this.runner.leash(centre, radius);
	}

	/** A dead keeper finishes nothing it began, and the mist lets the way down go. */
	@Override
	public void die(final DamageSource source) {
		if (this.level() instanceof ServerLevel level) {
			// the mist lets the way down go
			MistWall.fallen(this, level);
		}
		this.runner.stop();
		this.setNoGravity(false);
		this.setInvisible(false);
		this.syncMove();
		super.die(source);
	}

	/** Test hook: deals a move's blow at once, skipping the tell, on the part that move strikes. */
	public void strikeNow(final ServerLevel level, final ServerPlayer player, final String id) {
		BossMove.Strike strike = this.set.get(id).strikes().getFirst();
		MoveRunner.hit(level, this, player, strike.part(), strike.damage());
	}

	/** Thrown off balance: it reels for {@link #STAGGER_TICKS}, taking half again as much, and every hunter near is told. */
	protected void stagger(final ServerLevel level, final String message) {
		this.staggered = STAGGER_TICKS;
		this.staggeredBy(level);
		this.perform("stagger");
		level.playSound(null, this.blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.HOSTILE, 2.0F, 0.6F);
		for (ServerPlayer player : this.bar.getPlayers()) {
			player.sendSystemMessage(Component.translatable(message), true);
		}
	}

	@Override
	public boolean hurtServer(final ServerLevel level, final DamageSource source, final float damage) {
		return super.hurtServer(level, source, this.staggered > 0 ? damage * STAGGER_DAMAGE : damage);
	}

	// ── Spoils ────────────────────────────────────────────────────

	/**
	 * What it leaves behind: the Rust God's salt, one weapon for each hunter who fought it, its salt split among them
	 * ({@link Spoils}), now and then a piece of gear of the given tier or the next, and the memory of it for everyone near.
	 * After a practice fight there is nothing to carry away and nothing is remembered.
	 */
	public final void leave(final ServerLevel level, final DamageSource source, final Item weapon, final int salt, final String remembered,
		final int tier) {
		if (!DuelService.practice(level)) {
			this.spawnAtLocation(level, new ItemStack(MistinnItems.RUST_GOD_SALT));
			ServerPlayer killer = source.getEntity() instanceof ServerPlayer player ? player : this.getLastHurtByPlayer() instanceof ServerPlayer player ? player : null;
			int hunters = killer == null ? 1 : Spoils.split(killer, this, salt, BAR_RANGE).size();
			for (int i = 0; i < hunters; i++) {
				this.spawnAtLocation(level, new ItemStack(weapon));
			}
			for (ServerPlayer near : level.getPlayers(p -> p.isAlive() && p.distanceTo(this) <= BAR_RANGE)) {
				AchievementService.grant(near, remembered);
			}
			if (this.random.nextFloat() < GEAR) {
				// any line's: the standard issue, the light or the heavy
				List<Item> pool = MistinnItems.gearOfTier(tier + this.random.nextInt(2));
				this.spawnAtLocation(level, new ItemStack(pool.get(this.random.nextInt(pool.size()))));
			}
		}
		this.bar.removeAllPlayers();
	}

	// ── Health bar ────────────────────────────────────────────────

	/** What its health bar reads now. */
	public Component barName() {
		return this.bar.getName();
	}

	/** What its health bar last showed beside its name, so it is sent again only when it changes. */
	private @Nullable String shownKey;
	private int shownFilled = -1;
	private int shownOf = -1;

	/**
	 * Shows a count on its health bar after its name, a mark each of {@code of}, the first {@code filled} full ("◆◆◇"),
	 * through the language key {@code key} (name, marks); or its name alone when {@code key} is null. The thing a hunter
	 * fights by (the wheel's momentum, the bell's mist, the lamps lit in the dark) read off at a glance.
	 */
	protected void showOnBar(final @Nullable String key, final int filled, final int of) {
		if (java.util.Objects.equals(key, this.shownKey) && filled == this.shownFilled && of == this.shownOf) {
			return;
		}
		this.shownKey = key;
		this.shownFilled = filled;
		this.shownOf = of;
		Component name = this.plainName();
		this.bar.setName(key == null ? name
			: Component.translatable(key, name, "◆".repeat(Math.max(0, filled)) + "◇".repeat(Math.max(0, of - filled))));
	}

	/** What its bar calls it before any count: its name, and at 歷戰 that it is the one who remembers. */
	private Component plainName() {
		Component name = this.getType().getDescription();
		return this.veteran ? Component.translatable("duel.mistinn.veteran.name", name) : name;
	}

	/** The hunters who see its health bar. */
	protected List<ServerPlayer> watchers() {
		return List.copyOf(this.bar.getPlayers());
	}

	private void updateBarViewers(final ServerLevel level) {
		for (ServerPlayer player : List.copyOf(this.bar.getPlayers())) {
			if (!player.isAlive() || player.level() != level || player.distanceTo(this) > BAR_RANGE) {
				this.bar.removePlayer(player);
			}
		}
		for (ServerPlayer player : level.getPlayers(p -> p.isAlive() && p.distanceTo(this) <= BAR_RANGE)) {
			this.bar.addPlayer(player);
		}
	}

	@Override
	public void stopSeenByPlayer(final ServerPlayer player) {
		super.stopSeenByPlayer(player);
		this.bar.removePlayer(player);
	}

	@Override
	public void remove(final RemovalReason reason) {
		this.bar.removeAllPlayers();
		if (reason.shouldDestroy() && this.level() instanceof ServerLevel level) {
			// gone without a fight (a world turned peaceful): the way out is not left shut
			MistWall.fallen(this, level);
		}
		super.remove(reason);
	}
}
