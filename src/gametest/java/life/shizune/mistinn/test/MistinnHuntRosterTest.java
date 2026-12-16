package life.shizune.mistinn.test;

import java.nio.file.Path;
import java.util.Set;
import life.shizune.mistinn.bestiary.Bestiary;
import life.shizune.mistinn.forge.CarbonFurnaceRecipes;
import life.shizune.mistinn.hunt.BeastKind;
import life.shizune.mistinn.hunt.BeastPart;
import life.shizune.mistinn.hunt.Boulder;
import life.shizune.mistinn.hunt.Furfang;
import life.shizune.mistinn.hunt.HuntBeast;
import life.shizune.mistinn.hunt.HuntKinds;
import life.shizune.mistinn.hunt.HuntSpawns;
import life.shizune.mistinn.hunt.Jointleg;
import life.shizune.mistinn.hunt.Leaper;
import life.shizune.mistinn.hunt.Longscale;
import life.shizune.mistinn.hunt.Shellback;
import life.shizune.mistinn.hunt.Swiftfang;
import life.shizune.mistinn.hunt.Wingclaw;
import life.shizune.mistinn.registry.HuntSounds;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.locale.Language;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * The great hunts' table, kind by kind: each is registered with its words, its drops, its place in the guide, its rule
 * for where it is met and its trophy's work in the furnace; each comes at its kind's strength and length. A rockjaw
 * set on a quarry roars and then hurts it; a thrown boulder bursts where it lands. Then each kind is photographed beside
 * a villager for its size, and the heavyfoot's moves at the moments they show most.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnHuntRosterTest implements FabricClientGameTest {
	private static final Path DIR = Path.of("hunt");
	/** A strip's frames: one every this many ticks, at most this many. */
	private static final int STEP = 3;
	private static final int STRIP = 12;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		context.runOnClient(client -> words());
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("gamemode creative @a");
			world.getServer().runCommand("difficulty normal");
			world.getServer().runCommand("gamerule spawn_mobs false");
			world.getServer().runCommand("gamerule advance_time false");
			world.getServer().runCommand("time set noon");
			world.getServer().runOnServer(server -> {
				arena(server);
				table(server);
			});
			fight(context, world);
			flight(context, world);
			leap(context, world);
			gather(context, world);
			burrow(context, world);
			grab(context, world);
			pounce(context, world);
			tongue(context, world);
			boulder(context, world);
			for (BeastKind kind : HuntKinds.all()) {
				photos(context, world, kind);
			}
		}
	}

	/** Every kind's words, in the language the client has. */
	private static void words() {
		Language words = Language.getInstance();
		for (BeastKind kind : HuntKinds.all()) {
			for (String key : new String[] {"entity.mistinn." + kind.id, "bestiary.mistinn." + kind.id + ".desc", "bestiary.mistinn." + kind.id + ".weak",
				"bestiary.mistinn." + kind.id + ".tell", "message.mistinn.hunt." + kind.id + "_near", "item.mistinn." + kind.hideId(),
				"item.mistinn." + kind.trophyId()}) {
				check(words.has(key), "words for " + key);
			}
			check(kind.gemItem() == null || words.has("item.mistinn." + kind.gemId()), "words for " + kind.gemId());
			for (String voice : HuntSounds.VOICES) {
				check(words.has("subtitles.mistinn.entity." + kind.skeleton + "." + voice), "a subtitle for the " + kind.skeleton + "'s " + voice);
			}
		}
		net.minecraft.server.packs.resources.ResourceManager resources = net.minecraft.client.Minecraft.getInstance().getResourceManager();
		for (BeastKind kind : HuntKinds.all()) {
			for (String path : new String[] {"textures/entity/hunt/" + kind.id + ".png", "textures/entity/hunt/" + kind.id + "_glow.png",
				"items/" + kind.hideId() + ".json", "items/" + kind.trophyId() + ".json"}) {
				check(resources.getResource(life.shizune.mistinn.Mistinn.id(path)).isPresent(), "a picture or model at " + path);
			}
			check(kind.gemItem() == null || resources.getResource(life.shizune.mistinn.Mistinn.id("items/" + kind.gemId() + ".json")).isPresent(),
				"a model for " + kind.gemId());
		}
		for (String part : new String[] {"head", "back", "tail", "legs"}) {
			check(words.has("hunt.mistinn.part." + part), "words for the " + part);
		}
	}

	/** A flat clear field to fight and photograph on. */
	private static void arena(final MinecraftServer server) {
		ServerPlayer player = player(server);
		int y = player.getBlockY();
		int x = player.getBlockX();
		int z = player.getBlockZ();
		for (int dx = -48; dx < 48; dx += 16) {
			for (int dz = -48; dz < 48; dz += 16) {
				server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(),
					String.format("fill %d %d %d %d %d %d air", x + dx, y, z + dz, x + dx + 15, y + 20, z + dz + 15));
				server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(),
					String.format("fill %d %d %d %d %d %d grass_block", x + dx, y - 1, z + dz, x + dx + 15, y - 1, z + dz + 15));
			}
		}
		server.overworld().setBlockAndUpdate(player.blockPosition().offset(30, 0, 0), Blocks.AIR.defaultBlockState());
	}

	/** What the table registers for each kind. */
	private static void table(final MinecraftServer server) {
		for (String biome : HuntKinds.MIST_BIOMES) {
			check(server.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.BIOME)
				.containsKey(life.shizune.mistinn.Mistinn.id(biome)), "the biome " + biome + " a kind is met in is there");
		}
		for (BeastKind kind : HuntKinds.all()) {
			check(HuntKinds.of(kind.type()) == kind, kind.id + " is found by its type");
			check(BuiltInRegistries.ENTITY_TYPE.getKey(kind.type()).getPath().equals(kind.id), kind.id + " is registered by its id");
			check(Bestiary.ENTRIES.stream().anyMatch(entry -> entry.type() == kind.type() && entry.great()), kind.id + " is in the guide");
			check(HuntSpawns.rules().stream().anyMatch(rule -> rule.type() == kind.type()), kind.id + " has a rule for where it is met");
			check(CarbonFurnaceRecipes.all().stream().anyMatch(recipe -> recipe.catalyst() == kind.trophyItem()), kind.id + "'s trophy works in the furnace");
			check(kind.gem() == (kind.gemItem() != null), kind.id + " leaves a gem only if it is rare or an elder");
		}
	}

	/** A scorchwing set on a cow beats up into the air, spits at it from there, and comes back down to the ground. */
	private static void flight(final ClientGameTestContext context, final TestSingleplayerContext world) {
		HuntBeast[] beast = new HuntBeast[1];
		Cow[] cow = new Cow[1];
		double[] start = new double[1];
		double[] rose = new double[1];
		boolean[] landed = new boolean[1];
		world.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			ServerPlayer player = player(server);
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
			check(rose[0] > 4.0, "the scorchwing beat up into the air: " + rose[0]);
			check(landed[0], "and came back down to the ground");
			check(beast[0].isAlive() && beast[0].getHealth() >= beast[0].getMaxHealth() - 1.0F, "unhurt by its own landing");
			check(cow[0].getHealth() < 2000.0F, "and hurt the cow on the way: " + cow[0].getHealth());
			beast[0].discard();
			cow[0].discard();
		});
	}

	/** A frostmane leaps from well off and lands on a cow, hard enough to hurt it, and is none the worse for the fall. */
	private static void leap(final ClientGameTestContext context, final TestSingleplayerContext world) {
		HuntBeast[] beast = new HuntBeast[1];
		Cow[] cow = new Cow[1];
		double[] start = new double[1];
		double[] rose = new double[1];
		world.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			ServerPlayer player = player(server);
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
			check(rose[0] > 3.0, "the frostmane leapt high: " + rose[0]);
			check(beast[0].distanceTo(cow[0]) < 6.0, "and came down by the cow: " + beast[0].distanceTo(cow[0]));
			check(cow[0].getHealth() < 2000.0F, "and hurt it: " + cow[0].getHealth());
			check(beast[0].getHealth() >= beast[0].getMaxHealth() - 1.0F, "unhurt by the fall");
			beast[0].discard();
			cow[0].discard();
		});
	}

	/** A stormhide gathers its element, runs charged, and its run of pounces reaches a cow well off and hurts it. */
	private static void gather(final ClientGameTestContext context, final TestSingleplayerContext world) {
		Swiftfang[] beast = new Swiftfang[1];
		Cow[] cow = new Cow[1];
		double[] pace = new double[2];
		world.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			ServerPlayer player = player(server);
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
			check(beast[0].charged(), "the stormhide is charged once it has gathered");
			pace[1] = beast[0].getAttributeValue(Attributes.MOVEMENT_SPEED);
			check(pace[1] > pace[0], "and runs faster for it: " + pace[0] + " to " + pace[1]);
			beast[0].perform(Swiftfang.POUNCE);
		});
		context.waitTicks(Swiftfang.timeOf(Swiftfang.POUNCE) + 4);
		world.getServer().runOnServer(server -> {
			check(cow[0].getHealth() < 2000.0F, "its pounces reached the cow and hurt it: " + cow[0].getHealth());
			check(beast[0].getHealth() >= beast[0].getMaxHealth() - 1.0F, "unhurt by its own leaps");
			beast[0].discard();
			cow[0].discard();
		});
	}

	/** A dunecoil dives, cannot be struck under the ground, swims to a cow well off and bursts up under it. */
	private static void burrow(final ClientGameTestContext context, final TestSingleplayerContext world) {
		Longscale[] beast = new Longscale[1];
		Cow[] cow = new Cow[1];
		boolean[] shrugged = new boolean[1];
		world.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			ServerPlayer player = player(server);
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
			check(beast[0].under(), "the dunecoil is under the ground");
			float before = beast[0].getHealth();
			beast[0].hurtServer(server.overworld(), server.overworld().damageSources().playerAttack(player(server)), 50.0F);
			shrugged[0] = beast[0].getHealth() >= before;
		});
		context.waitTicks(Longscale.BURROW_UP - Longscale.BURROW_UNDER);
		world.getServer().runOnServer(server -> {
			check(shrugged[0], "and no blow reached it there");
			check(!beast[0].under(), "it has come up again");
			check(beast[0].distanceTo(cow[0]) < 6.0, "under the cow: " + beast[0].distanceTo(cow[0]));
			check(cow[0].getHealth() < 2000.0F, "and threw it: " + cow[0].getHealth());
			beast[0].discard();
			cow[0].discard();
		});
	}

	/** A greatpincer seizes a cow in its claw, holds it up off the ground, and flings it away hurt. */
	private static void grab(final ClientGameTestContext context, final TestSingleplayerContext world) {
		Shellback[] beast = new Shellback[1];
		Cow[] cow = new Cow[1];
		boolean[] lifted = new boolean[1];
		double[] ground = new double[1];
		world.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			ServerPlayer player = player(server);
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
			check(beast[0].held() == cow[0], "the greatpincer holds the cow in its claw");
			lifted[0] = cow[0].getY() > ground[0] + 1.5;
		});
		context.waitTicks(Shellback.GRAB_FLING - Shellback.GRAB_AT - 6);
		world.getServer().runOnServer(server -> {
			check(lifted[0], "lifted off the ground");
			check(beast[0].held() == null, "then let go");
			check(cow[0].getHealth() < 2000.0F, "and hurt it: " + cow[0].getHealth());
			check(cow[0].distanceTo(beast[0]) > 7.0, "flung away: " + cow[0].distanceTo(beast[0]));
			beast[0].discard();
			cow[0].discard();
		});
	}

	/** A scytheweaver springs at a cow well off, comes down beside it blades first, and hurts it. */
	private static void pounce(final ClientGameTestContext context, final TestSingleplayerContext world) {
		Jointleg[] beast = new Jointleg[1];
		Cow[] cow = new Cow[1];
		world.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			ServerPlayer player = player(server);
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
			check(beast[0].distanceTo(cow[0]) < 8.0, "the scytheweaver came down by the cow: " + beast[0].distanceTo(cow[0]));
			check(cow[0].getHealth() < 2000.0F, "and cut it: " + cow[0].getHealth());
			beast[0].discard();
			cow[0].discard();
		});
	}

	/**
	 * A drumbelly's tongue strikes a cow well off and drags it back toward the mouth; its spew leaves a cloud behind. The cow
	 * keeps its wits, since a mob without them is never moved by a push, but cannot walk.
	 */
	private static void tongue(final ClientGameTestContext context, final TestSingleplayerContext world) {
		Leaper[] beast = new Leaper[1];
		Cow[] cow = new Cow[1];
		double[] before = new double[1];
		world.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			ServerPlayer player = player(server);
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
			check(cow[0].getHealth() < 2000.0F, "the drumbelly's tongue struck the cow: " + cow[0].getHealth());
			check(beast[0].distanceTo(cow[0]) < before[0] - 2.0, "and dragged it in: " + before[0] + " to " + beast[0].distanceTo(cow[0]));
			beast[0].perform(Leaper.SPEW);
		});
		context.waitTicks(Leaper.SPEW_FROM + 8);
		world.getServer().runOnServer(server -> {
			check(beast[0].clouds() > 0, "its spew left a cloud hanging");
			beast[0].discard();
			cow[0].discard();
		});
	}

	/** A rockjaw set on a cow roars, then hurts it. */
	private static void fight(final ClientGameTestContext context, final TestSingleplayerContext world) {
		HuntBeast[] beast = new HuntBeast[1];
		Cow[] cow = new Cow[1];
		boolean[] roared = new boolean[1];
		boolean[] stunned = new boolean[1];
		world.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			ServerPlayer player = player(server);
			BeastKind kind = HuntKinds.byId("rockjaw");
			beast[0] = (HuntBeast) kind.type().create(level, EntitySpawnReason.EVENT);
			beast[0].snapTo(player.getX() + 24.0, player.getY(), player.getZ(), 90.0F, 0.0F);
			level.addFreshEntity(beast[0]);
			check(Math.abs(beast[0].getMaxHealth() - kind.health()) < 1.0, "a rockjaw comes at its kind's strength");
			check(Math.abs(beast[0].measured() - kind.length()) < 0.5, "and its kind's length");
			cow[0] = EntityTypes.COW.create(level, EntitySpawnReason.EVENT);
			cow[0].snapTo(player.getX() + 12.0, player.getY(), player.getZ(), 0.0F, 0.0F);
			cow[0].setNoAi(true);
			cow[0].getAttribute(Attributes.MAX_HEALTH).setBaseValue(2000.0);
			cow[0].setHealth(2000.0F);
			level.addFreshEntity(cow[0]);
			beast[0].setTarget(cow[0]);
			// a hedge of leaves in its path to go through, and a stone wall past the cow to run into
			for (int dz = -3; dz <= 3; dz++) {
				for (int dy = 0; dy < 3; dy++) {
					level.setBlockAndUpdate(player.blockPosition().offset(18, dy, dz), Blocks.OAK_LEAVES.defaultBlockState()
						.setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true));
				}
				for (int dy = 0; dy < 8; dy++) {
					level.setBlockAndUpdate(player.blockPosition().offset(4, dy, dz), Blocks.STONE.defaultBlockState());
				}
			}
		});
		for (int i = 0; i < 30; i++) {
			context.waitTicks(10);
			world.getServer().runOnServer(server -> {
				roared[0] |= beast[0].move() == HuntBeast.ROAR;
				stunned[0] |= beast[0].move() == HuntBeast.STUNNED;
				if (beast[0].getTarget() != cow[0]) {
					beast[0].setTarget(cow[0]);
				}
			});
		}
		world.getServer().runOnServer(server -> {
			check(roared[0], "it roared on first seeing its quarry");
			check(cow[0].getHealth() < 2000.0F, "and then it hurt it: " + cow[0].getHealth());
			check(server.overworld().getBlockState(player(server).blockPosition().offset(18, 1, 0)).isAir(), "it went through the leaves in its way");
			check(stunned[0], "and ran into the wall, and was dazed");
			beast[0].discard();
			cow[0].discard();
		});
	}

	/** A boulder thrown at a cow bursts where it lands, and hurts it. */
	private static void boulder(final ClientGameTestContext context, final TestSingleplayerContext world) {
		HuntBeast[] beast = new HuntBeast[1];
		Cow[] cow = new Cow[1];
		world.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			ServerPlayer player = player(server);
			beast[0] = (HuntBeast) HuntKinds.byId("rockjaw").type().create(level, EntitySpawnReason.EVENT);
			beast[0].snapTo(player.getX() - 20.0, player.getY(), player.getZ(), 0.0F, 0.0F);
			beast[0].setNoAi(true);
			level.addFreshEntity(beast[0]);
			cow[0] = EntityTypes.COW.create(level, EntitySpawnReason.EVENT);
			cow[0].snapTo(player.getX() - 6.0, player.getY(), player.getZ() + 10.0, 0.0F, 0.0F);
			cow[0].setNoAi(true);
			cow[0].getAttribute(Attributes.MAX_HEALTH).setBaseValue(2000.0);
			cow[0].setHealth(2000.0F);
			level.addFreshEntity(cow[0]);
			check(Boulder.hurl(level, beast[0], beast[0].position().add(0.0, 6.0, 0.0), cow[0].position(), Blocks.COBBLED_DEEPSLATE.defaultBlockState(),
				2.4F, 20.0F, 3.5, 24) != null, "a boulder is thrown");
		});
		context.waitTicks(40);
		world.getServer().runOnServer(server -> {
			check(cow[0].getHealth() < 2000.0F, "the boulder burst on the cow: " + cow[0].getHealth());
			beast[0].discard();
			cow[0].discard();
		});
	}

	/** Each kind beside a villager, and its moves at the moments they show most. */
	private static void photos(final ClientGameTestContext context, final TestSingleplayerContext world, final BeastKind kind) {
		HuntBeast[] beast = new HuntBeast[1];
		Villager[] villager = new Villager[1];
		world.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			ServerPlayer player = player(server);
			beast[0] = (HuntBeast) kind.type().create(level, EntitySpawnReason.EVENT);
			beast[0].snapTo(player.getX() + 30.0, player.getY(), player.getZ(), 0.0F, 0.0F);
			beast[0].setNoAi(true);
			beast[0].setYHeadRot(0.0F);
			beast[0].yBodyRot = 0.0F;
			level.addFreshEntity(beast[0]);
			villager[0] = EntityTypes.VILLAGER.create(level, EntitySpawnReason.EVENT);
			villager[0].snapTo(beast[0].getX() + 4.5, beast[0].getY(), beast[0].getZ() + 6.0, 180.0F, 0.0F);
			villager[0].setNoAi(true);
			level.addFreshEntity(villager[0]);
		});
		shoot(context, world, beast[0], 18.0, 1.5, 0.0, kind.id + "_side");
		shoot(context, world, beast[0], 11.0, 0.2, 40.0, kind.id + "_low");
		if (kind.rank() == BeastKind.Rank.BASE) {
			// the ground shakes under a hunter near as it roars, though the client sees the roar a tick late
			world.getServer().runOnServer(server -> beast[0].perform(0));
			context.waitTicks(2);
			world.getServer().runOnServer(server -> beast[0].perform(HuntBeast.ROAR));
			context.waitTicks(2);
			check(context.computeOnClient(client -> life.shizune.mistinn.client.anim.CameraSwing.shaking()), "the ground shook as it roared");
		}
		for (int[] frame : beast[0].showing()) {
			world.getServer().runOnServer(server -> beast[0].perform(0));
			context.waitTicks(2);
			world.getServer().runOnServer(server -> beast[0].perform(frame[0]));
			context.waitTicks(frame[1] - 1);
			context.takeScreenshot(TestScreenshotOptions.of(kind.id + "_move" + frame[0] + "_t" + frame[1]).disableCounterPrefix().withDestinationDir(DIR));
		}
		if (kind.rank() == BeastKind.Rank.BASE) {
			// a strip of the heaviest moves, every third tick, to judge their weight and speed
			for (int move : beast[0].heaviest()) {
				world.getServer().runOnServer(server -> beast[0].perform(0));
				context.waitTicks(2);
				world.getServer().runOnServer(server -> beast[0].perform(move));
				for (int t = STEP; t <= Math.min(beast[0].lasting(move), STRIP * STEP); t += STEP) {
					context.waitTicks(STEP);
					context.takeScreenshot(TestScreenshotOptions.of(kind.id + "_strip" + move + "_" + t).disableCounterPrefix().withDestinationDir(DIR));
				}
			}
		}
		world.getServer().runOnServer(server -> {
			beast[0].discard();
			villager[0].discard();
		});
	}

	/** Stands the camera this far off the beast's right side (turned round by {@code around} degrees), at this height, and shoots. */
	private static void shoot(final ClientGameTestContext context, final TestSingleplayerContext world, final HuntBeast beast, final double far,
		final double high, final double around, final String name) {
		world.getServer().runOnServer(server -> {
			ServerPlayer player = player(server);
			Vec3 middle = beast.position().add(0.0, beast.getBbHeight() * 0.5, 0.0);
			double a = Math.toRadians(around);
			Vec3 side = BeastPart.toWorld(beast, new Vec3(-far * Math.cos(a), 0.0, far * Math.sin(a)));
			Vec3 from = new Vec3(side.x, beast.getY() + high, side.z);
			double dx = middle.x - from.x;
			double dz = middle.z - from.z;
			double dy = middle.y - (from.y + 1.62);
			player.getAbilities().flying = true;
			player.onUpdateAbilities();
			player.teleportTo(server.overworld(), from.x, from.y, from.z, Set.of(), (float) Math.toDegrees(Math.atan2(-dx, dz)),
				(float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz))), true);
		});
		context.waitTicks(20);
		context.takeScreenshot(TestScreenshotOptions.of(name).disableCounterPrefix().withDestinationDir(DIR));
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
