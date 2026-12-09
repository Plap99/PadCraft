package com.padcraft.input;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.EnumMap;

/** Handles menu navigation and one-shot controller actions. */
public final class GamepadActionHandler {
	private final EnumMap<GamepadAction, Boolean> wasPressed = new EnumMap<>(GamepadAction.class);
	private final GamepadMenuNavigation menuNavigation = new GamepadMenuNavigation();
	private GamepadState latestState = GamepadState.disconnected();
	private Boolean wasConnected;
	private boolean toastConnected;
	private int toastTicks;
	private String lastControllerName = "";

	public void tick(Minecraft client, GamepadState state) {
		latestState = state;
		if (state.connected()) {
			lastControllerName = state.name();
		}
		if (wasConnected == null ? state.connected() : wasConnected != state.connected()) {
			toastConnected = state.connected();
			toastTicks = 80;
		}
		wasConnected = state.connected();
		if (toastTicks > 0) toastTicks--;
		GamepadConfig config = GamepadConfig.INSTANCE;
		config.load(client);
		boolean escape = pressedNow(GamepadAction.ESCAPE, config, state);
		boolean options = pressedNow(GamepadAction.OPEN_OPTIONS, config, state);
		boolean screenshot = pressedNow(GamepadAction.SCREENSHOT, config, state);
		boolean openConfig = pressedNow(GamepadAction.OPEN_CONFIG, config, state);
		boolean inventory = pressedNow(GamepadAction.INVENTORY, config, state);
		boolean extra1 = pressedNow(GamepadAction.EXTRA_1, config, state);
		boolean extra2 = pressedNow(GamepadAction.EXTRA_2, config, state);
		boolean previousSlot = pressedNow(GamepadAction.PREVIOUS_SLOT, config, state);
		boolean nextSlot = pressedNow(GamepadAction.NEXT_SLOT, config, state);
		boolean cancelDown = state.connected() && config.binding(GamepadAction.SNEAK).isPressed(state);
		Screen screen = client.gui.screen();
		boolean capturingBinding = screen instanceof GamepadConfigScreen configScreen
				&& configScreen.isCapturingBinding();
		if (screen == null || capturingBinding) {
			menuNavigation.reset();
		} else {
			menuNavigation.tick(client, screen, state, config);
		}
		if (capturingBinding) return;

		if (escape && (client.gui.screen() == null || !cancelDown)) {
			screen = client.gui.screen();
			if (screen != null) {
				if (screen.shouldCloseOnEsc()) screen.onClose();
			} else if (client.player != null) {
				client.pauseGame(true);
			}
		}

		if (options) {
			screen = client.gui.screen();
			if (screen == null && client.player != null) screen = new PauseScreen(false);
			client.gui.setScreen(new OptionsScreen(screen, client.options, false));
		}

		if (screenshot && client.player != null) {
			Screenshot.grab(client, false);
		}

		if (openConfig && !(client.gui.screen() instanceof GamepadConfigScreen)) {
			client.gui.setScreen(new GamepadConfigScreen(client.gui.screen(), state));
		}
		if (client.player != null && client.gui.screen() == null) {
			if (previousSlot) client.player.getInventory().setSelectedSlot((client.player.getInventory().getSelectedSlot() + 8) % 9);
			if (nextSlot) client.player.getInventory().setSelectedSlot((client.player.getInventory().getSelectedSlot() + 1) % 9);
			if (inventory) KeyMapping.click(client.options.keyInventory.getDefaultKey());
			if (extra1) KeyMapping.click(InputConstants.Type.KEYSYM.getOrCreate(config.extraKey(GamepadAction.EXTRA_1)));
			if (extra2) KeyMapping.click(InputConstants.Type.KEYSYM.getOrCreate(config.extraKey(GamepadAction.EXTRA_2)));
		}
	}

	public void renderMenuPointer(Minecraft client, DeltaTracker deltaTracker) {
		Screen screen = client.gui.screen();
		if (screen instanceof GamepadConfigScreen configScreen && configScreen.isCapturingBinding()) return;
		menuNavigation.renderCursor(client, screen, latestState, deltaTracker);
	}

	/** Draws a brief HUD notice when the active controller connects or disconnects. */
	public void renderControllerToast(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
		if (toastTicks <= 0) return;
		Minecraft client = Minecraft.getInstance();
		int screenWidth = client.getWindow().getGuiScaledWidth();
		int boxWidth = Math.min(210, screenWidth - 16);
		if (boxWidth < 110) return;
		int x = screenWidth - boxWidth - 8;
		int y = 8;
		int fade = toastTicks < 12 ? toastTicks * 255 / 12 : Math.min(255, (80 - toastTicks) * 255 / 8 + 40);
		fade = Math.max(0, Math.min(230, fade));
		graphics.fill(x, y, x + boxWidth, y + 34, (fade << 24) | 0x10131B);
		graphics.fill(x, y, x + 2, y + 34, (fade << 24) | (toastConnected ? 0x56D68B : 0xED6A70));
		drawControllerIcon(graphics, x + 9, y + 9, fade);
		String heading = toastConnected ? "Mando conectado" : "Mando desconectado";
		String detail = toastConnected ? lastControllerName : (lastControllerName.isBlank() ? "Control desconectado" : lastControllerName);
		graphics.text(client.font, heading, x + 40, y + 7, (fade << 24) | 0xFFFFFF);
		graphics.text(client.font, detail, x + 40, y + 19, (fade << 24) | 0xC5CAD4);
	}

	private static void drawControllerIcon(GuiGraphicsExtractor graphics, int x, int y, int alpha) {
		int dark = (alpha << 24) | 0x10131B;
		int shell = (alpha << 24) | 0xD5D8E0;
		int accent = (alpha << 24) | 0x79E0B2;
		graphics.fill(x + 2, y + 1, x + 16, y + 4, dark);
		graphics.fill(x, y + 4, x + 20, y + 11, dark);
		graphics.fill(x + 2, y + 11, x + 7, y + 14, dark);
		graphics.fill(x + 13, y + 11, x + 18, y + 14, dark);
		graphics.fill(x + 2, y + 3, x + 16, y + 10, shell);
		graphics.fill(x + 5, y + 5, x + 7, y + 9, dark);
		graphics.fill(x + 4, y + 6, x + 8, y + 8, dark);
		graphics.fill(x + 12, y + 5, x + 14, y + 7, accent);
		graphics.fill(x + 15, y + 7, x + 17, y + 9, 0xFF8BC5FF & (alpha << 24 | 0x00FFFFFF));
	}

	private boolean pressedNow(GamepadAction action, GamepadConfig config, GamepadState state) {
		boolean pressed = state.connected() && config.binding(action).isPressed(state);
		boolean justPressed = pressed && !wasPressed.getOrDefault(action, false);
		wasPressed.put(action, pressed);
		return justPressed;
	}
}
