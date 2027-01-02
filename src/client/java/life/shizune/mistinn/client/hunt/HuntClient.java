package life.shizune.mistinn.client.hunt;

import java.util.List;
import life.shizune.mistinn.client.forge.CarbonFurnaceScreen;
import life.shizune.mistinn.client.forge.GoggleBenchScreen;
import life.shizune.mistinn.client.move.RollClient;
import life.shizune.mistinn.forge.Liberation;
import life.shizune.mistinn.forge.MountedGoggles;
import life.shizune.mistinn.hunt.BeastKind;
import life.shizune.mistinn.hunt.BeastReach;
import life.shizune.mistinn.hunt.HuntBeast;
import life.shizune.mistinn.hunt.HuntKinds;
import life.shizune.mistinn.registry.HuntBlocks;
import life.shizune.mistinn.registry.HuntEntities;
import life.shizune.mistinn.registry.HuntItems;
import life.shizune.mistinn.stamina.RollService;
import life.shizune.mistinn.stamina.StaminaService;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.fabricmc.fabric.api.event.client.player.ClientPreAttackCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.HitResult;

/** The great beasts' looks and their reach past their boxes, the carbon furnace's and goggle bench's screens, and what the new gear tells of itself. */
public final class HuntClient {
	private static int reachedAt = -1;

	private HuntClient() {
	}

	private static <T extends HuntBeast> void drawn(final EntityType<T> type, final BeastKind kind) {
		net.minecraft.client.renderer.entity.EntityRenderers.register(type, context -> GreatBeastRenderer.kind(context, kind));
	}

	public static void init() {
		TracksClient.register();
		ModelLayerRegistry.registerModelLayer(CinderbackModel.LAYER, CinderbackModel::createBodyLayer);
		ModelLayerRegistry.registerModelLayer(GrindmawModel.LAYER, GrindmawModel::createBodyLayer);
		net.minecraft.client.renderer.entity.EntityRenderers.register(HuntEntities.THORNCROWN, life.shizune.mistinn.client.living.BodyRenderer::new);
		net.minecraft.client.renderer.entity.EntityRenderers.register(HuntEntities.THORN_STAKE, life.shizune.mistinn.client.living.BodyRenderer::new);
		net.minecraft.client.renderer.entity.EntityRenderers.register(HuntEntities.DAWNMANE, life.shizune.mistinn.client.living.BodyRenderer::new);
		net.minecraft.client.renderer.entity.EntityRenderers.register(HuntEntities.DAWN_PRINT, life.shizune.mistinn.client.living.BodyRenderer::new);
		net.minecraft.client.renderer.entity.EntityRenderers.register(HuntEntities.DAWN_SHADE, life.shizune.mistinn.client.living.BodyRenderer::new);
		net.minecraft.client.renderer.entity.EntityRenderers.register(HuntEntities.ROUGEVEIL, life.shizune.mistinn.client.living.BodyRenderer::new);
		net.minecraft.client.renderer.entity.EntityRenderers.register(HuntEntities.STARWAKE, life.shizune.mistinn.client.living.BodyRenderer::new);
		net.minecraft.client.renderer.entity.EntityRenderers.register(HuntEntities.ROUGE_HOLLOW, life.shizune.mistinn.client.living.BodyRenderer::new);
		net.minecraft.client.renderer.entity.EntityRenderers.register(HuntEntities.CINDERBACK, GreatBeastRenderer::cinderback);
		net.minecraft.client.renderer.entity.EntityRenderers.register(HuntEntities.GRINDMAW, GreatBeastRenderer::grindmaw);
		ModelLayerRegistry.registerModelLayer(HeavyfootModel.LAYER, HeavyfootModel::createBodyLayer);
		ModelLayerRegistry.registerModelLayer(WingclawModel.LAYER, WingclawModel::createBodyLayer);
		ModelLayerRegistry.registerModelLayer(FurfangModel.LAYER, FurfangModel::createBodyLayer);
		ModelLayerRegistry.registerModelLayer(SwiftfangModel.LAYER, SwiftfangModel::createBodyLayer);
		ModelLayerRegistry.registerModelLayer(LongscaleModel.LAYER, LongscaleModel::createBodyLayer);
		ModelLayerRegistry.registerModelLayer(ShellbackModel.LAYER, ShellbackModel::createBodyLayer);
		ModelLayerRegistry.registerModelLayer(JointlegModel.LAYER, JointlegModel::createBodyLayer);
		ModelLayerRegistry.registerModelLayer(LeaperModel.LAYER, LeaperModel::createBodyLayer);
		ModelLayerRegistry.registerModelLayer(ElderModel.LAYER, ElderModel::createBodyLayer);
		for (BeastKind kind : HuntKinds.all()) {
			drawn(kind.type(), kind);
		}
		net.minecraft.client.renderer.entity.EntityRenderers.register(HuntEntities.BOULDER, BoulderRenderer::new);
		// written out in full, as MistinnClient does, so the frostsilver build points it at its own registry
		net.minecraft.client.gui.screens.MenuScreens.register(HuntBlocks.CARBON_FURNACE_MENU, CarbonFurnaceScreen::new);
		net.minecraft.client.gui.screens.MenuScreens.register(HuntBlocks.GOGGLE_BENCH_MENU, GoggleBenchScreen::new);
		ClientPlayNetworking.registerGlobalReceiver(life.shizune.mistinn.hunt.Departure.OpenPayload.TYPE,
			(payload, context) -> context.client().gui.setScreen(new HuntersLedgerScreen(payload.ledger(), payload.week(), payload.lodge(), payload.letter())));
		ClientPlayNetworking.registerGlobalReceiver(life.shizune.mistinn.hunt.WakingBlow.Payload.TYPE, (payload, context) -> {
			// it goes through the whole beast and into the ground: felt under every hunter near, and the weapon that dealt it stays in
			net.minecraft.world.entity.Entity beast = context.player().level().getEntity(payload.beast());
			float far = beast == null ? 32.0F : beast.distanceTo(context.player());
			life.shizune.mistinn.client.anim.HitStop.deepen();
			life.shizune.mistinn.client.anim.CameraSwing.tremor(Math.max(0.0F, 0.85F - far / 32.0F));
		});
		ClientPlayNetworking.registerGlobalReceiver(life.shizune.mistinn.hunt.HuntChain.OfferPayload.TYPE,
			(payload, context) -> context.client().gui.setScreen(new ChainScreen(payload)));
		ClientPlayNetworking.registerGlobalReceiver(life.shizune.mistinn.awakening.Unbinding.OpenPayload.TYPE,
			(payload, context) -> context.client().gui.setScreen(new UnbindingScreen(payload.stand())));
		ClientPlayNetworking.registerGlobalReceiver(life.shizune.mistinn.work.WorkService.OpenPayload.TYPE,
			(payload, context) -> context.client().gui.setScreen(new life.shizune.mistinn.client.work.WorksPostScreen(payload.post())));
		ClientPlayNetworking.registerGlobalReceiver(life.shizune.mistinn.hunt.HuntPlaque.ReadPayload.TYPE,
			(payload, context) -> context.client().gui.setScreen(new HuntPlaqueScreen(payload.plaque())));
		net.minecraft.client.renderer.blockentity.BlockEntityRenderers.register(HuntBlocks.HUNT_PLAQUE_ENTITY, HuntPlaqueRenderer::new);
		ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> decorate(stack, lines));
		ClientPreAttackCallback.EVENT.register((client, player, clicks) -> {
			// a swing at a beast's tail or wing, past the box it stands in, still lands
			if (clicks <= 0 || client.hitResult != null && client.hitResult.getType() == HitResult.Type.ENTITY
				&& !(client.hitResult instanceof net.minecraft.world.phys.EntityHitResult met && met.getEntity() instanceof life.shizune.mistinn.comrade.Comrade)) {
				return false;
			}
			double within = player.entityInteractionRange();
			if (client.hitResult != null && client.hitResult.getType() == HitResult.Type.BLOCK) {
				within = Math.min(within, client.hitResult.getLocation().distanceTo(player.getEyePosition()));
			}
			BeastReach.Aim aim = BeastReach.aim(player, within);
			if (aim == null) {
				return false;
			}
			if (StaminaService.applies(player)) {
				if (RollClient.busy() || StaminaService.get(player) <= 0.0F) {
					// the ordinary swing says no to this, or keeps it for the end of the roll
					return false;
				}
				reachedAt = player.tickCount;
				ClientPlayNetworking.send(new RollService.SwingPayload());
			}
			ClientPlayNetworking.send(new BeastReach.Payload(aim.beast().getId(), aim.box()));
			player.swing(InteractionHand.MAIN_HAND, net.minecraft.world.item.component.SwingAnimation.DEFAULT, true);
			player.resetAttackStrengthTicker();
			return true;
		});
	}

	/** Whether this tick's swing was one at a part past the box, and has been paid for. */
	public static boolean paid(final Player player) {
		return reachedAt == player.tickCount;
	}

	/** Liberated gear names its potentials; a helmet with goggles lashed on says so. */
	private static void decorate(final ItemStack stack, final List<Component> lines) {
		if (Liberation.frost(stack)) {
			lines.add(Component.translatable("tooltip.mistinn.liberated_silver.burst", Liberation.BURST_EVERY).withStyle(ChatFormatting.AQUA));
		} else if (Liberation.weapon(stack)) {
			lines.add(Component.translatable("tooltip.mistinn.liberated.burst", Liberation.BURST_EVERY).withStyle(ChatFormatting.GOLD));
		} else if (HuntItems.LIBERATED_ARMOR.contains(stack.getItem())) {
			lines.add(Component.translatable("tooltip.mistinn.liberated.temper", Liberation.TEMPER_PIECES).withStyle(ChatFormatting.GOLD));
			lines.add(Component.translatable("tooltip.mistinn.liberated.unbowed").withStyle(ChatFormatting.GOLD));
		} else if (HuntItems.LIBERATED_SILVER_ARMOR.contains(stack.getItem())) {
			lines.add(Component.translatable("tooltip.mistinn.liberated_silver.temper", Liberation.TEMPER_PIECES).withStyle(ChatFormatting.AQUA));
			lines.add(Component.translatable("tooltip.mistinn.liberated.unbowed").withStyle(ChatFormatting.AQUA));
		}
		if (life.shizune.mistinn.hunt.WishPendant.is(stack)) {
			lines.add(Component.translatable("tooltip.mistinn.mellow_wish.left", life.shizune.mistinn.hunt.WishPendant.left(stack)).withStyle(ChatFormatting.AQUA));
		}
		life.shizune.mistinn.hunt.HuntPlaque plaque = stack.get(life.shizune.mistinn.registry.MistinnComponents.HUNT_PLAQUE);
		if (plaque != null) {
			lines.addAll(HuntPlaqueScreen.told(plaque));
		}
		java.util.List<life.shizune.mistinn.awakening.Trait> traits = life.shizune.mistinn.awakening.Awakening.traits(stack);
		if (!traits.isEmpty()) {
			lines.add(Component.translatable("tooltip.mistinn.unbinding", traits.size()).withStyle(ChatFormatting.GOLD));
			traits.forEach(trait -> lines.add(Component.literal("  ").append(trait.title()).withStyle(ChatFormatting.YELLOW)));
		}
		if (!MountedGoggles.of(stack).isEmpty()) {
			lines.add(Component.translatable("tooltip.mistinn.mounted_goggles").withStyle(ChatFormatting.DARK_AQUA));
		}
	}
}
