package life.shizune.mistinn.client.skytow;

import java.util.HashMap;
import java.util.Map;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.client.anim.HeavyClient;
import life.shizune.mistinn.skytow.SilkArt;
import life.shizune.mistinn.skytow.SilkArts;
import life.shizune.mistinn.skytow.Skytow;
import life.shizune.mistinn.skytow.SkytowService;
import life.shizune.mistinn.weapon.HeavyNumbers;
import life.shizune.mistinn.weapon.HeavyService;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** The choice under a full charge, the key that takes it and the brief flight seen by everyone close by. */
public final class SilkClient {
	private static final Identifier FULL = Mistinn.id("hud/skytow_bug_full");
	private static final Identifier EMPTY = Mistinn.id("hud/skytow_bug_empty");
	private static final Map<Integer, Flight> FLIGHTS = new HashMap<>();

	/** A pair flies off the same clock, starting when the heavy blow is released. */
	record Flight(SilkArt art, long start) {
	}

	private SilkClient() {
	}

	static void register() {
		ClientPlayNetworking.registerGlobalReceiver(SilkArts.DrawPayload.TYPE, (payload, context) -> {
			Minecraft mc = context.client();
			if (mc.level != null && payload.art() >= 0 && payload.art() < SilkArt.values().length && mc.level.getEntity(payload.hunter()) != null) {
				SkytowClient.follow(mc.player);
				FLIGHTS.put(payload.hunter(), new Flight(SilkArt.values()[payload.art()], mc.level.getGameTime()));
			}
		});
	}

	static Map<Integer, Flight> flights() {
		return FLIGHTS;
	}

	static void tick(final LocalPlayer hunter) {
		if (!FLIGHTS.isEmpty()) {
			long now = hunter.level().getGameTime();
			FLIGHTS.values().removeIf(flight -> now - flight.start() >= flight.art().shape().strikeTicks());
		}
	}

	/** Only a full, standing charge changes the key. A refusal leaves the ordinary blow in the hunter's hands. */
	static boolean cast(final LocalPlayer hunter, final Skytow bugs) {
		SilkArt art = SilkArt.winding(hunter);
		if (art == null || hunter.getTicksUsingItem() < HeavyNumbers.chargeTicks(hunter, art.style()) || !ClientPlayNetworking.canSend(SilkArts.AskPayload.TYPE)) {
			return false;
		}
		if (bugs.ready() < art.bugs()) {
			hunter.sendOverlayMessage(Component.translatable("message.mistinn.silk.short", Component.translatable(art.key()), art.bugs()));
			return true;
		}
		if (!SilkArt.rested(hunter)) {
			hunter.sendOverlayMessage(Component.translatable("message.mistinn.no_stamina"));
			return true;
		}
		if (HeavyNumbers.refusal(hunter, hunter.getMainHandItem()) != HeavyService.Refusal.NONE) {
			return true;
		}
		ClientPlayNetworking.send(new SilkArts.AskPayload(art.ordinal()));
		HeavyClient.released(hunter, hunter.getTicksUsingItem());
		life.shizune.mistinn.client.anim.SpentUse.begin();
		hunter.stopUsingItem();
		hunter.getCooldowns().addCooldown(hunter.getMainHandItem(), art.shape().strikeTicks());
		FLIGHTS.put(hunter.getId(), new Flight(art, hunter.level().getGameTime()));
		return true;
	}

	/** Under the charge bar, the bound key, the stroke's name and the bugs it takes. */
	public static void offer(final GuiGraphicsExtractor g, final LocalPlayer hunter, final int y, final boolean full) {
		Skytow bugs = Skytow.of(hunter);
		if (bugs.held() == 0 || !SkytowService.free(hunter) || !SkytowService.handFree(hunter) || !ClientPlayNetworking.canSend(SilkArts.AskPayload.TYPE)) {
			return;
		}
		SilkArt art = SilkArt.winding(hunter);
		if (art == null) {
			return;
		}
		Minecraft mc = Minecraft.getInstance();
		boolean ready = full && hunter.getTicksUsingItem() >= HeavyNumbers.chargeTicks(hunter, art.style()) && bugs.ready() >= art.bugs()
			&& SilkArt.rested(hunter) && HeavyNumbers.refusal(hunter, hunter.getMainHandItem()) == HeavyService.Refusal.NONE;
		Component name = Component.translatable(art.key());
		Component text = ready ? Component.translatable("hud.mistinn.silk.offer", Component.keybind("key.mistinn.skytow"), name) : name;
		int width = mc.font.width(text);
		int x = (g.guiWidth() - width - 3 - 10 * art.bugs()) / 2;
		g.text(mc.font, text, x, y, ready ? 0xFFACF7E6 : 0xFFB4AC9D, true);
		for (int i = 0; i < art.bugs(); i++) {
			g.blitSprite(RenderPipelines.GUI_TEXTURED, i < bugs.ready() ? FULL : EMPTY, x + width + 3 + i * 10, y - 1, 9, 9);
		}
	}
}
