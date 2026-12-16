package life.shizune.mistinn.test;

import life.shizune.mistinn.hunt.Elder;
import life.shizune.mistinn.hunt.Furfang;
import life.shizune.mistinn.hunt.HuntBeast;
import life.shizune.mistinn.hunt.HuntKinds;
import life.shizune.mistinn.hunt.Jointleg;
import life.shizune.mistinn.hunt.Leaper;
import life.shizune.mistinn.hunt.Longscale;
import life.shizune.mistinn.hunt.Shellback;
import life.shizune.mistinn.hunt.Swiftfang;
import life.shizune.mistinn.hunt.Wingclaw;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.cow.Cow;

/**
 * The great hunts' moves that need a quarry to show they work, one body at a time: a wingclaw's flight, a furfang's leap,
 * a swiftfang's gathered charge, a longscale's dive under the ground, a shellback's grip, a jointleg's spring, a leaper's
 * tongue and cloud, and an elder's second roar and fall from the sky. Run from the roster test, in its world.
 */
@SuppressWarnings("UnstableApiUsage")
final class HuntMoveChecks {
	private HuntMoveChecks() {
	}

	/** A scorchwing set on a cow beats up into the air, spits at it from there, and comes back down to the ground. */
	static void flight(final ClientGameTestContext context, final TestSingleplayerContext world) {
		HuntBeast[] beast = new HuntBeast[1];
		Cow[] cow = new Cow[1];
		double[] start = new double[1];
		double[] rose = new double[1];
		boolean[] landed = new boolean[1];
		world.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			ServerPlayer player = MistinnHuntRosterTest.player(server);
			beast[0] = (HuntBeast) HuntKinds.byId("scorchwing").type().create(level, EntitySpawnReason.EVENT);
			beast[0].snapTo(player.getX() + 30.0, player.getY(), player.getZ() + 20.0, 180.0F, 0.0F);
			level.addFreshEntity(beast[0]);
			cow[0] = EntityTypes.COW.create(level, EntitySpawnReason.EVENT);
			cow[0].snapTo(player.getX() + 30.0, player.getY(), player.getZ() + 2.0, 0.0F, 0.0F);
			cow[0].setNoAi(true);
			cow[0].getAttribute(Attributes.MAX_HEALTH).setBaseValue(2000.0);
			cow[0].setHealth(2000.0F);
			level.addFreshEntity(cow[0]);
			beast[0].setTarget(cow[0]);
			start[0] = beast[0].getY();
		});
		context.waitTicks(50);
		world.getServer().runOnServer(server -> beast[0].perform(Wingclaw.TAKEOFF));
		for (int i = 0; i < 60 && !landed[0]; i++) {
			context.waitTicks(5);
			world.getServer().runOnServer(server -> {
				rose[0] = Math.max(rose[0], beast[0].getY() - start[0]);
				landed[0] = rose[0] > 4.0 && beast[0].onGround() && !Wingclaw.aloft(beast[0].move());
			});
		}
		world.getServer().runOnServer(server -> {
			MistinnHuntRosterTest.check(rose[0] > 4.0, "the scorchwing beat up into the air: " + rose[0]);
			MistinnHuntRosterTest.check(landed[0], "and came back down to the ground");
			MistinnHuntRosterTest.check(beast[0].isAlive() && beast[0].getHealth() >= beast[0].getMaxHealth() - 1.0F, "unhurt by its own landing");
			MistinnHuntRosterTest.check(cow[0].getHealth() < 2000.0F, "and hurt the cow on the way: " + cow[0].getHealth());
			beast[0].discard();
			cow[0].discard();
		});
	}

	/** A frostmane leaps from well off and lands on a cow, hard enough to hurt it, and is none the worse for the fall. */
	static void leap(final ClientGameTestContext context, final TestSingleplayerContext world) {
		HuntBeast[] beast = new HuntBeast[1];
		Cow[] cow = new Cow[1];
		double[] start = new double[1];
		double[] rose = new double[1];
		world.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			ServerPlayer player = MistinnHuntRosterTest.player(server);
			beast[0] = (HuntBeast) HuntKinds.byId("frostmane").type().create(level, EntitySpawnReason.EVENT);
			beast[0].snapTo(player.getX() + 30.0, player.getY(), player.getZ() - 20.0, 0.0F, 0.0F);
			level.addFreshEntity(beast[0]);
			cow[0] = EntityTypes.COW.create(level, EntitySpawnReason.EVENT);
			cow[0].snapTo(player.getX() + 30.0, player.getY(), player.getZ() - 6.0, 0.0F, 0.0F);
			cow[0].setNoAi(true);
			cow[0].getAttribute(Attributes.MAX_HEALTH).setBaseValue(2000.0);
			cow[0].setHealth(2000.0F);
			level.addFreshEntity(cow[0]);
			beast[0].setTarget(cow[0]);
			start[0] = beast[0].getY();
		});
		context.waitTicks(2);
		world.getServer().runOnServer(server -> beast[0].perform(Furfang.LEAP));
		for (int i = 0; i < Furfang.LEAP_TIME; i++) {
			context.waitTicks(1);
			world.getServer().runOnServer(server -> rose[0] = Math.max(rose[0], beast[0].getY() - start[0]));
		}
		world.getServer().runOnServer(server -> {
			MistinnHuntRosterTest.check(rose[0] > 3.0, "the frostmane leapt high: " + rose[0]);
			MistinnHuntRosterTest.check(beast[0].distanceTo(cow[0]) < 6.0, "and came down by the cow: " + beast[0].distanceTo(cow[0]));
			MistinnHuntRosterTest.check(cow[0].getHealth() < 2000.0F, "and hurt it: " + cow[0].getHealth());
			MistinnHuntRosterTest.check(beast[0].getHealth() >= beast[0].getMaxHealth() - 1.0F, "unhurt by the fall");
			beast[0].discard();
			cow[0].discard();
		});
	}

	/** A stormhide gathers its element, runs charged, and its run of pounces reaches a cow well off and hurts it. */
	static void gather(final ClientGameTestContext context, final TestSingleplayerContext world) {
		Swiftfang[] beast = new Swiftfang[1];
		Cow[] cow = new Cow[1];
		double[] pace = new double[2];
		world.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			ServerPlayer player = MistinnHuntRosterTest.player(server);
			beast[0] = (Swiftfang) HuntKinds.byId("stormhide").type().create(level, EntitySpawnReason.EVENT);
			beast[0].snapTo(player.getX() - 30.0, player.getY(), player.getZ() + 20.0, 180.0F, 0.0F);
			level.addFreshEntity(beast[0]);
			cow[0] = EntityTypes.COW.create(level, EntitySpawnReason.EVENT);
			cow[0].snapTo(player.getX() - 30.0, player.getY(), player.getZ() + 8.0, 0.0F, 0.0F);
			cow[0].setNoAi(true);
			cow[0].getAttribute(Attributes.MAX_HEALTH).setBaseValue(2000.0);
			cow[0].setHealth(2000.0F);
			level.addFreshEntity(cow[0]);
			beast[0].setTarget(cow[0]);
			pace[0] = beast[0].getAttributeValue(Attributes.MOVEMENT_SPEED);
		});
		context.waitTicks(2);
		world.getServer().runOnServer(server -> beast[0].perform(Swiftfang.GATHER));
		context.waitTicks(Swiftfang.GATHER_TIME + 2);
		world.getServer().runOnServer(server -> {
			MistinnHuntRosterTest.check(beast[0].charged(), "the stormhide is charged once it has gathered");
			pace[1] = beast[0].getAttributeValue(Attributes.MOVEMENT_SPEED);
			MistinnHuntRosterTest.check(pace[1] > pace[0], "and runs faster for it: " + pace[0] + " to " + pace[1]);
			beast[0].perform(Swiftfang.POUNCE);
		});
		context.waitTicks(Swiftfang.timeOf(Swiftfang.POUNCE) + 4);
		world.getServer().runOnServer(server -> {
			MistinnHuntRosterTest.check(cow[0].getHealth() < 2000.0F, "its pounces reached the cow and hurt it: " + cow[0].getHealth());
			MistinnHuntRosterTest.check(beast[0].getHealth() >= beast[0].getMaxHealth() - 1.0F, "unhurt by its own leaps");
			beast[0].discard();
			cow[0].discard();
		});
	}

	/** A dunecoil dives, cannot be struck under the ground, swims to a cow well off and bursts up under it. */
	static void burrow(final ClientGameTestContext context, final TestSingleplayerContext world) {
		Longscale[] beast = new Longscale[1];
		Cow[] cow = new Cow[1];
		boolean[] shrugged = new boolean[1];
		world.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			ServerPlayer player = MistinnHuntRosterTest.player(server);
			beast[0] = (Longscale) HuntKinds.byId("dunecoil").type().create(level, EntitySpawnReason.EVENT);
			beast[0].snapTo(player.getX() - 30.0, player.getY(), player.getZ() - 24.0, 0.0F, 0.0F);
			level.addFreshEntity(beast[0]);
			cow[0] = EntityTypes.COW.create(level, EntitySpawnReason.EVENT);
			cow[0].snapTo(player.getX() - 30.0, player.getY(), player.getZ() - 6.0, 0.0F, 0.0F);
			cow[0].setNoAi(true);
			cow[0].getAttribute(Attributes.MAX_HEALTH).setBaseValue(2000.0);
			cow[0].setHealth(2000.0F);
			level.addFreshEntity(cow[0]);
			beast[0].setTarget(cow[0]);
		});
		context.waitTicks(2);
		world.getServer().runOnServer(server -> beast[0].perform(Longscale.BURROW));
		context.waitTicks(Longscale.BURROW_UNDER + 10);
		world.getServer().runOnServer(server -> {
			MistinnHuntRosterTest.check(beast[0].under(), "the dunecoil is under the ground");
			float before = beast[0].getHealth();
			beast[0].hurtServer(server.overworld(), server.overworld().damageSources().playerAttack(MistinnHuntRosterTest.player(server)), 50.0F);
			shrugged[0] = beast[0].getHealth() >= before;
		});
		context.waitTicks(Longscale.BURROW_UP - Longscale.BURROW_UNDER);
		world.getServer().runOnServer(server -> {
			MistinnHuntRosterTest.check(shrugged[0], "and no blow reached it there");
			MistinnHuntRosterTest.check(!beast[0].under(), "it has come up again");
			MistinnHuntRosterTest.check(beast[0].distanceTo(cow[0]) < 6.0, "under the cow: " + beast[0].distanceTo(cow[0]));
			MistinnHuntRosterTest.check(cow[0].getHealth() < 2000.0F, "and threw it: " + cow[0].getHealth());
			beast[0].discard();
			cow[0].discard();
		});
	}

	/** A greatpincer seizes a cow in its claw, holds it up off the ground, and flings it away hurt. */
	static void grab(final ClientGameTestContext context, final TestSingleplayerContext world) {
		Shellback[] beast = new Shellback[1];
		Cow[] cow = new Cow[1];
		boolean[] lifted = new boolean[1];
		double[] ground = new double[1];
		world.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			ServerPlayer player = MistinnHuntRosterTest.player(server);
			beast[0] = (Shellback) HuntKinds.byId("greatpincer").type().create(level, EntitySpawnReason.EVENT);
			beast[0].snapTo(player.getX() - 30.0, player.getY(), player.getZ() - 20.0, 0.0F, 0.0F);
			level.addFreshEntity(beast[0]);
			cow[0] = EntityTypes.COW.create(level, EntitySpawnReason.EVENT);
			cow[0].snapTo(player.getX() - 31.0, player.getY(), player.getZ() - 14.0, 0.0F, 0.0F);
			cow[0].setNoAi(true);
			cow[0].getAttribute(Attributes.MAX_HEALTH).setBaseValue(2000.0);
			cow[0].setHealth(2000.0F);
			level.addFreshEntity(cow[0]);
			ground[0] = cow[0].getY();
			beast[0].setTarget(cow[0]);
		});
		context.waitTicks(2);
		world.getServer().runOnServer(server -> beast[0].perform(Shellback.GRAB));
		context.waitTicks(Shellback.GRAB_AT + 10);
		world.getServer().runOnServer(server -> {
			MistinnHuntRosterTest.check(beast[0].held() == cow[0], "the greatpincer holds the cow in its claw");
			lifted[0] = cow[0].getY() > ground[0] + 1.5;
		});
		context.waitTicks(Shellback.GRAB_FLING - Shellback.GRAB_AT - 6);
		world.getServer().runOnServer(server -> {
			MistinnHuntRosterTest.check(lifted[0], "lifted off the ground");
			MistinnHuntRosterTest.check(beast[0].held() == null, "then let go");
			MistinnHuntRosterTest.check(cow[0].getHealth() < 2000.0F, "and hurt it: " + cow[0].getHealth());
			MistinnHuntRosterTest.check(cow[0].distanceTo(beast[0]) > 7.0, "flung away: " + cow[0].distanceTo(beast[0]));
			beast[0].discard();
			cow[0].discard();
		});
	}

	/** A scytheweaver springs at a cow well off, comes down beside it blades first, and hurts it. */
	static void pounce(final ClientGameTestContext context, final TestSingleplayerContext world) {
		Jointleg[] beast = new Jointleg[1];
		Cow[] cow = new Cow[1];
		world.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			ServerPlayer player = MistinnHuntRosterTest.player(server);
			beast[0] = (Jointleg) HuntKinds.byId("scytheweaver").type().create(level, EntitySpawnReason.EVENT);
			beast[0].snapTo(player.getX() - 30.0, player.getY(), player.getZ() - 24.0, 0.0F, 0.0F);
			level.addFreshEntity(beast[0]);
			cow[0] = EntityTypes.COW.create(level, EntitySpawnReason.EVENT);
			cow[0].snapTo(player.getX() - 30.0, player.getY(), player.getZ() - 4.0, 0.0F, 0.0F);
			cow[0].setNoAi(true);
			cow[0].getAttribute(Attributes.MAX_HEALTH).setBaseValue(2000.0);
			cow[0].setHealth(2000.0F);
			level.addFreshEntity(cow[0]);
			beast[0].setTarget(cow[0]);
		});
		context.waitTicks(2);
		world.getServer().runOnServer(server -> beast[0].perform(Jointleg.POUNCE));
		context.waitTicks(Jointleg.POUNCE_AT + Jointleg.POUNCE_FLIGHT + 8);
		world.getServer().runOnServer(server -> {
			MistinnHuntRosterTest.check(beast[0].distanceTo(cow[0]) < 8.0, "the scytheweaver came down by the cow: " + beast[0].distanceTo(cow[0]));
			MistinnHuntRosterTest.check(cow[0].getHealth() < 2000.0F, "and cut it: " + cow[0].getHealth());
			beast[0].discard();
			cow[0].discard();
		});
	}

	/**
	 * A drumbelly's tongue strikes a cow well off and drags it back toward the mouth; its spew leaves a cloud behind. The cow
	 * keeps its wits, since a mob without them is never moved by a push, but cannot walk.
	 */
	static void tongue(final ClientGameTestContext context, final TestSingleplayerContext world) {
		Leaper[] beast = new Leaper[1];
		Cow[] cow = new Cow[1];
		double[] before = new double[1];
		world.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			ServerPlayer player = MistinnHuntRosterTest.player(server);
			beast[0] = (Leaper) HuntKinds.byId("drumbelly").type().create(level, EntitySpawnReason.EVENT);
			beast[0].snapTo(player.getX() - 30.0, player.getY(), player.getZ() - 22.0, 0.0F, 0.0F);
			level.addFreshEntity(beast[0]);
			cow[0] = EntityTypes.COW.create(level, EntitySpawnReason.EVENT);
			cow[0].snapTo(player.getX() - 30.0, player.getY(), player.getZ() - 10.0, 0.0F, 0.0F);
			cow[0].getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.0);
			cow[0].getAttribute(Attributes.MAX_HEALTH).setBaseValue(2000.0);
			cow[0].setHealth(2000.0F);
			level.addFreshEntity(cow[0]);
			beast[0].setTarget(cow[0]);
		});
		context.waitTicks(2);
		world.getServer().runOnServer(server -> {
			before[0] = beast[0].distanceTo(cow[0]);
			beast[0].perform(Leaper.TONGUE);
		});
		context.waitTicks(Leaper.TONGUE_AT + 8);
		world.getServer().runOnServer(server -> {
			MistinnHuntRosterTest.check(cow[0].getHealth() < 2000.0F, "the drumbelly's tongue struck the cow: " + cow[0].getHealth());
			MistinnHuntRosterTest.check(beast[0].distanceTo(cow[0]) < before[0] - 2.0, "and dragged it in: " + before[0] + " to " + beast[0].distanceTo(cow[0]));
			beast[0].perform(Leaper.SPEW);
		});
		context.waitTicks(Leaper.SPEW_FROM + 8);
		world.getServer().runOnServer(server -> {
			MistinnHuntRosterTest.check(beast[0].clouds() > 0, "its spew left a cloud hanging");
			beast[0].discard();
			cow[0].discard();
		});
	}

	/**
	 * A mistcrown brought below half its strength roars again and brings the rain; then it climbs into the sky over a cow,
	 * and falls back to the ground beside it.
	 */
	static void elder(final ClientGameTestContext context, final TestSingleplayerContext world) {
		Elder[] beast = new Elder[1];
		Cow[] cow = new Cow[1];
		double[] ground = new double[1];
		world.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			ServerPlayer player = MistinnHuntRosterTest.player(server);
			level.getWeatherData().setRaining(false);
			beast[0] = (Elder) HuntKinds.byId("mistcrown").type().create(level, EntitySpawnReason.EVENT);
			beast[0].snapTo(player.getX() - 40.0, player.getY(), player.getZ() - 30.0, 0.0F, 0.0F);
			level.addFreshEntity(beast[0]);
			ground[0] = beast[0].getY();
			cow[0] = EntityTypes.COW.create(level, EntitySpawnReason.EVENT);
			cow[0].snapTo(player.getX() - 40.0, player.getY(), player.getZ() - 8.0, 0.0F, 0.0F);
			cow[0].setNoAi(true);
			cow[0].getAttribute(Attributes.MAX_HEALTH).setBaseValue(2000.0);
			cow[0].setHealth(2000.0F);
			level.addFreshEntity(cow[0]);
			beast[0].setTarget(cow[0]);
			beast[0].setHealth(beast[0].getMaxHealth() * 0.4F);
		});
		context.waitTicks(4);
		world.getServer().runOnServer(server -> {
			MistinnHuntRosterTest.check(beast[0].risen(), "the mistcrown has risen into its second part");
			MistinnHuntRosterTest.check(beast[0].move() == HuntBeast.ROAR, "with a roar: " + beast[0].move());
			MistinnHuntRosterTest.check(server.overworld().getWeatherData().isRaining(), "and the rain has come");
			beast[0].perform(Elder.SKYFALL);
		});
		context.waitTicks(Elder.SKYFALL_UP + 6);
		world.getServer().runOnServer(server -> {
			MistinnHuntRosterTest.check(beast[0].getY() > ground[0] + 8.0, "it has climbed into the sky: " + (beast[0].getY() - ground[0]));
		});
		context.waitTicks(Elder.SKYFALL_DIVE - Elder.SKYFALL_UP + 10);
		world.getServer().runOnServer(server -> {
			MistinnHuntRosterTest.check(beast[0].getY() < ground[0] + 1.0, "and fallen back to earth: " + (beast[0].getY() - ground[0]));
			MistinnHuntRosterTest.check(beast[0].distanceTo(cow[0]) < 10.0, "by the cow: " + beast[0].distanceTo(cow[0]));
			MistinnHuntRosterTest.check(cow[0].getHealth() < 2000.0F, "and struck it: " + cow[0].getHealth());
			server.overworld().getWeatherData().setRaining(false);
			beast[0].discard();
			cow[0].discard();
		});
	}
}
