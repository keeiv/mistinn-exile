package life.shizune.mistinn.test;

import static life.shizune.mistinn.test.MistinnCombatTest.check;
import static life.shizune.mistinn.test.MistinnCombatTest.iron;
import static life.shizune.mistinn.test.MistinnCombatTest.player;

import java.util.Map;
import java.util.TreeMap;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.body.WoundService;
import life.shizune.mistinn.dragon.DragonPhase;
import life.shizune.mistinn.dragon.DragonQuarter;
import life.shizune.mistinn.dragon.DragonWatch;
import life.shizune.mistinn.dragon.WhiteDragon;
import life.shizune.mistinn.registry.DragonEntities;
import life.shizune.mistinn.stamina.StaminaService;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The white dragon's head, struck at with the hunter's own keys while it fights: whoever stands by it and swings at where it
 * is seen to be strikes the head, and not the air beside it or what lies behind.
 */
public final class MistinnDragonReachTest implements FabricClientGameTest {
	private static final int LASTS = 900;
	/** How near the skull's middle a hunter is who may well think they can reach it. */
	private static final double NEAR = 3.4;
	private static WhiteDragon dragon;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			for (String line : new String[] {"gamerule spawn_mobs false", "gamerule advance_time false", "gamerule advance_weather false", "gamemode spectator @a", "time set 5000",
				"tp @a 0.5 204.0 24.5 180 0"}) {
				world.getServer().runCommand(line);
			}
			context.waitTicks(120);
			for (int x = -48; x < 48; x += 24) {
				for (int z = -48; z < 48; z += 24) {
					world.getServer().runCommand("fill " + x + " 199 " + z + " " + (x + 23) + " 199 " + (z + 23) + " mistinn:salt_crust");
				}
			}
			world.getServer().runCommand("tp @a 0.5 200.0 24.5 180 0");
			world.getServer().runCommand("gamemode survival @a");
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				ServerPlayer hunter = player(server);
				hunter.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(iron(WeaponStyle.DRAW)));
				dragon = DragonEntities.WHITE_DRAGON.create(level, EntitySpawnReason.COMMAND);
				dragon.snapTo(0.5, 200.0, 0.5, 0.0F, 0.0F);
				level.addFreshEntity(dragon);
				DragonWatch.fights(dragon, DragonPhase.WHITE);
			});
			context.waitTicks(80);
			world.getServer().runOnServer(server -> {
				DragonWatch.hardens(dragon);
				DragonWatch.begins(dragon);
			});
			context.runOnClient(mc -> mc.mouseHandler.grabMouse());
			Told at = this.swings(context, world, false);
			Told level = this.swings(context, world, true);
			System.out.println("[mistinn reach] looking at it: " + at);
			System.out.println("[mistinn reach] looking level: " + level);
			check(at.swings() >= 15 && level.swings() >= 15, "there were swings enough by its head to tell: " + at.swings() + ", " + level.swings());
			check(at.share() > 0.9, "swung at where it is seen, the head is struck: " + at);
			check(level.share() > 0.75, "and looking level beside it: " + level);
		}
	}

	/** What came of so many swings by the head. */
	private record Told(Map<String, Integer> struck, int swings, double apart, double worst, int seen) {
		double share() {
			return this.swings == 0 ? 0.0 : this.struck.getOrDefault("head", 0) / (double) this.swings;
		}
	}

	private Told swings(final ClientGameTestContext context, final TestSingleplayerContext world, final boolean flat) {
		Map<String, Integer> struck = new TreeMap<>();
		int swings = 0;
		double apart = 0.0;
		double worst = 0.0;
		int seen = 0;
		int gone = 0;
		while (gone < LASTS) {
			world.getServer().runOnServer(server -> {
				ServerPlayer hunter = player(server);
				BodyService.restoreAll(hunter);
				WoundService.clearAll(hunter);
				hunter.setHealth(hunter.getMaxHealth());
				StaminaService.restore(hunter, 200.0F);
				dragon.setHealth(dragon.getMaxHealth());
			});
			double[] now = context.computeOnClient(mc -> goes(mc, flat));
			apart += now[1];
			worst = Math.max(worst, now[1]);
			seen++;
			if (now[0] > 0.0) {
				double[] before = world.getServer().computeOnServer(server -> DragonWatch.worn(dragon));
				context.runOnClient(mc -> KeyMapping.click(KeyMappingHelper.getBoundKeyOf(mc.options.keyAttack)));
				context.waitTicks(1);
				context.runOnClient(mc -> goes(mc, flat));
				context.waitTicks(3);
				double[] after = world.getServer().computeOnServer(server -> DragonWatch.worn(dragon));
				String what = "nothing";
				double most = 0.0;
				for (DragonQuarter quarter : DragonQuarter.values()) {
					if (after[quarter.ordinal()] - before[quarter.ordinal()] > most) {
						most = after[quarter.ordinal()] - before[quarter.ordinal()];
						what = quarter.id;
					}
				}
				struck.merge(what, 1, Integer::sum);
				swings++;
				gone += 5;
				continue;
			}
			context.waitTicks(1);
			gone++;
		}
		return new Told(struck, swings, apart / seen, worst, seen);
	}

	/** One tick of a hunter who keeps by the head and looks at it: whether they would swing now, and how far its box is from where it is drawn. */
	private static double[] goes(final Minecraft mc, final boolean flat) {
		WhiteDragon there = null;
		for (WhiteDragon each : mc.level.getEntitiesOfClass(WhiteDragon.class, new AABB(mc.player.blockPosition()).inflate(120.0))) {
			there = each;
		}
		Vec3 skull = DragonWatch.skull(there);
		Vec3 at = mc.player.position();
		Vec3 out = at.subtract(skull).multiply(1.0, 0.0, 1.0);
		Vec3 stands = skull.multiply(1.0, 0.0, 1.0).add(out.normalize().scale(2.4)).add(0.0, 200.0, 0.0);
		Vec3 step = stands.subtract(at).multiply(1.0, 0.0, 1.0);
		if (step.length() > 0.28) {
			step = step.normalize().scale(0.28);
		}
		mc.player.setPos(at.x + step.x, 200.0, at.z + step.z);
		mc.player.lookAt(EntityAnchorArgument.Anchor.EYES, skull);
		if (flat) {
			mc.player.setXRot(0.0F);
		}
		Vec3[] corners = there.hands().boxes().getFirst().corners();
		Vec3 box = corners[0].add(corners[7]).scale(0.5);
		boolean near = mc.player.getEyePosition().distanceTo(skull) < NEAR && mc.player.getAttackStrengthScale(0.0F) >= 1.0F;
		return new double[] {near ? 1.0 : 0.0, box.distanceTo(skull), skull.distanceTo(mc.player.getEyePosition())};
	}
}
