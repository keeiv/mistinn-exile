package life.shizune.mistinn.test;

import life.shizune.mistinn.body.Body;
import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.registry.MistinnItems;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import static life.shizune.mistinn.test.MistinnClientGameTest.check;
import static life.shizune.mistinn.test.ClientMedicalChecks.medical;
import static life.shizune.mistinn.test.ClientMedicalChecks.recipes;
import static life.shizune.mistinn.test.MistinnClientGameTest.returnToMission;
import static life.shizune.mistinn.test.ClientMedicalChecks.wounds;

/** The body, stamina and medical checks of the client game test. */
public final class ClientBodyChecks {
	private ClientBodyChecks() {
	}

	/** Body parts, stamina, rolls and dives, with the medical and repair checks between them. */
	static void run(final ClientGameTestContext context, final TestSingleplayerContext world) {
		// ── Body parts ──────────────────────────────────────────
		world.getServer().runOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			ServerLevel level = server.overworld();
			for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
				player.setItemSlot(slot, ItemStack.EMPTY);
			}
			check(BodyService.get(player).equals(Body.FULL), "a respawned hunter is whole");

			// a low blow from the side lands on a leg; leggings and boots soften it (a fall
			// bypasses armour in vanilla and still does)
			net.minecraft.core.Holder.Reference<net.minecraft.world.damagesource.DamageType> blow = level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.DAMAGE_TYPE)
				.getOrThrow(net.minecraft.world.damagesource.DamageTypes.MOB_ATTACK);
			player.snapTo(player.getX(), player.getY(), player.getZ(), 0.0F, 0.0F);
			Vec3 low = player.position().add(-2.0, 0.2, 0.0);
			player.hurtServer(level, new net.minecraft.world.damagesource.DamageSource(blow, low), 4.0F);
			float bare = BodyService.get(player).get(BodyPart.RIGHT_LEG);
			check(bare == 56.0F, "a low hit from the right takes 24 from the right leg: " + BodyService.get(player));
			BodyService.restoreAll(player);
			player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(MistinnItems.LEGGINGS.get(5)));
			player.setItemSlot(EquipmentSlot.FEET, new ItemStack(MistinnItems.BOOTS.get(5)));
			player.damageCooldownTime = 0;
			player.hurtServer(level, new net.minecraft.world.damagesource.DamageSource(blow, low), 4.0F);
			float guarded = BodyService.get(player).get(BodyPart.RIGHT_LEG);
			check(guarded > bare, "leggings and boots soften it: " + guarded + " against " + bare);
			check(player.getItemBySlot(EquipmentSlot.LEGS).getDamageValue() > 0, "and wear down");
			check(player.getItemBySlot(EquipmentSlot.CHEST).isEmpty() || player.getItemBySlot(EquipmentSlot.CHEST).getDamageValue() == 0, "a leg hit does not wear the body armour");
			player.setItemSlot(EquipmentSlot.LEGS, ItemStack.EMPTY);
			player.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
			BodyService.restoreAll(player);
			player.damageCooldownTime = 0;
			player.hurtServer(level, player.damageSources().fall(), 4.0F);
			Body body = BodyService.get(player);
			check(body.get(BodyPart.LEFT_LEG) == 68.0F && body.get(BodyPart.RIGHT_LEG) == 68.0F && body.get(BodyPart.TORSO) == 80.0F,
				"a fall lands on both legs, 4 x 6 split in two: " + body);
			check(player.getHealth() > 0.0F && player.getHealth() < player.getMaxHealth(), "vanilla health follows the parts");

			player.damageCooldownTime = 0;
			player.hurtServer(level, player.damageSources().drown(), 1.0F);
			check(BodyService.get(player).get(BodyPart.TORSO) == 74.0F, "drowning hurts the torso: " + BodyService.get(player));

			player.heal(2.0F);
			body = BodyService.get(player);
			check(body.total() == 6 * 80.0F - 24 - 6 + 12, "healing mends 2 x 6 points: " + body);
			check(body.get(BodyPart.LEFT_LEG) > 68.0F && body.get(BodyPart.RIGHT_LEG) > 68.0F, "most hurt parts mend first: " + body);

			double speed = player.getAttributeValue(Attributes.MOVEMENT_SPEED);
			BodyService.set(player, BodyService.get(player).with(BodyPart.LEFT_LEG, 0.0F));
			check(player.getAttributeValue(Attributes.MOVEMENT_SPEED) < speed * 0.8, "a destroyed leg slows the hunter");
			player.heal(20.0F);
			check(BodyService.get(player).destroyed(BodyPart.LEFT_LEG), "ordinary healing cannot bring a destroyed part back");

			// where hits land: high from the front is the face, from behind the crown
			player.snapTo(player.getX(), player.getY(), player.getZ(), 0.0F, 0.0F);
			Vec3 front = player.position().add(0, 0, 2);
			Vec3 behind = player.position().add(0, 0, -2);
			net.minecraft.util.RandomSource random = net.minecraft.util.RandomSource.create(1);
			check(BodyService.locate(player, 0.9, front, random).face(), "a high hit from the front is the face");
			check(!BodyService.locate(player, 0.9, behind, random).face(), "from behind it is the crown");
			check(BodyService.locate(player, 0.2, player.position().add(-2, 0, 0), random).part() == BodyPart.RIGHT_LEG, "a low hit from the right side is the right leg");

			// overflow: a destroyed torso passes drowning on to the rest
			BodyService.set(player, Body.FULL.with(BodyPart.TORSO, 0.0F).with(BodyPart.HEAD, 0.0F));
			player.damageCooldownTime = 0;
			player.hurtServer(level, player.damageSources().drown(), 100.0F);
			check(player.isDeadOrDying(), "a third destroyed part kills: " + BodyService.get(player));
		});
		context.waitForScreen(DeathScreen.class);
		context.waitTicks(110);
		returnToMission(context);
		context.waitTicks(20);
		world.getServer().runOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			check(BodyService.get(player).equals(Body.FULL), "whole again after respawning");
			BodyService.set(player, Body.FULL.with(BodyPart.HEAD, 0.0F).with(BodyPart.LEFT_ARM, 30.0F).with(BodyPart.RIGHT_LEG, 12.0F));
		});
		context.waitTicks(5);
		context.takeScreenshot("body-hud");

		// ── Stamina, rolls and dives ────────────────────────────
		world.getServer().runOnServer(server -> BodyService.restoreAll(server.getPlayerList().getPlayers().getFirst()));
		context.waitTicks(80);
		check(context.computeOnClient(mc -> life.shizune.mistinn.stamina.StaminaService.get(mc.player)) == life.shizune.mistinn.stamina.StaminaService.MAX, "a rested hunter has full stamina");
		// a real roll from the key
		context.getInput().pressKey(options -> java.util.Arrays.stream(options.keyMappings).filter(k -> k.getName().equals("key.mistinn.roll")).findFirst().orElseThrow());
		context.waitTicks(2);
		world.getServer().runOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			float stamina = life.shizune.mistinn.stamina.StaminaService.get(player);
			check(stamina <= life.shizune.mistinn.stamina.StaminaService.MAX - life.shizune.mistinn.stamina.StaminaService.ROLL + 0.01F, "a roll costs stamina, left " + stamina);
			check(life.shizune.mistinn.stamina.RollService.dodging(player), "and blows pass through mid-roll");
			player.damageCooldownTime = 0;
			player.hurtServer(server.overworld(), player.damageSources().generic(), 4.0F);
			check(BodyService.get(player).equals(Body.FULL), "a hit during the roll does nothing: " + BodyService.get(player));
		});
		context.waitTicks(15);
		world.getServer().runOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			check(!life.shizune.mistinn.stamina.RollService.dodging(player), "the dodge ends with the roll");
			// both legs gone: no roll, only the dive, and its landing falls on the upper body
			BodyService.set(player, Body.FULL.with(BodyPart.LEFT_LEG, 0.0F).with(BodyPart.RIGHT_LEG, 0.0F));
		});
		context.waitTicks(60);
		world.getServer().runOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			float before = life.shizune.mistinn.stamina.StaminaService.get(player);
			life.shizune.mistinn.stamina.RollService.request(player, 0.0F);
			check(Math.abs(before - life.shizune.mistinn.stamina.StaminaService.get(player) - life.shizune.mistinn.stamina.StaminaService.DIVE) < 0.01F, "a dive costs more stamina than a roll");
			check(!life.shizune.mistinn.stamina.RollService.dodging(player), "and dodges nothing");
		});
		context.waitTicks(12);
		world.getServer().runOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			Body body = BodyService.get(player);
			float each = life.shizune.mistinn.stamina.RollService.DIVE_IMPACT / 4.0F;
			for (BodyPart part : new BodyPart[] {BodyPart.HEAD, BodyPart.TORSO, BodyPart.LEFT_ARM, BodyPart.RIGHT_ARM}) {
				check(Math.abs(body.get(part) - (80.0F - each)) < 0.6F, "the landing is shared over the upper body: " + body);
			}
			check(body.destroyed(BodyPart.LEFT_LEG) && body.destroyed(BodyPart.RIGHT_LEG), "the dead legs take none of it");
			BodyService.restoreAll(player);
		});
		// ── Medical and repair: timed uses, their HUD, the repair rules ──
		medical(context, world);
		wounds(context, world);
		recipes(world);

		// a real swing, even at nothing, is paid for
		context.waitTicks(80);
		world.getServer().runCommand("item replace entity @a weapon.mainhand with mistinn:iron_hammer");
		context.runOnClient(mc -> mc.player.snapTo(mc.player.getX(), mc.player.getY(), mc.player.getZ(), mc.player.getYRot(), -80.0F));
		context.waitTicks(5);
		float rested = context.computeOnClient(mc -> life.shizune.mistinn.stamina.StaminaService.get(mc.player));
		context.getInput().pressKey(options -> options.keyAttack);
		context.waitTicks(3);
		float swung = world.getServer().computeOnServer(server -> life.shizune.mistinn.stamina.StaminaService.get(server.getPlayerList().getPlayers().getFirst()));
		check(rested - swung >= 19.9F, "a hammer swing at the sky costs 20 stamina, it cost " + (rested - swung));

		// after rolling, dying and coming back (a new player entity), a roll still costs stamina
		world.getServer().runCommand("kill @a");
		context.waitForScreen(DeathScreen.class);
		context.waitTicks(110);
		returnToMission(context);
		context.waitTicks(80);
		context.getInput().pressKey(options -> java.util.Arrays.stream(options.keyMappings).filter(k -> k.getName().equals("key.mistinn.roll")).findFirst().orElseThrow());
		context.waitTicks(2);
		world.getServer().runOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			check(life.shizune.mistinn.stamina.StaminaService.get(player) < life.shizune.mistinn.stamina.StaminaService.MAX - 1.0F, "a roll after respawning costs stamina, left "
				+ life.shizune.mistinn.stamina.StaminaService.get(player));
			check(life.shizune.mistinn.stamina.RollService.dodging(player), "and still dodges");
		});
		context.waitTicks(20);
		world.getServer().runOnServer(server -> BodyService.restoreAll(server.getPlayerList().getPlayers().getFirst()));
	}
}
