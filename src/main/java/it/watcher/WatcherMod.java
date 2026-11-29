package it.watcher;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Util;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;

public class WatcherMod implements ClientModInitializer {
	private static final long ALERT_MS = 10_000;
	private static final Path CONFIG = FabricLoader.getInstance().getConfigDir().resolve("playerwatcher.txt");

	private static final KeyMapping.Category CATEGORY =
			KeyMapping.Category.register(Identifier.fromNamespaceAndPath("playerwatcher", "main"));
	private static KeyMapping openKey;

	private static String target = "";
	private static Set<String> known = new HashSet<>();
	private static boolean initialized = false;

	private static Identifier alertTexture;
	private static String alertName;
	private static long alertStart = -1;

	@Override
	public void onInitializeClient() {
		try {
			if (Files.exists(CONFIG)) target = Files.readString(CONFIG).trim();
		} catch (Exception ignored) {}

		openKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
				"key.playerwatcher.open", InputConstants.Type.KEYSYM, InputConstants.KEY_J, CATEGORY));

		ClientTickEvents.END_CLIENT_TICK.register(WatcherMod::tick);
		HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT,
				Identifier.fromNamespaceAndPath("playerwatcher", "alert"), WatcherMod::extract);
	}

	public static String getTarget() {
		return target;
	}

	public static void setTarget(String name) {
		target = name.trim();
		try {
			Files.writeString(CONFIG, target);
		} catch (Exception ignored) {}
	}

	private static void tick(Minecraft client) {
		while (openKey.consumeClick()) {
			if (client.player != null) client.gui.setScreen(new WatchScreen());
		}

		ClientPacketListener conn = client.getConnection();
		if (conn == null || client.level == null) {
			known.clear();
			initialized = false;
			alertStart = -1;
			return;
		}

		Set<String> now = new HashSet<>();
		for (PlayerInfo info : conn.getOnlinePlayers()) {
			now.add(info.getProfile().name().toLowerCase());
		}

		// Subito dopo il join memorizziamo chi c'e' gia', senza avvisare
		if (!initialized) {
			known = now;
			initialized = true;
			return;
		}

		String t = target.toLowerCase();
		if (!t.isEmpty() && now.contains(t) && !known.contains(t)) {
			PlayerInfo info = conn.getPlayerInfo(target);
			if (info != null) {
				alertTexture = info.getSkin().body().texturePath();
				alertName = info.getProfile().name();
				alertStart = Util.getMillis();
				client.getSoundManager().play(
						SimpleSoundInstance.forUI(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.0f));
			}
		}
		known = now;
	}

	private static void extract(GuiGraphicsExtractor graphics, DeltaTracker delta) {
		if (alertStart < 0 || alertTexture == null) return;
		long elapsed = Util.getMillis() - alertStart;
		if (elapsed > ALERT_MS) {
			alertStart = -1;
			return;
		}
		// Lampeggio: visibile 300 ms, nascosto 300 ms
		if ((elapsed / 300) % 2 != 0) return;

		Font font = Minecraft.getInstance().font;
		String text = alertName + " è entrato!";
		int boxW = font.width(text) + 24 + 8;
		int x = graphics.guiWidth() - boxW - 6;
		int y = 6;

		graphics.fill(x, y, x + boxW, y + 24, 0xAA000000);
		graphics.outline(x, y, boxW, 24, 0xFFFFAA00);

		// Faccia della skin (8x8 a u=8,v=8) + strato "cappello" (u=40,v=8)
		graphics.blit(RenderPipelines.GUI_TEXTURED, alertTexture, x + 4, y + 4, 8f, 8f, 16, 16, 8, 8, 64, 64);
		graphics.blit(RenderPipelines.GUI_TEXTURED, alertTexture, x + 4, y + 4, 40f, 8f, 16, 16, 8, 8, 64, 64);

		graphics.text(font, text, x + 24, y + 8, 0xFFFFFF55, true);
	}
}
