package com.padcraft.forge;

import com.padcraft.input.GamepadState;
import com.padcraft.input.GamepadControls;
import com.padcraft.input.GamepadConfigScreen;
import com.padcraft.input.GamepadActionHandler;
import com.padcraft.input.PadcraftKeyMappings;
import net.minecraft.client.Minecraft;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.AddGuiOverlayLayersEvent;
import net.minecraft.resources.Identifier;
import com.padcraft.input.GlfwGamepadReader;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.loading.FMLEnvironment;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

final class PadcraftForgeClient {
	private static final Logger LOGGER = LoggerFactory.getLogger("Padcraft");
	private static final GlfwGamepadReader GAMEPADS = new GlfwGamepadReader();
	private static final GamepadActionHandler ACTION_HANDLER = new GamepadActionHandler();
	private static String previousGamepad = "";

	private PadcraftForgeClient() {}

	static void register() {
		if (FMLEnvironment.dist == net.minecraftforge.api.distmarker.Dist.CLIENT) {
			GamepadControls.setBoundKeyProvider(mapping -> mapping.getKey());
			RegisterKeyMappingsEvent.BUS.addListener(PadcraftForgeClient::registerKeyMappings);
			AddGuiOverlayLayersEvent.BUS.addListener(event -> event.getLayeredDraw().add(
					Identifier.fromNamespaceAndPath("padcraft", "controller_status"), ACTION_HANDLER::renderControllerToast));
			TickEvent.ClientTickEvent.Post.BUS.addListener(PadcraftForgeClient::onClientTick);
			TickEvent.RenderTickEvent.Pre.BUS.addListener(event ->
					{
						Minecraft client = Minecraft.getInstance();
						GamepadControls.renderLook(client, event.timer());
						ACTION_HANDLER.renderMenuPointer(client, event.timer());
					});
		}
	}

	private static void registerKeyMappings(RegisterKeyMappingsEvent event) {
		event.register(PadcraftKeyMappings.OPEN_CONFIG);
	}

	private static void onClientTick(TickEvent.ClientTickEvent.Post event) {
		Minecraft client = Minecraft.getInstance();
		GamepadState state = GAMEPADS.poll();
		GamepadControls.apply(client, state);
		ACTION_HANDLER.tick(client, state);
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
