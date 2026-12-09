package com.padcraft.input;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

import java.util.function.Function;

/** Applies the default gameplay bindings while a mapped gamepad is connected. */
public final class GamepadControls {
	private static Function<KeyMapping, InputConstants.Key> boundKeyProvider = KeyMapping::getDefaultKey;
	private static GamepadState latestState = GamepadState.disconnected();

	private GamepadControls() {}

	public static void setBoundKeyProvider(Function<KeyMapping, InputConstants.Key> provider) {
		boundKeyProvider = provider;
	}

	public static void apply(Minecraft client, GamepadState state) {
		latestState = state;
		GamepadConfig config = GamepadConfig.INSTANCE;
		config.load(client);
		boolean inGameplay = client.player != null && client.gui.screen() == null;
		boolean controllerActive = inGameplay && state.connected();
		int mouseButtons = inGameplay ? mouseButtonsDown() : 0;

		float leftX = state.leftX() * (config.invertLeftX() ? -1 : 1);
		float leftY = state.leftY() * (config.invertLeftY() ? -1 : 1);
		setDown(client.options.keyUp, controllerActive && leftY < -config.leftDeadzone(), mouseButtons);
		setDown(client.options.keyDown, controllerActive && leftY > config.leftDeadzone(), mouseButtons);
		setDown(client.options.keyLeft, controllerActive && leftX < -config.leftDeadzone(), mouseButtons);
		setDown(client.options.keyRight, controllerActive && leftX > config.leftDeadzone(), mouseButtons);
		setDown(client.options.keyJump, controllerActive && config.binding(GamepadAction.JUMP).isPressed(state), mouseButtons);
		setDown(client.options.keyShift, controllerActive && config.binding(GamepadAction.SNEAK).isPressed(state), mouseButtons);
		setDown(client.options.keySprint, controllerActive && config.binding(GamepadAction.SPRINT).isPressed(state), mouseButtons);
		setDown(client.options.keyUse, controllerActive && config.binding(GamepadAction.USE).isPressed(state), mouseButtons);
		setDown(client.options.keyAttack, controllerActive && config.binding(GamepadAction.ATTACK).isPressed(state), mouseButtons);
	}

	public static void renderLook(Minecraft client, DeltaTracker deltaTracker) {
		GamepadState state = latestState;
		if (client.player == null || client.gui.screen() != null || !state.connected()) return;
		GamepadConfig config = GamepadConfig.INSTANCE;
		float rightX = applyDeadzone(state.rightX(), config.rightDeadzone());
		float rightY = applyDeadzone(state.rightY(), config.rightDeadzone());
		if (rightX == 0 && rightY == 0) return;
		float frameTicks = Math.max(0.0f, Math.min(1.0f, deltaTracker.getRealtimeDeltaTicks()));
		float x = rightX * config.sensitivity() * (config.invertX() ? -1 : 1) * frameTicks;
		float y = rightY * config.sensitivity() * (config.invertY() ? 1 : -1) * frameTicks;
		client.player.turn(x, y);
	}

	private static float applyDeadzone(float axis, float deadzone) {
		float magnitude = Math.abs(axis);
		if (magnitude <= deadzone) return 0;
		return Math.copySign((magnitude - deadzone) / (1.0f - deadzone), axis);
	}

	private static void setDown(KeyMapping mapping, boolean controllerDown, int mouseButtons) {
		InputConstants.Key key = boundKeyProvider.apply(mapping);
		if (key.getType() == InputConstants.Type.SCANCODE) return;
		boolean physicalDown = switch (key.getType()) {
			case KEYSYM -> key.getValue() >= 0 && InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), key.getValue());
			case MOUSE -> key.getValue() > 0 && key.getValue() <= 32
					&& (mouseButtons & (1 << (key.getValue() - 1))) != 0;
			case SCANCODE -> false;
		};
		mapping.setDown(physicalDown || controllerDown);
	}

	private static int mouseButtonsDown() {
		long window = Minecraft.getInstance().getWindow().handle();
		int buttons = 0;
		for (int button = GLFW.GLFW_MOUSE_BUTTON_1; button <= GLFW.GLFW_MOUSE_BUTTON_LAST; button++) {
			if (GLFW.glfwGetMouseButton(window, button) == GLFW.GLFW_PRESS) buttons |= 1 << button;
		}
		return buttons;
	}
}
