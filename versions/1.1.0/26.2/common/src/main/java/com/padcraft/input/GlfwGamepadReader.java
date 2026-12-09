package com.padcraft.input;

import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWGamepadState;

/** Reads the first gamepad mapped by the GLFW version bundled with Minecraft 26.2. */
public final class GlfwGamepadReader implements AutoCloseable {
	private final GLFWGamepadState state = GLFWGamepadState.calloc();
	private int gamepad = -1;
	private String name = "";
	private int ticksUntilRescan;

	public GamepadState poll() {
		if (ticksUntilRescan-- <= 0 || !isConnectedGamepad(gamepad)) {
			selectGamepad();
			ticksUntilRescan = 60;
		}

		if (!isConnectedGamepad(gamepad) || !GLFW.glfwGetGamepadState(gamepad, state)) {
			return GamepadState.disconnected();
		}
		return new GamepadState(
				name,
				family(name),
				axis(GLFW.GLFW_GAMEPAD_AXIS_LEFT_X),
				axis(GLFW.GLFW_GAMEPAD_AXIS_LEFT_Y),
				axis(GLFW.GLFW_GAMEPAD_AXIS_RIGHT_X),
				axis(GLFW.GLFW_GAMEPAD_AXIS_RIGHT_Y),
				trigger(GLFW.GLFW_GAMEPAD_AXIS_LEFT_TRIGGER),
				trigger(GLFW.GLFW_GAMEPAD_AXIS_RIGHT_TRIGGER),
				button(GLFW.GLFW_GAMEPAD_BUTTON_A),
				button(GLFW.GLFW_GAMEPAD_BUTTON_B),
				button(GLFW.GLFW_GAMEPAD_BUTTON_X),
				button(GLFW.GLFW_GAMEPAD_BUTTON_Y),
				button(GLFW.GLFW_GAMEPAD_BUTTON_LEFT_BUMPER),
				button(GLFW.GLFW_GAMEPAD_BUTTON_RIGHT_BUMPER),
				button(GLFW.GLFW_GAMEPAD_BUTTON_BACK),
				button(GLFW.GLFW_GAMEPAD_BUTTON_START),
				button(GLFW.GLFW_GAMEPAD_BUTTON_GUIDE),
				false,
				button(GLFW.GLFW_GAMEPAD_BUTTON_LEFT_THUMB),
				button(GLFW.GLFW_GAMEPAD_BUTTON_RIGHT_THUMB),
				button(GLFW.GLFW_GAMEPAD_BUTTON_DPAD_UP),
				button(GLFW.GLFW_GAMEPAD_BUTTON_DPAD_DOWN),
				button(GLFW.GLFW_GAMEPAD_BUTTON_DPAD_LEFT),
				button(GLFW.GLFW_GAMEPAD_BUTTON_DPAD_RIGHT)
		);
	}

	private static GamepadFamily family(String name) {
		String normalized = name.toLowerCase(java.util.Locale.ROOT);
		if (normalized.contains("xbox")) return GamepadFamily.XBOX;
		if (normalized.contains("playstation") || normalized.contains("dualsense") || normalized.contains("dualshock") || normalized.contains("ps4") || normalized.contains("ps5")) return GamepadFamily.PLAYSTATION;
		if (normalized.contains("switch") || normalized.contains("nintendo")) return GamepadFamily.NINTENDO;
		return GamepadFamily.GENERIC;
	}

	private float axis(int axis) {
		return state.axes(axis);
	}

	private float trigger(int axis) {
		return Math.max(0.0f, (state.axes(axis) + 1.0f) * 0.5f);
	}

	private boolean button(int button) {
		return state.buttons(button) == GLFW.GLFW_PRESS;
	}

	private void selectGamepad() {
		if (isConnectedGamepad(gamepad)) return;
		closeCurrent();
		for (int id = GLFW.GLFW_JOYSTICK_1; id <= GLFW.GLFW_JOYSTICK_LAST; id++) {
			if (!isConnectedGamepad(id)) continue;
			gamepad = id;
			name = GLFW.glfwGetGamepadName(id);
			if (name == null || name.isBlank()) name = "Gamepad " + (id + 1);
			return;
		}
	}

	private static boolean isConnectedGamepad(int id) {
		return id >= GLFW.GLFW_JOYSTICK_1
				&& GLFW.glfwJoystickPresent(id)
				&& GLFW.glfwJoystickIsGamepad(id);
	}

	private void closeCurrent() {
		gamepad = -1;
		name = "";
	}

	@Override
	public void close() {
		closeCurrent();
		state.free();
	}
}
