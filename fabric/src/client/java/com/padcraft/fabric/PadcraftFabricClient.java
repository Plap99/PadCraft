package com.padcraft.fabric;

import com.padcraft.input.GamepadState;
import com.padcraft.input.GamepadControls;
import com.padcraft.input.GamepadConfigScreen;
import com.padcraft.input.GamepadActionHandler;
import com.padcraft.input.PadcraftKeyMappings;
import com.padcraft.input.SdlGamepadReader;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class PadcraftFabricClient implements ClientModInitializer {
	private static final Logger LOGGER = LoggerFactory.getLogger("Padcraft");
	private final SdlGamepadReader gamepads = new SdlGamepadReader();
	private final GamepadActionHandler actionHandler = new GamepadActionHandler();
	private String previousGamepad = "";

	@Override
	public void onInitializeClient() {
		GamepadControls.setBoundKeyProvider(KeyMappingHelper::getBoundKeyOf);
		KeyMappingHelper.registerKeyMapping(PadcraftKeyMappings.OPEN_CONFIG);
		HudElementRegistry.addFirst(Identifier.fromNamespaceAndPath("padcraft", "controller_camera"), graphics -> {
					Minecraft client = Minecraft.getInstance();
					net.minecraft.client.DeltaTracker deltaTracker = client.getDeltaTracker();
					GamepadControls.renderLook(client, deltaTracker);
					actionHandler.renderMenuPointer(client, deltaTracker);
					actionHandler.renderControllerToast(graphics, deltaTracker);
				});
		ClientTickEvents.END_CLIENT_TICK.register(this::onClientTick);
	}

	private void onClientTick(Minecraft client) {
		GamepadState state = gamepads.poll();
		GamepadControls.apply(client, state);
		actionHandler.tick(client, state);
		if (PadcraftKeyMappings.OPEN_CONFIG.consumeClick() && client.gui.screen() == null) {
			client.gui.setScreen(new GamepadConfigScreen(null, state));
		}
		if (client.gui.screen() instanceof GamepadConfigScreen configScreen) {
			configScreen.handleControllerState(state);
		}
		String current = state.connected() ? state.name() : "";
		if (!current.equals(previousGamepad)) {
			if (current.isEmpty()) LOGGER.info("Mando desconectado");
			else LOGGER.info("Mando conectado: {}", current);
			previousGamepad = current;
		}
	}
}
