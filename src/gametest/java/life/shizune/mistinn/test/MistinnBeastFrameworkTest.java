package life.shizune.mistinn.test;

import java.util.Set;
import life.shizune.mistinn.hunt.BeastBlasts;
import life.shizune.mistinn.hunt.BeastElement;
import life.shizune.mistinn.hunt.BeastMark;
import life.shizune.mistinn.hunt.BeastPart;
import life.shizune.mistinn.hunt.BeastReach;
import life.shizune.mistinn.hunt.Cinderback;
import life.shizune.mistinn.hunt.HuntSpawns;
import life.shizune.mistinn.registry.HuntEntities;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * What every great beast shares: what each element leaves on whoever it catches, a scarred or mistbitten beast's
 * strength and name, a swing at a cinderback's tail from behind it landing though the tail is far outside its box, and
 * every kind having a rule for where it is met.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnBeastFrameworkTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("gamemode survival @a");
			world.getServer().runCommand("difficulty normal");
			world.getServer().runCommand("gamerule spawn_mobs false");
			world.getServer().runCommand("time set day");
			Cinderback[] beast = new Cinderback[1];
			Cow[] dummy = new Cow[1];
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				ServerPlayer player = player(server);
				player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 100000, 4, false, false));
				BlockPos ground = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, player.blockPosition().offset(0, 0, 12));
				beast[0] = HuntEntities.CINDERBACK.create(level, EntitySpawnReason.EVENT);
				beast[0].snapTo(ground.getX() + 0.5, ground.getY(), ground.getZ() + 0.5, 0.0F, 0.0F);
				beast[0].setNoAi(true);
				level.addFreshEntity(beast[0]);
				check(beast[0].mark() == BeastMark.NONE, "a beast made by hand has been through nothing");
				dummy[0] = EntityTypes.COW.create(level, EntitySpawnReason.EVENT);
				dummy[0].snapTo(player.getX() + 4.0, player.getY(), player.getZ(), 0.0F, 0.0F);
				dummy[0].setNoAi(true);
				dummy[0].getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000.0);
				dummy[0].setHealth(1000.0F);
				level.addFreshEntity(dummy[0]);
				elements(level, beast[0], dummy[0]);
			});
			context.waitTicks(BeastBlasts.FUSE + 5);
			world.getServer().runOnServer(server -> {
				check(!BeastBlasts.lit(dummy[0]), "the blast powder has gone off");
				check(dummy[0].getHealth() < 1000.0F, "and it hurt");
				marks(server.overworld(), beast[0]);
				reach(player(server), beast[0]);
				check(HuntSpawns.rules().stream().anyMatch(rule -> rule.type() == HuntEntities.CINDERBACK)
					&& HuntSpawns.rules().stream().anyMatch(rule -> rule.type() == HuntEntities.GRINDMAW), "every kind has a rule for where it is met");
				dummy[0].discard();
				beast[0].discard();
			});
		}
	}

	private static void elements(final ServerLevel level, final Cinderback beast, final Cow victim) {
		BeastElement.FIRE.afflict(level, victim, beast, 1.0F);
		check(victim.isOnFire(), "fire burns");
		victim.clearFire();
		BeastElement.ICE.afflict(level, victim, beast, 1.0F);
		check(victim.getTicksFrozen() > 0 && victim.hasEffect(MobEffects.SLOWNESS), "ice freezes and slows");
		victim.setTicksFrozen(0);
		victim.removeAllEffects();
		BeastElement.POISON.afflict(level, victim, beast, 1.0F);
		check(victim.hasEffect(MobEffects.POISON), "poison sickens");
		BeastElement.PARALYSIS.afflict(level, victim, beast, 1.0F);
		check(victim.getEffect(MobEffects.SLOWNESS).getAmplifier() >= 9, "paralysis locks the limbs");
		victim.removeAllEffects();
		BeastElement.SLEEP.afflict(level, victim, beast, 1.0F);
		check(victim.hasEffect(MobEffects.BLINDNESS), "sleep drags the eyes shut");
		victim.removeAllEffects();
		BeastElement.MIST.afflict(level, victim, beast, 1.0F);
		check(victim.hasEffect(MobEffects.BLINDNESS), "mist takes the sight");
		victim.removeAllEffects();
		BeastElement.WATER.afflict(level, victim, beast, 1.0F);
		check(victim.hasEffect(MobEffects.SLOWNESS), "water slows");
		victim.removeAllEffects();
		float before = victim.getHealth();
		BeastElement.THUNDER.afflict(level, victim, beast, 1.0F);
		check(victim.getHealth() < before, "thunder strikes");
		victim.removeAllEffects();
		victim.setHealth(1000.0F);
		BeastElement.BLAST.afflict(level, victim, beast, 1.0F);
		check(BeastBlasts.lit(victim), "blast powder clings, and sputters");
		check(BeastElement.FIRE.own(level.damageSources().onFire()) && !BeastElement.ICE.own(level.damageSources().onFire()),
			"a beast knows its own element");
	}

	private static void marks(final ServerLevel level, final Cinderback beast) {
		float plain = beast.getMaxHealth();
		beast.setMark(BeastMark.SCARRED);
		check(Math.abs(beast.getMaxHealth() - plain * 1.4F) < 1.0F, "a scarred one holds out longer: " + beast.getMaxHealth());
		check(beast.getDisplayName().getString().contains(beast.getType().getDescription().getString()), "and is named for its kind");
		check(!beast.getDisplayName().getString().equals(beast.getType().getDescription().getString()), "with its scars in its name");
		Cinderback other = HuntEntities.CINDERBACK.create(level, EntitySpawnReason.EVENT);
		other.setMark(BeastMark.MISTBITTEN);
		check(other.angry(), "a mistbitten one is always in a rage");
		check(other.getMaxHealth() > beast.getMaxHealth(), "and holds out longer still");
		other.discard();
	}

	/** Behind the cinderback, out of reach of its box, a swing at its tail still lands. */
	private static void reach(final ServerPlayer player, final Cinderback beast) {
		Vec3 tail = BeastPart.toWorld(beast, new Vec3(0.0, 1.5 * beast.size(), -3.8 * beast.size()));
		Vec3 stand = BeastPart.toWorld(beast, new Vec3(0.0, 0.0, -6.0 * beast.size()));
		player.teleportTo(player.level(), stand.x, stand.y, stand.z, Set.of(), 0.0F, 0.0F, true);
		Vec3 eye = player.getEyePosition();
		Vec3 to = tail.subtract(eye);
		player.setYRot((float) Math.toDegrees(Math.atan2(-to.x, to.z)));
		player.setXRot((float) -Math.toDegrees(Math.atan2(to.y, Math.hypot(to.x, to.z))));
		check(!player.isWithinEntityInteractionRange(beast.getBoundingBox(), 0.0), "the hunter stands past the reach of its box");
		check(BeastReach.aimed(player, player.entityInteractionRange()) == beast, "but looks straight at its tail, within reach");
		float before = beast.getHealth();
		player.resetAttackStrengthTicker();
		for (int i = 0; i < 40; i++) {
			player.tick();
		}
		BeastReach.reach(player, beast.getId(), -1);
		check(beast.getHealth() < before, "and the swing at the tail lands");
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError("failed: " + what);
		}
	}
}
