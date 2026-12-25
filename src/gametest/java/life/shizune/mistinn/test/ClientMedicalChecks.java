package life.shizune.mistinn.test;

import life.shizune.mistinn.body.Body;
import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.registry.MistinnAttachments;
import life.shizune.mistinn.registry.MistinnItems;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import static life.shizune.mistinn.test.MistinnClientGameTest.check;
import static life.shizune.mistinn.test.MistinnClientGameTest.heard;

/** The medical, wound and repair-recipe checks of the client game test. */
public final class ClientMedicalChecks {
	private ClientMedicalChecks() {
	}

	/**
	 * Repair kits mend by the rules (matched, above the kit's tier, tier VI), the injector mends
	 * over time, surgery brings back the head first, painkillers numb and make a roll cost the
	 * whole body, and switching slots breaks a use off. Uses are started with the real use key.
	 */
	static void medical(final ClientGameTestContext context, final TestSingleplayerContext world) {
		// every mod sound event is known to the sound manager, with its files listed (sounds.json in step with the code)
		context.runOnClient(mc -> {
			for (net.minecraft.resources.Identifier id : net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT.keySet()) {
				if (id.getNamespace().equals(life.shizune.mistinn.Mistinn.MOD_ID)) {
					net.minecraft.client.sounds.WeighedSoundEvents sounds = mc.getSoundManager().getSoundEvent(id);
					// music and the local duel and board stings have no position in the world
					boolean needsSubtitle = switch (id.getPath()) {
						case "ui.board.open", "ui.board.won", "ui.board.lost" -> false;
						default -> !id.getPath().startsWith("music.") && !id.getPath().startsWith("ui.duel.");
					};
					check(sounds != null && sounds.getWeight() > 0, "the sound " + id + " has files");
					check(!needsSubtitle || sounds.getSubtitle() != null, "the sound " + id + " has a subtitle");
				}
			}
		});
		// the rules in numbers
		life.shizune.mistinn.medical.RepairRules.Plan matched = life.shizune.mistinn.medical.RepairRules.plan(life.shizune.mistinn.tier.Tier.III, life.shizune.mistinn.tier.Tier.II, 400, 400);
		check(matched.ticks() == 100 && matched.restore() == 200 && matched.newMax() == 400 && !matched.poor(), "a kit on lower gear restores half in 5 s at no cost: " + matched);
		int[] poorTicks = {300, 200, 140};
		life.shizune.mistinn.tier.Tier[] kits = {life.shizune.mistinn.tier.Tier.III, life.shizune.mistinn.tier.Tier.IV, life.shizune.mistinn.tier.Tier.V};
		for (int i = 0; i < kits.length; i++) {
			life.shizune.mistinn.medical.RepairRules.Plan poor = life.shizune.mistinn.medical.RepairRules.plan(kits[i], life.shizune.mistinn.tier.Tier.VI, 940, 940);
			check(poor.poor() && poor.ticks() == poorTicks[i] && poor.newMax() == 846 && poor.restore() == 212, "a " + kits[i] + " kit on tier VI gear is slow, weak and wears it: " + poor);
		}
		life.shizune.mistinn.medical.RepairRules.Plan red = life.shizune.mistinn.medical.RepairRules.plan(life.shizune.mistinn.tier.Tier.VI, life.shizune.mistinn.tier.Tier.I, 200, 200);
		check(red.ticks() == 100 && red.newMax() == 190 && red.restore() == 190, "a red kit mends fully but always wears: " + red);
		life.shizune.mistinn.medical.RepairRules.Plan floor = life.shizune.mistinn.medical.RepairRules.plan(life.shizune.mistinn.tier.Tier.III, life.shizune.mistinn.tier.Tier.VI, 940, 290);
		check(floor.newMax() == 282, "wear stops at 30% of the original maximum: " + floor);

		// a matched repair, started with the use key; the HUD shows it
		world.getServer().runOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			BodyService.restoreAll(player);
			ItemStack armor = new ItemStack(MistinnItems.ARMORS.get(3));
			armor.setDamageValue(300);
			player.setItemSlot(EquipmentSlot.CHEST, armor);
		});
		world.getServer().runCommand("item replace entity @a weapon.mainhand with mistinn:armor_repair_kit_3");
		context.runOnClient(mc -> mc.player.snapTo(mc.player.getX(), mc.player.getY(), mc.player.getZ(), mc.player.getYRot(), -60.0F));
		context.waitTicks(5);
		context.runOnClient(mc -> life.shizune.mistinn.client.medical.TreatmentSounds.LOG.clear());
		context.getInput().pressKey(options -> options.keyUse);
		context.waitTicks(40);
		check(world.getServer().computeOnServer(server -> life.shizune.mistinn.medical.TreatmentService.active(server.getPlayerList().getPlayers().getFirst())), "the repair kit starts a timed use");
		heard(context, "the armour repair", "treatment.repair.open", "treatment.repair.plate", "treatment.repair.hammer");
		check(context.computeOnClient(mc -> life.shizune.mistinn.client.medical.TreatmentClient.busy()), "the client knows a use is running");
		context.takeScreenshot("treatment-hud");
		context.waitTicks(70);
		world.getServer().runOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			ItemStack armor = player.getItemBySlot(EquipmentSlot.CHEST);
			check(armor.getDamageValue() == 100 && armor.getMaxDamage() == 400, "a III kit mends III armour by half its maximum: " + armor.getDamageValue() + "/" + armor.getMaxDamage());
			check(player.getMainHandItem().isEmpty(), "the kit is spent");
			// above its tier: a V kit on VI armour is slower and wears the armour down
			ItemStack best = new ItemStack(MistinnItems.ARMORS.get(6));
			best.setDamageValue(500);
			player.setItemSlot(EquipmentSlot.CHEST, best);
		});
		world.getServer().runCommand("item replace entity @a weapon.mainhand with mistinn:armor_repair_kit_5");
		context.waitTicks(5);
		context.getInput().pressKey(options -> options.keyUse);
		context.waitTicks(110);
		check(world.getServer().computeOnServer(server -> life.shizune.mistinn.medical.TreatmentService.active(server.getPlayerList().getPlayers().getFirst())),
			"a repair above the kit's tier takes longer than 5 s");
		context.waitTicks(40);
		world.getServer().runOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			ItemStack armor = player.getItemBySlot(EquipmentSlot.CHEST);
			check(armor.getMaxDamage() == 846 && armor.getDamageValue() == 288, "a V kit on VI armour wears 10% off the maximum and restores a quarter: " + armor.getDamageValue() + "/"
				+ armor.getMaxDamage());
			check(armor.getOrDefault(life.shizune.mistinn.registry.MistinnComponents.REPAIR_WEAR, 0) == 94, "and the wear is kept on the item");
			// the red kit on a helmet: whole again, a little worn
			ItemStack helmet = new ItemStack(MistinnItems.HELMETS.get(6));
			helmet.setDamageValue(600);
			player.setItemSlot(EquipmentSlot.HEAD, helmet);
		});
		world.getServer().runCommand("item replace entity @a weapon.mainhand with mistinn:helmet_repair_kit_6");
		context.waitTicks(5);
		context.runOnClient(mc -> life.shizune.mistinn.client.medical.TreatmentSounds.LOG.clear());
		context.getInput().pressKey(options -> options.keyUse);
		context.waitTicks(110);
		heard(context, "the helmet repair", "treatment.repair.open", "treatment.repair.plate", "treatment.repair.strap");
		world.getServer().runOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			ItemStack helmet = player.getItemBySlot(EquipmentSlot.HEAD);
			check(helmet.getDamageValue() == 0 && helmet.getMaxDamage() == 608, "a VI kit mends fully but wears 5%: " + helmet.getDamageValue() + "/" + helmet.getMaxDamage());
			player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
			player.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
			BodyService.set(player, Body.FULL.with(BodyPart.TORSO, 10.0F));
		});

		// the injector: switching slots breaks the use off; a full use mends over time
		world.getServer().runCommand("item replace entity @a weapon.mainhand with mistinn:potent_injector 2");
		context.waitTicks(5);
		context.getInput().pressKey(options -> options.keyUse);
		context.waitTicks(10);
		int selected = context.computeOnClient(mc -> mc.player.getInventory().getSelectedSlot());
		context.runOnClient(mc -> mc.player.getInventory().setSelectedSlot((selected + 1) % 9));
		context.waitTicks(5);
		check(!world.getServer().computeOnServer(server -> life.shizune.mistinn.medical.TreatmentService.active(server.getPlayerList().getPlayers().getFirst())), "switching slots breaks the use off");
		heard(context, "the broken-off use", "treatment.interrupt");
		context.runOnClient(mc -> mc.player.getInventory().setSelectedSlot(selected));
		context.waitTicks(5);
		context.runOnClient(mc -> life.shizune.mistinn.client.medical.TreatmentSounds.LOG.clear());
		context.getInput().pressKey(options -> options.keyUse);
		context.waitTicks(life.shizune.mistinn.medical.InjectorItem.USE_TICKS + life.shizune.mistinn.medical.InjectorItem.HEAL_TICKS + 10);
		heard(context, "the injector", "treatment.inject.cap", "treatment.inject.stab", "treatment.inject.push", "treatment.inject.out");
		world.getServer().runOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			float torso = BodyService.get(player).get(BodyPart.TORSO);
			check(torso >= 69.0F && torso <= 72.0F, "the injector gives 60 back over time: torso " + torso);
			check(player.getMainHandItem().getCount() == 1, "one dose is spent");
			// surgery brings back the head first
			BodyService.set(player, Body.FULL.with(BodyPart.HEAD, 0.0F).with(BodyPart.LEFT_LEG, 0.0F));
		});
		world.getServer().runCommand("item replace entity @a weapon.mainhand with mistinn:surgery_kit");
		context.waitTicks(5);
		context.runOnClient(mc -> life.shizune.mistinn.client.medical.TreatmentSounds.LOG.clear());
		context.getInput().pressKey(options -> options.keyUse);
		context.waitTicks(life.shizune.mistinn.medical.SurgeryKitItem.USE_TICKS + 10);
		heard(context, "the surgery", "treatment.surgery.open", "treatment.surgery.clink", "treatment.surgery.cut", "treatment.surgery.stitch", "treatment.surgery.tear");
		world.getServer().runOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			Body body = BodyService.get(player);
			check(body.get(BodyPart.HEAD) >= life.shizune.mistinn.medical.SurgeryKitItem.REVIVE && body.destroyed(BodyPart.LEFT_LEG), "surgery brings the head back first: " + body);
			check(player.getMainHandItem().getDamageValue() == 1, "one of three operations is used");
			BodyService.set(player, Body.FULL.with(BodyPart.LEFT_LEG, 0.0F).with(BodyPart.RIGHT_LEG, 0.0F));
		});
		// painkillers: dead legs roll again, and the roll costs the whole body
		world.getServer().runCommand("item replace entity @a weapon.mainhand with mistinn:painkillers");
		context.waitTicks(5);
		context.runOnClient(mc -> life.shizune.mistinn.client.medical.TreatmentSounds.LOG.clear());
		context.getInput().pressKey(options -> options.keyUse);
		context.waitTicks(life.shizune.mistinn.medical.PainkillerItem.USE_TICKS + 10);
		heard(context, "the painkillers", "treatment.pills.cap", "treatment.pills.rattle", "treatment.pills.pour", "treatment.pills.swallow");
		world.getServer().runOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			check(life.shizune.mistinn.medical.TreatmentService.numb(player), "the painkillers numb");
			check(life.shizune.mistinn.stamina.RollService.kind(player) == life.shizune.mistinn.stamina.RollService.Kind.ROLL, "a numb hunter rolls on dead legs");
			check(player.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED).getModifier(life.shizune.mistinn.Mistinn.id("body_legs")) == null,
				"and is not slowed by them");
			life.shizune.mistinn.stamina.RollService.request(player, 0.0F);
		});
		context.waitTicks(life.shizune.mistinn.stamina.RollService.ROLL_LANDING + 3);
		world.getServer().runOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			Body body = BodyService.get(player);
			float each = life.shizune.mistinn.medical.TreatmentService.NUMB_STRAIN / 4.0F;
			for (BodyPart part : new BodyPart[] {BodyPart.HEAD, BodyPart.TORSO, BodyPart.LEFT_ARM, BodyPart.RIGHT_ARM}) {
				check(Math.abs(body.get(part) - (80.0F - each)) < 0.6F, "a numb roll on dead legs costs the whole body evenly: " + body);
			}
			player.removeAttached(MistinnAttachments.PAINKILLER);
			BodyService.restoreAll(player);
		});
		context.waitTicks(5);
		world.getServer().runCommand("item replace entity @a weapon.mainhand with minecraft:air");
		context.runOnClient(mc -> mc.player.snapTo(mc.player.getX(), mc.player.getY(), mc.player.getZ(), mc.player.getYRot(), 0.0F));
	}

	/**
	 * Bleeding drains a part until a tourniquet stops it; a tourniquet left on too long kills the
	 * part; a broken leg shortens the roll until a splint holds it, and again once the splint
	 * loosens; surgery deals with the worst first; bells preserve injuries; heavy falls
	 * break legs. The items are used with the real use key.
	 */
	static void wounds(final ClientGameTestContext context, final TestSingleplayerContext world) {
		world.getServer().runOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			BodyService.restoreAll(player);
			life.shizune.mistinn.body.WoundService.clearAll(player);
			life.shizune.mistinn.body.WoundService.set(player, life.shizune.mistinn.body.Wounds.NONE
				.with(BodyPart.TORSO, life.shizune.mistinn.body.Wounds.Wound.NONE.bleeding(true))
				.with(BodyPart.LEFT_LEG, life.shizune.mistinn.body.Wounds.Wound.NONE.fractured(true)));
		});
		context.waitTicks(41);
		world.getServer().runOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			float torso = BodyService.get(player).get(BodyPart.TORSO);
			check(torso <= BodyPart.MAX - 0.9F && torso >= BodyPart.MAX - 1.6F, "a bleeding torso loses half a point a second: " + torso);
			check(life.shizune.mistinn.stamina.RollService.kind(player) == life.shizune.mistinn.stamina.RollService.Kind.ROLL, "one broken leg still rolls");
			check(life.shizune.mistinn.stamina.RollService.legShare(player, life.shizune.mistinn.body.UsableBody.of(player)) < 0.51F, "but only on the other one");
			check(player.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED).getModifier(life.shizune.mistinn.Mistinn.id("body_legs")) != null,
				"and it slows like a dead leg");
		});
		context.runOnClient(mc -> mc.player.snapTo(mc.player.getX(), mc.player.getY(), mc.player.getZ(), mc.player.getYRot(), 30.0F));
		context.setScreen(() -> new net.minecraft.client.gui.screens.inventory.InventoryScreen(context.computeOnClient(mc -> mc.player)));
		context.waitTicks(10);
		context.takeScreenshot("wounds-panel");
		context.setScreen(() -> null);

		// the tourniquet stops the bleeding
		world.getServer().runCommand("item replace entity @a weapon.mainhand with mistinn:tourniquet");
		context.waitTicks(5);
		context.runOnClient(mc -> life.shizune.mistinn.client.medical.TreatmentSounds.LOG.clear());
		context.getInput().pressKey(options -> options.keyUse);
		context.waitTicks(life.shizune.mistinn.medical.TourniquetItem.USE_TICKS + 10);
		heard(context, "the tourniquet", "treatment.repair.strap");
		float[] tied = {0.0F};
		world.getServer().runOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			life.shizune.mistinn.body.Wounds.Wound wound = life.shizune.mistinn.body.WoundService.get(player).get(BodyPart.TORSO);
			check(wound.tied(), "the tourniquet is on the torso");
			check(player.getMainHandItem().isEmpty(), "the tourniquet is used up");
			tied[0] = BodyService.get(player).get(BodyPart.TORSO);
		});
		context.waitTicks(41);
		world.getServer().runOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			check(BodyService.get(player).get(BodyPart.TORSO) >= tied[0] - 0.01F, "no more blood is lost under the tourniquet");
			// left on too long: the part starts to die
			life.shizune.mistinn.body.Wounds wounds = life.shizune.mistinn.body.WoundService.get(player);
			long old = player.level().getGameTime() - life.shizune.mistinn.body.WoundService.TOURNIQUET_SAFE - 20;
			life.shizune.mistinn.body.WoundService.set(player, wounds.with(BodyPart.TORSO, wounds.get(BodyPart.TORSO).tourniquet(old)));
			tied[0] = BodyService.get(player).get(BodyPart.TORSO);
		});
		context.waitTicks(41);
		world.getServer().runOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			check(BodyService.get(player).get(BodyPart.TORSO) < tied[0] - 0.5F, "a tourniquet left on too long starves the part");
		});

		// the splint holds the leg: rolling again
		world.getServer().runCommand("item replace entity @a weapon.mainhand with mistinn:splint");
		context.waitTicks(5);
		context.getInput().pressKey(options -> options.keyUse);
		context.waitTicks(life.shizune.mistinn.medical.SplintItem.USE_TICKS + 10);
		world.getServer().runOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			check(life.shizune.mistinn.body.WoundService.get(player).get(BodyPart.LEFT_LEG).splinted(player.level().getGameTime()), "the leg is splinted");
			check(life.shizune.mistinn.stamina.RollService.kind(player) == life.shizune.mistinn.stamina.RollService.Kind.ROLL
				&& life.shizune.mistinn.stamina.RollService.legShare(player, life.shizune.mistinn.body.UsableBody.of(player)) > 0.9F, "a splinted leg rolls as a whole one");
			// the splint loosens: the bone is broken again
			life.shizune.mistinn.body.Wounds wounds = life.shizune.mistinn.body.WoundService.get(player);
			life.shizune.mistinn.body.WoundService.set(player, wounds.with(BodyPart.LEFT_LEG, wounds.get(BodyPart.LEFT_LEG).splint(player.level().getGameTime() - 1)));
		});
		context.waitTicks(21);
		world.getServer().runOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			check(life.shizune.mistinn.stamina.RollService.kind(player) == life.shizune.mistinn.stamina.RollService.Kind.ROLL
				&& life.shizune.mistinn.stamina.RollService.legShare(player, life.shizune.mistinn.body.UsableBody.of(player)) < 0.51F, "once the splint loosens, the short roll again");
		});
		context.runOnClient(mc -> mc.player.snapTo(mc.player.getX(), mc.player.getY(), mc.player.getZ(), mc.player.getYRot(), 0.0F));
		context.waitTicks(5);
		context.takeScreenshot("wounds-hud");

		// surgery: the broken leg before the tied torso
		world.getServer().runCommand("item replace entity @a weapon.mainhand with mistinn:surgery_kit");
		context.waitTicks(5);
		context.getInput().pressKey(options -> options.keyUse);
		context.waitTicks(life.shizune.mistinn.medical.SurgeryKitItem.USE_TICKS + 10);
		world.getServer().runOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			life.shizune.mistinn.body.Wounds wounds = life.shizune.mistinn.body.WoundService.get(player);
			check(!wounds.get(BodyPart.LEFT_LEG).fractured() && wounds.get(BodyPart.TORSO).tied(), "surgery sets the broken bone first: " + wounds);
			life.shizune.mistinn.body.WoundService.clearAll(player);
			player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY);
			// heavy falls break legs: within a few the bone goes
			boolean broke = false;
			for (int i = 0; i < 12 && !broke; i++) {
				BodyService.restoreAll(player);
				player.damageCooldownTime = 0;
				player.hurtServer(server.overworld(), player.damageSources().fall(), 10.0F);
				broke = life.shizune.mistinn.body.WoundService.get(player).get(BodyPart.LEFT_LEG).fractured()
					|| life.shizune.mistinn.body.WoundService.get(player).get(BodyPart.RIGHT_LEG).fractured();
			}
			check(broke, "a heavy fall breaks a leg sooner or later");
			BodyService.restoreAll(player);
			life.shizune.mistinn.body.WoundService.clearAll(player);
		});

		// the keeper's fight has its music, and its dark half its own
		world.getServer().runOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			life.shizune.mistinn.keeper.Snuffer keeper = life.shizune.mistinn.registry.MistinnEntities.SNUFFER.create(server.overworld(), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
			keeper.snapTo(player.getX() + 4.0, player.getY(), player.getZ(), 0.0F, 0.0F);
			keeper.setNoAi(true);
			server.overworld().addFreshEntity(keeper);
		});
		context.waitTicks(10);
		check(context.computeOnClient(mc -> life.shizune.mistinn.client.music.KeeperMusic.current() == life.shizune.mistinn.client.music.KeeperMusic.FIGHT),
			"near the keeper, the fight's music plays");
		check(context.computeOnClient(mc -> mc.getSituationalMusic() == life.shizune.mistinn.client.music.KeeperMusic.FIGHT), "and it is what the game wants to play");
		world.getServer().runOnServer(server -> server.overworld().getEntitiesOfClass(life.shizune.mistinn.keeper.Snuffer.class,
			server.getPlayerList().getPlayers().getFirst().getBoundingBox().inflate(10.0))
			.forEach(keeper -> keeper.setHealth(keeper.getMaxHealth() / 2.0F - 1.0F)));
		context.waitTicks(5);
		check(context.computeOnClient(mc -> life.shizune.mistinn.client.music.KeeperMusic.current() == life.shizune.mistinn.client.music.KeeperMusic.TURN),
			"the lights go out with the bell cue first");
		context.waitTicks(25);
		check(context.computeOnClient(mc -> life.shizune.mistinn.client.music.KeeperMusic.current() == life.shizune.mistinn.client.music.KeeperMusic.DARK), "below half, the dark half's music");
		world.getServer().runOnServer(server -> server.overworld().getEntitiesOfClass(life.shizune.mistinn.keeper.Snuffer.class,
			server.getPlayerList().getPlayers().getFirst().getBoundingBox().inflate(10.0))
			.forEach(net.minecraft.world.entity.Entity::discard));
		context.waitTicks(5);
		check(context.computeOnClient(mc -> life.shizune.mistinn.client.music.KeeperMusic.current() == null), "no keeper, no fight music");
	}

	/** Every medical item, piece of gear and weapon can be crafted (only the golden bell and the keeper's salt cannot). */
	static void recipes(final TestSingleplayerContext world) {
		world.getServer().runOnServer(server -> {
			java.util.Set<net.minecraft.world.item.Item> made = new java.util.HashSet<>();
			for (net.minecraft.world.item.crafting.RecipeHolder<?> holder : server.getRecipeManager().getRecipes()) {
				if (holder.id().identifier().getNamespace().equals(life.shizune.mistinn.Mistinn.MOD_ID)) {
					made.add(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(life.shizune.mistinn.Mistinn.id(holder.id().identifier().getPath().replace("_smithing", ""))));
				}
			}
			java.util.List<net.minecraft.world.item.Item> needed = new java.util.ArrayList<>();
			needed.addAll(java.util.List.of(MistinnItems.POTENT_INJECTOR, MistinnItems.SURGERY_KIT, MistinnItems.PAINKILLERS, MistinnItems.TOURNIQUET, MistinnItems.SPLINT,
				MistinnItems.ANCHOR_BLADE, MistinnItems.BELL_GREATSWORD, MistinnItems.MIST_SPEAR, MistinnItems.SALT_FANG));
			needed.addAll(MistinnItems.ARMOR_REPAIR_KITS);
			needed.addAll(MistinnItems.HELMET_REPAIR_KITS);
			needed.addAll(MistinnItems.HELMETS);
			needed.addAll(MistinnItems.MASKS);
			needed.addAll(MistinnItems.ARMORS);
			needed.addAll(MistinnItems.LEGGINGS);
			needed.addAll(MistinnItems.BOOTS);
			// the last of each is nobody's to make
			needed.addAll(MistinnItems.RIGS.subList(0, MistinnItems.RIGS.size() - 1));
			needed.addAll(MistinnItems.BACKPACKS.subList(0, MistinnItems.BACKPACKS.size() - 1));
			MistinnItems.WEAPONS.values().forEach(byMaterial -> byMaterial.forEach((material, weapon) -> {
				if (material.obtainable()) {
					needed.add(weapon);
				}
			}));
			java.util.List<String> missing = needed.stream().filter(item -> !made.contains(item)).map(item -> net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item).getPath()).toList();
			check(missing.isEmpty(), "every item has a recipe; missing " + missing);
		});
	}
}
