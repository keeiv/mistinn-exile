package life.shizune.mistinn.client.hunt;

import java.util.List;
import life.shizune.mistinn.client.forge.GoggleBenchScreen;
import life.shizune.mistinn.client.forge.CarbonFurnaceScreen;
import life.shizune.mistinn.forge.Liberation;
import life.shizune.mistinn.forge.MountedGoggles;
import life.shizune.mistinn.registry.HuntBlocks;
import life.shizune.mistinn.registry.HuntEntities;
import life.shizune.mistinn.registry.HuntItems;
import life.shizune.mistinn.hunt.BeastReach;
import life.shizune.mistinn.hunt.GreatBeast;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.event.client.player.ClientPreAttackCallback;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.HitResult;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import life.shizune.mistinn.hunt.BeastKind;
import life.shizune.mistinn.hunt.HuntBeast;
import life.shizune.mistinn.hunt.HuntKinds;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;

/** The great beasts' looks and their reach past their boxes, the carbon furnace's and goggle bench's screens, and what the new gear tells of itself. */
public final class HuntClient {
	private HuntClient() {
	}

	private static <T extends HuntBeast> void drawn(final EntityType<T> type, final BeastKind kind) {
		net.minecraft.client.renderer.entity.EntityRenderers.register(type, context -> GreatBeastRenderer.kind(context, kind));
	}

	public static void init() {
		ModelLayerRegistry.registerModelLayer(CinderbackModel.LAYER, CinderbackModel::createBodyLayer);
		ModelLayerRegistry.registerModelLayer(GrindmawModel.LAYER, GrindmawModel::createBodyLayer);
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
		ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> decorate(stack, lines));
		ClientPreAttackCallback.EVENT.register((client, player, clicks) -> {
			// a swing at a beast's tail or wing, past the box it stands in, still lands
			if (clicks <= 0 || client.hitResult != null && client.hitResult.getType() == HitResult.Type.ENTITY) {
				return false;
			}
			double within = player.entityInteractionRange();
			if (client.hitResult != null && client.hitResult.getType() == HitResult.Type.BLOCK) {
				within = Math.min(within, client.hitResult.getLocation().distanceTo(player.getEyePosition()));
			}
			GreatBeast beast = BeastReach.aimed(player, within);
			if (beast == null) {
				return false;
			}
			ClientPlayNetworking.send(new BeastReach.Payload(beast.getId()));
			player.swing(InteractionHand.MAIN_HAND, net.minecraft.world.item.component.SwingAnimation.DEFAULT, true);
			player.resetAttackStrengthTicker();
			return true;
		});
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
		if (!MountedGoggles.of(stack).isEmpty()) {
			lines.add(Component.translatable("tooltip.mistinn.mounted_goggles").withStyle(ChatFormatting.DARK_AQUA));
		}
	}
}
