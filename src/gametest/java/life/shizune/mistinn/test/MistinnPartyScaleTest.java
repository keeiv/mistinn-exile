package life.shizune.mistinn.test;

import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.keeper.RustWheel;
import life.shizune.mistinn.registry.MistinnEntities;
import life.shizune.mistinn.shore.SaltCorpse;
import life.shizune.mistinn.team.DownService;
import life.shizune.mistinn.team.PartyScale;
import life.shizune.mistinn.terra.Siege;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.GameType;

/**
 * 同行: what a party of hunters changes. A boss's health grows with the hunters it is locked to and keeps the share it
 * had, the growth is saved with it, the lock only ever grows, and a hunter alone changes nothing. A hunter put down
 * again and again inside five minutes has less time each time, and the fourth blow kills.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnPartyScaleTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("gamerule spawn_mobs false");
			world.getServer().runCommand("difficulty normal");
			context.waitTicks(20);
			world.getServer().runOnServer(MistinnPartyScaleTest::numbers);
			world.getServer().runOnServer(MistinnPartyScaleTest::health);
			try {
				world.getServer().runOnServer(MistinnPartyScaleTest::strain);
			} finally {
				world.getServer().runOnServer(server -> DownService.standing = DownService.STANDING);
			}
		}
	}

	private static void numbers(final MinecraftServer server) {
		check(PartyScale.poise(4, 1) == 4, "alone, a keeper's poise is its own");
		check(PartyScale.poise(4, 3) == 7 && PartyScale.poise(4, 6) == 11, "it takes more heavy blows from a party: " + PartyScale.poise(4, 3) + ", " + PartyScale.poise(4, 6));
		check(PartyScale.recoverScale(3) == 1.0F && PartyScale.recoverScale(4) > 1.0F, "four or more, and it recovers faster");
		check(PartyScale.elderDrakes(1) == 2 && PartyScale.elderDrakes(3) == 3 && PartyScale.elderDrakes(6) == 4, "the elder calls two drakes, up to four for six hunters");
		check(PartyScale.tideCrowd(16, 1) == 16 && PartyScale.tideCrowd(16, 3) == 24 && PartyScale.tideCrowd(16, 6) == 36, "the tide's crowd widens by four a hunter");
		check(PartyScale.tideCrowd(38, 6) == 40, "and never past forty");
		check(Siege.drakes(1, 6) == 0 && Siege.drakes(3, 1) == 2 && Siege.drakes(3, 5) == 4, "a siege's first wave has no drakes whoever comes; later ones one more for every two hunters");
	}

	private static void health(final MinecraftServer server) {
		ServerLevel level = server.overworld();
		RustWheel wheel = MistinnEntities.RUST_WHEEL.create(level, EntitySpawnReason.COMMAND);
		PartyScale.lock(wheel, 6, PartyScale.KEEPER_HP);
		float six = (float) (RustWheel.MAX_HEALTH * (1.0 + PartyScale.KEEPER_HP * 5.0));
		check(six > 1024.0F && Math.abs(wheel.getMaxHealth() - six) < 0.1F && Math.abs(wheel.getHealth() - six) < 0.1F,
			"for six, the heaviest keeper has all its health, past where the game stops: " + wheel.getMaxHealth() + " of " + six);
		ServerPlayer player = player(server);
		SaltCorpse one = MistinnEntities.SALT_CORPSE.create(level, EntitySpawnReason.COMMAND);
		check(one != null, "a creature can be made");
		one.snapTo(player.getX() + 3.0, player.getY(), player.getZ(), 0.0F, 0.0F);
		level.addFreshEntity(one);
		float base = one.getMaxHealth();
		check(PartyScale.engage(one, level, 32.0, PartyScale.KEEPER_HP) == 1 && one.getMaxHealth() == base, "met by one hunter, it is as it was: " + one.getMaxHealth());

		PartyScale.lock(one, 3, PartyScale.KEEPER_HP);
		float three = (float) (base * (1.0 + PartyScale.KEEPER_HP * 2.0));
		check(Math.abs(one.getMaxHealth() - three) < 0.01F, "for three, its health grows by the share for two more: " + one.getMaxHealth());
		check(Math.abs(one.getHealth() - three) < 0.01F, "whole before, it is whole after: " + one.getHealth());
		AttributeInstance most = one.getAttribute(Attributes.MAX_HEALTH);
		check(most.getPermanentModifiers().stream().anyMatch(m -> m.id().equals(Mistinn.id("party_health"))),
			"the growth is saved with it, so a world opened again does not cut its health back");

		one.setHealth(one.getMaxHealth() / 2.0F);
		PartyScale.lock(one, 5, PartyScale.KEEPER_HP);
		float five = (float) (base * (1.0 + PartyScale.KEEPER_HP * 4.0));
		check(Math.abs(one.getMaxHealth() - five) < 0.01F, "two more come up: it grows again, once, not on top of the last: " + one.getMaxHealth());
		check(Math.abs(one.getHealth() - five / 2.0F) < 0.01F, "half spent before, half spent after: " + one.getHealth());

		// saved and read back, as a world closed and opened again does it: half of the grown health is more than a creature alone ever has
		check(one.getHealth() > base, "what it has left is more than its health alone: " + one.getHealth() + " over " + base);
		net.minecraft.world.level.storage.TagValueOutput out = net.minecraft.world.level.storage.TagValueOutput.createWithContext(
			net.minecraft.util.ProblemReporter.DISCARDING, level.registryAccess());
		one.saveWithoutId(out);
		SaltCorpse again = MistinnEntities.SALT_CORPSE.create(level, EntitySpawnReason.LOAD);
		again.load(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING, level.registryAccess(), out.buildResult()));
		check(Math.abs(again.getMaxHealth() - five) < 0.01F, "read back, it is as grown as it was: " + again.getMaxHealth());
		check(Math.abs(again.getHealth() - five / 2.0F) < 0.01F, "and has the health it had, not cut back to a creature's alone: " + again.getHealth());
		check(PartyScale.locked(again) == 5, "and is still locked to five");
		again.discard();

		// the one hunter here is fewer than it is locked to
		for (int i = 0; i < 21; i++) {
			one.tickCount++;
			check(PartyScale.engage(one, level, 32.0, PartyScale.KEEPER_HP) == 5, "a party that thins gets no lighter fight");
		}
		check(Math.abs(one.getMaxHealth() - five) < 0.01F, "its health stays grown: " + one.getMaxHealth());
		one.discard();

		var apostle = MistinnEntities.RUST_APOSTLE.create(level, EntitySpawnReason.COMMAND);
		check(apostle != null && PartyScale.engage(apostle, level, 32.0, PartyScale.KEEPER_HP) == 1 && !apostle.hasAttached(PartyScale.HUNTERS),
			"3412 is never scaled");
	}

	private static void strain(final MinecraftServer server) {
		ServerPlayer player = player(server);
		player.setGameMode(GameType.SURVIVAL);
		long now = player.level().getGameTime();
		DownService.standing = hunter -> 1;
		player.removeAttached(DownService.STRAIN);
		check(DownService.strainCount(player, now) == 0 && DownService.goesDown(player, null), "fresh, a hunter with a teammate near goes down");
		check(!DownService.fellKey(0).equals(DownService.fellKey(1)) && !DownService.fellKey(1).equals(DownService.fellKey(2)) && DownService.fellKey(2).equals(DownService.fellKey(3)),
			"the team is told which time it is: the first, the second, and the last");
		for (int times = 0; times < 3; times++) {
			check(net.minecraft.locale.Language.getInstance().has(DownService.fellKey(times)), "in words: " + DownService.fellKey(times));
		}

		DownService.knockDown(player);
		check(DownService.get(player).left() == DownService.BLEED_TICKS && DownService.strainCount(player, now) == 1, "the first time, a minute");
		DownService.revive(player, null);
		DownService.knockDown(player);
		check(DownService.get(player).left() == DownService.BLEED_SECOND, "the second inside five minutes, thirty-five seconds: " + DownService.get(player).left());
		DownService.revive(player, null);
		DownService.knockDown(player);
		check(DownService.get(player).left() == DownService.BLEED_THIRD, "the third, fifteen: " + DownService.get(player).left());
		DownService.revive(player, null);
		check(DownService.strainCount(player, now) == DownService.STRAIN_LIMIT && !DownService.goesDown(player, null), "the fourth blow kills: no one is put down a fourth time");

		player.setAttached(DownService.STRAIN, new DownService.Strain(DownService.STRAIN_LIMIT, now - DownService.STRAIN_WINDOW - 1L));
		check(DownService.strainCount(player, now) == 0 && DownService.goesDown(player, null), "five minutes on their feet, and it is forgotten");
		player.removeAttached(DownService.STRAIN);
		life.shizune.mistinn.body.BodyService.restoreAll(player);
		player.setGameMode(GameType.CREATIVE);
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError("failed: " + what);
		}
		System.out.println("[mistinn party scale] ok: " + what);
	}
}
